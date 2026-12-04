package ru.amen.telegram
enum class PerformanceMode(val label:String){
 FAST("Скорость"), BALANCED("Баланс"), ECO("Экономия"), CONTINUOUS("24/7")
}
data class PerformancePlan(val keepSeconds:Int,val threads:Int,val outputTokens:Int)
object PerformancePolicy{
 /** Retain the engine briefly for a burst of dialogue, not indefinitely. */
 fun adaptive(base:PerformancePlan,interactive:Boolean,lowMemory:Boolean,saver:Boolean,thermal:Int?,keep:Boolean):PerformancePlan{
  val constrained=lowMemory||saver||(thermal?:0)>=2
  if(constrained)return PerformancePlan(0,minOf(base.threads,2),minOf(base.outputTokens,64))
  if(!interactive)return PerformancePlan(if(keep)minOf(base.keepSeconds,8) else 0,minOf(base.threads,2),minOf(base.outputTokens,96))
  return base.copy(keepSeconds=if(keep)minOf(base.keepSeconds,30) else 0)
 }
 fun webInterval(interactive:Boolean,economy:Boolean,saver:Boolean,thermal:Int?):Long=
  if((thermal?:0)>=2)12000L else if(saver)6000L else if(!interactive&&economy)3000L else 1200L
 /** No wake lock or DOM polling while activity is suspended by the owner schedule. */
 fun webPausedInterval()=15000L
 fun uiInterval(running:Boolean)=if(running)2000L else 5000L
 fun plan(mode:PerformanceMode,cores:Int,saver:Boolean,thermal:Int?,keep:Boolean):PerformancePlan{
  val reduced=saver||(thermal!=null&&thermal>=2)
  val effective=if(reduced)PerformanceMode.ECO else mode
  val seconds=when(effective){PerformanceMode.FAST->300;PerformanceMode.BALANCED->120;PerformanceMode.ECO->15;PerformanceMode.CONTINUOUS->60}
  val threads=when(effective){PerformanceMode.FAST->4;PerformanceMode.BALANCED->3;PerformanceMode.ECO->2;PerformanceMode.CONTINUOUS->2}
  val tokens=when(effective){PerformanceMode.FAST->128;PerformanceMode.BALANCED->112;PerformanceMode.ECO->64;PerformanceMode.CONTINUOUS->96}
  return PerformancePlan(if(keep)seconds else 0,threads.coerceAtMost(cores.coerceAtLeast(1)),tokens)
 }
}
