package ru.amen.telegram
import org.json.JSONObject
object AddressMetadata{
 fun usernames(user:JSONObject):Set<String>{
  val names=user.optJSONObject("usernames")?.optJSONArray("active_usernames")?:return emptySet()
  return (0 until names.length()).map{AddressPolicy.normalize(names.optString(it))}.filter{it.matches(Regex("[a-z0-9_]{3,32}"))}.toSet()
 }
 fun mention(formatted:JSONObject,owner:Long,names:Set<String>):Boolean{
  if(owner<=0)return false
  val text=formatted.optString("text")
  val entities=formatted.optJSONArray("entities")?:return false
  for(i in 0 until entities.length()){
   val e=entities.optJSONObject(i)?:continue
   val start=e.optInt("offset",-1);val length=e.optInt("length",-1)
   if(start<0||length<=0||start>text.length||length>text.length-start)continue
   val type=e.optJSONObject("type")?:continue
   when(type.optString("@type")){
    "textEntityTypeMentionName"->if(type.optLong("user_id")==owner)return true
    "textEntityTypeMention"->{val value=text.substring(start,start+length);if(value.startsWith("@")&&AddressPolicy.normalize(value.drop(1)) in names)return true}
   }
  }
  return false
 }
 fun replyId(message:JSONObject,chat:Long):Long{
  val reply=message.optJSONObject("reply_to")?:return 0
  if(reply.optString("@type")!="messageReplyToMessage"||reply.optLong("chat_id")!=chat)return 0
  return reply.optLong("message_id").coerceAtLeast(0)
 }
}
