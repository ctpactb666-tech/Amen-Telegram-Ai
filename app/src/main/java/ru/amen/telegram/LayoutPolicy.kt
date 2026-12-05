package ru.amen.telegram

data class LayoutPlan(val railDp:Int,val gapDp:Int=0,val leftInsetDp:Int=0,val rightInsetDp:Int=0){
 val wide get()=railDp>0
}
object LayoutPolicy{
 fun plan(width:Int,hingeStart:Int?=null,hingeEnd:Int?=null,onboarding:Boolean=false):LayoutPlan{
  if(hingeStart!=null&&hingeEnd!=null&&hingeStart in 1 until width&&hingeEnd in hingeStart until width){
   val left=hingeStart;val right=width-hingeEnd
   if(!onboarding&&left>=180&&right>=260)return LayoutPlan(left,hingeEnd-hingeStart)
   return if(left>=right)LayoutPlan(0,rightInsetDp=width-left) else LayoutPlan(0,leftInsetDp=hingeEnd)
  }
  if(onboarding||width<600)return LayoutPlan(0)
  return LayoutPlan(if(width>=840)240 else 192)
 }
 fun contentWidth(width:Int,plan:LayoutPlan)= (width-plan.railDp-plan.gapDp-plan.leftInsetDp-plan.rightInsetDp).coerceAtLeast(0)
 fun metricColumns(width:Int,fontScale:Float=1f)=when{width/fontScale.coerceAtLeast(1f)>=330->3;width/fontScale.coerceAtLeast(1f)>=220->2;else->1}
 fun shortcutColumns(width:Int,fontScale:Float=1f,compact:Boolean=false)=when{width/fontScale.coerceAtLeast(1f)>=620->if(compact)4 else 3;width/fontScale.coerceAtLeast(1f)>=280->2;else->1}
 fun dashboardColumns(width:Int,fontScale:Float=1f)=if(width/fontScale.coerceAtLeast(1f)>=460)2 else 1
 fun quotaColumns(width:Int,fontScale:Float=1f)=when{width/fontScale.coerceAtLeast(1f)>=300->3;width/fontScale.coerceAtLeast(1f)>=200->2;else->1}
 fun documentColumns(width:Int,fontScale:Float=1f)=when{width/fontScale.coerceAtLeast(1f)>=570->3;width/fontScale.coerceAtLeast(1f)>=330->2;else->1}
 fun wizardColumns(width:Int,fontScale:Float=1f)=if(width/fontScale.coerceAtLeast(1f)>=408)8 else 4
 fun parent(page:String):String=when(page){
  "Фоновый Web"->"Telegram Web без API"
  "Рабочий Web"->"Фоновый Web"
  "Личные чаты Telegram"->"Чаты"
  "Telegram Web без API","Личный аккаунт","Вход по телефону","Вход через QR-код","Telegram API","Отправитель","Telegram Business"->"Подключение Telegram"
  "Папка знаний"->"База знаний"
  "Манера общения","Примеры ответов","База знаний","Контекстная память"->"Обучение"
  "Производительность","История нагрузки"->"Ресурсы"
  "Согласия пользователей","Владелец бота","Ответы бота"->"Бот"
  "Бот"->"Главная"
  "Режим активности"->"Правила ответов"
  "Быстрые ответы"->"Главная"
  "Диагностика","Root PRO","Лицензии Root PRO"->"Настройки"
  "Центр Root PRO"->"Root PRO"
  "Помощь"->"Инструменты"
  "Модели","Ресурсы","Статистика ИИ","Черновики","История","Подключение Telegram","Правила ответов","Поручения","Настройки"->"Инструменты"
  else->"Главная"
 }
 fun tab(page:String):String{
  var current=page
  repeat(5){if(current in listOf("Главная","Чаты","Бот","Обучение","Инструменты"))return current;current=parent(current)}
  return "Главная"
 }
}
