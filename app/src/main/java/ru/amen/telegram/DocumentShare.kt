package ru.amen.telegram
import android.content.Intent
import android.net.Uri
import android.os.Build
internal object DocumentShare{
 val types=setOf("application/pdf","text/plain","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.openxmlformats-officedocument.presentationml.presentation")
 fun allowed(action:String?,type:String?,scheme:String?,authority:String?)=action==Intent.ACTION_SEND&&type in types&&scheme=="content"&&!authority.isNullOrBlank()
 @Suppress("DEPRECATION")
 fun incoming(intent:Intent?):Uri?{
  if(intent==null||intent.action!=Intent.ACTION_SEND)return null
  return runCatching{
   val uri=if(Build.VERSION.SDK_INT>=33)intent.getParcelableExtra(Intent.EXTRA_STREAM,Uri::class.java) else intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
   uri?.takeIf{allowed(intent.action,intent.type,it.scheme,it.authority)}
  }.getOrNull()
 }
}
