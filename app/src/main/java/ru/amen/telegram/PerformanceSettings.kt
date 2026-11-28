package ru.amen.telegram
import android.content.Context
import android.os.Build
import android.os.PowerManager
object PerformanceSettings{
 fun mode(s:Store)=runCatching{PerformanceMode.valueOf(s.get("performance_mode","BALANCED"))}.getOrDefault(PerformanceMode.BALANCED)
 fun plan(context:Context,s:Store,keep:Boolean=s.flag("keep_model",true)):PerformancePlan{
  val pm=context.getSystemService(PowerManager::class.java)
  return PerformancePolicy.plan(mode(s),Runtime.getRuntime().availableProcessors(),pm.isPowerSaveMode,if(Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else null,keep)
 }
}
