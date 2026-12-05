package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ChatRuleTest{
 @Test fun damagedRuleCannotEnableRepliesOrFiles(){
  val blocked=WebChatRules.invalidRule()
  assertFalse(blocked.valid())
  assertFalse(blocked.openConversation())
  assertFalse(blocked.matches("Привет"))
  assertFalse(blocked.selected("scm"))
  assertFalse(blocked.selected("examples"))
  assertFalse(blocked.allowScm())
  assertFalse(blocked.canAutoSendDocument())
  assertFalse(blocked.canAutoImage())
 }
 @Test fun scopedManuals(){
  val r=ChatRule("scm","",setOf("scm"),true)
  assertTrue(r.allowScm());assertFalse(r.openConversation());assertFalse(r.selected("creator"))
 }
 @Test fun separateClientTopics(){
  val r=ChatRule("clients","компьютер, Windows",setOf("creator"),true)
  assertTrue(r.matches("Проблема с Windows"));assertFalse(r.matches("Расскажи анекдот"));assertFalse(r.allowScm())
  assertTrue(ChatRule().matches("Расскажи анекдот"))
 }
}
