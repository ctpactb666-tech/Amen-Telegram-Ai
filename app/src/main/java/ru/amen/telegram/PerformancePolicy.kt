package ru.amen.telegram
enum class PerformanceMode(val label:String){
 FAST("Скорость"), BALANCED("Баланс"), ECO("Экономия"), CONTINUOUS("24/7")
}
data class PerformancePlan(val keepSeconds:Int,val threads:Int,val outputTokens:Int)
object PerformancePolicy{
 fun plan(mode:PerformanceMode,cores:Int,saver:Boolean,thermal:Int?,keep:Boolean):PerformancePlan{
  val reduced=saver||(thermal!=null&&thermal>=2)
  val effective=if(reduced)PerformanceMode.ECO else mode
  val seconds=when(effective){PerformanceMode.FAST->300;PerformanceMode.BALANCED->120;PerformanceMode.ECO->15;PerformanceMode.CONTINUOUS->60}
  val threads=when(effective){PerformanceMode.FAST->4;PerformanceMode.BALANCED->3;PerformanceMode.ECO->2;PerformanceMode.CONTINUOUS->2}
  val tokens=when(effective){PerformanceMode.FAST->128;PerformanceMode.BALANCED->112;PerformanceMode.ECO->64;PerformanceMode.CONTINUOUS->96}
  return PerformancePlan(if(keep)seconds else 0,threads.coerceAtMost(cores.coerceAtLeast(1)),tokens)
 }
}
