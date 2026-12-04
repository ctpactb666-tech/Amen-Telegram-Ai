package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class DocumentSharePolicyTest{
 @Test fun onlyExplicitContentShares(){
  val send="android.intent.action.SEND"
  assertTrue(DocumentShare.allowed(send,"application/pdf","content","provider"))
  assertFalse(DocumentShare.allowed(send,"application/pdf","file","provider"))
  assertFalse(DocumentShare.allowed(send,"application/pdf","https","provider"))
  assertFalse(DocumentShare.allowed(send,"application/pdf","content",""))
  assertFalse(DocumentShare.allowed(send,"application/octet-stream","content","provider"))
  assertFalse(DocumentShare.allowed("android.intent.action.SEND_MULTIPLE","text/plain","content","provider"))
 }
}
