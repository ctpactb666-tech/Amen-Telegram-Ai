package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class SharedConversationPolicyTest{
 @Test fun isolateParticipantsAndTopics(){
  val rows=listOf(SharedTurn("a","m","1","Лиза","Привет","Ответ",1000L),SharedTurn("a","m","2","Иван","Вопрос","Ответ",1001L),SharedTurn("b","m","1","Лиза","Другой чат","Ответ",1002L),SharedTurn("a","x","1","Лиза","Другой провайдер","Ответ",1003L))
  assertEquals(listOf("Лиза","Иван"),SharedConversationPolicy.recent(rows,"a","m",setOf("1","2"),2000L).map{it.name})
  assertEquals(listOf("Иван"),SharedConversationPolicy.recent(rows,"a","m",setOf("2"),2000L).map{it.name})
  assertTrue(SharedConversationPolicy.recent(rows,"a","m",setOf("1"),SharedConversationPolicy.RETENTION+2000).isEmpty())
 }
}
