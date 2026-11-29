package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ReplyModelTest {
 @Test fun overrideOrder(){
  assertEquals("chat.task",ReplyModel.choose("chat.task","bot.task","global.task"))
  assertEquals("bot.task",ReplyModel.choose("","bot.task","global.task"))
  assertEquals("global.task",ReplyModel.choose("","","global.task"))
 }
 @Test fun localFilesOnly(){
  assertTrue(ReplyModel.validName("model.gguf"))
  assertTrue(ReplyModel.validName("model.task"))
  assertFalse(ReplyModel.validName("../model.gguf"))
  assertFalse(ReplyModel.validName("https://example.com/model.task"))
  assertFalse(ReplyModel.validName("gpt-4"))
 }
}
