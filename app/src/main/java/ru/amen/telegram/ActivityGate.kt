package ru.amen.telegram
import java.time.Instant
import java.time.ZoneId
object ActivityGate{
 fun allowed(s:Store,now:Long=System.currentTimeMillis()):Boolean{
  val local=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
  val config=s.schedule()
  return ActivityWindow.permits(local.hour*60+local.minute,config.enabled,ActivityWindow.parse(config.from),ActivityWindow.parse(config.to),now,config.pause)
 }
 fun pauseUntil(s:Store)=s.get("activity_pause_until").toLongOrNull()?:0L
 fun pause(s:Store,minutes:Int){require(minutes in 1..1440);s.putDurable("activity_pause_until",(System.currentTimeMillis()+minutes*60000L).toString())}
 fun resume(s:Store){s.putDurable("activity_pause_until","0")}
}
