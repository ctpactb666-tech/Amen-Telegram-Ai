package ru.amen.telegram

/** Opt-in recovery of a previously user-started Bot API service; never Web, TDLib or discovery. */
object ServiceRecoveryPolicy {
 fun permitted(enabled:Boolean,botMode:Boolean,webMode:Boolean,discovery:Boolean,tokenHash:String,previousHash:String)=
  enabled&&botMode&&!webMode&&!discovery&&tokenHash.matches(Regex("[a-f0-9]{64}"))&&tokenHash==previousHash
 fun terminalHttp(status:Int)=status in setOf(401,403,404,409)
 fun nextDelay(current:Long)=(current.coerceIn(1000L,60000L)*2).coerceAtMost(60000L)
}
object ServiceRecovery {
 private const val KEY="service_recovery_token"
 fun hash(s:Store)=runCatching{s.secret("bot").takeIf{it.matches(Regex("[0-9]+:[A-Za-z0-9_-]+"))}?.let{BotConsentPolicy.hash(it)}.orEmpty()}.getOrDefault("")
 fun eligible(s:Store,discovery:Boolean=false)=ConnectionProfile.BOT in ConnectionProfiles.selected(s)&&ServiceRecoveryPolicy.permitted(s.flag("bot_recovery",true),SenderPolicy.mode(s)==SenderMode.BOT,s.flag("web_mode_selected"),discovery,hash(s),s.get(KEY))
 fun rememberStart(s:Store,discovery:Boolean){
  val h=hash(s)
  s.putDurable(KEY,if(ServiceRecoveryPolicy.permitted(s.flag("bot_recovery",true),SenderPolicy.mode(s)==SenderMode.BOT,s.flag("web_mode_selected"),discovery,h,h))h else "")
 }
 fun clear(s:Store){s.putDurable(KEY,"")}
 fun failure(s:Store,message:String){clear(s);s.putDurable("service_last_failure",message.take(300))}
 fun clearFailure(s:Store){s.putDurable("service_last_failure","")}
 fun lastFailure(s:Store)=s.get("service_last_failure")
}
