package ru.amen.telegram

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

/** Signed metadata backup. No private key, activation codes or wallet credentials. */
object LicenseBackup {
 const val MAX_BYTES=24*1024*1024
 private const val FORMAT="AMEN-LEDGER-BACKUP-V1"
 fun write(output:OutputStream,rows:List<IssuedLicense>,issuer:ManualRootLicense){
  require(rows.size<=50000)
  val records=JSONArray()
  rows.forEach{r->records.put(JSONObject().put("target",r.target).put("serial",r.serial).put("payment",r.payment?:JSONObject.NULL).put("created",r.created))}
  val payload=JSONObject().put("format",FORMAT).put("records",records).toString().toByteArray(Charsets.UTF_8)
  val signature=issuer.signBackup(payload)
  val envelope=JSONObject().put("payload",Base64.encodeToString(payload,Base64.NO_WRAP)).put("signature",Base64.encodeToString(signature,Base64.NO_WRAP)).toString().toByteArray(Charsets.UTF_8)
  require(envelope.size<=MAX_BYTES)
  output.write(envelope);output.flush()
 }
 fun read(input:InputStream,issuer:ManualRootLicense):List<IssuedLicense>{
  check(issuer.issuerReady()){"Подключи ключ администратора"}
  val out=java.io.ByteArrayOutputStream()
  val buffer=ByteArray(8192)
  while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=MAX_BYTES){"Файл слишком большой"};out.write(buffer,0,n)}
  val envelope=JSONObject(out.toString("UTF-8"))
  val payload=Base64.decode(envelope.getString("payload"),Base64.DEFAULT)
  val signature=Base64.decode(envelope.getString("signature"),Base64.DEFAULT)
  check(issuer.verifyBackup(payload,signature)){"Подпись резервной копии недействительна"}
  val root=JSONObject(String(payload,Charsets.UTF_8))
  require(root.getString("format")==FORMAT)
  val rows=root.getJSONArray("records")
  require(rows.length()<=50000)
  val result=(0 until rows.length()).map{i->
   val r=rows.getJSONObject(i)
   val target=r.getString("target");val serial=r.getString("serial");val payment=if(r.isNull("payment"))null else r.getString("payment")
   val created=r.getLong("created")
   require(target.matches(Regex("[a-f0-9]{64}"))&&serial.matches(Regex("[a-f0-9]{32}"))&&created>0&& (payment==null||LicenseLedgerPolicy.paymentHash(payment)==payment)){"Недействительная запись"}
   IssuedLicense(target,serial,payment,created)
  }
  require(result.map{it.target}.distinct().size==result.size&&result.map{it.serial}.distinct().size==result.size)
  val paid=result.mapNotNull{it.payment};require(paid.distinct().size==paid.size)
  return result
 }
}
