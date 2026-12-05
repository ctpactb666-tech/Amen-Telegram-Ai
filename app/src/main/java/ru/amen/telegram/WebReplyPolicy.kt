package ru.amen.telegram

/** A foreground Web session is bound to one explicitly selected destination. */
object WebReplyPolicy {
 data class Target(val peer:String,val topic:String,val route:String) {
  fun valid()=peer.matches(Regex("-?[1-9][0-9]{0,18}"))&&
   (topic.isEmpty()||topic.matches(Regex("[1-9][0-9]{0,18}")))&&route.startsWith("#")&&route.length in 2..256
 }
 // The request must first be observed during the current run within five minutes. Allow bounded local inference time; the DOM destination and message are checked again before sending.
 const val MAX_RESPONSE_AGE_MS=300000L
 const val MAX_ROTATION_CHATS=20
 fun selectedTargetsReady(targets:List<Target>)=targets.size in 1..MAX_ROTATION_CHATS&&targets.all{it.valid()}&&targets.map{it.peer to it.topic}.distinct().size==targets.size&&targets.map{it.route}.distinct().size==targets.size
 /** Round-robin across explicitly enabled groups and personal chats; never open unselected peers. */
 fun nextSelectedTarget(current:Target,available:List<Target>,requested:Target?=null,returnTo:Target?=null):Target?{
  val allowed=available.filter{it.valid()}.distinct()
  if(requested!=null&&requested!=current&&requested in allowed)return requested
  if(returnTo!=null&&returnTo!=current&&returnTo in allowed)return returnTo
  if(allowed.isEmpty())return null
  val index=allowed.indexOf(current)
  val next=allowed[(index+1)%allowed.size]
  return next.takeUnless{it==current}
 }
 // Account-wide automatic send budget, including service and consent replies.
 const val AUTO_SEND_INTERVAL_MS=10000L
 const val AUTO_REPLY_MIN_AGE_MS=5000L
 const val AUTO_SEND_LAST_KEY="web_auto_send_last_attempt"
 fun autoSendWait(now:Long,last:Long):Long=if(last<=0L)0L else (AUTO_SEND_INTERVAL_MS-(now-last).coerceIn(0L,AUTO_SEND_INTERVAL_MS)).coerceAtLeast(0L)
 fun autoReplyWait(observedElapsed:Long,nowElapsed:Long,nowWall:Long,lastWall:Long):Long=maxOf((AUTO_REPLY_MIN_AGE_MS-(nowElapsed-observedElapsed).coerceIn(0L,AUTO_REPLY_MIN_AGE_MS)),autoSendWait(nowWall,lastWall))
 // Faster checks for larger lists; keep the existing message freshness gate.
 fun rotationDwell(count:Int,economy:Boolean):Long=if(count<=6){if(economy)15000L else 7000L}else{if(economy)6000L else 2500L}
 const val CHECK_TTL_MS=25000L
 const val CONNECT_ATTEMPTS=3
 const val CONNECT_TIMEOUT_MS=45000L
 fun recoveryDelay(failures:Int)=when(failures.coerceAtLeast(1)){1->15000L;2->30000L;3->60000L;else->120000L}
 const val STABLE_CONNECTION_MS=60000L
 fun recoveryFailures(failures:Int,stableSince:Long,now:Long):Int=if(stableSince>0L&&now>=stableSince&&now-stableSince>=STABLE_CONNECTION_MS)1 else (failures.coerceIn(0,8)+1).coerceAtMost(8)
 fun retrySeconds(deadline:Long,now:Long)=if(deadline<=now)0L else (deadline-now+999L)/1000L
 fun requiresManualHttp(code:Int)=code in listOf(401,403,429)
 fun previewFresh(capturedAt:Long,now:Long)=capturedAt>0L&&now>=capturedAt&&now-capturedAt<=4000L
 fun connectDelay(attempt:Int)=when(attempt){0->0L;1->5000L;else->15000L}
 fun freshCheck(running:Boolean,verified:Boolean,last:Long,now:Long)=running&&verified&&last>0L&&now>=last&&now-last<=CHECK_TTL_MS
 fun canContinueAfterSend(state:String?)=state=="submitted"||state=="unconfirmed-continue"
 fun sendFailure(state:String?)=when(state){
  "unconfirmed-continue"->"Отправка не подтверждена; чат доступен, поле пустое. Продолжаем наблюдение без повтора."
  "sender-not-personal"->"Telegram выбран другой отправитель или анонимный режим. Выбери свой личный аккаунт в поле ввода."
  "target-changed"->"Чат, топик или последнее сообщение изменились. Ответ не отправлен."
  "reply-unavailable","reply-mismatch","reply-pending"->"Не удалось подтвердить точную цитату. Ответ не отправлен."
  "draft-exists"->"В поле ввода уже есть черновик. Сохрани или отправь его самостоятельно."
  "unsafe-composer"->"Открыт режим редактирования, пересылки или отложенной отправки. Закрой его."
  "confirmation-required"->"Telegram требует подтверждения. Проверь окно вручную."
  "invalid-answer"->"Неверный формат сообщения; отправка отменена."
  "draft-not-inserted"->"Не удалось вставить ответ. Проверь поле ввода."
  "unconfirmed-send"->"Telegram получил действие отправки, но исходящее сообщение не обнаружено. Проверь чат. Автоматического повтора не будет."
  "send-not-ready"->"Кнопка отправки Telegram не стала доступна. Текст мог остаться в поле ввода. Проверь его; повторной отправки не будет."
  "draft-cleared"->"Неотправленный черновик AI очищен; продолжаю диалог."
  "draft-only"->"Ответ мог остаться черновиком. Проверь его перед ручной отправкой."
  else->"Результат отправки неизвестен. Проверь чат вручную; автоматического повтора не будет."
 }
 fun canInspect(active:Boolean,loading:Boolean,failed:Boolean,focused:Boolean)=active&&!loading&&!failed&&focused
 fun httpFailure(code:Int)=when(code){
  401,403->"Telegram Web отклонил доступ (HTTP "+code+"). Проверь вход и сеть."
  429->"Telegram Web временно ограничил запросы (HTTP 429). Повтори позже."
  in 500..599->"Ошибка сервера Telegram Web (HTTP "+code+"). Повтори позже."
  else->"Не удалось открыть Telegram Web (HTTP "+code+")."
 }
 fun connectionState(check:String,verifiedAt:Long):String=when(check){
  "loading"->"Загрузка Web"
  "error"->"Ошибка подключения"
  "verified"->"Чат проверен"
  "open"->"Вход или выбор чата"
  else->if(verifiedAt>0L)"Ранее проверен · окно закрыто" else "Вход не подтверждён"
 }
 fun modelFor(override:String?,default:String)=override.orEmpty().ifBlank{default}
 fun matchesBookmark(expected:Target,expectedTitle:String,current:Target,currentTitle:String)=expected.valid()&&expected==current&&expectedTitle.isNotBlank()&&expectedTitle==currentTitle
 fun rotationAllowed(targets:List<Target>)=targets.size in 2..MAX_ROTATION_CHATS&&targets.all{it.valid()}&&targets.map{it.peer to it.topic}.distinct().size==targets.size&&targets.map{it.route}.distinct().size==targets.size
 const val CONSENT="/amen_ai_agree_local "
 const val NOTICE="Это автоматический помощник Amen AI. Если согласен на разовую обработку только своего вопроса локальной моделью на устройстве владельца, отправь /amen_ai_yes и вопрос. Не отправляй чужие данные или секреты. Нет облачной обработки, записи вопроса на диск или обучения. Ответ виден в этом чате. Для обычных сообщений напиши «Согласен на локальные ответы ИИ» (в личке или выбранном топике при включённых правилах). Согласие действует только в текущем сеансе; в группе ответы видны всем. Для отзыва напиши «Отключить ответы ИИ». В личном чате /amen_ai_chat — обычные сообщения без памяти в текущем сеансе; /amen_ai_dialog — согласие на обычные сообщения и хранение последнего вопроса и ответа только в ОЗУ до 5 минут для продолжения беседы; /amen_ai_voice — согласие на расшифровку одного следующего голосового на серверах Telegram и локальный ответ (в течение двух минут). /amen_revoke — отзыв согласия. Без записи текста на диск Amen; контекст очищается при отзыве и завершении сеанса."
 fun query(text:String):String?=listOf(CONSENT,"/amen_ai_yes ").firstOrNull{text.startsWith(it)}?.let{text.removePrefix(it).trim()}?.takeIf{it.isNotEmpty()&&it.length<=500}
 fun eligible(target:Target,current:Target,mid:Long,baseline:Long,stamp:Long,armedAt:Long,now:Long)=
  target.valid()&&target==current&&mid>baseline&&stamp>=armedAt&&stamp<=now+1000L&&now-stamp<=MAX_RESPONSE_AGE_MS
}
