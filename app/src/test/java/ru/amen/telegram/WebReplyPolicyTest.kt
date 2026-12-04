package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebReplyPolicyTest {
 @Test fun previewAgeIsExplicit(){
  assertTrue(WebReplyPolicy.previewFresh(1000L,5000L))
  assertFalse(WebReplyPolicy.previewFresh(1000L,5001L))
  assertFalse(WebReplyPolicy.previewFresh(0L,1000L))
  assertFalse(WebReplyPolicy.previewFresh(2000L,1000L))
 }

 @Test fun selectedPrivateChatsDoNotRequireGroup(){
  val a=WebReplyPolicy.Target("123","","#123")
  val b=WebReplyPolicy.Target("124","","#124")
  val g=WebReplyPolicy.Target("-125","7","#-125_7")
  assertTrue(WebReplyPolicy.selectedTargetsReady(listOf(a)))
  assertTrue(WebReplyPolicy.selectedTargetsReady(listOf(a,b)))
  assertTrue(WebReplyPolicy.selectedTargetsReady(listOf(a,g)))
  assertFalse(WebReplyPolicy.selectedTargetsReady(emptyList()))
  assertFalse(WebReplyPolicy.selectedTargetsReady(listOf(a,a)))
  assertNull(WebReplyPolicy.nextSelectedTarget(a,listOf(a)))
  assertEquals(b,WebReplyPolicy.nextSelectedTarget(a,listOf(a,b)))
  assertEquals(a,WebReplyPolicy.nextSelectedTarget(b,listOf(a,b)))
  assertEquals(g,WebReplyPolicy.nextSelectedTarget(a,listOf(a,g)))
  assertEquals(b,WebReplyPolicy.nextSelectedTarget(g,listOf(g,a,b),b))
  assertEquals(g,WebReplyPolicy.nextSelectedTarget(b,listOf(g,a,b),returnTo=g))
  assertEquals(a,WebReplyPolicy.nextSelectedTarget(g,listOf(g,a),b))
 }
 @Test fun automaticSendBudget(){
  assertEquals(0L,WebReplyPolicy.autoSendWait(1000L,0L))
  assertEquals(10000L,WebReplyPolicy.autoSendWait(20000L,20000L))
  assertEquals(5000L,WebReplyPolicy.autoSendWait(25000L,20000L))
  assertEquals(0L,WebReplyPolicy.autoSendWait(30000L,20000L))
  assertEquals(10000L,WebReplyPolicy.autoSendWait(10000L,20000L))
  assertEquals(5000L,WebReplyPolicy.autoReplyWait(1000L,1000L,30000L,0L))
  assertEquals(9000L,WebReplyPolicy.autoReplyWait(1000L,2000L,21000L,20000L))
  assertEquals(0L,WebReplyPolicy.autoReplyWait(1000L,7000L,31000L,20000L))
 }
 @Test fun shortPrivateDialogue(){val a=WebReplyPolicy.Target("123","","#123");val b=WebReplyPolicy.Target("124","","#124");val mem=WebDialogueMemory();mem.record(a,"Как перезагрузить?","Какая модель?",1000L);assertTrue(mem.context(a,2000L).contains("Какая модель?"));assertEquals("",mem.context(b,2000L));assertEquals("",mem.context(a,302000L));mem.record(a,"Привет","Привет!",400000L);mem.forget(a);assertEquals("",mem.context(a,400001L));mem.record(t,"Вопрос","Ответ",400000L);assertEquals("",mem.context(t,400001L))}
 @Test fun greetingOnlyForExactGreeting(){assertEquals("Доброе утро! Хорошего дня!",DialoguePolicy.greeting("Доброе утро!"));assertNull(DialoguePolicy.greeting("Доброе утро, как перезагрузить телефон?"))}
 @Test fun recoveryBackoffAndManualErrors(){assertEquals(15000L,WebReplyPolicy.recoveryDelay(1));assertEquals(30000L,WebReplyPolicy.recoveryDelay(2));assertEquals(60000L,WebReplyPolicy.recoveryDelay(3));assertEquals(120000L,WebReplyPolicy.recoveryDelay(100));assertTrue(WebReplyPolicy.requiresManualHttp(401));assertTrue(WebReplyPolicy.requiresManualHttp(429));assertFalse(WebReplyPolicy.requiresManualHttp(503))}
 @Test fun recoveryAfterStableConnection(){
  assertEquals(1,WebReplyPolicy.recoveryFailures(7,1000L,61000L))
  assertEquals(8,WebReplyPolicy.recoveryFailures(7,1000L,60999L))
  assertEquals(2,WebReplyPolicy.recoveryFailures(1,0L,61000L))
  assertEquals(8,WebReplyPolicy.recoveryFailures(8,1000L,500L))
  assertEquals(15L,WebReplyPolicy.retrySeconds(16000L,1000L))
  assertEquals(1L,WebReplyPolicy.retrySeconds(16000L,15999L))
  assertEquals(0L,WebReplyPolicy.retrySeconds(16000L,16001L))
 }
 @Test fun initialRetryIsBounded(){assertEquals(3,WebReplyPolicy.CONNECT_ATTEMPTS);assertEquals(45000L,WebReplyPolicy.CONNECT_TIMEOUT_MS);assertEquals(5000L,WebReplyPolicy.connectDelay(1));assertEquals(15000L,WebReplyPolicy.connectDelay(2))}
 @Test fun staleStatusNeverLooksConnected(){assertTrue(WebReplyPolicy.freshCheck(true,true,1000L,26000L));assertFalse(WebReplyPolicy.freshCheck(true,true,1000L,26001L));assertFalse(WebReplyPolicy.freshCheck(false,true,1000L,1001L));assertFalse(WebReplyPolicy.freshCheck(true,false,1000L,1001L));assertFalse(WebReplyPolicy.freshCheck(true,true,1000L,999L))}
 @Test fun webConnectionStateDoesNotClaimLiveSession(){
  assertEquals("Ошибка подключения",WebReplyPolicy.connectionState("error",10L))
  assertEquals("Ранее проверен · окно закрыто",WebReplyPolicy.connectionState("closed",10L))
  assertEquals("Вход или выбор чата",WebReplyPolicy.connectionState("open",0L))
  assertEquals("Чат проверен",WebReplyPolicy.connectionState("verified",10L))
 }

 private val t=WebReplyPolicy.Target("-123","5","#-123_5")
 @Test fun onlyNewMessagesInBoundTopic(){
  assertTrue(WebReplyPolicy.eligible(t,t,12,11,101000,100000,102000))
  assertFalse(WebReplyPolicy.eligible(t,t.copy(topic="6"),12,11,101000,100000,102000))
  assertFalse(WebReplyPolicy.eligible(t,t,11,11,101000,100000,102000))
  assertFalse(WebReplyPolicy.eligible(t,t,12,11,99000,100000,102000))
  assertTrue(WebReplyPolicy.eligible(t,t,12,11,101000,100000,132000))
  assertTrue(WebReplyPolicy.eligible(t,t,12,11,101000,100000,222000))
  assertFalse(WebReplyPolicy.eligible(t,t,12,11,101000,100000,401001))
 }
 @Test fun rotationRequiresDistinctExplicitTargets(){
  assertTrue(WebReplyPolicy.rotationAllowed(listOf(t,t.copy(topic="6",route="#-123_6"))))
  assertFalse(WebReplyPolicy.rotationAllowed(listOf(t,t)))
  assertFalse(WebReplyPolicy.rotationAllowed(listOf(t)))
  assertFalse(WebReplyPolicy.rotationAllowed(listOf(t,t.copy(topic="6"))))
  assertTrue(WebReplyPolicy.rotationAllowed((5..10).map{t.copy(topic=it.toString(),route="#-123_"+it)}))
  assertTrue(WebReplyPolicy.rotationAllowed((5..24).map{t.copy(topic=it.toString(),route="#-123_"+it)}))
  assertFalse(WebReplyPolicy.rotationAllowed((5..25).map{t.copy(topic=it.toString(),route="#-123_"+it)}))
  assertTrue(WebReplyPolicy.rotationDwell(20,false)<WebReplyPolicy.rotationDwell(6,false))
 }
 @Test fun savedBookmarkRequiresExactConfirmation(){
  assertTrue(WebReplyPolicy.matchesBookmark(t,"Test",t,"Test"))
  assertFalse(WebReplyPolicy.matchesBookmark(t,"Test",t.copy(topic="6"),"Test"))
  assertFalse(WebReplyPolicy.matchesBookmark(t,"Test",t,"Other"))
  assertFalse(WebReplyPolicy.matchesBookmark(t,"",t,""))
 }
 @Test fun chatModelOverride(){
  assertEquals("chat.gguf",WebReplyPolicy.modelFor("chat.gguf","default.task"))
  assertEquals("default.task",WebReplyPolicy.modelFor(null,"default.task"))
  assertEquals("default.task",WebReplyPolicy.modelFor("","default.task"))
 }
 @Test fun webFailuresAndInspection(){
  assertTrue(WebReplyPolicy.canInspect(true,false,false,true))
  assertFalse(WebReplyPolicy.canInspect(true,true,false,true))
  assertFalse(WebReplyPolicy.canInspect(true,false,true,true))
  assertFalse(WebReplyPolicy.canInspect(true,false,false,false))
  assertFalse(WebReplyPolicy.canInspect(false,false,false,true))
  assertTrue(WebReplyPolicy.sendFailure(null).contains("автоматического повтора не будет"))
  assertTrue(WebReplyPolicy.sendFailure("draft-exists").contains("черновик"))
  assertTrue(WebReplyPolicy.httpFailure(429).contains("429"))
 }
 @Test fun localInferenceHasBoundedTime(){assertEquals(300000L,WebReplyPolicy.MAX_RESPONSE_AGE_MS)}
 @Test fun consentIsExplicit(){
  assertNull(WebReplyPolicy.query("Привет"))
  assertNull(WebReplyPolicy.query("/amen_ai_local Привет"))
  assertEquals("Привет",WebReplyPolicy.query("/amen_ai_agree_local Привет"))
  assertEquals("Привет",WebReplyPolicy.query("/amen_ai_yes Привет"))
  assertNull(WebReplyPolicy.query("/amen_ai_yes "))
  assertNull(WebReplyPolicy.query("/amen_ai_agree_local "))
 }
 @Test fun invalidTargetFails(){assertFalse(t.copy(peer="").valid());assertFalse(t.copy(topic="oops").valid());assertFalse(t.copy(route="").valid())}
}
