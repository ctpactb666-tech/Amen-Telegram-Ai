package ru.amen.telegram
import android.app.*
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
class AssistantService:Service(){
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 private lateinit var s:Store
 private var job:Job?=null
 private var metricsJob:Job?=null
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();s=Store(this);getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("assistant","Amen Telegram AI",NotificationManager.IMPORTANCE_LOW))}
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
 if(intent?.action=="STOP"){running=false;personalRunning=false;runEpoch++;job?.cancel();stopSelf();return START_NOT_STICKY}
 val stop=PendingIntent.getService(this,2,Intent(this,AssistantService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
 val open=PendingIntent.getActivity(this,1,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
 val usePersonal=s.flag("personal_transport")&&SenderPolicy.mode(s)==SenderMode.PERSONAL
  val n=Notification.Builder(this,"assistant").setSmallIcon(R.drawable.ic_amen).setContentTitle("Amen Telegram AI").setContentText(if(usePersonal)"Личный аккаунт: автоматизация" else "Telegram Business: фоновый режим").setOngoing(true).setContentIntent(open).addAction(Notification.Action.Builder(null,"Остановить",stop).build()).build()
 startForeground(10,n)
 if((usePersonal&&PersonalAccount.state.value.phase!="ready")||(!usePersonal&&SenderPolicy.mode(s)==SenderMode.PERSONAL)){stopSelf();return START_NOT_STICKY}
 if(job?.isActive!=true){runEpoch++;running=true;personalRunning=usePersonal;personalStartedAt=System.currentTimeMillis();job=scope.launch{if(usePersonal){while(isActive&&running&&s.flag("personal_transport")&&SenderPolicy.mode(s)==SenderMode.PERSONAL&&PersonalAccount.state.value.phase=="ready")delay(2000);personalRunning=false;running=false;stopSelf()}else poll()}}
 if(metricsJob?.isActive!=true)metricsJob=scope.launch{
 val monitor=ResourceMonitor(applicationContext)
 while(isActive&&running){
 if(s.flag("resource_history",false))runCatching{MetricsDb.get(applicationContext).sample(monitor.sample())}
 if(LocalEngine.isResident())runCatching{LocalEngine.trimIfNeeded(applicationContext)}
 delay(60000)
 }
 }
 return START_NOT_STICKY
 }
 private suspend fun poll(){
 var backoff=1000L;var lastErrorLog=0L;var identity="";var activeToken="";var bot=""
 while(currentCoroutineContext().isActive&&running){
 try{
 if(SenderPolicy.mode(s)!=SenderMode.BOT){running=false;stopSelf();return}
 val token=s.secret("bot");if(token.isBlank()){s.log("Нет Bot Token");stopSelf();return}
 if(activeToken!=token){
 bot=Api.telegram(token,"getMe").getJSONObject("result").getLong("id").toString()
 val webhook=Api.telegram(token,"getWebhookInfo").getJSONObject("result").optString("url")
 if(webhook.isNotBlank()){s.log("У бота активен webhook. Отключите его вручную или используйте отдельного бота.");running=false;stopSelf();return}
 activeToken=token
 }
 val k="offset_"+bot;var offset=s.get(k).toLongOrNull()?:0L
 val allowed=JSONArray().put("business_connection").put("business_message").put("message").put("my_chat_member")
 if(identity!=bot&&offset==0L){
 val a=Api.telegram(token,"getUpdates",JSONObject().put("offset",-1).put("limit",1).put("timeout",0).put("allowed_updates",allowed)).getJSONArray("result")
 if(a.length()>0){offset=a.getJSONObject(0).getLong("update_id")+1;s.putDurable(k,offset.toString())}
 };identity=bot
 val a=Api.telegram(token,"getUpdates",JSONObject().put("offset",offset).put("timeout",45).put("allowed_updates",allowed)).getJSONArray("result")
 for(i in 0 until a.length()){
 currentCoroutineContext().ensureActive();if(!running||SenderPolicy.mode(s)!=SenderMode.BOT||s.secret("bot")!=token)break
 val u=a.getJSONObject(i);s.putDurable(k,(u.getLong("update_id")+1).toString())
 try{handle(token,u)}catch(e:CancellationException){throw e}catch(e:Exception){s.log("Событие пропущено: ошибка обработки; повторная отправка отключена")}
 }
 backoff=1000
 }catch(e:CancellationException){throw e}catch(e:Exception){val now=android.os.SystemClock.elapsedRealtime();if(lastErrorLog==0L||now-lastErrorLog>=60000L){s.log("Telegram: ошибка запроса или подключения");lastErrorLog=now};delay(backoff+kotlin.random.Random.nextLong(0,500));backoff=(backoff*2).coerceAtMost(60000)}
 }
 }
 private suspend fun handle(token:String,u:JSONObject){
 if(u.has("business_connection")){s.log("Обновлено подключение Business");return}
 val directory=ChatDirectory(s,token)
 val membership=u.optJSONObject("my_chat_member")
 if(membership!=null){val ch=membership.optJSONObject("chat")?:return;val kind=ch.optString("type");if(kind=="group"||kind=="supergroup"){val entry=KnownChat(ch.getLong("id"),ch.optString("title"),true,ch.optBoolean("is_forum"));directory.remember(entry);val state=membership.optJSONObject("new_chat_member")?.optString("status");if(state=="left"||state=="kicked")directory.set(entry,false)};return}
 val ordinary=u.optJSONObject("message")
 if(ordinary!=null){handleGroup(token,directory,ordinary);return}
 val m=u.optJSONObject("business_message")?:return
 val chat=m.optJSONObject("chat")?:return;if(chat.optString("type")!="private")return
 val id=chat.optLong("id").toString();val from=m.optJSONObject("from")?:return
 val label=listOf(chat.optString("first_name"),chat.optString("last_name")).filter{it.isNotBlank()}.joinToString(" ")+chat.optString("username").let{if(it.isBlank())"" else " @"+it}
 directory.remember(KnownChat(chat.getLong("id"),label.ifBlank{id},false,false))
 fun permitted()=directory.privateAllowed(chat.getLong("id"))
 if(from.optBoolean("is_bot")||m.has("sender_business_bot"))return
 if(from.optLong("id").toString()!=id){
 if(permitted()){s.put("last_owner_"+id,System.currentTimeMillis().toString());s.log("Ручной ответ: пауза автоответа в чате "+id)};return
 }
 if(m.optString("text").isBlank())return
 if(System.currentTimeMillis()-m.optLong("date")*1000L>ReplyPolicy.MAX_AGE)return
 if(!permitted()){s.log("Пропущен личный чат ID "+id+" (вне списка)");return}
 if(!s.flag("private_enabled")||!s.flag("auto_send")||!ActivityGate.allowed(s)){s.log("Обращение в разрешённом чате "+id+"; автоответ выключен");return}
 val incoming=m.optString("text");val ai=s.flag("local_ai_reply")
 val query=if(ai)LocalReplyProtocol.query(incoming) else null
 val help=ai&&incoming.trim()==LocalReplyProtocol.HELP
 val greeting=if(s.flag("private_greetings"))GreetingPolicy.reply(incoming) else null
 if(ai&&!help&&query==null&&greeting==null)return
 val template=s.get("template").trim();if(!ai&&greeting==null&&(template.isBlank()||template.length>4096))return
 val cid=m.optString("business_connection_id");if(cid.isBlank())return
 val c=Api.telegram(token,"getBusinessConnection",JSONObject().put("business_connection_id",cid)).getJSONObject("result")
 if(!c.optBoolean("is_enabled")||!(c.optJSONObject("rights")?.optBoolean("can_reply")?:c.optBoolean("can_reply")))return
 val k="last_reply_"+id;val interval=if(ai)5000L else ReplyPolicy.MIN_INTERVAL
 fun eligible(now:Long)=ReplyPolicy.eligible(now,m.optLong("date")*1000L,s.get(k).toLongOrNull()?:0L,s.get("last_owner_"+id).toLongOrNull()?:0L,permitted(),s.flag("auto_send")&&s.flag("private_enabled")&&ActivityGate.allowed(s,now),running&&SenderPolicy.mode(s)==SenderMode.BOT,interval)
 val now=System.currentTimeMillis()
 currentCoroutineContext().ensureActive()
 if(s.secret("bot")!=token||!eligible(now))return
 val text=if(greeting!=null)greeting else if(help)LocalReplyProtocol.NOTICE else if(query!=null){
 if(!s.flag("local_ai_reply")||ModelPolicy.provider(s)!="Локальная модель")return
 Api.localReply(applicationContext,s,query)
 }else template
 currentCoroutineContext().ensureActive()
 val sendAt=System.currentTimeMillis()
 if(s.secret("bot")!=token||s.flag("local_ai_reply")!=ai||(query!=null&&ModelPolicy.provider(s)!="Локальная модель")||!eligible(sendAt)||(greeting!=null&&!s.flag("private_greetings")))return
 s.putDurable(k,sendAt.toString());if(!ActivityGate.allowed(s))return;Api.telegram(token,"sendMessage",JSONObject().put("business_connection_id",cid).put("chat_id",chat.getLong("id")).put("text",text).put("reply_parameters",JSONObject().put("message_id",m.getLong("message_id"))))
 s.log((if(greeting!=null)"Отправлено приветствие" else if(query!=null)"Отправлен локальный ИИ-ответ" else if(help)"Отправлено описание ИИ" else "Отправлен шаблон")+" в личный чат "+id)
 }
 private suspend fun handleGroup(token:String,directory:ChatDirectory,m:JSONObject){
 val chat=m.optJSONObject("chat")?:return
 if(chat.optString("type") !in listOf("group","supergroup"))return
 val id=chat.getLong("id");val forum=chat.optBoolean("is_forum")
 val topic=if(forum)m.optLong("message_thread_id",1L).coerceAtLeast(1L) else 0L
 val entry=KnownChat(id,chat.optString("title",id.toString()),true,forum)
 directory.remember(entry)
 if(forum){
 val name=m.optJSONObject("forum_topic_created")?.optString("name")?:m.optJSONObject("forum_topic_edited")?.optString("name")?:if(topic==1L)"Общий" else ""
 directory.remember(entry.copy(topic=topic,topicLabel=name))
 }
 val from=m.optJSONObject("from")?:return
 if(from.optBoolean("is_bot")||m.has("sender_chat")||m.has("via_bot"))return
 if(!SenderPolicy.permitsBotGroup(SenderPolicy.mode(s))||!s.flag("group_greetings")||!s.flag("auto_send")||!directory.groupAllowed(id,forum,topic))return
 val reply=GreetingPolicy.reply(m.optString("text"))?:return
 val now=System.currentTimeMillis();val stamp=m.optLong("date")*1000L
 val k="group_hello_"+id+"_"+topic
 fun allowed()=running&&s.secret("bot")==token&&SenderPolicy.permitsBotGroup(SenderPolicy.mode(s))&&s.flag("group_greetings")&&s.flag("auto_send")&&ActivityGate.allowed(s)&&directory.groupAllowed(id,forum,topic)
 currentCoroutineContext().ensureActive()
 if(!ReplyPolicy.eligible(now,stamp,s.get(k).toLongOrNull()?:0L,0L,allowed(),true,running,60000L))return
 val data=JSONObject().put("chat_id",id).put("text",reply).put("reply_parameters",JSONObject().put("message_id",m.getLong("message_id")))
 if(forum&&topic>1)data.put("message_thread_id",topic)
 if(!allowed())return
 s.putDurable(k,now.toString());if(!allowed())return;Api.telegram(token,"sendMessage",data)
 s.log("Приветствие обычного бота: группа "+id+", топик "+topic)
 }
 override fun onDestroy(){running=false;personalRunning=false;runEpoch++;PersonalMemory.sessions.clear();scope.cancel();super.onDestroy()}
 companion object{@Volatile var running=false;private set
 @Volatile var personalRunning=false;private set
 @Volatile var personalStartedAt=0L;private set
 @Volatile var runEpoch=0L;private set}
}