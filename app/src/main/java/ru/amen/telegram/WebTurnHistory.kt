package ru.amen.telegram
internal data class WebTurn(val question:String,val answer:String)
internal class WebTurnHistory {
 companion object{const val MAX_TURNS=8}
 private data class Entry(val turns:List<WebTurn>,val at:Long)
 private val entries=mutableMapOf<String,Entry>()
 fun get(key:String,now:Long):List<WebTurn>{
  entries.entries.removeAll{now-it.value.at !in 0L..300000L}
  return entries[key]?.turns.orEmpty()
 }
 fun record(key:String,question:String,answer:String,now:Long){
  val old=get(key,now)
  if(entries.size>=200&&!entries.containsKey(key))entries.remove(entries.keys.minBy{entries.getValue(it).at})
  entries[key]=Entry((old+WebTurn(question.take(500),answer.removePrefix("Amen AI: ").removePrefix("AI: ").take(900))).takeLast(MAX_TURNS),now)
 }
 fun removePrefix(prefix:String){entries.keys.removeAll{it.startsWith(prefix)}}
 fun clear(){entries.clear()}
}
