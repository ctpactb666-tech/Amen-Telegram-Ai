package ru.amen.telegram
data class SetupStep(val title:String,val detail:String,val ready:Boolean,val destination:String)
object SetupGuide {
 fun bot(token:Boolean,owner:Boolean,model:Boolean,consent:Boolean,chat:Boolean,auto:Boolean):List<SetupStep> = listOf(
  SetupStep("Подключение","Сохрани токен BotFather и проверь доступ к Telegram.",token,"Telegram Business"),
  SetupStep("Владелец","Укажи свой Telegram ID для команд управления.",owner,"Владелец бота"),
  SetupStep("Модель ИИ","Скачай и назначь совместимую локальную модель.",model,"Модели"),
  SetupStep("Согласия","Заполни условия обработки и подтверди разрешение платформы.",consent,"Согласия пользователей"),
  SetupStep("Группы и топики","Выбери хотя бы один чат, если работаешь в группах или Business. Для лички самого бота этот шаг необязателен.",chat,"Чаты"),
  SetupStep("Автоответы","Включи общий переключатель и нужный вид ответов.",auto,"Ответы бота")
 )
 fun web(model:Boolean,verified:Boolean,available:Boolean):List<SetupStep> = listOf(
  SetupStep("Модель ИИ","Выбери скачанную локальную модель для Web.",model,"Модели"),
  SetupStep("Вход в Telegram Web","Открой Web, войди и открой доступный чат. Проверка относится только к последнему открытому чату.",verified,"Telegram Web без API"),
  SetupStep("Другие службы","Останови Bot API или TDLib перед запуском Web.",available,"Telegram Web без API")
 )
 fun next(steps:List<SetupStep>)=steps.firstOrNull{!it.ready}
}
