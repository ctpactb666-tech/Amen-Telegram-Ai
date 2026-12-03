package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LearningReferenceTest{
 @Test fun exactAndRelated(){
  val a=LearningCandidate(listOf("Как настроить уведомления Android"),"Открой настройки уведомлений")
  val b=LearningCandidate(listOf("Как приготовить суп"),"Рецепт")
  assertEquals(listOf(a),LearningReference.select("Как настроить уведомления Android",listOf(a,b)))
  assertEquals(listOf(a),LearningReference.select("Подскажи настройку уведомлений Android",listOf(a,b)))
  assertTrue(LearningReference.select("Расскажи анекдот",listOf(a,b)).isEmpty())
 }
 @Test fun boundedPromptNotBoundedLibrary(){
  val list=(1..300).map{LearningCandidate(listOf("Настроить уведомления Android "+it),"Ответ "+it)}
  assertEquals("Ответ 275",LearningReference.select("Настроить уведомления Android 275",list).first().answer)
  assertEquals(2,LearningReference.select("Настроить уведомления Android",list).size)
 }
}
