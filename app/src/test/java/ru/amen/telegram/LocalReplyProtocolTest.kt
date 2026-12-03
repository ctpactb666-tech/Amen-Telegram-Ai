package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LocalReplyProtocolTest{
 @Test fun webShortLabel(){assertEquals("AI: Привет",LocalReplyProtocol.webDisclose("Amen AI: Привет"));assertEquals("AI: Привет",LocalReplyProtocol.webDisclose("AI: Привет"))}
 @Test fun naturalStyleRequiresConsentAndIndividualReply(){
  assertEquals("Привет",LocalReplyProtocol.webReply("AI: Привет",true,true,true))
  assertEquals("AI: Привет",LocalReplyProtocol.webReply("Привет",true,false,true))
  assertEquals("AI: Привет",LocalReplyProtocol.webReply("Привет",true,true,false))
  assertEquals("AI: Привет",LocalReplyProtocol.webReply("Привет",false,true,true))
 }
 @Test fun naturalGreetingsStayShort(){
  assertEquals("Добрый день!",DialoguePolicy.ownerGreeting("Иван, добрый день",true))
  assertEquals("Спокойной ночи! ❤️",DialoguePolicy.ownerGreeting("Ваня, спокойной ночи!",true))
  assertEquals("Спокойной ночи!",DialoguePolicy.ownerGreeting("Спокойной ночи",false))
  assertNull(DialoguePolicy.ownerGreeting("Иван, привет, что с ботами?",true))
 }
 @Test fun disclosesAutomation(){assertEquals("🤖 Amen AI · Автоответчик\nПривет",LocalReplyProtocol.disclose("Amen AI: Привет"))}
 @Test fun disclosureIsIdempotent(){val s=LocalReplyProtocol.disclose("Привет");assertEquals(s,LocalReplyProtocol.disclose(s))}
 @Test fun disclosureFitsTelegram(){assertTrue(LocalReplyProtocol.disclose("x".repeat(5000)).length<=3500)}
 @Test fun directTextAfterConsent(){assertEquals("Как дела?",LocalReplyProtocol.directQuery("Как дела?"));assertNull(LocalReplyProtocol.directQuery("/start"));assertNull(LocalReplyProtocol.directQuery(BotMenuPolicy.YES));assertNull(LocalReplyProtocol.directQuery("x".repeat(501)))}
 @Test fun personalDisclosure(){assertEquals("🤖 Иван Амен AI · Автоответчик\nПривет",LocalReplyProtocol.disclose("Привет","Иван Амен AI"))}
 @Test fun noOrdinaryText(){assertNull(LocalReplyProtocol.query("Привет"))}
 @Test fun helpIsNotQuery(){assertNull(LocalReplyProtocol.query("/amen_ai"))}
 @Test fun acceptsExplicitQuery(){assertEquals("Как дела?",LocalReplyProtocol.query("/amen_ai_local Как дела?"))}
 @Test fun rejectsEmpty(){assertNull(LocalReplyProtocol.query("/amen_ai_local "))}
 @Test fun rejectsLong(){assertNull(LocalReplyProtocol.query("/amen_ai_local "+"a".repeat(501)))}
}
