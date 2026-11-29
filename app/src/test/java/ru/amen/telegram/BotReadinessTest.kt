package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class BotReadinessTest {
 @Test fun prerequisitesAreSpecific(){
  assertEquals(3,BotReadiness.consent("","",false).size)
  assertTrue(BotReadiness.consent("operator","contact",true).isEmpty())
  assertEquals(3,BotReadiness.privateReply(false,false,false,emptyList()).size)
  assertTrue(BotReadiness.privateReply(true,true,true,emptyList()).isEmpty())
 }
 @Test fun models(){
  assertNotNull(BotReadiness.model(false,"a.task",true,true))
  assertNotNull(BotReadiness.model(true,"a.gguf",true,false))
  assertNotNull(BotReadiness.model(true,"a.task",false,true))
  assertNull(BotReadiness.model(true,"a.task",true,false))
 }
}
