package ru.amen.telegram

import org.json.JSONArray
import org.json.JSONObject

/** Explicit participant aliases only; no automatic collection of raw dialogue. */
internal data class ParticipantAlias(val scope:String,val participant:String,val alias:String,val updatedAt:Long)
internal class ParticipantMemory(private val s:Store) {
 companion object {private const val KEY="participant_aliases_v1";private val lock=Any()}
 private fun read():List<ParticipantAlias>{
  val a=JSONArray(s.secret(KEY).ifBlank{"[]"})
  return (0 until a.length()).map{i->val o=a.getJSONObject(i);ParticipantAlias(o.getString("scope"),o.getString("participant"),o.getString("alias"),o.getLong("updatedAt"))}
 }
 private fun save(rows:List<ParticipantAlias>){
  val a=JSONArray()
  rows.forEach{r->a.put(JSONObject().put("scope",r.scope).put("participant",r.participant).put("alias",r.alias).put("updatedAt",r.updatedAt))}
  s.saveSecret(KEY,if(rows.isEmpty())"" else a.toString(),true)
 }
 fun all()=synchronized(lock){read().sortedByDescending{it.updatedAt}}
 fun alias(t:WebReplyPolicy.Target,sender:String):String?=synchronized(lock){
  val id=ParticipantMemoryPolicy.participant(t,sender)?:return@synchronized null
  read().firstOrNull{it.scope==SharedConversationPolicy.scope(t)&&it.participant==id}?.alias
 }
 fun remember(t:WebReplyPolicy.Target,sender:String,alias:String)=synchronized(lock){
  val id=ParticipantMemoryPolicy.participant(t,sender)?:error("Unknown participant")
  require(ParticipantMemoryPolicy.validAlias(alias))
  val scope=SharedConversationPolicy.scope(t)
  val rows=read().filterNot{it.scope==scope&&it.participant==id}
  check(rows.size<1000){"Memory full"}
  save(rows+ParticipantAlias(scope,id,alias,System.currentTimeMillis()))
 }
 fun remove(scope:String,id:String)=synchronized(lock){
  val rows=read();val next=rows.filterNot{it.scope==scope&&it.participant==id};if(next.size!=rows.size)save(next)
 }
 fun revoke(t:WebReplyPolicy.Target,sender:String?){
  val id=ParticipantMemoryPolicy.participant(t,sender?:if(t.peer.startsWith("-"))"" else "private")?:return
  remove(SharedConversationPolicy.scope(t),id)
 }
 fun response(t:WebReplyPolicy.Target,sender:String,request:ParticipantMemoryPolicy.Intent):String=when(request){
  is ParticipantMemoryPolicy.Intent.Remember->{
   if(!s.flag("participant_memory",true))"Постоянная память прозвищ отключена."
   else {remember(t,sender,request.alias); "Запомнил: «"+request.alias+"» 😊 Это прозвище хранится на телефоне до удаления. Напиши «Забудь меня», чтобы удалить."}
  }
  ParticipantMemoryPolicy.Intent.Recall->if(!s.flag("participant_memory",true))"Постоянная память прозвищ отключена." else alias(t,sender)?.let{"Конечно, помню: «"+it+"»! 😊"}?:"Пока не сохранил твоё прозвище. Можешь написать «Запомни, меня зовут …»."
  ParticipantMemoryPolicy.Intent.Forget->{revoke(t,sender);"Твоё сохранённое прозвище в этом чате удалено."}
 }
}
