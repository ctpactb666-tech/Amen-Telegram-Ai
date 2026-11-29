package ru.amen.telegram
import android.content.Context
import java.io.File

object RootMaintenancePolicy{
 const val DAY=86400000L
 fun due(now:Long,last:Long)=now>0&&(last<=0||now<last||now-last>=DAY)
 fun expiredDiagnostic(name:String,modified:Long,now:Long)=name.matches(Regex("root-check-[A-Za-z0-9_-]+\\.txt"))&&modified>0&&now>=modified&&now-modified>=DAY
}
object RootMaintenance{
 @Synchronized fun run(context:Context,s:Store,manual:Boolean=false):String{
  if(!RootRuntime.enabled(s)||(!manual&&!s.flag("root_maintenance")))return "Обслуживание выключено"
  val now=System.currentTimeMillis()
  if(!manual&&!RootMaintenancePolicy.due(now,s.get("root_maintenance_at").toLongOrNull()?:0L))return "Сегодня уже проверено"
  var removed=0
  // Never touches model downloads, model files, WebView, credentials or databases.
  context.cacheDir.listFiles().orEmpty().filter{it.isFile&&RootMaintenancePolicy.expiredDiagnostic(it.name,it.lastModified(),now)}.forEach{if(it.delete())removed++}
  s.putDurable("root_maintenance_at",now.toString())
  val report="Проверено свободное место: "+context.filesDir.usableSpace/1048576+" МБ · удалено старых диагностических файлов: "+removed
  s.putDurable("root_maintenance_result",report)
  s.log("Root PRO: "+report)
  return report
 }
}
