package ru.amen.telegram

/** A foreground Web session is bound to one explicitly selected destination. */
object WebReplyPolicy {
 data class Target(val peer:String,val topic:String,val route:String) {
  fun valid()=peer.matches(Regex("-?[1-9][0-9]{0,18}"))&&
   (topic.isEmpty()||topic.matches(Regex("[1-9][0-9]{0,18}")))&&route.startsWith("#")&&route.length in 2..256
 }
 // The request must first be observed within 30 seconds. Allow bounded local inference time; the DOM destination and message are checked again before sending.
 const val MAX_RESPONSE_AGE_MS=120000L
 const val MAX_ROTATION_CHATS=3
 fun modelFor(override:String?,default:String)=override.orEmpty().ifBlank{default}
 fun matchesBookmark(expected:Target,expectedTitle:String,current:Target,currentTitle:String)=expected.valid()&&expected==current&&expectedTitle.isNotBlank()&&expectedTitle==currentTitle
 fun rotationAllowed(targets:List<Target>)=targets.size in 2..MAX_ROTATION_CHATS&&targets.all{it.valid()}&&targets.map{it.peer to it.topic}.distinct().size==targets.size&&targets.map{it.route}.distinct().size==targets.size
 const val CONSENT="/amen_ai_agree_local "
 const val NOTICE="Это автоматический помощник Amen AI. Если согласен на разовую обработку только своего вопроса локальной моделью на устройстве владельца, отправь /amen_ai_agree_local и вопрос. Не отправляй чужие данные или секреты. Нет облачной обработки, сохранения вопроса в Amen или обучения. Ответ виден в этом чате. Для отказа просто не используй команду."
 fun query(text:String):String?=text.takeIf{it.startsWith(CONSENT)}?.removePrefix(CONSENT)?.trim()?.takeIf{it.isNotEmpty()&&it.length<=500}
 fun eligible(target:Target,current:Target,mid:Long,baseline:Long,stamp:Long,armedAt:Long,now:Long)=
  target.valid()&&target==current&&mid>baseline&&stamp>=armedAt&&stamp<=now+1000L&&now-stamp<=30000L
}
