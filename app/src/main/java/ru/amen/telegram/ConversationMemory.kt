package ru.amen.telegram

data class ConversationKey(val owner:Long,val chat:Long,val topic:Long,val user:Long)
data class ConversationTurn(val question:String,val answer:String)
data class ConversationSnapshot(val generation:Long,val context:String)
data class ConversationInfo(val key:ConversationKey,val turns:Int,val remainingMinutes:Long)

/** Ephemeral, bounded memory. Never writes messages to disk. */
class ConversationMemory(private val clock:()->Long,private val ttl:Long=30*60_000L){
 private data class Entry(val turns:List<ConversationTurn>,val updated:Long)
 private val sessions=LinkedHashMap<ConversationKey,Entry>()
 private var generation=0L
 private fun prune(){
  val now=clock()
  val expired=sessions.entries.removeAll{now-it.value.updated>=ttl}
  if(expired)generation++
 }
 @Synchronized fun snapshot(key:ConversationKey):ConversationSnapshot{
  prune()
  val text=sessions[key]?.turns?.takeLast(2)?.joinToString("\n"){ "Вопрос: "+it.question.take(100)+"\nОтвет: "+it.answer.take(120) }.orEmpty()
  return ConversationSnapshot(generation,text.takeLast(480))
 }
 @Synchronized fun current(snapshot:ConversationSnapshot):Boolean{prune();return generation==snapshot.generation}
 @Synchronized fun remember(key:ConversationKey,snapshot:ConversationSnapshot,question:String,answer:String):Boolean{
  prune()
  if(generation!=snapshot.generation||question.isBlank()||answer.isBlank())return false
  val old=sessions.remove(key)?.turns.orEmpty()
  sessions[key]=Entry((old+ConversationTurn(question.take(500),answer.take(900))).takeLast(4),clock())
  while(sessions.size>100){sessions.remove(sessions.keys.first());generation++}
  return true
 }
 @Synchronized fun forget(key:ConversationKey){sessions.remove(key);generation++}
 @Synchronized fun clear(){sessions.clear();generation++}
 @Synchronized fun info(owner:Long):List<ConversationInfo>{
  prune();val now=clock()
  return sessions.filterKeys{it.owner==owner}.map{(key,value)->ConversationInfo(key,value.turns.size,((ttl-(now-value.updated)+59999)/60000).coerceAtLeast(0))}
 }
}
object PersonalMemory{
 val sessions=ConversationMemory({android.os.SystemClock.elapsedRealtime()})
}
