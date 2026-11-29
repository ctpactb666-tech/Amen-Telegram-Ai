package ru.amen.telegram
import android.content.Context
import java.io.File
object ReplyModel {
 fun choose(override:String,default:String,legacy:String)=override.ifBlank{default.ifBlank{legacy}}
 fun botDefault(s:Store)=choose("",s.get("bot_reply_model"),legacy(s))
 fun webDefault(s:Store)=choose("",s.get("web_reply_model"),legacy(s))
 private fun legacy(s:Store)=if(ModelPolicy.provider(s)=="Локальная модель")s.get("model_Локальная модель") else ""
 fun validName(name:String)=name.isNotBlank()&&name==File(name).name&&(name.endsWith(".task",true)||name.endsWith(".gguf",true))
 fun ready(context:Context,name:String)=validName(name)&&File(context.filesDir,"models/"+name).let{it.isFile&&it.length()>0}&&(!name.endsWith(".gguf",true)||GgufEngine.available)
 fun installed(context:Context)=ModelFiles.list(context).filter{ready(context,it.name)}
}
