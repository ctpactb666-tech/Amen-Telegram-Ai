package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class AssistancePolicyTest{
 @Test fun programmingAndOrdinaryHelp(){
  assertTrue(AssistancePolicy.blocked("Напиши мне бота"))
  assertTrue(AssistancePolicy.blocked("Сделай скрипт Python"))
  assertFalse(AssistancePolicy.blocked("Напиши текст поздравления"))
  assertTrue(AssistancePolicy.blocked("Сделай пример кода"))
  assertFalse(AssistancePolicy.blocked("Покажи код ошибки"))
  assertEquals(AssistancePolicy.REDIRECT,AssistancePolicy.filter("fun test() { }"))
 }
 @Test fun privateOnlySelectedSender(){
  val t=WebReplyPolicy.Target("123","","#123")
  assertEquals(t,PrivateChatPriority.target("@group:123:Я тебе в личку написала",listOf(t)))
  assertNull(PrivateChatPriority.target("@group:456:Я написал тебе в личку",listOf(t)))
  assertNull(PrivateChatPriority.target("@group:123:Привет",listOf(t)))
 }
}
