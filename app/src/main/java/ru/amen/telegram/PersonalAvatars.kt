package ru.amen.telegram

import java.io.File
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Only small profile photos, requested by the chat UI. No external URL or message media. */
object PersonalAvatars {
 private val mutable=MutableStateFlow<Map<Int,String>>(emptyMap())
 val paths=mutable.asStateFlow()
 private val requests=LinkedHashMap<Int,Long>()
 private var root:File?=null
 @Synchronized fun begin(directory:File){reset();root=directory.canonicalFile}
 @Synchronized fun reset(){root=null;requests.clear();mutable.value=emptyMap()}
 @Synchronized fun request(id:Int,send:(JSONObject)->Unit){
  if(id<=0||root==null)return
  val cached=mutable.value[id]
  if(cached!=null){if(File(cached).isFile)return;mutable.value=mutable.value-id}
  val now=android.os.SystemClock.elapsedRealtime()
  if(requests[id]?.let{now-it<60000L}==true)return
  // Bound requests to visible page, and concurrent downloads.
  if(requests.values.count{now-it<30000L}>=8)return
  requests[id]=now
  while(requests.size>128)requests.remove(requests.keys.first())
  send(JSONObject().put("@type","downloadFile").put("@extra","avatar:"+id).put("file_id",id).put("priority",4).put("offset",0).put("limit",0).put("synchronous",false))
 }
 @Synchronized fun event(e:JSONObject){
  val type=e.optString("@type")
  val f=if(type=="updateFile")e.optJSONObject("file") else if(type=="file")e else null
  if(f==null)return
  val id=f.optInt("id")
  if(id !in requests)return
  val local=f.optJSONObject("local")?:return
  if(!local.optBoolean("is_downloading_completed"))return
  val path=local.optString("path")
  val base=root?:return
  val safe=runCatching{File(path).canonicalFile}.getOrNull()?:return
  if(path.isBlank()||!safe.path.startsWith(base.path+File.separator)||!safe.isFile||safe.length() !in 1L..524288L)return
  requests.remove(id)
  val next=LinkedHashMap(mutable.value);next[id]=safe.path
  while(next.size>128)next.remove(next.keys.first())
  mutable.value=next
 }
}
