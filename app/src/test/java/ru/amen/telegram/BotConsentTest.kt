package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class BotConsentTest {
 @Test fun scopeIsSpecific(){
  val k=BotConsentPolicy.scope("token",1,2,3,"business")
  assertNotEquals(k,BotConsentPolicy.scope("token",1,4,3,"business"))
  assertNotEquals(k,BotConsentPolicy.scope("token",1,2,4,"business"))
  assertNotEquals(k,BotConsentPolicy.scope("token",2,2,3,"business"))
  assertNotEquals(k,BotConsentPolicy.scope("other",1,2,3,"business"))
  assertNotEquals(k,BotConsentPolicy.scope("token",1,2,3,"other"))
 }
 @Test fun expiryAndRevision(){
  assertTrue(BotConsentPolicy.fresh(1000,1001))
  assertFalse(BotConsentPolicy.fresh(1000,1000+BotConsentPolicy.TTL))
  assertFalse(BotConsentPolicy.fresh(2000,1000))
  assertNotEquals(BotConsentPolicy.revision("A","B"),BotConsentPolicy.revision("A","C"))
 }
 @Test fun replyKeyboardActions(){
  assertEquals("yes",BotMenuPolicy.action(BotMenuPolicy.YES))
  assertEquals("no",BotMenuPolicy.action(BotMenuPolicy.NO))
  assertEquals("revoke",BotMenuPolicy.action("/amen_revoke"))
  assertEquals("start",BotMenuPolicy.action("/start"))
  assertNull(BotMenuPolicy.action("согласен"))
  assertTrue(BotMenuPolicy.rows.flatten().distinct().size==8)
 }
 @Test fun callbacks(){
  val rev=BotConsentPolicy.revision("A","B")
  val raw=BotConsentPolicy.callback("yes",123,rev)
  assertTrue(raw.length<=64)
  assertEquals(BotConsentPolicy.Choice("yes",123,rev),BotConsentPolicy.parse(raw))
  assertNull(BotConsentPolicy.parse("ac1:yes:0:"+rev))
  assertNull(BotConsentPolicy.parse("ac1:other:123:"+rev))
 }
}
