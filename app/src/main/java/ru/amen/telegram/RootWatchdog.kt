package ru.amen.telegram

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

object WatchdogPolicy{
 const val SLOW_MS=120000L
 fun overdue(started:Long,now:Long,limit:Long=SLOW_MS)=started>0&&now>=started&&now-started>=limit
 fun shouldNotify(enabled:Boolean,started:Long,now:Long,previous:Long)=enabled&&overdue(started,now)&&started!=previous
}
object RootWatchdog{
 @Volatile var inferenceSince=0L
 @Volatile var pollingSince=0L
 @Volatile var serviceSince=0L
 @Volatile private var lastInferenceAlert=0L
 @Volatile private var lastPollingAlert=0L
 fun describe(now:Long=SystemClock.elapsedRealtime()):String{
  val model=inferenceSince;val polling=pollingSince;val service=serviceSince
  return listOf(
   if(service>0)"Служба: "+((now-service).coerceAtLeast(0)/1000)+" сек." else "Служба остановлена",
   if(model==0L)"ИИ: ожидает запрос" else "ИИ: "+((now-model).coerceAtLeast(0)/1000)+" сек."+if(WatchdogPolicy.overdue(model,now))" · долгое вычисление" else "",
   if(polling==0L)"Сеть: нет активного получения событий" else "Получение событий: "+((now-polling).coerceAtLeast(0)/1000)+" сек."
  ).joinToString("\n")
 }
 @Synchronized fun check(context:Context,s:Store){
  if(!s.flag("root_watchdog")||!RootRuntime.enabled(s))return
  val now=SystemClock.elapsedRealtime();val model=inferenceSince;val poll=pollingSince
  val modelSlow=WatchdogPolicy.shouldNotify(true,model,now,lastInferenceAlert)
  val pollSlow=WatchdogPolicy.shouldNotify(true,poll,now,lastPollingAlert)
  if(!modelSlow&&!pollSlow)return
  if(modelSlow){lastInferenceAlert=model;LocalEngine.requestRelease()}
  if(pollSlow)lastPollingAlert=poll
  val note=if(modelSlow)"Локальный ИИ отвечает дольше двух минут. Модель будет выгружена после завершения операции." else "Получение событий длится дольше двух минут. Проверь сеть."
  s.log("Root PRO: "+note)
  val manager=context.getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("root_watchdog","Root PRO: диагностика",NotificationManager.IMPORTANCE_DEFAULT))
  if(!manager.areNotificationsEnabled())return
  if(android.os.Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return
  val open=PendingIntent.getActivity(context,87,Intent(context,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  runCatching{manager.notify(87,Notification.Builder(context,"root_watchdog").setSmallIcon(R.drawable.ic_amen).setContentTitle("Amen Root PRO").setContentText(note).setContentIntent(open).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build())}
 }
}
