package ru.amen.telegram

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.json.JSONArray

data class PersonalPeer(val id:Long,val label:String,val kind:String,val forum:Boolean?=null,val userId:Long=0,val photoId:Int=0)
data class PersonalTopic(val chat:Long,val id:Long,val label:String,val closed:Boolean,val hidden:Boolean)
data class PersonalLists(val owner:Long=0,val contacts:List<PersonalPeer> = emptyList(),val chats:List<PersonalPeer> = emptyList(),
 val topics:List<PersonalTopic> = emptyList(),val note:String="",val mainDone:Boolean=false,val archiveDone:Boolean=false,val loadingTopics:Set<Long> = emptySet(),val loadedTopics:Set<Long> = emptySet())
object PersonalPermissions{
 private fun key(owner:Long,kind:String,id:Long,topic:Long=0)="personal_allow_${owner}_${kind}_${id}_${topic}"
 fun enabled(s:Store,owner:Long,kind:String,id:Long,topic:Long=0)=owner>0&&id!=0L&&s.flag(key(owner,kind,id,topic))
 fun set(s:Store,owner:Long,kind:String,id:Long,topic:Long=0,value:Boolean){
  require(owner>0&&id!=0L&&kind in setOf("contact","private","group"))
  require(topic>=0&&(topic==0L||kind=="group"));s.setFlag(key(owner,kind,id,topic),value)
 }
 fun groupAllowed(s:Store,owner:Long,chat:Long,forum:Boolean?,topic:Long):Boolean=
  forum!=null&&enabled(s,owner,"group",chat)&&(!forum||(topic>0&&enabled(s,owner,"group",chat,topic)))
}
object PersonalDirectory{
 private val mutable=MutableStateFlow(PersonalLists())
 val state=mutable.asStateFlow()
 private val chats=mutableMapOf<Long,PersonalPeer>()
 private val users=mutableMapOf<Long,PersonalPeer>()
 private val supergroups=mutableMapOf<Long,Boolean?>()
 private val chatSuper=mutableMapOf<Long,Long>()
 private val chatBasic=mutableMapOf<Long,Long>()
 private val basicMember=mutableMapOf<Long,Boolean>()
 private val excludedSuper=mutableSetOf<Long>()
 private val pendingChat=mutableSetOf<Long>()
 private val candidates=mutableMapOf<Long,PersonalPeer>()
 private val senders=mutableMapOf<Long,Long>()
 private val contactIds=mutableSetOf<Long>()
 private val topicMap=mutableMapOf<Pair<Long,Long>,PersonalTopic>()
 private data class Cursor(val date:Int=0,val message:Long=0,val topic:Long=0)
 private val cursors=mutableMapOf<Long,Cursor>()
 private val topicBusy=mutableSetOf<Long>()
 private val topicDone=mutableSetOf<Long>()
 private val loading=mutableSetOf<String>()
 private val pendingUsers=ArrayDeque<Long>()
 private var userBusy=false
 private var owner=0L
 private var ownerNames=emptySet<String>()
 @Synchronized fun usernames()=ownerNames
 private var mainDone=false
 private var archiveDone=false
 private var note=""
 private fun publish(){
  mutable.value=PersonalLists(owner,contactIds.mapNotNull{users[it]}.filter{it.id!=owner}.sortedBy{it.label.lowercase()},
   chats.values.filter{it.userId!=owner}.sortedBy{it.label.lowercase()},topicMap.values.sortedWith(compareBy({it.chat},{it.id})),note,mainDone,archiveDone,topicBusy.toSet(),topicDone.toSet())
 }
 @Synchronized fun reset(){owner=0;ownerNames=emptySet();chats.clear();users.clear();supergroups.clear();chatSuper.clear();chatBasic.clear();basicMember.clear();excludedSuper.clear();pendingChat.clear();candidates.clear();senders.clear();contactIds.clear();topicMap.clear();cursors.clear();topicBusy.clear();topicDone.clear();loading.clear();pendingUsers.clear();userBusy=false;mainDone=false;archiveDone=false;note="";publish()}
 @Synchronized fun bind(id:Long,names:Set<String> = emptySet()){if(id<=0)return;if(owner!=0L&&owner!=id)reset();owner=id;ownerNames=names;publish()}
 private fun req(type:String,tag:String)=JSONObject().put("@type",type).put("@extra","directory:"+tag)
 private fun load(list:String,send:(JSONObject)->Unit){
  if(owner==0L||list in loading||(list=="main"&&mainDone)||(list=="archive"&&archiveDone))return
  loading.add(list)
  send(req("loadChats","load:"+list).put("chat_list",JSONObject().put("@type",if(list=="main")"chatListMain" else "chatListArchive")).put("limit",100))
 }
 @Synchronized fun refresh(send:(JSONObject)->Unit){
  if(owner==0L)return
  mainDone=false;archiveDone=false;note="Запрашиваются контакты, открытые и закрытые группы, архив"
  chatSuper.values.toSet().forEach{sid->send(req("getSupergroup","super:"+sid).put("supergroup_id",sid))}
  chatBasic.values.toSet().forEach{bid->send(req("getBasicGroup","basic:"+bid).put("basic_group_id",bid))}
  if(loading.add("contacts"))send(req("getContacts","contacts"))
  load("main",send);load("archive",send);publish()
 }
 @Synchronized fun more(list:String,send:(JSONObject)->Unit){if(list in setOf("main","archive"))load(list,send)}
 @Synchronized fun topics(chat:Long,restart:Boolean,send:(JSONObject)->Unit){
  if(owner==0L||chats[chat]?.forum!=true||chat in topicBusy)return
  if(restart){cursors.remove(chat);topicDone.remove(chat);topicMap.keys.removeAll{it.first==chat}}
  if(chat in topicDone)return
  val c=cursors[chat]?:Cursor()
  topicBusy.add(chat)
  send(req("getForumTopics","topics:"+chat).put("chat_id",chat).put("query","").put("offset_date",c.date).put("offset_message_id",c.message).put("offset_forum_topic_id",c.topic).put("limit",100))
  note="Загрузка топиков";publish()
 }
 private fun nextUser(send:(JSONObject)->Unit){
  if(userBusy||pendingUsers.isEmpty())return
  val id=pendingUsers.removeFirst();userBusy=true;send(req("getUser","contact:"+id).put("user_id",id))
 }
 private fun addUser(u:JSONObject){
  val id=u.optLong("id");if(id<=0)return
  if(id==owner)ownerNames=AddressMetadata.usernames(u)
  if(u.optJSONObject("type")?.optString("@type")!="userTypeRegular"){users.remove(id);return}
  val name=listOf(u.optString("first_name"),u.optString("last_name")).filter{it.isNotBlank()}.joinToString(" ")
  users[id]=PersonalPeer(id,name.ifBlank{id.toString()},"contact",userId=id,photoId=photoId(u.optJSONObject("profile_photo")))
 }
 @Synchronized fun isRegularUser(id:Long)=users.containsKey(id)
 @Synchronized fun ownerIsSender(chat:Long,owner:Long)=senders[chat]?.let{it==0L||it==owner}==true
 private fun updateSender(id:Long,info:JSONObject?){senders[id]=if(info==null)0L else if(info.optString("@type")=="messageSenderUser")info.optLong("user_id",-1L) else -1L}
 private fun photoId(photo:JSONObject?)=photo?.optJSONObject("small")?.optInt("id")?.coerceAtLeast(0)?:0
 private fun fetchChat(id:Long,send:(JSONObject)->Unit){if(id!=0L&&id !in candidates&&id !in chats&&pendingChat.add(id))send(req("getChat","chat:"+id).put("chat_id",id))}
 private fun addChat(c:JSONObject,send:(JSONObject)->Unit){
  val id=c.optLong("id");if(id==0L)return
 updateSender(id,c.optJSONObject("message_sender_id"))
  val t=c.optJSONObject("type")?:return
  val label=c.optString("title").ifBlank{id.toString()}
  val photo=photoId(c.optJSONObject("photo"))
  when(t.optString("@type")){
   "chatTypePrivate"->{val uid=t.optLong("user_id");if(uid>0)chats[id]=PersonalPeer(id,label,"private",false,userId=uid,photoId=photo)}
   "chatTypeBasicGroup"->{val bid=t.optLong("basic_group_id");if(bid<=0)return;chatBasic[id]=bid;val peer=PersonalPeer(id,label,"group",false,photoId=photo);candidates[id]=peer;if(basicMember[bid]==true)chats[id]=peer else if(!basicMember.containsKey(bid))send(req("getBasicGroup","basic:"+bid).put("basic_group_id",bid))}
   "chatTypeSupergroup"->{
    if(t.optBoolean("is_channel"))return
    val sid=t.optLong("supergroup_id");if(sid<=0)return
    chatSuper[id]=sid
    val peer=PersonalPeer(id,label,"group",supergroups[sid],photoId=photo);candidates[id]=peer
    if(!supergroups.containsKey(sid)){supergroups[sid]=null;send(req("getSupergroup","super:"+sid).put("supergroup_id",sid))}
    if(sid !in excludedSuper&&supergroups[sid]!=null)chats[id]=peer else chats.remove(id)
   }
  }
 }
 private fun member(status:JSONObject?):Boolean=when(status?.optString("@type")){"chatMemberStatusCreator"->status?.optBoolean("is_member",true)==true;"chatMemberStatusAdministrator","chatMemberStatusMember"->true;"chatMemberStatusRestricted"->status?.optBoolean("is_member")==true;else->false}
 private fun addBasic(g:JSONObject){val bid=g.optLong("id");if(bid<=0)return;val allowed=g.optBoolean("is_active",true)&&member(g.optJSONObject("status"));basicMember[bid]=allowed;chatBasic.filterValues{it==bid}.keys.forEach{id->if(allowed)candidates[id]?.let{chats[id]=it} else chats.remove(id)}}
 private fun addSuper(g:JSONObject){
  val sid=g.optLong("id");if(sid<=0)return
  if(g.optBoolean("is_channel")||g.optBoolean("is_broadcast_group")||!member(g.optJSONObject("status"))){
   excludedSuper.add(sid);chatSuper.filterValues{it==sid}.keys.forEach{chats.remove(it)};supergroups[sid]=null;return
  }
  excludedSuper.remove(sid);val forum=g.optBoolean("is_forum");supergroups[sid]=forum
  chatSuper.filterValues{it==sid}.keys.forEach{id->(candidates[id]?:chats[id])?.let{chats[id]=it.copy(forum=forum)}}
 }
 @Synchronized fun event(e:JSONObject,send:(JSONObject)->Unit){
  val type=e.optString("@type");val tag=e.optString("@extra")
  if(!tag.startsWith("directory:")&&type !in setOf("updateNewChat","updateChatMessageSender","updateChatPhoto","updateChatTitle","updateSupergroup","updateBasicGroup","updateChatAddedToList","updateChatPosition","updateUser","updateForumTopic","updateForumTopicInfo","updateForumTopicDeleted"))return
  // Only metadata is projected; message content and last_message are never stored.
  when(type){
   "updateNewChat"->e.optJSONObject("chat")?.let{addChat(it,send)}
   "updateChatAddedToList","updateChatPosition"->fetchChat(e.optLong("chat_id"),send)
   "updateBasicGroup"->e.optJSONObject("basic_group")?.let{addBasic(it)}
   "updateChatMessageSender"->updateSender(e.optLong("chat_id"),e.optJSONObject("message_sender_id"))
   "updateChatPhoto"->{val id=e.optLong("chat_id");chats[id]?.let{chats[id]=it.copy(photoId=photoId(e.optJSONObject("photo")))};candidates[id]?.let{candidates[id]=it.copy(photoId=photoId(e.optJSONObject("photo")))}}
   "updateChatTitle"->{val id=e.optLong("chat_id");chats[id]?.let{chats[id]=it.copy(label=e.optString("title"))};candidates[id]?.let{candidates[id]=it.copy(label=e.optString("title"))}}
   "updateSupergroup"->e.optJSONObject("supergroup")?.let{addSuper(it)}
   "updateUser"->e.optJSONObject("user")?.let{addUser(it)}
   "updateForumTopic","updateForumTopicInfo"->{val info=e.optJSONObject("info")?:e.optJSONObject("forum_topic_info");if(info!=null)addTopic(info,e.optLong("chat_id"))}
   "updateForumTopicDeleted"->{topicMap.remove(e.optLong("chat_id") to e.optLong("forum_topic_id"))}
  }
  if(tag.startsWith("directory:")){
   val action=tag.removePrefix("directory:")
   when{
    action=="contacts"->{loading.remove("contacts");if(type=="users"){
     val ids=e.optJSONArray("user_ids")?:JSONArray();contactIds.clear()
     for(i in 0 until ids.length()){val id=ids.optLong(i);if(id>0&&id!=owner){contactIds.add(id);if(id !in users&&id !in pendingUsers)pendingUsers.addLast(id)}}
     nextUser(send);note="Контакты получены; загрузка имён"
    }else note="Не удалось получить контакты"}
    action.startsWith("contact:")->{userBusy=false;if(type=="user")addUser(e);nextUser(send)}
    action.startsWith("super:")&&type=="supergroup"->addSuper(e)
    action.startsWith("basic:")&&type=="basicGroup"->addBasic(e)
    action.startsWith("chat:")->{action.substringAfter(":").toLongOrNull()?.let{pendingChat.remove(it)};if(type=="chat")addChat(e,send)}
    action.startsWith("load:")->{
     val list=action.substringAfter(':');loading.remove(list)
     if(type=="ok"){note="Получена порция чатов";load(list,send)}
     else if(type=="error"&&e.optInt("code")==404){if(list=="main")mainDone=true else archiveDone=true;note="Список чатов загружен"}
     else note="Ошибка загрузки "+list+"; можно повторить"
    }
    action.startsWith("topics:")->{
     val id=action.substringAfter(':').toLongOrNull()?:return;topicBusy.remove(id)
     if(type=="forumTopics"){
      val topics=e.optJSONArray("topics")?:JSONArray()
      for(i in 0 until topics.length())topics.optJSONObject(i)?.optJSONObject("info")?.let{addTopic(it,id)}
      val old=cursors[id]?:Cursor()
      val next=Cursor(e.optInt("next_offset_date"),e.optLong("next_offset_message_id"),e.optLong("next_offset_forum_topic_id"))
      if(topics.length()==0||next==old||next==Cursor())topicDone.add(id) else cursors[id]=next
      note=if(id in topicDone)"Все доступные топики получены" else "Загрузка следующей страницы топиков"
      if(id !in topicDone)this.topics(id,false,send)
     }else note="Не удалось получить топики; проверь версию TDLib"
    }
   }
  }
  if(owner>0)publish()
 }
 private fun addTopic(info:JSONObject,fallback:Long){
  val chat=info.optLong("chat_id",fallback);val id=info.optLong("forum_topic_id")
  if(chat==0L||id<=0||chats[chat]?.forum!=true)return
  topicMap[chat to id]=PersonalTopic(chat,id,info.optString("name").ifBlank{"Топик #"+id},info.optBoolean("is_closed"),info.optBoolean("is_hidden"))
 }
}
