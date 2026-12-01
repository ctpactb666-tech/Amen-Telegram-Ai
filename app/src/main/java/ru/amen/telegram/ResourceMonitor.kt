package ru.amen.telegram
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import java.io.File
import kotlin.math.abs

data class ResourceSnapshot(
    val pssKb:Long, val heapBytes:Long, val heapMaxBytes:Long,
    val availableRam:Long, val totalRam:Long,
    val cpuOneCorePercent:Double?, val cpuAllCoresPercent:Double?, val cores:Int,
    val modelBytes:Long, val freeBytes:Long,
    val batteryPercent:Int?, val batteryTempC:Double?, val currentMa:Double?,
    val voltageV:Double?, val dischargeW:Double?, val charging:Boolean?,
    val thermalStatus:Int?, val batterySaver:Boolean, val ignoringOptimizations:Boolean,
    val serviceRunning:Boolean
)
class ResourceMonitor(private val context:Context) {
    private var prevCpu=Process.getElapsedCpuTime()
    private var prevWall=SystemClock.elapsedRealtime()
    private var first=true
    fun sample():ResourceSnapshot {
        val cpu=Process.getElapsedCpuTime();val wall=SystemClock.elapsedRealtime()
        val dt=wall-prevWall;val dc=cpu-prevCpu
        val raw=if(!first&&dt>0&&dc>=0)dc*100.0/dt else null
        first=false;prevCpu=cpu;prevWall=wall
        val cores=Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val mem=Debug.MemoryInfo();Debug.getMemoryInfo(mem)
        val rt=Runtime.getRuntime()
        val am=context.getSystemService(ActivityManager::class.java)
        val ram=ActivityManager.MemoryInfo();am.getMemoryInfo(ram)
        val bm=context.getSystemService(BatteryManager::class.java)
        val b=context.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level=b?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)?:-1
        val scale=b?.getIntExtra(BatteryManager.EXTRA_SCALE,-1)?:-1
        val temp=b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)?.takeIf{it!=Int.MIN_VALUE}?.div(10.0)
        val voltage=b?.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1)?.takeIf{it>0}?.div(1000.0)
        val current=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).takeIf{it!=Int.MIN_VALUE}?.div(1000.0)
        val status=b?.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN)
        val charging=when(status){BatteryManager.BATTERY_STATUS_CHARGING,BatteryManager.BATTERY_STATUS_FULL->true;BatteryManager.BATTERY_STATUS_DISCHARGING,BatteryManager.BATTERY_STATUS_NOT_CHARGING->false;else->null}
        val watts=if(charging==false&&current!=null&&current<0&&voltage!=null)abs(current)*voltage/1000.0 else null
        val pm=context.getSystemService(PowerManager::class.java)
        val dir=File(context.filesDir,"models")
        return ResourceSnapshot(mem.totalPss.toLong(),rt.totalMemory()-rt.freeMemory(),rt.maxMemory(),
            ram.availMem,ram.totalMem,raw,raw?.div(cores),cores,
            dir.listFiles()?.filter{it.isFile&&ModelFiles.supported(it.name)}?.sumOf{it.length()}?:0L,
            context.filesDir.usableSpace,if(level>=0&&scale>0)level*100/scale else null,temp,current,voltage,watts,charging,
            if(Build.VERSION.SDK_INT>=29)pm.currentThermalStatus else null,pm.isPowerSaveMode,
            pm.isIgnoringBatteryOptimizations(context.packageName),AssistantService.running||WebBackgroundService.running)
    }
}
