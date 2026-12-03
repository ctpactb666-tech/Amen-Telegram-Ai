package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ParticipantMemoryPolicyTest {
 @Test fun explicitNickname(){assertEquals(ParticipantMemoryPolicy.Intent.Remember("богиня"),ParticipantMemoryPolicy.parse("Я богиня, запомни это! 😂"));assertEquals(ParticipantMemoryPolicy.Intent.Remember("Лиза"),ParticipantMemoryPolicy.parse("Запомни, меня зовут Лиза"))}
 @Test fun noThirdParty(){assertNull(ParticipantMemoryPolicy.parse("Лиза богиня, запомни"));assertNull(ParticipantMemoryPolicy.parse("Запомни чужой адрес"))}
 @Test fun recallAndForget(){assertEquals(ParticipantMemoryPolicy.Intent.Recall,ParticipantMemoryPolicy.parse("Ну что, помнишь меня?"));assertEquals(ParticipantMemoryPolicy.Intent.Forget,ParticipantMemoryPolicy.parse("Забудь меня"))}
 @Test fun stableId(){val group=WebReplyPolicy.Target("-100","7","#-100");assertEquals("123",ParticipantMemoryPolicy.participant(group,"123"));assertNull(ParticipantMemoryPolicy.participant(group,"private"));assertEquals("123",ParticipantMemoryPolicy.participant(WebReplyPolicy.Target("123","","#123"),"private"))}
 @Test fun naturalIdentity(){assertEquals("AI: Я AI-помощник этого аккаунта. ❄️",LocalReplyProtocol.webDisclose("Я — ИИ-помощник, а не человек-владелица этого аккаунта ❄️"))}
}
