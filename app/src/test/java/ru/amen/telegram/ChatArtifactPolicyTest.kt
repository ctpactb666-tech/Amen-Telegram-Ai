package ru.amen.telegram

import org.junit.Test
import org.junit.Assert.*

class ChatArtifactPolicyTest {
 @Test fun explicitArtifactRequests(){
  assertEquals(ChatArtifactPolicy.Request("pdf","инструкция"),ChatArtifactPolicy.parse("Создай PDF: инструкция"))
  assertEquals(ChatArtifactPolicy.Request("txt","список"),ChatArtifactPolicy.parse("Сделай TXT список"))
  assertEquals(ChatArtifactPolicy.Request("image","кот в снегу"),ChatArtifactPolicy.parse("Сгенерируй картинку: кот в снегу"))
  assertEquals(ChatArtifactPolicy.Request("image","кота"),ChatArtifactPolicy.parse("нарисуешь картинку кота?"))
  assertEquals(ChatArtifactPolicy.Request("image","с котом"),ChatArtifactPolicy.parse("Нарисуй картинку с котом"))
  assertEquals(ChatArtifactPolicy.Request("image","кота"),ChatArtifactPolicy.parse("Можешь нарисовать картинку кота?"))
  assertNull(ChatArtifactPolicy.parse("Что такое PDF?"))
  assertNull(ChatArtifactPolicy.parse("Создай PDF"))
 }
}
