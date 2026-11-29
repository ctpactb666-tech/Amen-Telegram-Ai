package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class BotConnectionTest{
 private val h="ab".repeat(32)
 @Test fun checkBoundToTokenAndTime(){
  assertTrue(BotConnectionPolicy.confirmed(h,h,1000L,1001L))
  assertFalse(BotConnectionPolicy.confirmed(h,"cd".repeat(32),1000L,1001L))
  assertFalse(BotConnectionPolicy.confirmed(h,h,1000L,1000L+BotConnectionPolicy.MAX_AGE))
  assertFalse(BotConnectionPolicy.confirmed(h,h,1000L,999L))
  assertFalse(BotConnectionPolicy.confirmed("","",1000L,1001L))
 }
 @Test fun tokenFormat(){assertTrue(BotConnectionPolicy.validFormat("123:example_token"));assertFalse(BotConnectionPolicy.validFormat("123: bad"));assertFalse(BotConnectionPolicy.validFormat(""))}
}
