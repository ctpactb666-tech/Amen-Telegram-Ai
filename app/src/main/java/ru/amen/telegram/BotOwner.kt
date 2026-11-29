package ru.amen.telegram

/** Owner authority is based only on Telegram's authenticated sender ID in the bot's private chat. */
object BotOwnerPolicy {
 const val PANEL="⚙ Панель владельца"
 const val STATUS="📊 Состояние бота"
 const val ON="▶ Включить автоответы"
 const val OFF="⏸ Выключить автоответы"
 const val BACK="↩ Меню пользователя"
 fun parseId(raw:String):Long?=raw.trim().takeIf{it.matches(Regex("[1-9][0-9]{0,15}"))}?.toLongOrNull()?.takeIf{it in 1..4503599627370495L}
 fun binding(token:String,id:Long)=BotConsentPolicy.hash(token)+":"+id
 fun boundId(saved:String,token:String):Long? {
  if(token.isBlank())return null
  val prefix=BotConsentPolicy.hash(token)+":"
  return if(saved.startsWith(prefix))parseId(saved.removePrefix(prefix)) else null
 }
 fun authorized(owner:Long?,sender:Long,chat:Long,privateChat:Boolean,isBot:Boolean)=owner!=null&&owner==sender&&sender==chat&&privateChat&&!isBot
 fun action(text:String):String?=when(text){
  PANEL,"/owner"->"panel"
  STATUS,"/owner_status"->"status"
  ON,"/owner_on"->"on"
  OFF,"/owner_off"->"off"
  BACK->"back"
  else->null
 }
 val rows=listOf(listOf(STATUS),listOf(ON,OFF),listOf(BACK))
 fun fresh(stamp:Long,now:Long)=stamp>0&&stamp<=now+1000L&&now-stamp<=30000L
}
class BotOwner(private val s:Store){
 fun id(token:String)=BotOwnerPolicy.boundId(s.get("bot_owner_binding"),token)
 fun save(token:String,id:Long){
  require(token.isNotBlank()&&BotOwnerPolicy.parseId(id.toString())==id){"Нужен токен и корректный Telegram ID"}
  s.putDurable("bot_owner_binding",BotOwnerPolicy.binding(token,id))
 }
 fun clear(){s.putDurable("bot_owner_binding","")}
}
