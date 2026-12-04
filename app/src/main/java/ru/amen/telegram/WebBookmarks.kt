package ru.amen.telegram

import org.json.JSONArray
import org.json.JSONObject

/** Only manually selected destination metadata, never messages or authorization material. */
data class WebBookmark(val target:WebReplyPolicy.Target,val title:String,val model:String="",val enabled:Boolean=true)
class WebBookmarks(private val s:Store){
 companion object{const val LIMIT=50;private const val KEY="web_saved_bookmarks_v1"}
 private var cachedCipher:String?=null
 private var cachedRows:List<WebBookmark> = emptyList()
 @Synchronized fun all():List<WebBookmark>{
  val cipher=s.get("secret_"+KEY)
  if(cipher==cachedCipher)return cachedRows
  val raw=s.secret(KEY)
  if(raw.isBlank()){cachedCipher=cipher;cachedRows=emptyList();return cachedRows}
  val rows=JSONArray(raw)
  val parsed=(0 until minOf(rows.length(),LIMIT)).mapNotNull{i->runCatching{
   val o=rows.getJSONObject(i)
   val target=WebReplyPolicy.Target(o.getString("peer"),o.getString("topic"),o.getString("route"))
   val title=o.getString("title")
   val model=o.optString("model")
   if(!target.valid()||title.isBlank()||title.length>120||model.isNotBlank()&&!WebModelChoice.valid(model))null
   else WebBookmark(target,title,model,o.optBoolean("enabled",true))
  }.getOrNull()}.distinctBy{it.target}
  cachedCipher=cipher;cachedRows=parsed
  return parsed
 }
 @Synchronized fun save(rows:List<WebBookmark>){
  require(rows.size<=LIMIT&&rows.all{it.target.valid()&&it.title.isNotBlank()&&it.title.length<=120&&(it.model.isBlank()||WebModelChoice.valid(it.model))})
  val a=JSONArray()
  rows.distinctBy{it.target}.forEach{row->a.put(JSONObject().put("peer",row.target.peer).put("topic",row.target.topic).put("route",row.target.route).put("title",row.title).put("model",row.model).put("enabled",row.enabled))}
  s.saveSecret(KEY,a.toString(),true)
 }
 fun updateModel(peer:String,topic:String?,model:String){
  require(model.isBlank()||WebModelChoice.valid(model))
  val rows=all()
  require(rows.any{it.target.peer==peer&&(topic==null||it.target.topic==topic)})
  save(rows.map{if(it.target.peer==peer&&(topic==null||it.target.topic==topic))it.copy(model=model) else it})
 }
 fun setEnabled(peer:String,topic:String,enabled:Boolean){
  val rows=all()
  require(rows.any{it.target.peer==peer&&it.target.topic==topic})
  save(rows.map{if(it.target.peer==peer&&it.target.topic==topic)it.copy(enabled=enabled) else it})
  if(!enabled)rows.filter{it.target.peer==peer&&it.target.topic==topic}.forEach{WebDocumentInbox.revoke(s,it.target)}
 }
 fun remove(peer:String,topic:String?){val rows=all();val removed=rows.filter{it.target.peer==peer&&(topic==null||it.target.topic==topic)};save(rows-removed.toSet());removed.forEach{WebChatRules(s).remove(it.target);WebDocumentInbox.revoke(s,it.target)}}
 fun clear(){s.saveSecret(KEY,"",true);WebDocumentInbox.purge(s)}
}
