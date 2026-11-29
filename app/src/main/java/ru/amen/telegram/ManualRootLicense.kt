package ru.amen.telegram
import android.content.Context
import android.util.Base64
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.RSAPublicKeySpec

/** Offline issuer: private key is imported by the real administrator, never bundled in an APK. */
class ManualRootLicense(private val s:Store){
 companion object {
  const val CONTACT="https://t.me/Ivan_Amen"
  const val SALES_ENABLED=false
  private val lock=Any()
  private fun hex(bytes:ByteArray)=bytes.joinToString(""){"%02x".format(it.toInt() and 255)}
  private fun digest(v:String)=hex(MessageDigest.getInstance("SHA-256").digest(v.toByteArray(Charsets.UTF_8)))
  private fun publicKey()=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(BuildConfig.ROOT_LICENSE_PUBLIC_KEY,Base64.DEFAULT)))
  fun configured()=SALES_ENABLED&&BuildConfig.ROOT_LICENSE_PUBLIC_KEY.isNotBlank()
 }
 fun installation():String=synchronized(lock){
  val current=s.secret("offline_root_install")
  val secret=if(current.matches(Regex("[a-f0-9]{64}")))current else hex(ByteArray(32).also{SecureRandom().nextBytes(it)}).also{s.saveSecret("offline_root_install",it)}
  digest(secret)
 }
 fun requestCode()="AMEN-REQUEST-V1:"+installation()
 private fun verify(code:String,target:String):Boolean=runCatching{
  if(code.length>4096)return false
  val parts=code.trim().split(".")
  if(parts.size!=2)return false
  val payload=String(Base64.decode(parts[0],Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),Charsets.UTF_8)
  val fields=payload.split("|")
  if(fields.size!=4||fields[0]!="AMEN-OFFLINE-V1"||fields[1]!=target||!fields[2].matches(Regex("[a-f0-9]{32}"))||fields[3]!="permanent")return false
  val sig=Signature.getInstance("SHA256withRSA")
  sig.initVerify(publicKey());sig.update(payload.toByteArray(Charsets.UTF_8))
  sig.verify(Base64.decode(parts[1],Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
 }.getOrDefault(false)
 fun active()=configured()&&verify(s.get("offline_root_license"),installation())
 fun activate(code:String){
  check(configured()){"Активация пока закрыта"}
  require(verify(code,installation())){"Ключ недействителен или выдан для другой установки"}
  s.putDurable("offline_root_license",code.trim())
 }
 private fun issuerKey(raw:String):RSAPrivateCrtKey{
  val pem=raw.replace("-----BEGIN PRIVATE KEY-----","").replace("-----END PRIVATE KEY-----","").filterNot{it.isWhitespace()}
  val key=KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Base64.decode(pem,Base64.DEFAULT))) as? RSAPrivateCrtKey?:error("Нужен закрытый RSA-ключ PKCS#8")
  require(key.modulus.bitLength()>=3072){"Нужен RSA 3072 или больше"}
  val derived=KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(key.modulus,key.publicExponent))
  require(MessageDigest.isEqual(derived.encoded,publicKey().encoded)){"Ключ не соответствует публичному ключу этой сборки"}
  return key
 }
 fun issuerReady()=runCatching{issuerKey(s.secret("offline_root_issuer"));true}.getOrDefault(false)
 fun importIssuer(raw:String){issuerKey(raw);s.saveSecret("offline_root_issuer",raw.trim())}
 fun removeIssuer(){s.saveSecret("offline_root_issuer","")}
 fun signBackup(payload:ByteArray):ByteArray{
  require(payload.size<=16*1024*1024)
  val sig=Signature.getInstance("SHA256withRSA")
  sig.initSign(issuerKey(s.secret("offline_root_issuer")))
  sig.update("AMEN-LEDGER-BACKUP-V1\n".toByteArray(Charsets.UTF_8));sig.update(payload)
  return sig.sign()
 }
 fun verifyBackup(payload:ByteArray,signature:ByteArray):Boolean=runCatching{
  if(payload.size>16*1024*1024||signature.size !in 384..1024)return false
  val sig=Signature.getInstance("SHA256withRSA")
  sig.initVerify(publicKey());sig.update("AMEN-LEDGER-BACKUP-V1\n".toByteArray(Charsets.UTF_8));sig.update(payload);sig.verify(signature)
 }.getOrDefault(false)
 fun newSerial()=hex(ByteArray(16).also{SecureRandom().nextBytes(it)})
 fun issue(request:String,serial:String):String{
  val target=LicenseLedgerPolicy.target(request)?:error("Неверный код запроса покупателя")
  require(serial.matches(Regex("[a-f0-9]{32}")))
  val key=issuerKey(s.secret("offline_root_issuer"))
  val payload="AMEN-OFFLINE-V1|"+target+"|"+serial+"|permanent"
  val sig=Signature.getInstance("SHA256withRSA");sig.initSign(key);sig.update(payload.toByteArray(Charsets.UTF_8))
  val flags=Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
  val code=Base64.encodeToString(payload.toByteArray(Charsets.UTF_8),flags)+"."+Base64.encodeToString(sig.sign(),flags)
  check(verify(code,target)){"Ошибка подписи"}
  return code
 }
}
