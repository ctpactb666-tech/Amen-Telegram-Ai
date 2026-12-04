package ru.amen.telegram
import org.json.JSONObject
import org.json.JSONArray
internal object WebDocumentInbox{
 private const val KEY="web_document_inbox_v1"
 private const val TTL=86400000L
 private var cachedCipher:String?=null
 private var cachedEntries:List<Entry> = emptyList()
 data class Request(val sender:String,val filename:String,val question:String)
 data class Entry(val target:WebReplyPolicy.Target,val title:String,val mid:Long,val sender:String,val filename:String,val question:String,val model:String,val at:Long){
  fun fresh(now:Long=System.currentTimeMillis())=at>0L&&at<=now&&now-at<TTL
  val id get()=target.peer+"|"+target.topic+"|"+mid
 }
 fun parse(cmd:String):Request?=runCatching{
  require(cmd.startsWith("@document:"))
  val sender=cmd.substringAfter(':').substringBefore(':')
  require(sender=="private"||sender.matches(Regex("[1-9][0-9]{0,18}")))
  val o=JSONObject(cmd.substringAfter(':').substringAfter(':'))
  val name=o.getString("name");val question=o.getString("question")
  require(name.length in 1..160&&name.none{it=='/'||it=='\\'||it.isISOControl()}&&DocumentText.format(name) in listOf("txt","docx","xlsx","pptx"))
  require(question.isNotBlank()&&question.length<=500&&!AssistancePolicy.blocked(question))
  Request(sender,name,question)
 }.getOrNull()
 @Synchronized fun all(s:Store):List<Entry>{
  val cipher=s.get("secret_"+KEY)
  if(cipher!=cachedCipher){
   val a=JSONArray(s.secret(KEY).ifBlank{"[]"})
   val parsed=(0 until a.length()).mapNotNull{index->runCatching{
   val o=a.getJSONObject(index);val target=WebReplyPolicy.Target(o.getString("peer"),o.getString("topic"),o.getString("route"))
   Entry(target,o.getString("title"),o.getLong("mid"),o.getString("sender"),o.getString("filename"),o.getString("question"),o.getString("model"),o.getLong("at"))
   }.getOrNull()}.filter{it.target.valid()&&it.mid>0&&ReplyModel.validName(it.model)}
   cachedEntries=parsed;cachedCipher=cipher
  }
  return cachedEntries.filter{it.fresh()}
 }
 private fun save(s:Store,items:List<Entry>){
  val a=JSONArray();items.forEach{e->a.put(JSONObject().put("peer",e.target.peer).put("topic",e.target.topic).put("route",e.target.route).put("title",e.title).put("mid",e.mid).put("sender",e.sender).put("filename",e.filename).put("question",e.question).put("model",e.model).put("at",e.at))}
  s.saveSecret(KEY,a.toString(),true)
  cachedEntries=items.toList();cachedCipher=s.get("secret_"+KEY)
 }
 @Synchronized fun add(s:Store,target:WebReplyPolicy.Target,title:String,mid:Long,request:Request,model:String):Boolean{
  require(target.valid()&&mid>0&&ReplyModel.validName(model))
  require(if(target.peer.startsWith("-"))request.sender!="private" else request.sender=="private")
  val items=all(s)
  if(items.size>=20||items.any{it.target==target&&it.mid==mid})return false
  save(s,listOf(Entry(target,title.take(120),mid,request.sender,request.filename,request.question,model,System.currentTimeMillis()))+items);return true
 }
 @Synchronized fun purge(s:Store):List<Entry>{
  val items=all(s)
  val rows=WebBookmarks(s).all().filter{it.enabled}.associateBy{it.target}
  val default=ReplyModel.webDefault(s);val rules=WebChatRules(s)
  val valid=items.filter{entry->eligible(entry,rows[entry.target],default,rules.get(entry.target))}
  if(cachedEntries.size!=valid.size)save(s,valid)
  return valid
 }
 private fun eligible(entry:Entry,row:WebBookmark?,default:String,rule:ChatRule)=entry.fresh()&&row!=null&&row.enabled&&row.target==entry.target&&row.model.ifBlank{default}==entry.model&&rule.readDocuments&&rule.openConversation()&&rule.matches(entry.question)
 @Synchronized fun available(s:Store,entry:Entry):Boolean=eligible(entry,WebBookmarks(s).all().firstOrNull{it.target==entry.target},ReplyModel.webDefault(s),WebChatRules(s).get(entry.target))&&all(s).any{it==entry}
 @Synchronized fun remove(s:Store,id:String){save(s,all(s).filterNot{it.id==id})}
 @Synchronized fun revoke(s:Store,target:WebReplyPolicy.Target,sender:String?=null){save(s,all(s).filterNot{it.target==target&&(sender==null||it.sender==sender)})}
}
