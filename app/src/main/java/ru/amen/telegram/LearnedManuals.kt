package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.Locale

internal data class ManualRule(val id:String,val questions:List<String>,val answer:String)
internal data class LearnedManual(val id:String,val title:String,val enabled:Boolean,val publicUse:Boolean,val rules:List<ManualRule>)
internal object ManualMatch {
 fun normalize(s:String)=Regex("[^\\p{L}\\p{N}]+").replace(s.lowercase(Locale.ROOT).replace('ё','е')," ").trim()
 fun match(question:String,rules:List<ManualRule>):ManualRule?{
  val q=normalize(question)
  if(q.isBlank())return null
  return rules.firstOrNull{r->r.questions.any{normalize(it)==q}}
 }
 fun outputLimit(question:String,economy:Boolean):Int=if(!economy)640 else if(question.length>160||Regex("(?iu)подроб|пошаг|инструкц|реферат|объясни|переустанов|настроить").containsMatchIn(question))640 else 256
}
internal class LearnedManuals(private val s:Store){
 companion object {
  private val lock=Any();const val SCM="scm"
  private var cachedCipher:String?=null
  private var cachedItems:List<LearnedManual> = emptyList()
 }
 private fun creator()=LearnedManual("creator","Иван Амен — разработчик",true,true,listOf(
  ManualRule("bio",listOf("Кто такой Иван Амен","Кто такой Иван Амин","Кто такой Ivan Amen","Кто твой хозяин","Кто твой создатель","Кто тебя создал","Кто твой разработчик","Кто разработал тебя","Кто твой владелец","Как зовут твоего создателя","Кто разработчик SCM Bot","Кто создал SCM Bot","Расскажи об Иване Амене","Кто создал бота SCM","Кто разработал SCM бот"),"Мой создатель — Иван Амен (Ivan Amen), разработчик Amen Telegram AI и SCM Bot. Он занимается созданием Android-приложений, Telegram-ботов, сайтов и сервисов автоматизации, объединяя их в удобные цифровые продукты. Живёт в Москве. Его проекты ориентированы на практическую пользу и удобство пользователей."),
  ManualRule("work",listOf("Чем занимается Иван Амен","Что разрабатывает Иван Амен","Чем занимается твой создатель","Какие проекты у Ивана Амена"),"Иван Амен разрабатывает приложения, Telegram-ботов, сайты и автоматизированные сервисы. Среди его проектов — SCM Bot и Amen Telegram AI."),
  ManualRule("city",listOf("Где живет Иван Амен","Откуда Иван Амен","Где живет твой создатель"),"По информации, которую предоставил мой создатель, Иван Амен живёт в Москве.")
 ))
 private fun seed():List<LearnedManual>{
  val aliases=mapOf(
   "start" to listOf("Как пользоваться SCM Bot","Помогите с ботом","Как пользоваться ботом"),
   "register" to listOf("Как зарегистрироваться в SCM","Как добавить ник и тег","Как изменить ник и тег"),
   "party" to listOf("Как записаться на сбор","Как участвовать в сборе","Как стать спонсором"),
   "ticket" to listOf("Как купить билеты","Как купить билеты на сбор","Как докупить билеты"),
   "receipt" to listOf("Как отправить чек","Как загрузить чек"),
   "guest" to listOf("Как стать гостем","Как использовать гостевой пропуск","Как стать гостем за ебалы"),
   "profile" to listOf("Как добавить второй профиль","Как отменить участие"),
   "status" to listOf("Как проверить запись на сбор","Где посмотреть список участников"),
   "support" to listOf("Где поддержка SCM","Как обратиться в поддержку SCM"),
   "admin" to listOf("Почему админ не подтвердил чек","Как вернуть деньги за сбор","Как разблокировать аккаунт SCM")
  )
  return listOf(LearnedManual(SCM,"Помощь пользователям SCM Bot",true,s.flag("web_scm_help",true),ScmPublicHelp.replies.map{(id,answer)->ManualRule(id,aliases[id].orEmpty(),answer)}))
 }
 private fun write(items:List<LearnedManual>){
  val a=JSONArray()
  items.forEach{m->a.put(JSONObject().put("id",m.id).put("title",m.title).put("enabled",m.enabled).put("public",m.publicUse).put("rules",JSONArray(m.rules.map{r->JSONObject().put("id",r.id).put("questions",JSONArray(r.questions)).put("answer",r.answer)})))}
  s.saveSecret("learned_manuals_v1",a.toString(),true)
  cachedCipher=s.get("secret_learned_manuals_v1");cachedItems=items
 }
 private fun read():List<LearnedManual>{
  val cipher=s.get("secret_learned_manuals_v1")
  if(cipher.isNotBlank()&&cipher==cachedCipher)return cachedItems
  val raw=s.secret("learned_manuals_v1")
  if(raw.isBlank()){val initial=seed();write(initial);return initial}
  val a=JSONArray(raw)
  val items=(0 until a.length()).map{i->val m=a.getJSONObject(i);val rs=m.getJSONArray("rules");LearnedManual(m.getString("id"),m.getString("title"),m.optBoolean("enabled"),m.optBoolean("public"),(0 until rs.length()).map{j->val r=rs.getJSONObject(j);val qs=r.getJSONArray("questions");ManualRule(r.getString("id"),(0 until qs.length()).map{qs.getString(it)},r.getString("answer"))})}
  cachedCipher=cipher;cachedItems=items
  return items
 }
 fun revision():Pair<String,String>{all();return s.get("secret_learned_manuals_v1") to s.get("secret_learning_examples")}
 fun all()=synchronized(lock){
  val rows=read()
  if(!s.flag("creator_manual_seed_v1")){
   val updated=if(rows.any{it.id=="creator"})rows else rows+creator()
   write(updated)
   s.setFlag("creator_manual_seed_v1",true)
   updated
  }else rows
 }
 fun active()=if(s.flag("learning",true))all().filter{it.enabled} else emptyList()
 fun remove(ids:Set<String>)=synchronized(lock){write(read().filterNot{it.id in ids})}
 fun configure(id:String,enabled:Boolean,publicUse:Boolean)=synchronized(lock){write(read().map{if(it.id==id)it.copy(enabled=enabled,publicUse=publicUse) else it})}
 fun save(title:String,questions:String,answer:String,publicUse:Boolean,packId:String?=null,ruleId:String?=null)=synchronized(lock){
  val name=title.trim();val qs=questions.lines().map{it.trim()}.filter{ManualMatch.normalize(it).isNotBlank()}.distinctBy{ManualMatch.normalize(it)}
  require(name.length in 1..100&&qs.size in 1..20&&qs.all{it.length<=250}&&answer.trim().length in 1..2500){"Заполни название, варианты вопроса и ответ (до 2500 символов)"}
  val old=read()
  val previous=if(packId!=null)old.firstOrNull{it.id==packId}?:error("Набор удалён") else old.firstOrNull{it.title.equals(name,true)}
  require(previous!=null||old.size<30){"Удалите ненужный набор"}
  require(old.sumOf{it.rules.size}<200||ruleId!=null){"Удалите ненужный ответ"}
  val rule=ManualRule(ruleId?:UUID.randomUUID().toString(),qs,answer.trim())
  val new=LearnedManual(previous?.id?:UUID.randomUUID().toString(),name,previous?.enabled?:true,publicUse,(previous?.rules.orEmpty().filterNot{it.id==ruleId}+rule))
  val updated=old.filterNot{it.id==new.id}+new
  require(updated.sumOf{m->m.rules.sumOf{r->r.questions.sumOf{it.length}}}<=50000){"Слишком много вариантов вопросов; сократи список"}
  write(updated)
 }
 fun removeRule(pack:String,rule:String)=synchronized(lock){write(read().map{if(it.id==pack)it.copy(rules=it.rules.filterNot{r->r.id==rule}) else it}.filter{it.rules.isNotEmpty()})}
 fun direct(question:String):String?{
  if(!s.flag("learning",true))return null
  active().firstNotNullOfOrNull{m->ManualMatch.match(question,m.rules)?.answer}?.let{return it}
  if(!s.flag("learn_examples",true)||!s.flag("public_examples",false))return null
  val norm=ManualMatch.normalize(question)
  if(norm.isBlank())return null
  return runCatching{LearningStore(s).examples().firstOrNull{it.enabled&&it.publicUse&&ManualMatch.normalize(it.prompt)==norm}?.answer}.getOrNull()
 }
 fun publicRules():JSONArray=JSONArray(active().filter{it.publicUse}.flatMap{m->m.rules.map{r->JSONObject().put("id",m.id+"."+r.id).put("questions",JSONArray(r.questions.map{ManualMatch.normalize(it)}))}})
 fun publicAnswer(key:String,question:String):String?=active().filter{it.publicUse}.firstNotNullOfOrNull{m->m.rules.firstOrNull{m.id+"."+it.id==key&&ManualMatch.match(question,listOf(it))!=null}?.answer}
 fun scmAnswer(key:String,consented:Boolean):String?=active().firstOrNull{it.id==SCM&&(it.publicUse||consented)}?.rules?.firstOrNull{it.id==key}?.answer
 fun scmAvailable()=active().any{it.id==SCM&&it.rules.isNotEmpty()}
 fun scmPublic()=active().any{it.id==SCM&&it.publicUse&&it.rules.isNotEmpty()}
}
