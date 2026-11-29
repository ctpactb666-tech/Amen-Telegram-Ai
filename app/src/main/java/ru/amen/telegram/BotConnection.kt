package ru.amen.telegram
object BotConnectionPolicy {
 const val MAX_AGE=86400000L
 fun validFormat(token:String)=token.matches(Regex("[0-9]+:[A-Za-z0-9_-]+"))
 fun confirmed(current:String,saved:String,checkedAt:Long,now:Long)=
  current.matches(Regex("[a-f0-9]{64}"))&&current==saved&&checkedAt>0L&&checkedAt<=now&&now-checkedAt<MAX_AGE
}
object BotConnection {
 private fun hash(token:String)=if(BotConnectionPolicy.validFormat(token))BotConsentPolicy.hash(token) else ""
 fun confirmed(s:Store,token:String,now:Long=System.currentTimeMillis())=
  BotConnectionPolicy.confirmed(hash(token),s.get("bot_check_hash"),s.get("bot_check_time").toLongOrNull()?:0L,now)
 fun record(s:Store,token:String,webhook:Boolean){
  if(runCatching{s.secret("bot")}.getOrDefault("")!=token)return
  if(webhook){clear(s);return}
  val h=hash(token);if(h.isBlank()){clear(s);return}
  s.putDurable("bot_check_hash",h);s.putDurable("bot_check_time",System.currentTimeMillis().toString())
 }
 fun clear(s:Store){s.putDurable("bot_check_hash","");s.putDurable("bot_check_time","0")}
}
