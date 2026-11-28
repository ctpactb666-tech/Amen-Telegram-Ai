package ru.amen.telegram

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import java.io.File
import java.util.concurrent.Executors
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
 private val timer=Executors.newSingleThreadScheduledExecutor()
 @Synchronized fun loaded():Boolean=engine!=null||ggufLoaded
 @Synchronized fun release(){cancelExpiry();closeEngine()}
 private fun cancelExpiry(){expiryGeneration++;expiry?.cancel(false);expiry=null}
 private fun closeEngine(){val old=engine;engine=null;fingerprint="";resident=false;runCatching{old?.close()};if(ggufLoaded){ggufLoaded=false;GgufEngine.close()}}
 private fun schedule(seconds:Int){
  cancelExpiry()
  if(seconds<=0){closeEngine();return}
  val generation=expiryGeneration
  expiry=timer.schedule({synchronized(this){if(generation==expiryGeneration){closeEngine();expiry=null}}},seconds.toLong(),TimeUnit.SECONDS)
 }
 private fun open(context:Context,file:File):LlmInference?{
  require(file.isFile&&ModelFiles.supported(file.name)){"Сначала установи модель .task или .gguf"}
  val pm=context.getSystemService(PowerManager::class.java)
  if(Build.VERSION.SDK_INT>=29)check(pm.currentThermalStatus<PowerManager.THERMAL_STATUS_SEVERE){"Телефон перегрет; дай ему остыть"}
  val id=file.absolutePath+":"+file.length()+":"+file.lastModified()
  val am=context.getSystemService(ActivityManager::class.java)
  val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info)
  if(info.lowMemory){closeEngine();error("Недостаточно свободной ОЗУ")}
  if(loaded()&&fingerprint==id)return engine
  closeEngine()
  if(file.extension.equals("gguf",true)){ModelFiles.validate(file,file.name);GgufEngine.open(file);ggufLoaded=true;fingerprint=id;resident=true;return null}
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
  val plan=PerformanceSettings.plan(context,Store(context),keep)
  try{
   val e=open(context,file)
   if(e==null)return GgufEngine.generate(prompt,plan.threads,plan.outputTokens)
   val opts=LlmInferenceSession.LlmInferenceSessionOptions.builder().setTopK(20).setTemperature(0.35f).build()
   val session=LlmInferenceSession.createFromOptions(e,opts)
   try{session.addQueryChunk(prompt);return session.generateResponse()}finally{session.close()}
  }catch(e:Exception){closeEngine();throw e}
  finally{schedule(if(loaded())PerformanceSettings.plan(context,Store(context),keep).keepSeconds else 0)}
 }
 @Synchronized fun trimIfNeeded(context:Context){
  val pm=context.getSystemService(PowerManager::class.java)
  val am=context.getSystemService(ActivityManager::class.java);val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info)
  if(info.lowMemory||pm.isPowerSaveMode||(Build.VERSION.SDK_INT>=29&&pm.currentThermalStatus>=PowerManager.THERMAL_STATUS_SEVERE))release()
 }
 @Synchronized fun delete(file:File):Boolean{release();return file.delete()}
}
