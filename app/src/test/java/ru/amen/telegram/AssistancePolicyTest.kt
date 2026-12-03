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
 @Test fun groupRotationDoesNotVisitPrivateUsers(){
  val g=WebReplyPolicy.Target("-123","5","#-123?thread=5")
  val h=WebReplyPolicy.Target("-456","","#-456")
  val p=WebReplyPolicy.Target("777","","#777")
  val all=listOf(p,g,h)
  assertEquals(listOf(g,h),PrivateChatPriority.normal(all))
  assertTrue(PrivateChatPriority.normal(listOf(p)).isEmpty())
  assertEquals(h,PrivateChatPriority.next(g,all,null,null))
  assertEquals(g,PrivateChatPriority.next(h,all,null,null))
  assertEquals(p,PrivateChatPriority.next(g,all,p,null))
  assertEquals(g,PrivateChatPriority.next(p,all,null,g))
 }
 @Test fun privateOnlySelectedSender(){
  val t=WebReplyPolicy.Target("123","","#123")
  assertEquals(t,PrivateChatPriority.target("@group:123:Я тебе в личку написала",listOf(t)))
  assertNull(PrivateChatPriority.target("@group:456:Я написал тебе в личку",listOf(t)))
  assertNull(PrivateChatPriority.target("@group:123:Привет",listOf(t)))
 }
}
