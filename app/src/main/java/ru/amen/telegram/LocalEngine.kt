package ru.amen.telegram

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import java.io.File
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/** Exactly one resident engine; separate session for each request. */
object LocalEngine {
 private var engine:LlmInference?=null
 private var ggufLoaded=false
 private var fingerprint=""
 private var expiry:ScheduledFuture<*>?=null
 private var expiryGeneration=0L
 @Volatile private var resident=false
 fun isResident()=resident
 private val timer=ScheduledThreadPoolExecutor(1).apply{removeOnCancelPolicy=true}
 private val trimQueued=java.util.concurrent.atomic.AtomicBoolean(false)
 private val releaseRequested=java.util.concurrent.atomic.AtomicBoolean(false)
 fun requestRelease(){releaseRequested.set(true);queueTrim(null)}
 fun requestTrim(context:Context){queueTrim(context.applicationContext)}
 private fun queueTrim(context:Context?){
  if(!trimQueued.compareAndSet(false,true))return
  timer.execute{
   try{synchronized(this){if(releaseRequested.getAndSet(false))release() else if(context!=null)trimIfNeeded(context)}}
   finally{trimQueued.set(false);if(releaseRequested.get())queueTrim(null)}
  }
 }
 @Synchronized fun loaded():Boolean=engine!=null||ggufLoaded
 @Synchronized fun release(){cancelExpiry();closeEngine()}
 private fun cancelExpiry(){expiryGeneration++;expiry?.cancel(false);expiry=null}
 private fun closeEngine(){val old=engine;engine=null;fingerprint="";resident=false;runCatching{old?.close()};if(ggufLoaded){ggufLoaded=false;GgufEngine.close()}}
 private fun schedule(seconds:Int){
  cancelExpiry()
  if(seconds<=0||releaseRequested.get()){closeEngine();return}
  val generation=expiryGeneration
  expiry=timer.schedule({synchronized(this){if(generation==expiryGeneration){closeEngine();expiry=null}}},seconds.toLong(),TimeUnit.SECONDS)
 }
 private fun open(context:Context,file:File):LlmInference?{
  require(file.isFile&&file.length()>0&&ModelFiles.supported(file.name)){"Сначала установи неповреждённую модель .task или .gguf"}
  val pm=context.getSystemService(PowerManager::class.java)
  if(Build.VERSION.SDK_INT>=29&&pm.currentThermalStatus>=PowerManager.THERMAL_STATUS_SEVERE){closeEngine();error("Телефон перегрет; дай ему остыть")}
  val id=file.absolutePath+":"+file.length()+":"+file.lastModified()
  val am=context.getSystemService(ActivityManager::class.java)
  val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info)
  if(info.lowMemory){closeEngine();error("Недостаточно свободной ОЗУ. Закрой другие приложения или выбери меньшую модель.")}
  if(loaded()&&fingerprint==id)return engine
  closeEngine()
  if(file.extension.equals("gguf",true)){am.getMemoryInfo(info);check(!info.lowMemory&&LocalRamPolicy.canLoad(file.length(),info.availMem,info.threshold)){"Недостаточно свободной ОЗУ для этой GGUF-модели. Закрой приложения или выбери Q4 / меньшую модель."};ModelFiles.validate(file,file.name);try{GgufEngine.open(file)}catch(e:Exception){runCatching{GgufEngine.close()};throw e};ggufLoaded=true;fingerprint=id;resident=true;return null}
  val cap=if(file.name.contains("ekv1280",true))1280 else 2048
  val options=LlmInference.LlmInferenceOptions.builder().setModelPath(file.absolutePath).setMaxTokens(cap).build()
  return LlmInference.createFromOptions(context.applicationContext,options).also{engine=it;fingerprint=id;resident=true}
 }
 @Synchronized fun warm(context:Context,file:File){
  cancelExpiry()
  try{open(context,file);schedule(PerformanceSettings.plan(context,Store(context),true).keepSeconds)}catch(e:Exception){closeEngine();throw e}
 }
 @Synchronized fun generate(context:Context,file:File,prompt:String,keep:Boolean):String{
  cancelExpiry()
  val store=Store(context)
  val prior=RootRuntime.raisePriority(context,store)
  val started=android.os.SystemClock.elapsedRealtime()
  RootWatchdog.inferenceSince=started
  try{
   val e=open(context,file)
   // Recheck resources after a cold load; memory and temperature can change during loading.
   val plan=PerformanceSettings.plan(context,store,keep)
   val remaining=(WatchdogPolicy.SLOW_MS-(android.os.SystemClock.elapsedRealtime()-started)).coerceAtMost(120000L)
   check(remaining>=15000L){"Загрузка модели заняла слишком много времени; запрос отменён"}
   if(e==null){val cores=CoreAffinity.chosen(context,store);return GgufEngine.generate(prompt,if(cores.isEmpty())plan.threads else minOf(plan.threads,cores.size),plan.outputTokens,remaining.toInt(),cores)}
   val opts=LlmInferenceSession.LlmInferenceSessionOptions.builder().setTopK(20).setTemperature(0.35f).build()
   val session=LlmInferenceSession.createFromOptions(e,opts)
   try{session.addQueryChunk(prompt);val result=session.generateResponse();check(!WatchdogPolicy.overdue(started,android.os.SystemClock.elapsedRealtime())){"Модель ответила слишком поздно; результат отброшен"};return result}finally{session.close()}
  }catch(e:Exception){closeEngine();throw e}
  finally{try{schedule(if(loaded())PerformanceSettings.plan(context,store,keep).keepSeconds else 0)}finally{RootWatchdog.inferenceSince=0L;RootRuntime.restorePriority(prior)}}
 }
 @Synchronized fun trimIfNeeded(context:Context){
  val pm=context.getSystemService(PowerManager::class.java)
  val am=context.getSystemService(ActivityManager::class.java);val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info)
  if(info.lowMemory||pm.isPowerSaveMode||(Build.VERSION.SDK_INT>=29&&pm.currentThermalStatus>=PowerManager.THERMAL_STATUS_MODERATE)||(Store(context).flag("performance_auto",true)&&info.availMem<maxOf(info.threshold*2,1536L*1024*1024)))release()
 }
 @Synchronized fun delete(file:File):Boolean{release();return file.delete()}
}
