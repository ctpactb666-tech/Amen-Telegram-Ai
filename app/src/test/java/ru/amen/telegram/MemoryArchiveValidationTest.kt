package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class MemoryArchiveValidationTest {
 private val now=SharedConversationPolicy.RETENTION+100000L
 private fun row(at:Long,portable:Boolean=true)=JSONObject().put("scope","-100|7").put("config","local.task").put("sender","123").put("name","Test").put("question","Привет").put("answer","Ответ").put("at",at).put("portable",portable)
 @Test fun preserveOnlyExplicitlyPortableUnexpiredRows(){
  val raw=JSONArray().put(row(now-1000)).put(row(now-2000,false)).put(row(now-SharedConversationPolicy.RETENTION-1)).toString()
  val password="example-pass".toCharArray()
  val encrypted=MemoryArchiveCrypto.seal(raw.toByteArray(Charsets.UTF_8),password)
  val restored=String(MemoryArchiveCrypto.open(encrypted,password),Charsets.UTF_8)
  val result=JSONArray(MemoryArchive.validatedConversations(restored,now))
  assertEquals(1,result.length());assertEquals(now-1000,result.getJSONObject(0).getLong("at"))
 }
 @Test fun durableRowsRemainAfterSevenDays(){
  val old=now-SharedConversationPolicy.RETENTION-1
  val raw=JSONArray().put(row(old).put("durable",true)).put(row(old)).toString()
  val restored=JSONArray(MemoryArchive.validatedConversations(raw,now))
  assertEquals(1,restored.length());assertTrue(restored.getJSONObject(0).getBoolean("durable"))
 }
 @Test fun rejectInvalidScope(){
  val raw=JSONArray().put(row(now).put("scope","other chat")).toString()
  assertTrue(runCatching{MemoryArchive.validatedConversations(raw,now)}.isFailure)
 }
}
