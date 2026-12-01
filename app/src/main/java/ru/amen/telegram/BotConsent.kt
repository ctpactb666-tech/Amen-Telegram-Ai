package ru.amen.telegram

import org.json.JSONObject
import java.security.MessageDigest

/** Consent is scoped to one bot, conversation, topic, sender and notice version. No message text is stored. */
object BotConsentPolicy {
 const val TTL=24*60*60*1000L
 const val VERSION="2"
 fun hash(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
 fun revision(operator:String,contact:String)=hash(VERSION+"\n"+operator+"\n"+contact).take(12)
 fun fresh(at:Long,now:Long)=at>0&&at<=now&&now-at<TTL
 fun scope(token:String,chat:Long,topic:Long,user:Long,connection:String)=hash(token)+"|"+chat+"|"+topic+"|"+user+"|"+hash(connection)
 fun callback(action:String,user:Long,version:String)="ac1:"+action+":"+user+":"+version
 data class Choice(val action:String,val user:Long,val version:String)
 fun parse(value:String):Choice? {
  val p=value.split(":")
  if(p.size!=4||p[0]!="ac1"||p[1] !in listOf("yes","no","stop")||!p[3].matches(Regex("[a-f0-9]{12}")))return null
  return Choice(p[1],p[2].toLongOrNull()?.takeIf{it>0}?:return null,p[3])
 }
}
class BotConsent(private val s:Store) {
 data class Entry(val key:String,val chat:Long,val topic:Long,val user:Long,val at:Long,val revision:String)
 fun configured()=s.get("consent_operator").trim().isNotEmpty()&&s.get("consent_contact").trim().isNotEmpty()&&s.flag("consent_platform_permission")
 fun revision()=BotConsentPolicy.revision(s.get("consent_operator").trim(),s.get("consent_contact").trim())
 fun notice()="🤖 Amen AI · добровольное согласие\nОператор: "+s.get("consent_operator").trim().take(200)+"\nКонтакт для вопросов и удаления данных: "+s.get("consent_contact").trim().take(200)+"\nЦель: ответ на твои собственные новые текстовые сообщения в личке или явно отправленные вопросы в группе/топике. Вопрос обрабатывается локально на устройстве оператора, без облачного ИИ, обучения и сохранения текста в Amen. Для учёта согласия сохраняются идентификаторы чата и пользователя, время и версия согласия на срок действия согласия (24 часа), просроченные записи очищаются при работе Amen. Ответ виден в этом чате. Telegram хранит сообщения по своим правилам. Согласие добровольное, действует 24 часа только здесь; в личке после согласия можно писать обычным текстом, в группе вопросы отправляются командой /amen_ai_local. Голосовые пока не расшифровываются; владелец может получить уведомление об их поступлении. Отказ или отзыв: /amen_revoke. Не отправляй чужие данные и секреты."
 private fun read()=runCatching{JSONObject(s.get("bot_consents_v1","{}"))}.getOrElse{JSONObject()}
 private fun prune(o:JSONObject,now:Long){
  o.keys().asSequence().toList().forEach{k->if(!BotConsentPolicy.fresh(o.optJSONObject(k)?.optLong("at")?:0,now))o.remove(k)}
 }
 fun grant(token:String,chat:Long,topic:Long,user:Long,connection:String,version:String,now:Long=System.currentTimeMillis()):Boolean=synchronized(lock){
  if(!configured()||version!=revision()||chat==0L||user<=0L)return@synchronized false
  val o=read();prune(o,now)
  val key=BotConsentPolicy.scope(token,chat,topic,user,connection)
  if(!o.has(key)&&o.length()>=5000)return@synchronized false
  o.put(key,JSONObject().put("at",now).put("revision",version));s.putDurable("bot_consents_v1",o.toString());true
 }
 fun allowed(token:String,chat:Long,topic:Long,user:Long,connection:String,now:Long=System.currentTimeMillis()):Boolean=synchronized(lock){
  if(!configured())return@synchronized false
  val o=read();val v=o.optJSONObject(BotConsentPolicy.scope(token,chat,topic,user,connection))?:return@synchronized false
  BotConsentPolicy.fresh(v.optLong("at"),now)&&v.optString("revision")==revision()
 }
 fun revoke(token:String,chat:Long,topic:Long,user:Long,connection:String)=remove(BotConsentPolicy.scope(token,chat,topic,user,connection))
 fun remove(key:String){synchronized(lock){val o=read();o.remove(key);prune(o,System.currentTimeMillis());s.putDurable("bot_consents_v1",o.toString())}}
 fun clear(token:String){synchronized(lock){val o=read();val prefix=BotConsentPolicy.hash(token)+"|";o.keys().asSequence().toList().filter{it.startsWith(prefix)}.forEach{o.remove(it)};s.putDurable("bot_consents_v1",o.toString())}}
 fun purgeExpired(){synchronized(lock){val o=read();val size=o.length();prune(o,System.currentTimeMillis());if(size!=o.length())s.putDurable("bot_consents_v1",o.toString())}}
 fun entries(token:String):List<Entry> = synchronized(lock){
  val o=read();val size=o.length();prune(o,System.currentTimeMillis());if(o.length()!=size)s.putDurable("bot_consents_v1",o.toString())
  val prefix=BotConsentPolicy.hash(token)+"|"
  o.keys().asSequence().filter{it.startsWith(prefix)}.mapNotNull{k->
   val p=k.split("|");val v=o.optJSONObject(k)?:return@mapNotNull null
   if(p.size!=5)return@mapNotNull null
   Entry(k,p[1].toLongOrNull()?:return@mapNotNull null,p[2].toLongOrNull()?:return@mapNotNull null,p[3].toLongOrNull()?:return@mapNotNull null,v.optLong("at"),v.optString("revision"))
  }.sortedByDescending{it.at}.toList()
 }
 companion object{private val lock=Any()}
}

/** ReplyKeyboard buttons are regular incoming text; they never grant consent without a recent notice. */
object BotMenuPolicy {
 const val YES="✅ Согласен"
 const val NO="❌ Не согласен"
 const val REVOKE="🔒 Отозвать согласие"
 const val PRIVACY="📄 Условия обработки"
 const val QUESTION="💬 Задать вопрос"
 const val STATUS="🛡 Статус согласия"
 const val HELP="ℹ️ Помощь"
 const val MENU="🏠 Главное меню"
 val rows=listOf(listOf(QUESTION,HELP),listOf(PRIVACY,STATUS),listOf(YES,NO),listOf(REVOKE,MENU))
 fun action(text:String):String?=when(text){
  "/start"->"start"
  MENU,"/menu"->"menu"
  HELP,"/help"->"help"
  PRIVACY,"/privacy","/amen_ai"->"privacy"
  YES->"yes"
  NO->"no"
  REVOKE,"/amen_revoke"->"revoke"
  QUESTION->"question"
  STATUS->"status"
  else->null
 }
}
