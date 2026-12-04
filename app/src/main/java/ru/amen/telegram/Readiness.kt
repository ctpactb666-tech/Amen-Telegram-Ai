package ru.amen.telegram
import android.content.Context
import java.io.File
data class ReadinessItem(val title:String,val detail:String,val ok:Boolean,val destination:String?=null)
object Readiness{
 fun inspect(context:Context,s:Store):List<ReadinessItem>{
  if(ConnectionProfiles.active(s)==ConnectionProfile.WEB){
   val rows=runCatching{WebBookmarks(s).all().filter{it.enabled}}.getOrDefault(emptyList())
   val default=ReplyModel.webDefault(s)
   val chatsReady=WebReplyPolicy.selectedTargetsReady(rows.map{it.target})
   val modelsReady=rows.isNotEmpty()&&rows.all{WebModelChoice.ready(context,s,it.model.ifBlank{default})}
   val login=s.flag("web_login_confirmed")
   val live=WebBackgroundService.running
   val fresh=WebBackgroundService.fresh()
   val permissions=s.flag("consent_platform_permission")
   val error=s.get("web_background_error")
   return listOf(
    ReadinessItem("Способ подключения","Личный аккаунт Telegram Web",true,"Telegram Web без API"),
    ReadinessItem("Авторизация",if(login)"Вход подтверждался; текущая сессия проверяется отдельно" else "Подтверди вход по QR-коду или телефону",login,"Telegram Web без API"),
    ReadinessItem("Выбранные чаты",rows.size.toString()+" активных · максимум "+WebReplyPolicy.MAX_ROTATION_CHATS,chatsReady,"Чаты"),
    ReadinessItem("Модели чатов",if(modelsReady)"Онлайн или локальные модели настроены" else "Назначь доступную модель каждому чату",modelsReady,"Модели"),
    ReadinessItem("Конфиденциальность",WebPrivacyPolicy.label(WebPrivacyPolicy.mode(s)),WebPrivacyPolicy.ready(s),"Telegram Web без API"),
    ReadinessItem("Разрешение платформы",if(permissions)"Подтверждено владельцем" else "Не подтверждено",permissions,"Telegram Web без API"),
    ReadinessItem("Другие службы",if(AssistantService.running)"Останови службу бота" else "Нет конфликта",!AssistantService.running,"Telegram Web без API"),
    ReadinessItem("Расписание",if(ActivityGate.allowed(s))"Отправка разрешена по времени" else "Пауза или расписание",ActivityGate.allowed(s),"Режим активности"),
    ReadinessItem("Рабочий Web",if(fresh)"Недавняя проверка службы успешна" else if(error.isNotBlank())error else if(live)WebBackgroundService.displayStatus() else "Служба не запущена",fresh,"Фоновый Web"))
  }
  val personal=SenderPolicy.mode(s)==SenderMode.PERSONAL
  val native=runCatching{PersonalAccount.available}.getOrDefault(false)
  val phase=PersonalAccount.state.value.phase
  val credentials=(s.get("td_api_id").toIntOrNull()?:0)>0&&runCatching{s.secret("td_api_hash").matches(Regex("[a-fA-F0-9]{32}"))}.getOrDefault(false)
  val botToken=runCatching{s.secret("bot")}.getOrDefault("")
  val token=botToken.isNotBlank()
  val botConfirmed=BotConnection.confirmed(s,botToken)
  val provider=if(personal)ModelPolicy.provider(s) else "Локальная модель"
  val selected=if(personal)s.get("model_Локальная модель") else ReplyModel.botDefault(s)
  val file=File(ModelFiles.directory(context),File(selected).name)
  val valid=selected.isNotBlank()&&file.isFile&&runCatching{ModelFiles.validate(file,file.name);true}.getOrDefault(false)
  val engineReady=valid&&(!file.extension.equals("gguf",true)||runCatching{GgufEngine.available}.getOrDefault(false))
  val lists=PersonalDirectory.state.value
  val permitted=if(personal)lists.owner>0&&(lists.contacts.any{PersonalPermissions.enabled(s,lists.owner,"contact",it.id)}||lists.chats.any{p->PersonalPermissions.enabled(s,lists.owner,p.kind,p.id)&&(p.kind!="group"||p.forum==false||p.forum==true&&lists.topics.any{it.chat==p.id&&!it.closed&&!it.hidden&&PersonalPermissions.enabled(s,lists.owner,"group",p.id,it.id)})}) else runCatching{if(!token)false else ChatDirectory(s,s.secret("bot")).let{d->val entries=d.all();entries.any{p->p.topic==0L&&d.enabled(p)&&(!p.group||!p.forum||entries.any{it.id==p.id&&it.topic>0&&d.enabled(it)})}}}.getOrDefault(false)
  val transport=if(personal)native&&credentials&&phase=="ready"&&s.flag("personal_transport") else token
  return listOf(
   ReadinessItem("Способ подключения",if(personal)"Личный аккаунт TDLib" else "Telegram Business / обычный бот",true,"Отправитель"),
   ReadinessItem("Авторизация",if(personal)when{!native->"TDLib не включён в сборку";!credentials->"Нужны API ID и API Hash";phase!="ready"->"Сессия не подтверждена";!s.flag("personal_transport")->"Личный транспорт отключён";else->"Сессия подтверждена"} else if(botConfirmed)"Токен и отсутствие webhook проверялись за последние 24 часа" else if(token)"Токен сохранён; проверь доступ к Telegram" else "Нет токена",if(personal)transport else botConfirmed,"Подключение Telegram"),
   ReadinessItem("Разрешения",if(permitted)"Есть явно разрешённые чаты" else if(!personal&&s.flag("bot_private_ai"))"Личка бота включена; отдельный список групп необязателен" else "Нет доступных разрешённых чатов",permitted||(!personal&&s.flag("bot_private_ai")),if(personal)"Личные чаты Telegram" else "Чаты"),
   ReadinessItem("Автоматическая отправка",if(s.flag("auto_send"))"Общий переключатель включён" else "Выключена",s.flag("auto_send"),if(personal)"Правила ответов" else "Ответы бота"),
   ReadinessItem("Расписание",if(ActivityGate.allowed(s))"Отправка разрешена по времени" else "Пауза или закрытое окно",ActivityGate.allowed(s),"Режим активности"),
   ReadinessItem("Локальная модель",if(provider!="Локальная модель")"Выбран онлайн-провайдер; локальная генерация автоответов недоступна" else if(!valid)"Модель не выбрана или файл недействителен" else if(!engineReady)"Нет GGUF-движка" else "Файл доступен; требуется пробная генерация",provider=="Локальная модель"&&engineReady,"Модели"),
   ReadinessItem("Фоновая служба",if(AssistantService.running)"Запущена" else ServiceRecovery.lastFailure(s).ifBlank{"Остановлена"},AssistantService.running,"Главная"))
 }
}
