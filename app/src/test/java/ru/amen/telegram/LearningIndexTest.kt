package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LearningIndexTest{
 @Test fun exactAndScopedRetrieval(){
  val allowed=LearningSource("scm","SCM",LearningCandidate(listOf("Как купить билет на сбор"),"Ответ SCM"))
  val other=LearningSource("private-pack","Другой набор",LearningCandidate(listOf("Как купить билет на сбор"),"Другой ответ"))
  val index=LearningReference.Index(listOf(other,allowed))
  assertEquals(listOf(allowed),index.select("Как купить билет на сбор"){it=="scm"})
  assertEquals(listOf(other),index.select("Как купить билет на сбор"){it=="private-pack"})
  assertTrue(index.select("Как купить билет на сбор"){false}.isEmpty())
  assertTrue(index.select("Как приготовить суп").isEmpty())
 }
 @Test fun stableRankingAndLateMaterial(){
  val list=(1..500).map{LearningSource("pack","Материал",LearningCandidate(listOf("Настройка Android уведомлений "+it),"Ответ "+it))}
  val index=LearningReference.Index(list)
  assertEquals("Ответ 475",index.select("Настройка Android уведомлений 475").first().candidate.answer)
  assertEquals(2,index.select("Настройка Android уведомлений").size)
  assertEquals(index.select("Настройка Android уведомлений"),index.select("Настройка Android уведомлений"))
 }
}
