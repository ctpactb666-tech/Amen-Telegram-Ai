package ru.amen.telegram
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import org.json.JSONObject

internal object BotDocumentPolicy{
 const val MAX_BYTES=8*1024*1024L
 fun validSize(n:Long)=n in 1..MAX_BYTES
 fun fresh(stamp:Long,now:Long)=stamp>0L&&stamp<=now+1000L&&now-stamp<=WebReplyPolicy.MAX_RESPONSE_AGE_MS
 fun senderAllowed(chat:Long,user:Long,privateChat:Boolean,bot:Boolean,forwarded:Boolean)=
  chat!=0L&&user>0L&&!bot&&!forwarded&&(if(privateChat)chat>0&&user==chat else chat<0)
 fun question(caption:String,username:String):String?{
  val m=Regex("^/amen_doc(?:@([A-Za-z0-9_]{3,32}))?\\s+([\\s\\S]+)$").matchEntire(caption.trim())?:return null
  val addressed=m.groupValues[1]
  if(addressed.isNotBlank()&&(username.isBlank()||!addressed.equals(username,true)))return null
  return m.groupValues[2].trim().takeIf{it.isNotBlank()&&it.length<=500}
 }
 fun validPath(path:String)=path.length in 1..512&&path.split('/').all{it.matches(Regex("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,127}"))&&!it.contains("..")}
}

/** Only official Bot API downloads; no external redirects, no public cache, no local file persistence. */
internal object BotDocumentReader{
 fun read(token:String,fileId:String,kind:String,declaredSize:Long,allowed:()->Boolean):DocumentText.Result{
  require(BotConnectionPolicy.validFormat(token)&&fileId.matches(Regex("[A-Za-z0-9_-]{1,512}"))&&BotDocumentPolicy.validSize(declaredSize))
  require(kind in listOf("txt","docx","xlsx","pptx"))
  check(allowed())
  val info=Api.telegram(token,"getFile",JSONObject().put("file_id",fileId)).getJSONObject("result")
  val path=info.optString("file_path")
  require(BotDocumentPolicy.validPath(path)&&info.optLong("file_size",declaredSize)==declaredSize)
  check(allowed())
  val connection=URL("https://api.telegram.org/file/bot"+token+"/"+path).openConnection() as HttpsURLConnection
  val started=android.os.SystemClock.elapsedRealtime()
  try{
   connection.instanceFollowRedirects=false;connection.connectTimeout=12000;connection.readTimeout=12000
   check(connection.responseCode==200){"Telegram не предоставил файл"}
   val length=connection.contentLengthLong
   require(length<0||length==declaredSize)
   val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
   connection.inputStream.use{input->
    while(true){
     check(allowed()&&android.os.SystemClock.elapsedRealtime()-started<=45000L){"Загрузка остановлена"}
     val n=input.read(buffer);if(n<0)break;if(n==0)continue
     require(n<=declaredSize-out.size()){"Размер файла изменился"}
     out.write(buffer,0,n)
    }
   }
   require(out.size().toLong()==declaredSize)
   check(allowed())
   return DocumentText.extract(ByteArrayInputStream(out.toByteArray()),kind)
  }finally{connection.disconnect()}
 }
}
