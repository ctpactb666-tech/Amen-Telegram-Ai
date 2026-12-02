package ru.amen.telegram

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.scale
import androidx.compose.material3.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.text.DateFormat
import java.util.Date

private val bg=AmenBackground
private val panel=AmenPanel
private val cyan=AmenBlue
private val violet=AmenViolet
class MainActivity:ComponentActivity(){
 private var screenVisible by mutableStateOf(false)
 override fun onStart(){super.onStart();screenVisible=true}
 override fun onStop(){screenVisible=false;super.onStop()}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);Store(this).let{if(!it.flag("web_capture_v2")){it.setFlag("web_capture_allowed",true);it.setFlag("web_capture_configured",true);it.setFlag("web_capture_v2",true)};if(!it.flag("web_dialog_v3")){it.setFlag("web_address_conversation",true);it.setFlag("web_dialog_v3",true)}};setContent{
 MaterialTheme(colorScheme=darkColorScheme(primary=cyan,onPrimary=Color(0xFF071429),secondary=violet,secondaryContainer=Color(0xFF30234F),onSecondaryContainer=AmenWhite,background=bg,onBackground=AmenWhite,surface=panel,onSurface=AmenWhite,surfaceVariant=Color(0xFF1B2742),onSurfaceVariant=AmenMuted,outline=AmenBorder),typography=Typography(bodyLarge=TextStyle(fontSize=14.sp,lineHeight=19.sp),bodyMedium=TextStyle(fontSize=13.sp,lineHeight=17.sp),bodySmall=TextStyle(fontSize=11.sp,lineHeight=15.sp),labelLarge=TextStyle(fontSize=13.sp,lineHeight=17.sp),labelMedium=TextStyle(fontSize=12.sp,lineHeight=16.sp),titleMedium=TextStyle(fontSize=15.sp,lineHeight=19.sp))){Amen()}
 }}
 @OptIn(ExperimentalLayoutApi::class)
 @Composable private fun Amen(){
 val s=remember{Store(this)}
 val scope=rememberCoroutineScope()
 val cabinetSession=remember{CabinetSession()}
 val keyguard=remember{getSystemService(android.app.KeyguardManager::class.java)}
 fun cabinetAllowed()=cabinetSession.allowed(android.os.SystemClock.elapsedRealtime(),keyguard.isDeviceLocked,keyguard.isDeviceSecure)
 fun requireCabinet(){check(cabinetAllowed()){"Сеанс кабинета закрыт. Подтверди вход снова."}}
 var page by rememberSaveable{mutableStateOf(if(s.flag("onboard"))"Главная" else "Добро пожаловать")}
 var webCapture by remember{mutableStateOf(s.flag("web_capture_allowed",true))}
 LaunchedEffect(screenVisible){if(screenVisible)webCapture=s.flag("web_capture_allowed",true)}
 DisposableEffect(page,webCapture){
  val cabinetPage=page=="Лицензии Root PRO"
  val secure=cabinetPage||page=="Root PRO"||(page=="Рабочий Web"&&!webCapture)
  val already=(window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE)!=0
  if(secure&&!already)window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
  onDispose{if(secure&&!already)window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);if(cabinetPage)cabinetSession.lock()}
 }
 val motion=screenVisible&&s.flag("ui_motion",false)&&!getSystemService(android.os.PowerManager::class.java).isPowerSaveMode
 val transition=remember{Animatable(1f)}
 LaunchedEffect(page,motion){if(motion){transition.snapTo(.65f);transition.animateTo(1f,tween(160))}else transition.snapTo(1f)}
 var loginPreference by rememberSaveable{mutableStateOf("phone")}
 var knowledgeFolder by rememberSaveable{mutableStateOf(KnowledgeFolder.GENERAL.name)}
 var running by remember{mutableStateOf(AssistantService.running)}
 var showMore by rememberSaveable{mutableStateOf(false)}
 var workBusy by remember{mutableStateOf(false)}
 val downloadState by ModelDownloadService.state.collectAsState()
 val downloadActive=downloadState.active
 val busy=workBusy||downloadActive
 var status by remember{mutableStateOf("")}
 var revision by remember{mutableIntStateOf(0)}
 val transfer=downloadState.detail
 val transferFraction=downloadState.fraction
 val downloadingModel=downloadState.label
 LaunchedEffect(downloadState.active,downloadState.detail){if(!downloadState.active&&downloadState.detail.isNotBlank()){status=downloadState.detail;revision++}}
 val exportMemory=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
 if(uri!=null){try{contentResolver.openOutputStream(uri,"wt")?.use{it.write(s.get("knowledge").toByteArray(Charsets.UTF_8))}?:error("Файл недоступен");status="База знаний экспортирована (открытый текст)"}catch(e:Exception){status="Ошибка экспорта"}}
 }
 val importMemory=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
 if(uri!=null)try{val data=contentResolver.openInputStream(uri)?.use{input->val buf=ByteArray(8192);val out=java.io.ByteArrayOutputStream();while(true){val n=input.read(buf);if(n<0)break;check(out.size()+n<=2*1024*1024);out.write(buf,0,n)};out.toString("UTF-8")}?:error("Файл недоступен");s.put("knowledge",data);s.log("Импорт базы знаний владельцем");revision++;status="База знаний импортирована"}catch(e:Exception){status="Ошибка импорта (формат TXT, максимум 2 МБ)"}
 }

 val notify=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){scope.launch(Dispatchers.IO){runCatching{TaskReminders.schedule(applicationContext)}}}
 LaunchedEffect(Unit){withContext(Dispatchers.IO){runCatching{TaskReminders.schedule(applicationContext)}}}
 fun work(action:suspend ()->String){
 if(busy)return;workBusy=true;status=""
 scope.launch{
 try{status=withContext(Dispatchers.IO){action()};revision++}
 catch(e:CancellationException){throw e}
 catch(e:Exception){status="Ошибка: "+(if(e is IllegalStateException||e is IllegalArgumentException)e.message else Api.errorMessage(e))}
 finally{workBusy=false}
 }}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
 if(uri!=null)work{
 val name=contentResolver.query(uri,null,null,null,null)?.use{if(it.moveToFirst())it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))else null}?: "model.task"
 require(ModelFiles.supported(name)){"Поддерживаются .task и .gguf"}
 val safe=File(name).name; val dir=ModelFiles.directory(this@MainActivity)
 require(!File(dir,safe).exists()){"Модель с таким именем уже существует"}
 val temp=File.createTempFile("import-",".part",dir)
 try{contentResolver.openInputStream(uri)?.use{input->temp.outputStream().use{input.copyTo(it)}}?:error("Файл недоступен");ModelFiles.validate(temp,safe);check(temp.renameTo(File(dir,safe))){"Не удалось сохранить модель"}}
 finally{temp.delete()}
 s.put("model_Локальная модель",safe);s.put("provider","Локальная модель");"Модель импортирована: "+safe
 }}
 LaunchedEffect(screenVisible){if(screenVisible){while(true){running=AssistantService.running;revision++;delay(PerformancePolicy.uiInterval(running||WebBackgroundService.running||downloadActive))}}}
 val profiles=remember(revision){ConnectionProfiles.selected(s)}
 val webRunning=remember(revision){WebBackgroundService.running}
 val webFresh=remember(revision){WebBackgroundService.fresh()}
 val webServiceStatus=remember(revision){if(WebBackgroundService.running)WebBackgroundService.displayStatus() else s.get("web_background_error").ifBlank{WebBackgroundService.displayStatus()}}
 val showWeb=ConnectionProfile.WEB in profiles
 val showBot=ConnectionProfile.BOT in profiles
 val showTd=ConnectionProfile.TDLIB in profiles
 val webBookmarks=remember(revision){runCatching{WebBookmarks(s).all()}.getOrDefault(emptyList())}
 var webSetupStep by rememberSaveable{mutableIntStateOf((s.get("web_setup_step","0").toIntOrNull()?:0).coerceIn(0,5))}
 fun webStep(step:Int){webSetupStep=step.coerceIn(0,5);s.put("web_setup_step",webSetupStep.toString())}
 val tabs=listOf("Главная","Чаты","Модели","Инструменты")
 val botSections=listOf("Бот" to "Обзор","Telegram Business" to "Подключение","Владелец бота" to "Владелец","Чаты" to "Чаты","Согласия пользователей" to "Согласия","Модели" to "ИИ","Манера общения" to "Стиль","Ответы бота" to "Ответы","Режим активности" to "Расписание","Помощь" to "Помощь")
 val botPages=botSections.map{it.first}+listOf("Производительность","Ресурсы","История нагрузки","История","Статистика ИИ")
 var botHub by rememberSaveable{mutableStateOf(page in listOf("Бот","Владелец бота","Согласия пользователей","Ответы бота","Telegram Business"))}
 val activeTab=if(botHub)"Инструменты" else if(page=="Модели")"Модели" else LayoutPolicy.tab(page).takeIf{it in tabs}?:"Инструменты"
 val nav: (String)->Unit={requested->
  val required=when(requested){
   "Telegram Web без API","Фоновый Web","Рабочий Web"->ConnectionProfile.WEB
   "Личный аккаунт","Telegram API","Вход по телефону","Вход через QR-код","Личные чаты Telegram"->ConnectionProfile.TDLIB
   "Бот","Telegram Business","Владелец бота","Согласия пользователей","Ответы бота"->ConnectionProfile.BOT
   else->null
  }
  val target=if(required!=null&&required !in ConnectionProfiles.selected(s))"Подключение Telegram" else requested
  botHub=target=="Бот"||target in listOf("Владелец бота","Согласия пользователей","Telegram Business","Ответы бота")||(botHub&&target in botPages)
  if(page!=target){if(page=="Лицензии Root PRO")cabinetSession.lock();page=target;status=""}
 }
 val loginPage=if(loginPreference=="qr")"Вход через QR-код" else "Вход по телефону"
 fun backDestination()=if(botHub&&page!="Бот")"Бот" else if(page=="Telegram API")loginPage else LayoutPolicy.parent(page)
 val activeProfile=remember(revision){ConnectionProfiles.active(s)}
 val webSelected=activeProfile==ConnectionProfile.WEB
 fun openWebBookmark(row:WebBookmark?){
  if(!showWeb){status="Включи Telegram Web в подключениях.";return}
  if(AssistantService.running){status="Сначала останови службу Bot API или TDLib.";return}
  if(WebBackgroundService.running){status="Открыта текущая сессия службы. Для выбора другой темы останови её.";nav("Рабочий Web");return}
  ConnectionProfiles.activate(s,ConnectionProfile.WEB);revision++
  val intent=Intent(this@MainActivity,TelegramWebActivity::class.java)
  if(row!=null){intent.putExtra("web_peer",row.target.peer);intent.putExtra("web_topic",row.target.topic)}
  startActivity(intent)
 }
 fun openWeb(){openWebBookmark(null)}
 fun stopWeb(){
  s.setFlag("web_background_requested",false)
  s.put("web_background_error","")
  stopService(Intent(this@MainActivity,WebBackgroundService::class.java));revision++
 }
 fun startWeb(){
  if(WebBackgroundService.running||AssistantService.running)return
  val selected=webBookmarks.filter{it.enabled}
  if(selected.isEmpty()){webStep(4);nav("Telegram Web без API");return}
  if(selected.size>WebReplyPolicy.MAX_ROTATION_CHATS){webStep(4);nav("Telegram Web без API");status="Выбери до трёх чатов";return}
  if(selected.any{!WebModelChoice.ready(this@MainActivity,s,it.model.ifBlank{ReplyModel.webDefault(s)})}){webStep(2);nav("Telegram Web без API");status="Назначь доступную онлайн или локальную модель";return}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){webStep(1);nav("Telegram Web без API");return}
  if(!s.flag("web_background_start_confirmed")){webStep(0);nav("Telegram Web без API");return}
  runCatching{
   ConnectionProfiles.activate(s,ConnectionProfile.WEB)
   WebInvitationRun.begin(s)
   s.setFlag("web_background_requested",true)
   startForegroundService(Intent(this@MainActivity,WebBackgroundService::class.java));revision++
  }.onFailure{s.setFlag("web_background_requested",false);status="Не удалось запустить службу Web"}
 }
 val tabNav: (String)->Unit={target->botHub=false;nav(target)}
 BackHandler(enabled=page!="Главная"&&page!="Добро пожаловать"){nav(backDestination())}
 val fold by produceState<FoldingFeature?>(null){
  WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect{info->
   value=info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull{it.isSeparating}
  }
 }
 var origin by remember{mutableStateOf(Offset.Zero)}
 val density=LocalDensity.current
 val pageScroll=rememberSaveable(page,saver=ScrollState.Saver){ScrollState(0)}
 LaunchedEffect(page,webSetupStep){if(page=="Telegram Web без API")pageScroll.scrollTo(0)}
 val buildVersion=remember{runCatching{packageManager.getPackageInfo(packageName,0).versionName}.getOrNull()?:"—"}
 Surface(color=bg,modifier=Modifier.fillMaxSize()){
 BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding().onGloballyPositioned{origin=it.positionInWindow()}){
 AmenAtmosphere(Modifier.matchParentSize(),intensity=.85f)
 val vertical=fold?.takeIf{it.orientation==FoldingFeature.Orientation.VERTICAL}
 val horizontal=fold?.takeIf{it.orientation==FoldingFeature.Orientation.HORIZONTAL}
 val left=vertical?.let{with(density){(it.bounds.left-origin.x).toDp().value.toInt()}}
 val right=vertical?.let{with(density){(it.bounds.right-origin.x).toDp().value.toInt()}}
 val screenWidth=maxWidth
 val plan=LayoutPolicy.plan(screenWidth.value.toInt(),left,right,page=="Добро пожаловать")
 val width=plan.wide
 val splitTop=horizontal?.let{with(density){(it.bounds.top-origin.y).toDp()}}?.coerceIn(0.dp,maxHeight)
 val splitBottom=horizontal?.let{with(density){(it.bounds.bottom-origin.y).toDp()}}?.coerceIn(0.dp,maxHeight)
 val upperOnly=splitTop!=null&&splitBottom!=null&&splitTop>=maxHeight-splitBottom
 val topInset=if(splitBottom!=null&&!upperOnly)splitBottom else 0.dp
 val bottomInset=if(splitTop!=null&&upperOnly)maxHeight-splitTop else 0.dp
 Row(Modifier.fillMaxSize().padding(start=plan.leftInsetDp.dp,end=plan.rightInsetDp.dp,top=topInset,bottom=bottomInset)){
 if(width){
  Surface(color=panel,modifier=Modifier.width(plan.railDp.dp).fillMaxHeight()){
   Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){TelegramMark(Modifier.size(40.dp));Column{Text("AMEN",fontSize=19.sp,fontWeight=FontWeight.Bold,color=AmenWhite);Text("TELEGRAM AI",fontSize=10.sp,color=cyan)}}
    AmenStatus(running||webFresh)
    HorizontalDivider(Modifier.padding(vertical=8.dp))
    tabs.forEachIndexed{i,t->SideNav(t,listOf("⌂","▤","⚙","✧","▦")[i],activeTab==t){tabNav(t)}}
    HorizontalDivider(Modifier.padding(vertical=8.dp))
    listOf("Поручения","Обучение","Ресурсы","Настройки").forEach{t->SideNav(t,"›",page==t){nav(t)}}
   }
  }
  if(plan.gapDp>0)Spacer(Modifier.width(plan.gapDp.dp))
 }
 Column(Modifier.weight(1f).fillMaxHeight()){
 if(page!="Добро пожаловать")Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
 if((page !in tabs||botHub&&page!="Бот") && page!="Добро пожаловать")IconButton(onClick={nav(backDestination())}){Icon(Icons.Outlined.ArrowBack,contentDescription="Назад",tint=cyan)}
 if(page=="Главная"){Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){TelegramMark(Modifier.size(34.dp));Column{Text("Amen AI",fontSize=17.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)}}}else Text(if(botHub&&page!="Бот")"Бот · "+(botSections.firstOrNull{it.first==page}?.second?:page) else if(page=="Telegram Business")"Подключение бота" else if(page=="Отправитель")"Панель подключения" else if(page=="Инструменты")"Поддержка и система" else page,fontSize=if(screenWidth<360.dp)17.sp else 19.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
 if(page=="Главная"&&!width)AmenStatus(if(webSelected)webFresh else running&&!AssistantService.botDiscoveryOnly,activeText="Активен",inactiveText=if(webRunning||running)"Ожидание" else "Стоп")
 if(!width)IconButton(onClick={nav("Настройки")}){Icon(Icons.Outlined.Settings,contentDescription="Настройки",tint=cyan)}
 }
 if(botHub&&page!="Бот")Surface(color=panel,modifier=Modifier.fillMaxWidth()){
 Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
 TextButton(onClick={nav("Бот")}){Icon(Icons.Outlined.ArrowBack,contentDescription=null);Text("Все настройки бота")}
 Spacer(Modifier.weight(1f))
 TextButton(onClick={nav("Помощь")}){Text("Помощь")}
 }} 
 Box(Modifier.weight(1f).fillMaxWidth()){
 Column(Modifier.widthIn(max=760.dp).fillMaxWidth().align(Alignment.TopCenter).graphicsLayer{alpha=transition.value}.verticalScroll(pageScroll).padding(horizontal=if(screenWidth<360.dp)12.dp else 16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(if(page=="Главная")6.dp else 8.dp)){
 when(page){
 "Добро пожаловать"->ScreenContent {
 Spacer(Modifier.height(8.dp));AmenMark(Modifier.widthIn(max=320.dp).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally))
 Text("Amen\nTelegram AI",fontSize=34.sp,fontWeight=FontWeight.Bold,lineHeight=36.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.align(Alignment.CenterHorizontally))
 Text("Твой умный помощник в Telegram",color=AmenWhite,modifier=Modifier.align(Alignment.CenterHorizontally))
 listOf("Отвечает от твоего имени","Работает в группах и личке","Адаптируется на твоих примерах","Помогает управлять сообществами").forEach{label->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Icon(amenIcon(label),contentDescription=null,tint=violet);Text(label,fontSize=14.sp)}}
 Action("Начать настройку"){s.setFlag("onboard",true);nav("Подключение Telegram")}
 }
 "Подключение Telegram"->ScreenContent {
 Box(Modifier.fillMaxWidth().padding(vertical=10.dp),contentAlignment=Alignment.Center){TelegramMark(Modifier.size(72.dp))}
 AmenSection("Мои подключения","Выбери один или несколько способов")
 Text("Настройки отображаются только для выбранных подключений.",color=AmenMuted,fontSize=12.sp)
 listOf(ConnectionProfile.WEB,ConnectionProfile.TDLIB,ConnectionProfile.BOT).forEach{profile->
  val description=when(profile){
   ConnectionProfile.WEB->"Официальный вход по QR-коду или номеру · без API ID / Hash"
   ConnectionProfile.BOT->"BotFather · обычный бот и Telegram Business"
   ConnectionProfile.TDLIB->"Личный аккаунт · API ID и API Hash через TDLib"
  }
  AmenConnectionCard(profile.label,description,profile in profiles,!running&&!webRunning,onToggle={ConnectionProfiles.set(s,profile,it);revision++},onConfigure={
   nav(when(profile){ConnectionProfile.WEB->"Telegram Web без API";ConnectionProfile.BOT->"Telegram Business";ConnectionProfile.TDLIB->"Личный аккаунт"})
  })
 }
 if(webRunning)Action("Остановить фоновый Web"){stopWeb()}
 if(running)Action("Остановить текущую службу"){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}
 Tile("Хранение данных","Токены и API Hash сохраняются через Android Keystore. Сессия Web хранится в данных WebView на устройстве. Отключение профиля не удаляет сохранённые настройки.")
 if(profiles.isEmpty())Tile("Нет выбранных подключений","Включи хотя бы один способ.")
 Action("Продолжить настройку",profiles.isNotEmpty()){nav("Главная")}
 }
 "Telegram Web без API"->ScreenContent {
 AmenSection("Настройка Telegram Web","Один мастер · без API ID и Hash")
 val stages=listOf("Подключение","Разрешения","Модель ИИ","Правила ответов","Чаты и топики","Запуск")
 val pm=getSystemService(android.os.PowerManager::class.java)
 val notifications=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED
 val unrestricted=pm.isIgnoringBatteryOptimizations(packageName)
 val webModel=ReplyModel.webDefault(s)
 val selected=webBookmarks.filter{it.enabled}
 val modelReady=WebModelChoice.ready(this@MainActivity,s,webModel)
 if(webRunning){
  AmenWebState(webRunning,webFresh,webServiceStatus,selected.size,webBookmarks.size)
  Action("Открыть рабочий чат"){nav("Рабочий Web")}
  Action("Остановить для изменения настроек"){stopWeb()}
 }else{
  Text("ШАГ "+(webSetupStep+1)+" ИЗ "+stages.size,color=AmenBlue,fontSize=12.sp,fontWeight=FontWeight.Bold)
  LinearProgressIndicator(progress={(webSetupStep+1)/stages.size.toFloat()},modifier=Modifier.fillMaxWidth(),color=AmenBlue,trackColor=AmenBorder)
  Text(stages[webSetupStep],fontSize=20.sp,fontWeight=FontWeight.Bold)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
   stages.forEachIndexed{i,title->Box(Modifier.weight(1f).height(32.dp).background(if(i==webSetupStep)Brush.horizontalGradient(listOf(Color(0xFF0875DC),Color(0xFF8733DD))) else Brush.horizontalGradient(listOf(panel,panel)),RoundedCornerShape(9.dp)).border(1.dp,if(i==webSetupStep)cyan else AmenBorder,RoundedCornerShape(9.dp)).clickable{webStep(i)},contentAlignment=Alignment.Center){Text((i+1).toString(),color=if(i==webSetupStep)Color.White else AmenMuted,fontWeight=FontWeight.Bold,fontSize=12.sp)}}
  }
  var advanced by rememberSaveable(webSetupStep){mutableStateOf(false)}
  when(webSetupStep){
   0->{
    Tile("Вход в личный аккаунт","Открой официальный Telegram Web, войди по номеру телефона или QR-коду. Если уже входил, сессия может сохраниться.")
    Tile("Последняя проверка",WebReplyPolicy.connectionState(s.get("web_last_check"),s.get("web_verified_at").toLongOrNull()?:0L))
    Action("Войти / открыть Telegram Web",!running){openWeb()}
    Text("После входа вернись кнопкой «Меню» и продолжи настройку.",color=AmenMuted,fontSize=12.sp)
   }
   1->{
    AmenPermissionRow("Уведомления",notifications,if(notifications)"Разрешены" else "Нужно разрешить")
    if(!notifications)Action("Разрешить уведомления"){notify.launch(Manifest.permission.POST_NOTIFICATIONS)}
    AmenPermissionRow("Оптимизация батареи",unrestricted,if(unrestricted)"Исключение Android активно" else "Настрой работу без ограничений")
    Action("Настройки батареи"){startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))}
    TextButton(onClick={runCatching{startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))}}){Text("Проверить исключения Android")}
    Text("Samsung: Батарея → Без ограничений. Также проверь список спящих приложений.",color=AmenMuted,fontSize=12.sp)
    TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Скрыть дополнительные параметры" else "Дополнительные параметры")}
    if(advanced){Flag("Экономия при выключенном экране","Более редкая проверка в фоне",s,"web_background_economy",true)
    Flag("Удержание CPU","Ограниченное удержание процессора во время проверки",s,"web_background_wake",false)}
   }
   2->{
    Tile("Модель ответов",if(modelReady)"Готова: "+WebModelChoice.label(webModel) else "Настрой онлайн-провайдера или скачай локальную модель")
    WebModelPicker(s,"Модель Telegram Web",s.get("web_reply_model"),webModel){s.putDurable("web_reply_model",it);revision++}
    LinkTile("Онлайн-модели","Groq, OpenRouter, Gemini и другие · пошаговое подключение"){s.put("model_tab","online");nav("Модели")}
    LinkTile("Локальные модели","Скачать компактную модель на телефон"){s.put("model_tab","local");nav("Модели")}
    TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Скрыть резервную модель" else "Дополнительно: резервная модель")}
    if(advanced){ReplyModelPicker("Локальный резерв",s.get("web_local_fallback"),s.get("web_local_fallback")){s.putDurable("web_local_fallback",it);revision++}
    Tile("Онлайн-режим","Обработка только после согласия на выбранного провайдера. При 402/429 используется локальный резерв, если он настроен.")}
   }
   3->{
    Flag("Диалог в группах","Общаться с участниками после «Да»",s,"web_group_dialog")
    Flag("При ответе на моё сообщение","Продолжать адресованную беседу",s,"web_address_reply",true)
    Flag("Поддерживать беседу","Обычные сообщения после согласия",s,"web_address_conversation",true)
    Flag("Автоматическое приглашение","Одно «Да» для начала общения",s,"web_auto_invite",true)
    Flag("Повторять приглашение раз в час","Только в разрешённых группах и топиках",s,"web_repeat_invite",true)
    Flag("Помощь SCM Bot","Ответы по публичной справке без согласия на беседу. Админские вопросы — администрации.",s,"web_scm_help",true)
    TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Скрыть дополнительные правила" else "Дополнительные правила")}
    if(advanced){
     Field("Имена через запятую",s,"web_address_name","Иван Амен, Иван, Ваня, Вань, Ванёк")
     Field("Мой @username",s,"web_address_username")
     Flag("При обращении по имени","Распознавать указанные варианты",s,"web_address_name_enabled",true)
     Flag("При упоминании","Реагировать на @username",s,"web_address_mention",true)
     Flag("Приветствия и пожелания","Обычные приветствия",s,"web_address_greeting")
     Flag("Дружелюбные эмодзи","Уместные улыбки",s,"reply_social_emoji",true)
     Flag("Общие вопросы","Вопросы согласившихся участников",s,"web_address_question")
     Flag("Расшифровка Premium","Голосовые после согласия собеседника",s,"web_voice_premium",true)
    }
    Flag("Разрешение платформы подтверждено","Только при наличии необходимого разрешения Telegram",s,"consent_platform_permission")
   }
   4->{
    Tile("Выбранные чаты",selected.size.toString()+" из "+webBookmarks.size+" · максимум "+WebReplyPolicy.MAX_ROTATION_CHATS+" активных")
    selected.forEach{row->Tile(row.title,(if(row.target.topic.isBlank())"Чат" else "Топик "+row.target.topic)+" · "+WebModelChoice.label(row.model.ifBlank{webModel}))}
    TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Скрыть модели чатов" else "Отдельные модели для чатов")}
    if(advanced)selected.forEach{row->WebModelPicker(s,"Модель: "+row.title,row.model,row.model.ifBlank{webModel}){name->runCatching{WebBookmarks(s).updateModel(row.target.peer,row.target.topic,name)}.onSuccess{revision++}.onFailure{status="Не удалось сохранить модель"}}}
    Action("Добавить чат / топик",!running){openWeb()}
    LinkTile("Управление списком","Включение, отключение и отдельные модели"){nav("Чаты")}
   }
   5->{
    AmenPermissionRow("Уведомления",notifications,if(notifications)"Готово" else "Нужны уведомления")
    val chatsReady=selected.size in 1..WebReplyPolicy.MAX_ROTATION_CHATS
    val modelsReady=chatsReady&&selected.all{WebModelChoice.ready(this@MainActivity,s,it.model.ifBlank{webModel})}
    AmenPermissionRow("Чаты",chatsReady,selected.size.toString()+" выбрано")
    AmenPermissionRow("Модели",modelsReady,if(modelsReady)"Готовы" else "Назначь модели выбранным чатам")
    Tile("Как работает служба","После запуска можно вернуться в меню или свернуть приложение. Рабочий Web показывает именно окно службы. При сбое подключения статус и причина отображаются отдельно.")
    Action("Запустить и открыть рабочий чат",notifications&&chatsReady&&modelsReady&&!running&&s.flag("consent_platform_permission")){
     s.setFlag("web_background_start_confirmed",true);startWeb()
     if(s.flag("web_background_requested"))nav("Рабочий Web")
    }
    if(!s.flag("consent_platform_permission"))Text("Проверь разрешение платформы на шаге 4.",color=AmenMuted,fontSize=12.sp)
   }
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
   if(webSetupStep>0)OutlinedButton(onClick={webStep(webSetupStep-1)},modifier=Modifier.weight(1f)){Text("Назад")}
   if(webSetupStep<5)Box(Modifier.weight(1f)){AmenGradientButton("Далее →"){webStep(webSetupStep+1)}}
  }
 }
 LinkTile("Фоновая работа и диагностика","Статус, питание и ошибки"){nav("Фоновый Web")}
 LinkTile("Помощь","Инструкция по подключению"){nav("Помощь")}
 ChatToggle("Скриншоты в Web","Обычный и рабочий Telegram Web. Не публикуй личные данные и коды входа.",webCapture){webCapture=it;s.setFlag("web_capture_configured",true);s.setFlag("web_capture_allowed",it);revision++}
 }
 "Рабочий Web"->ScreenContent {
 Surface(color=panel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,if(webFresh)AmenGreen.copy(alpha=.45f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
   Box(Modifier.size(9.dp).background(if(webFresh)AmenGreen else AmenMuted,RoundedCornerShape(50)))
   Column(Modifier.weight(1f)){Text(if(webRunning)(if(webFresh)"AI · На связи" else "AI · Подключение") else "AI · Остановлен",fontWeight=FontWeight.Bold,fontSize=14.sp);Text(webServiceStatus,fontSize=12.sp,color=AmenMuted,minLines=2,maxLines=2,overflow=TextOverflow.Ellipsis)}
   IconButton(onClick={webCapture=!webCapture;s.setFlag("web_capture_configured",true);s.setFlag("web_capture_allowed",webCapture);revision++}){Icon(if(webCapture)Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,contentDescription=if(webCapture)"Скриншоты разрешены" else "Скриншоты запрещены",tint=if(webCapture)AmenGreen else AmenMuted)}
  }
 }
 val live by WebBackgroundService.preview.collectAsState()
 if(live!=null){
  Text("Живой чат · "+webBookmarks.count{it.enabled}+" разрешено",color=AmenMuted,fontSize=11.sp)
  LiveWebPreview(live)
 }else Tile("WebView","Служба ещё создаёт клиент или ожидает повторного подключения.")
 if(webRunning)Action("Остановить и открыть обычный Web"){
  stopWeb()
  scope.launch{repeat(30){if(!WebBackgroundService.running){openWeb();return@launch};delay(100)};status="Служба ещё останавливается"}
 }else Action("Открыть обычный Web",!running){openWeb()}
 LinkTile("Правила общения","Подпись AI · согласие · стиль"){nav("Правила ответов")}
 }
 "Фоновый Web"->ScreenContent {
 AmenSection("Фоновый Web","Независимая служба · без API ID и Hash")
 val pm=getSystemService(android.os.PowerManager::class.java)
 val notifications=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED
 val unrestricted=pm.isIgnoringBatteryOptimizations(packageName)
 AmenPermissionRow("Уведомления",notifications,if(notifications)"Разрешены" else "Требуется разрешение")
 if(!notifications)Action("Разрешить уведомления"){notify.launch(Manifest.permission.POST_NOTIFICATIONS)}
 AmenPermissionRow("Оптимизация батареи",unrestricted,if(unrestricted)"Разрешено · исключение Android активно" else "Не исключено из оптимизации Android")
 Action("Батарея приложения"){startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))}
 TextButton(onClick={runCatching{startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))}}){Text("Проверить исключения оптимизации")}
 Text("Samsung: в карточке приложения → Батарея → Без ограничений. Список спящих приложений Samsung проверяется отдельно; Android не сообщает приложению все параметры One UI.",fontSize=12.sp,color=AmenMuted)
 val selected=webBookmarks.filter{it.enabled}
 Tile("Разрешённые чаты",selected.size.toString()+" · "+selected.take(3).joinToString(" · "){it.title})
 AmenWebState(webRunning,webFresh,webServiceStatus,selected.size,webBookmarks.size)
 if(webRunning)Action("Открыть рабочий Web"){nav("Рабочий Web")}
 if(!webRunning&&s.get("web_background_error").isNotBlank()){
  Tile("Причина остановки",s.get("web_background_error"))
  Action("Открыть Web и проверить вход",!running){openWeb()}
 }
 Flag("Экономия при выключенном экране","Примерно 12 секунд вместо 3; Android может увеличить задержку.",s,"web_background_economy",true)
 Flag("Удержание CPU на время проверки","Короткие блокировки сна только при работающей службе.",s,"web_background_wake",false)
 var confirmWeb by remember{mutableStateOf(false)}
 if(webRunning)Action("Остановить службу Web"){stopWeb()}
 else Action("Запустить службу Web",notifications&&!running&&selected.size in 1..WebReplyPolicy.MAX_ROTATION_CHATS){if(s.flag("web_background_start_confirmed"))startWeb() else confirmWeb=true}
 if(selected.size>WebReplyPolicy.MAX_ROTATION_CHATS)Tile("Лимит тестового режима","Выбери не более трёх чатов.")
 if(confirmWeb)AlertDialog(onDismissRequest={confirmWeb=false},title={Text("Запустить независимый Web?")},text={Text("Проверь вход в нужный личный аккаунт и разрешение на автоматизацию. Только выбранные чаты и добровольные запросы. В фоне WebView может не получать события. При временном сбое связи служба продолжит ожидание и переподключение. При неопределённом результате отправки или отказе Telegram потребуется ручная проверка.")},confirmButton={TextButton(onClick={
 confirmWeb=false
 s.setFlag("web_background_start_confirmed",true);startWeb()
 }){Text("Запустить")}},dismissButton={TextButton(onClick={confirmWeb=false}){Text("Отмена")}})
 LinkTile("Выбрать чаты","Список разрешений и моделей"){nav("Чаты")}
 }
 "Telegram Business"->ScreenContent {
 AmenSection("Подключение бота","Bot API · отдельный способ подключения")
 LinkTile("Управление ботом","Настройки ассистента, команды и согласия"){nav("Бот")}
 Tile("Обычный бот в группе","Добавляется в группу и отправляет сообщения от своего имени.")
 Tile("Telegram Business","Отвечает от твоего имени только в разрешённых личных чатах, после привязки.")
 if(!botHub&&showWeb)LinkTile("Хочу отвечать от себя в группе","Telegram Web без API, без добавления бота"){nav("Telegram Web без API")}
 Text("1. Получи токен своего бота",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
 Text("В @BotFather создай бота командой /newbot или открой уже созданного через /mybots. Скопируй его Bot Token.",fontSize=12.sp,lineHeight=16.sp,color=AmenMuted)
 TextButton(onClick={runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://t.me/BotFather")))}.onFailure{status="Не удалось открыть BotFather"}}){Text("Открыть BotFather")}
 if(running)Tile("Изменение токена","Останови работающую службу, прежде чем менять токен.")
 else SecretField("Токен бота (Bot Token)",s,"bot"){BotConnection.clear(s);ServiceRecovery.clear(s);revision++}
 Text("2. Подключи получение событий",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 val count=remember(revision,token){if(token.isBlank())0 else ChatDirectory(s,token).all().count{it.group&&it.topic==0L}}
 Tile("Состояние",if(running&&SenderPolicy.mode(s)==SenderMode.BOT)AssistantService.botStatus else if(running)"Работает другой режим" else "Служба остановлена")
 if(AssistantService.businessStatus.isNotBlank())Tile("Последнее событие Business",AssistantService.businessStatus)
 var botCheck by remember(token){mutableStateOf("")}
 Tile("Проверка подключения",when{token.isBlank()->"Токен ещё не сохранён";!BotConnectionPolicy.validFormat(token)->"Неверный формат токена";BotConnection.confirmed(s,token)->"Токен и отсутствие webhook подтверждались за последние 24 часа";else->"Нужно проверить токен и отсутствие webhook"})
 Action("Проверить токен и возможности",!busy&&BotConnectionPolicy.validFormat(token)){work{
  BotConnection.clear(s)
  val me=Api.telegram(token,"getMe").getJSONObject("result")
  val webhook=Api.telegram(token,"getWebhookInfo").getJSONObject("result").optString("url")
  val report="Бот @"+me.optString("username")+" · вступление в группы: "+(if(me.optBoolean("can_join_groups"))"да" else "нет")+" · приватность групп: "+(if(me.optBoolean("can_read_all_group_messages"))"выключена" else "включена (команды боту доступны)")+" · Business: "+(if(me.optBoolean("can_connect_to_business"))"да" else "нет")+(if(webhook.isNotBlank())" · активен webhook" else " · webhook отсутствует")
 BotConnection.record(s,token,webhook.isNotBlank())
 withContext(Dispatchers.Main){botCheck=report}
 if(webhook.isNotBlank())"Токен действителен, но активен webhook другого сервиса." else "Токен действителен. Права конкретного чата проверяются отдельно."
 }}
 if(botCheck.isNotBlank())Tile("Результат проверки",botCheck)
 Action("Запустить поиск чатов бота",!busy&&!running&&token.isNotBlank()){
  work{
   Api.telegram(token,"getMe")
   check(Api.telegram(token,"getWebhookInfo").getJSONObject("result").optString("url").isBlank()){"У бота активен webhook. Отключи его у прежнего сервиса вручную."}
   withContext(Dispatchers.Main){
    s.setFlag("web_mode_selected",false);s.put("sender_mode",SenderMode.BOT.name)
    startForegroundService(Intent(this@MainActivity,AssistantService::class.java).setAction("DISCOVER"))
    if(Build.VERSION.SDK_INT>=33)notify.launch(Manifest.permission.POST_NOTIFICATIONS)
   }
   "Запущено обнаружение чатов. Автоответы в этом режиме не отправляются."
  }
 }
 if(running)Action("Остановить службу"){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}
 Text("3. Выбери, где будет работать бот",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
 Tile("Обычный бот в группах","Добавь бота участником открытой или закрытой группы. Сообщения в группе будут от имени бота, не твоего аккаунта.")
 Action("Добавить бота в группу",!busy&&token.isNotBlank()){work{
  val username=Api.telegram(token,"getMe").getJSONObject("result").getString("username")
  require(username.matches(Regex("[A-Za-z0-9_]+"))){"Не удалось определить имя бота"}
  withContext(Dispatchers.Main){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://t.me/"+username+"?startgroup=amen")))}
  "Выбери группу в Telegram. Затем отправь в ней сообщение или команду боту."
 }}
 LinkTile("Группы и чаты","Обнаружено групп: "+count){nav("Чаты")}
 Tile("Telegram Business · режим секретаря","В BotFather включи режим секретаря. В Telegram открой Настройки → Автоматизация чатов / Telegram Business, добавь того же бота и разреши выбранные личные чаты. Тогда бот сможет отвечать от твоего имени в этих чатах. Проверка токена не заменяет привязку.")
 Tile("Проверка групп","Bot API не выдаёт все группы твоего аккаунта. При активном поиске отправь команду боту в каждой нужной группе, даже если она закрытая.")
 if(!botHub)LinkTile("От чьего имени отвечать","Выбрать личный аккаунт или работу через бота"){nav("Отправитель")}
 if(running&&AssistantService.botDiscoveryOnly)Text("Сейчас работает только поиск чатов. Для автоответов останови поиск, выбери разрешения и запусти помощника с главной.",fontSize=12.sp,color=AmenMuted)
 }
 "Отправитель"->ScreenContent {
 val account by PersonalAccount.state.collectAsState()
 val sender=remember(revision){SenderPolicy.mode(s)}
 Text("Выбери, кто отправляет сообщения",fontSize=15.sp,fontWeight=FontWeight.Bold)
 Text("Режимы не переключаются автоматически. Для смены режима останови службу.",fontSize=12.sp,lineHeight=16.sp,color=AmenMuted)
 if(running)Action("Остановить службу для смены режима"){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}
 if(showWeb)Surface(onClick={ConnectionProfiles.activate(s,ConnectionProfile.WEB);revision++;status="Выбран Web. Открой чат и запусти автоответчик."},enabled=!running&&!webRunning&&!busy,color=panel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,if(webSelected)cyan else AmenBorder),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Icon(Icons.Outlined.AccountCircle,contentDescription=null,tint=cyan,modifier=Modifier.size(30.dp))
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
    Text("От моего аккаунта через Web",fontWeight=FontWeight.Bold,fontSize=14.sp)
    Text("Без API ID и API Hash. Личные чаты, группы, архив и топики. Автоответы в выбранном открытом чате.",fontSize=12.sp,lineHeight=17.sp,color=AmenMuted)
    if(webSelected)Text("Выбрано",fontSize=11.sp,color=AmenGreen)
   }
   RadioButton(webSelected,onClick=null,enabled=!running&&!busy)
  }
 }
 SenderMode.entries.filter{if(it==SenderMode.PERSONAL)showTd else showBot}.forEach{item->
  val selected=activeProfile==(if(item==SenderMode.PERSONAL)ConnectionProfile.TDLIB else ConnectionProfile.BOT)
  Surface(onClick={ConnectionProfiles.activate(s,if(item==SenderMode.PERSONAL)ConnectionProfile.TDLIB else ConnectionProfile.BOT);revision++;status="Режим сохранён. Настрой разрешения перед запуском."},enabled=!running&&!webRunning&&!busy,color=panel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,if(selected)cyan else AmenBorder),modifier=Modifier.fillMaxWidth()){
   Row(Modifier.background(Brush.horizontalGradient(listOf(if(selected)cyan.copy(alpha=.08f) else Color.Transparent,Color.Transparent))).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Icon(if(item==SenderMode.PERSONAL)Icons.Outlined.AccountCircle else Icons.Outlined.SmartToy,contentDescription=null,tint=if(selected)cyan else violet,modifier=Modifier.size(30.dp))
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text(if(item==SenderMode.PERSONAL)"От моего аккаунта через TDLib" else "Через подключённого бота",fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=18.sp)
     Text(if(item==SenderMode.PERSONAL)"Личные чаты и группы, в которых состоит мой аккаунт. Нужен вход через TDLib." else "В группах — имя и аватар бота. В разрешённой личке Business — от имени моего аккаунта после привязки.",fontSize=12.sp,lineHeight=17.sp,color=AmenMuted)
     if(selected)Text("Выбрано",fontSize=11.sp,color=AmenGreen)
    }
    RadioButton(selected,onClick=null,enabled=!running&&!busy)
   }
  }
 }
 if(activeProfile==null){Tile("Способ не выбран","Выбери активное подключение перед запуском автоответчика.")}
 else if(webSelected){
 Action("Открыть личные чаты и группы",!running){openWeb()}
 LinkTile("Настройка Web и локального ИИ","Без API ID и API Hash"){nav("Telegram Web без API")}
 }else if(activeProfile==ConnectionProfile.TDLIB){
  LinkTile("Личный аккаунт",if(account.phase=="ready")"Сессия подключена" else "Войти по телефону или QR-коду"){nav("Личный аккаунт")}
  if(account.phase=="ready")LinkTile("Мои группы и чаты","Открытые, закрытые, архив и топики"){nav("Личные чаты Telegram")}
 }else LinkTile("Подключение бота","Токен и проверка доступа"){nav("Telegram Business")}
 if(showWeb)LinkTile("От моего имени через Web","Без API ID и API Hash"){nav("Telegram Web без API")}
 LinkTile("Правила ответов","Разрешения и автоматическая отправка"){nav("Правила ответов")}
 }
 "Личный аккаунт"->ScreenContent {
 val account by PersonalAccount.state.collectAsState()
 AmenSection("Мой Telegram","Управление личной сессией")
 if(webSelected)Action("Открыть личный аккаунт Web",!running){openWeb()}
 Tile("Статус TDLib",account.detail.ifBlank{"Не подключён"}+(if(account.account.isNotBlank())" · "+account.account else ""))
 if(account.phase=="ready"){
  LinkTile("Мои группы и чаты","Выбрать разрешённые чаты"){nav("Личные чаты Telegram")}
  LinkTile("От чьего имени отвечать","Выбор личного режима"){nav("Отправитель")}
 }
 LinkTile("Войти по номеру телефона","Код и пароль двухэтапной проверки"){loginPreference="phone";nav("Вход по телефону")}
 LinkTile("Войти через QR-код","Подтверждение с другого устройства"){loginPreference="qr";nav("Вход через QR-код")}
 LinkTile("Telegram API","API ID и API Hash — настройка один раз"){nav("Telegram API")}
 if(showWeb)LinkTile("Личный аккаунт без API","Официальный Telegram Web · автоответчик в открытом окне"){nav("Telegram Web без API")}
 }
 "Telegram API"->ScreenContent {
 val account by PersonalAccount.state.collectAsState()
 val editable=account.phase in listOf("idle","unavailable")
 val savedHash=remember(revision){runCatching{s.secret("td_api_hash").matches(Regex("[a-fA-F0-9]{32}"))}.getOrDefault(false)}
 var apiId by remember{mutableStateOf(s.get("td_api_id"))}
 var hash by remember{mutableStateOf("")}
 AmenSection("Данные приложения","Настраиваются один раз для обоих способов входа")
 Tile("Где получить","Открой my.telegram.org, войди в свой аккаунт и выбери API development tools. Создай приложение и скопируй App api_id и App api_hash. Bot Token сюда не подходит.")
 Action("Открыть my.telegram.org"){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://my.telegram.org")))}.onFailure{status="Не удалось открыть браузер"}}
 if(!editable)Tile("Сессия уже открыта","Чтобы изменить API-данные, сначала закрой текущее подключение. Не выходи из аккаунта без необходимости.")
 OutlinedTextField(apiId,{apiId=it.filter{c->c.isDigit()}},enabled=editable,label={Text("API ID")},modifier=Modifier.fillMaxWidth(),singleLine=true)
 OutlinedTextField(hash,{hash=it.trim()},enabled=editable,label={Text(if(savedHash)"API Hash (сохранён; замена необязательна)" else "API Hash (32 символа)")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),singleLine=true)
 Action("Сохранить и продолжить",editable&&apiId.toIntOrNull()?.let{it>0}==true&&(hash.matches(Regex("[a-fA-F0-9]{32}"))||(hash.isBlank()&&savedHash&&apiId==s.get("td_api_id")))){
  try{if(hash.isNotBlank())s.saveSecret("td_api_hash",hash);s.put("td_api_id",apiId);hash="";revision++;nav(loginPage);status="API-данные сохранены"}catch(e:Exception){status="Ошибка сохранения"}
 }
 Text("API ID и API Hash обязательны для TDLib даже при QR-входе. Если Telegram не выдаёт API-данные, доступен отдельный режим Telegram Web без API.",fontSize=12.sp,lineHeight=17.sp,color=AmenMuted)
 }
 "Вход по телефону","Вход через QR-код"->ScreenContent {
 val account by PersonalAccount.state.collectAsState()
 val qrMode=page=="Вход через QR-код"
 val savedCredentials=remember(revision,account.phase){(s.get("td_api_id").toIntOrNull()?:0)>0&&runCatching{s.secret("td_api_hash").matches(Regex("[a-fA-F0-9]{32}"))}.getOrDefault(false)}
 val editable=account.phase in listOf("idle","unavailable")
 var phone by remember{mutableStateOf("")}
 var pendingPhone by remember{mutableStateOf("")}
 var pendingQr by remember{mutableStateOf(false)}
 var code by remember{mutableStateOf("")}
 var password by remember{mutableStateOf("")}
 var confirmLogout by remember{mutableStateOf(false)}
 LaunchedEffect(page,account.phase,pendingPhone,pendingQr){
  if(account.phase=="phone"&&qrMode&&pendingQr){pendingQr=false;PersonalAccount.qr()}
  else if(account.phase=="phone"&&!qrMode&&pendingPhone.isNotBlank()){val n=pendingPhone;pendingPhone="";PersonalAccount.phone(n);phone=""}
  else if(account.phase=="ready"){pendingPhone="";pendingQr=false}
 }
 Box(Modifier.fillMaxWidth().padding(vertical=8.dp),contentAlignment=Alignment.Center){
  Box(Modifier.size(88.dp).background(Brush.radialGradient(listOf(cyan.copy(alpha=.24f),Color.Transparent))),contentAlignment=Alignment.Center){
   Icon(if(qrMode)Icons.Outlined.QrCode else Icons.Outlined.PhoneAndroid,contentDescription=null,tint=cyan,modifier=Modifier.size(56.dp))
  }
 }
 Text(if(qrMode)"Подключение по QR-коду" else "Введи номер своего Telegram",fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.align(Alignment.CenterHorizontally))
 Text(if(qrMode)"Подтверди вход через Telegram на другом устройстве." else "Telegram отправит код подтверждения. Если включена двухэтапная проверка, потребуется пароль.",fontSize=12.sp,lineHeight=17.sp,color=AmenMuted)
 AmenAuthProgress(if(savedCredentials&&editable)"phone" else account.phase)
 if(!PersonalAccount.available)Tile("Нужна полная версия","TDLib не включена в эту сборку. Вход по телефону и QR недоступен.")
 else if(!savedCredentials&&editable){
  Tile("Однократная настройка","Перед первым входом нужны API ID и API Hash приложения Telegram. После сохранения они не будут запрашиваться каждый раз.")
  Action("Настроить Telegram API"){nav("Telegram API")}
 }else when(account.phase){
  "idle","unavailable","phone"->{
   if(qrMode){
    Action(if(editable)"Получить QR-код" else "Запросить QR-код повторно"){
     if(editable){pendingQr=true;PersonalAccount.start(this@MainActivity,s)} else PersonalAccount.qr()
    }
    Tile("Как отсканировать","Telegram на другом устройстве → Настройки → Устройства → Подключить устройство. Наведи камеру на QR-код, который появится здесь.")
   }else{
    OutlinedTextField(phone,{phone=it.filter{ch->ch.isDigit()||ch=='+'}.take(17)},label={Text("Номер телефона в международном формате")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Phone))
    Action("Получить код Telegram",phone.matches(Regex("[+][0-9]{7,16}"))){
     if(editable){pendingPhone=phone;PersonalAccount.start(this@MainActivity,s)}else{PersonalAccount.phone(phone);phone=""}
    }
   }
  }
  "starting","parameters","identifying"->{LinearProgressIndicator(Modifier.fillMaxWidth());Text("Подключение к Telegram…",fontSize=12.sp,color=AmenMuted)}
  "code"->{if(qrMode){Tile("Ожидается код входа по телефону","Продолжи начатую авторизацию или отмени её, чтобы получить QR-код.");LinkTile("Продолжить вход по телефону","Ввести код Telegram"){loginPreference="phone";nav("Вход по телефону")}}else{OutlinedTextField(code,{code=it},label={Text("Код из Telegram")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),singleLine=true);Action("Подтвердить код",code.isNotBlank()){PersonalAccount.code(code);code=""}}}
  "password"->{OutlinedTextField(password,{password=it},label={Text("Пароль двухэтапной проверки")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),singleLine=true);Action("Подтвердить пароль",password.isNotBlank()){PersonalAccount.password(password);password=""}}
  "qr"->{if(qrMode){if(account.qr.isNotBlank())QrImage(account.qr);Text("Открой Telegram на другом устройстве → Настройки → Устройства → Подключить устройство.",fontSize=12.sp,lineHeight=17.sp,color=AmenMuted)}else{Tile("Открыта QR-авторизация","Чтобы начать вход по номеру, закрой текущую попытку подключения.");LinkTile("Вернуться к QR-коду","Продолжить текущую авторизацию"){loginPreference="qr";nav("Вход через QR-код")}}}
  "ready"->{Tile("Личный аккаунт подключён",account.account);Action("Мои группы и чаты"){nav("Личные чаты Telegram")};LinkTile("От чьего имени отвечать","Выбрать личный режим"){nav("Отправитель")};TextButton(onClick={confirmLogout=true}){Text("Выйти из аккаунта")}}
 }
 if(account.detail.isNotBlank())Tile("Состояние подключения",account.detail)
 if(!editable&&account.phase!="closing")TextButton(onClick={pendingPhone="";pendingQr=false;PersonalAccount.close()}){Text(if(account.phase=="ready")"Закрыть подключение, сохранив сессию" else "Отменить текущую попытку")}
 if(editable&&savedCredentials)TextButton(onClick={nav("Telegram API")}){Text("Изменить API-данные")}
 if(confirmLogout)AlertDialog(onDismissRequest={confirmLogout=false},title={Text("Завершить сессию Telegram?")},text={Text("Для следующего входа потребуется авторизация.")},confirmButton={TextButton(onClick={confirmLogout=false;PersonalAccount.logout()}){Text("Выйти")}},dismissButton={TextButton(onClick={confirmLogout=false}){Text("Отмена")}})
 if(editable)TextButton(onClick={loginPreference=if(qrMode)"phone" else "qr";nav(if(qrMode)"Вход по телефону" else "Вход через QR-код")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text(if(qrMode)"Войти по номеру телефона" else "Войти через QR-код")}
 }
 "Главная"->ScreenContent {
 val account by PersonalAccount.state.collectAsState()
 val personalLists by PersonalDirectory.state.collectAsState()
 val allowedGroups=if(SenderPolicy.mode(s)==SenderMode.PERSONAL)personalLists.chats.count{it.kind=="group"&&PersonalPermissions.enabled(s,personalLists.owner,"group",it.id)} else remember(revision){runCatching{val token=s.secret("bot");if(token.isBlank())0 else ChatDirectory(s,token).let{d->d.all().count{it.group&&it.topic==0L&&d.enabled(it)}}}.getOrDefault(0)}
 val knowledgeCount=remember(revision){KnowledgeFolders.count(s)+runCatching{LearningStore(s).examples().count{it.enabled}}.getOrDefault(0)}
 AmenHero(if(webSelected)webFresh&&ActivityGate.allowed(s) else running&&!AssistantService.botDiscoveryOnly)
 if(webSelected&&webRunning&&!webFresh)LinkTile("Проверить подключение","Посмотреть фактическое окно Telegram"){nav("Рабочий Web")}
 AmenMetrics(s.repliesToday(),if(webSelected&&showWeb)webBookmarks.count{it.enabled} else allowedGroups,knowledgeCount,if(webSelected)"разрешено\nчатов и тем" else "разрешено\nгрупп")
 AmenPower(running||webSelected&&webRunning,autoReply=if(webSelected)webFresh&&ActivityGate.allowed(s) else s.flag("auto_send")&&ActivityGate.allowed(s)&&!AssistantService.botDiscoveryOnly,animate=motion,onClick={
 if(webSelected&&WebBackgroundService.running){stopWeb()}
 else if(running){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}
 else if(profiles.isEmpty()){nav("Подключение Telegram")}
 else if(activeProfile==null){nav("Отправитель")}
 else if(webSelected){startWeb()}
 else if(activeProfile==ConnectionProfile.TDLIB&&!s.flag("personal_transport")){nav("Правила ответов")}
 else if(activeProfile==ConnectionProfile.TDLIB&&PersonalAccount.state.value.phase!="ready"){nav("Личный аккаунт")}
 else if(activeProfile==ConnectionProfile.BOT&&runCatching{s.secret("bot")}.getOrDefault("").isBlank()){nav("Подключение Telegram")}
 else{runCatching{ConnectionProfiles.activate(s,checkNotNull(activeProfile));startForegroundService(Intent(this@MainActivity,AssistantService::class.java));if(Build.VERSION.SDK_INT>=33)notify.launch(Manifest.permission.POST_NOTIFICATIONS)}.onFailure{status="Не удалось запустить фоновую службу"}}
 })
 AmenShortcuts(listOf(AmenShortcut("Чаты и группы","Разрешения и топики",if(webSelected)"Чаты" else if(SenderPolicy.mode(s)==SenderMode.PERSONAL)"Личные чаты Telegram" else "Чаты"),AmenShortcut("Правила ответов","Автоматизация","Правила ответов"),AmenShortcut("Быстрые ответы","Шаблон и правила","Быстрые ответы"),AmenShortcut("Настройки","Подключения и система","Настройки")),compact=true,nav=nav)
 if(webSelected)Action(if(webRunning)"Открыть рабочий чат" else "Настроить Telegram Web"){nav(if(webRunning)"Рабочий Web" else "Telegram Web без API")}
 if(showWeb)LinkTile("Telegram Web","Личный аккаунт · "+webBookmarks.size+" сохранённых чатов и тем"){nav("Telegram Web без API")}
 if(showBot)LinkTile("Telegram Bot","Обычный бот и Business"){nav("Бот")}
 if(showTd)LinkTile("API ID / Hash","Личный аккаунт TDLib"){nav("Личный аккаунт")}
 LinkTile("Мои подключения",profiles.joinToString(" · "){it.label}.ifBlank{"Выбери нужные способы"}){nav("Подключение Telegram")}
 if(profiles.isNotEmpty())LinkTile("От чьего имени отвечать",activeProfile?.label?:"Выбери активный режим"){nav("Отправитель")}

 if(running&&AssistantService.botDiscoveryOnly)Tile("Поиск обычного бота","Это не Web. Автоответы отключены.")

 TextButton(onClick={showMore=!showMore},modifier=Modifier.fillMaxWidth()){Text(if(showMore)"Скрыть дополнительные инструменты" else "Все инструменты",fontSize=12.sp);Icon(if(showMore)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)}
 if(showMore){LinkTile("Личный аккаунт",if(account.phase=="ready")account.account.ifBlank{"Подключён"} else "Не подключён · Настроить Telegram"){nav("Подключение Telegram")}}
 if(showMore)AmenShortcuts(listOf(AmenShortcut("Модели",ModelPolicy.provider(s),"Модели"),AmenShortcut("Поручения","Задания и сроки","Поручения"),AmenShortcut("Ресурсы","ОЗУ и батарея","Ресурсы"),AmenShortcut("История","Журнал событий","История"),AmenShortcut("Статистика ИИ","Задержка и токены","Статистика ИИ"),AmenShortcut("Черновики","Редактор ответов","Черновики")),nav=nav)
 }
 "Чаты"->ScreenContent {
 AmenSection(if(botHub)"Чаты обычного бота" else "Группы и чаты",if(botHub)"Bot API" else "Выбранные подключения")
 var chatMode by rememberSaveable{mutableStateOf("WEB")}
 val mode=if(botHub)"BOT" else chatMode.takeIf{value->profiles.any{it.name==value}}?:profiles.firstOrNull()?.name.orEmpty()
 if(!botHub){
 FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){ConnectionProfile.entries.filter{it in profiles}.forEach{item->AmenFilter(mode==item.name,onClick={chatMode=item.name},label={Text(if(item==ConnectionProfile.WEB)"Мой Web" else item.label)})}}
 }
 if(mode.isEmpty()){LinkTile("Выбрать подключение","Web, Bot или API ID / Hash"){nav("Подключение Telegram")}}
 else if(mode=="TDLIB"){LinkTile("Каталог TDLib","Контакты и группы личного аккаунта"){nav("Личные чаты Telegram")}}
 else if(mode=="WEB"){
 if(running){Tile("Работает другая служба","Для Web необходимо остановить Bot API / TDLib.");Action("Остановить службу"){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}}
 AmenWebState(webRunning,webFresh,webServiceStatus,webBookmarks.count{it.enabled},webBookmarks.size)
 Action("+ Выбрать группу или топик",!running&&!webRunning){openWeb()}
 if(webRunning){Text("Разрешения сохранены. Изменение списка заблокировано, пока работает служба.",fontSize=12.sp,color=AmenMuted);LinkTile("Рабочий Web","Посмотреть окно текущей службы"){nav("Рабочий Web")};TextButton(onClick={stopWeb()}){Text("Остановить для изменения списка")}}
 LinkTile("Управление службой","Запуск, остановка, разрешения"){nav("Фоновый Web")}
 var webSearch by remember{mutableStateOf("")}
 AmenSearch(webSearch){webSearch=it}
 var webKind by rememberSaveable{mutableIntStateOf(0)}
 FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Все ("+webBookmarks.size+")","Личные ("+webBookmarks.count{!it.target.peer.startsWith("-")}+")","Группы ("+webBookmarks.count{it.target.peer.startsWith("-")}+")").forEachIndexed{i,t->AmenFilter(webKind==i,onClick={webKind=i},label={Text(t)})}}
 var reopen by remember{mutableStateOf<WebBookmark?>(null)}
 var removeWeb by remember{mutableStateOf<WebBookmark?>(null)}
 var expandedWeb by rememberSaveable{mutableStateOf("")}
 webBookmarks.filter{webKind==0||(webKind==1&&!it.target.peer.startsWith("-"))||(webKind==2&&it.target.peer.startsWith("-"))}.groupBy{it.target.peer}.forEach{(peer,rows)->
 val groupName=rows.firstOrNull{it.target.topic.isBlank()}?.title?:if(peer.startsWith("-"))"Группа "+peer else rows.first().title
 if(groupName.contains(webSearch,true)||rows.any{it.title.contains(webSearch,true)}){
 Text(groupName,fontWeight=FontWeight.SemiBold)
 if(rows.size>1&&!webRunning)WebModelPicker(s,"Модель всех сохранённых тем","",ReplyModel.webDefault(s)){name->runCatching{WebBookmarks(s).updateModel(peer,null,name)}.onSuccess{revision++;status="Модель сохранённых тем изменена"}.onFailure{status="Не удалось сохранить модель"}}
 rows.forEach{row->
 val rowKey=row.target.peer+":"+row.target.topic
 val choice=row.model.ifBlank{ReplyModel.webDefault(s)}
 val ready=WebModelChoice.ready(this@MainActivity,s,choice)
 Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,if(row.enabled)AmenBlue.copy(alpha=.45f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    AmenAvatar(row.title,peer.startsWith("-"))
    Column(Modifier.weight(1f)){Text(row.title,fontWeight=FontWeight.SemiBold,fontSize=14.sp);Text(if(row.target.topic.isBlank())"Чат" else "Топик "+row.target.topic,color=AmenMuted,fontSize=11.sp)}
    Switch(row.enabled,{enabled->runCatching{WebBookmarks(s).setEnabled(peer,row.target.topic,enabled)}.onSuccess{revision++}.onFailure{status="Не удалось сохранить"}},enabled=!webRunning)
   }
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Icon(if(WebModelChoice.online(choice)!=null)Icons.Outlined.Cloud else Icons.Outlined.Memory,null,tint=if(ready)AmenGreen else AmenViolet,modifier=Modifier.size(18.dp))
    Text(WebModelChoice.label(choice).ifBlank{"Модель не выбрана"},fontSize=12.sp,color=if(ready)AmenWhite else AmenMuted,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
    Text(if(ready)"Готово" else "Настроить",fontSize=11.sp,color=if(ready)AmenGreen else AmenBlue)
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    OutlinedButton(onClick={if(webRunning)nav("Рабочий Web") else reopen=row},modifier=Modifier.weight(1f)){Text("Открыть")}
    OutlinedButton(onClick={expandedWeb=if(expandedWeb==rowKey)"" else rowKey},modifier=Modifier.weight(1f)){Text("Настроить")}
   }
   if(expandedWeb==rowKey){
    if(!webRunning)WebModelPicker(s,"Модель этого чата / топика",row.model,choice){name->runCatching{WebBookmarks(s).updateModel(peer,row.target.topic,name)}.onSuccess{revision++}.onFailure{status="Не удалось сохранить модель"}}
    else Text("Останови службу перед сменой модели.",color=AmenMuted,fontSize=12.sp)
    TextButton(onClick={removeWeb=row},enabled=!webRunning){Text("Удалить из Web-списка")}
   }
  }
 }
 }
 }
 }
 if(webBookmarks.isEmpty())Tile("Пока нет выбранных чатов","Открой Telegram Web, зайди в группу и нажми «Выбрать чат».")
 reopen?.let{row->AlertDialog(onDismissRequest={reopen=null},title={Text("Открыть "+row.title+"?")},text={Text("Проверь, что Web использует тот же личный аккаунт. Разрешения и модель сохранены; нажми запуск в окне Web.")},confirmButton={TextButton(onClick={reopen=null;openWebBookmark(row)}){Text("Открыть")}},dismissButton={TextButton(onClick={reopen=null}){Text("Отмена")}})}
 removeWeb?.let{row->AlertDialog(onDismissRequest={removeWeb=null},title={Text("Удалить закладку?")},text={Text(row.title+" · сама группа в Telegram не изменится.")},confirmButton={TextButton(onClick={runCatching{WebBookmarks(s).remove(row.target.peer,row.target.topic)}.onSuccess{revision++}.onFailure{status="Ошибка удаления"};removeWeb=null}){Text("Удалить")}},dismissButton={TextButton(onClick={removeWeb=null}){Text("Отмена")}})}
 LinkTile("Настройки Web","Общая модель и запуск"){nav("Telegram Web без API")}
 }else{
 Text("Чаты обычного бота и Telegram Business",color=violet)
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 if(token.isBlank())LinkTile("Подключить бота","Добавь токен BotFather"){nav("Telegram Business")}
 else{
 val directory=remember(token){ChatDirectory(s,token)}
 var query by remember{mutableStateOf("")}
 var selectedTab by rememberSaveable{mutableIntStateOf(1)}
 var permissionFilter by remember{mutableIntStateOf(0)}
 var botLimit by remember{mutableIntStateOf(30)}
 var expandedBot by rememberSaveable{mutableStateOf<Long?>(null)}
 var editingTopic by remember{mutableStateOf<KnownChat?>(null)}
 var topicAlias by remember{mutableStateOf("")}
 LaunchedEffect(selectedTab,permissionFilter,query){botLimit=30}
 val entries=remember(revision,token){directory.all()}
 val current=entries.filter{it.topic==0L&&it.group==(selectedTab==1)}
 FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Все ("+current.size+")","Активные ("+current.count{directory.enabled(it)}+")","Выключены ("+current.count{!directory.enabled(it)}+")").forEachIndexed{i,label->AmenFilter(permissionFilter==i,onClick={permissionFilter=i},label={Text(label)})}}
 fun visible(c:KnownChat)=permissionFilter==0||(permissionFilter==1&&directory.enabled(c))||(permissionFilter==2&&!directory.enabled(c))
 FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 AmenFilter(selected=selectedTab==0,onClick={selectedTab=0},label={Text("Личные")})
 AmenFilter(selected=selectedTab==1,onClick={selectedTab=1},label={Text("Группы")})
 }
 AmenSearch(query){query=it}
 Text("Никому не отвечаем без явного разрешения.",color=violet)
 if(selectedTab==0){
 Text("Здесь появляются собеседники из доступных боту Business-чатов. Полный список контактов Telegram пока недоступен.")
 val people=entries.filter{!it.group&&visible(it)&&(it.label.contains(query,true)||it.id.toString().contains(query))}
 if(people.isEmpty())Tile("Пока нет собеседников","Запусти службу, получи новое сообщение в подключённом Business-чате.")
 people.take(botLimit).forEach{c->ChatToggle(c.label,"Ответы: "+if(directory.enabled(c))"вкл." else "выкл.",directory.enabled(c),avatar=true){directory.set(c,it);revision++}
 if(directory.enabled(c))ReplyModelPicker("Модель для "+c.label,directory.model(c),directory.replyModel(c.id,0)){directory.setModel(c,it);revision++}}
 if(people.size>botLimit)Action("Показать ещё ("+(people.size-botLimit)+")"){botLimit+=30}
 if(s.chats().isNotEmpty())Tile("Старые разрешения","После обновления выбери собеседников заново. Старые ID не включают ответы автоматически.")
 }else{
 Action("+ Добавить группу в Telegram",!busy){work{
  val username=Api.telegram(token,"getMe").getJSONObject("result").getString("username")
  require(username.matches(Regex("[A-Za-z0-9_]+"))){"Не удалось определить имя бота"}
  withContext(Dispatchers.Main){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://t.me/"+username+"?startgroup=amen")))}
  "Выбери открытую или закрытую группу. Отправь в группе /amen_ai@"+username+" при активном поиске чатов."
 }}
 if(!running)LinkTile("Запустить обнаружение групп","Без автоматических ответов"){nav("Telegram Business")}
 Action("Скопировать команду обнаружения",!busy){work{val username=Api.telegram(token,"getMe").getJSONObject("result").getString("username");require(username.matches(Regex("[A-Za-z0-9_]+")));withContext(Dispatchers.Main){copyRootText("Команда обнаружения","/amen_connect@"+username)};"Команда скопирована. Вставь её в нужный топик при работающем поиске чатов."}}
 Text("Закрытая группа не обязана иметь @username. Добавь в неё бота и отправь команду /amen_ai@имя_бота, пока поиск чатов активен. Можно также указать числовой ID.",fontSize=12.sp,color=AmenMuted,lineHeight=16.sp)
 if(running&&SenderPolicy.mode(s)==SenderMode.BOT)Tile("Получение групп",AssistantService.botStatus)
 Text("В этом разделе сообщения отправляются от имени обычного бота после его запуска. Личный аккаунт настраивается отдельно.")
 val groups=entries.filter{it.group&&it.topic==0L&&visible(it)&&(it.label.contains(query,true)||it.id.toString().contains(query))}
 if(groups.isEmpty())Tile("Пока нет групп","Добавь бота, запусти обнаружение и отправь в группе команду боту.")
 var chatLookup by rememberSaveable{mutableStateOf("")}
 Text("Закрытые группы: скопируй ссылку на сообщение в нужном топике, если Telegram разрешает копирование. Вставь её сюда. Повторное вступление не требуется.",color=AmenMuted,fontSize=12.sp)
 OutlinedTextField(chatLookup,{chatLookup=it.take(512)},label={Text("ID, @username или ссылка на сообщение")},modifier=Modifier.fillMaxWidth(),singleLine=true)
 Action("Проверить и добавить группу / топик",!busy&&BotGroupLink.parse(chatLookup)!=null){
  val target=BotGroupLink.parse(chatLookup)?:return@Action
  val query=target.chat
  work{
   val me=Api.telegram(token,"getMe").getJSONObject("result")
   val chat=Api.telegram(token,"getChat",JSONObject().put("chat_id",query.toLongOrNull()?:query)).getJSONObject("result")
   require(chat.optString("type") in listOf("group","supergroup")){"Указанный чат не является группой"}
   val id=chat.getLong("id")
   val member=Api.telegram(token,"getChatMember",JSONObject().put("chat_id",id).put("user_id",me.getLong("id"))).getJSONObject("result")
   val memberStatus=member.optString("status")
   require(BotGroupLink.member(memberStatus,member.optBoolean("is_member"))){"Бот не состоит в этой группе. Добавь его через участников группы."}
   val group=KnownChat(id,chat.optString("title",id.toString()),true,chat.optBoolean("is_forum"))
   directory.remember(group)
   val topic=target.topic
   if(group.forum&&topic!=null&&directory.all().none{it.id==id&&it.topic==topic})directory.remember(group.copy(topic=topic,topicLabel="Топик #"+topic+" (по ссылке)"))
   withContext(Dispatchers.Main){expandedBot=id;permissionFilter=0;chatLookup="";revision++}
   val access=if(memberStatus=="restricted"&&!member.optBoolean("can_send_messages"))" · бот ограничен в отправке" else " · членство подтверждено"
   group.label+access+if(group.forum&&topic!=null)" · топик #"+topic+" добавлен по ссылке; отправь команду обнаружения для проверки. Разрешения не изменены." else " · группа добавлена. Для форума открой нужный топик и отправь команду обнаружения."
  }
 }
 groups.take(botLimit).forEach{g->
 ChatToggle(g.label,if(g.forum)"Форум · "+entries.count{it.id==g.id&&it.topic>0&&!it.topicClosed&&directory.enabled(it)}+" разрешённых топиков" else if(directory.enabled(g))"Ответы: вкл." else "Ответы: выкл.",directory.enabled(g),avatar=true,group=true){directory.set(g,it);revision++}
 if(directory.enabled(g))ReplyModelPicker("Модель группы",directory.model(g),directory.replyModel(g.id,0)){directory.setModel(g,it);revision++}
 if(g.forum){
 val topics=entries.filter{it.group&&it.id==g.id&&it.topic>0}.sortedBy{directory.topicAlias(it).lowercase()}
 TextButton(onClick={expandedBot=if(expandedBot==g.id)null else g.id},modifier=Modifier.fillMaxWidth()){
  Icon(Icons.Outlined.Forum,contentDescription=null,modifier=Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text((if(expandedBot==g.id)"Скрыть топики" else "Выбрать топики")+" ("+topics.size+")");Icon(if(expandedBot==g.id)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)
 }
 if(expandedBot==g.id){
  Text("Разреши группу и нужные темы. Ответы только внутри отмеченных тем.",fontSize=12.sp,color=AmenMuted)
  if(topics.isEmpty())Tile("Нет обнаруженных топиков","При активном поиске отправь /amen_connect@имя_бота из каждого нужного топика или вставь ссылку на сообщение. Bot API не предоставляет полный список.")
  topics.forEach{t->
   if(t.topicClosed)Tile(directory.topicAlias(t),"Топик закрыт или скрыт")
   else {
    ChatToggle(directory.topicAlias(t),"#"+t.topic+if(directory.enabled(g))" · отдельное разрешение" else " · группа отключена",directory.enabled(t),enabled=directory.enabled(g)){directory.set(t,it);revision++}
    if(directory.enabled(g)&&directory.enabled(t))ReplyModelPicker("Модель топика",directory.model(t),directory.replyModel(t.id,t.topic)){directory.setModel(t,it);revision++}
    TextButton(onClick={editingTopic=t;topicAlias=directory.topicAlias(t)}){Text("Название в приложении",fontSize=11.sp)}
   }
  }
 }
 }

 }
 if(groups.size>botLimit)Action("Показать ещё ("+(groups.size-botLimit)+")"){botLimit+=30}
 editingTopic?.let{t->AlertDialog(onDismissRequest={editingTopic=null},title={Text("Название топика")},text={OutlinedTextField(topicAlias,{topicAlias=it.take(128)},label={Text("Название в приложении")},singleLine=true)},confirmButton={TextButton(onClick={directory.setTopicAlias(t,topicAlias);editingTopic=null;revision++}){Text("Сохранить")}},dismissButton={TextButton(onClick={editingTopic=null}){Text("Отмена")}})}
 }
 }
 Action("+ Подключить чат или группу"){nav(if(botHub)"Telegram Business" else "Подключение Telegram")}
 LinkTile("Журнал действий","Полученные события"){nav("История")}
 }
 }
 "Личные чаты Telegram"->ScreenContent {
 LinkTile("Мои чаты через Web без API","Открыть группы, архив и топики в веб-сессии"){nav("Telegram Web без API")}
 if(webSelected){Tile("Выбран Telegram Web","Вход TDLib не требуется.");Action("Открыть личные чаты Web",!running){openWeb()}}else{
 val account by PersonalAccount.state.collectAsState()
 val lists by PersonalDirectory.state.collectAsState()
 var tab by rememberSaveable{mutableIntStateOf(2)}
 var permissionFilter by remember{mutableIntStateOf(0)}
 var query by remember{mutableStateOf("")}
 var expanded by remember{mutableStateOf<Long?>(null)}
 var showLimit by remember{mutableIntStateOf(30)}
 LaunchedEffect(tab,permissionFilter,query){showLimit=30;expanded=null}
 if(account.phase!="ready"||lists.owner<=0){
 Tile("TDLib не подключён","Это каталог TDLib. Если ты вошёл через Telegram Web, открой веб-список выше.")
 LinkTile("Авторизация","API ID / API Hash"){nav("Личный аккаунт")}
 }else{
 Text("Разрешения личного аккаунта · ID "+lists.owner,color=violet)
 Action("Обновить контакты и чаты"){PersonalAccount.refreshLists()}
 if(lists.note.isNotBlank())Text(lists.note)
 Text("Основной: "+(if(lists.mainDone)"готов" else "загрузка")+" · Архив: "+(if(lists.archiveDone)"готов" else "загрузка"),fontSize=12.sp,color=AmenMuted)
 Text("Открытые и закрытые группы доступны только при действующем членстве аккаунта.",fontSize=12.sp,color=AmenMuted)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){
 listOf("Контакты","Личные","Группы").forEachIndexed{i,label->AmenFilter(selected=tab==i,onClick={tab=i},label={Text(label)})}
 }
 AmenSearch(query){query=it}
 val basePeers=if(tab==0)lists.contacts else lists.chats.filter{it.kind==if(tab==1)"private" else "group"}
 fun allowed(p:PersonalPeer)=PersonalPermissions.enabled(s,lists.owner,p.kind,p.id)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Все ("+basePeers.size+")","Активные ("+basePeers.count{allowed(it)}+")","Выключены ("+basePeers.count{!allowed(it)}+")").forEachIndexed{i,label->AmenFilter(permissionFilter==i,onClick={permissionFilter=i},label={Text(label)})}}
 val peers=basePeers.filter{(permissionFilter==0||permissionFilter==1&&allowed(it)||permissionFilter==2&&!allowed(it))&&(it.label.contains(query,true)||it.id.toString().contains(query))}
 Text("Найдено: "+peers.size+" · новые разрешения выключены по умолчанию")
 if(peers.isEmpty())Tile("Нет результатов",if(!lists.mainDone||!lists.archiveDone)"Telegram ещё загружает список, в том числе закрытые группы." else "Обнови список или измени поиск.")
 peers.take(showLimit).forEach{p->
 if(p.kind=="group"&&p.forum==null)Tile(p.label,"Ожидание сведений о группе; разрешение пока недоступно")
 else{
 ChatToggle(p.label,(if(allowed(p))"Ответы: вкл." else "Ответы: выкл.")+(if(p.forum==true)" · форум" else ""),allowed(p),avatar=true,group=p.kind=="group",photoOwner=lists.owner,photoId=p.photoId){PersonalPermissions.set(s,lists.owner,p.kind,p.id,value=it);revision++}
 if(p.forum==true){
 TextButton(onClick={expanded=if(expanded==p.id)null else p.id;if(expanded==p.id)PersonalAccount.loadTopics(p.id,false)},modifier=Modifier.fillMaxWidth()){Icon(Icons.Outlined.Forum,contentDescription=null,modifier=Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text((if(expanded==p.id)"Скрыть топики" else "Выбрать топики")+" ("+lists.topics.count{it.chat==p.id}+")");Icon(if(expanded==p.id)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)}
 if(expanded==p.id){
 val topics=lists.topics.filter{it.chat==p.id}.sortedBy{it.label.lowercase()}
 Text("Разреши группу и конкретные топики. Другие темы не получают ответы.",fontSize=12.sp,color=AmenMuted)
 if(p.id in lists.loadingTopics){LinearProgressIndicator(Modifier.fillMaxWidth());Text("Загружаются темы форума…",fontSize=12.sp,color=AmenMuted)}
 else if(topics.isEmpty())Text("Темы пока не получены. Нажми обновить.")
 topics.forEach{t->if(t.closed||t.hidden)Tile(t.label,"Закрыт или скрыт") else ChatToggle(t.label,"#"+t.id+if(allowed(p))" · отдельное разрешение" else " · группа отключена",PersonalPermissions.enabled(s,lists.owner,"group",p.id,t.id),enabled=allowed(p)){PersonalPermissions.set(s,lists.owner,"group",p.id,t.id,it);revision++}}
 Action("Обновить топики",p.id !in lists.loadingTopics){PersonalAccount.loadTopics(p.id,true)}
 }
 }
 }
 }
 if(peers.size>showLimit)Action("Показать ещё ("+(peers.size-showLimit)+")"){showLimit+=30}
 Text("Для форума разреши группу и конкретный открытый топик. Автоответы начнутся только после включения личного режима и запуска службы.")
 }
 }
 }
 "Быстрые ответы"->ScreenContent {
 AmenSection("Быстрые ответы","Шаблоны и разрешения отправки")
 if(showBot||showTd){
  Field("Шаблон ответа",s,"template",minLines=3)
  Flag("Автоматическая отправка","Только в разрешённых чатах и по настроенным правилам",s,"auto_send")
 }
 if(showWeb)Tile("Telegram Web","Обычные сообщения после согласия, выбранные правила групп и локальная модель.")
 LinkTile("Правила ответов","Условия и разрешения"){nav("Правила ответов")}
 LinkTile("Манера общения",TonePolicy.selected(s).label){nav("Манера общения")}
 }
 "Правила ответов"->ScreenContent {
 if(webSelected){
 AmenSection("Правила Telegram Web","Отдельный режим")
 Tile("Разрешённые чаты","Выбери чаты и запусти службу с главного экрана. Ответы только в выбранных чатах.")
 Tile("Обычные сообщения","Одно приглашение для выбранного ИИ (локального или облачного). Собеседник пишет «Да», затем общается обычным текстом. «Отключить ответы ИИ» — отзыв.")
 Flag("Диалог в группах","Автоответы по правилам выбранных тем",s,"web_group_dialog")
 Flag("Автоматическое приглашение к общению","После запуска в группе; в личке — при входящем сообщении. Ответ «Да» без команд.",s,"web_auto_invite",true)
 Flag("Повторять приглашение раз в час","Только в разрешённых группах и топиках. Без повторов в личке.",s,"web_repeat_invite",true)
 Flag("Помощь SCM Bot","В разрешённых группах: публичная справка без отправки текста в облако",s,"web_scm_help",true)
 Tile("Согласие","«Да» после недавнего приглашения или прямой ответ на него принимаются в личке и выбранном топике. Ответ на чужое сообщение не считается согласием. Согласие действует в текущем сеансе.")
 Flag("При упоминании","Обращение по @username",s,"web_address_mention",true)
 Field("Мой @username",s,"web_address_username")
 Flag("При обращении по имени","Все варианты имени в любом месте сообщения",s,"web_address_name_enabled",true)
 Field("Имена через запятую",s,"web_address_name","Иван Амен, Иван, Ваня, Вань, Ванёк")
 Flag("При ответе на моё сообщение","Ответ собеседника на твоё сообщение в выбранном топике после согласия",s,"web_address_reply",true)
 Flag("Приветствия и пожелания","Привет, добрый вечер, спокойной ночи, спасибо",s,"web_address_greeting")
 Flag("Дружелюбные эмодзи","Улыбки и пожелания в обычном разговоре",s,"reply_social_emoji",true)
 Flag("Общие вопросы в группе","Вопросы участников с согласием; не все сообщения подряд",s,"web_address_question")
 Flag("Поддерживать беседу","Обычные сообщения участников, давших согласие",s,"web_address_conversation",true)
 Flag("Актуальная погода","Open-Meteo: только координаты выбранного города; бесплатный API для личного некоммерческого использования",s,"web_weather",false)
 Tile("Подпись сообщения","AI: обычный ответ без повторного представления.")
 LinkTile("Выбранные чаты и топики","Разрешения и модели"){nav("Чаты")}
 LinkTile("Локальная модель","Выбор модели на устройстве"){nav("Модели")}
 LinkTile("Манера общения",TonePolicy.selected(s).label){nav("Манера общения")}
 LinkTile("Режим активности","Расписание и пауза"){nav("Режим активности")}
 Action("Открыть Web",!running){openWeb()}
 }else{
 Text("Условия обращения · личный аккаунт",color=AmenMuted,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
 Flag("Автоответ при обращении","Короткое уведомление от Amen AI",s,"personal_address")
 Flag("При упоминании (@username)","Проверка Telegram-упоминания именно твоего аккаунта",s,"address_MENTION")
 Flag("При ответе на моё сообщение","Только подтверждённые исходящие сообщения текущей сессии",s,"address_REPLY")
 Flag("При обращении по имени","Имя в начале сообщения, с запятой или другим разделителем",s,"address_NAME")
 Flag("На вопросы, адресованные мне","Вопросительный знак и подтверждённое обращение",s,"address_QUESTION")
 LinkTile("В выбранных группах","Работать только в указанных чатах"){nav(if(webSelected)"Чаты" else if(SenderPolicy.mode(s)==SenderMode.PERSONAL)"Личные чаты Telegram" else "Чаты")}
 LinkTile("Режим активности",if(!ActivityGate.allowed(s))"Отправка приостановлена" else if(running)"Служба работает" else "Служба остановлена"){nav("Режим активности")}
 LinkTile("Стиль общения",TonePolicy.selected(s).label){nav("Манера общения")}
 Flag("Автоматическая отправка","Включает отправку по разрешённым правилам",s,"auto_send")
 var advancedRules by rememberSaveable{mutableStateOf(false)}
 TextButton(onClick={advancedRules=!advancedRules},modifier=Modifier.fillMaxWidth()){Text(if(advancedRules)"Скрыть дополнительные правила" else "Дополнительные правила");Icon(if(advancedRules)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)}
 if(advancedRules)ScreenContent {
 Flag("Личный аккаунт (TDLib)","Экспериментальный транспорт; останови службу перед переключением",s,"personal_transport",enabled=!running)
 Flag("Приветствия от моего аккаунта","Только выбранные чаты и топики, с пометкой «Amen AI · Автоответчик»",s,"personal_greetings",true)
 Flag("Локальный ИИ от моего аккаунта","Только явный запрос собеседника",s,"personal_local_ai")
 LinkTile("Контекстная память","Сеансы, разрешения и очистка"){nav("Контекстная память")}
 Text("Личный режим работает отдельно от Business. На обращение отправляется короткое уведомление с маркировкой Amen AI. Для содержательного ответа ИИ нужна явная команда собеседника. Старые сообщения не обрабатываются.")
 Flag("Личные сообщения","Разрешённые чаты Telegram Business",s,"private_enabled")
 Flag("Приветствия в личке","Быстрый ответ на отдельное приветствие",s,"private_greetings")
 LinkTile("От чьего имени отвечать","Обычный бот отключён для личного режима"){nav("Отправитель")}
 if(SenderPolicy.permitsBotGroup(SenderPolicy.mode(s))){Flag("Приветствия в группах","От имени обычного бота, только разрешённые группы и топики",s,"group_greetings");Flag("Локальный ИИ в группах","В выбранных топиках по команде /amen_ai_local вопрос",s,"group_local_ai")}
 Flag("Локальный ИИ в Business","Обычные сообщения после согласия",s,"local_ai_reply")
 Field("Подпись личного автоответчика",s,"personal_ai_name","Иван Амен AI")
 Flag("Уведомлять о голосовых","Без расшифровки; уведомление на телефоне",s,"voice_notifications",true)
 Text("Команда /amen_ai объясняет условия. /amen_ai_local вопрос — запрос на обработку одного сообщения на телефоне. ИИ не получает личную базу знаний и не отправляет переписку в облако. Для работы выбери локальную модель.")
 Field("Общедоступная справка для автоответов",s,"public_facts",minLines=3)
 LinkTile("Манера общения","Адаптивный тон, конфликтные и серьёзные ситуации"){nav("Манера общения")}
 Tile("Защита от повторов","Групповые приветствия — не чаще одного в минуту на топик, уведомление об обращении — раз в 2 минуты. В личке: шаблон 2 минуты, локальный ИИ 5 секунд. После ручного ответа — пауза 10 минут.")
 Field("Шаблон ответа",s,"template",minLines=3)
 val directoryState by PersonalDirectory.state.collectAsState()
 if(directoryState.owner>0)Field("Имя и прозвища (через запятую)",s,"aliases_"+directoryState.owner) else Tile("Имя и прозвища","Подключи личный аккаунт, чтобы настроить обращения отдельно для него.")
 Tile("Топики","Разрешение конкретного топика обязательно для форума.")
 }
 }
 }
 "Режим активности"->ScreenContent {
 AmenSection("Режим активности","Расписание и временная пауза")
 val now=System.currentTimeMillis()
 val until=ActivityGate.pauseUntil(s)
 val gateOpen=ActivityGate.allowed(s,now)
 AmenStatus(gateOpen,"Отправка разрешена","Отправка приостановлена")
 Tile("Служба",if(running)"Работает в фоне" else "Остановлена. Расписание не запускает службу автоматически.")
 if(until>now)Tile("Пауза до",DateFormat.getDateTimeInstance().format(Date(until)))
 FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
 listOf(15,30,60,120).forEach{m->OutlinedButton(onClick={runCatching{ActivityGate.pause(s,m)}.onSuccess{revision++;status="Пауза на "+m+" мин."}.onFailure{status="Ошибка сохранения"}}){Text(if(m<60)m.toString()+" мин" else (m/60).toString()+" ч")}}
 }
 Action("Снять временную паузу",until>now){runCatching{ActivityGate.resume(s)}.onSuccess{revision++;status="Пауза снята; расписание продолжает действовать"}.onFailure{status="Ошибка сохранения"}}
 var scheduled by remember{mutableStateOf(s.flag("activity_schedule"))}
 var from by rememberSaveable{mutableStateOf(s.get("activity_from","09:00"))}
 var to by rememberSaveable{mutableStateOf(s.get("activity_to","23:00"))}
 ChatToggle("Работать по расписанию","Одинаковые часы каждый день",scheduled){scheduled=it}
 OutlinedTextField(from,{from=it.take(5)},label={Text("Начало (ЧЧ:ММ)")},singleLine=true,modifier=Modifier.fillMaxWidth(),isError=ActivityWindow.parse(from)==null)
 OutlinedTextField(to,{to=it.take(5)},label={Text("Окончание (ЧЧ:ММ)")},singleLine=true,modifier=Modifier.fillMaxWidth(),isError=ActivityWindow.parse(to)==null)
 val valid=ActivityWindow.parse(from)!=null&&ActivityWindow.parse(to)!=null&&from!=to
 Action("Сохранить расписание",valid||!scheduled){
 runCatching{
 s.saveSchedule(scheduled,from.takeIf{valid},to.takeIf{valid});revision++
 }.onSuccess{status="Расписание сохранено"}.onFailure{status="Ошибка сохранения"}
 }
 Text("Местное время телефона. Интервал 22:00–07:00 проходит через полночь. Одинаковое начало и окончание запрещено. Вне интервала сообщения не отправляются, пропущенные события не переотправляются.",color=AmenMuted,fontSize=12.sp)
 if(botHub)LinkTile("Управление ботом","Общие переключатели"){nav("Бот")}else LinkTile("Правила ответов","Общий переключатель и отдельные триггеры"){nav("Правила ответов")}
 }
 "Обучение"->ScreenContent {
 Flag("Самообучение","Подбор подтверждённых знаний и примеров",s,"learning",true)
 Flag("Изучать мои исправления","Использовать одобренные примеры ответов",s,"learn_examples",true)
 LinkTile("Запоминать предпочтения","Личные предпочтения и стиль"){knowledgeFolder=KnowledgeFolder.PREFERENCES.name;nav("Папка знаний")}
 LinkTile("Адаптация по группам","Разрешения и общая манера общения"){nav("Личные чаты Telegram")}
 Tile("Спрашивать при сомнении","Уточнение неизвестных фактов включено в инструкции ИИ.")
 val examples=remember(revision){runCatching{LearningStore(s).examples()}.getOrDefault(emptyList())}
 AmenLearningProgress(examples.count{it.enabled},examples.size,KnowledgeFolders.count(s))
 Action("Посмотреть, что я уже знаю"){nav("База знаний")}
 var learningDetails by rememberSaveable{mutableStateOf(false)}
 TextButton(onClick={learningDetails=!learningDetails},modifier=Modifier.fillMaxWidth()){Text(if(learningDetails)"Скрыть настройки обучения" else "Настройки и примеры обучения");Icon(if(learningDetails)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)}
 if(learningDetails)ScreenContent {
 Flag("Публичные примеры для автоответов","Только отдельно разрешённые примеры, только локальный ИИ",s,"public_examples")
 Flag("Передавать память облачному ИИ","По умолчанию выключено; при включении знания, стиль и примеры идут провайдеру в ручных черновиках",s,"cloud_learning")
 Field("Мой стиль общения",s,"style","Дружелюбный",3)
 LinkTile("Манера общения","Настройка тона и границ"){nav("Манера общения")}
 var feedback by remember{mutableStateOf("")}
 OutlinedTextField(feedback,{feedback=it},label={Text("Исправление / новое правило")},modifier=Modifier.fillMaxWidth(),minLines=3)
 Action("Сохранить в память",feedback.isNotBlank()&&feedback.length<=4000){runCatching{KnowledgeFolders.append(s,KnowledgeFolder.GENERAL,feedback)}.onSuccess{feedback="";revision++}.onFailure{status=it.message?:"Ошибка сохранения"}}
 LinkTile("История обучения","Журнал изменений"){nav("История")}
 LinkTile("Примеры ответов","Обучение на твоих примерах"){nav("Примеры ответов")}
 LinkTile("Черновики ответов","Сгенерировать и исправить"){nav("Черновики")}
 Text("Адаптация через память и инструкции, без переобучения весов модели.")
 }
 }
 "Производительность"->ScreenContent {
 var profile by remember{mutableStateOf(PerformanceSettings.mode(s))}
 var measured by remember{mutableStateOf("")}
 AmenSection("Производительность","Автоматическая экономия памяти и батареи")
 Flag("Автоматическая оптимизация","Короткое удержание модели, снижение нагрузки при выключенном экране, нехватке ОЗУ и нагреве.",s,"performance_auto",true)
 Text("Профиль локального движка",fontWeight=FontWeight.Bold)
 PerformanceMode.entries.filter{it!=PerformanceMode.CONTINUOUS||RootRuntime.enabled(s)}.forEach{m->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){RadioButton(profile==m,onClick={profile=m;s.put("performance_mode",m.name);revision++},enabled=!busy);Text(m.label)}}
 val plan=PerformanceSettings.plan(applicationContext,s)
 Tile("Текущая конфигурация","Удержание "+plan.keepSeconds+" сек · GGUF: "+plan.threads+" потока, до "+plan.outputTokens+" токенов")
 Tile("Модель в памяти",if(LocalEngine.isResident())"Загружена" else "Не загружена")
 Tile("Защита ресурсов","При нехватке памяти, сильном перегреве или уходе приложения в фон без активной службы модель выгружается после завершения текущего вычисления.")
 Action("Освободить ОЗУ",!busy&&!running&&!webRunning){work{LocalEngine.release();"Модель выгружена из памяти"}}
 Text("При энергосбережении или умеренном перегреве применяется экономичный профиль. При сильном перегреве или системном lowMemory генерация блокируется. Число потоков и лимит ответа относятся только к GGUF; MediaPipe управляет вычислениями самостоятельно.")
 Action("Измерить холодный и повторный запрос",!busy&&ModelPolicy.provider(s)=="Локальная модель"&&s.get("model_Локальная модель").isNotBlank()&&!running&&!webRunning){
 val f=File(filesDir,"models/"+File(s.get("model_Локальная модель")).name)
 work{
 LocalEngine.release()
 val monitor=ResourceMonitor(applicationContext)
 val before=monitor.sample()
 val prompt="Ответь одним коротким предложением: доброе утро."
 try{
  val t1=android.os.SystemClock.elapsedRealtime()
  LocalEngine.generate(applicationContext,f,prompt,true)
  val cold=android.os.SystemClock.elapsedRealtime()-t1
  val first=monitor.sample()
  val retained=LocalEngine.isResident()
  val t2=android.os.SystemClock.elapsedRealtime()
  LocalEngine.generate(applicationContext,f,prompt,true)
  val warm=android.os.SystemClock.elapsedRealtime()-t2
  val after=monitor.sample()
  val result="Первый запрос: "+formatNumber(cold/1000.0)+" с; "+(if(retained)"повторный с моделью в памяти" else "повторный после выгрузки")+": "+formatNumber(warm/1000.0)+" с. PSS до: "+formatMb(before.pssKb*1024)+"; после: "+formatMb(first.pssKb*1024)+" / "+formatMb(after.pssKb*1024)+". Это снимки, не пик."
  s.put("last_local_benchmark",result)
  result
 }finally{LocalEngine.release()}
 }
 }
 if(s.get("last_local_benchmark").isNotBlank())Tile("Последний замер",s.get("last_local_benchmark"))
 Text("Замер выполняется только при остановленных службах. Время включает генерацию; PSS не учитывает отдельный процесс WebView. Это не гарантия задержки в Telegram.")
 LinkTile("Ресурсы устройства","Фактические показатели"){nav("Ресурсы")}
 }
 "Ресурсы"->ScreenContent {
 val monitor=remember{ResourceMonitor(applicationContext)}
 var stats by remember{mutableStateOf<ResourceSnapshot?>(null)}
 var resourceError by remember{mutableStateOf(false)}
 LaunchedEffect(screenVisible){
 while(screenVisible){
 try{stats=withContext(Dispatchers.IO){val v=monitor.sample();if(s.flag("resource_history",false)&&!AssistantService.running&&!WebBackgroundService.running)MetricsDb.get(applicationContext).sample(v);v};resourceError=false}
 catch(e:CancellationException){throw e}catch(e:Exception){resourceError=true}
 delay(5000)
 }
 }
 Text("Замер каждые 5 секунд, только пока открыт экран ресурсов.",color=violet)
 LinkTile("Производительность","Настройка профиля и замер задержки"){nav("Производительность")}
 Flag("История за 24 часа","Сохранять показатели раз в минуту при работающей службе или открытом экране",s,"resource_history")
 LinkTile("История нагрузки","Среднее, максимум, график"){nav("История нагрузки")}
 if(resourceError)Text("Не удалось прочитать показатели устройства")
 stats?.let{v->
 Tile("ОЗУ процесса Amen (PSS)",formatMb(v.pssKb*1024L)+" · без отдельного процесса WebView")
 Tile("Java / Kotlin heap",formatMb(v.heapBytes)+" / "+formatMb(v.heapMaxBytes))
 Tile("ОЗУ устройства",formatMb(v.availableRam)+" свободно из "+formatMb(v.totalRam))
 Tile("CPU приложения",v.cpuOneCorePercent?.let{formatNumber(it)+"% от одного ядра · "+formatNumber(v.cpuAllCoresPercent?:0.0)+"% от "+v.cores+" доступных ядер"}?:"Идёт измерение")
 Tile("Хранилище моделей",formatMb(v.modelBytes)+" · свободно "+formatMb(v.freeBytes))
 Tile("Батарея устройства",(v.batteryPercent?.let{"$it%"}?:"Нет данных")+" · "+(v.batteryTempC?.let{formatNumber(it)+" °C"}?:"Температура недоступна"))
 Tile("Ток батареи",v.currentMa?.let{formatNumber(it)+" мА (знак по Android API)"}?:"Нет данных")
 Tile("Мощность разряда устройства",v.dischargeW?.let{formatNumber(it)+" Вт (оценка по току и напряжению)"}?:"Нет данных / зарядка")
 Tile("Тепловое состояние",when(v.thermalStatus){0->"Норма";1->"Лёгкая нагрузка";2->"Умеренная";3->"Сильная";4->"Критическая";5->"Аварийная";6->"Отключение";else->"Нет данных"})
 Tile("Фоновый режим",if(v.serviceRunning)"Служба запущена" else "Служба остановлена")
 Tile("Энергосбережение", "Система: "+(if(v.batterySaver)"включено" else "выключено")+" · исключение оптимизации: "+(if(v.ignoringOptimizations)"да" else "нет"))
 }
 Text("Мощность и ток относятся ко всему телефону, а не только к Amen. Android не предоставляет обычному приложению точное измерение собственных ватт или температуры CPU.")
 Action("Открыть настройки батареи приложения"){startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))}
 }
 "Статистика ИИ"->ScreenContent {
 var days by remember{mutableIntStateOf(1)}
 var total by remember{mutableStateOf<UsageTotals?>(null)}
 var rows by remember{mutableStateOf(emptyList<UsageRow>())}
 var refresh by remember{mutableIntStateOf(0)}
 var clear by remember{mutableStateOf(false)}
 LaunchedEffect(days,refresh){val from=System.currentTimeMillis()-days*86400000L
 val data=withContext(Dispatchers.IO){val db=MetricsDb.get(applicationContext);db.totals(from) to db.recent(from)}
 total=data.first;rows=data.second}
 Flag("Собирать статистику ИИ","Только метаданные запросов, без текста и ключей",s,"usage_metrics",true)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 listOf(1,7,30).forEach{d->AmenFilter(selected=days==d,onClick={days=d},label={Text("$d дн.")})}
 }
 total?.let{v->
 Tile("Запросы",v.calls.toString()+" · ошибок "+v.errors)
 Tile("Входящие / исходящие токены",v.input.toString()+" / "+v.output+" · полные данные у "+v.measuredCalls+" запросов")
 Tile("Средняя задержка",v.avgMs?.let{formatNumber(it/1000)+" с"}?:"Нет данных")
 Tile("Средняя скорость по полному запросу",if(v.rateMs>0)formatNumber(v.rateTokens*1000.0/v.rateMs)+" ток/с" else "Нет данных")
 Tile("Оценка стоимости",if(v.pricedCalls>0)formatUsd(v.estimatedUsd)+" · с тарифом "+v.pricedCalls+" из "+v.onlineSuccess+" успешных онлайн-запросов" else "Нет данных о стоимости")
 }
 Text("Расход токенов берётся из ответа провайдера. Скорость включает сеть и ожидание; это не чистая скорость декодирования. Локальные модели пока не сообщают число токенов. Стоимость — приблизительная, не счёт провайдера.")
 LinkTile("Тарифы моделей","Указать цену за миллион токенов"){nav("Модели")}
 Action("Обновить"){refresh++}
 rows.forEach{v->Tile(v.provider+" · "+v.model,DateFormat.getDateTimeInstance().format(Date(v.time))+" · "+(if(v.success)"Успех" else "Ошибка")+" · "+formatNumber(v.ms/1000.0)+" с · "+(v.input?.toString()?:"?")+"/"+(v.output?.toString()?:"?")+" ток. · "+(v.usd?.let{formatUsd(it)}?:"Цена неизвестна"))}
 TextButton(onClick={clear=true}){Text("Очистить статистику")}
 if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Удалить статистику запросов?")},confirmButton={TextButton(onClick={clear=false;scope.launch{withContext(Dispatchers.IO){MetricsDb.get(applicationContext).clearUsage()};refresh++}}){Text("Удалить")}},dismissButton={TextButton(onClick={clear=false}){Text("Отмена")}})
 }
 "История нагрузки"->ScreenContent {
 var points by remember{mutableStateOf(emptyList<ResourcePoint>())}
 var refresh by remember{mutableIntStateOf(0)}
 var clear by remember{mutableStateOf(false)}
 LaunchedEffect(refresh){points=withContext(Dispatchers.IO){MetricsDb.get(applicationContext).history()}}
 Text("Последние 24 часа · "+points.size+" измерений. Пропуски не заполняются.")
 if(points.isEmpty())Tile("Нет измерений","Включи историю в разделе «Ресурсы». Данные появляются при работающей службе или открытом экране ресурсов.")
 else{
 val ram=points.map{it.pssKb*1024L}
 val cpu=points.mapNotNull{it.cpu}
 val watts=points.mapNotNull{it.watts}
 Tile("ОЗУ приложения", "Среднее "+formatMb(ram.average().toLong())+" · максимум "+formatMb(ram.maxOrNull()?:0L))
 Tile("CPU приложения",if(cpu.isNotEmpty())"Среднее "+formatNumber(cpu.average())+"% · максимум "+formatNumber(cpu.maxOrNull()?:0.0)+"%" else "Нет данных")
 Tile("Мощность разряда телефона",if(watts.isNotEmpty())"Среднее "+formatNumber(watts.average())+" Вт · максимум "+formatNumber(watts.maxOrNull()?:0.0)+" Вт" else "Нет данных")
 Text("ОЗУ (PSS), последние 24 часа",fontWeight=FontWeight.Bold)
 val series=points.toList()
 val start=System.currentTimeMillis()-86400000L
 val peak=series.maxOf{it.pssKb}.coerceAtLeast(1L).toFloat()
 Canvas(Modifier.fillMaxWidth().height(150.dp).background(panel,RoundedCornerShape(12.dp)).padding(8.dp)){
 val bottom=size.height
 series.forEach{v->
 val x=((v.time-start)/86400000.0).coerceIn(0.0,1.0).toFloat()*size.width
 val y=bottom-v.pssKb/peak*bottom
 drawLine(cyan,androidx.compose.ui.geometry.Offset(x,bottom),androidx.compose.ui.geometry.Offset(x,y),strokeWidth=2.dp.toPx())
 }
 }
 Text("Слева — 24 часа назад, справа — сейчас; отдельные столбцы — замеры.")
 points.takeLast(12).asReversed().forEach{v->Tile(DateFormat.getDateTimeInstance().format(Date(v.time)),formatMb(v.pssKb*1024L)+" · CPU "+(v.cpu?.let{formatNumber(it)+"%"}?:"—")+" · батарея "+(v.battery?.let{"$it%"}?:"—"))}
 }
 Action("Обновить"){refresh++}
 TextButton(onClick={clear=true}){Text("Очистить историю")}
 if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Удалить историю нагрузки?")},confirmButton={TextButton(onClick={clear=false;scope.launch{withContext(Dispatchers.IO){MetricsDb.get(applicationContext).clearResources()};refresh++}}){Text("Удалить")}},dismissButton={TextButton(onClick={clear=false}){Text("Отмена")}})
 }
 "Манера общения"->ScreenContent {
 var tone by remember{mutableStateOf(TonePolicy.selected(s))}
 Text("Основной стиль",fontWeight=FontWeight.Bold)
 ReplyTone.entries.forEach{item->
 Row(Modifier.fillMaxWidth().clickable{tone=item;s.put("reply_tone",item.name)}.padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
 RadioButton(tone==item,onClick={tone=item;s.put("reply_tone",item.name)})
 Column{Text(item.label,fontWeight=FontWeight.SemiBold);Text(item.instruction,fontSize=12.sp,color=Color(0xFFAAB9D7))}
 }
 }
 Flag("Быстрая реакция на прямую грубость","Без ответного мата, оскорблений и унижений",s,"firm_boundaries",true)
 Tile("Серьёзные ситуации","Финансы, жалобы, безопасность и другие важные вопросы — без шуток; уточнение фактов.")
 Tile("Экстренные ситуации","Нейтральное обращение к экстренной помощи. Никаких обещаний вызвать её автоматически.")
 Text("Проверка поведения",fontWeight=FontWeight.Bold)
 var sample by remember{mutableStateOf("")}
 OutlinedTextField(sample,{sample=it},label={Text("Введи пример сообщения")},modifier=Modifier.fillMaxWidth(),minLines=3)
 if(sample.isNotBlank()){
 val situation=TonePolicy.classify(sample)
 Tile("Предварительная категория",when(situation){Situation.NORMAL->"Обычное общение";Situation.RUDE->"Прямая грубость";Situation.SERIOUS->"Серьёзный вопрос";Situation.URGENT->"Возможная экстренная ситуация"})
 Tile("Правила ответа",TonePolicy.instruction(tone,sample))
 TonePolicy.fastReply(sample,s.flag("firm_boundaries",true))?.let{Tile("Быстрый ответ (без запуска модели)",it)}
 }
 LinkTile("Черновики","Проверить реальную генерацию выбранной модели"){nav("Черновики")}
 Text("Распознавание по ключевым фразам не гарантирует понимание иронии или сложного контекста. Примеры на этом экране не отправляются в Telegram.")
 }
 "Контекстная память"->ScreenContent {
 val lists by PersonalDirectory.state.collectAsState()
 var on by remember{mutableStateOf(s.flag("personal_context",false))}
 var confirm by remember{mutableStateOf(false)}
 ChatToggle("Контекстная память","По явной команде собеседника, только в ОЗУ",on){on=it;s.setFlag("personal_context",it);if(!it)PersonalMemory.sessions.clear();revision++}
 Text("Собеседник: /amen_ai_context вопрос. Разовый запрос /amen_ai_local не использует и не пополняет память. /amen_ai_forget удаляет собственный контекст в текущем чате и топике.")
 Text("До 4 пар вопрос/ответ, 30 минут после последней записи, не более 100 сеансов. Последние 2 пары ограничиваются по длине перед передачей локальной модели. Никакого облачного ИИ или обучения на переписке.")
 val sessions=remember(revision,lists.owner){PersonalMemory.sessions.info(lists.owner)}
 Tile("Активные сеансы",sessions.size.toString())
 sessions.forEach{session->
 val key=session.key
 val chat=lists.chats.find{it.id==key.chat}?.label?:key.chat.toString()
 val person=lists.contacts.find{it.id==key.user}?.label?:key.user.toString()
 Tile(chat+" · "+person,"Топик "+key.topic+" · "+session.turns+" пар · ещё примерно "+session.remainingMinutes+" мин")
 TextButton(onClick={PersonalMemory.sessions.forget(key);revision++}){Text("Очистить этот сеанс")}
 }
 Action("Очистить всю контекстную память"){confirm=true}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Очистить все сеансы?")},text={Text("Удаляются только временные данные помощника, не сообщения Telegram.")},confirmButton={TextButton(onClick={PersonalMemory.sessions.clear();confirm=false;revision++}){Text("Очистить")}},dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}})
 Text("При остановке службы, отключении аккаунта или завершении процесса контекст сбрасывается.")
 }
 "Черновики"->ScreenContent {
 var question by remember{mutableStateOf("")}
 var answer by remember{mutableStateOf("")}
 Text("Используй собственный текст или данные, на обработку которых есть согласие. Черновики не отправляются в Telegram автоматически.")
 OutlinedTextField(question,{question=it},label={Text("Ситуация / вопрос")},modifier=Modifier.fillMaxWidth(),minLines=3)
 Text("Модель: "+ModelPolicy.provider(s)+" · "+s.get("model_"+ModelPolicy.provider(s)))
 Action("Сформировать черновик",!busy&&question.isNotBlank()){
 val q=question;scope.launch{
 workBusy=true;status=""
 try{answer=withContext(Dispatchers.IO){Api.draft(this@MainActivity,s,q)}}
 catch(e:CancellationException){throw e}catch(e:Exception){status="Не удалось сформировать ответ. Проверь модель и ключ."}
 finally{workBusy=false}
 }
 }
 OutlinedTextField(answer,{answer=it},label={Text("Ответ — можно исправить")},modifier=Modifier.fillMaxWidth(),minLines=4)
 Action("Скопировать ответ",!busy&&answer.isNotBlank()){
 val cb=getSystemService(android.content.ClipboardManager::class.java);cb.setPrimaryClip(android.content.ClipData.newPlainText("Amen",answer));status="Ответ скопирован"
 }
 Action("Поделиться черновиком",!busy&&answer.isNotBlank()){
 val send=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,LocalReplyProtocol.disclose(answer))}
 runCatching{startActivity(Intent.createChooser(send,"Выбери Telegram и нужный чат"))}.onFailure{status="Не удалось открыть меню отправки"}
 }
 Text("Выбирай получателя и подтверждай отправку самостоятельно. Доступ к переписке не предоставляется.",fontSize=12.sp,color=AmenMuted)
 Action("Запомнить исправленный пример",!busy&&question.isNotBlank()&&answer.isNotBlank()){
 val q=question;val a=answer;work{LearningStore(s).add(q,a);s.log("Владелец сохранил пример ответа");"Пример сохранён"}
 }
 }
 "Примеры ответов"->ScreenContent {
 var situation by remember{mutableStateOf("")}
 var correct by remember{mutableStateOf("")}
 var removeId by remember{mutableStateOf<String?>(null)}
 val items=remember(revision){runCatching{LearningStore(s).examples()}.getOrDefault(emptyList())}
 Text("Только собственные примеры. Для автоответов отдельно разреши публичное использование. Онлайн-черновики получают память только при включённой настройке.")
 var search by remember{mutableStateOf("")}
 var preview by remember{mutableStateOf("")}
 var edit by remember{mutableStateOf<Example?>(null)}
 OutlinedTextField(situation,{situation=it},label={Text("Ситуация")},modifier=Modifier.fillMaxWidth(),minLines=2)
 OutlinedTextField(correct,{correct=it},label={Text("Правильный ответ")},modifier=Modifier.fillMaxWidth(),minLines=3)
 Action("Добавить пример",!busy&&situation.isNotBlank()&&correct.isNotBlank()){
 val q=situation;val a=correct;work{LearningStore(s).add(q,a);s.log("Владелец добавил пример");"Пример сохранён"}
 }
 Text("Сохранено: "+items.size+" · активных "+items.count{it.enabled})
 OutlinedTextField(preview,{preview=it},label={Text("Проверить подбор по ситуации")},modifier=Modifier.fillMaxWidth())
 if(preview.isNotBlank()){val chosen=ExampleSearch.select(preview,items);Text("Подобрано: "+chosen.size);chosen.forEach{Tile(it.prompt,it.answer)}}
 OutlinedTextField(search,{search=it},label={Text("Поиск примеров")},modifier=Modifier.fillMaxWidth(),singleLine=true)
 items.filter{it.prompt.contains(search,true)||it.answer.contains(search,true)}.forEach{e->
 Tile(e.prompt,e.answer+"\n"+e.category.label+" · приоритет "+e.priority+if(e.publicUse)" · публичный" else " · личный")
 ChatToggle("Использовать пример","Можно временно отключить",e.enabled){v->work{LearningStore(s).update(e.copy(enabled=v));"Настройка сохранена"}}
 FlowRow{TextButton(onClick={edit=e},enabled=!busy){Text("Редактировать")};TextButton(onClick={removeId=e.id},enabled=!busy){Text("Удалить")}}
 }
 edit?.let{original->
 var item by remember(original.id){mutableStateOf(original)}
 AlertDialog(onDismissRequest={edit=null},title={Text("Настроить пример")},text={Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
 OutlinedTextField(item.prompt,{item=item.copy(prompt=it,publicUse=false)},label={Text("Ситуация")})
 OutlinedTextField(item.answer,{item=item.copy(answer=it,publicUse=false)},label={Text("Ответ")})
 Text("Категория");ExampleCategory.entries.forEach{cat->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(item.category==cat,onClick={item=item.copy(category=cat)});Text(cat.label)}}
 Text("Приоритет: "+item.priority);Slider(item.priority.toFloat(),{item=item.copy(priority=it.toInt())},valueRange=0f..2f,steps=1)
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(item.publicUse,{item=item.copy(publicUse=it)});Text("Разрешаю использовать в публичных автоответах; текст не содержит личных сведений")}
 }},confirmButton={TextButton(enabled=item.prompt.isNotBlank()&&item.answer.isNotBlank(),onClick={val saved=item;edit=null;work{LearningStore(s).update(saved);s.log("Владелец обновил пример");"Пример обновлён"}}){Text("Сохранить")}},dismissButton={TextButton(onClick={edit=null}){Text("Отмена")}})
 }
 removeId?.let{id->AlertDialog(onDismissRequest={removeId=null},title={Text("Удалить пример?")},confirmButton={TextButton(onClick={removeId=null;work{LearningStore(s).remove(id);"Пример удалён"}}){Text("Удалить")}},dismissButton={TextButton(onClick={removeId=null}){Text("Отмена")}})}
 }
 "База знаний"->ScreenContent {
 var tab by rememberSaveable{mutableIntStateOf(0)}
 var add by remember{mutableStateOf(false)}
 var folder by remember{mutableStateOf(KnowledgeFolder.GENERAL)}
 var body by remember{mutableStateOf("")}
 var confirmImport by remember{mutableStateOf(false)}
 FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Мои знания","Документы","Правила").forEachIndexed{i,t->AmenFilter(tab==i,onClick={tab=i},label={Text(t)})}}
 if(tab==0){
 KnowledgeFolder.entries.forEach{f->AmenFolderRow(f,KnowledgeFolders.count(s,f)){knowledgeFolder=f.name;nav("Папка знаний")}}
 Action("+ Добавить знания"){add=true}
 }else if(tab==1){
 Tile("Документы","Поддерживается импорт и экспорт TXT общей папки. PDF и DOCX пока не разбираются автоматически.")
 Action("Экспортировать общую папку (TXT)"){exportMemory.launch("amen-knowledge.txt")}
 Action("Импортировать TXT в общую папку"){confirmImport=true}
 }else{
 LinkTile("Правила ответов","Условия автоматизации"){nav("Правила ответов")}
 LinkTile("Стиль общения","Тон и границы"){nav("Манера общения")}
 LinkTile("Примеры ответов","Подтверждённые примеры"){nav("Примеры ответов")}
 }
 if(add)AlertDialog(onDismissRequest={add=false},title={Text("Добавить знания")},text={Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
 KnowledgeFolder.entries.forEach{f->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(folder==f,onClick={folder=f});Text(f.label)}}
 OutlinedTextField(body,{body=it},label={Text("Подтверждённая информация")},minLines=3)
 }},confirmButton={TextButton(enabled=body.isNotBlank()&&body.length<=4000,onClick={runCatching{KnowledgeFolders.append(s,folder,body)}.onSuccess{body="";add=false;revision++}.onFailure{status=it.message?:"Ошибка сохранения"}}){Text("Сохранить")}},dismissButton={TextButton(onClick={add=false}){Text("Отмена")}})
 if(confirmImport)AlertDialog(onDismissRequest={confirmImport=false},title={Text("Заменить общую папку?")},text={Text("Другие папки не изменятся. Ключи и токены не импортируются.")},confirmButton={TextButton(onClick={confirmImport=false;importMemory.launch(arrayOf("text/plain"))}){Text("Заменить")}},dismissButton={TextButton(onClick={confirmImport=false}){Text("Отмена")}})
 }
 "Папка знаний"->ScreenContent {
 val folder=runCatching{KnowledgeFolder.valueOf(knowledgeFolder)}.getOrDefault(KnowledgeFolder.GENERAL)
 var body by remember(folder){mutableStateOf(s.get(folder.key))}
 AmenSection(folder.label,"Подтверждённая информация владельца")
 OutlinedTextField(body,{body=it},label={Text("Записи")},modifier=Modifier.fillMaxWidth(),minLines=10)
 Action("Сохранить",body.length<=100000){s.put(folder.key,body);s.log("Владелец обновил знания");revision++;status="Папка сохранена"}
 Text("Используется в ручных черновиках при включённой памяти. Для облака требуется отдельное разрешение; автоответы не получают эти знания.")
 }
 "История"->ScreenContent {
 var tab by rememberSaveable{mutableIntStateOf(1)}
 var lesson by remember{mutableStateOf("")}
 var clear by remember{mutableStateOf(false)}
 val entries=remember(revision){s.history()}
 FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Диалоги","Обучение","Действия").forEachIndexed{i,t->AmenFilter(tab==i,onClick={tab=i},label={Text(t)})}}
 val selected=entries.filter{HistoryCategory.type(it.optString("event"))==tab}
 if(selected.isEmpty())Tile("Пока нет событий","Здесь появятся записи по выбранной категории.")
 if(tab==0)Text("Только события ответов, без текста чужой переписки.",color=AmenMuted,fontSize=12.sp)
 selected.groupBy{java.text.SimpleDateFormat("dd.MM.yyyy",java.util.Locale.getDefault()).format(Date(it.optLong("time")))}.forEach{(day,events)->
 Text(day,color=AmenMuted,fontSize=12.sp,modifier=Modifier.align(Alignment.CenterHorizontally))
 events.forEach{AmenHistoryItem(it.optString("event"),DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it.optLong("time"))))}
 }
 if(tab==1){
 OutlinedTextField(lesson,{lesson=it},label={Text("Научить чему-то новому…")},modifier=Modifier.fillMaxWidth(),minLines=2)
 Action("Сохранить знание",lesson.isNotBlank()&&lesson.length<=4000){runCatching{KnowledgeFolders.append(s,KnowledgeFolder.GENERAL,lesson)}.onSuccess{lesson="";revision++}.onFailure{status=it.message?:"Ошибка сохранения"}}
 }
 TextButton(onClick={clear=true}){Text("Очистить журнал")}
 if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Очистить журнал?")},text={Text("Знания, примеры и статистика ответов останутся.")},confirmButton={TextButton(onClick={s.put("history","[]");clear=false;revision++}){Text("Очистить")}},dismissButton={TextButton(onClick={clear=false}){Text("Отмена")}})
 }
 "Инструменты"->ScreenContent {
 AmenSection("Поддержка и система","Подключения, диагностика и инструменты")
 Text("Подключение и поддержка",fontWeight=FontWeight.Bold)
 LinkTile("Подключение Telegram","Web, API или Bot"){nav("Подключение Telegram")}
 if(showWeb)LinkTile("Статус Telegram Web",WebReplyPolicy.connectionState(s.get("web_last_check"),s.get("web_verified_at").toLongOrNull()?:0L)){nav("Telegram Web без API")}
 LinkTile("Помощь","Пошаговые инструкции"){nav("Помощь")}
 LinkTile("Диагностика","Проверить готовность помощника"){nav("Диагностика")}
 Text("ИИ и задачи",fontWeight=FontWeight.Bold)
 LinkTile("Обучение ИИ","Самообучение, примеры и стиль"){nav("Обучение")}
 LinkTile("Поручения","Задания, сроки и черновики"){nav("Поручения")}
 if(showBot)LinkTile("Бот","Управление ассистентом, меню и согласия"){nav("Бот")}
 LinkTile("Модели ИИ","Подключение и загрузка"){nav("Модели")}
 LinkTile("Черновики ответов","Редактор ИИ"){nav("Черновики")}
 Text("Мониторинг",fontWeight=FontWeight.Bold)
 LinkTile("CPU/RAM монитор","Нагрузка и батарея"){nav("Ресурсы")}
 LinkTile("Статистика ИИ","Запросы и расходы"){nav("Статистика ИИ")}
 LinkTile("Быстрые ответы","Шаблон и разрешения"){nav("Быстрые ответы")}
 LinkTile("Правила ответов","Настройка автоматизации"){nav("Правила ответов")}
 LinkTile("Журнал работы","История событий"){nav("История")}
 LinkTile("База знаний","Локальная память"){nav("База знаний")}
 }
 "Помощь"->ScreenContent {
 AmenSection("Помощь","Настройка с нуля · выбери нужный способ")
 Tile("Какой режим выбрать?","Бот — отвечает под именем бота в группах. Business — от твоего имени в разрешённых личных чатах. Telegram Web — от твоего личного аккаунта в открытом чате, без API ID и Hash.")
 Text("Обычный бот",fontWeight=FontWeight.Bold)
 Tile("1. Подключение","Создай бота в BotFather, вставь токен в разделе Бот → Подключение, проверь токен.")
 Tile("2. Владелец","Запусти бота, отправь /myid в его личку. Останови службу, сохрани свой ID в Бот → Владелец.")
 Tile("3. Модель","В Бот → ИИ скачай совместимую локальную модель. В Обзоре выбери её для бота. В Чатах можно выбрать отдельную модель группы и топика.")
 Tile("4. Чаты","Добавь бота в нужную группу, запусти получение событий, отправь /amen_ai@имя_бота. Включи группу и нужный топик. Для Business привяжи бота в настройках Telegram.")
 Tile("5. Согласие и запуск","Укажи оператора, контакт и подтверди необходимое разрешение платформы. Включи нужные виды ответов и автоматическую отправку. В личке бота пользователь подтверждает условия и пишет обычный текст. В группах обычного бота пока используется отдельная команда.")
 LinkTile("Перейти к настройке бота","Обзор и диагностика"){nav("Бот")}
 Text("Личный аккаунт через Telegram Web",fontWeight=FontWeight.Bold)
 Tile("1. Модель и вход","Открой подключение Telegram Web, выбери локальную модель. Войди в официальный Web по QR или номеру. Бот в группе не нужен.")
 Tile("2. Чат","Открой нужную группу, личку или топик, нажми «Проверить чат». Добавь закладку при необходимости.")
 Tile("3. Автоответы","При наличии необходимого разрешения включи локальный ИИ и запусти автоответы. После ознакомления с условиями собеседник один раз пишет «Согласен на локальные ответы ИИ», затем общается обычным текстом. В группе включи нужные правила. Ответы помечаются как автоматические.")
 Tile("4. Несколько чатов и ограничения","Выбери до трёх чатов и запусти службу с главного экрана. Она проверяет чаты по очереди, при потере сети переподключается. Android может ограничить WebView в фоне; возможны пропуски.")
 LinkTile("Настройка Telegram Web","Подключение личного аккаунта"){nav("Telegram Web без API")}
 }
 "Бот"->ScreenContent {
 AmenSection("Управление ботом","Настройка, запуск и проверка в одном месте")
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 val botRunning=running&&SenderPolicy.mode(s)==SenderMode.BOT
 val modelName=ReplyModel.botDefault(s)
 val modelProblem=BotReadiness.model(true,modelName,ReplyModel.validName(modelName)&&File(filesDir,"models/"+modelName).let{it.isFile&&it.length()>0},GgufEngine.available)
 val consentProblems=BotReadiness.consent(s)
 val problems=BotReadiness.privateReply(s.flag("auto_send"),s.flag("bot_private_ai"),ActivityGate.allowed(s),consentProblems)
 Tile("Состояние",if(token.isBlank())"Токен не настроен" else if(botRunning)AssistantService.botStatus else if(running)"Работает другой режим" else "Бот остановлен")
 if(!running&&ServiceRecovery.lastFailure(s).isNotBlank())Tile("Причина остановки",ServiceRecovery.lastFailure(s))
 if(botRunning)Action("Остановить бота"){ServiceRecovery.clear(s);stopService(Intent(this@MainActivity,AssistantService::class.java));running=false}
 else Action("Запустить бота",!running&&!busy&&token.isNotBlank()){
  s.setFlag("web_mode_selected",false);s.put("sender_mode",SenderMode.BOT.name);revision++
  runCatching{startForegroundService(Intent(this@MainActivity,AssistantService::class.java));if(Build.VERSION.SDK_INT>=33)notify.launch(Manifest.permission.POST_NOTIFICATIONS)}.onFailure{status="Не удалось запустить бота"}
 }
 val directory=remember(revision,token){if(token.isBlank())null else runCatching{ChatDirectory(s,token)}.getOrNull()}
 val chats=remember(revision,token){runCatching{directory?.all().orEmpty()}.getOrDefault(emptyList())}
 val chatReady=directory?.let{dir->chats.any{c->c.topic==0L&&dir.enabled(c)&&(!c.forum||chats.any{it.id==c.id&&it.topic>0&&!it.topicClosed&&dir.enabled(it)})}}==true
 val steps=SetupGuide.bot(BotConnection.confirmed(s,token),token.isNotBlank()&&BotOwner(s).id(token)!=null,modelProblem==null,consentProblems.isEmpty(),chatReady||s.flag("bot_private_ai"),s.flag("auto_send")&&(s.flag("bot_private_ai")||s.flag("group_local_ai")||s.flag("group_greetings")||s.flag("private_enabled")))
 Text("Быстрая настройка",fontWeight=FontWeight.Bold,fontSize=17.sp)
 Tile("Готовность конфигурации",steps.count{it.ready}.toString()+" из "+steps.size+" · наличие настроек не подтверждает работу Telegram")
 SetupGuide.next(steps)?.let{step->Action("Следующий шаг: "+step.title){nav(step.destination)}}
 steps.forEachIndexed{index,step->SetupStepRow(index+1,step){nav(step.destination)}}
 Text("Настройки бота",fontWeight=FontWeight.Bold,fontSize=17.sp)
 ReplyModelPicker("Основная модель бота",s.get("bot_reply_model"),modelName){s.putDurable("bot_reply_model",it);revision++}
 if(modelProblem!=null)Tile("Модель",modelProblem)
 LinkTile("Ответы и приветствия","Отдельные переключатели и шаблон"){nav("Ответы бота")}
 LinkTile("Манера общения",TonePolicy.selected(s).label){nav("Манера общения")}
 LinkTile("Расписание",if(ActivityGate.allowed(s))"Отправка разрешена по времени" else "Пауза или расписание"){nav("Режим активности")}
 LinkTile("Помощь","Пошаговая инструкция и устранение ошибок"){nav("Помощь")}
 if(botRunning&&AssistantService.botDiscoveryOnly)Tile("Режим поиска","Автоответы не отправляются. Останови поиск и запусти бота.")
 if(s.flag("bot_private_ai")&&problems.isNotEmpty())Tile("Почему личка бота не отвечает",problems.joinToString("\n"))
 }
 "Ответы бота"->ScreenContent {
 AmenSection("Ответы бота","Включай только нужные функции")
 Text("Общий переключатель",fontWeight=FontWeight.Bold)
 Flag("Автоматическая отправка","Главный выключатель ответов",s,"auto_send")
 Text("Обычный бот · группы",fontWeight=FontWeight.Bold)
 Flag("Приветствия в группах","Без использования ИИ",s,"group_greetings")
 Flag("Локальный ИИ в группах","Обычные сообщения после согласия",s,"group_local_ai")
 Text("Обычный бот · личка",fontWeight=FontWeight.Bold)
 Flag("Локальный ИИ в личке бота","После согласия — обычные сообщения без команд",s,"bot_private_ai")
 Text("Telegram Business · личные чаты",fontWeight=FontWeight.Bold)
 Flag("Личные сообщения Business","Разрешённые личные чаты",s,"private_enabled")
 Flag("Приветствия в Business","Без использования ИИ",s,"private_greetings")
 Field("Шаблон ответа без ИИ",s,"template",minLines=3)
 Flag("Локальный ИИ в Business","Обычные сообщения после согласия",s,"local_ai_reply")
 LinkTile("Группы и топики","Управление доступом бота"){nav("Чаты")}
 LinkTile("Согласия","Настроить условия обработки"){nav("Согласия пользователей")}
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 Tile("Нижнее меню Telegram","После /start в личке бота: задать вопрос, помощь, условия, статус, согласен, не согласен, отзыв и главное меню. Кнопки находятся под полем ввода. В Business эта клавиатура недоступна.")
 Action("Установить меню команд в Telegram",!busy&&token.isNotBlank()){work{
  val commands=org.json.JSONArray()
  listOf("start" to "Меню помощника","help" to "Справка","amen_ai" to "Условия и согласие","amen_ai_local" to "Задать свой вопрос","amen_revoke" to "Отозвать согласие","privacy" to "Обработка данных").forEach{(command,description)->commands.put(JSONObject().put("command",command).put("description",description))}
  Api.telegram(token,"setMyCommands",JSONObject().put("commands",commands))
  "Меню команд обновлено."
 }}
 }
 "Владелец бота"->ScreenContent {
 AmenSection("Владелец / суперадминистратор","Привязка к Telegram ID")
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 val owner=remember{BotOwner(s)}
 val current=remember(revision,token){owner.id(token)}
 var input by remember(token){mutableStateOf(current?.toString().orEmpty())}
 var confirm by remember{mutableStateOf(false)}
 var clear by remember{mutableStateOf(false)}
 Tile("Роль",if(current!=null)"Владелец · ID "+current else "Владелец не назначен. Управляющие команды закрыты.")
 Tile("Как узнать свой ID","Запусти бота и в личном чате отправь /myid. Скопируй число сюда. Не используй @username или ID группы.")
 OutlinedTextField(input,{input=it.filter{ch->ch in '0'..'9'}.take(16)},label={Text("Мой Telegram ID")},singleLine=true,modifier=Modifier.fillMaxWidth())
 Action("Привязать владельца",!running&&!busy&&token.isNotBlank()&&BotOwnerPolicy.parseId(input)!=null&&BotOwnerPolicy.parseId(input)!=current){confirm=true}
 if(running)Tile("Изменение владельца","Останови службу в разделе «Бот», чтобы изменить ID.")
 if(token.isBlank())LinkTile("Подключение бота","Сначала сохрани токен"){nav("Telegram Business")}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Назначить владельца?")},text={Text("ID "+input+" получит доступ к управляющим командам этого бота. Проверь число.")},confirmButton={TextButton(onClick={confirm=false;val id=BotOwnerPolicy.parseId(input);if(!AssistantService.running&&id!=null)runCatching{owner.save(token,id);revision++;status="Владелец привязан"}.onFailure{status="Не удалось сохранить ID"}}){Text("Подтвердить")}},dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}})
 Action("Удалить привязку",!running&&current!=null){clear=true}
 if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Удалить привязку владельца?")},text={Text("Управляющие команды в Telegram станут недоступны.")},confirmButton={TextButton(onClick={clear=false;if(!AssistantService.running)runCatching{owner.clear();input="";revision++;status="Привязка удалена"}.onFailure{status="Не удалось удалить привязку"}}){Text("Удалить")}},dismissButton={TextButton(onClick={clear=false}){Text("Отмена")}})
 Tile("Панель владельца","После привязки запусти бота и отправь /start или /owner со своего аккаунта. Дополнительное нижнее меню: состояние, включение и выключение автоответов.")
 Tile("Защита","Проверяется Telegram from.id в личке самого бота. В группах и Business управляющие команды не выполняются. Смена токена требует новой привязки. Привязка не блокирует настройки Android от человека с доступом к разблокированному устройству.")
 LinkTile("Управление ботом","Запуск, остановка и остальные настройки"){nav("Бот")}
 }
 "Согласия пользователей"->ScreenContent {
 AmenSection("Согласия пользователей","Локальный ИИ · Bot API")
 val token=runCatching{s.secret("bot")}.getOrDefault("")
 val policy=remember{BotConsent(s)}
 Field("Оператор персональных данных",s,"consent_operator")
 Field("Контакт для отзыва и удаления данных",s,"consent_contact")
 Action("Проверить настройки согласия"){revision++;status=if(policy.configured())"Условия настроены. В Telegram отправь /start и прими согласие." else BotReadiness.consent(s).joinToString("; ")}
 Flag("Разрешение платформы подтверждено","Включай только если условия Telegram допускают этот сценарий и получено необходимое разрешение",s,"consent_platform_permission")
 val missing=BotReadiness.consent(s)
 Tile("Готовность",if(missing.isEmpty())"Уведомление настроено" else missing.joinToString("\n"))
 Tile("Текст уведомления",policy.notice())
 Tile("Правила","Согласие действует 24 часа в одном чате/топике. Каждый вопрос — отдельная команда. Изменение текста оператора или контакта аннулирует старую версию. Отказ и отзыв удаляют запись.")
 val entries=remember(revision,token){if(token.isBlank())emptyList() else policy.entries(token)}
 Text("Записи согласий: "+entries.size)
 var confirmClear by remember{mutableStateOf(false)}
 var removeEntry by remember{mutableStateOf<BotConsent.Entry?>(null)}
 Action("Аннулировать все согласия этого бота",entries.isNotEmpty()){confirmClear=true}
 if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text("Аннулировать все согласия?")},text={Text("Пользователи должны будут подтвердить согласие заново.")},confirmButton={TextButton(onClick={policy.clear(token);revision++;confirmClear=false}){Text("Аннулировать")}},dismissButton={TextButton(onClick={confirmClear=false}){Text("Отмена")}})
 entries.take(100).forEach{entry->
  Tile("Пользователь "+entry.user,"Чат "+entry.chat+" · топик "+entry.topic+"\n"+DateFormat.getDateTimeInstance().format(Date(entry.at))+" · "+if(policy.configured()&&entry.revision==policy.revision())"Действует" else "Не действует")
  TextButton(onClick={removeEntry=entry}){Text("Аннулировать")}
 }
 if(entries.size>100)Text("Показаны последние 100 записей.")
 removeEntry?.let{entry->AlertDialog(onDismissRequest={removeEntry=null},title={Text("Аннулировать согласие?")},confirmButton={TextButton(onClick={policy.remove(entry.key);revision++;removeEntry=null}){Text("Аннулировать")}},dismissButton={TextButton(onClick={removeEntry=null}){Text("Отмена")}})}
 }
 "Поручения"->ScreenContent {
 AmenSection("Поручения","Задания, сроки и черновики")
 val tasks=remember{TaskStore(applicationContext)}
 var items by remember{mutableStateOf(emptyList<AmenTask>())}
 var refresh by remember{mutableIntStateOf(0)}
 var filter by remember{mutableStateOf("Активные")}
 var editing by remember{mutableStateOf<AmenTask?>(null)}
 var create by remember{mutableStateOf(false)}
 var deleting by remember{mutableStateOf<AmenTask?>(null)}
 var draftEdit by remember{mutableStateOf<AmenTask?>(null)}
 LaunchedEffect(refresh){try{items=withContext(Dispatchers.IO){tasks.all()}}catch(e:Exception){status="Не удалось открыть поручения"}}
 fun change(action:()->Unit){work{action();TaskReminders.schedule(applicationContext);withContext(Dispatchers.Main){refresh++};"Поручения обновлены"}}
 Tile("Активные поручения",items.count{TaskPolicy.active(it)}.toString()+" · просрочено "+items.count{TaskPolicy.active(it)&&it.due in 1..System.currentTimeMillis()})
 Text("Напоминания приблизительные: Android может задерживать уведомления. Поручения не отправляют сообщения и не выполняют внешние действия автоматически.")
 if(!TaskReminders.available(applicationContext)){
 Tile("Уведомления отключены","Разреши уведомления, иначе напоминаний не будет.")
 Action("Настройки уведомлений"){startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))}
 }
 Action("Обновить напоминания",!busy){change{}}
 Action("Новое поручение",!busy){create=true}
 FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Активные","Все","Завершённые").forEach{f->AmenFilter(filter==f,onClick={filter=f},label={Text(f)})}}
 items.filter{when(filter){"Активные"->TaskPolicy.active(it);"Завершённые"->!TaskPolicy.active(it);else->true}}.forEach{t->
 val deadline=if(t.due>0)TaskPolicy.formatDue(t.due) else "Без срока"
 Tile(t.title,t.priority.label+" · "+t.status.label+" · "+deadline+"\n"+t.details)
 if(TaskPolicy.active(t)){
 TextButton(enabled=!busy,onClick={editing=t}){Text("Редактировать")}
 Action("Подготовить черновик локальным ИИ",!busy){
 work{val result=Api.draft(this@MainActivity,s,"Подготовь проект решения поручения. Не утверждай, что выполнил действия. "+t.title+"\n"+t.details,localOnly=true);tasks.draft(t,result);withContext(Dispatchers.Main){refresh++};"Черновик сохранён, проверь его"}
 }
 FlowRow{TextButton(enabled=!busy,onClick={change{tasks.status(t,TaskStatus.DONE)}}){Text("Выполнено")};TextButton(enabled=!busy,onClick={change{tasks.status(t,TaskStatus.CANCELLED)}}){Text("Отменить")}}
 }else TextButton(enabled=!busy,onClick={change{tasks.status(t,TaskStatus.OPEN)}}){Text("Возобновить")}
 if(t.draft.isNotBlank()){
 Tile("Черновик (не отправлен)",t.draft)
 if(TaskPolicy.active(t))TextButton(enabled=!busy,onClick={draftEdit=t}){Text("Исправить черновик")}
 TextButton(onClick={getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Amen",t.draft));status="Черновик скопирован"}){Text("Скопировать")}
 }
 TextButton(enabled=!busy,onClick={deleting=t}){Text("Удалить")}
 }
 if(create||editing!=null){
 val original=editing
 var title by remember(original?.id){mutableStateOf(original?.title.orEmpty())}
 var details by remember(original?.id){mutableStateOf(original?.details.orEmpty())}
 var due by remember(original?.id){mutableStateOf(TaskPolicy.formatDue(original?.due?:0))}
 var priority by remember(original?.id){mutableStateOf(original?.priority?:TaskPriority.NORMAL)}
 val parsed=runCatching{TaskPolicy.parseDue(due)}
 AlertDialog(onDismissRequest={create=false;editing=null},title={Text("Поручение")},text={Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
 OutlinedTextField(title,{title=it},label={Text("Название")})
 OutlinedTextField(details,{details=it},label={Text("Описание")},minLines=3)
 OutlinedTextField(due,{due=it},label={Text("ДД.ММ.ГГГГ ЧЧ:ММ или пусто")},isError=parsed.isFailure,singleLine=true)
 Text("Местное время телефона. Срок хранится как абсолютный момент.")
 TaskPriority.entries.forEach{p->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(priority==p,onClick={priority=p});Text(p.label)}}
 }},confirmButton={TextButton(enabled=title.isNotBlank()&&title.length<=150&&details.length<=4000&&parsed.isSuccess&&!busy,onClick={
 val name=title;val body=details;val deadline=parsed.getOrThrow();val pr=priority;create=false;editing=null
 change{if(original==null)tasks.add(name,body,deadline,pr) else tasks.edit(original,name,body,deadline,pr)}
 }){Text("Сохранить")}},dismissButton={TextButton(onClick={create=false;editing=null}){Text("Отмена")}})
 }
 draftEdit?.let{t->var value by remember(t.id){mutableStateOf(t.draft)}
 AlertDialog(onDismissRequest={draftEdit=null},title={Text("Редактировать черновик")},text={OutlinedTextField(value,{value=it},minLines=5)},confirmButton={TextButton(enabled=value.isNotBlank()&&value.length<=12000,onClick={val v=value;draftEdit=null;change{tasks.draft(t,v)}}){Text("Сохранить")}},dismissButton={TextButton(onClick={draftEdit=null}){Text("Отмена")}})
 }
 deleting?.let{t->AlertDialog(onDismissRequest={deleting=null},title={Text("Удалить поручение?")},text={Text(t.title)},confirmButton={TextButton(onClick={deleting=null;change{tasks.delete(t)}}){Text("Удалить")}},dismissButton={TextButton(onClick={deleting=null}){Text("Отмена")}})}
 }
 "Диагностика"->ScreenContent {
 AmenSection("Диагностика","Проверка готовности помощника")
 var refresh by remember{mutableIntStateOf(0)}
 var checks by remember{mutableStateOf(emptyList<ReadinessItem>())}
 var failure by remember{mutableStateOf(false)}
 val currentAccount by PersonalAccount.state.collectAsState()
 LaunchedEffect(refresh,currentAccount.phase,running){failure=false;checks=emptyList();try{checks=withContext(Dispatchers.IO){Readiness.inspect(applicationContext,s)}}catch(e:CancellationException){throw e}catch(_:Exception){failure=true}}
 if(failure)Tile("Не удалось выполнить диагностику","Проверь доступность локальных файлов и повтори проверку.")
 else if(checks.isEmpty())LinearProgressIndicator(Modifier.fillMaxWidth())
 else{
 Tile("Проверки конфигурации",checks.count{it.ok}.toString()+" из "+checks.size+" условий выполнено. Это не результат интеграционного теста.")
 checks.forEach{item->AmenCheckRow(item){item.destination?.let{nav(it)}}}
 }
 Action("Проверить заново"){refresh++}
 Text("Без отправки сообщений, запросов к ИИ и раскрытия ключей. Доступность файлов не подтверждает работоспособность нативных библиотек.",color=AmenMuted,fontSize=12.sp)
 }
 "Root PRO"->ScreenContent {
 AmenSection("Root PRO","Бессрочная лицензия · без сервера")
 val license=remember{ManualRootLicense(s)}
 val enabled=ManualRootLicense.configured()
 val sales=ManualRootLicense.salesEnabled()
 val active=remember(revision){license.active()}
 var request by remember{mutableStateOf("")}
 var activation by remember{mutableStateOf("")}
 Tile("Лицензия",if(active)"Активна бессрочно" else if(enabled)"Готова к активации" else "В сборке отсутствует ключ выпуска")
 Tile("Что открывает Root PRO","Диагностика Root/Magisk, сведения о нагрузке и дополнительные настройки фоновой работы. Нужны уже установленные Root-права; покупка сама по себе их не устанавливает.")
 if(!active){
  Tile("Стоимость","10 TON · один раз")
  if(sales){
   Tile("Кошелёк TON",RootPro.WALLET)
   Action("Скопировать адрес кошелька"){copyRootText("Кошелёк TON",RootPro.WALLET);status="Адрес скопирован"}
   Text("Переведи ровно 10 TON только в сети TON. Сохрани хеш транзакции и отправь его вместе с кодом запроса администратору.")
  }else Tile("Продажи закрыты","Оплата пока не принимается. При настроенном ключе доступна бесплатная тестовая активация владельца.")
  if(enabled){
   Text("1. Код запроса",fontWeight=FontWeight.Bold)
   Action("Получить код этой установки",!busy){work{val code=license.requestCode();withContext(Dispatchers.Main){request=code};"Код готов"}}
   if(request.isNotBlank()){
    Tile("Код запроса",request)
    Action("Скопировать код запроса"){copyRootText("Запрос Root PRO",request);status="Код скопирован"}
    Action("Поделиться запросом"){shareRootText("Запрос Root PRO",request)}
   }
  }
  Action("Написать @Ivan_Amen в Telegram"){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(ManualRootLicense.CONTACT)))}.onFailure{status="Не удалось открыть Telegram"}}
  if(enabled){
   Text("2. Получи ключ администратора и активируй",fontWeight=FontWeight.Bold)
   OutlinedTextField(activation,{activation=it.take(4096)},label={Text("Ключ активации")},modifier=Modifier.fillMaxWidth(),minLines=3)
   Action("Активировать Root PRO",!busy&&activation.isNotBlank()){val code=activation;work{license.activate(code);withContext(Dispatchers.Main){activation=""};"Бессрочная лицензия активирована"}}
  }
 }else{
  Tile("Root на устройстве",if((s.get("root_verified_at").toLongOrNull()?:0L)>0L)"Ранее подтверждён. Повтори диагностику для текущего состояния." else "Права ещё не проверены")
  Action("Проверить Root / Magisk",!busy){work{RootPro(s).diagnostics(applicationContext)}}
  val verified=(s.get("root_verified_at").toLongOrNull()?:0L)>0L
  val rootOn=RootRuntime.enabled(s)
  Text("Дополнительные функции",fontWeight=FontWeight.Bold)
  ChatToggle("Root-режим","Включается после успешной проверки Root",rootOn,enabled=verified){on->s.setFlag("root_mode",on);if(!on){s.setFlag("root_boot",false);s.setFlag("root_wake",false);s.setFlag("root_priority",false)};s.log(if(on)"Root PRO: режим включён" else "Root PRO: режим выключен");revision++}
  if(rootOn){
   Flag("Автозапуск после перезагрузки","Только ранее запущенный Bot API. Нужны восстановление службы и разрешение Android.",s,"root_boot",false,enabled=!running)
   Flag("Удерживать CPU при выключенном экране","Ограниченное удержание во время получения событий бота; увеличивает расход батареи. Не действует при перегреве, паузе или экономии.",s,"root_wake",false)
   Flag("Приоритет локального ИИ","Пытается повысить приоритет только потока Amen до обычного уровня; без изменения системных процессов.",s,"root_priority",false)
   if(!s.flag("bot_recovery"))LinkTile("Восстановление службы","Для автозапуска включи восстановление, затем запусти бота вручную"){nav("Настройки")}
   Tile("Ограничения","После ручной остановки бот не запускается сам. Web и TDLib не включаются этим автозапуском. Android и энергосбережение могут прервать службу.")
  }
  if(rootOn)LinkTile("Центр Root PRO","Профили, диагностика, обслуживание"){nav("Центр Root PRO")}
  LinkTile("Ресурсы устройства","Оперативная память, CPU, батарея"){nav("Ресурсы")}
  LinkTile("История операций","Диагностика Root и события службы"){nav("История")}
 }
 if(enabled)LinkTile("Кабинет владельца","Вход с закрытым ключом выпуска"){nav("Лицензии Root PRO")}
 Text("Лицензия привязана к установке. После удаления данных нужен новый ключ. Защита от модификации APK на Root-устройстве не абсолютна.",fontSize=12.sp,color=AmenMuted)
 }
 "Центр Root PRO"->ScreenContent {
 AmenSection("Центр Root PRO","Производительность и обслуживание")
 if(!RootRuntime.enabled(s)){Tile("Закрыто","Нужна активная лицензия и подтверждённый Root-режим");Action("Открыть Root PRO"){nav("Root PRO")}}
 else{
  var profile by remember{mutableStateOf(s.get("root_profile","BALANCED"))}
  var threads by remember{mutableStateOf(s.get("root_threads"))}
  var affinity by remember{mutableStateOf(CoreAffinity.mode(s))}
  var tab by rememberSaveable{mutableStateOf("Обзор")}
  FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Обзор","ИИ","Сеть","Фон","Обслуживание").forEach{item->FilterChip(tab==item,{tab=item},label={Text(item)})}}
  when(tab){
   "Обзор"->{Tile("Состояние",if(running)"Служба работает" else "Служба остановлена");Action("Системный отчёт",!busy){work{RootCenter.report(applicationContext,s)}};Action("Нагрузка каждого ядра",!busy){work{RootCenter.coreReport(s)}};LinkTile("Мониторинг","ОЗУ, CPU, батарея и история"){nav("Ресурсы")}}
   "ИИ"->{Text("Профиль",fontWeight=FontWeight.Bold);PerformanceMode.entries.forEach{item->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(profile==item.name,{profile=item.name;s.putDurable("root_profile",profile);revision++});Text(when(item){PerformanceMode.FAST->"TURBO";PerformanceMode.BALANCED->"BALANCE";PerformanceMode.ECO->"ECO";PerformanceMode.CONTINUOUS->"24/7"})}}
    Text("Потоки GGUF · автоматический или ручной выбор");FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("","1","2","3","4").forEach{item->FilterChip(threads==item,{threads=item;s.putDurable("root_threads",item);revision++},label={Text(item.ifBlank{"Авто"})})}}
    Text("Распределение GGUF по ядрам",fontWeight=FontWeight.Bold)
    CoreAffinityPolicy.Mode.entries.forEach{item->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(affinity==item,{affinity=item;s.putDurable("root_affinity",item.name);revision++},enabled=!busy&&GgufEngine.available);Text(item.label)}}
    Action("Проверить доступные ядра",!busy){work{CoreAffinity.report()}}
    Tile("Защита","Ограничивается только текущий поток GGUF в пределах разрешённой Android маски; влияние на нативные рабочие потоки зависит от движка. При перегреве, экономии, недоступных частотах используется авто. Частоты и чужие процессы не изменяются.")
    LinkTile("Проверка моделей","Установленные модели и пробная генерация"){nav("Модели")};LinkTile("Замер скорости","Холодный и повторный запрос"){nav("Производительность")}}
   "Сеть"->{Tile("Текущее подключение",NetworkRecovery.description(applicationContext));Tile("Восстановление","Bot API ждёт появления сети Android, повторно проверяет подключение после смены Wi-Fi / мобильной сети / VPN. Маршрут задаёт Android.");Action("Проверить сеть и DNS",!busy){work{RootCenter.report(applicationContext,s)}};Action("Проверить доступность Telegram HTTPS",!busy){work{RootCenter.probeTelegram(s)}};Text("Используется текущая сеть Android, включая настроенный VPN. Тест не передаёт токен или сообщения.");Tile("Telegram",ServiceRecovery.lastFailure(s).ifBlank{AssistantService.botStatus});LinkTile("Подключение","Проверка токена и Web"){nav("Подключение Telegram")}}
   "Фон"->{Tile("Контроль службы",RootWatchdog.describe());Flag("Watchdog","Уведомляет о долгих операциях и ставит выгрузку модели в очередь. Не убивает процесс и не повторяет отправку. GGUF проверяет срок между шагами генерации.",s,"root_watchdog",false);Tile("Восстановление",if(s.flag("bot_recovery"))"Включено" else "Выключено");Tile("Автозапуск",if(s.flag("root_boot"))"Разрешён" else "Выключен");Tile("Удержание CPU",if(s.flag("root_wake"))"Включено" else "Выключено");LinkTile("Настройки Root","Автозапуск, приоритет, удержание CPU"){nav("Root PRO")};LinkTile("Расписание","Ночной режим и пауза"){nav("Режим активности")}}
   else->{Flag("Ежедневное обслуживание","При запуске приложения или работающей службе: проверка свободного места, удаление только старых диагностических файлов.",s,"root_maintenance",false);Tile("Последнее обслуживание",s.get("root_maintenance_result").ifBlank{"Ещё не выполнялось"});Action("Выполнить обслуживание",!busy){work{RootMaintenance.run(applicationContext,s,true)}};Text("Проверка контрольной суммы модели");ReplyModel.installed(applicationContext).forEach{file->Action("SHA-256: "+file.name,!busy&&!running&&!downloadActive){work{RootCenter.hashModel(applicationContext,s,file.name)}}};Action("Удалить старые временные загрузки",!busy&&!running&&!downloadActive){work{RootCenter.clean(applicationContext,s)}};Text("Удаляются только незавершённые временные файлы старше суток. Лицензия, настройки, модели и база не удаляются.")}
  }
 }
 }
 "Лицензии Root PRO"->ScreenContent {
 AmenSection("Кабинет лицензий","Только обладатель закрытого ключа выпуска")
 var unlocked by remember{mutableStateOf(false)}
 val confirmCredential=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
  if(result.resultCode==android.app.Activity.RESULT_OK&&page=="Лицензии Root PRO"&&keyguard.isDeviceSecure){cabinetSession.unlock(android.os.SystemClock.elapsedRealtime());unlocked=cabinetAllowed();revision++}else{cabinetSession.lock();unlocked=false;status="Вход не подтверждён"}
 }
 LaunchedEffect(Unit){while(true){if(!cabinetAllowed()){cabinetSession.lock();unlocked=false};delay(500)}}
 if(!unlocked||!cabinetAllowed()){
  Tile("Кабинет закрыт",if(keyguard.isDeviceSecure)"Подтверди PIN, пароль или графический ключ Android. Сеанс действует 5 минут." else "Сначала установи защищённую блокировку экрана в настройках Android.")
  Action("Подтвердить вход",!busy&&keyguard.isDeviceSecure){val intent=keyguard.createConfirmDeviceCredentialIntent("Кабинет Amen Root PRO","Подтверди право доступа к выпуску лицензий");if(intent!=null)confirmCredential.launch(intent) else status="Android не предоставил подтверждение"}
  if(!keyguard.isDeviceSecure)Action("Настройки блокировки экрана"){startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))}
 }else{
 Action("Заблокировать кабинет",!busy){cabinetSession.lock();unlocked=false;status="Кабинет закрыт"}
 val license=remember{ManualRootLicense(s)}
 val ready=remember(revision){license.issuerReady()}
 var key by remember{mutableStateOf("")}
 var request by remember{mutableStateOf("")}
 var issued by remember{mutableStateOf("")}
 var payment by remember{mutableStateOf("")}
 var free by remember{mutableStateOf(false)}
 var checkedPayment by remember{mutableStateOf(false)}
 var confirmation by remember{mutableStateOf(false)}
 var ledgerRevision by remember{mutableIntStateOf(0)}
 var recordCount by remember{mutableStateOf(0L)}
 var recent by remember{mutableStateOf(emptyList<IssuedLicense>())}
 var paidCount by remember{mutableStateOf(0L)}
 var days by remember{mutableIntStateOf(0)}
 var salesStats by remember{mutableStateOf(LicenseStats(0,0))}
 val exportStats=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->if(uri!=null){val period=days;work{
  requireCabinet();check(license.issuerReady()){"Кабинет закрыт"}
  val stats=LicenseLedger(applicationContext).use{it.statistics(LicenseStatsPolicy.start(period))}
  contentResolver.openOutputStream(uri,"wt")?.use{it.write(LicenseStatsPolicy.csv(period,stats).toByteArray(Charsets.UTF_8))}?:error("Файл недоступен")
  "Отчёт сохранён без идентификаторов покупателей"
 }}}
 LaunchedEffect(ready,ledgerRevision,days){if(ready){try{salesStats=withContext(Dispatchers.IO){LicenseLedger(applicationContext).use{it.statistics(LicenseStatsPolicy.start(days))}}}catch(e:CancellationException){throw e}catch(_:Exception){status="Не удалось загрузить статистику"}}}
 var search by remember{mutableStateOf("")}
 var offset by remember{mutableIntStateOf(0)}
 val importIssuer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)work{
  requireCabinet()
  val raw=contentResolver.openInputStream(uri)?.use{input->val data=ByteArray(16001);var n=0;while(n<data.size){val read=input.read(data,n,data.size-n);if(read<0)break;n+=read};require(n<=16000){"Файл ключа слишком большой"};String(data,0,n,Charsets.UTF_8)}?:error("Файл недоступен")
  requireCabinet();license.importIssuer(raw);withContext(Dispatchers.Main){key=""};"Ключ владельца подключён"
 }}
 val exportLedger=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
  if(uri!=null)work{
   requireCabinet();check(license.issuerReady()){"Кабинет закрыт"}
   val rows=LicenseLedger(applicationContext).use{it.allForBackup()}
   contentResolver.openOutputStream(uri,"wt")?.use{LicenseBackup.write(it,rows,license)}?:error("Файл недоступен")
   "Резервная копия создана: "+rows.size+" записей"
  }
 }
 val importLedger=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)work{
   requireCabinet();check(license.issuerReady()){"Кабинет закрыт"}
   val rows=contentResolver.openInputStream(uri)?.use{LicenseBackup.read(it,license)}?:error("Файл недоступен")
   requireCabinet()
   val added=LicenseLedger(applicationContext).use{it.merge(rows)}
   withContext(Dispatchers.Main){ledgerRevision++}
   "Восстановлено: "+added+" · совпадающие записи сохранены без изменений"
  }
 }
 var backupConfirm by remember{mutableStateOf(false)}
 LaunchedEffect(ready,ledgerRevision,search,offset){if(ready){try{delay(150);withContext(Dispatchers.IO){LicenseLedger(applicationContext).use{Triple(it.count(),it.paidCount(),it.search(search,offset))}}.let{(count,paid,rows)->recordCount=count;paidCount=paid;recent=rows}}catch(e:CancellationException){throw e}catch(_:Exception){recent=emptyList();status="Проверь формат поиска или реестр"}}}
 Tile("Доступ",if(ready)"Ключ администратора подтверждён" else "Нужен закрытый ключ выпуска. Telegram ID не выдаёт право подписи.")
 if(!ready){
  Action("Импортировать файл ключа владельца",!busy&&ManualRootLicense.configured()){importIssuer.launch(arrayOf("application/x-pem-file","application/octet-stream","text/plain","*/*"))}
  OutlinedTextField(key,{key=it.take(16000)},label={Text("Закрытый ключ RSA PKCS#8 (вручную)")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
  Action("Подключить ключ администратора",key.isNotBlank()){runCatching{requireCabinet();license.importIssuer(key);key="";revision++;status="Ключ администратора подключён"}.onFailure{status="Ключ не принят. Проверь соответствие публичному ключу сборки."}}
 }else{
  Tile("Реестр лицензий","Всего: "+recordCount+" · оплачено: "+paidCount+" · бесплатно: "+(recordCount-paidCount))
  Text("Статистика выдачи",fontWeight=FontWeight.Bold)
  FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(7,30,90,0).forEach{n->FilterChip(days==n,{days=n},label={Text(if(n==0)"Всё" else "$n дн.")})}}
  Tile("За период","Оплачено: "+salesStats.paid+" · бесплатно: "+salesStats.free+" · всего: "+salesStats.total)
  Tile("Расчётная выручка",salesStats.estimatedTon.toString()+" TON · по вручную отмеченным платежам, не проверка блокчейна")
  Action("Экспорт статистики CSV",!busy){exportStats.launch("amen-sales-"+java.time.LocalDate.now()+".csv")}
  if(!ManualRootLicense.salesEnabled())Tile("Тестовый режим","Разрешена только бесплатная выдача; платные лицензии после включения продаж в сборке.")
  Text("Проверь поступление 10 TON вручную. Введи хеш подтверждённой транзакции в HEX (64 символа) или выбери бесплатную выдачу владельцу.",fontSize=13.sp)
  OutlinedTextField(request,{request=it.take(128);issued=""},label={Text("Код запроса покупателя")},modifier=Modifier.fillMaxWidth())
  ChatToggle("Бесплатная выдача","Без оплаты · владелец или разрешённый подарок",free){free=it;checkedPayment=false}
  if(!free&&ManualRootLicense.salesEnabled()){
   OutlinedTextField(payment,{payment=it.take(100);checkedPayment=false},label={Text("Хеш платежа TON (HEX)")},modifier=Modifier.fillMaxWidth())
   ChatToggle("Платёж проверен вручную","Сумма, получатель и успешная транзакция",checkedPayment){checkedPayment=it}
  }
  Action("Выпустить бессрочный ключ",!busy&&LicenseLedgerPolicy.target(request)!=null&&(free||ManualRootLicense.salesEnabled()&&checkedPayment&&LicenseLedgerPolicy.paymentHash(payment)!=null)){confirmation=true}
  if(confirmation)AlertDialog(onDismissRequest={confirmation=false},title={Text("Подтвердить выдачу?")},text={Text(if(free)"Будет выпущена бесплатная лицензия." else "Одна подтверждённая транзакция — одна установка. Серверной проверки нет.")},confirmButton={TextButton(onClick={
   confirmation=false
   val req=request;val gift=free;val verified=checkedPayment;val hash=payment
   val tx=if(gift)null else LicenseLedgerPolicy.paymentHash(hash)
   work{
    requireCabinet()
    check(gift||ManualRootLicense.salesEnabled()&&verified&&tx!=null){"Продажи закрыты или платёж не подтверждён"}
    val target=LicenseLedgerPolicy.target(req)?:error("Неверный запрос")
    val code=LicenseLedger(applicationContext).use{ledger->
     check(ledger.find(target)==null){"Лицензия уже выдана. Используй повторную выдачу."}
     val serial=license.newSerial()
     val signed=license.issue(req,serial)
     requireCabinet();ledger.add(IssuedLicense(target,serial,tx,System.currentTimeMillis()))
     signed
    }
    withContext(Dispatchers.Main){issued=code;ledgerRevision++;checkedPayment=false;payment=""}
    "Лицензия выдана и зарегистрирована"
   }
  }){Text("Выдать")}},dismissButton={TextButton(onClick={confirmation=false}){Text("Отмена")}})
  Action("Повторно получить ключ по запросу",!busy&&LicenseLedgerPolicy.target(request)!=null){val req=request;work{
   requireCabinet()
   val target=LicenseLedgerPolicy.target(req)?:error("Неверный запрос")
   val row=LicenseLedger(applicationContext).use{it.find(target)}?:error("Запрос не найден в реестре")
   val code=license.issue(req,row.serial)
   withContext(Dispatchers.Main){issued=code};"Исходный ключ восстановлен без повторной оплаты"
  }}
  Text("Резервные копии",fontWeight=FontWeight.Bold)
  Tile("Реестр","Подписанная копия до 50 000 записей. В файле нет закрытого ключа и кодов активации, но есть идентификаторы установок и хеши платежей. Храни файл в защищённом месте.")
  Action("Экспорт реестра",!busy){exportLedger.launch("amen-root-ledger-"+java.time.LocalDate.now()+".json")}
  Action("Восстановить реестр",!busy){backupConfirm=true}
  if(backupConfirm)AlertDialog(onDismissRequest={backupConfirm=false},title={Text("Импорт резервной копии")},text={Text("Будут добавлены только отсутствующие записи. При конфликте весь импорт отменится. Нужен тот же ключ администратора.")},confirmButton={TextButton(onClick={backupConfirm=false;importLedger.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Выбрать файл")}},dismissButton={TextButton(onClick={backupConfirm=false}){Text("Отмена")}})
  Text("Все выданные лицензии",fontWeight=FontWeight.Bold)
  OutlinedTextField(search,{search=it.take(100);offset=0},label={Text("Поиск: запрос, серийный номер, хеш")},singleLine=true,modifier=Modifier.fillMaxWidth())
  if(recent.isEmpty())Text("Нет записей по этому запросу",color=AmenMuted)
  recent.take(50).forEach{row->LinkTile(row.serial.take(12),DateFormat.getDateTimeInstance().format(Date(row.created))+" · "+(if(row.payment==null)"Бесплатно" else "Оплата отмечена")){request="AMEN-REQUEST-V1:"+row.target;issued=""}}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){TextButton(enabled=offset>0,onClick={offset=(offset-50).coerceAtLeast(0)}){Text("Назад")};Text("Стр. "+(offset/50+1),modifier=Modifier.align(Alignment.CenterVertically));TextButton(enabled=recent.size>50,onClick={offset+=50}){Text("Далее")}}
  if(issued.isNotBlank()){Tile("Ключ активации",issued);Action("Скопировать ключ"){if(cabinetAllowed()){copyRootText("Ключ Root PRO",issued);status="Ключ скопирован"}};Action("Отправить ключ покупателю"){if(cabinetAllowed())shareRootText("Ключ Root PRO",issued)}}
  Action("Удалить ключ выпуска с устройства",!busy){if(cabinetAllowed()){license.removeIssuer();issued="";request="";payment="";cabinetSession.lock();unlocked=false;revision++}}
 }
 Tile("Безопасность","Не передавай закрытый ключ покупателям. Он не входит в обычную сборку. Каждый ключ подписан для конкретного запроса; число выпусков не ограничено.")
 }
 }
 "Настройки"->ScreenContent {
 AmenSection("Настройки","Внешний вид и работа помощника")
 Text("Приложение",fontWeight=FontWeight.Bold)
 LinkTile("Помощь","Инструкции и устранение ошибок"){nav("Помощь")}
 LinkTile("Root PRO","Описание и связь с администратором"){nav("Root PRO")}
 LinkTile("Кабинет лицензий",if(ManualRootLicense.configured())"Вход с закрытым ключом выпуска" else "Требуется публичный ключ сборки"){nav("Лицензии Root PRO")}
 Action("Разрешить уведомления"){if(Build.VERSION.SDK_INT>=33)notify.launch(Manifest.permission.POST_NOTIFICATIONS) else status="Уведомления управляются в настройках Android"}
 if(showWeb)LinkTile("Разрешения и фоновая работа Web","Уведомления, батарея, экономия"){nav("Фоновый Web")}
 Flag("Анимации интерфейса","Необязательное свечение. Статический неон экономит батарею.",s,"ui_motion",false)
 Text("Подключение и ИИ",fontWeight=FontWeight.Bold)
 LinkTile("Модели ИИ","Локальные модели и параметры работы"){nav("Модели")}
 LinkTile("Ресурсы устройства","Мониторинг нагрузки"){nav("Ресурсы")}
 LinkTile("Статистика ИИ","Токены и тарифы"){nav("Статистика ИИ")}
 if(showBot)LinkTile("Бот","Настройки ассистента и согласия"){nav("Бот")}
 if(showBot)LinkTile("Владелец бота","Привязка моего Telegram ID"){nav("Владелец бота")}
 LinkTile("Подключение Telegram","Авторизация и бот"){nav("Подключение Telegram")}
 LinkTile("Правила ответов","Управление автоматизацией"){nav("Правила ответов")}
 LinkTile("Режим активности","Расписание и временная пауза"){nav("Режим активности")}
 LinkTile("Диагностика","Проверка подключения и готовности"){nav("Диагностика")}
 Tile("Версия приложения",buildVersion+" · нативный Android · ARM64")
 LinkTile("Фоновый режим","Батарея → Без ограничений; уведомления и разрешения"){
 startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))
 }
 if(showBot)Flag("Восстановление службы бота","По желанию: Android может восстановить ранее запущенную службу Bot API после выгрузки. Не относится к Web, TDLib или поиску чатов.",s,"bot_recovery",false,enabled=!running)
 if(running)Text("Для изменения восстановления сначала останови службу.",fontSize=12.sp,color=AmenMuted)
 if(showBot)Tile("Как работает восстановление","Включи настройку и запусти бота вручную. После сетевого сбоя Amen переподключается и пропускает накопившиеся старые события. После ручной остановки автоматический запуск не производится.")
 Text("Android может не восстановить службу из-за энергосбережения или принудительной остановки. Автозапуска после перезагрузки нет. Уведомление и кнопка остановки сохраняются.",fontSize=12.sp,color=AmenMuted)
 }
 "Модели"->ScreenContent {
 var p by remember{mutableStateOf(ModelPolicy.provider(s))}
 var mode by remember{mutableStateOf(ModelPolicy.mode(s))}
 var showLocal by rememberSaveable{mutableStateOf(s.get("model_tab","local")!="online")}
 var onlineProvider by rememberSaveable{mutableStateOf("")}
 var providerStep by rememberSaveable{mutableIntStateOf(0)}
 var showOtherProviders by rememberSaveable{mutableStateOf(false)}
 var catalogOpen by rememberSaveable{mutableStateOf(true)}
 var modelQuery by rememberSaveable{mutableStateOf("")}
 var advanced by rememberSaveable{mutableStateOf(false)}
 var format by rememberSaveable{mutableStateOf("Все")}
 var url by remember{mutableStateOf("")}
 var checksum by remember{mutableStateOf("")}
 var deleteCandidate by remember{mutableStateOf<File?>(null)}
 val installed=remember(revision){ModelFiles.list(this@MainActivity)}
 val currentModel=s.get("model_"+ModelPolicy.provider(s))
 val webModelLabel=WebModelChoice.label(ReplyModel.webDefault(s)).ifBlank{"Не выбрана"}
 LaunchedEffect(revision){p=ModelPolicy.provider(s);mode=ModelPolicy.mode(s)}
 fun activateLocal(file:File){
  if(file.extension.equals("gguf",true)&&!GgufEngine.available){status="Нужна полная сборка с GGUF";return}
  s.put("provider","Локальная модель");s.put("model_Локальная модель",file.name);p="Локальная модель";revision++;status="Выбрана: "+file.name
 }
 fun download(source:String,hash:String,label:String,useToken:Boolean=false){
  if(busy||source.isBlank())return
  status=""
  runCatching{ModelDownloadService.start(this@MainActivity,source,hash,label,useToken)}.onFailure{status="Не удалось запустить загрузку: "+(it.message?:"ошибка Android")}
 }

 Surface(color=panel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,cyan.copy(alpha=.30f)),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF122C40),Color(0xFF251E45)))).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
 Icon(Icons.Outlined.Memory,contentDescription=null,tint=cyan,modifier=Modifier.size(32.dp))
 Column(Modifier.weight(1f)){Text("Активная модель",fontSize=12.sp,color=AmenMuted);Text(currentModel.ifBlank{"Не выбрана"},fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis);Text(ModelPolicy.provider(s),color=cyan,fontSize=12.sp)}
 }}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  FilterChip(showLocal,{showLocal=true;s.put("model_tab","local")},label={Text("Локальные ИИ")},leadingIcon={Icon(Icons.Outlined.Memory,null,modifier=Modifier.size(18.dp))},modifier=Modifier.weight(1f))
  FilterChip(!showLocal,{showLocal=false;s.put("model_tab","online")},label={Text("Онлайн ИИ")},leadingIcon={Icon(Icons.Outlined.Cloud,null,modifier=Modifier.size(18.dp))},modifier=Modifier.weight(1f))
 }
 if(showWeb)Tile("ИИ для Telegram Web",webModelLabel+" · отдельная настройка")
 if(showLocal)ScreenContent {
  AmenSection("Локальные модели","Без ключа API и интернета после установки")
  Text("Для общения — Qwen 1.5B Q4. Для кода — Qwen Coder. Оставь запас ОЗУ сверх размера файла.",color=AmenMuted,fontSize=12.sp,lineHeight=17.sp)
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Установленные · "+installed.size,fontSize=14.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f));Text(formatMb(ModelFiles.directory(this@MainActivity).usableSpace)+" свободно",fontSize=11.sp,color=AmenMuted)}
  installed.forEach{file->
   val active=ModelPolicy.provider(s)=="Локальная модель"&&s.get("model_Локальная модель")==file.name
   LinkTile(ModelCatalog.entries.firstOrNull{it.file==file.name}?.title?:file.name,formatMb(file.length())+if(active)" · Активна" else " · Нажми для выбора"){if(!busy)activateLocal(file)}
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    TextButton(onClick={work{ModelHealth.test(applicationContext,file.name)}},enabled=!busy&&!running&&!webRunning&&ReplyModel.ready(applicationContext,file.name)){Text("Проверить локально",fontSize=12.sp)}
    TextButton(onClick={deleteCandidate=file},enabled=!busy&&!running&&!webRunning){Text("Удалить",fontSize=12.sp)}
   }
  }
  if(running||webRunning)Tile("Тестирование моделей","Сначала останови фоновую службу, чтобы не прерывать рабочие ответы.")
  if(installed.isEmpty())Tile("Нет скачанных моделей","Открой каталог, скачай совместимую модель и назначь её боту или Web.")
  if(showBot)ReplyModelPicker("Модель обычного бота",s.get("bot_reply_model"),ReplyModel.botDefault(s)){s.putDurable("bot_reply_model",it);revision++}
  if(showWeb&&!webRunning)WebModelPicker(s,"Модель Telegram Web",s.get("web_reply_model"),ReplyModel.webDefault(s)){s.putDurable("web_reply_model",it);revision++}
  if(installed.isNotEmpty())Action(if(catalogOpen)"Скрыть каталог моделей" else "Открыть каталог моделей"){catalogOpen=!catalogOpen}
  if(catalogOpen||installed.isEmpty()){
  Text("Каталог локальных моделей",fontSize=17.sp,fontWeight=FontWeight.Bold)
  AmenSearch(modelQuery){modelQuery=it}
  Text("Выбери модель и скачай прямо в приложение.",fontSize=12.sp,color=AmenMuted,lineHeight=16.sp)
  FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Все",".task","GGUF").forEach{item->FilterChip(format==item,{format=item},label={Text(item,fontSize=12.sp)})}}
  val entries=ModelCatalog.entries.filter{entry->(format=="Все"||(format==".task"&&entry.file.endsWith(".task"))||(format=="GGUF"&&entry.file.endsWith(".gguf")))&&(entry.title.contains(modelQuery,true)||entry.file.contains(modelQuery,true))}.sortedBy{(if(it.file.endsWith(".gguf")&&!GgufEngine.available)2 else 0)+(if(it.requiresAccess)1 else 0)}
  entries.forEach{entry->
   val file=installed.firstOrNull{it.name==entry.file}
   val compatible=!entry.file.endsWith(".gguf")||GgufEngine.available
   val active=file!=null&&ModelPolicy.provider(s)=="Локальная модель"&&s.get("model_Локальная модель")==file.name
   val loading=downloadActive&&downloadingModel==entry.title
   Surface(color=panel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,if(active)AmenGreen.copy(alpha=.6f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
    Column(Modifier.background(Brush.horizontalGradient(listOf(violet.copy(alpha=.07f),Color.Transparent))).padding(11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
      Box(Modifier.size(37.dp).background(Color(0xFF29284B),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Memory,contentDescription=null,tint=if(active)AmenGreen else cyan,modifier=Modifier.size(22.dp))}
      Column(Modifier.weight(1f)){Text(entry.title,fontSize=14.sp,fontWeight=FontWeight.Bold,lineHeight=18.sp);Text(entry.size+" · "+if(entry.file.endsWith(".gguf"))"GGUF" else "MediaPipe",fontSize=11.sp,color=AmenMuted)}
     }
     Text(entry.notes,fontSize=12.sp,color=AmenMuted,lineHeight=16.sp)
     Text("Открытая загрузка · без ключа",fontSize=11.sp,color=AmenGreen)
     if(!compatible)Text("Для этой модели нужна FULL-сборка.",fontSize=11.sp,color=AmenViolet)
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      TextButton(onClick={runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(entry.page)))}.onFailure{status="Не удалось открыть страницу модели"}},contentPadding=PaddingValues(horizontal=4.dp)){Text("Лицензия",fontSize=12.sp)}
      Spacer(Modifier.weight(1f))
      Button(enabled=!busy&&compatible&&!active&&!webRunning&&!running,onClick={if(file!=null)activateLocal(file) else download(entry.download,"",entry.title,false)},contentPadding=PaddingValues(horizontal=12.dp,vertical=6.dp)){
       Text(when{loading->"Загрузка…";!compatible->"Нужна Full";active->"Активна";file!=null->"Выбрать";else->"Скачать"},fontSize=12.sp)
      }
     }
    }
   }
  }
  if(entries.isEmpty())Text("Модели не найдены. Измени поиск или формат.",color=AmenMuted)
  }
  if(!GgufEngine.available)Tile("GGUF","Для запуска GGUF установи полную сборку. Модели .task доступны в обычной версии.")
  TextButton(onClick={advanced=!advanced},modifier=Modifier.fillMaxWidth()){Text(if(advanced)"Скрыть настройки" else "Импорт и настройки");Icon(if(advanced)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,contentDescription=null)}
  if(advanced){
   Text("Каталог и ручная загрузка используют открытые ссылки без HF-токена.",fontSize=12.sp,color=AmenMuted)
 Action("Импортировать модель с телефона",!busy){picker.launch(arrayOf("*/*"))}
 OutlinedTextField(url,{url=it},label={Text("Прямая HTTPS-ссылка на .task / .gguf")},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(checksum,{checksum=it},label={Text("SHA-256 (необязательно)")},modifier=Modifier.fillMaxWidth())

   Action("Скачать по ссылке",!busy&&url.isNotBlank()){download(url.trim(),checksum.trim(),"Ручная загрузка")}
 Flag("Быстрый режим","Компактный контекст и короткая инструкция",s,"fast_local",true)
 Flag("Держать модель в ОЗУ","Время зависит от профиля, температуры и энергосбережения",s,"keep_model",true)
 LinkTile("Производительность","Скорость, баланс, экономия и замер задержки"){nav("Производительность")}
 Action("Предзагрузить выбранную модель",!busy&&!running&&!webRunning&&s.get("model_Локальная модель").isNotBlank()){val f=File(filesDir,"models/"+File(s.get("model_Локальная модель")).name);work{LocalEngine.warm(this@MainActivity,f);"Модель загружена; время удержания зависит от профиля"}}
 Action("Освободить оперативную память",!busy&&!running&&!webRunning){work{LocalEngine.release();"Модель выгружена"}}

  }
 }else ScreenContent {
  AmenSection("Онлайн-модели","Вычисления на сервере · экономия ОЗУ")
  val editable=!busy&&!running&&!webRunning
  if(!editable)Tile("Настройки защищены","Останови активную службу или загрузку перед изменением API.")
  if(onlineProvider.isBlank()){
   Text("С бесплатными квотами",fontSize=16.sp,fontWeight=FontWeight.Bold)
   ProviderGuides.entries.filter{it.freeOption}.forEach{guide->
    val name=s.get("model_"+guide.name)
    val configured=name.isNotBlank()&&WebModelChoice.ready(this@MainActivity,s,WebModelChoice.encode(guide.name,name))
    ProviderCard(guide,configured,name){onlineProvider=guide.name;providerStep=0}
   }
   TextButton(onClick={showOtherProviders=!showOtherProviders}){Text(if(showOtherProviders)"Скрыть дополнительные API" else "Дополнительные API · платные или свой сервер");Icon(if(showOtherProviders)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null)}
   if(showOtherProviders)ProviderGuides.entries.filter{!it.freeOption}.forEach{guide->
    val name=s.get("model_"+guide.name)
    ProviderCard(guide,name.isNotBlank()&&WebModelChoice.ready(this@MainActivity,s,WebModelChoice.encode(guide.name,name)),name){onlineProvider=guide.name;providerStep=0}
   }
   Tile("Важно","Бесплатные квоты ограничены. Не включай платное превышение. Groq и Grok — разные провайдеры.")
  }else key(onlineProvider){
   val guide=ProviderGuides.find(onlineProvider)
   if(guide!=null){
    var keySaved by remember{mutableStateOf(runCatching{s.secret("key_"+guide.name).isNotBlank()}.getOrDefault(false))}
    var items by remember{mutableStateOf(emptyList<String>())}
    var modelQueryOnline by remember{mutableStateOf("")}
    var model by remember{mutableStateOf(s.get("model_"+guide.name))}
    var testResult by remember{mutableStateOf("")}
    var freeConfirmed by remember(model){mutableStateOf(ModelPolicy.freeConfirmed(s,guide.name,model))}
    var freeOnly by rememberSaveable{mutableStateOf(guide.freeOption)}
    fun openSite(url:String){if(url.isNotBlank())runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{status="Не удалось открыть сайт"}}
    val stages=listOf("Сайт и ключ","Выбор модели","Проверка и назначение")
    TextButton(onClick={onlineProvider="";providerStep=0}){Icon(Icons.Outlined.ChevronLeft,null);Text("Все провайдеры")}
    AmenSection(guide.name,guide.summary)
    Text("ШАГ "+(providerStep+1)+" ИЗ 3 · "+stages[providerStep],color=AmenBlue,fontWeight=FontWeight.Bold,fontSize=12.sp)
    LinearProgressIndicator(progress={(providerStep+1)/3f},modifier=Modifier.fillMaxWidth(),color=AmenBlue,trackColor=AmenBorder)
    when(providerStep){
     0->{
      Tile("1. Создай ключ",if(guide.keys.isBlank())"Получить HTTPS-адрес и ключ у владельца сервера." else "Открой личный кабинет, войди, создай API-ключ и скопируй его. Никому не отправляй ключ.")
      if(guide.keys.isNotBlank())Action("Открыть сайт · API-ключ"){openSite(guide.keys)}
      if(guide.docs.isNotBlank())LinkTile("Официальная инструкция","Как подключить API"){openSite(guide.docs)}
      if(guide.pricing.isNotBlank())LinkTile("Тарифы и лимиты","Проверить, доступен ли бесплатный API"){openSite(guide.pricing)}
      if(guide.name=="Свой сервер"){
       if(editable)Field("HTTPS endpoint (OpenAI-compatible)",s,"endpoint") else Tile("Адрес",Api.endpoint(guide.name,s))
      }else Tile("Адрес API",Api.endpoint(guide.name,s)+" · подставляется автоматически")
      if(editable)SecretField("API-ключ",s,"key_"+guide.name){keySaved=runCatching{s.secret("key_"+guide.name).isNotBlank()}.getOrDefault(false);testResult="";revision++}
      AmenPermissionRow("API-ключ",keySaved,if(keySaved)"Сохранён защищённо, ещё не проверен" else "Вставь ключ и нажми «Сохранить ключ»")
     }
     1->{
      Tile("2. Выбери модель","Получи список моделей из API или введи точный идентификатор. Наличие в списке не означает бесплатность.")
      if(guide.suggestion.isNotBlank())LinkTile("Рекомендуемый вариант",guide.suggestion){if(editable){model=guide.suggestion;s.put("model_"+guide.name,model);testResult="";revision++}}
      OutlinedTextField(model,{model=it.trim();if(editable){s.put("model_"+guide.name,model);testResult="";revision++}},label={Text("Идентификатор модели")},enabled=editable,modifier=Modifier.fillMaxWidth())
      Action("Получить список моделей",editable&&keySaved){
       work{
        val found=Api.models(guide.name,s)
        withContext(Dispatchers.Main){items=found}
        "API вернул моделей: "+found.size
       }
      }
      if(items.isNotEmpty()){
       AmenSearch(modelQueryOnline){modelQueryOnline=it}
       if(guide.name=="OpenRouter")TextButton(onClick={modelQueryOnline=":free"}){Text("Показать :free")}
       val filtered=items.filter{it.contains(modelQueryOnline,true)}
       filtered.take(60).forEach{item->LinkTile(item,if(model==item)"Выбрана" else "Выбрать"){if(editable){model=item;s.put("model_"+guide.name,item);testResult="";revision++}}}
       if(filtered.size>60)Text("Показано 60 из "+filtered.size+". Уточни поиск.",color=AmenMuted,fontSize=12.sp)
      }
      ChatToggle("Только бесплатный режим","Платное превышение должно быть отключено у провайдера",freeOnly,enabled=editable){freeOnly=it;testResult=""}
      if(freeOnly&&model.isNotBlank())ChatToggle("Подтверждаю бесплатную квоту модели","Проверь тариф в личном кабинете; приложение не знает фактический баланс",freeConfirmed,enabled=editable){freeConfirmed=it;s.setFlag(ModelPolicy.freeKey(guide.name,model),it);revision++}
     }
     2->{
      val value=WebModelChoice.encode(guide.name,model)
      val syntax=WebModelChoice.online(value)!=null
      val allowed=syntax&&keySaved&&(!freeOnly||freeConfirmed)
      val usable=allowed&&editable
      Tile("3. Проверка",guide.name+" · "+model.ifBlank{"Модель не выбрана"})
      Text("Тест отправляет только служебный вопрос, не сообщения Telegram. При платном тарифе тест может стоить денег.",fontSize=12.sp,color=AmenMuted)
      Action("Проверить ответ API",usable){
       work{
        val o=checkNotNull(WebModelChoice.online(value))
        val endpoint=checkNotNull(WebModelChoice.endpoint(s,o))
        val started=android.os.SystemClock.elapsedRealtime()
        val answer=Api.testCloudModel(s,o,endpoint)
        val result=formatNumber((android.os.SystemClock.elapsedRealtime()-started)/1000.0)+" с · "+answer.take(200)
        withContext(Dispatchers.Main){testResult=result}
        result
       }
      }
      if(testResult.isNotBlank())Tile("Последний тест",testResult)
      if(showWeb)Action("Назначить для Telegram Web",usable){
       s.put("model_mode",if(freeOnly)"FREE" else "MANUAL")
       s.put("provider",guide.name)
       s.putDurable("web_reply_model",value);revision++
       status="Модель Telegram Web сохранена: "+guide.name
      }
      Action("Назначить для общего ИИ",usable){
       s.put("model_mode",if(freeOnly)"FREE" else "MANUAL")
       s.put("provider",guide.name);p=guide.name;revision++;status="Общая модель сохранена"
      }
      if(showWeb)LinkTile("Вернуться в мастер Web","Назначение чатов и запуск"){webStep(2);nav("Telegram Web без API")}
      if(freeOnly&&!freeConfirmed)Text("Подтверди бесплатную квоту на шаге 2.",color=AmenMuted)
     }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     if(providerStep>0)OutlinedButton(onClick={providerStep--},modifier=Modifier.weight(1f)){Text("Назад")}
     if(providerStep<2)Button(onClick={providerStep++},enabled=if(providerStep==0)keySaved else model.isNotBlank()&&(!freeOnly||freeConfirmed),modifier=Modifier.weight(1f)){Text("Далее")}
    }
   }
  }
 }

 deleteCandidate?.let{file->AlertDialog(onDismissRequest={deleteCandidate=null},title={Text("Удалить модель?")},text={Text(file.name)},confirmButton={TextButton(onClick={deleteCandidate=null;work{val removed=LocalEngine.delete(file);if(removed){listOf("model_Локальная модель","bot_reply_model","web_reply_model").forEach{key->if(s.get(key)==file.name)s.putDurable(key,"")}};if(removed)"Модель удалена" else "Не удалось удалить модель"}}){Text("Удалить")}},dismissButton={TextButton(onClick={deleteCandidate=null}){Text("Отмена")}})}
 if(showLocal){
 var prompt by remember{mutableStateOf("")}
 OutlinedTextField(prompt,{prompt=it},label={Text("Тестовый запрос (свой текст)")},modifier=Modifier.fillMaxWidth(),minLines=3)
 Text(if(showLocal)"Тест выполняется только на устройстве. Запрос не отправляется в Telegram или облачный API." else "Запрос передаётся выбранному провайдеру, если активен онлайн-ИИ.")
 Action(if(showLocal)"Проверить локальную модель" else "Проверить выбранного провайдера",!busy&&!running&&!webRunning&&prompt.isNotBlank()&&ReplyModel.ready(applicationContext,s.get("model_Локальная модель"))){
 val query=prompt;val local=showLocal;val name=s.get("model_Локальная модель")
 work{check(ReplyModel.ready(applicationContext,name)){"Выбери установленную локальную модель"};LocalEngine.generate(applicationContext,File(filesDir,"models/"+name),query,false)}
 }
 }
 }
 }
 if(status.isNotBlank())Tile("Результат операции",status)
 Spacer(Modifier.height(12.dp))
 }
 }
 if(downloadActive)Surface(color=panel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp)){
 Column(Modifier.padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
 Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(downloadingModel,fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(transfer,fontSize=12.sp,color=AmenMuted)};TextButton(onClick={ModelDownloadService.cancel(this@MainActivity)}){Text("Отмена")}}
 val fraction=transferFraction
 if(fraction==null)LinearProgressIndicator(Modifier.fillMaxWidth(),color=cyan) else LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth(),color=cyan)
 }}
 else if(busy||status.isNotBlank())Box(Modifier.padding(horizontal=12.dp,vertical=4.dp)){AmenResult(status,busy){status=""}}
 if(page!="Добро пожаловать"&&!width)NavigationBar(containerColor=panel,modifier=Modifier.height(60.dp),windowInsets=WindowInsets(0,0,0,0)){
 tabs.forEachIndexed{i,t->NavigationBarItem(selected=activeTab==t,onClick={tabNav(t)},icon={Icon(if(t=="Бот")Icons.Outlined.SmartToy else amenIcon(t),contentDescription=null,modifier=Modifier.size(21.dp))},colors=NavigationBarItemDefaults.colors(selectedIconColor=cyan,selectedTextColor=cyan,indicatorColor=Color(0xFF273A70),unselectedIconColor=AmenMuted,unselectedTextColor=AmenMuted),label={Text(if(t=="Инструменты")"Система" else t,fontSize=10.sp,lineHeight=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)})}
 }
 }
 }
 }
 }
 }
 // Non-inline composable boundaries keep each page in a separate JVM method.
 @Composable private fun ColumnScope.ScreenContent(content:@Composable ColumnScope.()->Unit){content(this)}
 private fun formatUsd(value:Double)=String.format(java.util.Locale.US,"$%.6f",value)
 private fun formatMb(bytes:Long)=String.format(java.util.Locale.getDefault(),"%.1f МБ",bytes/1048576.0)
 private fun formatNumber(n:Double)=String.format(java.util.Locale.getDefault(),"%.1f",n)
 @Composable private fun SideNav(title:String,icon:String,selected:Boolean,onClick:()->Unit){
 Surface(onClick=onClick,color=if(selected)Color(0xFF303A60) else panel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
 Row(Modifier.padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
 Icon(amenIcon(title),contentDescription=null,tint=if(selected)cyan else AmenMuted,modifier=Modifier.size(23.dp))
 Text(title,color=if(selected)cyan else Color(0xFFEFF4FF),fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal,modifier=Modifier.weight(1f))
 }
 }
 }
 @Composable private fun QrImage(value:String){
 val bitmap=remember(value){runCatching{
 val matrix=com.google.zxing.MultiFormatWriter().encode(value,com.google.zxing.BarcodeFormat.QR_CODE,420,420)
 android.graphics.Bitmap.createBitmap(420,420,android.graphics.Bitmap.Config.ARGB_8888).apply{
 val pixels=IntArray(420*420){i->if(matrix[i%420,i/420])android.graphics.Color.BLACK else android.graphics.Color.WHITE}
 setPixels(pixels,0,420,0,0,420,420)
 }
 }.getOrNull()}
 if(bitmap!=null)Image(bitmap=bitmap.asImageBitmap(),contentDescription="QR для авторизации Telegram",modifier=Modifier.sizeIn(maxWidth=270.dp,maxHeight=270.dp).aspectRatio(1f))
 else Text("Не удалось сформировать QR-код")
 }
 @Composable private fun Tile(title:String,description:String){Card(colors=CardDefaults.cardColors(containerColor=panel),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(17.dp),border=BorderStroke(1.dp,AmenBorder)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFFEFF4FF));Text(description,color=Color(0xFFAAB9D7),fontSize=12.sp,lineHeight=17.sp)}}}
 @Composable private fun LinkTile(title:String,description:String,action:()->Unit){
 val tint=if(title.contains("Модел",true)||title.contains("Быстрые",true)||title.contains("Обучение",true))violet else cyan
 Card(onClick=action,colors=CardDefaults.cardColors(containerColor=panel),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,tint.copy(alpha=.28f))){
 Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(tint.copy(alpha=.07f),Color.Transparent))).padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
 Box(Modifier.size(36.dp).background(tint.copy(alpha=.12f),RoundedCornerShape(11.dp)).border(1.dp,tint.copy(alpha=.25f),RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center){Icon(amenIcon(title),contentDescription=null,tint=tint,modifier=Modifier.size(22.dp))}
 Column(Modifier.weight(1f)){Text(title,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold);Text(description,color=AmenMuted,fontSize=12.sp,lineHeight=16.sp)}
 Icon(Icons.Outlined.ChevronRight,contentDescription=null,tint=tint,modifier=Modifier.size(20.dp))
 }}
 }
 @Composable private fun Action(title:String,enabled:Boolean=true,onClick:()->Unit){AmenGradientButton(title,enabled,onClick)}
 @Composable private fun Field(label:String,s:Store,k:String,d:String="",minLines:Int=1){var value by remember(k){mutableStateOf(s.get(k,d))};OutlinedTextField(value,{value=it;s.put(k,it)},label={Text(label)},minLines=minLines,modifier=Modifier.fillMaxWidth())}
 @Composable private fun SecretField(label:String,s:Store,k:String,onSaved:()->Unit={}){val focus=LocalFocusManager.current;val keyboard=LocalSoftwareKeyboardController.current;var value by remember(k){mutableStateOf(runCatching{s.secret(k)}.getOrDefault(""))};var note by remember{mutableStateOf("")};OutlinedTextField(value,{value=it},label={Text(label)},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth());TextButton(onClick={note=runCatching{s.saveSecret(k,value.trim());onSaved();focus.clearFocus();keyboard?.hide();"Сохранено в Android Keystore"}.getOrElse{"Не удалось сохранить ключ"}}){Text("Сохранить ключ")};if(note.isNotEmpty())Text(note)}
 @Composable private fun LiveWebPreview(view:WebView?){
  val container=remember{FrameLayout(this)}
  DisposableEffect(container,view){
   if(view!=null){(view.parent as? ViewGroup)?.removeView(view);container.addView(view,FrameLayout.LayoutParams(-1,-1))}
   onDispose{if(view?.parent===container)container.removeView(view)}
  }
  val height=(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp*.66f).coerceIn(320f,760f).dp
  Surface(shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
   AndroidView(factory={container},modifier=Modifier.fillMaxWidth().height(height))
  }
 }
 @Composable private fun ChatToggle(title:String,desc:String,on:Boolean,avatar:Boolean=false,group:Boolean=false,enabled:Boolean=true,photoOwner:Long=0,photoId:Int=0,change:(Boolean)->Unit){
 Card(colors=CardDefaults.cardColors(containerColor=panel),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,if(on&&enabled)AmenGreen.copy(alpha=.45f) else AmenBorder)){
 Row(Modifier.fillMaxWidth().heightIn(min=56.dp).toggleable(value=on,enabled=enabled,role=Role.Switch,onValueChange=change).padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
 if(avatar)AmenAvatar(title,group,photoOwner,photoId) else Box(Modifier.size(34.dp).background((if(on)cyan else violet).copy(alpha=.10f),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Icon(amenIcon(title),contentDescription=null,tint=if(on)cyan else violet,modifier=Modifier.size(23.dp))}
 Column(Modifier.weight(1f)){Text(title,fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold);if(desc.isNotBlank())Text(desc,fontSize=12.sp,lineHeight=16.sp,color=AmenMuted)}
 Switch(on,null,enabled=enabled,modifier=Modifier.scale(.84f),colors=SwitchDefaults.colors(checkedTrackColor=Color(0xFF08AEE8),checkedThumbColor=Color.White,uncheckedTrackColor=Color(0xFF353C50),uncheckedThumbColor=AmenMuted,uncheckedBorderColor=AmenBorder,disabledCheckedTrackColor=Color(0xFF176D8D),disabledCheckedThumbColor=Color(0xFFB4E5F5),disabledUncheckedTrackColor=Color(0xFF353C50),disabledUncheckedThumbColor=AmenMuted))
 }
 }
 }
 private fun shareRootText(label:String,value:String){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT,label).putExtra(Intent.EXTRA_TEXT,value),"Выбрать получателя"))}
 private fun copyRootText(label:String,value:String){val clip=android.content.ClipData.newPlainText(label,value);if(Build.VERSION.SDK_INT>=33)clip.description.extras=android.os.PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)};(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip)}
 @Composable private fun SetupStepRow(index:Int,step:SetupStep,action:()->Unit){
 Card(onClick=action,colors=CardDefaults.cardColors(containerColor=panel),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,if(step.ready)AmenGreen.copy(alpha=.45f) else AmenBorder)){
 Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
 Box(Modifier.size(34.dp).background(if(step.ready)AmenGreen.copy(alpha=.15f) else cyan.copy(alpha=.12f),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Text(if(step.ready)"✓" else index.toString(),color=if(step.ready)AmenGreen else cyan,fontWeight=FontWeight.Bold)}
 Column(Modifier.weight(1f)){Text(step.title,fontWeight=FontWeight.SemiBold,fontSize=15.sp);Text(step.detail,color=AmenMuted,fontSize=12.sp,lineHeight=17.sp);Text(if(step.ready)"Настройка заполнена" else "Нужно настроить",fontSize=11.sp,color=if(step.ready)AmenGreen else cyan)}
 Icon(Icons.Outlined.ChevronRight,contentDescription=null,tint=cyan)
 }}
 }
 @Composable private fun ProviderCard(guide:ProviderGuide,configured:Boolean,model:String,onClick:()->Unit){
  Surface(onClick=onClick,color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,if(configured)AmenGreen.copy(alpha=.55f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
   Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Box(Modifier.size(45.dp).background(Brush.linearGradient(listOf(AmenBlue.copy(alpha=.22f),AmenViolet.copy(alpha=.25f))),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Cloud,null,tint=AmenBlue,modifier=Modifier.size(25.dp))}
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
     Text(guide.name,fontSize=16.sp,fontWeight=FontWeight.Bold)
     Text(guide.summary,color=AmenMuted,fontSize=12.sp,lineHeight=16.sp)
     Text(if(configured)"Настроено · "+model else if(guide.freeOption)"Возможна бесплатная квота · не настроено" else "Дополнительный API · не настроено",color=if(configured)AmenGreen else AmenMuted,fontSize=11.sp,lineHeight=15.sp)
    }
    Icon(Icons.Outlined.ChevronRight,null,tint=AmenBlue)
   }
  }
 }
 @Composable private fun WebModelPicker(s:Store,title:String,explicit:String,effective:String,onSelect:(String)->Unit){
  var open by remember{mutableStateOf(false)}
  LinkTile(title,(if(explicit.isBlank())"По умолчанию: " else "Выбрана: ")+WebModelChoice.label(effective).ifBlank{"Не выбрана"}){open=true}
  if(open)AlertDialog(onDismissRequest={open=false},title={Text(title)},text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())){
   TextButton(onClick={onSelect("");open=false}){Text("По умолчанию")}
   Text("ОНЛАЙН · сервер",color=AmenBlue,fontWeight=FontWeight.Bold)
   val online=WebModelChoice.configured(s)
   online.forEach{v->val ready=WebModelChoice.ready(this@MainActivity,s,v);Row(verticalAlignment=Alignment.CenterVertically){RadioButton(effective==v,{onSelect(v);open=false},enabled=ready);Column(Modifier.weight(1f)){Text(WebModelChoice.label(v),fontSize=13.sp);Text(if(ready)"Готово" else "Нужна настройка API",fontSize=11.sp,color=AmenMuted)}}}
   if(online.isEmpty())Text("Сначала настрой API-ключ и модель в разделе «Модели».",color=AmenMuted,fontSize=12.sp)
   Spacer(Modifier.height(12.dp));Text("ЛОКАЛЬНЫЕ · телефон",color=AmenViolet,fontWeight=FontWeight.Bold)
   ReplyModel.installed(this@MainActivity).forEach{v->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(effective==v.name,{onSelect(v.name);open=false});Column(Modifier.weight(1f)){Text(ModelCatalog.entries.firstOrNull{it.file==v.name}?.title?:v.name,fontSize=13.sp);Text(formatMb(v.length()),fontSize=11.sp,color=AmenMuted)}}}
  }},confirmButton={TextButton(onClick={open=false}){Text("Закрыть")}})
 }
 @Composable private fun ReplyModelPicker(title:String,explicit:String,effective:String,onSelect:(String)->Unit){
 var open by remember{mutableStateOf(false)}
 LinkTile(title,(if(explicit.isBlank())"По умолчанию: " else "Выбрана: ")+effective.ifBlank{"Не выбрана"}){open=true}
 if(open){val files=remember{ReplyModel.installed(this@MainActivity)};AlertDialog(onDismissRequest={open=false},title={Text(title)},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())){
 TextButton(onClick={onSelect("");open=false}){Text("По умолчанию")}
 files.forEach{f->TextButton(onClick={onSelect(f.name);open=false}){Text(f.name)}}
 if(files.isEmpty())Text("Нет совместимых установленных моделей. Скачай модель в разделе ИИ.")
 }},confirmButton={TextButton(onClick={open=false}){Text("Закрыть")}})}
 }
 @Composable private fun Flag(title:String,desc:String,s:Store,k:String,d:Boolean=false,enabled:Boolean=true){val stored=s.flag(k,d);var on by remember(k){mutableStateOf(stored)};LaunchedEffect(stored){on=stored};ChatToggle(title,desc,on,enabled=enabled){on=it;s.setFlag(k,it)}}
}
