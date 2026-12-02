package ru.amen.telegram

/** One invitation per explicitly started run, not per network reconnect. */
internal object WebInvitationRun {
 fun create(now:Long=System.currentTimeMillis())=now.toString()+"-"+java.util.UUID.randomUUID().toString()
 fun since(run:String)=run.substringBefore('-').toLongOrNull()?.div(1000L)?:0L
 fun state(run:String,value:String)=run+"|"+value
 fun read(run:String,value:String)=value.takeIf{it.startsWith(run+"|")}?.substringAfter('|').orEmpty()
 fun pending(run:String,value:String)=read(run,value).isBlank()
 const val REPEAT_MS=3600000L
 fun due(run:String,value:String,repeat:Boolean,now:Long):Boolean{
  val current=read(run,value)
  if(current.isBlank())return true
  if(!repeat)return false
  val at=current.substringAfter(':',"").toLongOrNull()?:return false
  return now>=at&&now-at>=REPEAT_MS
 }
 fun begin(s:Store):String=create().also{s.putDurable("web_invitation_run",it)}
 fun current(s:Store):String=s.get("web_invitation_run").ifBlank{begin(s)}
}
