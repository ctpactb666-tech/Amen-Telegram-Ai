package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebTurnHistoryQualityTest{
 @Test fun retainsBoundedContextAndIsolatesKeys(){
  val history=WebTurnHistory()
  for(i in 1..10)history.record("chat-a","Q"+i,"A"+i,1000L+i)
  assertEquals((3..10).map{"Q"+it},history.get("chat-a",1010L).map{it.question})
  assertTrue(history.get("chat-b",1010L).isEmpty())
  history.removePrefix("chat-a")
  assertTrue(history.get("chat-a",1010L).isEmpty())
 }
}
