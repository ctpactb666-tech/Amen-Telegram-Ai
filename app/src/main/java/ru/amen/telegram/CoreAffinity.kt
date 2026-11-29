package ru.amen.telegram
import android.content.Context
import android.os.Build
import android.os.PowerManager
import java.io.File

object CoreAffinityPolicy{
 enum class Mode(val label:String){AUTO("Авто (Android)"),EFFICIENT("Экономичные ядра"),FAST("Производительные ядра")}
 fun select(mode:Mode,allowed:Set<Int>,frequencies:Map<Int,Long>):IntArray{
  if(mode==Mode.AUTO||allowed.isEmpty())return intArrayOf()
  val valid=allowed.filter{it in 0..255}.toSet()
  if(valid!=allowed||valid.any{(frequencies[it]?:0)<=0})return intArrayOf()
  val distinct=valid.map{frequencies.getValue(it)}.distinct()
  if(distinct.size<2)return intArrayOf()
  val desired=if(mode==Mode.EFFICIENT)distinct.minOrNull() else distinct.maxOrNull()
  return valid.filter{frequencies[it]==desired}.sorted().toIntArray()
 }
 fun effective(mode:Mode,enabled:Boolean,saver:Boolean,thermal:Int?)=
  if(!enabled||saver||(thermal?:0)>=2)Mode.AUTO else mode
}
object CoreAffinity{
 fun mode(s:Store)=runCatching{CoreAffinityPolicy.Mode.valueOf(s.get("root_affinity","AUTO"))}.getOrDefault(CoreAffinityPolicy.Mode.AUTO)
 fun available():Set<Int> = if(GgufEngine.available)runCatching{GgufEngine.allowedCores().filter{it in 0..255}.toSet()}.getOrDefault(emptySet()) else emptySet()
 private fun frequencies(cores:Set<Int>)=cores.mapNotNull{cpu->
  runCatching{File("/sys/devices/system/cpu/cpu"+cpu+"/cpufreq/cpuinfo_max_freq").readText().trim().toLong()}.getOrNull()?.takeIf{it>0}?.let{cpu to it}
 }.toMap()
 fun chosen(context:Context,s:Store):IntArray{
  val pm=context.getSystemService(PowerManager::class.java)
  val mode=CoreAffinityPolicy.effective(mode(s),RootRuntime.enabled(s),pm.isPowerSaveMode,if(Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else null)
  if(mode==CoreAffinityPolicy.Mode.AUTO)return intArrayOf()
  val allowed=available()
  return CoreAffinityPolicy.select(mode,allowed,frequencies(allowed))
 }
 fun report():String{
  val allowed=available();if(allowed.isEmpty())return "Маска CPU недоступна. Нужна полная сборка GGUF."
  val freq=frequencies(allowed)
  val low=CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.EFFICIENT,allowed,freq)
  val high=CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.FAST,allowed,freq)
  return "Разрешённые ядра: "+allowed.sorted().joinToString()+"\nЭкономичные: "+low.joinToString().ifBlank{"не определены"}+"\nПроизводительные: "+high.joinToString().ifBlank{"не определены"}+"\nЕсли частоты скрыты прошивкой или одинаковы, используется планировщик Android."
 }
}
