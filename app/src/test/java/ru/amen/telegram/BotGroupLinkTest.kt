package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class BotGroupLinkTest {
 @Test fun privateAndPublicLinks(){
  assertEquals(BotGroupTarget("-1001234567890",42L),BotGroupLink.parse("https://t.me/c/1234567890/42/99"))
  assertEquals(BotGroupTarget("-1001234567890",42L),BotGroupLink.parse("https://t.me/c/1234567890/99?thread=42"))
  assertEquals(BotGroupTarget("-1001234567890"),BotGroupLink.parse("t.me/c/1234567890/99"))
  assertEquals(BotGroupTarget("@public_group",42L),BotGroupLink.parse("https://t.me/public_group/42/99"))
  assertEquals(BotGroupTarget("-1001234567890"),BotGroupLink.parse("-1001234567890"))
  assertNull(BotGroupLink.parse("https://t.me/+PrivateInvite"))
  assertNull(BotGroupLink.parse("https://t.me.example.com/c/123/9"))
  assertNull(BotGroupLink.parse("https://t.me/c/123/42/99?thread=43"))
  assertNull(BotGroupLink.parse("https://t.me/c/123/99?comment=9"))
  assertNull(BotGroupLink.parse("https://t.me/c/123/99?thread=0"))
 }
 @Test fun membershipAndTopic(){
  assertTrue(BotGroupLink.member("administrator",false))
  assertTrue(BotGroupLink.member("restricted",true))
  assertFalse(BotGroupLink.member("restricted",false))
  assertFalse(BotGroupLink.member("left",true))
  assertEquals(42L,BotGroupLink.topic(true,42L,true))
  assertEquals(1L,BotGroupLink.topic(true,null,false))
  assertNull(BotGroupLink.topic(true,null,true))
  assertEquals(0L,BotGroupLink.topic(false,42L,false))
 }
}
