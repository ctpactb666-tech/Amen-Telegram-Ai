package ru.amen.telegram

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ModelDownloadService:Service(){
 data class Transfer(val active:Boolean=false,val label:String="",val detail:String="",val fraction:Float?=null)
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
 private var task:Job?=null
 private var wake:PowerManager.WakeLock?=null
 private var timedOut=false
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("amen_model_download","Загрузка моделей",NotificationManager.IMPORTANCE_LOW))}
 private fun notification(t:Transfer):Notification{
  val open=PendingIntent.getActivity(this,91,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val stop=PendingIntent.getService(this,92,Intent(this,ModelDownloadService::class.java).setAction("CANCEL"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  return Notification.Builder(this,"amen_model_download").setSmallIcon(R.drawable.ic_amen).setContentTitle(t.label.ifBlank{"Загрузка модели"}).setContentText(t.detail).setContentIntent(open).setOngoing(t.active).setProgress(100,((t.fraction?:0f)*100).toInt(),t.active&&t.fraction==null).addAction(Notification.Action.Builder(null,"Отмена",stop).build()).build()
 }
 private fun publish(t:Transfer){
  mutable.value=t
  if(t.active)runCatching{getSystemService(NotificationManager::class.java).notify(91,notification(t))}
 }
 private fun hold(){runCatching{if(wake==null)wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Amen:ModelDownload").apply{setReferenceCounted(false)};wake?.acquire(120000L)}}
 private fun release(){runCatching{wake?.let{if(it.isHeld)it.release()}}}
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  if(intent?.action=="CANCEL"){task?.cancel();if(task==null){mutable.value=Transfer(detail="Загрузка отменена");stopSelf()};return START_NOT_STICKY}
  if(task?.isActive==true)return START_NOT_STICKY
  val url=intent?.getStringExtra("source").orEmpty()
  val hash=intent?.getStringExtra("hash").orEmpty()
  val label=intent?.getStringExtra("label").orEmpty().take(120)
  val useToken=intent?.getBooleanExtra("token",false)==true
  if(url.isBlank()){mutable.value=Transfer(detail="Нет ссылки на модель");stopSelf();return START_NOT_STICKY}
  timedOut=false
  val first=Transfer(true,label,"Подключение…")
  startForeground(91,notification(first));publish(first)
  task=scope.launch{
   try{
    val s=Store(applicationContext)
    val file=withContext(Dispatchers.IO){
     var last=0L;hold()
     ModelFiles.download(applicationContext,url,hash,if(useToken)s.secret("hf") else "",waiting={message->
      release();publish(mutable.value.copy(detail=message))
     }){n,total->
      val now=SystemClock.elapsedRealtime()
      if(now-last>=1000L||n==total){last=now;hold();publish(Transfer(true,label,if(total>0)(n*100/total).toString()+"% · "+n/1048576+" / "+total/1048576+" МБ" else (n/1048576).toString()+" МБ",if(total>0)(n.toDouble()/total).toFloat().coerceIn(0f,1f) else null))}
     }
    }
    if(!file.extension.equals("gguf",true)||GgufEngine.available){s.put("model_Локальная модель",file.name);s.put("provider","Локальная модель")}
    publish(Transfer(detail="Модель скачана: "+file.name))
   }catch(e:CancellationException){publish(Transfer(detail=if(timedOut)"Android остановил длительную загрузку" else "Загрузка отменена"));throw e}
   catch(e:Exception){publish(Transfer(detail="Ошибка загрузки: "+(if(e is IllegalStateException||e is IllegalArgumentException)e.message.orEmpty() else Api.errorMessage(e)).take(200)))}
   finally{release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}
  }
  return START_NOT_STICKY
 }
 override fun onTimeout(startId:Int,fgsType:Int){timedOut=true;task?.cancel();release();mutable.value=Transfer(detail="Android остановил длительную загрузку");stopSelf()}
 override fun onDestroy(){scope.cancel();release();if(mutable.value.active)mutable.value=Transfer(detail="Загрузка остановлена Android");super.onDestroy()}
 companion object{
  private val mutable=MutableStateFlow(Transfer())
  val state=mutable.asStateFlow()
  fun start(context:Context,source:String,hash:String,label:String,useToken:Boolean){
   if(mutable.value.active)return
   mutable.value=Transfer(true,label,"Запуск фоновой загрузки…")
   try{context.startForegroundService(Intent(context,ModelDownloadService::class.java).putExtra("source",source).putExtra("hash",hash).putExtra("label",label).putExtra("token",useToken))}
   catch(e:Exception){mutable.value=Transfer(detail="Не удалось запустить загрузку");throw e}
  }
  fun cancel(context:Context){context.startService(Intent(context,ModelDownloadService::class.java).setAction("CANCEL"))}
 }
}
