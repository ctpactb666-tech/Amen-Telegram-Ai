package ru.amen.telegram

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build

object TaskReminders{
 private const val CHANNEL="owner_tasks"
 private fun alarm(context:Context)=PendingIntent.getBroadcast(context,154,Intent(context,TaskReminderReceiver::class.java).setAction("ru.amen.telegram.TASK_DUE"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
 fun available(context:Context):Boolean{
  val manager=context.getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel(CHANNEL,"Поручения Amen",NotificationManager.IMPORTANCE_DEFAULT))
  return (Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)&&manager.areNotificationsEnabled()&&manager.getNotificationChannel(CHANNEL)?.importance!=NotificationManager.IMPORTANCE_NONE
 }
 @Synchronized fun schedule(context:Context){
  val c=context.applicationContext;val am=c.getSystemService(AlarmManager::class.java);val pi=alarm(c);am.cancel(pi)
  if(!available(c))return
  val next=TaskPolicy.next(TaskStore(c).all())?:return
  // Inexact, no special exact-alarm permission; Android may delay while idle.
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,maxOf(next,System.currentTimeMillis()+1000),pi)
 }
 @Synchronized fun deliver(context:Context){
  val c=context.applicationContext
  if(!available(c))return
  val store=TaskStore(c);val due=store.all().filter{TaskPolicy.due(it,System.currentTimeMillis())}
  if(due.isNotEmpty()){
   val open=PendingIntent.getActivity(c,155,Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
   val n=Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_amen).setContentTitle("Поручения Amen")
    .setContentText("Наступил срок: "+due.size+" поручений. Открой приложение.").setVisibility(Notification.VISIBILITY_SECRET)
    .setAutoCancel(true).setContentIntent(open).build()
   c.getSystemService(NotificationManager::class.java).notify(155,n)
   store.notified(due.map{it.id}.toSet())
  }
  schedule(c)
 }
}
class TaskReminderReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action !in setOf("ru.amen.telegram.TASK_DUE",Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,Intent.ACTION_TIME_CHANGED))return
  val result=goAsync();val app=context.applicationContext
  Thread{
   try{if(intent.action=="ru.amen.telegram.TASK_DUE")TaskReminders.deliver(app) else TaskReminders.schedule(app)}
   catch(_:Exception){/* never include private task data in logs */}
   finally{result.finish()}
  }.start()
 }
}
