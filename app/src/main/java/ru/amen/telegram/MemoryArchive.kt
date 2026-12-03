package ru.amen.telegram

import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal object MemoryArchiveCrypto {
 const val MAX=16*1024*1024
 private val magic="AMENMEM1".toByteArray(Charsets.US_ASCII)
 private const val rounds=310000
 private fun cipher(mode:Int,password:CharArray,salt:ByteArray,iv:ByteArray):Cipher{
  require(password.size in 8..128){"Пароль: от 8 до 128 символов"}
  val spec=PBEKeySpec(password,salt,rounds,256)
  val key=try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}finally{spec.clearPassword()}
  return try{Cipher.getInstance("AES/GCM/NoPadding").apply{init(mode,SecretKeySpec(key,"AES"),GCMParameterSpec(128,iv));updateAAD(magic)}}finally{key.fill(0)}
 }
 fun seal(data:ByteArray,password:CharArray):ByteArray{
  require(data.size<=MAX-64){"Архив слишком большой"}
  val random=SecureRandom();val salt=ByteArray(16).also{random.nextBytes(it)};val iv=ByteArray(12).also{random.nextBytes(it)}
  return magic+salt+iv+cipher(Cipher.ENCRYPT_MODE,password,salt,iv).doFinal(data)
 }
 fun open(data:ByteArray,password:CharArray):ByteArray{
  require(data.size in 52..MAX&&data.copyOfRange(0,8).contentEquals(magic)){"Неизвестный формат архива"}
  return try{cipher(Cipher.DECRYPT_MODE,password,data.copyOfRange(8,24),data.copyOfRange(24,36)).doFinal(data.copyOfRange(36,data.size))}
  catch(e:javax.crypto.AEADBadTagException){throw IllegalArgumentException("Неверный пароль или архив повреждён")}
 }
 fun read(input:InputStream):ByteArray{
  val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
  while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=MAX){"Архив больше 16 МБ"};out.write(buffer,0,n)}
  return out.toByteArray()
 }
}
internal data class MemoryArchiveSummary(val contacts:Int,val aliases:Int,val personalReplies:Int,val examples:Int,val manuals:Int,val knowledge:Int,val conversations:Int,val bots:Int){
 val permanent:Int get()=contacts+aliases+personalReplies+examples+manuals+knowledge+bots
}
internal object MemoryArchive {
 fun summary(s:Store)=MemoryArchiveSummary(
  OwnerContactPolicy.parse(OwnerContacts(s).text()).size,
  ParticipantMemory(s).all().size,
  PrivateMemoryRules.parse(s.secret(PrivateMemoryRules.KEY)).size,
  LearningStore(s).examples().size,
  LearnedManuals(s).all().sumOf{it.rules.size},
  KnowledgeFolders.count(s),
  WebConversationArchive(s).portableRows().size,
  IgnoredBotPolicy.ids(s).size
 )
 fun operationLabel(s:Store,key:String):String{
  val stamp=s.get(key).toLongOrNull()?:return "Ещё не выполнено"
  return java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(stamp))
 }
 val plainKeys=KnowledgeFolder.entries.map{it.key}+listOf("style","public_facts","reply_tone","ignored_bot_ids","observed_bot_ids")
 val secretKeys=listOf("learning_examples","learned_manuals_v1","shared_learning_guidance_v1","participant_aliases_v1",OwnerContactPolicy.KEY,PrivateMemoryRules.KEY,WebConversationArchive.KEY)
 val flagKeys=listOf("participant_memory","owner_style_enabled","learning","learn_examples","public_examples","web_learning_cloud","reply_social_emoji","creator_manual_seed_v1","amen_product_manual_seed_v1","scm_customer_role_v1","scm_roles_corrected_v2","scm_roles_corrected_v3")
 fun export(s:Store,password:CharArray):ByteArray{
  LearnedManuals(s).all()
  val plain=JSONObject();plainKeys.forEach{plain.put(it,s.get(it))}
  val secret=JSONObject();secretKeys.filterNot{it==WebConversationArchive.KEY}.forEach{secret.put(it,s.secret(it))}
  val conversations=JSONArray();WebConversationArchive(s).portableRows().forEach{r->conversations.put(JSONObject().put("scope",r.scope).put("config",r.config).put("sender",r.sender).put("name",r.name).put("question",r.question).put("answer",r.answer).put("at",r.at).put("portable",true).put("durable",r.durable))}
  secret.put(WebConversationArchive.KEY,conversations.toString())
  val flags=JSONObject();flagKeys.forEach{flags.put(it,s.flag(it,it in listOf("participant_memory","learning","learn_examples","reply_social_emoji")))}
  val payload=JSONObject().put("version",3).put("plain",plain).put("secret",secret).put("flags",flags)
  val data=payload.toString().toByteArray(Charsets.UTF_8)
  return try{MemoryArchiveCrypto.seal(data,password)}finally{data.fill(0)}
 }
 internal fun validatedConversations(raw:String,now:Long):String{
  val rows=JSONArray(raw.ifBlank{"[]"});require(rows.length()<=SharedConversationPolicy.MAX_ROWS&&raw.toByteArray(Charsets.UTF_8).size<=SharedConversationPolicy.MAX_BYTES)
  val filtered=JSONArray()
  for(i in 0 until rows.length()){
   val o=rows.getJSONObject(i)
   require(o.getString("scope").matches(Regex("""-?[1-9][0-9]{0,18}\|(?:[1-9][0-9]{0,18})?""")))
   val sender=o.getString("sender");require(sender=="private"||sender.matches(Regex("[1-9][0-9]{0,18}")))
   require(o.getString("config").length in 1..2048&&o.getString("name").length<=64&&o.getString("question").length in 1..500&&o.getString("answer").length<=900)
   val at=o.getLong("at")
   if(o.optBoolean("portable",false)&&SharedConversationPolicy.retained(at,o.optBoolean("durable",false),now))filtered.put(o)
  }
  return filtered.toString()
 }
 fun restore(s:Store,bytes:ByteArray,password:CharArray){
  val decoded=MemoryArchiveCrypto.open(bytes,password)
  val payload=try{JSONObject(String(decoded,Charsets.UTF_8))}finally{decoded.fill(0)}
  require(payload.getInt("version") in 1..3){"Неподдерживаемая версия архива"}
  val p=payload.getJSONObject("plain");val e=payload.getJSONObject("secret");val f=payload.getJSONObject("flags")
  val plain=plainKeys.associateWith{p.optString(it,"").also{v->require(v.length<=100000);if(it=="ignored_bot_ids"||it=="observed_bot_ids")require(v.isBlank()||v.trim().split(Regex("[,;\\s]+")).all{id->id.matches(Regex("[1-9][0-9]{0,18}"))})}}
  val secret=secretKeys.associateWith{if(it==OwnerContactPolicy.KEY||it==PrivateMemoryRules.KEY||it==WebConversationArchive.KEY)e.optString(it,"") else e.getString(it)}.toMutableMap()
  secret[WebConversationArchive.KEY]=validatedConversations(secret.getValue(WebConversationArchive.KEY),System.currentTimeMillis())
  OwnerContactPolicy.parse(secret.getValue(OwnerContactPolicy.KEY))
  PrivateMemoryRules.parse(secret.getValue(PrivateMemoryRules.KEY))
  fun rows(key:String)=JSONArray(secret.getValue(key).ifBlank{"[]"})
  val aliases=rows("participant_aliases_v1");require(aliases.length()<=1000)
  val seen=mutableSetOf<String>()
  for(i in 0 until aliases.length()){
   val o=aliases.getJSONObject(i);val scope=o.getString("scope");val id=o.getString("participant")
   require(scope.matches(Regex("""-?[1-9][0-9]{0,18}\|(?:[1-9][0-9]{0,18})?"""))&&id.matches(Regex("[1-9][0-9]{0,18}"))&&ParticipantMemoryPolicy.validAlias(o.getString("alias"))&&o.getLong("updatedAt")>0&&seen.add(scope+"|"+id))
  }
  val examples=rows("learning_examples")
  for(i in 0 until examples.length()){val o=examples.getJSONObject(i);require(o.getString("id").isNotBlank()&&o.getString("prompt").length in 1..2000&&o.getString("answer").length in 1..4000)}
  val manuals=rows("learned_manuals_v1");require(manuals.length()<=40)
  for(i in 0 until manuals.length()){val o=manuals.getJSONObject(i);require(o.getString("id").isNotBlank()&&o.getString("title").isNotBlank());val rules=o.getJSONArray("rules");for(j in 0 until rules.length()){val r=rules.getJSONObject(j);require(r.getString("id").isNotBlank()&&r.getString("answer").isNotBlank());val q=r.getJSONArray("questions");for(k in 0 until q.length())q.getString(k)}}
  val flags=flagKeys.associateWith{if(it=="scm_roles_corrected_v2"||it=="scm_roles_corrected_v3")f.optBoolean(it,false) else f.getBoolean(it)}
  s.restoreMemoryArchive(plain,secret,flags)
 }
}
