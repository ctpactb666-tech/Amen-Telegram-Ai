package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebConversationTest{
 @Test fun boundedHistory(){
  val h=WebTurnHistory()
  for(i in 1..6)h.record("a","q"+i,"a"+i,1000L+i)
  assertEquals((1..6).map{"q"+it},h.get("a",2000L).map{it.question})
  for(i in 7..10)h.record("a","q"+i,"a"+i,1000L+i)
  assertEquals(listOf("q3","q4","q5","q6","q7","q8","q9","q10"),h.get("a",2000L).map{it.question})
  assertTrue(h.get("b",2000L).isEmpty());assertTrue(h.get("a",400000L).isEmpty())
 }
 @Test fun gameMovesRequireConfirmedReply(){
  val g=WebMiniGames()
  val q="Давай в крестики-нолики"
  val a=g.reply("a",q,1000L)!!
  assertNull(g.reply("b","6",1001L));assertNull(g.reply("a","6",1001L))
  g.confirm("a",q,a,1002L)
  val b=g.reply("a","6",1003L)!!
  assertTrue(b.contains("X"));assertTrue(b.contains("O"))
  g.confirm("a","6",b,1004L)
  assertTrue(g.reply("a","6",1005L)!!.contains("занята"))
  g.removePrefix("a");assertNull(g.reply("a","6",1006L))
 }
 @Test fun filmGameStartsWithoutCloud(){
  val g=WebMiniGames();val q="Давай поиграем в угадай фильм";val a=g.reply("a",q,1000L)!!
  g.confirm("a",q,a,1001L)
  assertTrue(g.reply("a","Старт",1002L)!!.contains("симуляция"))
  assertTrue(g.reply("a","Матрица",1003L)!!.contains("Верно"))
 }
}
