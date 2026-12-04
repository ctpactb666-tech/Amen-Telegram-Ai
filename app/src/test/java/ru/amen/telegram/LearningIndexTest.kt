package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LearningIndexTest{
 @Test fun exactSuppressesFuzzyAndChecksScopeFirst(){
  val a=LearningSource("allowed","A",LearningCandidate(listOf("Настроить уведомления Android"),"A"))
  val b=LearningSource("other","B",LearningCandidate(listOf("Настроить уведомления Android быстро"),"B"))
  val index=LearningReference.Index(listOf(a,b))
  assertEquals(listOf(a),index.select("Настроить уведомления Android"))
  assertEquals(listOf(b),index.select("Настроить уведомления Android"){it=="other"})
 }
 @Test fun numericVersionsDoNotCross(){
  val a=LearningSource("a","A",LearningCandidate(listOf("Настроить Windows 10 ошибка 123"),"Windows 10"))
  val b=LearningSource("b","B",LearningCandidate(listOf("Настроить Windows 11 ошибка 123"),"Windows 11"))
  val index=LearningReference.Index(listOf(a,b))
  assertEquals(listOf(b),index.select("Подскажи как настроить Windows 11 ошибка 123"))
  assertTrue(index.select("Настроить Windows 12 ошибка 123").isEmpty())
  assertEquals(2,index.select("Настроить Windows ошибка").size)
 }
 @Test fun duplicateAnswersDoNotConsumeTwoSlots(){
  val a=LearningSource("a","A",LearningCandidate(listOf("Настроить Android уведомления"),"Один ответ"))
  val b=a.copy(packId="b",title="B")
  assertEquals(listOf(a),LearningReference.Index(listOf(a,b)).select("Настроить Android уведомления"))
 }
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
