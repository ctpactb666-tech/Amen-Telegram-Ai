package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebSetupReadinessTest{
 @Test fun startupUsesConsistentPriority(){
  assertEquals(WebSetupBlock.LOGIN,WebSetupReadiness.blocker(false,false,false,false,false))
  assertEquals(WebSetupBlock.PRIVACY,WebSetupReadiness.blocker(true,false,false,false,false))
  assertEquals(WebSetupBlock.CHATS,WebSetupReadiness.blocker(true,true,false,false,false))
  assertEquals(WebSetupBlock.MODELS,WebSetupReadiness.blocker(true,true,true,false,false))
  assertEquals(WebSetupBlock.PLATFORM,WebSetupReadiness.blocker(true,true,true,true,false))
  assertNull(WebSetupReadiness.blocker(true,true,true,true,true))
 }
 @Test fun rejectsDuplicateIdentityAndRoute(){
  val a=WebReplyPolicy.Target("-123","5","#-123_5")
  assertFalse(WebReplyPolicy.selectedTargetsReady(listOf(a,a.copy(route="#other"))))
  assertFalse(WebReplyPolicy.selectedTargetsReady(listOf(a,a.copy(topic="6"))))
  assertTrue(WebReplyPolicy.selectedTargetsReady(listOf(a,a.copy(topic="6",route="#-123_6"))))
  assertTrue(WebReplyPolicy.selectedTargetsReady(listOf(a)))
 }
}
