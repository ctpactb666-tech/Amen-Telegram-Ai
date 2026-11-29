package ru.amen.telegram
import android.util.Base64
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.security.SecureRandom
import java.security.MessageDigest
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.concurrent.TimeUnit

class RootPro(private val s:Store){
 companion object {
  const val WALLET="UQDfPEJUhKiUbAcbsuy-PpHwZgDRbd-3CEhW6JOC8cCQX5DV"
  const val PRICE=10000000000L
  private val lock=Any()
  const val ONLINE_SALES_ENABLED=false
  fun configured()=ONLINE_SALES_ENABLED&&BuildConfig.ROOT_LICENSE_URL.startsWith("https://")&&BuildConfig.ROOT_LICENSE_PUBLIC_KEY.isNotBlank()
  private fun random()=ByteArray(32).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it.toInt() and 255)}
  private fun digest(v:String)=MessageDigest.getInstance("SHA-256").digest(v.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)}
 }
 private fun credential():String=synchronized(lock){
  val existing=s.secret("root_install_credential")
  if(existing.matches(Regex("[a-f0-9]{64}")))existing else random().also{s.saveSecret("root_install_credential",it)}
 }
 private fun request(path:String,data:JSONObject,credential:String):JSONObject{
  check(configured()){"Сервер лицензий не настроен"}
  val url=URL(BuildConfig.ROOT_LICENSE_URL.trimEnd('/')+path)
  require(url.protocol=="https"&&url.userInfo==null)
  val c=url.openConnection() as HttpsURLConnection
  try{
   c.instanceFollowRedirects=false;c.connectTimeout=15000;c.readTimeout=25000;c.requestMethod="POST";c.doOutput=true
   c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Authorization","Bearer "+credential)
   c.outputStream.use{it.write(data.toString().toByteArray(Charsets.UTF_8))}
   val code=c.responseCode
   check(code in 200..299){"Сервер не подтвердил операцию (HTTP "+code+")"}
   val response=c.inputStream.bufferedReader().use{it.readText()}
   require(response.length<32768)
   return JSONObject(response)
  }finally{c.disconnect()}
 }
 fun status():String{
  val secret=credential();val nonce=random()
  val o=request("/v1/status",JSONObject().put("nonce",nonce),secret)
  val payload=o.getString("payload");val parts=payload.split("|")
  val publicKey=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(BuildConfig.ROOT_LICENSE_PUBLIC_KEY,Base64.DEFAULT)))
  val signature=Signature.getInstance("SHA256withRSA")
  signature.initVerify(publicKey);signature.update(payload.toByteArray(Charsets.UTF_8))
  check(signature.verify(Base64.decode(o.getString("signature"),Base64.DEFAULT))){"Подпись лицензии недействительна"}
  val now=System.currentTimeMillis()/1000
  check(parts.size==5&&parts[0]=="AMEN-ROOT-V1"&&parts[1]==digest(secret)&&parts[2]==nonce&&parts[3] in listOf("paid","owner","none")&&parts[4].toLongOrNull()?.let{it in now..(now+360)}==true){"Лицензия не соответствует запросу"}
  return parts[3]
 }
 fun invoice():String{
  val o=request("/v1/invoice",JSONObject(),credential())
  val id=o.getString("invoice")
  check(o.getString("wallet")==WALLET&&o.getLong("amount_nano")==PRICE&&id.matches(Regex("AMEN-[a-f0-9]{32}"))&&o.getLong("expires")>System.currentTimeMillis()/1000){"Некорректный счёт"}
  s.putDurable("root_invoice",id);s.putDurable("root_invoice_expires",o.getLong("expires").toString());return id
 }
 fun currentInvoice():String{
  val o=request("/v1/current_invoice",JSONObject(),credential())
  if(o.isNull("invoice")){s.putDurable("root_invoice","");s.putDurable("root_invoice_expires","0");return ""}
  val id=o.getString("invoice")
  check(o.getString("wallet")==WALLET&&o.getLong("amount_nano")==PRICE&&id.matches(Regex("AMEN-[a-f0-9]{32}"))&&o.getLong("expires")>System.currentTimeMillis()/1000){"Некорректный счёт"}
  s.putDurable("root_invoice",id);s.putDurable("root_invoice_expires",o.getLong("expires").toString());return id
 }
 fun paymentUri():String{
  val id=s.get("root_invoice")
  val expiry=s.get("root_invoice_expires").toLongOrNull()?:0
  require(configured()&&id.matches(Regex("AMEN-[a-f0-9]{32}"))&&expiry>System.currentTimeMillis()/1000){"Счёт истёк. Получи новый."}
  return "ton://transfer/"+WALLET+"?amount="+PRICE+"&text="+id+"&exp="+expiry
 }
 fun verify(tx:String):String{
  require(tx.length in 40..100){"Введи хеш транзакции"}
  val id=s.get("root_invoice");require(id.matches(Regex("AMEN-[a-f0-9]{32}"))){"Сначала получи счёт"}
  request("/v1/verify",JSONObject().put("invoice",id).put("tx",tx.trim()),credential())
  return status()
 }
 fun activateOwner(code:String):String{
  require(code.length in 32..128){"Нужен код владельца с сервера"}
  request("/v1/owner",JSONObject().put("code",code),credential());return status()
 }
 fun diagnostics(context:android.content.Context):String{
  check(ManualRootLicense(s).active()||(configured()&&status() in listOf("paid","owner"))){"Root PRO не активирован"}
  s.putDurable("root_verified_at","")
  val f=java.io.File.createTempFile("root-check-",".txt",context.cacheDir)
  try{
   val process=try{ProcessBuilder("su","-c","id -u; if command -v magisk >/dev/null 2>&1; then magisk -v; else echo Magisk-not-detected; fi; cat /proc/loadavg; cat /proc/meminfo | head -n 3").redirectErrorStream(true).redirectOutput(f).start()}catch(e:java.io.IOException){error("Root недоступен: su не найден или запуск запрещён") }
   if(!process.waitFor(20,TimeUnit.SECONDS)){process.destroyForcibly();error("Root не подтверждён: запрос разрешения истёк")}
   val lines=f.bufferedReader().use{it.lineSequence().take(8).map{line->line.take(200)}.toList()}
   check(process.exitValue()==0&&lines.firstOrNull()?.trim()=="0"){"Root не предоставлен"}
   s.putDurable("root_verified_at",System.currentTimeMillis().toString());s.log("Root PRO: подтверждён доступ UID 0")
   return "Root подтверждён (UID 0)\n"+lines.drop(1).joinToString("\n")
  }finally{f.delete()}
 }
}
