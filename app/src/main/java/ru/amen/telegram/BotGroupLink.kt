package ru.amen.telegram
import java.net.URI
data class BotGroupTarget(val chat:String,val topic:Long?=null)
object BotGroupLink {
 private fun positive(s:String):Long?=s.takeIf{it.matches(Regex("[1-9][0-9]{0,17}"))}?.toLongOrNull()
 fun parse(raw:String):BotGroupTarget? {
  val value=raw.trim()
  if(value.length>512)return null
  if(value.matches(Regex("-[1-9][0-9]{0,17}")))return BotGroupTarget(value)
  if(value.matches(Regex("@[A-Za-z][A-Za-z0-9_]{3,31}")))return BotGroupTarget(value)
  val uri=runCatching{URI(if(value.startsWith("t.me/"))"https://"+value else value)}.getOrNull()?:return null
  if(uri.scheme!="https"||uri.host!="t.me"||uri.userInfo!=null||uri.port!=-1||uri.rawFragment!=null)return null
  val parts=uri.rawPath.orEmpty().trim('/').split('/')
  val privateLink=parts.firstOrNull()=="c"
  val prefix=if(privateLink)2 else 1
  if(parts.size !in (prefix+1)..(prefix+2))return null
  val chat=if(privateLink){
   val id=positive(parts[1])?:return null
   if(id>999999999999L)return null
   (-1000000000000L-id).toString()
  }else{
   val username=parts[0]
   if(!username.matches(Regex("[A-Za-z][A-Za-z0-9_]{3,31}")))return null
   "@"+username
  }
  if(positive(parts.last())==null)return null
  val query=uri.rawQuery.orEmpty().split('&').filter{it.isNotBlank()}
  if(query.any{it.substringBefore('=')=="comment"})return null
  val threads=query.filter{it.substringBefore('=')=="thread"}
  if(threads.size>1)return null
  val pathTopic=if(parts.size==prefix+2)positive(parts[prefix])?:return null else null
  val queryTopic=if(threads.isNotEmpty())positive(threads.single().substringAfter('=',""))?:return null else null
  if(pathTopic!=null&&queryTopic!=null&&pathTopic!=queryTopic)return null
  return BotGroupTarget(chat,pathTopic?:queryTopic)
 }
 fun member(status:String,isMember:Boolean)=status in listOf("creator","administrator","member")||status=="restricted"&&isMember
 fun topic(forum:Boolean,thread:Long?,isTopic:Boolean):Long?=when{
  !forum->0L
  thread!=null->thread.takeIf{it>0}
  !isTopic->1L
  else->null
 }
}
