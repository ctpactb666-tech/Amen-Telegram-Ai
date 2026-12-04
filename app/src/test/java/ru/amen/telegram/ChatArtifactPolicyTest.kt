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
  assertEquals(ChatArtifactPolicy.Request("xlsx","список расходов"),ChatArtifactPolicy.parse("Создай Excel: список расходов"))
  assertEquals(ChatArtifactPolicy.Request("xlsx","товары и цены"),ChatArtifactPolicy.parse("Сделай таблицу Excel: товары и цены"))
  assertTrue(ChatArtifactQueue.validFile("xlsx","amen-0123abcd.xlsx"))
  assertEquals(ChatArtifactPolicy.Request("pptx","история компьютеров"),ChatArtifactPolicy.parse("Создай презентацию PowerPoint: история компьютеров"))
  assertTrue(ChatArtifactQueue.validFile("pptx","amen-0123abcd.pptx"))
  assertEquals(ChatArtifactPolicy.Request("docx","инструкция"),ChatArtifactPolicy.parse("Создай Word:инструкция"))
  assertEquals(ChatArtifactPolicy.Request("docx","отчёт"),ChatArtifactPolicy.parse("Подготовь DOCX отчёт"))
  assertTrue(ChatArtifactQueue.validFile("docx","amen-0123abcd.docx"))
  assertTrue(ChatArtifactQueue.validFile("image","amen-0123abcd.png"))
  assertFalse(ChatArtifactQueue.validFile("pdf","amen-0123abcd.docx"))
  assertFalse(ChatArtifactQueue.validFile("image","../amen-0123abcd.png"))
 }
}
