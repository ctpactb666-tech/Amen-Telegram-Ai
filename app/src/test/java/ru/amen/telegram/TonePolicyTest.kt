package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class TonePolicyTest {
 @Test fun ordinaryGreeting(){assertEquals(Situation.NORMAL,TonePolicy.classify("Привет, как дела?"))}
 @Test fun directedInsult(){assertEquals(Situation.RUDE,TonePolicy.classify("Ты идиот!"));assertNotNull(TonePolicy.fastReply("Ты идиот!",true))}
 @Test fun quotedInsult(){assertEquals(Situation.NORMAL,TonePolicy.classify("Он написал: «ты идиот»"))}
 @Test fun paymentIsSerious(){assertEquals(Situation.SERIOUS,TonePolicy.classify("Когда возврат денег?"))}
 @Test fun urgentOverridesRude(){assertEquals(Situation.URGENT,TonePolicy.classify("Ты идиот, человек не дышит"))}
 @Test fun boundaryCanBeDisabled(){assertNull(TonePolicy.fastReply("Ты идиот!",false))}
 @Test fun blockedOutput(){assertNull(TonePolicy.sanitize("Сам ты дебил"))}
 @Test fun allowedOutput(){assertEquals("Давай обсудим вопрос.",TonePolicy.sanitize("Давай обсудим вопрос."))}
}
