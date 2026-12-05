package ru.amen.telegram
import org.json.JSONObject
import org.json.JSONArray
internal data class ChatRule(val mode:String="general",val topics:String="",val manuals:Set<String> = emptySet(),val custom:Boolean=false,val documents:Boolean=false,val images:Boolean=false,val autoSendDocuments:Boolean=false,val autoImageModel:String="",val readDocuments:Boolean=false){
 fun valid()=mode in listOf("general","scm","clients","custom")&&topics.length<=800&&manuals.size<=30&&(autoImageModel.isBlank()||AutoImagePolicy.validModel(autoImageModel))
 fun selected(id:String)=when{mode=="blocked"->false;custom->id in manuals;mode=="scm"->id=="scm";mode=="clients"->id!="scm";else->true}
 fun allowScm()=if(mode=="scm")selected("scm") else mode=="general"&&selected("scm")||mode=="custom"&&selected("scm")
 fun openConversation()=mode!="scm"&&mode!="blocked"
 fun canAutoSendDocument()=documents&&autoSendDocuments&&openConversation()
 fun canAutoImage()=images&&openConversation()&&AutoImagePolicy.validModel(autoImageModel)
 fun terms()=topics.split(',', ';','\n').map{ManualMatch.normalize(it)}.filter{it.length>=3}.distinct().take(30)
 fun matches(text:String):Boolean{
  if(mode=="general")return true
  if(!openConversation())return false
  val t=ManualMatch.normalize(text)
  val choices=terms().ifEmpty{if(mode=="clients")listOf("компьют","ноутбук","windows","виндовс","телефон","програм","ошиб","интернет","ремонт","настро","помощ","привет","здравствуйте","спасибо") else emptyList()}
  return choices.any{t.contains(it)}
 }
 fun welcome()=if(mode=="clients")"Я AI-помощник Ивана. Могу помочь, пока он не ответил. Напиши, что случилось, какое у тебя устройство и какую ошибку видишь." else "Отлично, давай общаться! 😊"
 fun instruction()=when(mode){
  "clients"->"Режим поддержки клиентов. Представляйся как AI помощник Ивана, а не Иван. Не утверждай, что Иван отсутствует, если его статус неизвестен. Уточни проблему, устройство и ошибку. Не обещай заказ, цену, сроки или доступ к устройству. Тематика: "+topics
  "custom"->"Режим тематической поддержки. Разрешённые темы владельца: "+topics+". Не уходи за их пределы."
  else->"Свободная беседа в разрешённом чате."
 }
}
internal class WebChatRules(private val s:Store){
 companion object{internal fun invalidRule()=ChatRule(mode="blocked",custom=true)}
 private fun key(t:WebReplyPolicy.Target)="web_chat_rule_"+t.peer+"_"+t.topic
 fun get(t:WebReplyPolicy.Target):ChatRule=runCatching{
  val o=JSONObject(s.get(key(t),"{}"));val a=o.optJSONArray("manuals")?:JSONArray()
  ChatRule(o.optString("mode","general"),o.optString("topics"),(0 until a.length()).map{a.getString(it)}.toSet(),o.optBoolean("custom"),o.optBoolean("documents"),o.optBoolean("images"),o.optBoolean("autoSendDocuments"),o.optString("autoImageModel"),o.optBoolean("readDocuments")).takeIf{it.valid()}?:invalidRule()
 }.getOrElse{invalidRule()}
 fun save(t:WebReplyPolicy.Target,r:ChatRule){
  require(t.valid()&&r.valid())
  if(!r.readDocuments||!r.openConversation())WebDocumentInbox.revoke(s,t)
  s.putDurable(key(t),JSONObject().put("mode",r.mode).put("topics",r.topics).put("manuals",JSONArray(r.manuals.toList())).put("custom",r.custom).put("documents",r.documents).put("images",r.images).put("autoSendDocuments",r.autoSendDocuments).put("autoImageModel",r.autoImageModel).put("readDocuments",r.readDocuments).toString())
 }
 fun remove(t:WebReplyPolicy.Target){s.putDurable(key(t),"{}")}
}
