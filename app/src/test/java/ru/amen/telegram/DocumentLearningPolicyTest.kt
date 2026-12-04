package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*

class DocumentLearningPolicyTest{
 @Test fun requiresExplicitReviewAndUsableQuestion(){
  assertTrue(DocumentLearningPolicy.valid("Инструкция","Как настроить сеть?","Проверь подключение.",true))
  assertFalse(DocumentLearningPolicy.valid("Инструкция","Как настроить сеть?","Проверь подключение.",false))
  assertFalse(DocumentLearningPolicy.valid("Инструкция","???","Ответ",true))
  assertFalse(DocumentLearningPolicy.valid("Инструкция","Вопрос\nДругой вопрос","Ответ",true))
 }
 @Test fun rejectsOversizeOrBlankFields(){
  assertFalse(DocumentLearningPolicy.valid(" ","Вопрос","Ответ",true))
  assertFalse(DocumentLearningPolicy.valid("а".repeat(101),"Вопрос","Ответ",true))
  assertFalse(DocumentLearningPolicy.valid("Инструкция","а".repeat(251),"Ответ",true))
  assertFalse(DocumentLearningPolicy.valid("Инструкция","Вопрос","а".repeat(2501),true))
 }
}
