package ru.amen.telegram

import java.util.Locale

enum class ReplyTone(val label:String,val instruction:String){
 AUTO("Адаптивный","Подстрой тон под смысл сообщения: дружелюбно в обычном разговоре, делово по работе, серьёзно при важных вопросах."),
 CALM("Спокойный","Отвечай сдержанно и нейтрально, без лишних эмоций."),
 FRIENDLY("Дружелюбный","Общайся естественно и доброжелательно. Уместный лёгкий юмор только в несерьёзной ситуации."),
 FORMAL("Деловой","Пиши официально, ясно и по существу, без фамильярности."),
 FIRM("Твёрдый","Отвечай уверенно, устанавливай границы без агрессии, не унижай собеседника.")
}
enum class Situation { NORMAL, RUDE, SERIOUS, URGENT }
object TonePolicy {
 private fun normalize(text:String)=text.lowercase(Locale.ROOT).replace('ё','е')
 private val rude=Regex("""(?<![\p{L}\p{N}])(?:ты|вы)\s+(?:же\s+)?(?:полный\s+)?(?:идиот(?:ка)?|дебил(?:ка)?|тупой|тупая|дурак|дура|клоун|мразь|урод(?:ина)?)(?![\p{L}\p{N}])|^\s*(?:заткнись|пошел нахуй|иди нахуй)(?:[.!?]|\s|$)""")
 private val quote=Regex("""["«»“”]|(?:^|\s)(?:цитата|процитирую|назвал|назвали|написал|написали|сказал|сказали)(?:\s|:)""")
 private val urgent=Regex("""(?:пожар|не дышит|потерял сознание|потеряла сознание|угроза жизни|сильное кровотечение|хочу умереть|хочу покончить с собой|меня убивают)""")
 private val serious=Regex("""(?:оплат|платеж|деньг|перевод средств|возврат|договор|жалоб|ошибк|сбой|взлом|безопасност|парол|угроз|срочн|болезн|больниц|умер|смерт|проблем|ответственност)""")
 private val unsafeOutput=Regex("""(?<![\p{L}])(?:идиот(?:ка)?|дебил(?:ка)?|мразь|уебок|ублюдок|сука|нахуй|хуй|пизд[\p{L}]*|заткнись)(?![\p{L}])""")
 fun classify(message:String):Situation{
  val t=normalize(message)
  return when{
   urgent.containsMatchIn(t)->Situation.URGENT
   serious.containsMatchIn(t)->Situation.SERIOUS
   !quote.containsMatchIn(t)&&rude.containsMatchIn(t)->Situation.RUDE
   else->Situation.NORMAL
  }
 }
 fun instruction(tone:ReplyTone,message:String):String{
  val base="Без оскорблений, угроз, унижения, сарказма в конфликте и ответного мата. Не делай неподтверждённых обещаний. Пиши литературным грамотным языком, без слов-паразитов и выдуманных слов. Не спорь с замечанием о фактической ошибке; проверь и исправь её."
  val context=when(classify(message)){
   Situation.URGENT->"Ситуация может быть экстренной: без юмора, предложи незамедлительно обратиться за подходящей экстренной помощью и к владельцу; не утверждай, что вызвал помощь."
   Situation.SERIOUS->"Серьёзный вопрос: без шуток и эмодзи. Уточни существенные детали, не выдумывай решения и не подтверждай платежи, права или действия без проверки."
   Situation.RUDE->"Спокойно обозначь границу, предложи вернуться к сути. Не отвечай оскорблением."
   Situation.NORMAL->tone.instruction
  }
  return "$base $context"
 }
 /** Deterministic path for unambiguous conflict and urgent escalation. */
 fun fastReply(message:String,enabled:Boolean):String?=when(classify(message)){
  Situation.URGENT->"Если есть непосредственная опасность, немедленно обратись в местную экстренную службу. Я автоматический помощник и не могу вызвать помощь или гарантировать, что владелец увидит это сообщение."
  Situation.RUDE->if(enabled)"Готов обсудить вопрос по существу, но без личных оскорблений. Давай вернёмся к теме." else null
  else->null
 }
 fun sanitize(answer:String):String?{
  val t=answer.trim()
  if(t.isBlank()||unsafeOutput.containsMatchIn(normalize(t)))return null
  return t
 }
 fun selected(store:Store)=runCatching{ReplyTone.valueOf(store.get("reply_tone","AUTO"))}.getOrDefault(ReplyTone.AUTO)
}
