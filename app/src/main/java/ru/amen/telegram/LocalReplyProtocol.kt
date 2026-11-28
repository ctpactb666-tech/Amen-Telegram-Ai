package ru.amen.telegram
object LocalReplyProtocol{
 const val HELP="/amen_ai"
 const val PREFIX="/amen_ai_local "
 const val NOTICE="Это автоматический помощник Amen AI. Для добровольной обработки одного твоего вопроса локальной моделью на телефоне владельца отправь /amen_ai_local и свой вопрос. Вопрос не передаётся облачному ИИ и не используется для обучения; приложение не сохраняет его текст. Без этой команды ИИ не отвечает. В любой момент можно не пользоваться командой. Ответ может быть неточным."
 fun query(text:String):String?=text.takeIf{it.startsWith(PREFIX)}?.removePrefix(PREFIX)?.trim()?.takeIf{it.isNotBlank()&&it.length<=500}
}
