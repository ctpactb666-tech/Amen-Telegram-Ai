package ru.amen.telegram
/** Cache per document; only a proven missing adapter permits a second evaluation. */
internal object WebAdapterCall{
 const val MISSING="__amen_adapter_missing_v1__"
 private const val SLOT="__amen_runtime_adapter_v1__"
 fun missing(raw:String?)=raw=="\""+MISSING+"\""
 fun expression(method:String,args:String,asJson:Boolean,source:String?=null):String{
  require(method in setOf("snapshot","send","prepare","commit","inspect","navigate","diagnose","voiceRead","openSavedRoute","prepareNotice","commitNotice","confirmSent","afterSend","recoverDraft","catchUp","openReply","replyState","mediaRead","retrySavedRoute","artifactOpen","artifactChoose","artifactPickerCheck","artifactCommit","artifactConfirm","artifactVerify","documentVerify"))
  val call="a."+method+"("+args+")"
  val value=if(asJson)"JSON.stringify("+call+")" else call
  val setup=if(source==null)"" else "if(!a){a=Object.freeze(("+source+"));Object.defineProperty(window,'"+SLOT+"',{value:a,configurable:false,writable:false});}"
  return "(function(){if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/'))return null;let a=window."+SLOT+";"+setup+"if(!a)return '"+MISSING+"';return "+value+";})()"
 }
}
