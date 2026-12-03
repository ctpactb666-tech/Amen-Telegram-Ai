package ru.amen.telegram
internal object IgnoredBotPolicy {
 private val lock=Any()
 private fun parse(value:String)=value.split(Regex("[,;\\s]+")).filter{it.matches(Regex("[1-9][0-9]{0,18}"))}.toSet()
 fun ids(s:Store)=parse(s.get("ignored_bot_ids"))+parse(s.get("observed_bot_ids"))
 fun learn(s:Store,id:String)=synchronized(lock){
  if(!id.matches(Regex("[1-9][0-9]{0,18}")))return@synchronized
  val old=parse(s.get("observed_bot_ids"))
  if(id !in old&&old.size<1000)s.putDurable("observed_bot_ids",(old+id).joinToString(" "))
 }
 fun blocked(s:Store,t:WebReplyPolicy.Target,sender:String)=ParticipantMemoryPolicy.participant(t,sender) in ids(s)
}
