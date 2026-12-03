package ru.amen.telegram

import org.junit.Test
import org.junit.Assert.*

class ChatArtifactPolicyTest {
 @Test fun explicitArtifactRequests(){
  assertEquals(ChatArtifactPolicy.Request("pdf","инструкция"),ChatArtifactPolicy.parse("Создай PDF: инструкция"))
  assertEquals(ChatArtifactPolicy.Request("txt","список"),ChatArtifactPolicy.parse("Сделай TXT список"))
  assertEquals(ChatArtifactPolicy.Request("image","кот в снегу"),ChatArtifactPolicy.parse("Сгенерируй картинку: кот в снегу"))
  assertNull(ChatArtifactPolicy.parse("Что такое PDF?"))
  assertNull(ChatArtifactPolicy.parse("Создай PDF"))
 }
}
