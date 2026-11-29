package ru.amen.telegram

import android.content.Context
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.security.SecureRandom

internal object TdNative {
 val available:Boolean=try{System.loadLibrary("amen_td");nativeAvailable()}catch(_:UnsatisfiedLinkError){false}catch(_:SecurityException){false}
 private external fun nativeAvailable():Boolean
 external fun create():Int
 external fun send(client:Int,request:ByteArray)
 external fun receive(timeout:Double):ByteArray?
}
data class AccountState(val phase:String="idle",val detail:String="",val qr:String="",val account:String="")
object PersonalAccount {
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 private val stateMutable=MutableStateFlow(AccountState())
 val state=stateMutable.asStateFlow()
 val available get()=TdNative.available
 @Volatile private var client=0
 private var receiver:Job?=null
 private val lock=Any()
 private fun send(id:Int,request:JSONObject){TdNative.send(id,request.toString().toByteArray(Charsets.UTF_8))}
 private fun request(type:String)=JSONObject().put("@type",type)
 fun start(context:Context,s:Store){
  synchronized(lock){
   if(client!=0)return
   if(!available){stateMutable.value=AccountState("unavailable","Нативная библиотека TDLib не включена в сборку.");return}
   val apiId=s.get("td_api_id").toIntOrNull()
   val hash=runCatching{s.secret("td_api_hash")}.getOrDefault("")
   if(apiId==null||apiId<=0||!hash.matches(Regex("[a-fA-F0-9]{32}"))){stateMutable.value=AccountState("idle","Укажи собственные API ID и API Hash.");return}
   val dbKey=runCatching{s.secret("td_db_key").ifBlank{
    val data=ByteArray(32).also{SecureRandom().nextBytes(it)}
    Base64.encodeToString(data,Base64.NO_WRAP).also{s.saveSecret("td_db_key",it)}
   }}.getOrElse{stateMutable.value=AccountState("idle","Ошибка защищённого хранилища.");return}
   val app=context.applicationContext
   val root=File(app.noBackupFilesDir,"tdlib").apply{mkdirs()}
   val id=TdNative.create();if(id<=0){stateMutable.value=AccountState("idle","Не удалось создать клиент.");return}
   PersonalDirectory.reset();PersonalAvatars.begin(File(root,"files"));client=id;stateMutable.value=AccountState("starting","Подключение")
   receiver=scope.launch{
    val replies=PersonalReplies(app,s,this,{client==id&&stateMutable.value.phase=="ready"},{q->if(client==id&&stateMutable.value.phase=="ready")send(id,q)})
    try{
     send(id,request("getAuthorizationState").put("@extra","auth"))
     while(isActive&&client==id){
      val raw=TdNative.receive(1.0)?:continue
      val event=JSONObject(String(raw,Charsets.UTF_8))
      if(event.optInt("@client_id")!=id)continue
      val type=event.optString("@type")
      if(type=="updateFile"||event.optString("@extra").startsWith("avatar:")){runCatching{PersonalAvatars.event(event)};continue}
      runCatching{replies.event(event)}.onFailure{s.log("Личный аккаунт: событие автоответа пропущено") }
      if(event.optString("@extra").startsWith("personal-send:"))continue
      if(event.optString("@extra").startsWith("directory:")){PersonalDirectory.event(event){send(id,it)};continue}
      if(type=="error"){
       val extra=event.optString("@extra")
       if(extra.startsWith("auth:") || extra=="auth" || extra=="owner") {
        val message=AuthErrors.describe(event.optInt("code"),event.optString("message"))
        stateMutable.value=stateMutable.value.copy(detail=message)
       }
       continue
      }
      val auth=if(type=="updateAuthorizationState")event.optJSONObject("authorization_state") else if(type.startsWith("authorizationState"))event else null
      if(auth!=null){
       val phase=auth.optString("@type")
       if(phase=="authorizationStateWaitTdlibParameters"&&stateMutable.value.phase=="parameters")continue
       when(phase){
        "authorizationStateWaitTdlibParameters"->{
         stateMutable.value=AccountState("parameters","Инициализация TDLib")
         send(id,request("setTdlibParameters").put("use_test_dc",false)
          .put("database_directory",File(root,"db").absolutePath).put("files_directory",File(root,"files").absolutePath)
          .put("database_encryption_key",dbKey).put("use_file_database",true)
          .put("use_chat_info_database",true).put("use_message_database",false).put("use_secret_chats",false)
          .put("api_id",apiId).put("api_hash",hash).put("system_language_code","ru")
          .put("device_model",Build.MODEL.ifBlank{"Android"}).put("system_version",Build.VERSION.RELEASE)
          .put("application_version",runCatching{app.packageManager.getPackageInfo(app.packageName,0).versionName}.getOrNull()?:"0.29.0").put("@extra","auth:parameters"))
        }
        "authorizationStateWaitPhoneNumber"->stateMutable.value=AccountState("phone","Введи номер или выбери QR")
        "authorizationStateWaitCode"->stateMutable.value=AccountState("code","Введи код Telegram")
        "authorizationStateWaitPassword"->stateMutable.value=AccountState("password","Введите пароль двухэтапной проверки")
        "authorizationStateWaitOtherDeviceConfirmation"->stateMutable.value=AccountState("qr","Отсканируй на другом авторизованном устройстве",auth.optString("link"))
        "authorizationStateReady"->{if(stateMutable.value.phase!="ready"&&stateMutable.value.phase!="identifying"){stateMutable.value=AccountState("identifying","Проверка личности аккаунта");send(id,request("getMe").put("@extra","owner"))}}
        "authorizationStateClosed"->{stateMutable.value=AccountState("idle","Клиент закрыт");break}
        "authorizationStateClosing","authorizationStateLoggingOut"->stateMutable.value=AccountState("closing","Отключение")
        else->stateMutable.value=AccountState("unsupported","Дополнительная проверка Telegram: "+phase+". Пока не поддерживается.")
       }
      }else if(type=="user"&&event.optString("@extra")=="owner"){
       val name=listOf(event.optString("first_name"),event.optString("last_name")).filter{it.isNotBlank()}.joinToString(" ")
       val owner=event.optLong("id");check(owner>0){"Не удалось подтвердить аккаунт"}
       PersonalDirectory.bind(owner,AddressMetadata.usernames(event));stateMutable.value=AccountState("ready","Авторизация выполнена; личный режим доступен экспериментально.",account=name+" · ID "+owner)
       PersonalDirectory.refresh{send(id,it)}
      }else if(stateMutable.value.phase in setOf("ready","identifying","parameters","starting"))PersonalDirectory.event(event){send(id,it)}
     }
    }catch(e:CancellationException){throw e}
    catch(_:Exception){stateMutable.value=AccountState("idle","Ошибка клиента TDLib; перезапусти приложение.")}
    finally{replies.stop();synchronized(lock){if(client==id){client=0;PersonalDirectory.reset();PersonalAvatars.reset()}}}
   }
  }
 }
 private fun submit(phase:Set<String>,type:String,key:String="",value:String=""){
  synchronized(lock){
   val id=client
   if(id==0||stateMutable.value.phase !in phase)return
   val q=request(type).put("@extra","auth:"+type);if(key.isNotBlank())q.put(key,value)
   send(id,q)
  }
 }
 fun phone(value:String){if(value.matches(Regex("[+]?[0-9]{7,16}")))submit(setOf("phone"),"setAuthenticationPhoneNumber","phone_number",value)}
 fun code(value:String){if(value.isNotBlank())submit(setOf("code"),"checkAuthenticationCode","code",value)}
 fun password(value:String){if(value.isNotBlank())submit(setOf("password"),"checkAuthenticationPassword","password",value)}
 fun qr(){synchronized(lock){if(client!=0&&stateMutable.value.phase=="phone")send(client,request("requestQrCodeAuthentication").put("other_user_ids",JSONArray()).put("@extra","auth:qr"))}}
 fun close(){synchronized(lock){if(client!=0){stateMutable.value=AccountState("closing","Закрытие клиента");send(client,request("close"))}}}
 fun requestAvatar(owner:Long,photoId:Int){synchronized(lock){val id=client;if(id!=0&&stateMutable.value.phase=="ready"&&PersonalDirectory.state.value.owner==owner)PersonalAvatars.request(photoId){send(id,it)}}}
 fun refreshLists(){synchronized(lock){val id=client;if(id!=0&&stateMutable.value.phase=="ready")PersonalDirectory.refresh{send(id,it)}}}
 fun loadTopics(chat:Long,restart:Boolean){synchronized(lock){val id=client;if(id!=0&&stateMutable.value.phase=="ready")PersonalDirectory.topics(chat,restart){send(id,it)}}}
 fun logout(){synchronized(lock){if(client!=0&&stateMutable.value.phase=="ready"){stateMutable.value=AccountState("closing","Завершение сессии");PersonalMemory.sessions.clear();send(client,request("logOut"))}}}
}
