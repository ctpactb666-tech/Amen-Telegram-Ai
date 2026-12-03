package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class SharedConversationPolicyTest{
 @Test fun portableRowsCanBeUsedOnlyLocallyAcrossModels(){
  val rows=listOf(SharedTurn("a","old","1","A","Old","Answer",1000L,true),SharedTurn("a","old","2","B","Private","Answer",1001L,true),SharedTurn("b","old","1","A","Other","Answer",1002L,true),SharedTurn("a","old","1","A","Not portable","Answer",1003L,false))
  assertEquals(listOf("Old"),SharedConversationPolicy.localRecent(rows,"a","new",setOf("1"),2000L).map{it.question})
  assertTrue(SharedConversationPolicy.recent(rows,"a","new",setOf("1"),2000L).isEmpty())
  assertTrue(SharedConversationPolicy.localRecent(rows,"a","new",emptySet(),2000L).isEmpty())
 }
 @Test fun explicitDurableMemoryDoesNotExpire(){
  val now=SharedConversationPolicy.RETENTION+2000
  val rows=listOf(SharedTurn("a","m","1","A","Old","Answer",1000L,true,true),SharedTurn("a","m","1","A","Legacy","Answer",1001L,true))
  assertEquals(listOf("Old"),SharedConversationPolicy.recent(rows,"a","m",setOf("1"),now).map{it.question})
  assertTrue(SharedConversationPolicy.recent(rows,"a","m",emptySet(),now).isEmpty())
 }
 @Test fun isolateParticipantsAndTopics(){
  val rows=listOf(SharedTurn("a","m","1","Лиза","Привет","Ответ",1000L),SharedTurn("a","m","2","Иван","Вопрос","Ответ",1001L),SharedTurn("b","m","1","Лиза","Другой чат","Ответ",1002L),SharedTurn("a","x","1","Лиза","Другой провайдер","Ответ",1003L))
  assertEquals(listOf("Лиза","Иван"),SharedConversationPolicy.recent(rows,"a","m",setOf("1","2"),2000L).map{it.name})
  assertEquals(listOf("Иван"),SharedConversationPolicy.recent(rows,"a","m",setOf("2"),2000L).map{it.name})
  assertTrue(SharedConversationPolicy.recent(rows,"a","m",setOf("1"),SharedConversationPolicy.RETENTION+2000).isEmpty())
 }
}
