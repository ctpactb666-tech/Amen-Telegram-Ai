package ru.amen.telegram

import java.util.Locale

/** Short, in-memory private dialogue only; callers must obtain explicit session consent. */
internal object DialoguePolicy {
 fun greeting(message:String):String?=social(message,java.time.LocalTime.now().hour,false)
 fun social(message:String,hour:Int,emoji:Boolean):String?{
  val t=message.trim().lowercase(Locale.ROOT).replace(Regex("""[!?.,\s😊☺🙂🌙✨👋❤️]+$"""),"")
  val suffix=if(emoji)" 😊" else ""
  return when(t){
   "доброе утро","с добрым утром"->"Доброе утро! Хорошего дня!"+suffix
   "добрый день"->"Добрый день! Чем могу помочь?"+suffix
   "добрый вечер"->"Добрый вечер!"+suffix
   "спокойной ночи","доброй ночи","сладких снов"->"Спокойной ночи! Хороших снов!"+if(emoji)" 🌙✨" else ""
   "привет","здравствуйте","здравствуй","шалом","всем привет","привет всем"->when(hour){
    in 5..11->"Доброе утро!"+suffix
    in 12..17->"Добрый день!"+suffix
    in 18..23->"Добрый вечер!"+suffix
    else->"Привет! Чем могу помочь?"+suffix
   }
   "спасибо","большое спасибо","благодарю"->"Пожалуйста!"+suffix
   "как дела","как ты","как жизнь"->"Всё нормально, на связи! А у тебя как?"+suffix
   "что нового","что интересного","что нового, что интересного","что нового что интересного","чем занимаешься"->"Пока всё спокойно, общаюсь и отвечаю на вопросы. А у тебя что нового?"+suffix
   "пока","до свидания","до встречи"->"До встречи!"+if(emoji)" 👋" else ""
   else->null
  }
 }
 fun ownerGreeting(message:String,emoji:Boolean):String?{
  val text=message.trim().lowercase(Locale.ROOT).replace('ё','е')
   .replace(Regex("""^(?:иван амен|иван|ваня|вань|ванек)[,!\s]+"""),"")
   .replace(Regex("""[!?.,\s😊☺🙂🌙✨👋❤️]+$"""),"")
  return when(text){
   "привет","здравствуй","здравствуйте"->"Привет!"
   "доброе утро","с добрым утром"->"Доброе утро!"
   "добрый день"->"Добрый день!"
   "добрый вечер"->"Добрый вечер!"
   "спокойной ночи","доброй ночи","сладких снов"->"Спокойной ночи!"+if(emoji)" ❤️" else ""
   "спасибо","большое спасибо"->"Пожалуйста!"
   else->null
  }
 }
 fun quickHelp(message:String):String?{
  val t=message.trim().lowercase(Locale.ROOT).replace('ё','е').trimEnd('?','!','.', ' ')
  if(t !in setOf("как создать бота","как создать телеграм бота","как создать бота в телеграм","как создать бота в telegram","как сделать телеграм бота","как сделать бота в телеграм","как зарегистрировать бота","как создать простого бота в телеграм"))return null
  return "1. Открой @BotFather в Telegram.\n2. Отправь /newbot, придумай имя и уникальный username, оканчивающийся на bot.\n3. Сохрани токен в защищённом месте, никому его не отправляй.\n4. Подключи бота к своей программе через Bot API (например, на Python) и запусти обработчик /start.\n5. Открой бота и проверь /start.\nИнструкция: https://core.telegram.org/bots/tutorial"
 }
 fun acknowledgment(message:String)=message.trim().lowercase(Locale.ROOT).trimEnd('.','!',' ').let{it in setOf("пон","понял","поняла","понятно","ок","окей","ясно","ага","👍")}
 fun quick(message:String,hour:Int,emoji:Boolean,hasContext:Boolean=false):String?=
  if(TonePolicy.classify(message)!=Situation.NORMAL)null else quickHelp(message)?:if(hasContext)null else social(message,hour,emoji)
 fun instruction(hour:Int,emoji:Boolean):String="Местное время устройства владельца (не обязательно собеседника): "+hour+":00 (час). Отвечай на конкретный смысл текущей реплики, а не шаблонным приветствием. Не здоровайся без приветствия собеседника и не начинай каждый ответ с представления. На «что нового?» отвечай обычной разговорной репликой, на «как дела?» — кратко и естественно. Не повторяй «чем могу помочь». На вопросы о создателе используй только подтверждённую справку из базы знаний, если она доступна. Не выдумывай биографию, достижения или текущие занятия. На вопросы о погоде и новостях не выдумывай актуальные данные без источника. "+(if(emoji)"Уместны 1–2 доброжелательных эмодзи, без фамильярности." else "Не добавляй эмодзи без необходимости.")+" Продолжай тему по предыдущим репликам. Короткие «да», «нет», «старт», числа, «я буду», «ты загадывай» относятся к последнему вопросу или правилам игры. Не меняй роли участников игры; не раскрывай загадку, пока не угадали или не попросили ответ. Если собеседник просит сыграть, начни игру, а не перечисляй варианты. Не объясняй, что ты ИИ, без прямого вопроса о личности. При прямом вопросе о личности достаточно сказать: «Я AI-помощник этого аккаунта». Не употребляй формулировки «не человек-владелец», «не владелица», не повторяй представление в обычных ответах. Не обещай долговременное сохранение информации, если оно не выполнено приложением. Обычный ответ — 1–3 коротких предложения, подробно только по просьбе. Поддерживай свободную беседу на русском: юмор, анекдоты, учеба, компьютеры, телефоны, Telegram, бытовые вопросы. Учитывай российский контекст, рубли и доступность сервисов, не предполагая местоположение конкретного человека. На технический вопрос дай конкретные шаги; при переустановке Windows сначала объясни резервное копирование, официальный образ Microsoft, загрузочную флешку (Media Creation Tool или Rufus), выбор загрузки и риск удаления данных. Для Telegram-бота различай регистрацию через BotFather и запуск программы, токен не запрашивай. Не выдавай себя за администратора чужого сервиса и не утверждай, что изменил запись или баланс. Если нет подтвержденных сведений о конкретном боте, уточни вопрос или направь к его поддержке. Не выдумывай команды, ссылки или результат действий."

}
internal class WebDialogueMemory {
 private data class Turn(val text:String,val at:Long)
 private val turns=mutableMapOf<WebReplyPolicy.Target,Turn>()
 private fun privateChat(t:WebReplyPolicy.Target)=t.valid()&&!t.peer.startsWith("-")&&t.topic.isEmpty()
 fun context(t:WebReplyPolicy.Target,now:Long):String{
  if(!privateChat(t))return ""
  val item=turns[t]?:return ""
  if(now<item.at||now-item.at>300000L){turns.remove(t);return ""}
  return item.text
 }
 fun record(t:WebReplyPolicy.Target,question:String,answer:String,now:Long){
  if(!privateChat(t))return
  turns[t]=Turn("Собеседник: "+question.take(200)+"\nПомощник: "+answer.take(240),now)
 }
 fun forget(t:WebReplyPolicy.Target){turns.remove(t)}
 fun clear(){turns.clear()}
}
