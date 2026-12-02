package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ManualMatchTest{
 @Test fun exactAliases(){
  val rules=listOf(ManualRule("1",listOf("Как купить билет","Где билеты"),"Открой каталог"))
  assertEquals("1",ManualMatch.match("КАК купить билет?",rules)?.id)
  assertNull(ManualMatch.match("Как купить другой билет",rules))
  assertEquals(256,ManualMatch.outputLimit("Что нового?",true))
  assertEquals(640,ManualMatch.outputLimit("Объясни пошагово",true))
  assertEquals(640,ManualMatch.outputLimit("Привет",false))
 }
}
