package ru.amen.telegram
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.util.Base64

object LicenseSignature {
 private val encoder=Base64.getUrlEncoder().withoutPadding()
 private val decoder=Base64.getUrlDecoder()
 private fun payload(target:String,serial:String):String{
  require(target.matches(Regex("[a-f0-9]{64}"))&&serial.matches(Regex("[a-f0-9]{32}")))
  return "AMEN-OFFLINE-V1|"+target+"|"+serial+"|permanent"
 }
 fun sign(key:PrivateKey,target:String,serial:String):String{
  val bytes=payload(target,serial).toByteArray(Charsets.UTF_8)
  val sig=Signature.getInstance("SHA256withRSA")
  sig.initSign(key);sig.update(bytes)
  return encoder.encodeToString(bytes)+"."+encoder.encodeToString(sig.sign())
 }
 fun verify(key:PublicKey,code:String,target:String):Boolean=runCatching{
  if(code.length>4096||!target.matches(Regex("[a-f0-9]{64}")))return@runCatching false
  val parts=code.trim().split(".")
  if(parts.size!=2)return@runCatching false
  val bytes=decoder.decode(parts[0])
  val fields=String(bytes,Charsets.UTF_8).split("|")
  if(fields.size!=4||fields[0]!="AMEN-OFFLINE-V1"||fields[1]!=target||!fields[2].matches(Regex("[a-f0-9]{32}"))||fields[3]!="permanent")return@runCatching false
  val sig=Signature.getInstance("SHA256withRSA");sig.initVerify(key);sig.update(bytes)
  sig.verify(decoder.decode(parts[1]))
 }.getOrDefault(false)
}
