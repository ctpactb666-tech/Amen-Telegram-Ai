package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ConversationMemoryTest{
 private val a=ConversationKey(1,2,3,4)
 @Test fun isolated(){val m=ConversationMemory({0});assertTrue(m.remember(a,m.snapshot(a),"Вопрос","Ответ"));assertTrue(m.snapshot(a).context.contains("Ответ"));assertEquals("",m.snapshot(a.copy(user=5)).context);assertEquals("",m.snapshot(a.copy(topic=9)).context);assertEquals("",m.snapshot(a.copy(owner=2)).context)}
 @Test fun expiry(){var t=0L;val m=ConversationMemory({t},100);m.remember(a,m.snapshot(a),"q","a");t=100;assertEquals("",m.snapshot(a).context)}
 @Test fun forgetInvalidates(){val m=ConversationMemory({0});val snap=m.snapshot(a);m.forget(a);assertFalse(m.remember(a,snap,"q","a"))}
 @Test fun limits(){val m=ConversationMemory({0});repeat(6){m.remember(a,m.snapshot(a),"q"+it,"a"+it)};assertEquals(4,m.info(1).single().turns);assertFalse(m.snapshot(a).context.contains("q0"))}
 @Test fun explicitOnly(){assertNull(LocalReplyProtocol.contextQuery("Привет"));assertEquals("Привет",LocalReplyProtocol.contextQuery("/amen_ai_context Привет"));assertNull(LocalReplyProtocol.query("/amen_ai_context Привет"))}
}
