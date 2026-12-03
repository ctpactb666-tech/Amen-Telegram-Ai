package ru.amen.telegram
object LocalReplyProtocol{
 const val DISCLOSURE="🤖 Amen AI · Автоответчик"
 fun disclose(text:String,name:String=""):String {
  val body=text.trim().removePrefix(DISCLOSURE).trimStart().removePrefix("Amen AI: ").trimStart()
  val label=name.trim().replace(Regex("[\\r\\n]+")," ").take(48).ifBlank{"Amen AI"}
  return ("🤖 "+label+" · Автоответчик\n"+body).take(3500)
 }
 fun webDisclose(text:String):String{
  val body=text.trim().removePrefix(DISCLOSURE).trimStart().removePrefix("Amen AI: ").removePrefix("AI: ").removePrefix("AI:").trimStart()
  val identity=Regex("""^я\s*[—–-]?\s*(?:ии|ai)[- ]помощник\s*[,—–-]?\s*а не (?:человек[- ]?)?владел(?:ец|ица)(?: этого аккаунта)?[.!]?(?=\s|$)""",RegexOption.IGNORE_CASE)
  return ("AI: "+body.replace(identity,"Я AI-помощник этого аккаунта.")).take(3500)
 }
 fun webReply(text:String,style:Boolean,consented:Boolean,individual:Boolean):String{
  val labeled=webDisclose(text)
  return if(style&&consented&&individual)labeled.removePrefix("AI: ") else labeled
 }
 const val HELP="/amen_ai"
 const val PREFIX="/amen_ai_local "
 const val NOTICE="Это автоматический помощник Amen AI. Для добровольной обработки одного твоего вопроса локальной моделью на телефоне владельца отправь /amen_ai_local и свой вопрос. Вопрос не передаётся облачному ИИ и не используется для обучения; приложение не сохраняет его текст. Без этой команды ИИ не отвечает. В любой момент можно не пользоваться командой. Ответ может быть неточным."
 const val CONTEXT_PREFIX="/amen_ai_context "
 const val FORGET="/amen_ai_forget"
 const val PERSONAL_NOTICE="Amen AI — автоматический помощник. /amen_ai_local вопрос: разовый локальный ответ без памяти. /amen_ai_context вопрос: добровольное использование и сохранение только твоих явно отправленных контекстных вопросов и ответов в ОЗУ до 30 минут после последнего запроса (если владелец включил эту функцию); ответ виден в этом же чате. /amen_ai_forget очищает твою память здесь. Без облака и обучения. Не отправляй чужие данные или секреты."
 fun contextQuery(text:String):String?=text.takeIf{it.startsWith(CONTEXT_PREFIX)}?.removePrefix(CONTEXT_PREFIX)?.trim()?.takeIf{it.isNotBlank()&&it.length<=500}
 fun directQuery(text:String):String?{
  val t=text.trim()
  return query(t)?:t.takeIf{it.isNotBlank()&&it.length<=500&&!it.startsWith("/")&&BotMenuPolicy.action(it)==null&&BotOwnerPolicy.action(it)==null}
 }
 fun query(text:String):String?=text.takeIf{it.startsWith(PREFIX)}?.removePrefix(PREFIX)?.trim()?.takeIf{it.isNotBlank()&&it.length<=500}
}
