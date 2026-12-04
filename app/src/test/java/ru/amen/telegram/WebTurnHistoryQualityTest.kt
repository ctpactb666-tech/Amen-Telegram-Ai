package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebTurnHistoryQualityTest{
 @Test fun boundedRenderingPreservesWholeLatestTurns(){
  val turns=(1..8).map{WebTurn("Вопрос "+it,"а".repeat(300))}
  val text=WebTurnHistory.render(turns,750)
  assertTrue(text.length<=750)
  assertTrue(text.startsWith("Собеседник: Вопрос 7"))
  assertTrue(text.contains("Собеседник: Вопрос 8"))
  assertFalse(text.contains("Вопрос 6"))
  assertTrue(text.endsWith("а".repeat(300)))
  assertEquals("",WebTurnHistory.render(emptyList()))
 }
 @Test fun expiresAndRejectsEmptyRecords(){
  val h=WebTurnHistory()
  h.record("a","Вопрос","Ответ",1000L)
  h.record("a"," ","Ответ",2000L)
  assertEquals(1,h.get("a",2000L).size)
  assertTrue(h.get("a",1000L+WebTurnHistory.TTL+1).isEmpty())
  h.record("b","Другой","Ответ",5000L)
  assertTrue(h.get("b",4999L).isEmpty())
 }
 @Test fun retainsBoundedContextAndIsolatesKeys(){
  val history=WebTurnHistory()
  for(i in 1..10)history.record("chat-a","Q"+i,"A"+i,1000L+i)
  assertEquals((3..10).map{"Q"+it},history.get("chat-a",1010L).map{it.question})
  assertTrue(history.get("chat-b",1010L).isEmpty())
  history.removePrefix("chat-a")
  assertTrue(history.get("chat-a",1010L).isEmpty())
 }
}
