package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject

/** Per-participant, per-topic consent, only for the current Web session. */
internal class WebGroupDialogue(private val s:Store,private val run:String){
 private val members=mutableMapOf<WebReplyPolicy.Target,MutableSet<String>>()
 private val declined=mutableMapOf<WebReplyPolicy.Target,MutableSet<String>>()
 private val helpUntil=mutableMapOf<Pair<WebReplyPolicy.Target,String>,Long>()
 fun clear(){members.clear();helpUntil.clear()}
 fun clearHelp(){helpUntil.clear()}
 private fun noticeKey(t:WebReplyPolicy.Target,model:String):String {
  val config=WebModelChoice.consentConfig(s,model)?:return "web_notice_v5_local_"+t.peer+"_"+t.topic
  val digest=java.security.MessageDigest.getInstance("SHA-256").digest(config.toByteArray(Charsets.UTF_8)).joinToString(""){ "%02x".format(it.toInt() and 255) }
  return "web_notice_v5_"+t.peer+"_"+t.topic+"_"+digest
 }
 fun invitePending(t:WebReplyPolicy.Target,model:String)=t.valid()&&WebChatRules(s).get(t).openConversation()&&WebInvitationRun.due(run,s.get(noticeKey(t,model)),false,System.currentTimeMillis())&&s.flag("web_auto_invite",true)
 fun markAttempt(t:WebReplyPolicy.Target,model:String){s.putDurable(noticeKey(t,model),WebInvitationRun.state(run,"attempted:"+System.currentTimeMillis()))}
 fun markSubmitted(t:WebReplyPolicy.Target,model:String){s.putDurable(noticeKey(t,model),WebInvitationRun.state(run,"submitted:"+System.currentTimeMillis()))}
 private fun referenceKey(t:WebReplyPolicy.Target,model:String)=noticeKey(t,model)+"_mid"
 fun rememberNotice(t:WebReplyPolicy.Target,model:String,mid:String,stamp:Long){
  if(!t.valid()||!mid.matches(Regex("[1-9][0-9]{0,18}"))||stamp<WebInvitationRun.since(run))return
  val key=referenceKey(t,model)
  if(stamp>0L&&stamp<=System.currentTimeMillis()/1000L+1L){
   val value=WebInvitationRun.state(run,mid+":"+stamp)
   if(s.get(key+"_observed")!=value)s.putDurable(key+"_observed",value)
  }
  val ref=WebInvitationRun.state(run,mid)
  if(s.get(key)!=ref)s.putDurable(key,ref)
 }
 private fun noticeStamp(t:WebReplyPolicy.Target,model:String):Long{
  val pair=WebInvitationRun.read(run,s.get(referenceKey(t,model)+"_observed")).split(':',limit=2)
  return if(pair.size==2&&pair[0]==noticeRef(t,model))pair[1].toLongOrNull()?:0L else 0L
 }
 private fun noticeRef(t:WebReplyPolicy.Target,model:String)=WebInvitationRun.read(run,s.get(referenceKey(t,model))).takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))}.orEmpty()
 fun hasMember(t:WebReplyPolicy.Target,sender:String)=sender in (members[t]?:emptySet<String>())
 fun settings(t:WebReplyPolicy.Target?,model:String,online:WebOnlineSession,privateVisit:Boolean=true):String{
  if(t==null)return "null"
  val rule=WebChatRules(s).get(t)
  val cloud=WebModelChoice.cloudNotice(s,model)
  if(!t.peer.startsWith("-"))return JSONObject().put("ignoredIds",JSONArray(IgnoredBotPolicy.ids(s).toList())).put("documentEnabled",rule.readDocuments&&rule.openConversation()&&ReplyModel.validName(model)).put("mediaEnabled",VisionTools.enabled(s,model)&&rule.openConversation()).put("mediaGranted",online.mediaGranted(s,t,"private",model)).put("privateInvite",privateVisit&&invitePending(t,model)).put("cloudNotice",cloud).put("noticeRef",noticeRef(t,model)).put("noticeStamp",noticeStamp(t,model)).put("noticeSince",WebInvitationRun.since(run)).put("cloudGranted",online.granted(s,t,"private",model)).toString()
  return JSONObject().put("ignoredIds",JSONArray(IgnoredBotPolicy.ids(s).toList())).put("documentEnabled",rule.readDocuments&&rule.openConversation()&&ReplyModel.validName(model)).put("mediaEnabled",VisionTools.enabled(s,model)&&rule.openConversation()).put("mediaMembers",JSONArray((members[t]?:emptySet<String>()).filter{online.mediaGranted(s,t,it,model)})).put("cloudNotice",cloud).put("noticeRef",noticeRef(t,model)).put("noticeStamp",noticeStamp(t,model)).put("noticeSince",WebInvitationRun.since(run)).put("enabled",s.flag("web_group_dialog",false)&&rule.openConversation())
   .put("scmHelp",rule.allowScm()&&LearnedManuals(s).scmAvailable())
   .put("scmPublic",LearnedManuals(s).scmPublic())
   .put("manualRules",LearnedManuals(s).publicRules(rule::selected))
   .put("declined",JSONArray((declined[t]?:emptySet<String>()).toList()))
   .put("scmFollowup",JSONArray(helpUntil.filter{it.key.first==t&&it.value>android.os.SystemClock.elapsedRealtime()}.keys.map{it.second}))
   .put("members",JSONArray((members[t]?:emptySet<String>()).toList()))
   .put("cloudMembers",JSONArray((members[t]?:emptySet<String>()).filter{online.granted(s,t,it,model)}))
   .put("archiveMembers",JSONArray((members[t]?:emptySet<String>()).filter{online.archiveGranted(s,t,it,model)}))
   .put("name",s.get("web_address_name","Иван Амен, Иван, Ваня, Вань, Ванёк"))
   .put("username",s.get("web_address_username",""))
   .put("nameEnabled",s.flag("web_address_name_enabled",true))
   .put("mention",s.flag("web_address_mention",true))
   .put("reply",s.flag("web_address_reply",true))
   .put("question",s.flag("web_address_question",false))
   .put("greeting",s.flag("web_address_greeting",false))
   .put("conversation",s.flag("web_address_conversation",true)).toString()
 }
 private fun id(command:String)=command.substringAfter(':').substringBefore(':').takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))&&it !in IgnoredBotPolicy.ids(s)}
 fun isControl(command:String)=command.startsWith("@join:")||command.startsWith("@joincloud:")||command.startsWith("@leave:")||command.startsWith("@invite:")
 fun control(t:WebReplyPolicy.Target,command:String):String?{
  if(!t.peer.startsWith("-"))return null
  val id=id(command)?:return null
  if(command.startsWith("@invite:"))return null
  if(command.startsWith("@leave:")){members[t]?.remove(id);declined.getOrPut(t){mutableSetOf()}.add(id);helpUntil.remove(t to id);return "Ответы AI для тебя отключены, память этой беседы очищается. Если захочешь вернуться, напиши «Хочу пообщаться»."}
  if(!s.flag("web_group_dialog",false)||!WebChatRules(s).get(t).openConversation())return "Обычные ответы в этой группе пока выключены."
  val set=members.getOrPut(t){mutableSetOf()}
  if(set.size>=200&&id !in set)return "Лимит участников текущего сеанса достигнут."
  set.add(id);declined[t]?.remove(id)
  return "Отлично, давай общаться! 😊"
 }
 fun scmAnswer(t:WebReplyPolicy.Target,command:String):String? {
  if(!t.peer.startsWith("-")||!command.matches(Regex("@scm:[1-9][0-9]{0,18}:[a-z]+")))return null
  val who=id(command)?:return null
  if(who in (declined[t]?:emptySet<String>()))return null
  if(!WebChatRules(s).get(t).allowScm())return null
  val answer=LearnedManuals(s).scmAnswer(command.substringAfterLast(':'),hasMember(t,who))?:return null
  val now=android.os.SystemClock.elapsedRealtime()
  helpUntil.entries.removeAll{it.value<=now}
  if(helpUntil.size>=200&&!helpUntil.containsKey(t to who))helpUntil.remove(helpUntil.keys.first())
  if(command.endsWith(":admin"))helpUntil.remove(t to who) else helpUntil[t to who]=now+120000L
  return answer
 }
 fun manualAnswer(t:WebReplyPolicy.Target,command:String):String?{
  if(!t.peer.startsWith("-")||!command.startsWith("@manual:"))return null
  val parts=command.split(':',limit=4)
  if(parts.size!=4||parts[3].length>500)return null
  val who=id(command)?:return null
  if(who in (declined[t]?:emptySet<String>()))return null
  if(!WebChatRules(s).get(t).selected(parts[2].substringBefore('.')))return null
  return if(AssistancePolicy.blocked(parts[3]))AssistancePolicy.REDIRECT else LearnedManuals(s).publicAnswer(parts[2],parts[3])?.let(AssistancePolicy::filter)
 }
 fun query(t:WebReplyPolicy.Target,command:String):String?{
  if(!command.startsWith("@group:")||!s.flag("web_group_dialog",false)||!t.peer.startsWith("-")||!WebChatRules(s).get(t).openConversation())return null
  val id=id(command)?:return null
  if(id !in (members[t]?:emptySet<String>()))return null
  return command.substringAfter(':').substringAfter(':').takeIf{it.isNotBlank()&&it.length<=500}
 }
}
