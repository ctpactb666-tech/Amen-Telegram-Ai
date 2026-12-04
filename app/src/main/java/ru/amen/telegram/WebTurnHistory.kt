package ru.amen.telegram
internal data class WebTurn(val question:String,val answer:String)
internal class WebTurnHistory {
 companion object{
  const val MAX_TURNS=8
  const val TTL=300000L
  fun render(turns:List<WebTurn>,limit:Int=2200):String{
   if(limit<=0)return ""
   val result=mutableListOf<String>()
   var remaining=limit
   for(turn in turns.takeLast(MAX_TURNS).asReversed()){
    val block="Собеседник: "+turn.question.take(500)+"\nAI: "+turn.answer.take(900)
    val cost=block.length+if(result.isEmpty())0 else 1
    if(cost>remaining)break
    result.add(block);remaining-=cost
   }
   return result.asReversed().joinToString("\n")
  }
 }
 private data class Entry(val turns:List<WebTurn>,val at:Long)
 private val entries=mutableMapOf<String,Entry>()
 fun get(key:String,now:Long):List<WebTurn>{
  entries.entries.removeAll{now-it.value.at !in 0L..TTL}
  return entries[key]?.turns.orEmpty()
 }
 fun record(key:String,question:String,answer:String,now:Long){
  if(key.isBlank()||question.isBlank()||answer.isBlank())return
  val old=get(key,now)
  if(entries.size>=200&&!entries.containsKey(key))entries.remove(entries.keys.minBy{entries.getValue(it).at})
  entries[key]=Entry((old+WebTurn(question.take(500),answer.removePrefix("Amen AI: ").removePrefix("AI: ").take(900))).takeLast(MAX_TURNS),now)
 }
 fun removePrefix(prefix:String){entries.keys.removeAll{it.startsWith(prefix)}}
 fun clear(){entries.clear()}
}
