package ru.amen.telegram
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
