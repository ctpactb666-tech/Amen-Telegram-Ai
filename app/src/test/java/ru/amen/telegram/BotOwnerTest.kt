package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class BotOwnerTest {
 @Test fun positiveTelegramId(){
  assertEquals(1234567890L,BotOwnerPolicy.parseId("1234567890"))
  assertNull(BotOwnerPolicy.parseId("-10012345"))
  assertNull(BotOwnerPolicy.parseId("@owner"))
  assertNull(BotOwnerPolicy.parseId("0"))
  assertNull(BotOwnerPolicy.parseId("4503599627370496"))
 }
 @Test fun ownerBoundToBotToken(){
  val binding=BotOwnerPolicy.binding("token-a",123)
  assertEquals(123L,BotOwnerPolicy.boundId(binding,"token-a"))
  assertNull(BotOwnerPolicy.boundId(binding,"token-b"))
  assertNull(BotOwnerPolicy.boundId(binding,""))
 }
 @Test fun onlyOwnerInPrivateBotChat(){
  assertTrue(BotOwnerPolicy.authorized(12,12,12,true,false))
  assertFalse(BotOwnerPolicy.authorized(12,13,13,true,false))
  assertFalse(BotOwnerPolicy.authorized(12,12,-100,true,false))
  assertFalse(BotOwnerPolicy.authorized(12,12,12,false,false))
  assertFalse(BotOwnerPolicy.authorized(12,12,12,true,true))
  assertFalse(BotOwnerPolicy.authorized(null,12,12,true,false))
 }
 @Test fun commandsAndFreshness(){
  assertEquals("off",BotOwnerPolicy.action("/owner_off"))
  assertNull(BotOwnerPolicy.action("/owner_off now"))
  assertTrue(BotOwnerPolicy.fresh(1000,2000))
  assertFalse(BotOwnerPolicy.fresh(1000,32000))
 }
}
