package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LocalReplyProtocolTest{
 @Test fun noOrdinaryText(){assertNull(LocalReplyProtocol.query("Привет"))}
 @Test fun helpIsNotQuery(){assertNull(LocalReplyProtocol.query("/amen_ai"))}
 @Test fun acceptsExplicitQuery(){assertEquals("Как дела?",LocalReplyProtocol.query("/amen_ai_local Как дела?"))}
 @Test fun rejectsEmpty(){assertNull(LocalReplyProtocol.query("/amen_ai_local "))}
 @Test fun rejectsLong(){assertNull(LocalReplyProtocol.query("/amen_ai_local "+"a".repeat(501)))}
}
