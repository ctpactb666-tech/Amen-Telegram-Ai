package ru.amen.telegram

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal object ChatArtifactPolicy {
 data class Request(val kind:String,val prompt:String)
 private val pattern=Regex("""^\s*(?:создай|сделай|сгенерируй|подготовь|нарисовать|создать|сгенерировать|сделать|нарисуй|нарисуешь|нарисуете|сделаешь|создашь|create|generate|make)\s+(?:мне\s+)?(pdf|пдф|txt|текстовый файл|docx|word|документ word|xlsx|excel|таблицу excel|таблицу|pptx|powerpoint|презентацию powerpoint|презентацию|картинку|картину|изображение|рисунок|image|picture)(?:\s*[:—-]\s*|\s+)(.+)$""",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
 fun parse(query:String):Request?{
  val m=pattern.matchEntire(query.trim().replace(Regex("^можешь\\s+",RegexOption.IGNORE_CASE),"").trimEnd('?'))?:return null
  val kind=when(m.groupValues[1].lowercase(java.util.Locale.ROOT)){"pdf","пдф"->"pdf";"txt","текстовый файл"->"txt";"docx","word","документ word"->"docx";"xlsx","excel","таблицу excel","таблицу"->"xlsx";"pptx","powerpoint","презентацию powerpoint","презентацию"->"pptx";else->"image"}
  val prompt=m.groupValues[2].trim()
  return if(prompt.isNotBlank()&&prompt.length<=500)Request(kind,prompt) else null
 }
}

/** Encrypted local queue and bounded delivery ledger. A claimed request is never automatically retried. */
internal object ChatArtifactQueue {
 private const val KEY="web_artifact_queue_v1"
 private const val TTL=86400000L
 private var cachedCipher:String?=null
 private var cachedEntries:List<Entry> = emptyList()
 data class Entry(val id:String,val title:String,val kind:String,val prompt:String,val file:String,val at:Long,val peer:String="",val topic:String="",val route:String="",val delivery:String="ready",val sourceMid:Long=0L){val ready get()=file.isNotBlank()}
 @Synchronized fun all(s:Store):List<Entry>{
  val cipher=s.get("secret_"+KEY);val now=System.currentTimeMillis()
  if(cipher!=cachedCipher){
   val a=JSONArray(s.secret(KEY).ifBlank{"[]"})
   val parsed=(0 until a.length()).mapNotNull{i->runCatching{
   val o=a.getJSONObject(i)
   Entry(o.getString("id"),o.getString("title"),o.getString("kind"),o.getString("prompt"),o.getString("file"),o.getLong("at"),o.optString("peer"),o.optString("topic"),o.optString("route"),o.optString("delivery","ready"),o.optLong("sourceMid",0L))
   }.getOrNull()}.filter{validFile(it.kind,it.file)}
   cachedEntries=parsed;cachedCipher=cipher
  }
  cachedEntries=cachedEntries.filter{it.at in (now-TTL)..now}
  return cachedEntries
 }
 internal fun validFile(kind:String,file:String):Boolean{
  if(kind=="image"&&file.isBlank())return true
  val ext=file.substringAfterLast('.', "")
  return file.matches(Regex("amen-[a-f0-9]{8}\\.(pdf|txt|docx|xlsx|pptx|png|jpg|webp)"))&&(if(kind=="image")ext in listOf("png","jpg","webp") else kind in listOf("pdf","txt","docx","xlsx","pptx")&&ext==kind)
 }
 private fun save(s:Store,items:List<Entry>){
  val a=JSONArray()
  items.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("kind",it.kind).put("prompt",it.prompt).put("file",it.file).put("at",it.at).put("peer",it.peer).put("topic",it.topic).put("route",it.route).put("delivery",it.delivery).put("sourceMid",it.sourceMid))}
  s.saveSecret(KEY,a.toString(),true)
  cachedEntries=items.toList();cachedCipher=s.get("secret_"+KEY)
 }
 @Synchronized fun add(s:Store,title:String,kind:String,prompt:String,file:String,target:WebReplyPolicy.Target?=null,sourceMid:Long=0L):Entry{
  require(target==null||target.valid())
  require(validFile(kind,file))
  require(sourceMid>=0L&&(sourceMid==0L||target!=null))
  val items=all(s)
  check(target==null||sourceMid==0L||items.none{ArtifactDeliveryPolicy.sameSource(it,target,sourceMid)}){"Запрос уже зарегистрирован"}
  check(items.count{it.delivery!="submitted"}<20){"Очередь файлов заполнена"}
  val entry=Entry(UUID.randomUUID().toString(),title.take(120),kind,prompt.take(500),file,System.currentTimeMillis(),target?.peer.orEmpty(),target?.topic.orEmpty(),target?.route.orEmpty(),sourceMid=sourceMid)
  save(s,listOf(entry)+items.filter{it.delivery!="submitted"}+items.filter{it.delivery=="submitted"}.take(100));return entry
 }
 @Synchronized fun completeImage(s:Store,id:String,file:String){
  require(file.isNotBlank()&&validFile("image",file))
  val items=all(s);check(items.any{it.id==id&&it.kind=="image"&&!it.ready&&it.delivery!="generating"}){"Запрос уже обработан или истёк"}
  save(s,items.map{if(it.id==id)it.copy(file=file,delivery="ready") else it})
 }
 @Synchronized fun beginImage(s:Store,entry:Entry,target:WebReplyPolicy.Target,mid:Long):Boolean{
  val items=all(s);val current=items.firstOrNull{it.id==entry.id}?:return false
  if(current!=entry||!AutoImagePolicy.claimable(current,target,mid))return false
  save(s,items.map{if(it.id==entry.id)it.copy(delivery="generating") else it});return true
 }
 @Synchronized fun finishAutoImage(s:Store,id:String,file:String?):Entry?{
  require(file==null||file.isNotBlank()&&validFile("image",file))
  val items=all(s);val current=items.firstOrNull{it.id==id&&it.kind=="image"&&it.delivery=="generating"}?:return null
  val next=current.copy(file=file.orEmpty(),delivery=if(file==null)"generation-review" else "ready")
  save(s,items.map{if(it.id==id)next else it});return next
 }
 @Synchronized fun forSource(s:Store,target:WebReplyPolicy.Target,mid:Long):Entry?=all(s).firstOrNull{ArtifactDeliveryPolicy.sameSource(it,target,mid)}
 @Synchronized fun claim(s:Store,entry:Entry,target:WebReplyPolicy.Target,mid:Long):Boolean{
  val items=all(s);val current=items.firstOrNull{it.id==entry.id}?:return false
  if(current!=entry||!ArtifactDeliveryPolicy.claimable(current,target,mid))return false
  save(s,items.map{if(it.id==entry.id)it.copy(delivery="attempting") else it});return true
 }
 @Synchronized fun delivery(s:Store,id:String,state:String){
  require(state in listOf("submitted","uncertain","manual"))
  val items=all(s);save(s,items.map{if(it.id==id&&ArtifactDeliveryPolicy.transition(it.delivery,state))it.copy(delivery=state) else it})
 }
 @Synchronized fun remove(s:Store,id:String){save(s,all(s).filterNot{it.id==id})}
}
