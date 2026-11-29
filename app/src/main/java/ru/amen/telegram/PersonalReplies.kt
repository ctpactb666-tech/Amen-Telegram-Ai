package ru.amen.telegram

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.coroutines.*
import java.util.UUID

/** Only acts on newly delivered text in explicitly permitted chats. */
class PersonalReplies(private val context:Context,private val s:Store,private val scope:CoroutineScope,
 private val ready:()->Boolean,private val transmit:(JSONObject)->Unit){
 private val seen=LinkedHashSet<Pair<Long,Long>>()
 private val pending=mutableMapOf<String,Pair<Long,Long>>()
 private val pendingTime=mutableMapOf<String,Long>()
 private val outgoing=mutableSetOf<Pair<Long,Long>>()
 private val ownerMessages=LinkedHashSet<Triple<Long,Long,Long>>()
 private fun observeOwn(m:JSONObject){
  val owner=PersonalDirectory.state.value.owner
  val sender=m.optJSONObject("sender_id")?:return
  if(owner<=0||!m.optBoolean("is_outgoing")||sender.optString("@type")!="messageSenderUser"||sender.optLong("user_id")!=owner)return
  val chat=m.optLong("chat_id");val mid=m.optLong("id");if(chat==0L||mid<=0)return
  val peer=PersonalDirectory.state.value.chats.find{it.id==chat}?:return
  val topic=topic(m,peer.forum)?:return
  ownerMessages.add(Triple(chat,topic,mid));while(ownerMessages.size>1024)ownerMessages.remove(ownerMessages.first())
 }
 private var work:Job?=null
 private var enabledSince=0L
 private var serviceEpoch=-1L
 private var globalLast=0L
 private var connected=false
 private fun enabled()=ready()&&connected&&AssistantService.personalRunning&&s.flag("personal_transport")&&s.flag("auto_send")&&ActivityGate.allowed(s)&&SenderPolicy.mode(s)==SenderMode.PERSONAL
 @Synchronized fun event(e:JSONObject){
  val type=e.optString("@type")
  if(ready()&&(type=="updateNewMessage"||type=="updateMessageSendSucceeded"))e.optJSONObject("message")?.let{observeOwn(it)}
  if(type=="updateConnectionState"){
   connected=e.optJSONObject("state")?.optString("@type")=="connectionStateReady"
   if(!connected){enabledSince=0;work?.cancel()}
   return
  }
  val tag=e.optString("@extra")
  if(tag.startsWith("personal-send:")){
   pendingTime.remove(tag)
   val p=pending.remove(tag)?:return
   if(type=="message"){
    val id=e.optLong("id")
    if(id!=0L&&!e.isNull("sending_state")){outgoing.add(p.first to id);if(outgoing.size>256)outgoing.remove(outgoing.first())}
    if(e.isNull("sending_state"))s.log("Личный аккаунт: сообщение принято Telegram")
    else s.log("Личный аккаунт: сообщение поставлено на отправку")
   }else if(type=="error")s.log("Личный аккаунт: отправка отклонена, код "+e.optInt("code"))
   return
  }
  if(type=="updateMessageSendSucceeded"||type=="updateMessageSendFailed"){
   val m=e.optJSONObject("message")?:return
   val key=m.optLong("chat_id") to e.optLong("old_message_id")
   if(outgoing.remove(key))s.log(if(type=="updateMessageSendSucceeded")"Личный аккаунт: доставка подтверждена" else "Личный аккаунт: отправка не удалась; без повтора")
   return
  }
  if(type=="updateNewMessage"&&ready()){
   val m=e.optJSONObject("message")
   if(m!=null&&!m.optBoolean("is_outgoing")){
    val content=m.optJSONObject("content");val sender=m.optJSONObject("sender_id")
    if(content?.optString("@type")=="messageText"&&content.optJSONObject("text")?.optString("text")?.trim()==LocalReplyProtocol.FORGET&&sender?.optString("@type")=="messageSenderUser"){
     val owner=PersonalDirectory.state.value.owner;val uid=sender.optLong("user_id");val chat=m.optLong("chat_id")
     val peer=PersonalDirectory.state.value.chats.find{it.id==chat};val topic=topic(m,peer?.forum)
     if(owner>0&&uid>0&&topic!=null)PersonalMemory.sessions.forget(ConversationKey(owner,chat,topic,uid))
     return
    }
   }
  }
  if(type=="updateNewMessage"&&ready()){
   val own=e.optJSONObject("message")
   if(own!=null&&own.optBoolean("is_outgoing")){
    val owner=PersonalDirectory.state.value.owner;val chat=own.optLong("chat_id");val mid=own.optLong("id");val date=own.optLong("date")*1000L;val now=System.currentTimeMillis()
    if(owner>0&&chat!=0L&&mid>0&&date>0&&date<=now+1000L&&now-date<=30000L&&(chat to mid) !in outgoing)s.put("personal_manual_"+owner+"_"+chat,now.toString())
    return
   }
  }
  if(!enabled()){enabledSince=0;work?.cancel();return}
  val epoch=AssistantService.runEpoch
  if(serviceEpoch!=epoch){serviceEpoch=epoch;enabledSince=0;work?.cancel()}
  if(enabledSince==0L){enabledSince=AssistantService.personalStartedAt.coerceAtLeast(System.currentTimeMillis()-1000L)}
  if(type!="updateNewMessage")return
  val m=e.optJSONObject("message")?:return
  val chat=m.optLong("chat_id");val mid=m.optLong("id")
  val owner=PersonalDirectory.state.value.owner
  if(owner<=0||chat==0L||mid<=0)return
  val stamp=m.optLong("date")*1000L
  val now=System.currentTimeMillis()
  if(stamp<enabledSince-1000L||stamp>now+1000L||now-stamp>30000L)return
  val peer=PersonalDirectory.state.value.chats.find{it.id==chat}?:return
  val topic=topic(m,peer.forum)?:return
  val pauseKey="personal_manual_"+owner+"_"+chat
  if(m.optBoolean("is_outgoing"))return
  val sender=m.optJSONObject("sender_id")?:return
  if(sender.optString("@type")!="messageSenderUser")return
  val uid=sender.optLong("user_id")
  if(uid<=0||uid==owner||!PersonalDirectory.isRegularUser(uid))return
  if(m.optBoolean("is_channel_post")||m.optLong("via_bot_user_id")!=0L||m.optLong("sender_business_bot_user_id")!=0L||m.optJSONObject("forward_info")!=null)return
  val content=m.optJSONObject("content")?:return
  if(content.optString("@type")!="messageText")return
  val formatted=content.optJSONObject("text")?:return
  val text=formatted.optString("text")
  val memoryKey=ConversationKey(owner,chat,topic,uid)
  val key=chat to mid
  if(!seen.add(key))return
  if(seen.size>1024)seen.remove(seen.first())
  if(!permitted(owner,peer,topic,uid))return
  val hello=if(s.flag("personal_greetings",true))GreetingPolicy.reply(text) else null
  val help=text.trim()==LocalReplyProtocol.HELP&&s.flag("personal_local_ai")
  val contextQuery=if(s.flag("personal_local_ai")&&s.flag("personal_context",false))LocalReplyProtocol.contextQuery(text) else null
  val query=if(s.flag("personal_local_ai"))LocalReplyProtocol.query(text)?:contextQuery else null
  fun addressTrigger():AddressTrigger?{
   if(peer.kind!="group"||!s.flag("personal_address",false)||text.isBlank()||text.length>1000||text.startsWith("/")||m.optJSONObject("forward_info")!=null)return null
   val signals=AddressSignals(AddressMetadata.mention(formatted,owner,PersonalDirectory.usernames()),
    Triple(chat,topic,AddressMetadata.replyId(m,chat)) in ownerMessages,
    AddressPolicy.byName(text,s.get("aliases_"+owner)),AddressPolicy.question(text))
   val flags=AddressTrigger.entries.filter{s.flag("address_"+it.name,false)}.toSet()
   return AddressPolicy.choose(signals,flags)
  }
  val addressed=if(hello==null&&!help&&query==null)addressTrigger() else null
  if(hello==null&&!help&&query==null&&addressed==null)return
  val interval=if(addressed!=null)120000L else if(hello!=null)60000L else 5000L
  val lastKey="personal_last_"+owner+"_"+chat+"_"+topic
  fun stillAllowed():Boolean{
   val t=System.currentTimeMillis()
   return enabled()&&AssistantService.runEpoch==epoch&&PersonalDirectory.state.value.owner==owner&&permitted(owner,peer,topic,uid)&&
    t-stamp<=30000L&&t>=stamp-1000L&&t-globalLast>=2000L&&
    ReplyPolicy.eligible(t,stamp,s.get(lastKey).toLongOrNull()?:0,s.get(pauseKey).toLongOrNull()?:0,true,true,true,interval)&&
    (if(addressed!=null)addressTrigger()==addressed else if(hello!=null)s.flag("personal_greetings",true) else s.flag("personal_local_ai"))&&
    (contextQuery==null||s.flag("personal_context",false))
  }
  val expired=pendingTime.filterValues{now-it>120000L}.keys.toList();expired.forEach{pendingTime.remove(it);pending.remove(it)}
  if(!stillAllowed()||pending.size>=20)return
  if(hello!=null||help||addressed!=null){
   val response=if(hello!=null)"Amen AI: "+hello else if(help)LocalReplyProtocol.PERSONAL_NOTICE else AddressPolicy.acknowledgment(s.flag("personal_local_ai")&&ModelPolicy.provider(s)=="Локальная модель",s.flag("personal_context",false))
   dispatch(owner,chat,mid,topic,response,lastKey,::stillAllowed)
   return
  }
  if(work?.isActive==true||ModelPolicy.provider(s)!="Локальная модель"||query==null)return
  val snapshot=if(contextQuery!=null)PersonalMemory.sessions.snapshot(memoryKey) else null
  work=scope.launch(Dispatchers.IO){
   val answer=try{Api.localReply(context,s,query,snapshot?.context.orEmpty())}catch(e:CancellationException){throw e}catch(_:Exception){s.log("Личный аккаунт: локальная модель не ответила");return@launch}
   synchronized(this@PersonalReplies){
    if(!isActive)return@launch
    val sent=dispatch(owner,chat,mid,topic,answer,lastKey){stillAllowed()&&ModelPolicy.provider(s)=="Локальная модель"&&(snapshot==null||PersonalMemory.sessions.current(snapshot))}
    if(sent&&snapshot!=null&&s.flag("personal_context",false))PersonalMemory.sessions.remember(memoryKey,snapshot,query,answer)
   }
  }
 }
 private fun permitted(owner:Long,peer:PersonalPeer,topic:Long,uid:Long):Boolean{
  val current=PersonalDirectory.state.value.chats.find{it.id==peer.id}?:return false
  if(!PersonalDirectory.ownerIsSender(peer.id,owner))return false
  return when(current.kind){
   "private"->current.userId==uid&&(
    PersonalPermissions.enabled(s,owner,"private",peer.id)||
    (PersonalDirectory.state.value.contacts.any{it.id==uid}&&PersonalPermissions.enabled(s,owner,"contact",uid)))
   "group"->PersonalPermissions.groupAllowed(s,owner,peer.id,current.forum,topic)&&
    (current.forum!=true||PersonalDirectory.state.value.topics.any{it.chat==peer.id&&it.id==topic&&!it.closed&&!it.hidden})
   else->false
  }
 }
 private fun dispatch(owner:Long,chat:Long,mid:Long,topic:Long,text:String,lastKey:String,check:()->Boolean):Boolean{
  if(text.isBlank()||!check()||pending.size>=20)return false
  val tag="personal-send:"+UUID.randomUUID()
  val request=PersonalSendPolicy.request(chat,mid,topic,LocalReplyProtocol.disclose(text),tag)
  val now=System.currentTimeMillis()
  s.putDurable(lastKey,now.toString());globalLast=now
  if(!enabled())return false
  pending[tag]=chat to mid;pendingTime[tag]=now
  transmit(request)
  return true
 }
 @Synchronized fun stop(){PersonalMemory.sessions.clear();work?.cancel();work=null;enabledSince=0;connected=false;pending.clear();pendingTime.clear();outgoing.clear();ownerMessages.clear();seen.clear()}
 private fun topic(m:JSONObject,forum:Boolean?):Long?{
  if(forum==null)return null
  val t=m.optJSONObject("topic_id")
  if(!forum)return if(t==null)0L else null
  if(t?.optString("@type")!="messageTopicForum")return null
  return t.optLong("forum_topic_id").takeIf{it>0}
 }
}
object PersonalSendPolicy{
 fun request(chat:Long,mid:Long,topic:Long,text:String,tag:String):JSONObject{
  require(chat!=0L&&mid>0&&topic>=0&&text.isNotBlank())
  val formatted=JSONObject().put("@type","formattedText").put("text",text.take(3500)).put("entities",JSONArray())
  val r=JSONObject().put("@type","sendMessage").put("@extra",tag).put("chat_id",chat)
   .put("reply_to",JSONObject().put("@type","inputMessageReplyToMessage").put("message_id",mid))
   .put("options",JSONObject().put("@type","messageSendOptions").put("paid_message_star_count",0).put("allow_paid_broadcast",false))
   .put("input_message_content",JSONObject().put("@type","inputMessageText").put("text",formatted).put("clear_draft",false))
  if(topic>0)r.put("topic_id",JSONObject().put("@type","messageTopicForum").put("forum_topic_id",topic))
  return r
 }
}
