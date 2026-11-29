package ru.amen.telegram

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Observe Android's default route only. Never bind around a VPN or alter radio settings. */
data class DefaultLink(val known:Boolean,val handle:Long?,val transport:String,val validated:Boolean?){
 val offline get()=known&&handle==null
}
object NetworkRecoveryPolicy{
 fun changed(previous:DefaultLink?,current:DefaultLink)=previous!=null&&previous.known&&current.known&&previous.handle!=current.handle
 fun waitMillis(previous:Long)= (previous.coerceIn(2000L,10000L)*2).coerceAtMost(10000L)
}
object NetworkRecovery{
 fun snapshot(context:Context):DefaultLink=runCatching{
  val cm=context.getSystemService(ConnectivityManager::class.java)
  val network=cm.activeNetwork
  if(network==null)DefaultLink(true,null,"Нет подключения",false)
  else{
   val cap=cm.getNetworkCapabilities(network)
   val transport=when{
    cap==null->"Сеть Android"
    cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
    cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
    cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Мобильная сеть"
    cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"Ethernet"
    else->"Другая сеть"
   }
   DefaultLink(true,network.networkHandle,transport,cap?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
  }
 }.getOrDefault(DefaultLink(false,null,"Состояние сети недоступно",null))
 fun description(context:Context):String{
  val link=snapshot(context)
  return link.transport+" · "+when(link.validated){true->"Android подтвердил интернет";false->"Интернет не подтверждён Android";null->"Проверка недоступна"}
 }
}
