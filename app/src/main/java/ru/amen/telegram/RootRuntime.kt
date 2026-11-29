package ru.amen.telegram
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.Process

object RootRuntimePolicy{
 fun enabled(licensed:Boolean,requested:Boolean,verifiedAt:Long)=licensed&&requested&&verifiedAt>0L
 fun boot(enabled:Boolean,requested:Boolean,recovery:Boolean)=enabled&&requested&&recovery
 fun wake(enabled:Boolean,requested:Boolean,discovery:Boolean,allowed:Boolean,saver:Boolean,thermal:Int)=enabled&&requested&&!discovery&&allowed&&!saver&&thermal<2
}
object RootRuntime{
 fun enabled(s:Store)=s.flag("root_mode")&&RootRuntimePolicy.enabled(ManualRootLicense(s).active(),true,s.get("root_verified_at").toLongOrNull()?:0L)
 fun bootAllowed(s:Store)=RootRuntimePolicy.boot(enabled(s),s.flag("root_boot"),ServiceRecovery.eligible(s))
 fun wakeAllowed(context:Context,s:Store,discovery:Boolean):Boolean{
  if(!s.flag("root_wake")||!enabled(s))return false
  val pm=context.getSystemService(PowerManager::class.java)
  return RootRuntimePolicy.wake(true,true,discovery,ActivityGate.allowed(s),pm.isPowerSaveMode,if(Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else 0)
 }
 // Only the app's current inference thread; never modifies other processes or system settings.
 fun raisePriority(context:Context,s:Store):Int?{
  if(!s.flag("root_priority")||!enabled(s))return null
  val pm=context.getSystemService(PowerManager::class.java)
  if(pm.isPowerSaveMode||(Build.VERSION.SDK_INT>=29&&pm.currentThermalStatus>=2))return null
  return runCatching{
   val prior=Process.getThreadPriority(Process.myTid())
   if(prior>Process.THREAD_PRIORITY_DEFAULT){Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);prior}else null
  }.getOrNull()
 }
 fun restorePriority(prior:Int?){if(prior!=null)runCatching{Process.setThreadPriority(prior)}}
}
class RootBootReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action!=Intent.ACTION_BOOT_COMPLETED)return
  val s=Store(context)
  if(!RootRuntime.bootAllowed(s))return
  runCatching{context.startForegroundService(Intent(context,AssistantService::class.java).setAction("ROOT_BOOT"))}
   .onFailure{s.log("Root PRO: Android не разрешил автозапуск; запусти бота вручную")}
 }
}
