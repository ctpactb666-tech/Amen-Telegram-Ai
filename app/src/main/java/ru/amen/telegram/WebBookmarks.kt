package ru.amen.telegram

import org.json.JSONArray
import org.json.JSONObject

/** Only manually selected destination metadata, never messages or authorization material. */
data class WebBookmark(val target:WebReplyPolicy.Target,val title:String,val model:String="",val enabled:Boolean=true)
class WebBookmarks(private val s:Store){
 companion object{const val LIMIT=50;private const val KEY="web_saved_bookmarks_v1"}
 fun all():List<WebBookmark>{
  val raw=s.secret(KEY)
  if(raw.isBlank())return emptyList()
  val rows=JSONArray(raw)
  return (0 until minOf(rows.length(),LIMIT)).mapNotNull{i->runCatching{
   val o=rows.getJSONObject(i)
   val target=WebReplyPolicy.Target(o.getString("peer"),o.getString("topic"),o.getString("route"))
   val title=o.getString("title")
   val model=o.optString("model")
   if(!target.valid()||title.isBlank()||title.length>120||model.isNotBlank()&&!ReplyModel.validName(model))null
   else WebBookmark(target,title,model,o.optBoolean("enabled",true))
  }.getOrNull()}.distinctBy{it.target}
 }
 fun save(rows:List<WebBookmark>){
  require(rows.size<=LIMIT&&rows.all{it.target.valid()&&it.title.isNotBlank()&&it.title.length<=120&&(it.model.isBlank()||ReplyModel.validName(it.model))})
  val a=JSONArray()
  rows.distinctBy{it.target}.forEach{row->a.put(JSONObject().put("peer",row.target.peer).put("topic",row.target.topic).put("route",row.target.route).put("title",row.title).put("model",row.model).put("enabled",row.enabled))}
  s.saveSecret(KEY,a.toString(),true)
 }
 fun updateModel(peer:String,topic:String?,model:String){
  require(model.isBlank()||ReplyModel.validName(model))
  val rows=all()
  require(rows.any{it.target.peer==peer&&(topic==null||it.target.topic==topic)})
  save(rows.map{if(it.target.peer==peer&&(topic==null||it.target.topic==topic))it.copy(model=model) else it})
 }
 fun setEnabled(peer:String,topic:String,enabled:Boolean){
  val rows=all()
  require(rows.any{it.target.peer==peer&&it.target.topic==topic})
  save(rows.map{if(it.target.peer==peer&&it.target.topic==topic)it.copy(enabled=enabled) else it})
 }
 fun remove(peer:String,topic:String?){save(all().filterNot{it.target.peer==peer&&(topic==null||it.target.topic==topic)})}
 fun clear(){s.saveSecret(KEY,"",true)}
}
