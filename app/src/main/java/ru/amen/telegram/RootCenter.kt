package ru.amen.telegram
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import java.io.File
import java.security.MessageDigest

object RootCenterPolicy{
 fun threads(value:Int,cores:Int)=value.coerceIn(1,minOf(4,cores.coerceAtLeast(1)))
 fun temporary(name:String)=name.matches(Regex("(download|import)-[A-Za-z0-9_-]+\\.part"))
}
object RootCenter{
 private fun requireAccess(s:Store){check(RootRuntime.enabled(s)){"Активируй Root PRO и подтверди Root"}}
 private fun read(path:String)=runCatching{File(path).bufferedReader().use{it.readLine()?.take(200)}}.getOrNull()
 fun report(context:Context,s:Store):String{
  requireAccess(s)
  val v=ResourceMonitor(context).sample()
  val cm=context.getSystemService(ConnectivityManager::class.java)
  val net=cm.activeNetwork
  val cap=net?.let{cm.getNetworkCapabilities(it)}
  val links=net?.let{cm.getLinkProperties(it)}
  val cores=Runtime.getRuntime().availableProcessors()
  val cpu=(0 until minOf(cores,64)).mapNotNull{i->read("/sys/devices/system/cpu/cpu"+i+"/cpufreq/scaling_cur_freq")?.toLongOrNull()?.let{"CPU "+i+": "+it/1000+" МГц"}}
  val swap=runCatching{File("/proc/meminfo").useLines{lines->lines.filter{it.startsWith("SwapTotal:")||it.startsWith("SwapFree:")}.toList().joinToString("; ")}}.getOrDefault("Нет доступа")
  return listOf("Ядро: "+System.getProperty("os.version"),"Ядра доступны: "+cores,"Частоты: "+cpu.joinToString("; ").ifBlank{"Недоступны прошивкой"},"SWAP: "+swap,"ZRAM: "+(read("/sys/block/zram0/disksize")?.let{it+" байт"}?:"Нет данных"),"ОЗУ свободно: "+v.availableRam/1048576+" МБ","Батарея: "+(v.batteryPercent?.toString()?:"?")+"%","Температура батареи: "+(v.batteryTempC?.toString()?:"?")+" °C","Сеть: "+when{cap==null->"нет";cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN";cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi";cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"мобильная";else->"другая"},"Проверенный интернет: "+(cap?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true),"DNS серверов: "+(links?.dnsServers?.size?:0),"Служба: "+if(AssistantService.running)"активна" else "остановлена").joinToString("\n")
 }
 fun probeTelegram(s:Store):String{
  requireAccess(s)
  val hosts=listOf("https://api.telegram.org/","https://web.telegram.org/k/")
  return hosts.joinToString("\n"){url->
   val connection=java.net.URL(url).openConnection() as javax.net.ssl.HttpsURLConnection
   val started=SystemClock.elapsedRealtime()
   try{connection.instanceFollowRedirects=false;connection.connectTimeout=5000;connection.readTimeout=5000;connection.requestMethod="HEAD"
    val code=connection.responseCode
    java.net.URL(url).host+": HTTP "+code+" · "+(SystemClock.elapsedRealtime()-started)+" мс (доступность HTTPS, не авторизация)"
   }catch(e:java.net.UnknownHostException){java.net.URL(url).host+": ошибка DNS"}
   catch(e:javax.net.ssl.SSLException){java.net.URL(url).host+": ошибка TLS"}
   catch(e:Exception){java.net.URL(url).host+": соединение не подтверждено"}
   finally{connection.disconnect()}
  }
 }
 private data class CoreTicks(val total:Long,val idle:Long)
 private fun coreTicks():Map<Int,CoreTicks> = runCatching{
  File("/proc/stat").useLines{lines->lines.mapNotNull{line->
   val parts=line.trim().split(Regex("\\s+"))
   val id=parts.firstOrNull()?.removePrefix("cpu")?.toIntOrNull()?:return@mapNotNull null
   if(!parts[0].startsWith("cpu")||id !in 0..255||parts.size<5)return@mapNotNull null
   val ticks=parts.drop(1).take(8).map{it.toLongOrNull()?:return@mapNotNull null}
   id to CoreTicks(ticks.sum(),ticks[3]+(ticks.getOrNull(4)?:0L))
  }.toMap()}
 }.getOrDefault(emptyMap())
 fun coreReport(s:Store):String{
  requireAccess(s)
  val before=coreTicks();Thread.sleep(350);val after=coreTicks()
  val rows=after.toSortedMap().mapNotNull{(id,end)->
   val start=before[id]?:return@mapNotNull null
   val total=end.total-start.total;val idle=end.idle-start.idle
   if(total<=0||idle<0||idle>total)null else "CPU "+id+": "+((total-idle)*100/total)+"%"
  }
  return if(rows.isEmpty())"Прошивка не предоставляет статистику каждого ядра обычному процессу. Доступна общая нагрузка Amen в разделе ресурсов." else rows.joinToString("\n")+"\nСнимок общей нагрузки ядер, не только Amen."
 }
 fun hashModel(context:Context,s:Store,name:String):String{
  requireAccess(s);require(ReplyModel.validName(name))
  val file=File(ModelFiles.directory(context),name);ModelFiles.validate(file,name)
  val hash=MessageDigest.getInstance("SHA-256")
  file.inputStream().use{input->val buf=ByteArray(131072);while(true){val n=input.read(buf);if(n<0)break;hash.update(buf,0,n)}}
  return name+"\nSHA-256: "+hash.digest().joinToString(""){"%02x".format(it.toInt() and 255)}+"\nСверь с контрольной суммой источника."
 }
 fun clean(context:Context,s:Store):String{
  requireAccess(s);check(!AssistantService.running){"Останови службу"}
  val cutoff=System.currentTimeMillis()-86400000L
  val rows=ModelFiles.directory(context).listFiles().orEmpty().filter{it.isFile&&RootCenterPolicy.temporary(it.name)&&it.lastModified()<cutoff}
  var bytes=0L;var n=0
  rows.forEach{f->val size=f.length();if(f.delete()){bytes+=size;n++}}
  return "Удалено временных файлов: "+n+" · "+bytes/1024+" КиБ. Модели и данные не затронуты."
 }
}
