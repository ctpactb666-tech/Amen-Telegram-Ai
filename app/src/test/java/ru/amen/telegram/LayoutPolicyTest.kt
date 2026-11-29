package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class LayoutPolicyTest{
 @Test fun compact(){assertEquals(LayoutPlan(0),LayoutPolicy.plan(359))}
 @Test fun medium(){assertEquals(LayoutPlan(192),LayoutPolicy.plan(600))}
 @Test fun tablet(){assertEquals(LayoutPlan(240),LayoutPolicy.plan(840))}
 @Test fun hinge(){assertEquals(LayoutPlan(320,12),LayoutPolicy.plan(680,320,332))}
 @Test fun narrowFold(){assertEquals(LayoutPlan(0,leftInsetDp=120),LayoutPolicy.plan(500,110,120))}
 @Test fun onboarding(){assertEquals(LayoutPlan(0),LayoutPolicy.plan(900,onboarding=true))}
 @Test fun parentTab(){assertEquals("Инструменты",LayoutPolicy.tab("Личный аккаунт"));assertEquals("Чаты",LayoutPolicy.tab("Личные чаты Telegram"))}
 @Test fun botRoutes(){assertEquals("Бот",LayoutPolicy.parent("Ответы бота"));assertEquals("Бот",LayoutPolicy.tab("Ответы бота"))}
 @Test fun telegramAuthRoutes(){
  for(page in listOf("Вход по телефону","Вход через QR-код","Telegram API","Личный аккаунт","Отправитель","Telegram Business")){
   assertEquals("Подключение Telegram",LayoutPolicy.parent(page))
   assertEquals("Инструменты",LayoutPolicy.tab(page))
  }
 }
}
