package ru.amen.telegram

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.webkit.*
import android.widget.*
import android.view.ViewGroup
import android.view.WindowManager
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/** Experimental, visible-only Telegram Web adapter. No session export, JS bridge or background scraping. */
class TelegramWebActivity:Activity(){
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
 private lateinit var web:WebView
 private lateinit var label:TextView
 private lateinit var arm:Button
 private lateinit var stop:Button
 private lateinit var ai:CheckBox
 private lateinit var s:Store
 private lateinit var adapter:String
 private var job:Job?=null
 private var active=false
 private var generation=0L
 private data class Snapshot(val target:WebReplyPolicy.Target,val title:String,val mid:Long,val stamp:Long,val command:String){
  fun expected()=JSONObject().put("peer",target.peer).put("topic",target.topic).put("route",target.route).put("title",title).put("mid",mid.toString()).put("command",command)
 }
 @SuppressLint("SetJavaScriptEnabled")
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
  s=Store(this);adapter=assets.open("amen_web_adapter.js").bufferedReader().use{it.readText().trim()}
  val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(16,23,39))}
  label=TextView(this).apply{setTextColor(Color.WHITE);setPadding(16,8,16,8);text="Telegram Web · войди и открой нужную группу или топик"}
  ai=CheckBox(this).apply{setTextColor(Color.WHITE);text="Локальный ИИ: подтверждаю наличие разрешения Telegram и согласия участников на обработку их собственных вопросов"}
  arm=Button(this).apply{text="Запустить в открытом чате"}
  stop=Button(this).apply{text="Стоп";isEnabled=false}
  val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;addView(arm,LinearLayout.LayoutParams(0,-2,2f));addView(stop,LinearLayout.LayoutParams(0,-2,1f))}
  web=WebView(this).apply{
   settings.javaScriptEnabled=true;settings.domStorageEnabled=true
   settings.allowFileAccess=false;settings.allowContentAccess=false
   settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
   settings.setSupportMultipleWindows(false)
   CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
   webViewClient=object:WebViewClient(){
    override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
     if(!request.isForMainFrame)return false
     val u=request.url
     return u.scheme!="https"||u.host!="web.telegram.org"||u.port !in listOf(-1,443)||!u.path.orEmpty().startsWith("/k/")
    }
    override fun onPageStarted(view:WebView,url:String?,favicon:android.graphics.Bitmap?){if(job!=null)halt("Страница изменилась · запусти снова")}
    override fun onPageFinished(view:WebView,url:String?){CookieManager.getInstance().flush()}
    override fun onRenderProcessGone(view:WebView,detail:RenderProcessGoneDetail):Boolean {halt("Сбой WebView");finish();return true}
   }
  }
  box.addView(label);box.addView(ai);box.addView(row);box.addView(web,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f))
  setContentView(box)
  arm.setOnClickListener{start()}
  stop.setOnClickListener{halt("Остановлено")}
  web.loadUrl("https://web.telegram.org/k/")
 }
 override fun onResume(){super.onResume();active=true;if(::web.isInitialized)web.onResume()}
 override fun onPause(){active=false;halt("Автоответчик остановлен: окно не активно");web.onPause();CookieManager.getInstance().flush();super.onPause()}
 override fun onDestroy(){halt("");scope.cancel();(web.parent as? ViewGroup)?.removeView(web);web.destroy();super.onDestroy()}
 private fun halt(message:String){
  generation++;job?.cancel();job=null
  if(::label.isInitialized&&message.isNotEmpty())label.text=message
  if(::arm.isInitialized){arm.isEnabled=true;stop.isEnabled=false;ai.isEnabled=true}
 }
 private suspend fun eval(expression:String):String=suspendCancellableCoroutine{continuation->
  if(!active){continuation.resume("");return@suspendCancellableCoroutine}
  web.evaluateJavascript(expression){raw->if(continuation.isActive)continuation.resume(raw.orEmpty())}
 }
 private suspend fun snapshot(bound:Snapshot?=null,after:Long=0L,armedAt:Long=0L,allowAi:Boolean=false):Snapshot?{
  val expected=bound?.expected()?.toString()?:"null"
  val result=eval("JSON.stringify(("+adapter+").snapshot("+expected+","+JSONObject.quote(after.toString())+","+armedAt+","+allowAi+"))")
  return runCatching{
   val value=JSONTokener(result).nextValue() as? String?:return null
   val o=JSONObject(value);val t=o.getJSONObject("target")
   val target=WebReplyPolicy.Target(t.getString("peer"),t.getString("topic"),t.getString("route"))
   if(!target.valid())return null
   Snapshot(target,t.getString("title"),o.getString("mid").toLong(),o.getString("stamp").toLong()*1000L,o.optString("command"))
  }.getOrNull()
 }
 private fun start(){
  if(job!=null||!active)return
  val epoch=++generation;val useAi=ai.isChecked
  arm.isEnabled=false;stop.isEnabled=true;ai.isEnabled=false
  label.text="Проверка открытого чата…"
  // Focus the official client before checking visible, active DOM.
  web.requestFocus()
  job=scope.launch{
   try{
    delay(350)
    val first=snapshot()?:error("Не удалось однозначно определить чат/топик. Открой его в Telegram Web.")
    val armedAt=System.currentTimeMillis()
    var last=first.mid;var sentAt=0L
    label.text="Автоответчик: "+first.title+" · "+(if(first.target.topic.isBlank())"чат" else "топик "+first.target.topic)
    while(isActive&&active&&epoch==generation){
     delay(2200)
     if(AssistantService.running)error("Останови другую службу Amen перед Web-режимом")
     val next=snapshot(first,last,armedAt,useAi)?:error("Web-интерфейс изменился или чат закрыт")
     if(next.target!=first.target||next.title!=first.title)error("Выбран другой чат или топик. Запусти снова.")
     val now=System.currentTimeMillis()
     if(!WebReplyPolicy.eligible(first.target,next.target,next.mid,last,next.stamp,armedAt,now))continue
     last=next.mid
     if(next.command.isBlank()||now-sentAt<15000L||!ActivityGate.allowed(s))continue
     val answer=if(next.command==LocalReplyProtocol.HELP){if(useAi)WebReplyPolicy.NOTICE else "Это автоматический помощник Amen AI. Сейчас включены только служебные ответы, локальный ИИ отключён."} else {
      val query=WebReplyPolicy.query(next.command)?:continue
      if(!useAi||ModelPolicy.provider(s)!="Локальная модель")continue
      withContext(Dispatchers.IO){Api.localReply(applicationContext,s,query)}
     }
     ensureActive()
     if(!active||epoch!=generation||!ActivityGate.allowed(s)||AssistantService.running||System.currentTimeMillis()-next.stamp>30000L)continue
     if(next.command!=LocalReplyProtocol.HELP&&(!useAi||ModelPolicy.provider(s)!="Локальная модель"))continue
     val out=LocalReplyProtocol.disclose(answer)
     val res=eval("("+adapter+").send("+next.expected().toString()+","+JSONObject.quote(out)+")")
     val state=runCatching{JSONTokener(res).nextValue() as? String}.getOrNull()
     if(state!="submitted")error("Отправка остановлена: "+(state?:"нет подтверждения")+"; проверь поле ввода вручную")
     sentAt=System.currentTimeMillis()
     s.log("Telegram Web: нажата отправка в выбранном чате; доставка не подтверждена")
    }
   }catch(e:CancellationException){throw e}catch(e:Exception){if(epoch==generation)label.text=e.message?:"Web-режим остановлен"}
   finally{if(epoch==generation){job=null;arm.isEnabled=true;stop.isEnabled=false;ai.isEnabled=true}}
  }
 }
}
