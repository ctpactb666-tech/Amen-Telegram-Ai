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
import android.view.View
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.content.res.ColorStateList
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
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
 private lateinit var settingsButton:Button
 private lateinit var chatActions:LinearLayout
 private lateinit var replyActions:LinearLayout
 private var settingsDialog:AlertDialog?=null
 private var capturePrompted=false
 private var privacyJob:Job?=null
 private var privacyAttempted=false
 private lateinit var loginContinue:Button
 private var loginConfirmed=false
 private fun loginWizard()=intent.getBooleanExtra("web_login_wizard",false)
 private var visibleTitle=""
 private fun dp(value:Int)=(value*resources.displayMetrics.density+0.5f).toInt()
 private fun buttonStyle(button:Button,primary:Boolean=false){
  fun bg(color:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(12).toFloat();setStroke(dp(1),Color.rgb(37,88,78))}
  button.background=StateListDrawable().apply{addState(intArrayOf(-android.R.attr.state_enabled),bg(Color.rgb(31,43,43)));addState(intArrayOf(android.R.attr.state_pressed),bg(Color.rgb(12,104,82)));addState(intArrayOf(),bg(if(primary)Color.rgb(8,117,88) else Color.rgb(12,38,36)))}
  button.setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled),intArrayOf()),intArrayOf(Color.rgb(136,150,153),Color.WHITE)))
  button.isAllCaps=false;button.textSize=13f;button.minHeight=dp(44);button.minimumHeight=dp(44);button.setPadding(dp(6),dp(4),dp(6),dp(4))
 }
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
 private data class Snapshot(val target:WebReplyPolicy.Target,val title:String,val mid:Long,val stamp:Long,val command:String,val cloudNotice:String="",val noticeRef:String="",val noticeStamp:Long=0L,val noticeSince:Long=0L,val pending:Boolean=false,val senderName:String="",val quoted:String="",val archiveConsent:Boolean=false,val observedBotId:String="",val replyRequired:Boolean=false){
  fun expected()=JSONObject().put("peer",target.peer).put("topic",target.topic).put("route",target.route).put("title",title).put("mid",mid.toString()).put("command",command).put("cloudNotice",cloudNotice).put("noticeRef",noticeRef).put("noticeStamp",noticeStamp).put("noticeSince",noticeSince).put("replyRequired",replyRequired)
 }
 @SuppressLint("SetJavaScriptEnabled")
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
  s=Store(this)
  if(ConnectionProfile.WEB !in ConnectionProfiles.selected(s)||AssistantService.running||WebBackgroundService.running){finish();return}
  s.put("web_last_check","loading");bookmarks=WebBookmarks(s);adapter=assets.open("amen_web_adapter.js").bufferedReader().use{it.readText().trim()}
  WindowCompat.setDecorFitsSystemWindows(window,false)
  val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(3,14,15))}
  ViewCompat.setOnApplyWindowInsetsListener(box){v,insets->val edges=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime());v.setPadding(edges.left,edges.top,edges.right,edges.bottom);insets}
  label=TextView(this).apply{setTextColor(Color.WHITE);setPadding(16,8,16,8);text=if(loginWizard())"Войди в Telegram и продолжи настройку" else "Открой переписку и нажми «Выбрать чат»."}
  ai=CheckBox(this).apply{setTextColor(Color.WHITE);text="Разрешить ответы локальной модели после согласия собеседника"}
  modelLabel=TextView(this).apply{setTextColor(Color.rgb(115,225,199));setPadding(16,0,16,4)}
  connectionLabel=TextView(this).apply{setTextColor(Color.rgb(115,225,199));setPadding(16,4,16,4);text="Подключение: проверка…"}
  modelButton=Button(this).apply{text="Выбрать ИИ"}
  retry=Button(this).apply{text="Перезагрузить Web"}
  inspect=Button(this).apply{text="Проверить"}
  capture=Button(this).apply{text="Скриншоты"}
  arm=Button(this).apply{text="Запустить AI"}
  stop=Button(this).apply{text="Стоп";isEnabled=false}
  rotate=Button(this).apply{text="Несколько чатов"}
  favorites=Button(this).apply{text="Выбранные (0)"}
  pin=Button(this).apply{text="Выбрать чат"}
  chatSettings=Button(this).apply{text="Настроить выбранные чаты"}
  savedButton=Button(this).apply{text="Сохранённые настройки"}

  web=WebView(this).apply{
   settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.textZoom=100;settings.useWideViewPort=true;settings.loadWithOverviewMode=true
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
     pageEpoch++;pageLoading=true;pageFailed=false;visibleTarget=null;loginConfirmed=false;if(::loginContinue.isInitialized)loginContinue.isEnabled=false
     inspectJob?.cancel();inspectJob=null
     if(job!=null)halt("Страница изменилась · запусти снова")
     s.put("web_last_check","loading");connectionLabel.text="Загрузка Telegram Web…";updateControls()
    }
    override fun onPageFinished(view:WebView,url:String?){
     pageLoading=false;CookieManager.getInstance().flush()
     if(!pageFailed){s.put("web_last_check","open");s.put("web_last_error","");connectionLabel.text="Страница открыта · войди и выбери чат"}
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
  val back=Button(this).apply{text="‹ В приложение";setOnClickListener{finish()}}
  loginContinue=Button(this).apply{text="Продолжить настройку";visibility=if(loginWizard())View.VISIBLE else View.GONE;isEnabled=false;setOnClickListener{if(loginConfirmed){CookieManager.getInstance().flush();s.setFlag("web_login_confirmed",true);s.putDurable("web_setup_step","2");finish()}}}
  buttonStyle(loginContinue,true)
  settingsButton=Button(this).apply{text="Настройки Web"}
  fun row(vararg buttons:Button)=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;buttons.forEach{button->addView(button,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(3),dp(3),dp(3),dp(3))})}}
  listOf(back,settingsButton,capture,inspect,arm,stop,rotate,favorites,pin,chatSettings,savedButton,retry,modelButton).forEach{buttonStyle(it,it===arm||it===pin)}
  connectionLabel.textSize=14f;label.textSize=13f;modelLabel.textSize=14f
  connectionLabel.setPadding(dp(12),dp(4),dp(12),dp(3));label.setPadding(dp(12),dp(2),dp(12),dp(5))
  details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(12));setBackgroundColor(Color.rgb(3,14,15))}
  val guide=TextView(this).apply{setTextColor(Color.WHITE);text="Отправитель: личный аккаунт. После согласия собеседники пишут обычные сообщения. Тест связи не требует модели.";setPadding(dp(4),dp(8),dp(4),dp(8))}
  details.addView(guide);details.addView(modelLabel);details.addView(modelButton);details.addView(ai);listOf(chatSettings,savedButton,rotate,capture,retry).forEach{button->details.addView(button,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)})}
  settingsButton.setOnClickListener{showSettings()}
  box.addView(row(back,settingsButton));box.addView(connectionLabel);box.addView(label);box.addView(loginContinue)
  if(loginWizard())label.maxLines=3
  chatActions=row(pin,favorites);replyActions=row(inspect,arm,stop)
  box.addView(chatActions);box.addView(replyActions)
  box.addView(web,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f))
  setContentView(box)
  arm.setOnClickListener{requestStart()}
  stop.setOnClickListener{halt("Остановлено")}
  rotate.setOnClickListener{settingsDialog?.dismiss();chooseRotation()}
  inspect.setOnClickListener{testChat()}
  capture.setOnClickListener{toggleCapture()}
  pin.setOnClickListener{pinChat()}
  favorites.setOnClickListener{showSelected()}
  modelButton.setOnClickListener{settingsDialog?.dismiss();chooseModel()}
  chatSettings.setOnClickListener{settingsDialog?.dismiss();configureChats()}
  savedButton.setOnClickListener{settingsDialog?.dismiss();savedMenu()}
  retry.setOnClickListener{settingsDialog?.dismiss();confirmReload()}
  applyCapturePreference();refreshModel();updateControls()
  ViewCompat.requestApplyInsets(box)
  val requested=runCatching{bookmarks.all().firstOrNull{it.target.peer==intent.getStringExtra("web_peer")&&it.target.topic==intent.getStringExtra("web_topic")}}.getOrNull()
  pendingBookmark=requested
  restoreSaved()
  web.loadUrl("https://web.telegram.org/k/"+(requested?.target?.route?:""))
 }
 private fun applyPrivacy(){
  if(privacyAttempted||privacyJob?.isActive==true||!active||job!=null||inspectJob?.isActive==true)return
  val wizard=intent.getBooleanExtra("web_privacy_apply",false)
  if(!wizard&&WebPrivacyPolicy.ready(s))return
  val mode=WebPrivacyPolicy.mode(s)
  if(mode=="keep")return
  privacyAttempted=true
  web.requestFocus()
  privacyJob=scope.launch{
   try{
    s.putDurable(WebPrivacyPolicy.VERIFIED,"")
    val script=assets.open("amen_web_privacy.js").bufferedReader().use{it.readText().trim()}
    val deadline=android.os.SystemClock.elapsedRealtime()+180000L
    var phase="open"
    var saved=false
    while(active&&!rendererGone&&android.os.SystemClock.elapsedRealtime()<deadline){
     delay(950)
     if(pageLoading||pageFailed||!hasWindowFocus())continue
     if(WebPrivacyPolicy.mode(s)!=mode)break
     label.text=if(phase=="verify")"Проверяю сохранённую видимость" else "Конфиденциальность · "+WebPrivacyPolicy.label(mode)
     val raw=withTimeoutOrNull(3000){eval(script+"("+JSONObject.quote(mode)+","+JSONObject.quote(phase)+")")}.orEmpty()
     val state=runCatching{JSONTokener(raw).nextValue() as? String}.getOrNull()
     when(state){
      "selected"->phase="save"
      "closing"->phase="reopen"
      "reopened"->{phase="verify";delay(1500)}
      "verified"->{saved=true;phase="leave"}
      "done"->{
       if(!saved)break
       s.putDurable(WebPrivacyPolicy.VERIFIED,mode)
       if(wizard&&s.get("web_setup_step")=="3")s.putDurable("web_setup_step","4")
       label.text="Видимость подтверждена · "+WebPrivacyPolicy.label(mode)
       if(wizard){finish();return@launch}
       val selected=runCatching{bookmarks.all().firstOrNull{it.enabled&&it.target.peer==intent.getStringExtra("web_peer")&&it.target.topic==intent.getStringExtra("web_topic")}}.getOrNull()
       if(selected!=null){pendingBookmark=selected;web.loadUrl("https://web.telegram.org/k/"+selected.target.route)}
       return@launch
      }
      "waiting-login"->label.text="Войди в нужный аккаунт Telegram"
      "draft-exists","manual-confirmation","unsupported","not-confirmed","invalid"->break
     }
    }
    label.text="Видимость не подтверждена. Проверь настройки Telegram вручную; запуск AI заблокирован до проверки или выбора «Не менять»."
   }catch(e:CancellationException){throw e}catch(e:Exception){label.text="Не удалось подтвердить видимость. Проверь настройки Telegram."}
   finally{privacyJob=null;if(active&&!isFinishing)updateControls()}
  }
  updateControls()
 }
 private fun showSettings(){
  if(!active||job!=null||inspectJob?.isActive==true||settingsDialog?.isShowing==true)return
  (details.parent as? ViewGroup)?.removeView(details)
  val scroll=ScrollView(this).apply{isFillViewport=false;addView(details)}
  val dialog=AlertDialog.Builder(this,R.style.AmenWebDialog).setTitle("Настройки Web").setView(scroll).setPositiveButton("Готово",null).create()
  settingsDialog=dialog
  if(!s.flag("web_capture_allowed"))dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
  dialog.setOnDismissListener{(details.parent as? ViewGroup)?.removeView(details);settingsDialog=null;updateControls()}
  dialog.show()
  if(!s.flag("web_capture_allowed"))dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
 }
 private fun failPage(message:String){
  pageEpoch++;pageLoading=false;pageFailed=true;visibleTarget=null
  inspectJob?.cancel();inspectJob=null
  s.put("web_last_check","error");s.put("web_last_error",message)
  halt(message);connectionLabel.text="Telegram Web · ошибка загрузки"
  updateControls()
 }
 private fun confirmReload(){
  if(!active||rendererGone||job!=null||inspectJob?.isActive==true)return
  AlertDialog.Builder(this).setTitle("Перезагрузить Telegram Web?")
   .setMessage("Сохрани свой черновик перед перезагрузкой. Автоответы останутся выключенными; список чатов и модели останутся на телефоне. После загрузки проверь нужный чат.")
   .setNegativeButton("Отмена",null).setPositiveButton("Перезагрузить"){_,_->
    if(active&&!rendererGone&&job==null){
     halt("Повторная загрузка");restoreSaved();pendingBookmark=null;visibleTarget=null;ai.isChecked=false
     pageLoading=true;pageFailed=false;s.put("web_last_check","loading")
     updateControls();web.loadUrl("https://web.telegram.org/k/")
    }
   }.show()
 }
 private fun updateControls(){
  val available=active&&!rendererGone&&job==null&&inspectJob?.isActive!=true&&privacyJob?.isActive!=true
  val idle=available&&!pageLoading&&!pageFailed
  val chosen=visibleTarget?.let{selectedChats[it]==visibleTitle&&allowedSaved(it,visibleTitle)}==true
  arm.isEnabled=idle&&chosen&&WebPrivacyPolicy.ready(s);inspect.isEnabled=idle&&chosen;pin.isEnabled=idle&&visibleTarget!=null;favorites.isEnabled=idle;rotate.isEnabled=idle&&WebPrivacyPolicy.ready(s);chatSettings.isEnabled=idle;savedButton.isEnabled=idle;settingsButton.isEnabled=available
  stop.isEnabled=job!=null
  if(::chatActions.isInitialized){chatActions.visibility=if(!loginWizard()&&(visibleTarget!=null||job!=null||selectedChats.isNotEmpty()))View.VISIBLE else View.GONE;replyActions.visibility=if(!loginWizard()&&(visibleTarget!=null||job!=null))View.VISIBLE else View.GONE}
  pin.text=if(chosen)"Чат выбран ✓" else "Выбрать чат"
  retry.isEnabled=available
  val savedCount=runCatching{bookmarks.all().size}.getOrDefault(selectedChats.size)
  favorites.text="Чаты ("+savedCount+")"
 }
 private fun updateFavorites(){
  updateControls()
 }
 private fun pinChat(){
  if(job!=null||inspectJob?.isActive==true||!active||pageLoading||pageFailed||rendererGone)return
  web.requestFocus();label.text="Проверяю и сохраняю выбранный чат…"
  inspectJob=scope.launch{
   pin.isEnabled=false;favorites.isEnabled=false;arm.isEnabled=false;inspect.isEnabled=false
   try{
    delay(350)
    val found=withTimeoutOrNull(3000){destination()}
    if(found==null){label.text=diagnosis();return@launch}
    if(found.target !in selectedChats&&selectedChats.size>=50){label.text="Список содержит 50 закладок. Удали ненужные.";return@launch}
    selectedChats[found.target]=found.title
    val saved=pendingBookmark?:runCatching{bookmarks.all().firstOrNull{WebReplyPolicy.matchesBookmark(it.target,it.title,found.target,found.title)}}.getOrNull();pendingBookmark=null
    if(saved!=null&&WebReplyPolicy.matchesBookmark(saved.target,saved.title,found.target,found.title)&&saved.model.isNotBlank())chatModels[found.target]=saved.model
    visibleTarget=found.target;visibleTitle=found.title;refreshModel()
    s.put("web_last_check","verified")
    s.put("web_verified_at",System.currentTimeMillis().toString())
    val stored=saveBookmark(found.target,found.title)
    if(!stored){selectedChats.remove(found.target);chatModels.remove(found.target)}
    label.text=if(stored)"Разрешён: "+found.title+" · настройки сохранены." else "Не удалось сохранить разрешение. Попробуй снова."
   }finally{if(active){inspectJob=null;updateControls()}}
  }
 }
 private fun saveBookmark(target:WebReplyPolicy.Target,title:String):Boolean=runCatching{
  val rows=bookmarks.all().filterNot{it.target.peer==target.peer&&it.target.topic==target.topic}
  check(rows.size<WebBookmarks.LIMIT){"Список сохранённых чатов заполнен"}
  check(rows.none{it.target.route==target.route}){"Адрес Web уже привязан к другому чату"}
  bookmarks.save(rows+WebBookmark(target,title,chatModels[target].orEmpty(),true));true
 }.getOrDefault(false)
 private fun showSelected(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{it.key to it.value}
  if(items.isEmpty()){openSaved();return}
  AlertDialog.Builder(this).setTitle("Выбранные чаты · текущая сессия")
   .setItems(items.map{(target,title)->title+if(target.topic.isBlank())" · чат" else " · топик "+target.topic}.toTypedArray()){_,index->
    val target=items[index].first
    if(!active||!target.valid())return@setItems
    pendingBookmark=null
    halt("Открываю выбранный чат. Проверь адресата перед запуском.")
    web.loadUrl("https://web.telegram.org/k/"+target.route)
   }.setNegativeButton("Сохранённые"){_,_->openSaved()}
   .setNeutralButton("Удалить закладку"){_,_->
    AlertDialog.Builder(this).setTitle("Удалить из выбранных")
     .setItems(items.map{it.second+if(it.first.topic.isBlank())"" else " · "+it.first.topic}.toTypedArray()){_,index->
      val target=items[index].first
      selectedChats.remove(target);chatModels.remove(target)
      runCatching{bookmarks.remove(target.peer,target.topic)}.onFailure{label.text="Не удалось удалить сохранённую закладку"}
      updateFavorites();refreshModel()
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
       .setMessage("Будут сохранены названия, адреса чатов и назначенные модели. Сообщения, согласия и статус запуска не сохраняются. Список сохраняется между входами. Проверь аккаунт Telegram перед запуском.")
       .setNegativeButton("Отмена",null).setPositiveButton("Сохранить"){_,_->
        if(active&&job==null)runCatching{bookmarks.save(bookmarks.all().filter{!it.enabled}+selectedChats.map{(target,title)->WebBookmark(target,title,chatModels[target].orEmpty())})}
         .onSuccess{label.text="Сохранено чатов: "+selectedChats.size}
         .onFailure{label.text="Не удалось сохранить список"}
       }.show()
     }
     1->openSaved()
     2->AlertDialog.Builder(this).setTitle("Удалить сохранённые настройки?")
      .setMessage("Все сохранённые разрешения чатов будут удалены.")
      .setNegativeButton("Отмена",null).setPositiveButton("Удалить"){_,_->if(active&&job==null){bookmarks.clear();restoreSaved();updateControls();label.text="Сохранённый список удалён"}}.show()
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
     .setMessage("Убедись, что вошёл в тот же личный аккаунт. Amen откроет сохранённый адрес; автоответы не включатся. Если чат уже разрешён и его адрес совпадает, повторно добавлять его не нужно.")
     .setNegativeButton("Отмена",null).setPositiveButton("Открыть"){_,_->
      if(active&&job==null&&inspectJob?.isActive!=true){
       pendingBookmark=row
       web.loadUrl("https://web.telegram.org/k/"+row.target.route)
       label.text="Открываю сохранённый чат. Проверь аккаунт и нажми запуск."
      }
     }.show()
   }.setNegativeButton("Закрыть",null).show()
 }
 private var pendingBookmark:WebBookmark?=null
 private fun restoreSaved(){
  val rows=runCatching{bookmarks.all()}.getOrElse{return}
  selectedChats.clear();chatModels.clear()
  rows.filter{it.enabled}.forEach{row->selectedChats[row.target]=row.title;if(row.model.isNotBlank())chatModels[row.target]=row.model}
 }
 private fun allowedSaved(target:WebReplyPolicy.Target,title:String)=runCatching{bookmarks.all().any{it.enabled&&WebReplyPolicy.matchesBookmark(it.target,it.title,target,title)}}.getOrDefault(false)
 private fun applyKeepScreen(){
  if(s.flag("web_keep_screen",false))window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
 }
 private fun configureChats(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{Destination(it.key,it.value)}
  if(items.isEmpty()){label.text="Добавь открытый чат через «+ Чат / топик»";return}
  AlertDialog.Builder(this).setTitle("Настройка групп и топиков")
   .setItems(items.map{it.title+(if(it.target.topic.isBlank())"" else " · топик "+it.target.topic)+"\nИИ: "+modelFor(it.target).ifBlank{"не выбран"}}.toTypedArray()){_,index->
    val target=items[index].target
    if(!active||job!=null)return@setItems
    val files=WebModelChoice.options(this,s)
    AlertDialog.Builder(this).setTitle("ИИ для "+items[index].title)
     .setItems((listOf("Общая модель Web")+files.map{WebModelChoice.label(it)}).toTypedArray()){_,i->
      if(active&&job==null&&target in selectedChats){
       if(i==0)chatModels.remove(target) else chatModels[target]=files[i-1]
       val stored=saveBookmark(target,items[index].title);refreshModel();label.text="Модель назначена: "+items[index].title+if(stored)"" else " · не удалось сохранить"
      }
     }.setNegativeButton("Закрыть",null).show()
   }.setNegativeButton("Закрыть",null).show()
 }
 private fun modelFor(target:WebReplyPolicy.Target?)=WebReplyPolicy.modelFor(target?.let{chatModels[it]},ReplyModel.webDefault(s))
 private fun chooseModel(){
  if(job!=null||!active)return
  val files=WebModelChoice.options(this,s)
  val names=listOf("По умолчанию")+files.map{WebModelChoice.label(it)}
  AlertDialog.Builder(this).setTitle("Модель личного аккаунта").setItems(names.toTypedArray()){_,i->
   if(active&&job==null){s.putDurable("web_reply_model",if(i==0)"" else files[i-1]);refreshModel()}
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
   "no-composer"->"Открой переписку или тему форума. Если чат открыт, проверь право отправлять сообщения."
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
    if(job==null&&inspectJob?.isActive!=true&&privacyJob?.isActive!=true&&WebReplyPolicy.canInspect(active,pageLoading,pageFailed,hasWindowFocus())&&!rendererGone){
     val checkedEpoch=pageEpoch
     if(loginWizard()){
      val state=withTimeoutOrNull(2500){eval("(function(){const v=e=>!!e&&e.getClientRects().length>0&&getComputedStyle(e).visibility!==\"hidden\"&&getComputedStyle(e).display!==\"none\";return v(document.querySelector(\"#page-chats\"))&&!document.body.classList.contains(\"has-auth-pages\")?\"ready\":document.body.classList.contains(\"has-auth-pages\")?\"login\":\"loading\"})()")}.orEmpty()
      val loginState=runCatching{JSONTokener(state).nextValue() as? String}.getOrNull()
      if(checkedEpoch!=pageEpoch||!hasWindowFocus()||pageFailed){delay(1500);continue}
      loginConfirmed=loginState=="ready";loginContinue.isEnabled=loginConfirmed
      if(loginState=="login"){s.setFlag("web_login_confirmed",false);if(WebPrivacyPolicy.mode(s)!="keep")s.putDurable(WebPrivacyPolicy.VERIFIED,"")}
      connectionLabel.text=if(loginConfirmed)"Telegram подключён · вход подтверждён" else if(loginState=="login")"Войди через QR-код или номер телефона" else "Ожидаю загрузки Telegram"
      label.text=if(loginConfirmed)"Нажми «Продолжить настройку»" else "Используй официальный экран входа Telegram"
      delay(1500);continue
     }
     val d=withTimeoutOrNull(2500){destination()}
     if(job!=null||inspectJob?.isActive==true||checkedEpoch!=pageEpoch||!hasWindowFocus()){delay(3000);continue}
     visibleTarget=d?.target;visibleTitle=d?.title.orEmpty()
     refreshModel();updateControls()
     connectionLabel.text=if(d!=null)"Открыт: "+d.title+(if(d.target.topic.isNotBlank())" · тема "+d.target.topic else "") else "Telegram Web · выбери чат в списке"
     if(d!=null){s.put("web_verified_at",System.currentTimeMillis().toString());s.put("web_last_check","verified");s.put("web_last_error","")}
     else s.put("web_last_check","open")
    }
    delay(3000)
   }
  }
 }
 private fun localReady(target:WebReplyPolicy.Target?=visibleTarget)=WebModelChoice.ready(this,s,modelFor(target))
 private fun refreshModel(){
  val ready=localReady()
  modelLabel.text=if(ready)"ИИ открытого чата: "+modelFor(visibleTarget) else "ИИ чата не выбран или недоступен"
  val anyReady=ready||WebModelChoice.ready(this,s,ReplyModel.webDefault(s))||chatModels.values.any{WebModelChoice.ready(this,s,it)}
  if(!anyReady)ai.isChecked=false
  ai.isEnabled=anyReady&&job==null
  modelButton.isEnabled=job==null
 }
 private fun applyCapturePreference(){
  val allowed=s.flag("web_capture_allowed")
  if(allowed)window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
  capture.text=if(allowed)"Скриншоты: разрешены" else "Скриншоты: защищены"
 }
 private fun setCapture(allowed:Boolean){
  s.setFlag("web_capture_configured",true);s.setFlag("web_capture_allowed",allowed);applyCapturePreference()
  if(allowed)settingsDialog?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) else settingsDialog?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
 }
 private fun toggleCapture(){setCapture(!s.flag("web_capture_allowed"))}
 private fun askCaptureOnce(){
  if(capturePrompted||s.flag("web_capture_configured"))return
  capturePrompted=true
  AlertDialog.Builder(this).setTitle("Скриншоты в Telegram Web")
   .setMessage("Разрешить снимки окна Amen постоянно? На экране могут быть личные сообщения и коды входа. Настройку можно изменить в меню Web. Защиту самого Telegram не меняем.")
   .setNegativeButton("Оставить защиту"){_,_->setCapture(false)}
   .setPositiveButton("Разрешить"){_,_->setCapture(true)}
   .setOnCancelListener{setCapture(false)}.show()
 }
 private fun testChat(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val target=visibleTarget?:return
  val title=selectedChats[target]?:return
  if(title!=visibleTitle)return
  AlertDialog.Builder(this).setTitle("Проверить отправку в «"+title+"»?")
   .setMessage("Будет отправлено одно сообщение от личного аккаунта: «Amen AI · Проверка связи: автоответчик подключён.» ИИ и история переписки не нужны.")
   .setNegativeButton("Отмена",null).setPositiveButton("Отправить"){_,_->
    if(!active||job!=null||inspectJob?.isActive==true)return@setPositiveButton
    label.text="Проверяю отправку…";web.requestFocus()
    inspectJob=scope.launch{
     try{
      delay(350)
      val current=withTimeoutOrNull(3000){destination()}?:error(diagnosis())
      check(current.target==target&&current.title==title&&selectedChats[target]==title){"Чат изменился. Проверка отменена."}
      val expected=JSONObject().put("peer",target.peer).put("topic",target.topic).put("route",target.route).put("title",title)
      val result=submit(expected,"",true)
      label.text=if(result=="submitted")"Тест: команда отправки выполнена. Проверь появление сообщения в чате." else WebReplyPolicy.sendFailure(result)
     }catch(e:CancellationException){throw e}catch(e:Exception){label.text=e.message?:"Проверка не выполнена"}
     finally{inspectJob=null;updateControls()}
    }
    updateControls()
   }.show()
 }
 private suspend fun submit(expected:JSONObject,answer:String,test:Boolean,notice:Boolean=false):String?{
  suspend fun call(method:String,args:String):String?{
   val raw=withTimeoutOrNull(4000){
    val first=eval(WebAdapterCall.expression(method,args,false))
    if(WebAdapterCall.missing(first))eval(WebAdapterCall.expression(method,args,false,adapter)) else first
   }.orEmpty()
   return runCatching{JSONTokener(raw).nextValue() as? String}.getOrNull()
  }
  val args=if(notice)expected.toString()+","+JSONObject.quote(answer) else expected.toString()+","+JSONObject.quote(answer)+","+test
  if(!test&&!notice&&expected.optBoolean("replyRequired")){
   val opened=call("openReply",expected.toString())
   if(opened !in listOf("reply-pending","reply-ready"))return opened
   var ready=opened=="reply-ready"
   for(i in 0 until 16){
    if(ready)break
    delay(250);currentCoroutineContext().ensureActive()
    if(!active||rendererGone||pageLoading||pageFailed||!ActivityGate.allowed(s)||job?.isActive!=true)return "reply-unavailable"
    when(call("replyState",expected.toString())){
     "reply-ready"->ready=true
     "reply-pending"->Unit
     else->return "reply-unavailable"
    }
   }
   if(!ready)return "reply-unavailable"
  }
  val prepared=call(if(notice)"prepareNotice" else "prepare",args)
  if(prepared!="prepared")return prepared
  repeat(24){
   delay(250);currentCoroutineContext().ensureActive()
   if(ConnectionProfile.WEB !in ConnectionProfiles.selected(s)||!active||rendererGone||pageLoading||pageFailed||!test&&(!s.flag("consent_platform_permission")||!WebPrivacyPolicy.ready(s)||!ActivityGate.allowed(s)||AssistantService.running||job?.isActive!=true))return "draft-only"
   if(notice&&(!s.flag("web_auto_invite",true)||!s.flag("web_group_dialog",false)))return "draft-only"
   val result=call(if(notice)"commitNotice" else "commit",args)
   if(result=="submitted"){
    if(test)return result
    repeat(30){
     delay(500);currentCoroutineContext().ensureActive()
     if(!active||rendererGone||pageLoading||pageFailed)return "unconfirmed-send"
     when(call("confirmSent",expected.toString()+","+JSONObject.quote(answer)+","+notice)){
      "observed"->return "submitted"
      "changed"->return "unconfirmed-send"
     }
    }
    return if(active&&!rendererGone&&!pageLoading&&!pageFailed&&ActivityGate.allowed(s)&&call("afterSend",expected.toString())=="ready")"unconfirmed-continue" else "unconfirmed-send"
   }
   if(result!="send-not-ready")return result
  }
  return "send-not-ready"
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
 override fun onResume(){super.onResume();if(!::web.isInitialized)return;active=true;if(::web.isInitialized&&!rendererGone){restoreSaved();applyKeepScreen();applyCapturePreference();web.onResume();refreshModel();updateControls();monitorConnection();web.post{if(active&&!isFinishing){if(!loginWizard()){if(intent.getBooleanExtra("web_privacy_apply",false)||!WebPrivacyPolicy.ready(s))applyPrivacy() else askCaptureOnce()}}}}}
 override fun onPause(){if(!::web.isInitialized){super.onPause();return};active=false;privacyJob?.cancel();privacyJob=null;privacyAttempted=false;s.put("web_last_check",if(pageFailed)"error" else "closed");statusJob?.cancel();statusJob=null;inspectJob?.cancel();inspectJob=null;window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);ai.isChecked=false;halt("Автоответчик остановлен: Web закрыт или не активен. Чаты и модели сохранены.");if(!rendererGone){web.onPause();CookieManager.getInstance().flush()};super.onPause()}
 override fun onDestroy(){halt("");scope.cancel();if(::web.isInitialized&&!rendererGone){(web.parent as? ViewGroup)?.removeView(web);web.destroy()};super.onDestroy()}
 private fun halt(message:String){
  generation++;job?.cancel();job=null
  if(::label.isInitialized&&message.isNotEmpty())label.text=message
  if(::arm.isInitialized){refreshModel();updateFavorites()}
 }
 private suspend fun eval(expression:String):String=suspendCancellableCoroutine{continuation->
  if(!WebReplyPolicy.canInspect(active,pageLoading,pageFailed,hasWindowFocus())||rendererGone){continuation.resume("");return@suspendCancellableCoroutine}
  web.evaluateJavascript(expression){raw->if(continuation.isActive)continuation.resume(raw.orEmpty())}
 }
 private suspend fun snapshot(bound:Snapshot?=null,after:Long=0L,armedAt:Long=0L,allowAi:Boolean=false,ordinary:Boolean=false,voice:Boolean=false,group:String="null"):Snapshot?{
  val expected=bound?.expected()?.toString()?:"null"
  val result=eval("JSON.stringify(("+adapter+").snapshot("+expected+","+JSONObject.quote(after.toString())+","+armedAt+","+allowAi+","+ordinary+","+voice+","+group+"))")
  return runCatching{
   val value=JSONTokener(result).nextValue() as? String?:return null
   val o=JSONObject(value);val t=o.getJSONObject("target")
   val target=WebReplyPolicy.Target(t.getString("peer"),t.getString("topic"),t.getString("route"))
   if(!target.valid())return null
   Snapshot(target,t.getString("title"),o.getString("mid").toLong(),o.getString("stamp").toLong()*1000L,o.optString("command"),o.optString("cloudNotice"),o.optString("noticeRef"),o.optLong("noticeStamp"),o.optLong("noticeSince"),o.optBoolean("pending"),o.optString("senderName").take(64),o.optString("quoted").take(500),o.optBoolean("archiveConsent"),o.optString("observedBotId"),o.optBoolean("replyRequired"))
  }.getOrNull()
 }
 private suspend fun transcribeVoice(next:Snapshot):String?{
  repeat(25){i->
   currentCoroutineContext().ensureActive()
   if(!active||job?.isActive!=true||!s.flag("web_voice_premium",true)||!ActivityGate.allowed(s)||AssistantService.running||ConnectionProfile.WEB !in ConnectionProfiles.selected(s))return null
   val raw=withTimeoutOrNull(2500){eval("JSON.stringify(("+adapter+").voiceRead("+next.expected()+","+(i==0)+"))")}?:return null
   val o=runCatching{JSONObject(JSONTokener(raw).nextValue() as String)}.getOrNull()?:return null
   when(o.optString("status")){
    "ready"->return o.optString("text").trim().takeIf{it.isNotBlank()&&it.length<=500}
    "pending"->delay(1000)
    else->return null
   }
  }
  return null
 }
 private fun chooseRotation(){
  if(!active||job!=null||inspectJob?.isActive==true||pageLoading||pageFailed||rendererGone)return
  val items=selectedChats.entries.map{Destination(it.key,it.value)}
  if(items.size<2){label.text="Добавь минимум два чата через «+ Чат / топик»";return}
  val checked=BooleanArray(items.size)
  AlertDialog.Builder(this).setTitle("Чаты для поочерёдной работы (2–"+WebReplyPolicy.MAX_ROTATION_CHATS+")")
   .setMultiChoiceItems(items.map{it.title+if(it.target.topic.isBlank())"" else " · топик "+it.target.topic}.toTypedArray(),checked){_,i,on->checked[i]=on}
   .setNegativeButton("Отмена",null).setPositiveButton("Продолжить"){_,_->
    val chosen=items.filterIndexed{i,_->checked[i]}
    if(!WebReplyPolicy.rotationAllowed(chosen.map{it.target})){label.text="Выбери от 2 до "+WebReplyPolicy.MAX_ROTATION_CHATS+" разных чатов / топиков";return@setPositiveButton}
    AlertDialog.Builder(this).setTitle("Запустить поочерёдную проверку?")
     .setMessage("Amen будет по очереди открывать выбранные чаты. Возможны пропуски. Ответы только по выбранным правилам и с согласием участников. Не вводи сообщения во время автоматической отправки.")
     .setNegativeButton("Отмена",null).setPositiveButton("Подтверждаю"){_,_->if(active)start(chosen)}.show()
   }.show()
 }
 private suspend fun switchTo(from:Snapshot,to:Destination):Snapshot{
  val result=withTimeoutOrNull(3000){eval("("+adapter+").navigate("+from.expected().toString()+","+JSONObject.quote(to.target.route)+")")}.orEmpty()
  if(runCatching{JSONTokener(result).nextValue() as? String}.getOrNull()!="navigation-requested")error("Переключение остановлено: проверь черновик, окно или адресата")
  repeat(40){i->
   delay(400)
   val found=withTimeoutOrNull(2000){snapshot()}
   if(found!=null&&found.target==to.target&&found.title==to.title)return found
   if(i==10){val raw=withTimeoutOrNull(2000){eval("("+adapter+").retrySavedRoute("+JSONObject.quote(to.target.route)+")")};if(runCatching{JSONTokener(raw.orEmpty()).nextValue() as? String}.getOrNull()=="reload-required")web.loadUrl("https://web.telegram.org/k/"+to.target.route)}
  }
  error("Не удалось подтвердить выбранный чат: "+to.title)
 }
 private fun requestStart(){
  if(!active||job!=null||visibleTarget==null)return
  if(!WebPrivacyPolicy.ready(s)){label.text="Сначала примени выбранный статус в мастере Web";return}
  val selected=runCatching{bookmarks.all().filter{it.enabled}}.getOrDefault(emptyList())
  if(selected.isEmpty()){label.text="Выбери хотя бы один личный чат, группу или топик";return}
  if(selected.size !in 1..WebReplyPolicy.MAX_ROTATION_CHATS){label.text="Выбери от одного до "+WebReplyPolicy.MAX_ROTATION_CHATS+" чатов";return}
  if(selected.any{!WebModelChoice.ready(this,s,it.model.ifBlank{ReplyModel.webDefault(s)})}){label.text="Назначь установленную модель выбранным чатам";return}
  if(!s.flag("consent_platform_permission")){label.text="Проверь разрешение платформы в мастере Web";return}
  if(AssistantService.running||WebBackgroundService.running)return
  if(active&&job==null){
   runCatching{
    CookieManager.getInstance().flush()
    ConnectionProfiles.activate(s,ConnectionProfile.WEB)
    s.setFlag("web_background_start_confirmed",true)
    WebInvitationRun.begin(s)
    s.setFlag("web_background_requested",true)
    startForegroundService(android.content.Intent(this,WebBackgroundService::class.java))
    finish()
   }.onFailure{s.setFlag("web_background_requested",false);label.text="Не удалось запустить фоновый Web"}
  }
 }
 private fun start(rotation:List<Destination> = emptyList()){
  if(job!=null||inspectJob?.isActive==true||!active||pageLoading||pageFailed||rendererGone)return
  if(!WebPrivacyPolicy.ready(s)){label.text="Сначала подтверди выбранную видимость Telegram";return}
  if(!s.flag("consent_platform_permission")){label.text="Подтверди разрешение платформы в мастере Web";return}
  if(AssistantService.running||ConnectionProfile.WEB !in ConnectionProfiles.selected(s)){label.text="Включи профиль Web и останови другую службу Amen";return}
  val epoch=++generation;val useAi=ai.isChecked
  arm.isEnabled=false;stop.isEnabled=true;ai.isEnabled=false;modelButton.isEnabled=false;inspect.isEnabled=false;pin.isEnabled=false;favorites.isEnabled=false;rotate.isEnabled=false;chatSettings.isEnabled=false;savedButton.isEnabled=false;retry.isEnabled=false
  settingsButton.isEnabled=false
  label.text="Проверка открытого чата…"
  // Focus the official client before checking visible, active DOM.
  web.requestFocus()
  job=scope.launch{
   try{
    delay(350)
    var first=withTimeoutOrNull(3000){snapshot()}?:error(diagnosis())
    if(rotation.any{!allowedSaved(it.target,it.title)})error("Один из чатов отключён в настройках.")
    if(rotation.isNotEmpty()&&rotation.none{it.target==first.target&&it.title==first.title})error("Открой один из выбранных чатов и повтори запуск")
    check(selectedChats[first.target]==first.title&&allowedSaved(first.target,first.title)){"Сначала разреши открытый чат кнопкой «Выбрать чат»."}
    visibleTarget=first.target;visibleTitle=first.title
    if(useAi&&(if(rotation.isEmpty())!localReady(first.target) else rotation.any{!localReady(it.target)}))error("Назначь совместимую модель каждому выбранному чату")
    s.put("web_verified_at",System.currentTimeMillis().toString());s.put("web_last_check","verified");s.put("web_last_error","")
    connectionLabel.text="Telegram Web · чат подтверждён: "+first.title
    favorites.text="Чаты ("+selectedChats.size+")"
    val armedAt=System.currentTimeMillis()
    var last=first.mid
    val baselines=mutableMapOf(first.target to first.mid)
    val privateConsent=mutableSetOf<WebReplyPolicy.Target>()
    val groupDialogue=WebGroupDialogue(s,WebInvitationRun.create())
    val onlineSession=WebOnlineSession()
    val dialogue=WebDialogueMemory()
    var manualVersion=LearnedManuals(s).revision()
    val contextual=mutableSetOf<WebReplyPolicy.Target>()
    val voiceConsent=mutableMapOf<WebReplyPolicy.Target,Long>()
    var switchedAt=android.os.SystemClock.elapsedRealtime()
    var catchUpBudget=0
    var pendingPrivate:WebReplyPolicy.Target?=null
    var returnGroup:WebReplyPolicy.Target?=null
    var checkedPrivate=false
    val targets=rotation.map{it.target}
    val regular=targets
    if(rotation.isNotEmpty()&&first.target !in regular)error("Начни с выбранного личного чата, группы или топика.")
    label.text="Работает: "+first.title+" · "+if(useAi)"ожидаю новые сообщения" else "локальный ИИ выключен"
    while(isActive&&active&&epoch==generation){
     delay(1200)
     val version=LearnedManuals(s).revision()
     if(version!=manualVersion){manualVersion=version;dialogue.clear();onlineSession.clearContext();groupDialogue.clearHelp()}
     if(!s.flag("consent_platform_permission")||!WebPrivacyPolicy.ready(s)||AssistantService.running||ConnectionProfile.WEB !in ConnectionProfiles.selected(s))error("Web отключён, разрешение изменилось или запущена другая служба Amen")
     if(!allowedSaved(first.target,first.title))error("Этот чат больше не разрешён в настройках.")
     if(rotation.isNotEmpty()&&(pendingPrivate!=null||returnGroup!=null&&checkedPrivate||returnGroup==null&&android.os.SystemClock.elapsedRealtime()-switchedAt>=WebReplyPolicy.rotationDwell(regular.size,false))){
      val dest=WebReplyPolicy.nextSelectedTarget(first.target,targets,pendingPrivate,returnGroup)
      val nextTarget=rotation.firstOrNull{it.target==dest}
      if(nextTarget==null){pendingPrivate=null;switchedAt=android.os.SystemClock.elapsedRealtime()}else{
      baselines[first.target]=last
      val previous=first.target
      first=switchTo(first,nextTarget)
      if(first.target==pendingPrivate){returnGroup=previous;pendingPrivate=null;checkedPrivate=false}else if(first.target==returnGroup){returnGroup=null;checkedPrivate=false}
      visibleTarget=first.target;visibleTitle=first.title
      modelLabel.text="ИИ открытого чата: "+modelFor(first.target)
      last=baselines[first.target]?:0L
      switchedAt=android.os.SystemClock.elapsedRealtime();catchUpBudget=4
      connectionLabel.text="Telegram Web · "+first.title
      label.text="Чат "+(rotation.indexOfFirst{it.target==first.target}+1)+"/"+rotation.size+" · "+first.title
      }
     }
     if(!ActivityGate.allowed(s)){privateConsent.clear();voiceConsent.clear();dialogue.clear();contextual.clear();groupDialogue.clear();onlineSession.clear();continue}
     if(catchUpBudget>0){
      val raw=withTimeoutOrNull(3000){eval("("+adapter+").catchUp("+first.expected().toString()+","+JSONObject.quote(last.toString())+","+armedAt+")")}.orEmpty()
      val state=runCatching{JSONTokener(raw).nextValue() as? String}.getOrNull()
      if(state=="loading"){catchUpBudget--;delay(450);switchedAt=android.os.SystemClock.elapsedRealtime();continue}
      catchUpBudget=0
     }
     val next=withTimeoutOrNull(3000){snapshot(first,last,armedAt,useAi,first.target in privateConsent,s.flag("web_voice_premium",true)&&(voiceConsent[first.target]?:0L)>System.currentTimeMillis(),groupDialogue.settings(first.target,modelFor(first.target),onlineSession,true))}?:error("Web-интерфейс изменился или чат закрыт")
     if(next.target!=first.target||next.title!=first.title)error("Выбран другой чат или топик. Запусти снова.")
     groupDialogue.rememberNotice(first.target,modelFor(first.target),next.noticeRef,next.noticeStamp)
     if(next.pending){label.text="Распознаю согласие · "+first.title;if(returnGroup!=null&&android.os.SystemClock.elapsedRealtime()-switchedAt>15000L)checkedPrivate=true;continue}
     if(returnGroup!=null)checkedPrivate=true
     val now=System.currentTimeMillis()
     if(!WebReplyPolicy.eligible(first.target,next.target,next.mid,last,next.stamp,armedAt,now))continue
     last=next.mid;baselines[first.target]=last
     if(next.observedBotId.isNotBlank()){IgnoredBotPolicy.learn(s,next.observedBotId);continue}
     if(next.command.startsWith("@leave:")){val who=next.command.substringAfter(":");onlineSession.forget(first.target,who);withContext(Dispatchers.IO){onlineSession.revokeArchive(s,first.target,who)}}
     if(next.command=="/amen_revoke"){onlineSession.forget(first.target);withContext(Dispatchers.IO){onlineSession.revokeArchive(s,first.target)};privateConsent.remove(first.target);voiceConsent.remove(first.target);dialogue.forget(first.target);contextual.remove(first.target)}
     if(next.command.isBlank()||!ActivityGate.allowed(s))continue
     if(!WebChatRules(s).get(first.target).valid()){label.text="Правила чата требуют восстановления · "+first.title;continue}
     val observedElapsed=android.os.SystemClock.elapsedRealtime()
     if(!active||!ActivityGate.allowed(s)||!allowedSaved(first.target,first.title))continue
     val replyModel=modelFor(first.target)
     var rememberedQuestion:String?=null
     val jump=PrivateChatPriority.target(next.command,rotation.map{it.target})
     val answer=if(next.command.startsWith("@media:")){
      val who=onlineSession.sender(next.command)?:continue
      if(!useAi||!onlineSession.mediaGranted(s,first.target,who,replyModel)||!WebChatRules(s).get(first.target).openConversation()||IgnoredBotPolicy.blocked(s,first.target,who))continue
      label.text="Vision читает вложение · "+first.title
      val frames=readMedia(next){active&&allowedSaved(first.target,first.title)&&ActivityGate.allowed(s)&&onlineSession.mediaGranted(s,first.target,who,replyModel)}
      if(frames.isEmpty())"Не удалось прочитать это вложение. Пришли обычное фото или опиши текстом." else try{withContext(Dispatchers.IO){VisionTools.understand(applicationContext,s,replyModel,VisionTools.mediaPrompt(next.command),frames)}}catch(e:CancellationException){throw e}catch(e:Exception){"Vision сейчас недоступна. Пришли текст ошибки."}
     } else if(next.command.startsWith("@manual:"))groupDialogue.manualAnswer(first.target,next.command)?:continue else if(next.command.startsWith("@scm:"))groupDialogue.scmAnswer(first.target,next.command)?:continue else if(next.command.startsWith("@invite:")){WebModelChoice.cloudNotice(s,replyModel).ifBlank{WebModelChoice.LOCAL_NOTICE}} else if(groupDialogue.isControl(next.command)){
       val sender=next.command.substringAfter(':')
       if(next.command.startsWith("@joincloud:")&&next.cloudNotice!=WebModelChoice.cloudNotice(s,replyModel))continue
       val response=groupDialogue.control(first.target,next.command)?:continue
       if(next.command.startsWith("@joincloud:")&&groupDialogue.hasMember(first.target,sender))onlineSession.acceptNotice(s,first.target,sender,replyModel,next.cloudNotice)
       if(next.command.startsWith("@join:")&&next.archiveConsent&&groupDialogue.hasMember(first.target,sender))onlineSession.grantArchive(s,first.target,sender,replyModel)
       response
      }else when(next.command){
      "@private-invite"->WebModelChoice.cloudNotice(s,replyModel).ifBlank{WebModelChoice.LOCAL_NOTICE}
      LocalReplyProtocol.HELP->if(useAi)WebReplyPolicy.NOTICE else "Это автоматический помощник Amen AI. Сейчас включены только служебные ответы, локальный ИИ отключён."
      "/amen_cloud_chat"->{if(!onlineSession.acceptNotice(s,first.target,"private",replyModel,next.cloudNotice))continue;privateConsent.add(first.target);contextual.remove(first.target);dialogue.forget(first.target);WebChatRules(s).get(first.target).welcome()}
      "/amen_ai_chat"->{if(next.archiveConsent)onlineSession.grantArchive(s,first.target,"private",replyModel);privateConsent.add(first.target);contextual.remove(first.target);dialogue.forget(first.target);WebChatRules(s).get(first.target).welcome()}
       "/amen_ai_dialog"->{privateConsent.add(first.target);contextual.add(first.target);dialogue.forget(first.target);"Диалог с краткой памятью включён. Для отказа напиши «Отключить ответы ИИ»."}
      "/amen_ai_voice"->{if(s.flag("web_voice_premium",true)){voiceConsent[first.target]=now+120000L;"Отправь одно голосовое в течение двух минут. Telegram расшифрует его, а локальный ИИ подготовит ответ."}else "Распознавание голосовых выключено владельцем."}
      "/amen_revoke"->"Согласие отозвано. Обычные сообщения и голосовые больше не обрабатываются."
      else->{
       if(!useAi||!localReady(first.target))continue
       val query=if(next.command=="@voice"){
        voiceConsent.remove(first.target)
        label.text="Telegram расшифровывает голосовое · "+first.title
        transcribeVoice(next)
       }else if(next.command.startsWith("@text:")&&first.target in privateConsent)next.command.removePrefix("@text:") else groupDialogue.query(first.target,next.command)?:WebReplyPolicy.query(next.command)
       if(query==null){
        if(next.command=="@voice")"Не удалось получить готовую расшифровку Telegram. Напиши вопрос текстом или дождись владельца." else continue
       }else{
        label.text="Локальный ИИ готовит ответ · "+first.title
        val conversational=next.command.startsWith("@text:")&&first.target in contextual
        val context=if(conversational)dialogue.context(first.target,System.currentTimeMillis()) else ""
        if(DialoguePolicy.acknowledgment(query)&&!onlineSession.hasConversation(first.target,next.command,replyModel,s))continue
        rememberedQuestion=query
        if(PrivateChatPriority.requested(next.command)){if(jump!=null)"Хорошо, проверю личку и вернусь сюда." else "Эта личка не включена владельцем в список разрешённых чатов."} else try{withContext(Dispatchers.IO){onlineSession.answer(applicationContext,s,first.target,next.command,query,replyModel,context,next.senderName,next.quoted)}}catch(e:CancellationException){throw e}catch(e:Exception){s.log("Web: ошибка модели ("+e.javaClass.simpleName+")");label.text="Модель недоступна · ожидаю новые сообщения";null}?:continue
       }
      }
     }
     val wait=WebReplyPolicy.autoReplyWait(observedElapsed,android.os.SystemClock.elapsedRealtime(),System.currentTimeMillis(),s.get(WebReplyPolicy.AUTO_SEND_LAST_KEY).toLongOrNull()?:0L)
     if(wait>0L){label.text="Пауза отправки · "+first.title;delay(wait)}
     ensureActive()
     if(!WebPrivacyPolicy.ready(s)||!WebChatRules(s).get(first.target).valid())continue
     if(!active||epoch!=generation||!allowedSaved(next.target,next.title)||!ActivityGate.allowed(s)||AssistantService.running||System.currentTimeMillis()-next.stamp>WebReplyPolicy.MAX_RESPONSE_AGE_MS){label.text="Запрос устарел или режим остановлен · "+first.title;continue}
     if(next.command!=LocalReplyProtocol.HELP&&(!useAi||!localReady(first.target)||modelFor(first.target)!=replyModel))continue
     if(next.command.startsWith("@media:")&&!onlineSession.mediaGranted(s,first.target,onlineSession.sender(next.command).orEmpty(),replyModel))continue
     if(next.command.startsWith("@group:")&&groupDialogue.query(first.target,next.command)==null)continue
     if(next.command=="@private-invite"){if(!groupDialogue.invitePending(first.target,modelFor(first.target)))continue;groupDialogue.markAttempt(first.target,modelFor(first.target))}
     val out=if(next.command=="@private-invite")answer else onlineSession.formatReply(s,first.target,next.command,replyModel,AssistancePolicy.filter(answer),next.replyRequired)
     if(LearnedManuals(s).revision()!=manualVersion)continue
     if(next.command.startsWith("@manual:")&&groupDialogue.manualAnswer(first.target,next.command)!=answer)continue
     if(next.command.startsWith("@scm:")&&groupDialogue.scmAnswer(first.target,next.command)!=answer)continue
     s.putDurable(WebReplyPolicy.AUTO_SEND_LAST_KEY,System.currentTimeMillis().toString())
     val state=submit(next.expected(),out,false)
     if(!WebReplyPolicy.canContinueAfterSend(state)){s.log(WebReplyPolicy.sendFailure(state));label.text=WebReplyPolicy.sendFailure(state);continue}
     if(state=="submitted"){
      if(next.command=="@private-invite")groupDialogue.markSubmitted(first.target,modelFor(first.target))
      if(jump!=null)pendingPrivate=jump
      if(next.command.startsWith("@invite:"))groupDialogue.markSubmitted(first.target,modelFor(first.target))
      rememberedQuestion?.let{q->if(first.target in contextual)dialogue.record(first.target,q,answer,System.currentTimeMillis());withContext(Dispatchers.IO){onlineSession.recordAnswer(s,first.target,next.command,replyModel,q,answer,next.senderName)}}
      label.text="Ответ появился в чате · "+first.title+" · ожидаю новое сообщение";s.log("Telegram Web: исходящее сообщение обнаружено в чате")
     }else{s.log(WebReplyPolicy.sendFailure(state));label.text="Ответ без подтверждения · без повтора · ожидаю новые сообщения"}
    }
   }catch(e:CancellationException){throw e}catch(e:Exception){if(epoch==generation){val note=(e.message?:"Web-режим остановлен").take(300);label.text=note;s.put("web_last_error",note)}}
   finally{if(epoch==generation){job=null;refreshModel();updateFavorites()}}
  }
 }
 private suspend fun readMedia(next:Snapshot,allowed:()->Boolean):List<String>{
  val frames=linkedSetOf<String>();val limit=if(next.command.contains(":photo:"))1 else 3
  repeat(6){
   currentCoroutineContext().ensureActive();if(!allowed())return emptyList()
   val raw=withTimeoutOrNull(4000){eval("JSON.stringify(("+adapter+").mediaRead("+next.expected().toString()+"))")}.orEmpty()
   val o=runCatching{JSONObject(JSONTokener(raw).nextValue() as String)}.getOrNull()?:return frames.toList()
   when(o.optString("status")){
    "ready"->{val frame=o.optString("frame");if(frame.startsWith("data:image/jpeg;base64,")&&frame.length<=1500000)frames.add(frame)}
    "loading"->Unit
    else->return frames.toList()
   }
   if(frames.size>=limit)return frames.toList()
   delay(450)
  }
  return frames.toList()
 }

}

