package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject

internal data class SharedTurn(val scope:String,val config:String,val sender:String,val name:String,val question:String,val answer:String,val at:Long,val portable:Boolean=false,val durable:Boolean=false)
internal object SharedConversationPolicy{
 const val RETENTION=604800000L // Only for old consents.
 const val MAX_ROWS=3000
 const val MAX_BYTES=8*1024*1024
 fun retained(at:Long,durable:Boolean,now:Long)=at>0&&at<=now&&(durable||now-at<=RETENTION)
 fun scope(t:WebReplyPolicy.Target)=t.peer+"|"+t.topic
 fun recent(rows:List<SharedTurn>,scope:String,config:String,members:Set<String>,now:Long):List<SharedTurn> =
  rows.filter{it.scope==scope&&it.config==config&&it.sender in members&&retained(it.at,it.durable,now)}.takeLast(WebTurnHistory.MAX_TURNS)
 /** A fresh local-only session may reuse expressly portable rows without sending them to a new provider. */
 fun localRecent(rows:List<SharedTurn>,scope:String,config:String,members:Set<String>,now:Long):List<SharedTurn> =
  rows.filter{it.scope==scope&&(it.config==config||it.portable)&&it.sender in members&&retained(it.at,it.durable,now)}.takeLast(WebTurnHistory.MAX_TURNS)
}
internal class WebConversationArchive(private val s:Store){
 companion object {const val KEY="web_conversation_archive_v1";private val lock=Any();private var cipher:String?=null;private var cache:List<SharedTurn> = emptyList()}
 private fun save(rows:List<SharedTurn>){
  val a=JSONArray()
  rows.forEach{r->a.put(JSONObject().put("scope",r.scope).put("config",r.config).put("sender",r.sender).put("name",r.name).put("question",r.question).put("answer",r.answer).put("at",r.at).put("portable",r.portable).put("durable",r.durable))}
  val raw=a.toString();require(rows.size<=SharedConversationPolicy.MAX_ROWS&&raw.toByteArray(Charsets.UTF_8).size<=SharedConversationPolicy.MAX_BYTES){"Память заполнена. Сохрани архив и удали ненужные записи."}
  s.saveSecret(KEY,raw,true);cipher=s.get("secret_"+KEY);cache=rows
 }
 private fun read(now:Long):List<SharedTurn>{
  val current=s.get("secret_"+KEY)
  val rows=if(current==cipher)cache else {
   val a=JSONArray(s.secret(KEY).ifBlank{"[]"})
   (0 until a.length()).map{i->val o=a.getJSONObject(i);SharedTurn(o.getString("scope"),o.getString("config"),o.getString("sender"),o.getString("name"),o.getString("question"),o.getString("answer"),o.getLong("at"),o.optBoolean("portable",false),o.optBoolean("durable",false))}
  }
  cipher=current;cache=rows
  val recent=rows.filter{SharedConversationPolicy.retained(it.at,it.durable,now)}
  if(recent.size!=rows.size)save(recent)
  return recent
 }
 fun all(now:Long=System.currentTimeMillis())=synchronized(lock){read(now)}
 fun portableRows(now:Long=System.currentTimeMillis())=all(now).filter{it.portable}
 fun add(row:SharedTurn)=synchronized(lock){save((read(row.at)+row.copy(name=row.name.take(64),question=row.question.take(500),answer=row.answer.take(900))))}
 fun clearScope(scope:String)=synchronized(lock){save(read(System.currentTimeMillis()).filterNot{it.scope==scope})}
 fun clear()=synchronized(lock){save(emptyList())}
}
