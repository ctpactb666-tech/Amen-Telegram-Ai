package ru.amen.telegram

import android.app.*
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.webkit.*
import android.view.View
import android.view.ViewGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/** Independent user-started Web runtime. A detached renderer is best effort, not a guaranteed transport. */
class WebBackgroundService:Service(){
 data class RecoveryStatus(val reason:String,val failures:Int,val retryAt:Long,val offline:Boolean)
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
 private lateinit var s:Store
 private var web:WebView?=null
 private var host:WebServiceDisplay?=null
 private lateinit var bookmarks:WebBookmarks
 private lateinit var adapter:String
 private var task:Job?=null
 private var loading=true
 private var failed=false
 private var gone=false
 private var stopping=false
 private var lastLoadError=""
 private var terminalHttp=false
 private var stableSince=0L
 private var networkAlert=false
 private data class Upload(val expected:String,val file:java.io.File,val guard:()->Boolean,var claimed:Boolean=false,var supplied:Boolean=false)
 private var pendingUpload:Upload?=null
 private var lastAlertAt=0L
 private var lastAlertKind=""
 private var alertActive=false
 private class RetryConnection(message:String):Exception(message)
 private class ManualConnection(message:String):Exception(message)
 private class SessionState(s:Store){
  val armed=System.currentTimeMillis()
  val baselines=mutableMapOf<WebReplyPolicy.Target,Long>()
  val consent=mutableSetOf<WebReplyPolicy.Target>()
  val groupDialogue=WebGroupDialogue(s,WebInvitationRun.current(s))
  val onlineSession=WebOnlineSession()
  val dialogue=WebDialogueMemory()
  var manualVersion=LearnedManuals(s).revision()
  val contextual=mutableSetOf<WebReplyPolicy.Target>()
  val voiceConsent=mutableMapOf<WebReplyPolicy.Target,Long>()
 }
 private fun sendIssue(result:String?,title:String){
  val reason=WebReplyPolicy.sendFailure(result)
  s.put("web_background_last_send_issue",reason)
  s.log("Web: "+reason)
  publish("Ожидание · "+title+" · "+reason)
  alert("Ошибка отправки",reason)
 }
 private var wake:PowerManager.WakeLock?=null
 private data class Snap(val target:WebReplyPolicy.Target,val title:String,val mid:Long,val stamp:Long,val command:String,val cloudNotice:String="",val noticeRef:String="",val noticeStamp:Long=0L,val noticeSince:Long=0L,val pending:Boolean=false,val senderName:String="",val quoted:String="",val archiveConsent:Boolean=false,val observedBotId:String="",val replyRequired:Boolean=false){
  fun expected()=JSONObject().put("peer",target.peer).put("topic",target.topic).put("route",target.route).put("title",title).put("mid",mid.toString()).put("command",command).put("cloudNotice",cloudNotice).put("noticeRef",noticeRef).put("noticeStamp",noticeStamp).put("noticeSince",noticeSince).put("replyRequired",replyRequired)
 }
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();s=Store(this);bookmarks=WebBookmarks(s);getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("amen_web_service","Amen · фоновый Web",NotificationManager.IMPORTANCE_LOW));getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("amen_web_failure","Amen · ошибки Web",NotificationManager.IMPORTANCE_DEFAULT))}
 private fun notification():Notification{
  val stop=PendingIntent.getService(this,81,Intent(this,WebBackgroundService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val open=PendingIntent.getActivity(this,82,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  return Notification.Builder(this,"amen_web_service").setSmallIcon(R.drawable.ic_amen).setContentTitle(if(verified)"Amen AI · Работает" else "Amen AI · Фоновая служба").setContentText(status).setStyle(Notification.BigTextStyle().bigText(status)).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).setContentIntent(open).addAction(Notification.Action.Builder(null,"Остановить",stop).build()).build()
 }
 private fun publish(value:String,ok:Boolean=false){
  val changed=status!=value||verified!=ok
  lastCheck=if(ok)android.os.SystemClock.elapsedRealtime() else 0L
  status=value;verified=ok
  if(changed)s.put("web_background_status",value)
  if(changed&&running)runCatching{getSystemService(NotificationManager::class.java).notify(81,notification())}
 }
 private fun alert(kind:String,note:String){
  if(!s.flag("web_error_notifications",true))return
  val now=android.os.SystemClock.elapsedRealtime()
  if(lastAlertKind==kind&&now-lastAlertAt<120000L)return
  lastAlertAt=now;lastAlertKind=kind;alertActive=true
  val open=PendingIntent.getActivity(this,83,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val n=Notification.Builder(this,"amen_web_failure").setSmallIcon(R.drawable.ic_amen).setContentTitle("Amen AI · "+kind).setContentText(note.take(240)).setStyle(Notification.BigTextStyle().bigText(note.take(240))).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build()
  runCatching{getSystemService(NotificationManager::class.java).notify(83,n)}
 }
 private fun recovered(){
  if(!alertActive)return
  alertActive=false
  if(!s.flag("web_error_notifications",true))return
  val n=Notification.Builder(this,"amen_web_failure").setSmallIcon(R.drawable.ic_amen).setContentTitle("Amen AI · Работа восстановлена").setContentText("Фоновая служба продолжает работу.").setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build()
  runCatching{getSystemService(NotificationManager::class.java).notify(83,n)}
 }
 private fun reportFailure(message:String){
  val note=message.take(240)
  s.putDurable("web_background_error",note)
  publish(note)
  s.log("Фоновый Web: "+note)
  val open=PendingIntent.getActivity(this,83,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val n=Notification.Builder(this,"amen_web_failure").setSmallIcon(R.drawable.ic_amen).setContentTitle("Telegram Web остановлен").setContentText(note).setStyle(Notification.BigTextStyle().bigText(note)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build()
  runCatching{getSystemService(NotificationManager::class.java).notify(83,n)}
 }
 private fun permitted()=running&&!stopping&&s.flag("web_login_confirmed")&&s.flag("consent_platform_permission")&&WebPrivacyPolicy.ready(s)&&s.flag("web_background_requested")&&!AssistantService.running&&ConnectionProfiles.active(s)==ConnectionProfile.WEB
 private fun rows()=bookmarks.all().filter{it.enabled}
 private fun allowed(row:WebBookmark)=permitted()&&rows().any{it.target==row.target&&it.title==row.title&&it.model==row.model}
 private fun model(row:WebBookmark)=row.model.ifBlank{ReplyModel.webDefault(s)}
 private fun idleDelay():Long{val pm=getSystemService(PowerManager::class.java);return PerformancePolicy.webInterval(pm.isInteractive,s.flag("web_background_economy",true),pm.isPowerSaveMode,if(android.os.Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else null)}
 private fun acquire(timeout:Long=20000L){val pm=getSystemService(PowerManager::class.java);if(!s.flag("web_background_wake",true)||pm.isPowerSaveMode||(android.os.Build.VERSION.SDK_INT>=29&&pm.currentThermalStatus>=2))return;runCatching{if(wake==null)wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Amen:WebCheck").apply{setReferenceCounted(false)};wake?.acquire(timeout.coerceIn(1000L,60000L))}}
 private fun release(){runCatching{wake?.let{if(it.isHeld)it.release()}}}
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  if(intent?.action=="STOP"){stopping=true;s.setFlag("web_background_requested",false);s.put("web_background_error","");publish("Служба остановлена");task?.cancel();stopSelf();return START_NOT_STICKY}
  if(task?.isActive==true)return START_STICKY
  lastReplyState.value=null;recoveryState.value=null;stableSince=0L;networkAlert=false;running=true;stopping=false;status="Подключение Web";verified=false;lastCheck=0L;s.put("web_background_error","");s.put("web_background_status",status);getSystemService(NotificationManager::class.java).cancel(83);startForeground(81,notification())
  if(!permitted()){s.setFlag("web_background_requested",false);reportFailure("Web не выбран, не запрошен запуск или запущен другой транспорт");stopSelf();return START_NOT_STICKY}
  task=scope.launch{
   var failures=0
   try{
    val session=SessionState(s)
    while(isActive&&permitted()){
     try{
      awaitNetwork()
      if(!permitted())break
      runSession(session)
      break
     }catch(e:CancellationException){throw e}
     catch(e:RetryConnection){
      closeClient();release()
      if(!permitted())break
      val now=android.os.SystemClock.elapsedRealtime()
      failures=WebReplyPolicy.recoveryFailures(failures,stableSince,now);stableSince=0L
      val wait=WebReplyPolicy.recoveryDelay(failures)
      val reason=(e.message?:"Нет связи").take(160)
      s.put("web_background_error",reason)
      networkAlert=true
      alert("Потеря связи",reason+" · выполняется переподключение")
      recoveryState.value=RecoveryStatus(reason,failures,now+wait,false)
      publish("Ожидание связи · "+reason+" · повтор через "+wait/1000+" с")
      // Honor the full backoff even if Android changes network.
      delay(wait)
     }
    }
   }catch(e:CancellationException){throw e}
   catch(e:Exception){reportFailure(e.message?:"Web остановлен; требуется проверка")}
   finally{
    release();verified=false;recoveryState.value=null
    if(currentCoroutineContext().isActive&&!stopping){
     s.setFlag("web_background_requested",false)
     if(!s.flag("consent_platform_permission"))reportFailure("Автоматизация остановлена: разрешение отозвано")
    }
    stopSelf()
   }
  }
  return START_STICKY
 }
 private suspend fun awaitNetwork(){
  var wait=2000L
  while(currentCoroutineContext().isActive&&permitted()&&NetworkRecovery.snapshot(applicationContext).offline){
   release();stableSince=0L
   recoveryState.value=RecoveryStatus("Нет сети Android",0,0L,true)
   publish("Нет сети Android · ожидаю подключения")
   if(!networkAlert){networkAlert=true;alert("Потеря связи","Интернет недоступен. Служба ожидает восстановления сети.")}
   delay(wait);wait=NetworkRecoveryPolicy.waitMillis(wait)
  }
  if(permitted())recoveryState.value=null
 }
 private suspend fun runSession(session:SessionState){
  var lastResourceCheck=0L
  val monitor=ResourceMonitor(applicationContext)
  val selected=rows()
  val blocker=WebSetupReadiness.blocker(s.flag("web_login_confirmed"),WebPrivacyPolicy.ready(s),WebReplyPolicy.selectedTargetsReady(selected.map{it.target}),selected.isNotEmpty()&&selected.all{WebModelChoice.ready(applicationContext,s,model(it))},s.flag("consent_platform_permission"))
  check(blocker==null){blocker?.explanation.orEmpty()}
  if(selected.all{WebModelChoice.online(model(it))!=null}&&LocalEngine.isResident())LocalEngine.requestRelease()
  if(!::adapter.isInitialized)adapter=assets.open("amen_web_adapter.js").bufferedReader().use{it.readText().trim()}.replace(Regex("\\}\\)\\(\\)\\s*$"),"})(true)")
  val armed=session.armed
  val baselines=session.baselines
  val consent=session.consent
  val groupDialogue=session.groupDialogue
  val onlineSession=session.onlineSession
  val dialogue=session.dialogue
  val contextual=session.contextual
  val voiceConsent=session.voiceConsent
  val targets=selected.map{it.target}
  val regular=targets
  check(WebReplyPolicy.selectedTargetsReady(regular)){"Выбери хотя бы один личный чат, группу или топик."}
  var row=selected.first{it.target==regular.first()}
  var current=connectInitial(row)
  stableSince=android.os.SystemClock.elapsedRealtime()
  s.put("web_background_error","")
  if(!baselines.containsKey(row.target))baselines[row.target]=0L
  var switched=android.os.SystemClock.elapsedRealtime()
  var catchUpBudget=if(selected.size>1)4 else 0
  var pendingPrivate:WebReplyPolicy.Target?=null
  var returnGroup:WebReplyPolicy.Target?=null
  var checkedPrivate=false
  val skipped=mutableMapOf<WebReplyPolicy.Target,Long>()
  var scheduledPause=false
  fun enterScheduledPause(){
   release();stableSince=0L
   if(!scheduledPause){
    scheduledPause=true
    consent.clear();voiceConsent.clear();dialogue.clear();contextual.clear();groupDialogue.clear();onlineSession.clear()
    if(LocalEngine.isResident())LocalEngine.requestRelease()
   }
   publish("Пауза по расписанию")
  }
  while(currentCoroutineContext().isActive&&permitted()){
   if(!ActivityGate.allowed(s)){
    enterScheduledPause()
    delay(PerformancePolicy.webPausedInterval())
    continue
   }
   scheduledPause=false
   acquire(60000L)
   try{
   delay(idleDelay())
   if(!permitted())break
   if(!ActivityGate.allowed(s)){enterScheduledPause();continue}
   ensureViewport()
   val version=withContext(Dispatchers.IO){LearnedManuals(s).revision()}
   if(version!=session.manualVersion){session.manualVersion=version;dialogue.clear();onlineSession.clearContext();groupDialogue.clearHelp()}
   val clock=android.os.SystemClock.elapsedRealtime()
   if(clock-lastResourceCheck>=60000L){
    lastResourceCheck=clock
    if(LocalEngine.isResident())LocalEngine.requestTrim(applicationContext)
    if(s.flag("resource_history",false))withContext(Dispatchers.IO){runCatching{MetricsDb.get(applicationContext).sample(monitor.sample())}}
   }
   acquire(60000L)
    if(failed||gone)connectionFailure(lastLoadError.ifBlank{"Сбой WebView или загрузки Telegram"})
    if(NetworkRecovery.snapshot(applicationContext).offline)throw RetryConnection("Нет сети Android")
    check(allowed(row)){"Разрешения или модель изменились. Перезапусти службу."}
    if(!ActivityGate.allowed(s)){enterScheduledPause();continue}
    val now=android.os.SystemClock.elapsedRealtime()
    if(pendingPrivate!=null||returnGroup!=null&&checkedPrivate||returnGroup==null&&now-switched>=WebReplyPolicy.rotationDwell(regular.size,idleDelay()>3000)){
     val available=targets.filter{(skipped[it]?:0L)<=now||it==row.target||it==returnGroup}
     val dest=WebReplyPolicy.nextSelectedTarget(row.target,available,pendingPrivate,returnGroup)
     val other=selected.firstOrNull{it.target==dest}
     if(other==null){pendingPrivate=null;switched=now}else{
     check(allowed(other)){"Один из чатов отключён"}
     val state=call("navigate",current.expected().toString()+","+JSONObject.quote(other.target.route))
     if(state!="navigation-requested"){sendIssue(state,row.title);switched=android.os.SystemClock.elapsedRealtime();continue}
     val previous=row.target
     val requested=pendingPrivate==other.target
     try{current=awaitTarget(other)}catch(e:RetryConnection){
      if(NetworkRecovery.snapshot(applicationContext).offline)throw e
      skipped[other.target]=android.os.SystemClock.elapsedRealtime()+120000L;pendingPrivate=null;returnGroup=null;checkedPrivate=false
      val fallback=selected.firstOrNull{it.target==previous&&it.target in regular}?:selected.first{it.target==regular.first()}
      row=fallback;current=connectInitial(fallback);switched=android.os.SystemClock.elapsedRealtime();catchUpBudget=4;continue
     }
     row=other
     if(requested){returnGroup=previous;pendingPrivate=null;checkedPrivate=false}else if(row.target==returnGroup){returnGroup=null;checkedPrivate=false}
     if(!baselines.containsKey(row.target))baselines[row.target]=0L
     switched=android.os.SystemClock.elapsedRealtime();catchUpBudget=4
     }
    }
    if(catchUpBudget>0){
     val cursor=baselines[row.target]?:0L
     val state=call("catchUp",current.expected().toString()+","+JSONObject.quote(cursor.toString())+","+armed)
     if(state=="loading"){catchUpBudget--;delay(450);switched=android.os.SystemClock.elapsedRealtime();continue}
     catchUpBudget=0
    }
    val last=baselines[row.target]?:current.mid
    val next=read(current,last,armed,true,row.target in consent,s.flag("web_voice_premium",true)&&(voiceConsent[row.target]?:0L)>System.currentTimeMillis(),groupDialogue.settings(row.target,model(row),onlineSession,true))
    if(next==null||next.target!=row.target||next.title!=row.title){
     if(next!=null){consent.clear();voiceConsent.clear();dialogue.clear();contextual.clear();groupDialogue.clear();onlineSession.clear()}
     stableSince=0L
     publish("Web не подтверждает чат · ожидание")
     current=awaitTarget(row);continue
    }
    groupDialogue.rememberNotice(row.target,model(row),next.noticeRef,next.noticeStamp)
    if(next.pending){publish("Распознаю согласие · "+row.title,true);if(returnGroup!=null&&android.os.SystemClock.elapsedRealtime()-switched>15000L)checkedPrivate=true;continue}
    if(returnGroup!=null)checkedPrivate=true
    publish("Чат проверен · "+row.title,true)
    if(stableSince==0L)stableSince=android.os.SystemClock.elapsedRealtime()
    if(networkAlert){networkAlert=false;s.put("web_background_error","");if(lastAlertKind=="Потеря связи")recovered()}
    if(WebReplyPolicy.eligible(row.target,next.target,next.mid,last,next.stamp,armed,System.currentTimeMillis())){
     baselines[row.target]=next.mid
     if(next.observedBotId.isNotBlank()){IgnoredBotPolicy.learn(s,next.observedBotId);continue}
     val cmd=next.command
     if(cmd.startsWith("@leave:")){val who=cmd.substringAfter(":");onlineSession.forget(row.target,who);withContext(Dispatchers.IO){onlineSession.revokeArchive(s,row.target,who);WebDocumentInbox.revoke(s,row.target,who)}}
     if(cmd=="/amen_revoke"){onlineSession.forget(row.target);withContext(Dispatchers.IO){onlineSession.revokeArchive(s,row.target);WebDocumentInbox.revoke(s,row.target)};consent.remove(row.target);voiceConsent.remove(row.target);dialogue.forget(row.target);contextual.remove(row.target)}
     if(cmd.isNotBlank()){
      if(!WebChatRules(s).get(row.target).valid()) {publish("Правила чата требуют восстановления · "+row.title,true);continue}
      val observedElapsed=android.os.SystemClock.elapsedRealtime()
      if(!allowed(row)||!ActivityGate.allowed(s))continue
      if(cmd.startsWith("@join")||cmd=="/amen_cloud_chat"||cmd=="/amen_ai_chat"){publish("Согласие распознано · "+row.title,true);s.log("Web: получено согласие на диалог")}
      val replyModel=model(row)
      if(cmd.startsWith("@document:")){
       val request=WebDocumentInbox.parse(cmd)?:continue
       val rule=WebChatRules(s).get(row.target)
       if(!rule.readDocuments||!rule.openConversation()||!rule.matches(request.question)||!ReplyModel.ready(applicationContext,replyModel)||IgnoredBotPolicy.blocked(s,row.target,request.sender))continue
       if(if(row.target.peer.startsWith("-"))!groupDialogue.hasMember(row.target,request.sender) else row.target !in consent||request.sender!="private")continue
       if(call("documentVerify",next.expected().toString())!="verified")continue
       val added=withContext(Dispatchers.IO){WebDocumentInbox.add(s,row.target,row.title,next.mid,request,replyModel)}
       if(added){publish("Запрос по документу · "+row.title,true);alert("Документ ожидает анализа","Открой «Документы и медиа», затем выбери файл из Telegram.")}
       continue
      }
      var rememberedQuestion:String?=null
      var preparedArtifact:ChatArtifactQueue.Entry?=null
      val jump=PrivateChatPriority.target(cmd,selected.map{it.target})
      var answer=if(cmd.startsWith("@media:")){
       val who=onlineSession.sender(cmd)?:continue
       if(!onlineSession.mediaGranted(s,row.target,who,replyModel)||!WebChatRules(s).get(row.target).openConversation()||IgnoredBotPolicy.blocked(s,row.target,who))continue
       publish("Vision читает вложение · "+row.title,true)
       val frames=readMedia(next,cmd){allowed(row)&&ActivityGate.allowed(s)&&onlineSession.mediaGranted(s,row.target,who,replyModel)}
       if(frames.isEmpty())"Не удалось прочитать это вложение. Пришли обычное фото или опиши текстом." else try{withContext(Dispatchers.IO){VisionTools.understand(applicationContext,s,replyModel,VisionTools.mediaPrompt(cmd),frames)}}catch(e:CancellationException){throw e}catch(e:Exception){"Vision сейчас недоступна. Пришли текст ошибки."}
      } else if(cmd.startsWith("@manual:"))groupDialogue.manualAnswer(row.target,cmd)?:continue else if(cmd.startsWith("@scm:"))groupDialogue.scmAnswer(row.target,cmd)?:continue else if(cmd.startsWith("@invite:")){WebModelChoice.cloudNotice(s,replyModel).ifBlank{WebModelChoice.LOCAL_NOTICE}} else if(groupDialogue.isControl(cmd)){
        val sender=cmd.substringAfter(':')
        if(cmd.startsWith("@joincloud:")&&next.cloudNotice!=WebModelChoice.cloudNotice(s,replyModel))continue
        val response=groupDialogue.control(row.target,cmd)?:continue
        if(cmd.startsWith("@joincloud:")&&groupDialogue.hasMember(row.target,sender))onlineSession.acceptNotice(s,row.target,sender,replyModel,next.cloudNotice)
        if(cmd.startsWith("@join:")&&next.archiveConsent&&groupDialogue.hasMember(row.target,sender))onlineSession.grantArchive(s,row.target,sender,replyModel)
        response
       }else when(cmd){
       "@private-invite"->WebModelChoice.cloudNotice(s,replyModel).ifBlank{WebModelChoice.LOCAL_NOTICE}
       LocalReplyProtocol.HELP->WebReplyPolicy.NOTICE
       "/amen_cloud_chat"->{if(!onlineSession.acceptNotice(s,row.target,"private",replyModel,next.cloudNotice))continue;consent.add(row.target);contextual.remove(row.target);dialogue.forget(row.target);WebChatRules(s).get(row.target).welcome()}
       "/amen_ai_chat"->{if(next.archiveConsent)onlineSession.grantArchive(s,row.target,"private",replyModel);consent.add(row.target);contextual.remove(row.target);dialogue.forget(row.target);WebChatRules(s).get(row.target).welcome()}
        "/amen_ai_dialog"->{consent.add(row.target);contextual.add(row.target);dialogue.forget(row.target);"Диалог с памятью в ОЗУ до 5 минут включён. Отзыв: /amen_revoke."}
       "/amen_ai_voice"->{if(s.flag("web_voice_premium",true)){voiceConsent[row.target]=System.currentTimeMillis()+120000L;"Отправь одно голосовое в течение двух минут для расшифровки Telegram."}else "Расшифровка отключена."}
       "/amen_revoke"->"Согласие отозвано."
       else->{
        val query=when{
         cmd=="@voice"->{voiceConsent.remove(row.target);publish("Расшифровка Telegram");transcribe(next,row)}
         cmd.startsWith("@text:")&&row.target in consent->cmd.removePrefix("@text:")
         else->groupDialogue.query(row.target,cmd)?:WebReplyPolicy.query(cmd)
        }
        if(query==null){if(cmd=="@voice")"Расшифровка недоступна. Напиши вопрос текстом." else continue}
        else{
           val conversational=cmd.startsWith("@text:")&&row.target in contextual
           val context=if(conversational)dialogue.context(row.target,System.currentTimeMillis()) else ""
           if(DialoguePolicy.acknowledgment(query)&&!onlineSession.hasConversation(row.target,cmd,replyModel,s))continue
           rememberedQuestion=query
           publish("ИИ готовит ответ · "+WebModelChoice.label(replyModel),true)
           if(PrivateChatPriority.requested(cmd)){if(jump!=null)"Хорошо, проверю личку и вернусь сюда." else "Эта личка не включена владельцем в список разрешённых чатов."} else try{withContext(Dispatchers.IO){onlineSession.answer(applicationContext,s,row.target,cmd,query,replyModel,context,next.senderName,next.quoted,next.mid){preparedArtifact=it}}}catch(e:CancellationException){throw e}catch(e:Exception){s.log("Web: ошибка обработки модели ("+e.javaClass.simpleName+")");publish("Модель временно недоступна · ожидаю следующие сообщения");alert("Ошибка модели","Не удалось сформировать ответ. AI продолжает ожидание.");null}?:continue
          }
       }
      }
      val imageRequest=preparedArtifact?.takeIf{it.kind=="image"&&!it.ready}
      if(imageRequest!=null){
       preparedArtifact=null
       val rule=WebChatRules(s).get(row.target);val imageModel=rule.autoImageModel
       val sourcePrompt=rememberedQuestion?.let{ChatArtifactPolicy.parse(it)}?.takeIf{it.kind=="image"}?.prompt
       val who=onlineSession.sender(cmd).orEmpty()
       val stillAllowed={allowed(row)&&ActivityGate.allowed(s)&&replyModel==model(row)&&WebChatRules(s).get(row.target).let{it.canAutoImage()&&it.autoImageModel==imageModel}&&VisionTools.generationAllowed(s)&&!IgnoredBotPolicy.blocked(s,row.target,who)&&System.currentTimeMillis()-next.stamp<=WebReplyPolicy.MAX_RESPONSE_AGE_MS&&(if(cmd.startsWith("@group:"))groupDialogue.query(row.target,cmd)!=null else cmd.startsWith("@text:")&&row.target in consent)&&(WebModelChoice.online(replyModel)==null||onlineSession.granted(s,row.target,who,replyModel))}
       if(stillAllowed()&&sourcePrompt!=null&&AutoImagePolicy.consentedPrompt(sourcePrompt,imageModel)==imageRequest.prompt&&call("artifactVerify",next.expected().toString())=="verified"&&withContext(Dispatchers.IO){ChatArtifactQueue.beginImage(s,imageRequest,row.target,next.mid)}){
        publish("AI создаёт изображение · "+row.title,true)
        try{
         val file=withContext(Dispatchers.IO){VisionTools.generate(applicationContext,s,imageModel,imageRequest.prompt,null,automatic=true,beforeRequest={permitted()&&WebChatRules(s).get(row.target).let{it.canAutoImage()&&it.autoImageModel==imageModel}&&System.currentTimeMillis()-next.stamp<=WebReplyPolicy.MAX_RESPONSE_AGE_MS})}
         val ready=withContext(Dispatchers.IO){ChatArtifactQueue.finishAutoImage(s,imageRequest.id,file.name)}
         if(ready!=null&&stillAllowed()){
          preparedArtifact=ready;answer="Изображение создано."
         }else answer="Изображение сохранено для проверки владельцем."
        }catch(e:CancellationException){throw e}catch(e:Exception){
         withContext(Dispatchers.IO){ChatArtifactQueue.finishAutoImage(s,imageRequest.id,null)}
         answer="Не удалось завершить генерацию. Запрос сохранён для проверки владельцем; автоматического повтора не будет."
         alert("Генерация изображения требует проверки","Проверь лимит, модель и расходы OpenRouter.")
        }
       }else answer="Автоматическая генерация недоступна. Запрос сохранён для владельца."
      }
      val wait=WebReplyPolicy.autoReplyWait(observedElapsed,android.os.SystemClock.elapsedRealtime(),System.currentTimeMillis(),s.get(WebReplyPolicy.AUTO_SEND_LAST_KEY).toLongOrNull()?:0L)
      if(wait>0L){publish("Пауза отправки · "+row.title,true);delay(wait)}
      currentCoroutineContext().ensureActive()
      if(cmd.startsWith("@media:")&&!onlineSession.mediaGranted(s,row.target,onlineSession.sender(cmd).orEmpty(),replyModel))continue
      if(cmd.startsWith("@group:")&&groupDialogue.query(row.target,cmd)==null)continue
      if(!allowed(row)||!ActivityGate.allowed(s)||!WebChatRules(s).get(row.target).valid()||replyModel!=model(row)||System.currentTimeMillis()-next.stamp>WebReplyPolicy.MAX_RESPONSE_AGE_MS)continue
      if(cmd=="@private-invite"){if(!groupDialogue.invitePending(row.target,model(row)))continue;groupDialogue.markAttempt(row.target,model(row))}
      if(LearnedManuals(s).revision()!=session.manualVersion)continue
      if(cmd.startsWith("@manual:")&&groupDialogue.manualAnswer(row.target,cmd)!=answer)continue
      if(cmd.startsWith("@scm:")&&groupDialogue.scmAnswer(row.target,cmd)!=answer)continue
      s.putDurable(WebReplyPolicy.AUTO_SEND_LAST_KEY,System.currentTimeMillis().toString())
      val outgoing=if(cmd=="@private-invite")answer else onlineSession.formatReply(s,row.target,cmd,replyModel,AssistancePolicy.filter(answer),next.replyRequired)
      val artifact=preparedArtifact
      if(artifact!=null&&WebChatRules(s).get(row.target).let{if(artifact.kind=="image")it.canAutoImage() else it.canAutoSendDocument()}){
       val who=onlineSession.sender(cmd).orEmpty()
       val guard={allowed(row)&&ActivityGate.allowed(s)&&replyModel==model(row)&&WebChatRules(s).get(row.target).let{rule->if(artifact.kind=="image")rule.canAutoImage()&&VisionTools.generationAllowed(s)&&rememberedQuestion?.let{ChatArtifactPolicy.parse(it)}?.let{AutoImagePolicy.consentedPrompt(it.prompt,rule.autoImageModel)}==artifact.prompt else rule.canAutoSendDocument()}&&!IgnoredBotPolicy.blocked(s,row.target,who)&&System.currentTimeMillis()-next.stamp<=WebReplyPolicy.MAX_RESPONSE_AGE_MS&&(if(cmd.startsWith("@group:"))groupDialogue.query(row.target,cmd)!=null else cmd.startsWith("@text:")&&row.target in consent)&&(WebModelChoice.online(replyModel)==null||onlineSession.granted(s,row.target,who,replyModel))}
       val result=try{sendArtifact(next,row,artifact,guard)}catch(e:CancellationException){throw e}catch(e:Exception){"file-unconfirmed"}
       lastReplyState.value=WebReplyPreview(row.title,artifact.file,System.currentTimeMillis(),result=="submitted")
       if(result=="submitted"){s.put("web_background_last_send_issue","");recovered();publish("Файл обнаружен в чате · "+row.title,true)}else{val reason=ArtifactDeliveryPolicy.reason(result)+" · файл сохранён. Проверь чат перед повторной отправкой.";s.put("web_background_last_send_issue",reason);s.setFlag("web_background_requested",false);throw ManualConnection(reason)}
       continue
      }
      val result=send(next,outgoing,row)
      lastReplyState.value=WebReplyPreview(row.title,outgoing.take(2200),System.currentTimeMillis(),result=="submitted")
      if(!WebReplyPolicy.canContinueAfterSend(result)){sendIssue(result,row.title);if(failed||gone)connectionFailure(lastLoadError);continue}
       if(result=="submitted"){s.put("web_background_last_send_issue","");recovered()}
       if(result=="submitted"){
        if(cmd=="@private-invite")groupDialogue.markSubmitted(row.target,model(row))
        if(jump!=null)pendingPrivate=jump
        if(cmd.startsWith("@invite:"))groupDialogue.markSubmitted(row.target,model(row))
        rememberedQuestion?.let{q->if(row.target in contextual)dialogue.record(row.target,q,answer,System.currentTimeMillis());withContext(Dispatchers.IO){onlineSession.recordAnswer(s,row.target,cmd,replyModel,q,answer,next.senderName)}}
        s.log("Web фон: исходящее сообщение обнаружено в чате");publish("Ответ появился в чате · "+row.title,true)
       }else{s.log(WebReplyPolicy.sendFailure(result));publish("Ответ без подтверждения · без повтора · "+row.title,true)}
     }
    }
    current=next

   }finally{release()}
  }
 }
 @android.annotation.SuppressLint("SetJavaScriptEnabled")
 private fun createClient(){
  loading=true;failed=false;gone=false;terminalHttp=false;lastLoadError=""
  val cfg=android.content.res.Configuration(resources.configuration).apply{densityDpi=180;screenWidthDp=480;screenHeightDp=853;smallestScreenWidthDp=480;fontScale=1f}
  web=WebView(createConfigurationContext(cfg)).apply{
   settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.textZoom=100;settings.useWideViewPort=true;settings.loadWithOverviewMode=true;settings.allowFileAccess=false;settings.allowContentAccess=false;settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW;settings.setSupportMultipleWindows(false)
   CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
   webChromeClient=object:WebChromeClient(){
    override fun onShowFileChooser(view:WebView,callback:ValueCallback<Array<android.net.Uri>>,params:FileChooserParams):Boolean{
     val upload=pendingUpload
     if(view!==web||upload==null||upload.claimed||!upload.guard()||params.isCaptureEnabled||params.mode !in listOf(FileChooserParams.MODE_OPEN,FileChooserParams.MODE_OPEN_MULTIPLE)||params.acceptTypes.any{it.isNotBlank()&&it!="*/*"}){
      callback.onReceiveValue(null);return true
     }
     upload.claimed=true
     scope.launch{
      var result:Array<android.net.Uri>?=null
      try{
       if(pendingUpload===upload&&view===web&&upload.guard()&&call("artifactPickerCheck",upload.expected+","+JSONObject.quote(upload.file.name))=="picker-ready"&&pendingUpload===upload&&view===web&&upload.guard()&&upload.file.isFile){
        result=arrayOf(AmenFiles.uri(applicationContext,upload.file));upload.supplied=true
       }
      }finally{callback.onReceiveValue(result)}
     }
     return true
    }
   }
   webViewClient=object:WebViewClient(){
    override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean{if(!request.isForMainFrame)return false;val u=request.url;return u.scheme!="https"||u.host!="web.telegram.org"||u.port !in listOf(-1,443)||!u.path.orEmpty().startsWith("/k/")}
    override fun onPageStarted(view:WebView,url:String?,favicon:android.graphics.Bitmap?){if(web===view){loading=true;stableSince=0L}}
    override fun onPageFinished(view:WebView,url:String?){if(web===view){loading=false;CookieManager.getInstance().flush()}}
    override fun onReceivedError(view:WebView,request:WebResourceRequest,error:WebResourceError){if(web===view&&request.isForMainFrame&&!terminalHttp){lastLoadError="Ошибка сети Web: "+error.errorCode;failed=true;loading=false}}
    override fun onReceivedHttpError(view:WebView,request:WebResourceRequest,errorResponse:WebResourceResponse){if(web===view&&request.isForMainFrame&&!terminalHttp){lastLoadError=WebReplyPolicy.httpFailure(errorResponse.statusCode);terminalHttp=WebReplyPolicy.requiresManualHttp(errorResponse.statusCode);failed=true;loading=false}}
    override fun onRenderProcessGone(view:WebView,detail:RenderProcessGoneDetail):Boolean{
     if(web===view){web=null;gone=true;failed=true;lastLoadError="Процесс WebView завершён Android";previewReady.value=false}
     (view.parent as? ViewGroup)?.removeView(view);view.destroy();return true
    }
   }
   val width=resources.displayMetrics.widthPixels.coerceIn(480,1080)
   val height=resources.displayMetrics.heightPixels.coerceIn(800,1920)
   measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));layout(0,0,width,height)
  }
  web?.let{v->
   val display=WebServiceDisplay(this)
   try{display.attach(v);host=display;activeHost=display;s.put("web_renderer","private-display")}
   catch(e:Exception){display.close();s.put("web_renderer","detached-fallback");s.log("Web: приватный дисплей недоступен ("+e.javaClass.simpleName+")");alert("Ограничение WebView","Android не разрешил отдельное рабочее окно. Используется резервный режим.")}
   v.onResume()
  }
  previewReady.value=activeHost!=null
 }
 private fun ensureViewport(){
  val v=web?:return
  if(v.parent!=null)return
  val w=resources.displayMetrics.widthPixels.coerceIn(480,1080)
  val h=resources.displayMetrics.heightPixels.coerceIn(800,1920)
  if(v.width!=w||v.height!=h){
   v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));v.layout(0,0,w,h)
  }
 }
 private suspend fun evaluate(expr:String):String?=withTimeoutOrNull(7000){
  suspendCancellableCoroutine{c->
   if(!permitted()||loading||failed||gone){c.resume(null);return@suspendCancellableCoroutine}
   val view=web
   if(view==null){c.resume(null);return@suspendCancellableCoroutine}
   view.evaluateJavascript(expr){v->if(c.isActive)c.resume(if(web===view)v else null)}
  }
 }
 private suspend fun invokeAdapter(method:String,args:String,asJson:Boolean=false):String?{
  val raw=evaluate(WebAdapterCall.expression(method,args,asJson))
  // No second call on timeout or uncertain send; only the missing marker proves no action ran.
  return if(WebAdapterCall.missing(raw))evaluate(WebAdapterCall.expression(method,args,asJson,adapter)) else raw
 }
 private suspend fun call(method:String,args:String):String?{val raw=invokeAdapter(method,args)?:return null;return runCatching{JSONTokener(raw).nextValue() as? String}.getOrNull()}
 private suspend fun read(bound:Snap?=null,last:Long=0,armed:Long=0,ai:Boolean=false,ordinary:Boolean=false,voice:Boolean=false,group:String="null"):Snap?{
  val raw=invokeAdapter("snapshot",(bound?.expected()?.toString()?:"null")+","+JSONObject.quote(last.toString())+","+armed+","+ai+","+ordinary+","+voice+","+group,true)?:return null
  return runCatching{
   val o=JSONObject(JSONTokener(raw).nextValue() as String);val t=o.getJSONObject("target")
   val target=WebReplyPolicy.Target(t.getString("peer"),t.getString("topic"),t.getString("route"))
   if(!target.valid())return null
   Snap(target,t.getString("title"),o.getString("mid").toLong(),o.getString("stamp").toLong()*1000L,o.optString("command"),o.optString("cloudNotice"),o.optString("noticeRef"),o.optLong("noticeStamp"),o.optLong("noticeSince"),o.optBoolean("pending"),o.optString("senderName").take(64),o.optString("quoted").take(500),o.optBoolean("archiveConsent"),o.optString("observedBotId"),o.optBoolean("replyRequired"))
  }.getOrNull()
 }
 private fun closeClient(){
  pendingUpload=null
  previewReady.value=false
  val old=web;web=null;gone=true
  activeHost=null
  host?.close();host=null
  if(old!=null){
   runCatching{(old.parent as? ViewGroup)?.removeView(old)}
   runCatching{old.stopLoading()}
   runCatching{CookieManager.getInstance().flush()}
   runCatching{old.destroy()}
  }
 }
 private fun connectionFailure(reason:String):Nothing{
  if(terminalHttp){s.setFlag("web_background_requested",false);throw ManualConnection(reason+" · требуется ручная проверка в Telegram") }
  throw RetryConnection(reason)
 }
 private suspend fun connectInitial(row:WebBookmark):Snap{
  var reason="Web ещё не подтвердил чат"
  awaitNetwork()
  repeat(WebReplyPolicy.CONNECT_ATTEMPTS){index->
   currentCoroutineContext().ensureActive()
   check(allowed(row)){"Разрешение чата изменилось"}
   if(index>0){
    publish("Переподключение "+(index+1)+"/"+WebReplyPolicy.CONNECT_ATTEMPTS+" · "+reason)
    delay(WebReplyPolicy.connectDelay(index))
   }
   if(NetworkRecovery.snapshot(applicationContext).offline)throw RetryConnection("Нет сети Android")
   closeClient()
   try{
    acquire(60000L)
    publish("Загрузка Web · попытка "+(index+1)+"/"+WebReplyPolicy.CONNECT_ATTEMPTS)
    createClient()
    val rootFirst=index>0
    checkNotNull(web).loadUrl("https://web.telegram.org/k/"+if(rootFirst)"" else row.target.route)
    return awaitTarget(row,rootFirst)
   }catch(e:CancellationException){throw e}
   catch(e:RetryConnection){
    reason=(e.message?:"Не удалось открыть Web").take(150)
    s.put("web_background_status",reason)
   }finally{release()}
  }
  throw RetryConnection("Подключение не подтверждено: "+reason)
 }
 private suspend fun awaitTarget(row:WebBookmark,rootFirst:Boolean=false):Snap{
  val until=android.os.SystemClock.elapsedRealtime()+WebReplyPolicy.CONNECT_TIMEOUT_MS
  var detail="ожидание загрузки"
  var routeOpened=!rootFirst
  var retried=false
  val retryAt=android.os.SystemClock.elapsedRealtime()+5000L
  while(android.os.SystemClock.elapsedRealtime()<until){
   currentCoroutineContext().ensureActive()
   check(allowed(row)){"Разрешение чата изменилось"}
   if(failed||gone)connectionFailure(lastLoadError.ifBlank{"Web недоступен"})
   if(NetworkRecovery.snapshot(applicationContext).offline)throw RetryConnection("Нет сети Android")
   val found=read();if(found!=null&&WebReplyPolicy.matchesBookmark(row.target,row.title,found.target,found.title)){publish("Чат проверен · "+row.title,true);return found}
   if(!routeOpened&&!loading){
    when(call("openSavedRoute",JSONObject.quote(row.target.route))){
     "navigation-requested","already-requested","route-in-use"->routeOpened=true
     "draft-exists","confirmation-required"->throw ManualConnection("Открытие темы требует ручной проверки")
    }
   }
   if(!loading&&!retried&&android.os.SystemClock.elapsedRealtime()>=retryAt){
    retried=true
    when(call("retrySavedRoute",JSONObject.quote(row.target.route))){
     "reload-required"->{web?.loadUrl("https://web.telegram.org/k/"+row.target.route);loading=true}
     "navigation-requested"->routeOpened=true
    }
   }
   detail=if(loading)"страница загружается" else when(call("diagnose","")){
    "composer-not-visible","viewport-empty"->"WebView не отображает чат. Открой «Рабочий Web» для проверки."
    "login-or-loading"->"Telegram ожидает загрузку или вход. Открой «Рабочий Web»."
    "chat-not-open"->"Telegram загружен, но тема не открыта. Проверь её в «Рабочий Web»."
    "no-composer"->"поле ввода не найдено. Открой «Рабочий Web».";"ambiguous"->"открыто несколько чатов";"unconfirmed"->"не совпадают адрес чата и заголовок";"inactive"->"страница недоступна";"ready"->"адрес или название не совпадают";else->"WebView не отвечает на проверку"}
   publish("Ожидание Web · "+detail)
   delay(1500)
  }
  throw RetryConnection(detail)
 }
 private suspend fun sendArtifact(next:Snap,row:WebBookmark,entry:ChatArtifactQueue.Entry,guard:()->Boolean):String{
  if(!guard()||entry.peer!=row.target.peer||entry.topic!=row.target.topic||entry.route!=row.target.route||entry.title!=row.title||entry.kind !in listOf("pdf","txt","docx","xlsx","pptx","image")||!ChatArtifactQueue.validFile(entry.kind,entry.file))return "file-target-changed"
  var claimed=false
  var clickPossible=false
  var observed=false
  try{
   if(!guard())return "permission-changed"
   withContext(Dispatchers.IO){claimed=ChatArtifactQueue.claim(s,entry,row.target,next.mid)}
   if(!claimed)return "file-already-claimed"
   val file=withContext(Dispatchers.IO){ArtifactStorage.find(applicationContext,entry.file)?.takeIf{it.isFile}}?:return "file-missing"
   if(withContext(Dispatchers.IO){file.length()} !in 1L..8*1024*1024L)return "file-size"
   if(!guard())return "permission-changed"
   val expected=next.expected().toString();val args=expected+","+JSONObject.quote(file.name)
   if(next.replyRequired){
    val opened=call("openReply",expected);if(opened !in listOf("reply-pending","reply-ready"))return "reply-unavailable"
    var ready=opened=="reply-ready"
    repeat(16){if(!ready){delay(250);if(!guard())return "reply-unavailable";when(call("replyState",expected)){"reply-ready"->ready=true;"reply-pending"->Unit;else->return "reply-unavailable"}}}
    if(!ready)return "reply-unavailable"
   }
   if(!guard())return "permission-changed"
   val upload=Upload(expected,file,guard)
   pendingUpload=upload
   try{
    if(!guard()||call("artifactOpen",args)!="menu-requested")return "attachment-unavailable"
    var picked=false
    repeat(12){if(!picked){delay(250);if(!guard())return "permission-changed";when(call("artifactChoose",args)){"picker-requested"->picked=true;"menu-pending"->Unit;else->return "attachment-unavailable"}}}
    if(!picked)return "attachment-unavailable"
    repeat(24){if(!upload.supplied){delay(250);if(!guard())return "permission-changed"}}
    if(!upload.supplied)return "file-picker-unavailable"
    var submitted=false
    repeat(40){if(!submitted){
     delay(250);if(!guard())return "permission-changed"
     // The bridge may execute a click even if its response is lost.
     clickPossible=true
     when(call("artifactCommit",args)){
      "submitted"->submitted=true
      "preview-pending"->clickPossible=false
      else->return "file-preview-unconfirmed"
     }
    }}
    if(!submitted)return "file-preview-unconfirmed"
    repeat(40){delay(500);if(!guard())return "file-unconfirmed";when(call("artifactConfirm",args)){"observed"->{observed=true;return "submitted"};"changed"->return "file-unconfirmed"}}
    return "file-unconfirmed"
   }finally{pendingUpload=null}
  }finally{
   // Only the owner of the durable claim may finalize it, even on cancellation.
   if(claimed)withContext(NonCancellable+Dispatchers.IO){
    ChatArtifactQueue.delivery(s,entry.id,ArtifactDeliveryPolicy.finalState(clickPossible,observed))
   }
  }
 }
 private suspend fun sendGroupNotice(next:Snap,row:WebBookmark):String?=sendChecked(next,WebModelChoice.cloudNotice(s,model(row)),row,true)
 private suspend fun send(next:Snap,text:String,row:WebBookmark):String?=sendChecked(next,text,row,false)
 private suspend fun sendChecked(next:Snap,text:String,row:WebBookmark,notice:Boolean):String?{
  val expected=next.expected().toString()
  val args=if(notice)expected+","+JSONObject.quote(text) else expected+","+JSONObject.quote(text)+",false"
  if(!notice&&next.replyRequired){
   val opened=call("openReply",expected)
   if(opened !in listOf("reply-pending","reply-ready"))return opened
   var ready=opened=="reply-ready"
   for(i in 0 until 16){
    if(ready)break
    delay(250);currentCoroutineContext().ensureActive()
    if(!allowed(row)||!ActivityGate.allowed(s))return "reply-unavailable"
    when(call("replyState",expected)){
     "reply-ready"->ready=true
     "reply-pending"->Unit
     else->return "reply-unavailable"
    }
   }
   if(!ready)return "reply-unavailable"
  }
  val prepared=call(if(notice)"prepareNotice" else "prepare",args)
  if(prepared!="prepared")return prepared
  repeat(24){
   delay(250);currentCoroutineContext().ensureActive()
   if(!allowed(row)||!ActivityGate.allowed(s)||notice&&(!s.flag("web_auto_invite",true)||!s.flag("web_group_dialog",false)))return "draft-only"
   val result=call(if(notice)"commitNotice" else "commit",args)
   if(result=="submitted"){
    repeat(30){
      delay(500);currentCoroutineContext().ensureActive()
     if(!allowed(row)||!ActivityGate.allowed(s))return "unconfirmed-send"
     when(call("confirmSent",expected+","+JSONObject.quote(text)+","+notice)){
      "observed"->return "submitted"
      "changed"->return "unconfirmed-send"
     }
    }
    return if(allowed(row)&&ActivityGate.allowed(s)&&call("afterSend",expected)=="ready")"unconfirmed-continue" else "unconfirmed-send"
   }
   if(result!="send-not-ready"){
    if(result=="draft-only"&&allowed(row)&&call("recoverDraft",expected+","+JSONObject.quote(text)+","+notice)=="cleared")return "draft-cleared"
    return result
   }
  }
  return if(allowed(row)&&call("recoverDraft",expected+","+JSONObject.quote(text)+","+notice)=="cleared")"draft-cleared" else "send-not-ready"
 }
 private suspend fun readMedia(next:Snap,cmd:String,allowed:()->Boolean):List<String>{
  val frames=linkedSetOf<String>();val limit=if(cmd.contains(":photo:"))1 else 3
  repeat(6){
   currentCoroutineContext().ensureActive();if(!allowed())return emptyList()
   val raw=invokeAdapter("mediaRead",next.expected().toString(),true)?:return frames.toList()
   val o=runCatching{JSONObject(JSONTokener(raw).nextValue() as String)}.getOrNull()?:return frames.toList()
   when(o.optString("status")){
    "ready"->{val frame=o.optString("frame");if(frame.startsWith("data:image/jpeg;base64,")&&frame.length<=1500000)frames.add(frame)}
    "loading"->Unit
    else->return frames.toList()
   }
   if(frames.size>=limit)return frames.toList()
   delay(450)
  }
  return frames.toList()
 }
 private suspend fun transcribe(next:Snap,row:WebBookmark):String?{
  repeat(25){i->
   if(!allowed(row)||!ActivityGate.allowed(s)||!s.flag("web_voice_premium",true))return null
   val raw=invokeAdapter("voiceRead",next.expected().toString()+","+(i==0),true)?:return null
   val o=runCatching{JSONObject(JSONTokener(raw).nextValue() as String)}.getOrNull()?:return null
   when(o.optString("status")){"ready"->return o.optString("text").trim().takeIf{it.isNotBlank()&&it.length<=500};"pending"->delay(1000);else->return null}
  }
  return null
 }
 override fun onTaskRemoved(rootIntent:Intent?){
  if(permitted()){s.log("Web: окно приложения закрыто, фоновая служба продолжает работу");web?.onResume();ensureViewport()}
  super.onTaskRemoved(rootIntent)
 }
 override fun onDestroy(){recoveryState.value=null;lastReplyState.value=null;LocalEngine.requestRelease();stopping=true;running=false;verified=false;lastCheck=0L;scope.cancel();release();closeClient();if(!s.flag("web_background_requested")&&s.get("web_background_error").isBlank())status="Служба остановлена";s.put("web_background_status",status);stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
 companion object{
  private val recoveryState=MutableStateFlow<RecoveryStatus?>(null)
  val recovery=recoveryState.asStateFlow()
  data class WebReplyPreview(val chat:String,val text:String,val at:Long,val confirmed:Boolean)
  private val lastReplyState=MutableStateFlow<WebReplyPreview?>(null)
  val lastReply=lastReplyState.asStateFlow()
  private val previewReady=MutableStateFlow(false)
  val preview=previewReady.asStateFlow()
  @Volatile private var activeHost:WebServiceDisplay?=null
  internal fun previewFrame():WebServiceDisplay.Frame?=activeHost?.preview()
  fun releasePreview(){activeHost?.discardPreview()}
  @Volatile var running=false;private set
  @Volatile var verified=false;private set
  @Volatile var status="Служба не запущена";private set
  @Volatile private var lastCheck=0L
  fun fresh()=WebReplyPolicy.freshCheck(running,verified,lastCheck,android.os.SystemClock.elapsedRealtime())
  fun displayStatus()=if(running&&verified&&!fresh())"Проверка устарела · ожидаю Web" else status
 }
}
