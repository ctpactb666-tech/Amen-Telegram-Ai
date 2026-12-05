package ru.amen.telegram
internal enum class WebSetupBlock(val step:Int,val explanation:String){
 LOGIN(1,"Подтверди вход в Telegram"),
 PRIVACY(3,"Сначала примени выбранную видимость в Telegram"),
 CHATS(6,"Проверь список чатов: от одного до "+WebReplyPolicy.MAX_ROTATION_CHATS+", без повторов и недоступных адресов"),
 MODELS(6,"Назначь доступную онлайн или локальную модель"),
 PLATFORM(5,"Не подтверждено разрешение на автоматизацию Telegram")
}
internal object WebSetupReadiness{
 fun blocker(login:Boolean,privacy:Boolean,chats:Boolean,models:Boolean,permission:Boolean):WebSetupBlock?=when{
  !login->WebSetupBlock.LOGIN
  !privacy->WebSetupBlock.PRIVACY
  !chats->WebSetupBlock.CHATS
  !models->WebSetupBlock.MODELS
  !permission->WebSetupBlock.PLATFORM
  else->null
 }
}
internal object WebSetupOrder {
 val titles=listOf("Архив памяти","Подключение Telegram","Модель ИИ","Конфиденциальность","Разрешения Android","Правила и обращения","Привязка чатов","Проверка и запуск")
 fun migrate(old:Int)=when(old){0->1;1->3;2->4;3->2;4->5;5->6;6->7;else->0}
 fun restore(s:Store):Int{
  val old=s.get("web_setup_step").toIntOrNull()
  if(s.flag("web_setup_order_v2"))return (old?:0).coerceIn(0,7)
  val next=old?.let(::migrate)?:0
  s.putDurable("web_setup_step",next.toString());s.setFlag("web_setup_order_v2",true);return next
 }
}
