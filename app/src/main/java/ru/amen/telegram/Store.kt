package ru.amen.telegram
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject
class Store(context: Context) {
 private val prefs=context.applicationContext.getSharedPreferences("amen",Context.MODE_PRIVATE)
 fun get(k:String,d:String="")=prefs.getString(k,d)?:d
 fun put(k:String,v:String){prefs.edit().putString(k,v).apply()}
 fun putDurable(k:String,v:String){check(prefs.edit().putString(k,v).commit()){"Не удалось сохранить состояние"}}
 fun saveSchedule(enabled:Boolean,from:String?,to:String?)=synchronized(lock){
 val edit=prefs.edit().putBoolean("activity_schedule",enabled)
 if(from!=null&&to!=null)edit.putString("activity_from",from).putString("activity_to",to)
 check(edit.commit()){"Не удалось сохранить расписание"}
 }
 data class Schedule(val enabled:Boolean,val from:String,val to:String,val pause:Long)
 fun schedule()=synchronized(lock){Schedule(flag("activity_schedule"),get("activity_from","09:00"),get("activity_to","23:00"),get("activity_pause_until").toLongOrNull()?:0L)}
 fun flag(k:String,d:Boolean=false)=prefs.getBoolean(k,d)
 fun setFlag(k:String,v:Boolean){prefs.edit().putBoolean(k,v).apply()}
 private fun key():SecretKey=synchronized(lock){
 val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
 (ks.getKey("amen_v1",null) as? SecretKey)?:KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
 init(KeyGenParameterSpec.Builder("amen_v1",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
 }.generateKey()
 }
 fun secret(k:String):String {
 val raw=get("secret_"+k);if(raw.isBlank())return ""
 val parts=raw.split(":");val c=Cipher.getInstance("AES/GCM/NoPadding")
 c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));c.updateAAD(k.toByteArray())
 return String(c.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),Charsets.UTF_8)
 }
 fun saveSecret(k:String,v:String,durable:Boolean=false){
 if(v.isBlank()){val edit=prefs.edit().remove("secret_"+k);if(durable)check(edit.commit()){"Не удалось сохранить состояние"} else edit.apply();return}
 val c=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key());updateAAD(k.toByteArray())}
 val encrypted=Base64.encodeToString(c.iv,Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(v.toByteArray()),Base64.NO_WRAP)
 if(durable)putDurable("secret_"+k,encrypted) else put("secret_"+k,encrypted)
 }
 internal fun restoreMemoryArchive(plain:Map<String,String>,secret:Map<String,String>,flags:Map<String,Boolean>)=synchronized(lock){
  require(plain.keys==MemoryArchive.plainKeys.toSet()&&secret.keys==MemoryArchive.secretKeys.toSet()&&flags.keys==MemoryArchive.flagKeys.toSet())
  val edit=prefs.edit()
  plain.forEach{(k,v)->edit.putString(k,v)}
  secret.forEach{(k,v)->
   if(v.isBlank())edit.remove("secret_"+k) else{
    val c=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key());updateAAD(k.toByteArray())}
    val encrypted=Base64.encodeToString(c.iv,Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(v.toByteArray()),Base64.NO_WRAP)
    edit.putString("secret_"+k,encrypted)
   }
  }
  flags.forEach{(k,v)->edit.putBoolean(k,v)}
  check(edit.commit()){"Не удалось восстановить память"}
 }
 fun repliesToday():Long=synchronized(lock){val day=java.time.LocalDate.now().toString();if(get("reply_day")==day)get("reply_count").toLongOrNull()?:0L else 0L}
 fun log(v:String)=synchronized(lock){
 if(HistoryCategory.confirmed(v)){val day=java.time.LocalDate.now().toString();val count=if(get("reply_day")==day)get("reply_count").toLongOrNull()?:0L else 0L;prefs.edit().putString("reply_day",day).putString("reply_count",(count+1).toString()).apply()}
 val old=JSONArray(get("history","[]"));val a=JSONArray().put(JSONObject().put("time",System.currentTimeMillis()).put("event",v))
 for(i in 0 until minOf(old.length(),199))a.put(old.getJSONObject(i));put("history",a.toString())
 }
 fun history():List<JSONObject> = JSONArray(get("history","[]")).let{a->(0 until a.length()).map{a.getJSONObject(it)}}
 fun chats()=get("chats").lines().map{it.trim()}.filter{it.matches(Regex("-?\\d+"))}.toSet()
 companion object{private val lock=Any()}
}