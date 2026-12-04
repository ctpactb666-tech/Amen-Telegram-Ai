package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class BotDocumentPolicyTest{
 @Test fun explicitRequestOnly(){
  assertEquals("Что в файле?",BotDocumentPolicy.question("/amen_doc Что в файле?","AmenBot"))
  assertEquals("прочитай",BotDocumentPolicy.question("/amen_doc@AmenBot прочитай","amenbot"))
  assertNull(BotDocumentPolicy.question("/amen_doc@OtherBot прочитай","AmenBot"))
  assertNull(BotDocumentPolicy.question("прочитай файл","AmenBot"))
  assertNull(BotDocumentPolicy.question("/amen_doc","AmenBot"))
  assertFalse(BotDocumentPolicy.senderAllowed(123,456,true,false,false))
  assertFalse(BotDocumentPolicy.senderAllowed(-123,456,false,false,true))
  assertTrue(BotDocumentPolicy.senderAllowed(-123,456,false,false,false))
  assertTrue(BotDocumentPolicy.validPath("documents/file_12.docx"))
  assertFalse(BotDocumentPolicy.validPath("../secret"))
  assertFalse(BotDocumentPolicy.validPath("https://example.com/file"))
  assertFalse(BotDocumentPolicy.validPath("documents/%2e%2e"))
  assertFalse(BotDocumentPolicy.validSize(-1))
  assertFalse(BotDocumentPolicy.validSize(BotDocumentPolicy.MAX_BYTES+1))
  assertTrue(BotDocumentPolicy.validSize(BotDocumentPolicy.MAX_BYTES))
 }
}
