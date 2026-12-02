package ru.amen.telegram
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
import java.util.Locale
/** Optional personal-use public forecast. Never transmits conversation text or Telegram identifiers. */
internal object WeatherReply{
 data class City(val title:String,val lat:Double,val lon:Double)
 private val cities=listOf(
  City("Москва",55.7558,37.6173) to listOf("москве","москва","москву"),
  City("Санкт-Петербург",59.9343,30.3351) to listOf("петербурге","петербург","питере","питер","санкт-петербурге","санкт-петербург"),
  City("Казань",55.7961,49.1064) to listOf("казани","казань"),
  City("Екатеринбург",56.8389,60.6057) to listOf("екатеринбурге","екатеринбург"),
  City("Новосибирск",55.0084,82.9357) to listOf("новосибирске","новосибирск"),
  City("Минск",53.9006,27.5590) to listOf("минске","минск"),
  City("Амстердам",52.3676,4.9041) to listOf("амстердаме","амстердам"),
  City("Лондон",51.5072,-0.1276) to listOf("лондоне","лондон"),
  City("Берлин",52.5200,13.4050) to listOf("берлине","берлин")
 )
 fun requested(text:String)=Regex("""(?iu)\bпогод[ауыое]\b""").containsMatchIn(text)&&!Regex("""(?iu)\b(реферат|история|прошл[а-я]+|почему|объясни|климат)\b""").containsMatchIn(text)
 fun city(text:String):City?{
  val words=text.lowercase(Locale.ROOT).split(Regex("""[^\p{L}\-]+""")).toSet()
  return cities.filter{(_,aliases)->aliases.any{it in words}}.singleOrNull()?.first
 }
 fun answer(s:Store,text:String):String?{
  if(!requested(text))return null
  if(!s.flag("web_weather",false))return "У меня пока не включён источник актуальной погоды. Не хочу выдумывать прогноз."
  if(Regex("""(?iu)\b(завтра|послезавтра|недел[юеи])\b""").containsMatchIn(text))return "Пока могу проверить текущую погоду, а не прогноз на будущие дни."
  val c=city(text)?:return "Уточни город. Пока доступны Москва, Санкт-Петербург, Казань, Екатеринбург, Новосибирск, Минск, Амстердам, Лондон и Берлин."
  return runCatching{
   val url=URL("https://api.open-meteo.com/v1/forecast?latitude="+c.lat+"&longitude="+c.lon+"&current=temperature_2m,apparent_temperature,weather_code&timezone=auto")
   val conn=(url.openConnection() as HttpsURLConnection).apply{connectTimeout=6000;readTimeout=6000;instanceFollowRedirects=false}
   try{
    check(conn.responseCode==200)
    val raw=conn.inputStream.bufferedReader().use{it.readText().take(16384)}
    val current=JSONObject(raw).getJSONObject("current")
    val temperature=current.getDouble("temperature_2m");val feels=current.getDouble("apparent_temperature")
    check(temperature.isFinite()&&feels.isFinite())
    val condition=when(current.getInt("weather_code")){0->"ясно";1,2->"переменная облачность";3->"пасмурно";45,48->"туман";51,53,55,56,57->"морось";61,63,65,66,67,80,81,82->"дождь";71,73,75,77,85,86->"снег";95,96,99->"гроза";else->"условия не уточнены"}
    c.title+": "+String.format(Locale.ROOT,"%+.1f °C",temperature)+", "+condition+", ощущается как "+String.format(Locale.ROOT,"%+.1f °C",feels)+". Данные Open-Meteo: https://open-meteo.com/"
   }finally{conn.disconnect()}
  }.getOrElse{"Не удалось получить свежую погоду для "+c.title+". Попробуй позже."}
 }
}
