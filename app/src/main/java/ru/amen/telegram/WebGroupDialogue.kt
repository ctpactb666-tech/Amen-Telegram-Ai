package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject

/** Per-participant, per-topic consent, only for the current Web session. */
internal class WebGroupDialogue(private val s:Store){
 private val members=mutableMapOf<WebReplyPolicy.Target,MutableSet<String>>()
 fun clear(){members.clear()}
 private fun noticeKey(t:WebReplyPolicy.Target)="web_notice_v1_"+t.peer+"_"+t.topic
 fun invitePending(t:WebReplyPolicy.Target)=t.valid()&&s.get(noticeKey(t)).isBlank()&&s.flag("web_auto_invite",true)
 fun markAttempt(t:WebReplyPolicy.Target){s.putDurable(noticeKey(t),"attempted")}
 fun markSubmitted(t:WebReplyPolicy.Target){s.putDurable(noticeKey(t),"submitted")}
 fun settings(t:WebReplyPolicy.Target?):String{
  if(t==null)return "null"
  if(!t.peer.startsWith("-"))return JSONObject().put("privateInvite",invitePending(t)).toString()
  return JSONObject().put("enabled",s.flag("web_group_dialog",false))
   .put("members",JSONArray((members[t]?:emptySet<String>()).toList()))
   .put("name",s.get("web_address_name","Иван Амен, Иван, Ваня, Вань, Ванёк"))
   .put("username",s.get("web_address_username",""))
   .put("nameEnabled",s.flag("web_address_name_enabled",true))
   .put("mention",s.flag("web_address_mention",true))
   .put("reply",s.flag("web_address_reply",true))
   .put("question",s.flag("web_address_question",false))
   .put("greeting",s.flag("web_address_greeting",false))
   .put("conversation",s.flag("web_address_conversation",false)).toString()
 }
 private fun id(command:String)=command.substringAfter(':').substringBefore(':').takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))}
 fun isControl(command:String)=command.startsWith("@join:")||command.startsWith("@leave:")
 fun control(t:WebReplyPolicy.Target,command:String):String?{
  if(!t.peer.startsWith("-"))return null
  val id=id(command)?:return null
  if(command.startsWith("@leave:")){members[t]?.remove(id);return "Локальные ответы на твои сообщения отключены."}
  if(!s.flag("web_group_dialog",false))return "Обычные ответы в этой группе пока выключены."
  val set=members.getOrPut(t){mutableSetOf()}
  if(set.size>=200&&id !in set)return "Лимит участников текущего сеанса достигнут."
  set.add(id)
  return "Спасибо, согласие принято! Теперь могу отвечать на твои сообщения в этом топике. Для отказа напиши «Отключить ответы ИИ»."
 }
 fun query(t:WebReplyPolicy.Target,command:String):String?{
  if(!command.startsWith("@group:")||!s.flag("web_group_dialog",false)||!t.peer.startsWith("-"))return null
  val id=id(command)?:return null
  if(id !in (members[t]?:emptySet<String>()))return null
  return command.substringAfter(':').substringAfter(':').takeIf{it.isNotBlank()&&it.length<=500}
 }
}
