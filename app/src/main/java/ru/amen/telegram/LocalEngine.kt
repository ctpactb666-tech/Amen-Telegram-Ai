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
 private val timer=Executors.newSingleThreadScheduledExecutor()
 @Synchronized fun loaded():Boolean=engine!=null||ggufLoaded
 @Synchronized fun release(){expiry?.cancel(false);expiry=null;closeEngine()}
 private fun closeEngine(){val old=engine;engine=null;fingerprint="";runCatching{old?.close()};if(ggufLoaded){ggufLoaded=false;GgufEngine.close()}}
 private fun schedule(keep:Boolean){
  expiry?.cancel(false);expiry=null
  if(!keep){closeEngine();return}
  expiry=timer.schedule({synchronized(this){closeEngine();expiry=null}},120,TimeUnit.SECONDS)
 }
 private fun open(context:Context,file:File):LlmInference?{
  require(file.isFile&&ModelFiles.supported(file.name)){"Сначала установи модель .task или .gguf"}
  val pm=context.getSystemService(PowerManager::class.java)
  if(Build.VERSION.SDK_INT>=29)check(pm.currentThermalStatus<PowerManager.THERMAL_STATUS_SEVERE){"Телефон перегрет; дай ему остыть"}
  val id=file.absolutePath+":"+file.length()+":"+file.lastModified()
  if(loaded()&&fingerprint==id)return engine
  closeEngine()
  val am=context.getSystemService(ActivityManager::class.java)
  val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info)
  check(!info.lowMemory){"Недостаточно свободной ОЗУ"}
  if(file.extension.equals("gguf",true)){ModelFiles.validate(file,file.name);GgufEngine.open(file);ggufLoaded=true;fingerprint=id;return null}
  val cap=if(file.name.contains("ekv1280",true))1280 else 2048
  val options=LlmInference.LlmInferenceOptions.builder().setModelPath(file.absolutePath).setMaxTokens(cap).build()
  return LlmInference.createFromOptions(context.applicationContext,options).also{engine=it;fingerprint=id}
 }
 @Synchronized fun warm(context:Context,file:File){
  expiry?.cancel(false);expiry=null
  try{open(context,file);schedule(true)}catch(e:Exception){closeEngine();throw e}
 }
 @Synchronized fun generate(context:Context,file:File,prompt:String,keep:Boolean):String{
  expiry?.cancel(false);expiry=null
  try{
   val e=open(context,file)
   if(e==null)return GgufEngine.generate(prompt)
   val opts=LlmInferenceSession.LlmInferenceSessionOptions.builder().setTopK(20).setTemperature(0.35f).build()
   val session=LlmInferenceSession.createFromOptions(e,opts)
   try{session.addQueryChunk(prompt);return session.generateResponse()}finally{session.close()}
  }catch(e:Exception){closeEngine();throw e}
  finally{schedule(keep&&loaded())}
 }
 @Synchronized fun delete(file:File):Boolean{release();return file.delete()}
}
