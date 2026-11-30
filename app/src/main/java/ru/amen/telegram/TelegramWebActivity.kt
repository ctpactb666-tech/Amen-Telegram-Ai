package ru.amen.telegram

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import java.io.File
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
 private lateinit var rotate:Button
 private lateinit var ai:CheckBox
 private lateinit var inspect:Button
 private lateinit var capture:Button
 private lateinit var modelLabel:TextView
 private lateinit var connectionLabel:TextView
 private lateinit var modelButton:Button
 private lateinit var details:LinearLayout
 private lateinit var retry:Button
 private var pageLoading=true
 private var pageFailed=false
 private var rendererGone=false
 private var pageEpoch=0L
 private var expanded=false
 private var statusJob:Job?=null
 private data class Destination(val target:WebReplyPolicy.Target,val title:String)
 private lateinit var favorites:Button
 private lateinit var pin:Button
 private val selectedChats=linkedMapOf<WebReplyPolicy.Target,String>()
 private val chatModels=mutableMapOf<WebReplyPolicy.Target,String>()
 private var visibleTarget:WebReplyPolicy.Target?=null
 private lateinit var chatSettings:Button
 private lateinit var savedButton:Button
 private lateinit var bookmarks:WebBookmarks
 private var inspectJob:Job?=null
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
  s=Store(this);bookmarks=WebBookmarks(s);adapter=assets.open("amen_web_adapter.js").bufferedReader().use{it.readText().trim()}
  val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(16,23,39))}
  label=TextView(this).apply{setTextColor(Color.WHITE);setPadding(16,8,16,8);text="Личный аккаунт · открой свою группу или топик, затем добавь в выбранные. Бот в группе не нужен."}
  ai=CheckBox(this).apply{setTextColor(Color.WHITE);text="Локальный ИИ: подтверждаю наличие разрешения Telegram и согласия участников на обработку их собственных вопросов"}
  modelLabel=TextView(this).apply{setTextColor(Color.rgb(160,211,244));setPadding(16,0,16,4)}
  connectionLabel=TextView(this).apply{setTextColor(Color.rgb(160,211,244));setPadding(16,4,16,4);text="Подключение: проверка…"}
  modelButton=Button(this).apply{text="Выбрать ИИ"}
  retry=Button(this).apply{text="Перезагрузить Web"}
  inspect=Button(this).apply{text="Проверить чат"}
  capture=Button(this).apply{text="Скриншоты"}
  val toolsRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;addView(inspect,LinearLayout.LayoutParams(0,-2,1f))}
  arm=Button(this).apply{text="Запустить автоответы"}
  stop=Button(this).apply{text="Стоп";isEnabled=false}
  rotate=Button(this).apply{text="Несколько чатов"}
  favorites=Button(this).apply{text="Выбранные (0)"}
  pin=Button(this).apply{text="+ Выбрать чат / топик"}
  chatSettings=Button(this).apply{text="Настроить выбранные чаты"}
  savedButton=Button(this).apply{text="Сохранённые настройки"}
  val chatRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;addView(favorites,LinearLayout.LayoutParams(0,-2,1f));addView(pin,LinearLayout.LayoutParams(0,-2,1f))}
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
    override fun onPageStarted(view:WebView,url:String?,favicon:android.graphics.Bitmap?){
     pageEpoch++;pageLoading=true;pageFailed=false;visibleTarget=null
     inspectJob?.cancel();inspectJob=null
     if(job!=null)halt("Страница изменилась · запусти снова")
     s.put("web_last_check","unconfirmed");connectionLabel.text="Загрузка Telegram Web…";updateControls()
    }
    override fun onPageFinished(view:WebView,url:String?){
     pageLoading=false;CookieManager.getInstance().flush()
     if(!pageFailed)connectionLabel.text="Страница открыта · войди и выбери чат"
     updateControls()
    }
    override fun onReceivedError(view:WebView,request:WebResourceRequest,error:WebResourceError){
     if(request.isForMainFrame)failPage(when(error.errorCode){
      ERROR_HOST_LOOKUP->"Не удалось найти сервер Telegram Web. Проверь интернет и DNS."
      ERROR_CONNECT,ERROR_TIMEOUT->"Нет соединения с Telegram Web. Проверь сеть."
      ERROR_FAILED_SSL_HANDSHAKE->"Ошибка защищённого соединения. Проверь дату, время и сеть."
      else->"Telegram Web не загрузился. Код ошибки: "+error.errorCode
     })
    }
    override fun onReceivedHttpError(view:WebView,request:WebResourceRequest,errorResponse:WebResourceResponse){
     if(request.isForMainFrame)failPage(WebReplyPolicy.httpFailure(errorResponse.statusCode))
    }
    override fun onRenderProcessGone(view:WebView,detail:RenderProcessGoneDetail):Boolean {
     rendererGone=true;failPage("Сбой WebView. Открой Telegram Web заново.")
     (view.parent as? ViewGroup)?.removeView(view);view.destroy();finish();return true
    }
   }
  }
  val top=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  val back=Button(this).apply{text="Назад";setOnClickListener{finish()}}
  val more=Button(this).apply{text="Настройки ▾"}
  top.addView(back,LinearLayout.LayoutParams(0,-2,1f));top.addView(more,LinearLayout.LayoutParams(0,-2,1.5f));top.addView(capture,LinearLayout.LayoutParams(0,-2,1.5f))
  details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;visibility=android.view.View.GONE}
  val modelRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;addView(modelLabel,LinearLayout.LayoutParams(0,-2,1f));addView(modelButton)}
  details.addView(modelRow);details.addView(ai);details.addView(toolsRow);details.addView(chatRow);details.addView(chatSettings);details.addView(savedButton);details.addView(rotate);details.addView(retry)
  more.setOnClickListener{expanded=!expanded;details.visibility=if(expanded)android.view.View.VISIBLE else android.view.View.GONE;more.text=if(expanded)"Скрыть настройки ▴" else "Настройки ▾"}
  val settingsScroll=object:ScrollView(this){override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){val cap=(resources.displayMetrics.heightPixels*0.36f).toInt().coerceAtLeast(1);val available=android.view.View.MeasureSpec.getSize(heightMeasureSpec);val limit=if(android.view.View.MeasureSpec.getMode(heightMeasureSpec)==android.view.View.MeasureSpec.UNSPECIFIED)cap else minOf(cap,available);super.onMeasure(widthMeasureSpec,android.view.View.MeasureSpec.makeMeasureSpec(limit,android.view.View.MeasureSpec.AT_MOST))}}.apply{isFillViewport=false;addView(details)}
  box.addView(top);box.addView(connectionLabel);box.addView(label);box.addView(row);box.addView(settingsScroll,LinearLayout.LayoutParams(-1,-2));box.addView(web,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f))
  setContentView(box)
  arm.setOnClickListener{start()}
  stop.setOnClickListener{halt("Остановлено")}
  rotate.setOnClickListener{chooseRotation()}
  inspect.setOnClickListener{inspectChat()}
  capture.setOnClickListener{toggleCapture()}
  pin.setOnClickListener{pinChat()}
  favorites.setOnClickListener{showSelected()}
  modelButton.setOnClickListener{chooseModel()}
  chatSettings.setOnClickListener{configureChats()}
  savedButton.setOnClickListener{savedMenu()}
  retry.setOnClickListener{confirmReload()}
  refreshModel();updateControls()
  web.loadUrl("https://web.telegram.org/k/")
 }
 private fun failPage(message:String){
  pageEpoch++;pageLoading=false;pageFailed=true;visibleTarget=null
  inspectJob?.cancel();inspectJob=null
  s.put("web_last_check","unconfirmed");s.put("web_last_error",message)
  halt(message);connectionLabel.text="Telegram Web · ошибка загрузки"
  updateControls()
 }
 private fun confirmReload(){
  if(!active||rendererGone||job!=null||inspectJob?.isActive==true)return
  AlertDialog.Builder(this).setTitle("Перезагрузить Telegram Web?")
   .setMessage("Сохрани свой черновик перед перезагрузкой. Автоответы останутся выключенными; выбранные чаты текущего окна нужно подтвердить заново. Сохранённый список на телефоне не удаляется.")
   .setNegativeButton("Отмена",null).setPositiveButton("Перезагрузить"){_,_->
    if(active&&!rendererGone&&job==null){
     halt("Повторная загрузка");selectedChats.clear();chatModels.clear();pendingBookmark=null;visibleTarget=null;ai.isChecked=false
     pageLoading=true;pageFailed=false;s.put("web_last_check","unconfirmed")
     updateControls();web.loadUrl("https://web.telegram.org/k/")
    }
   }.show()
 }
 private fun updateControls(){
  val idle=active&&!rendererGone&&!pageLoading&&!pageFailed&&job==null&&inspectJob?.isActive!=true
  arm.isEnabled=idle;inspect.isEnabled=idle;pin.isEnabled=idle;favorites.isEnabled=idle;rotate.isEnabled=idle;chatSettings.isEnabled=idle;savedButton.isEnabled=idle
  retry.isEnabled=active&&!rendererGone&&job==null&&inspectJob?.isActive!=true
  favorites.text="Выбранные ("+selectedChats.size+")"
 }
 private fun updateFavorites(){
  updateControls()
 }
 private fun pinChat(){
  if(job!=null||inspectJob?.isActive==true||!active||pageLoading||pageFailed||rendererGone)return
  web.requestFocus();label.text="Проверка выбранного чата…"
  inspectJob=scope.launch{
   pin.isEnabled=false;favorites.isEnabled=false;arm.isEnabled=false;inspect.isEnabled=false
   try{
    delay(350)
    val found=withTimeoutOrNull(3000){destination()}
    if(found==null){label.text=diagnosis();return@launch}
    if(found.target !in selectedChats&&selectedChats.size>=50){label.text="Список содержит 50 закладок. Удали ненужные.";return@launch}
    selectedChats[found.target]=found.title
    val saved=pendingBookmark;pendingBookmark=null
    if(saved!=null&&WebReplyPolicy.matchesBookmark(saved.target,saved.title,found.target,found.title)&&saved.model.isNotBlank())chatModels[found.target]=saved.model
    visibleTarget=found.target;refreshModel()
    s.put("web_last_check","verified")
    s.put("web_verified_at",System.currentTimeMillis().toString())
    label.text="Добавлено в выбранные: "+found.title+" · автоответы ещё выключены"
   }finally{if(active){inspectJob=null;updateControls()}}
  }
 }
 private fun showSelected(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{it.key to it.value}
  if(items.isEmpty()){label.text="Открой чат или топик и нажми «+ Чат / топик»";return}
  AlertDialog.Builder(this).setTitle("Выбранные чаты · текущая сессия")
   .setItems(items.map{(target,title)->title+if(target.topic.isBlank())" · чат" else " · топик "+target.topic}.toTypedArray()){_,index->
    val target=items[index].first
    if(!active||!target.valid())return@setItems
    pendingBookmark=null
    halt("Открываю выбранный чат. Проверь адресата перед запуском.")
    web.loadUrl("https://web.telegram.org/k/"+target.route)
   }.setNegativeButton("Закрыть",null)
   .setNeutralButton("Удалить закладку"){_,_->
    AlertDialog.Builder(this).setTitle("Удалить из выбранных")
     .setItems(items.map{it.second+if(it.first.topic.isBlank())"" else " · "+it.first.topic}.toTypedArray()){_,index->
      selectedChats.remove(items[index].first);chatModels.remove(items[index].first);updateFavorites();refreshModel()
     }.setNegativeButton("Отмена",null).show()
   }.show()
 }
 private fun savedMenu(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  AlertDialog.Builder(this).setTitle("Сохранённые настройки Web")
   .setItems(arrayOf("Сохранить выбранные чаты и модели","Открыть сохранённый чат","Удалить сохранённый список")){_,index->
    if(!active||job!=null)return@setItems
    when(index){
     0->{
      if(selectedChats.isEmpty()){label.text="Сначала добавь нужные чаты";return@setItems}
      AlertDialog.Builder(this).setTitle("Сохранить список на телефоне?")
       .setMessage("Будут сохранены названия, адреса чатов и назначенные модели. Сообщения, согласия и статус запуска не сохраняются. При следующем входе каждый чат нужно подтвердить заново. Предыдущий список будет заменён.")
       .setNegativeButton("Отмена",null).setPositiveButton("Сохранить"){_,_->
        if(active&&job==null)runCatching{bookmarks.save(selectedChats.map{(target,title)->WebBookmark(target,title,chatModels[target].orEmpty())})}
         .onSuccess{label.text="Сохранено чатов: "+selectedChats.size}
         .onFailure{label.text="Не удалось сохранить список"}
       }.show()
     }
     1->openSaved()
     2->AlertDialog.Builder(this).setTitle("Удалить сохранённые настройки?")
      .setMessage("Текущие выбранные чаты не изменятся.")
      .setNegativeButton("Отмена",null).setPositiveButton("Удалить"){_,_->if(active&&job==null){bookmarks.clear();label.text="Сохранённый список удалён"}}.show()
    }
   }.setNegativeButton("Закрыть",null).show()
 }
 private fun openSaved(){
  val rows=runCatching{bookmarks.all()}.getOrElse{label.text="Не удалось прочитать сохранённый список";return}
  if(rows.isEmpty()){label.text="Нет сохранённых чатов";return}
  AlertDialog.Builder(this).setTitle("Сохранённые чаты · требуется проверка")
   .setItems(rows.map{it.title+(if(it.target.topic.isBlank())"" else " · топик "+it.target.topic)+"\nИИ: "+it.model.ifBlank{"Общая модель Web"}}.toTypedArray()){_,index->
    val row=rows[index]
    AlertDialog.Builder(this).setTitle("Проверь аккаунт Telegram")
     .setMessage("Убедись, что вошёл в тот же личный аккаунт. Amen откроет сохранённый адрес; автоответы не включатся. После открытия подтверди чат и добавь его заново.")
     .setNegativeButton("Отмена",null).setPositiveButton("Открыть"){_,_->
      if(active&&job==null&&inspectJob?.isActive!=true){
       pendingBookmark=row
       web.loadUrl("https://web.telegram.org/k/"+row.target.route)
       label.text="Открой сохранённый чат и нажми «+ Чат / топик» для повторного подтверждения"
      }
     }.show()
   }.setNegativeButton("Закрыть",null).show()
 }
 private var pendingBookmark:WebBookmark?=null
 private fun configureChats(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{Destination(it.key,it.value)}
  if(items.isEmpty()){label.text="Добавь открытый чат через «+ Чат / топик»";return}
  AlertDialog.Builder(this).setTitle("Настройка групп и топиков")
   .setItems(items.map{it.title+(if(it.target.topic.isBlank())"" else " · топик "+it.target.topic)+"\nИИ: "+modelFor(it.target).ifBlank{"не выбран"}}.toTypedArray()){_,index->
    val target=items[index].target
    if(!active||job!=null)return@setItems
    val files=ReplyModel.installed(this)
    AlertDialog.Builder(this).setTitle("ИИ для "+items[index].title)
     .setItems((listOf("Общая модель Web")+files.map{it.name}).toTypedArray()){_,i->
      if(active&&job==null&&target in selectedChats){
       if(i==0)chatModels.remove(target) else chatModels[target]=files[i-1].name
       refreshModel();label.text="Модель назначена: "+items[index].title
      }
     }.setNegativeButton("Закрыть",null).show()
   }.setNegativeButton("Закрыть",null).show()
 }
 private fun modelFor(target:WebReplyPolicy.Target?)=WebReplyPolicy.modelFor(target?.let{chatModels[it]},ReplyModel.webDefault(s))
 private fun chooseModel(){
  if(job!=null||!active)return
  val files=ReplyModel.installed(this)
  val names=listOf("По умолчанию")+files.map{it.name}
  AlertDialog.Builder(this).setTitle("Модель личного аккаунта").setItems(names.toTypedArray()){_,i->
   if(active&&job==null){s.putDurable("web_reply_model",if(i==0)"" else files[i-1].name);refreshModel()}
  }.setNegativeButton("Закрыть",null).show()
 }
 private suspend fun destination():Destination?{
  val result=eval("JSON.stringify(("+adapter+").inspect())")
  return runCatching{
   val raw=JSONTokener(result).nextValue() as? String?:return null
   val t=JSONObject(raw)
   val target=WebReplyPolicy.Target(t.getString("peer"),t.getString("topic"),t.getString("route"))
   if(!target.valid())return null
   Destination(target,t.getString("title"))
  }.getOrNull()
 }
 private suspend fun diagnosis():String{
  val result=withTimeoutOrNull(2000){eval("("+adapter+").diagnose()")}.orEmpty()
  return when(runCatching{JSONTokener(result).nextValue() as? String}.getOrNull()){
   "no-composer"->"Нет поля отправки. Открой именно тему форума, не список тем; проверь право писать."
   "ambiguous"->"Открыто несколько редакторов. Закрой лишнюю панель и открой один чат."
   "unconfirmed"->"Заголовок, группа и поле отправки ещё не совпали. Подожди загрузки, открой тему повторно."
   "inactive"->"Окно Telegram Web не активно. Вернись в чат и повтори проверку."
   else->"Не удалось подтвердить группу или топик. Проверь, что открыт чат твоего аккаунта."
  }
 }
 private fun monitorConnection(){
  statusJob?.cancel()
  statusJob=scope.launch{
   while(isActive&&active){
    if(job==null&&inspectJob?.isActive!=true&&WebReplyPolicy.canInspect(active,pageLoading,pageFailed,hasWindowFocus())&&!rendererGone){
     val checkedEpoch=pageEpoch
     val d=withTimeoutOrNull(2500){destination()}
     if(job!=null||inspectJob?.isActive==true||checkedEpoch!=pageEpoch||!hasWindowFocus()){delay(3000);continue}
     visibleTarget=d?.target
     refreshModel()
     connectionLabel.text=if(d!=null)"Telegram Web · чат доступен: "+d.title else "Telegram Web · открой чат для подтверждения входа"
     if(d!=null){s.put("web_verified_at",System.currentTimeMillis().toString());s.put("web_last_check","verified");s.put("web_last_error","")}
     else s.put("web_last_check","unconfirmed")
    }
    delay(3000)
   }
  }
 }
 private fun localReady(target:WebReplyPolicy.Target?=visibleTarget)=ReplyModel.ready(this,modelFor(target))
 private fun refreshModel(){
  val ready=localReady()
  modelLabel.text=if(ready)"ИИ открытого чата: "+modelFor(visibleTarget) else "ИИ чата не выбран или недоступен"
  val anyReady=ready||ReplyModel.ready(this,ReplyModel.webDefault(s))||chatModels.values.any{ReplyModel.ready(this,it)}
  if(!anyReady)ai.isChecked=false
  ai.isEnabled=anyReady&&job==null
  modelButton.isEnabled=job==null
 }
 private fun toggleCapture(){
  if((window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)==0){
   window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);capture.text="Скриншоты";return
  }
  AlertDialog.Builder(this).setTitle("Включить скриншоты окна Amen?")
   .setMessage("Временно отключает защиту окна Amen, но не ограничения Telegram. Не снимай коды входа или чужие защищённые данные. При выходе защита включится снова.")
   .setNegativeButton("Отмена",null).setPositiveButton("Разрешить"){_,_->
    if(active){window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);capture.text="Защитить экран";label.text="Скриншоты окна Amen разрешены до выхода из окна. Ограничения Telegram сохраняются."}
   }.show()
 }
 private fun inspectChat(){
  if(job!=null||inspectJob?.isActive==true||!active||pageLoading||pageFailed||rendererGone)return
  label.text="Проверка открытого чата…";inspect.isEnabled=false;arm.isEnabled=false;web.requestFocus()
  inspectJob=scope.launch{
   try{
    delay(350)
    val found=withTimeoutOrNull(3000){destination()}
    if(found!=null){s.put("web_verified_at",System.currentTimeMillis().toString());s.put("web_last_check","verified")}else s.put("web_last_check","unconfirmed")
    label.text=if(found==null)diagnosis() else "Telegram Web: чат подтверждён · "+found.title+" · "+(if(found.target.topic.isBlank())"чат" else "топик "+found.target.topic)+" · готов к запуску"
   }finally{if(active){inspectJob=null;updateControls()}}
  }
 }
 override fun onResume(){super.onResume();active=true;if(::web.isInitialized&&!rendererGone){web.onResume();refreshModel();updateControls();monitorConnection()}}
 override fun onPause(){active=false;statusJob?.cancel();statusJob=null;inspectJob?.cancel();inspectJob=null;window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);capture.text="Скриншоты";ai.isChecked=false;halt("Автоответчик остановлен: окно не активно");if(!rendererGone){web.onPause();CookieManager.getInstance().flush()};super.onPause()}
 override fun onDestroy(){halt("");scope.cancel();if(!rendererGone){(web.parent as? ViewGroup)?.removeView(web);web.destroy()};super.onDestroy()}
 private fun halt(message:String){
  generation++;job?.cancel();job=null
  if(::label.isInitialized&&message.isNotEmpty())label.text=message
  if(::arm.isInitialized){arm.isEnabled=true;stop.isEnabled=false;inspect.isEnabled=true;refreshModel();updateFavorites()}
 }
 private suspend fun eval(expression:String):String=suspendCancellableCoroutine{continuation->
  if(!WebReplyPolicy.canInspect(active,pageLoading,pageFailed,hasWindowFocus())||rendererGone){continuation.resume("");return@suspendCancellableCoroutine}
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
 private fun chooseRotation(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{Destination(it.key,it.value)}
  if(items.size<2){label.text="Добавь минимум два чата через «+ Чат / топик»";return}
  val checked=BooleanArray(items.size)
  AlertDialog.Builder(this).setTitle("Чаты для поочерёдной работы (2–3)")
   .setMultiChoiceItems(items.map{it.title+if(it.target.topic.isBlank())"" else " · топик "+it.target.topic}.toTypedArray(),checked){_,i,on->checked[i]=on}
   .setNegativeButton("Отмена",null).setPositiveButton("Продолжить"){_,_->
    val chosen=items.filterIndexed{i,_->checked[i]}
    if(!WebReplyPolicy.rotationAllowed(chosen.map{it.target})){label.text="Выбери 2 или 3 разных чата / топика";return@setPositiveButton}
    AlertDialog.Builder(this).setTitle("Запустить поочерёдную проверку?")
     .setMessage("Amen будет видимо переключать выбранные чаты, что может отмечать сообщения прочитанными. Только новые явные команды; возможны пропуски. Не вводи сообщения во время работы. Подтверди разрешение Telegram и согласие участников на обработку их вопросов. Открытым должен быть один из выбранных чатов.")
     .setNegativeButton("Отмена",null).setPositiveButton("Подтверждаю"){_,_->if(active)start(chosen)}.show()
   }.show()
 }
 private suspend fun switchTo(from:Snapshot,to:Destination):Snapshot{
  val result=withTimeoutOrNull(3000){eval("("+adapter+").navigate("+from.expected().toString()+","+JSONObject.quote(to.target.route)+")")}.orEmpty()
  if(runCatching{JSONTokener(result).nextValue() as? String}.getOrNull()!="navigation-requested")error("Переключение остановлено: проверь черновик, окно или адресата")
  repeat(20){
   delay(350)
   val found=withTimeoutOrNull(2000){snapshot()}
   if(found!=null&&found.target==to.target&&found.title==to.title)return found
  }
  error("Не удалось подтвердить выбранный чат: "+to.title)
 }
 private fun start(rotation:List<Destination> = emptyList()){
  if(job!=null||inspectJob?.isActive==true||!active||pageLoading||pageFailed||rendererGone)return
  if(AssistantService.running){label.text="Останови другую службу Amen перед запуском Web";return}
  val epoch=++generation;val useAi=ai.isChecked
  arm.isEnabled=false;stop.isEnabled=true;ai.isEnabled=false;modelButton.isEnabled=false;inspect.isEnabled=false;pin.isEnabled=false;favorites.isEnabled=false;rotate.isEnabled=false;chatSettings.isEnabled=false;savedButton.isEnabled=false;retry.isEnabled=false
  label.text="Проверка открытого чата…"
  // Focus the official client before checking visible, active DOM.
  web.requestFocus()
  job=scope.launch{
   try{
    delay(350)
    var first=withTimeoutOrNull(3000){snapshot()}?:error(diagnosis())
    if(rotation.isNotEmpty()&&rotation.none{it.target==first.target&&it.title==first.title})error("Открой один из выбранных чатов и повтори запуск")
    visibleTarget=first.target
    if(useAi&&(if(rotation.isEmpty())!localReady(first.target) else rotation.any{!localReady(it.target)}))error("Назначь совместимую модель каждому выбранному чату")
    s.put("web_verified_at",System.currentTimeMillis().toString());s.put("web_last_check","verified");s.put("web_last_error","")
    connectionLabel.text="Telegram Web · чат подтверждён: "+first.title
    if(first.target in selectedChats||selectedChats.size<50)selectedChats[first.target]=first.title
    favorites.text="Выбранные ("+selectedChats.size+")"
    val armedAt=System.currentTimeMillis()
    var last=first.mid;var sentAt=0L
    val baselines=mutableMapOf(first.target to first.mid)
    var switchedAt=android.os.SystemClock.elapsedRealtime()
    label.text="Автоответчик: "+first.title+" · "+(if(first.target.topic.isBlank())"чат" else "топик "+first.target.topic)
    while(isActive&&active&&epoch==generation){
     delay(2200)
     if(AssistantService.running)error("Останови другую службу Amen перед Web-режимом")
     if(rotation.isNotEmpty()&&android.os.SystemClock.elapsedRealtime()-switchedAt>=6500L){
      val index=rotation.indexOfFirst{it.target==first.target}
      check(index>=0)
      val nextTarget=rotation[(index+1)%rotation.size]
      baselines[first.target]=last
      first=switchTo(first,nextTarget)
      visibleTarget=first.target
      modelLabel.text="ИИ открытого чата: "+modelFor(first.target)
      last=baselines[first.target]?:first.mid
      switchedAt=android.os.SystemClock.elapsedRealtime()
      connectionLabel.text="Telegram Web · "+first.title
      label.text="Чат "+(rotation.indexOfFirst{it.target==first.target}+1)+"/"+rotation.size+" · "+first.title
     }
     val next=withTimeoutOrNull(3000){snapshot(first,last,armedAt,useAi)}?:error("Web-интерфейс изменился или чат закрыт")
     if(next.target!=first.target||next.title!=first.title)error("Выбран другой чат или топик. Запусти снова.")
     val now=System.currentTimeMillis()
     if(!WebReplyPolicy.eligible(first.target,next.target,next.mid,last,next.stamp,armedAt,now))continue
     last=next.mid;baselines[first.target]=last
     if(next.command.isBlank()||now-sentAt<15000L||!ActivityGate.allowed(s))continue
     val replyModel=modelFor(first.target)
     val answer=if(next.command==LocalReplyProtocol.HELP){if(useAi)WebReplyPolicy.NOTICE else "Это автоматический помощник Amen AI. Сейчас включены только служебные ответы, локальный ИИ отключён."} else {
      val query=WebReplyPolicy.query(next.command)?:continue
      if(!useAi||!localReady(first.target))continue
      label.text="Локальный ИИ готовит ответ · "+first.title
      withContext(Dispatchers.IO){Api.localReply(applicationContext,s,query,modelOverride=replyModel)}
     }
     ensureActive()
     if(!active||epoch!=generation||!ActivityGate.allowed(s)||AssistantService.running||System.currentTimeMillis()-next.stamp>WebReplyPolicy.MAX_RESPONSE_AGE_MS){label.text="Запрос устарел или режим остановлен · "+first.title;continue}
     if(next.command!=LocalReplyProtocol.HELP&&(!useAi||!localReady(first.target)||modelFor(first.target)!=replyModel))continue
     val out=LocalReplyProtocol.disclose(answer)
     val res=withTimeoutOrNull(4000){eval("("+adapter+").send("+next.expected().toString()+","+JSONObject.quote(out)+")")}.orEmpty()
     val state=runCatching{JSONTokener(res).nextValue() as? String}.getOrNull()
     if(state!="submitted")error(WebReplyPolicy.sendFailure(state))
     sentAt=System.currentTimeMillis()
     label.text="Отправка инициирована · "+first.title+" · ожидаю новые команды"
     s.log("Telegram Web: нажата отправка в выбранном чате; доставка не подтверждена")
    }
   }catch(e:CancellationException){throw e}catch(e:Exception){if(epoch==generation){val note=(e.message?:"Web-режим остановлен").take(300);label.text=note;s.put("web_last_error",note)}}
   finally{if(epoch==generation){job=null;arm.isEnabled=true;stop.isEnabled=false;inspect.isEnabled=true;refreshModel();updateFavorites()}}
  }
 }
}
