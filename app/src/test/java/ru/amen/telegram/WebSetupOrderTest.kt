package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebSetupOrderTest{
 @Test fun orderAndMigration(){
  assertEquals(8,WebSetupOrder.titles.size)
  assertEquals("Модель ИИ",WebSetupOrder.titles[2])
  assertEquals("Привязка чатов",WebSetupOrder.titles[6])
  assertEquals(2,WebSetupOrder.migrate(3))
  assertEquals(7,WebSetupOrder.migrate(6))
  assertEquals(0,WebSetupOrder.migrate(-1))
 }
}
