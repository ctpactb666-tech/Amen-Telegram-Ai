package ru.amen.telegram
import android.content.Context
import android.app.ActivityManager
import android.os.Build
import android.os.PowerManager
object PerformanceSettings{
 fun mode(s:Store)=runCatching{PerformanceMode.valueOf(s.get("performance_mode","BALANCED"))}.getOrDefault(PerformanceMode.BALANCED)
 fun plan(context:Context,s:Store,keep:Boolean=s.flag("keep_model",true)):PerformancePlan{
  val pm=context.getSystemService(PowerManager::class.java)
  val root=RootRuntime.enabled(s)
  val chosen=if(root)runCatching{PerformanceMode.valueOf(s.get("root_profile",mode(s).name))}.getOrDefault(mode(s)) else mode(s).let{if(it==PerformanceMode.CONTINUOUS)PerformanceMode.BALANCED else it}
  val thermal=if(Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else null
  val saver=pm.isPowerSaveMode
  val plan=PerformancePolicy.plan(chosen,Runtime.getRuntime().availableProcessors(),saver,thermal,keep)
  val ram=ActivityManager.MemoryInfo();context.getSystemService(ActivityManager::class.java).getMemoryInfo(ram)
  if(s.flag("performance_auto",true)&&!root)return PerformancePolicy.adaptive(plan,pm.isInteractive,ram.lowMemory||ram.availMem<maxOf(ram.threshold*2,1536L*1024*1024),saver,thermal,keep)
  val manual=if(root)s.get("root_threads").toIntOrNull() else null
  return if(manual!=null&&!saver&&(thermal?:0)<2)plan.copy(threads=manual.coerceIn(1,minOf(4,Runtime.getRuntime().availableProcessors().coerceAtLeast(1)))) else plan
 }
}
