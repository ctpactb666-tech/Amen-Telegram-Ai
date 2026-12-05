package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class LayoutPolicyTest{
 @Test fun adaptiveMetricsAndCards(){
  assertEquals(2,LayoutPolicy.metricColumns(290))
  assertEquals(3,LayoutPolicy.metricColumns(360))
  assertEquals(1,LayoutPolicy.metricColumns(300,1.5f))
  assertEquals(1,LayoutPolicy.dashboardColumns(420))
  assertEquals(2,LayoutPolicy.dashboardColumns(500))
  assertEquals(1,LayoutPolicy.dashboardColumns(500,1.5f))
  assertEquals(1,LayoutPolicy.shortcutColumns(260))
  assertEquals(4,LayoutPolicy.shortcutColumns(680,compact=true))
  assertEquals(2,LayoutPolicy.quotaColumns(280))
  assertEquals(1,LayoutPolicy.quotaColumns(280,1.5f))
 }
 @Test fun compact(){assertEquals(LayoutPlan(0),LayoutPolicy.plan(359))}
 @Test fun medium(){assertEquals(LayoutPlan(192),LayoutPolicy.plan(600))}
 @Test fun tablet(){assertEquals(LayoutPlan(240),LayoutPolicy.plan(840))}
 @Test fun hinge(){assertEquals(LayoutPlan(320,12),LayoutPolicy.plan(680,320,332))}
 @Test fun narrowFold(){assertEquals(LayoutPlan(0,leftInsetDp=120),LayoutPolicy.plan(500,110,120))}
 @Test fun onboarding(){assertEquals(LayoutPlan(0),LayoutPolicy.plan(900,onboarding=true))}
 @Test fun paneWidthAndAdaptiveCards(){
  assertEquals(348,LayoutPolicy.contentWidth(680,LayoutPolicy.plan(680,320,332)))
  assertEquals(380,LayoutPolicy.contentWidth(500,LayoutPolicy.plan(500,110,120)))
  assertEquals(1,LayoutPolicy.documentColumns(290))
  assertEquals(2,LayoutPolicy.documentColumns(360))
  assertEquals(3,LayoutPolicy.documentColumns(600))
  assertEquals(1,LayoutPolicy.documentColumns(360,1.3f))
  assertEquals(4,LayoutPolicy.wizardColumns(320))
  assertEquals(8,LayoutPolicy.wizardColumns(440))
  assertEquals(4,LayoutPolicy.wizardColumns(440,1.5f))
 }
 @Test fun parentTab(){assertEquals("Инструменты",LayoutPolicy.tab("Личный аккаунт"));assertEquals("Чаты",LayoutPolicy.tab("Личные чаты Telegram"))}
 @Test fun botRoutes(){assertEquals("Бот",LayoutPolicy.parent("Ответы бота"));assertEquals("Бот",LayoutPolicy.tab("Ответы бота"))}
 @Test fun telegramAuthRoutes(){
  for(page in listOf("Вход по телефону","Вход через QR-код","Telegram API","Личный аккаунт","Отправитель","Telegram Business")){
   assertEquals("Подключение Telegram",LayoutPolicy.parent(page))
   assertEquals("Инструменты",LayoutPolicy.tab(page))
  }
 }
}
