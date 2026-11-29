package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

data class KnownChat(val id:Long,val label:String,val group:Boolean,val forum:Boolean,val topic:Long=0,val topicLabel:String="")
object ChatAccess {
 fun allowed(groupEnabled:Boolean,forum:Boolean,topic:Long,allowedTopics:Set<Long>):Boolean=
    groupEnabled&&(!forum||(topic>0&&topic in allowedTopics))
}
class ChatDirectory(private val s:Store,token:String){
 private val namespace=MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}
 private val catalog="directory_"+namespace
 private fun key(c:KnownChat)="allow_"+namespace+"_"+c.id+"_"+c.topic
 fun all():List<KnownChat> = synchronized(lock){
  val a=JSONArray(s.get(catalog,"[]"))
  (0 until a.length()).map{val o=a.getJSONObject(it);KnownChat(o.getLong("id"),o.getString("label"),o.getBoolean("group"),o.getBoolean("forum"),o.optLong("topic"),o.optString("topicLabel"))}
 }
 fun remember(c:KnownChat)=synchronized(lock){
  val old=all();val existing=old.find{it.id==c.id&&it.topic==c.topic}
  val merged=if(c.topic>0&&c.topicLabel.isBlank()&&existing!=null)c.copy(topicLabel=existing.topicLabel) else c
  if(existing==merged)return@synchronized
  val a=JSONArray()
  (listOf(merged)+old.filterNot{it.id==c.id&&it.topic==c.topic}).forEach{v->
   a.put(JSONObject().put("id",v.id).put("label",v.label).put("group",v.group).put("forum",v.forum).put("topic",v.topic).put("topicLabel",v.topicLabel))
  }
  s.put(catalog,a.toString())
 }
 fun removeGroup(id:Long)=synchronized(lock){
  val old=all();old.filter{it.group&&it.id==id}.forEach{set(it,false)}
  val a=JSONArray()
  old.filterNot{it.group&&it.id==id}.forEach{v->a.put(JSONObject().put("id",v.id).put("label",v.label).put("group",v.group).put("forum",v.forum).put("topic",v.topic).put("topicLabel",v.topicLabel))}
  s.put(catalog,a.toString())
 }
 fun enabled(c:KnownChat)=s.flag(key(c))
 fun set(c:KnownChat,enabled:Boolean)=s.setFlag(key(c),enabled)
 fun groupAllowed(id:Long,forum:Boolean,topic:Long):Boolean{
  val base=KnownChat(id,"",true,forum)
  val topics=if(forum&&topic>0&&enabled(base.copy(topic=topic)))setOf(topic) else emptySet()
  return ChatAccess.allowed(enabled(base),forum,topic,topics)
 }
 fun privateAllowed(id:Long)=enabled(KnownChat(id,"",false,false))
 companion object{private val lock=Any()}
}
object GreetingPolicy{
 fun reply(text:String):String?{
  val normalized=text.trim().lowercase(Locale.ROOT).replace('ё','е').replace(Regex("[☀️😊👋]+$"),"").trimEnd('!','.','?', ' ').trim()
  return when(normalized){
   "доброе утро","всем доброе утро","доброе утро всем","доброго утра","всем доброго утра"->"Доброе утро!"
   "добрый день","всем добрый день","добрый день всем"->"Добрый день!"
   "добрый вечер","всем добрый вечер","добрый вечер всем"->"Добрый вечер!"
   "всем привет","привет всем","привет","здравствуйте"->"Привет!"
   "спокойной ночи","всем спокойной ночи","доброй ночи"->"Спокойной ночи!"
   else->null
  }
 }
}
