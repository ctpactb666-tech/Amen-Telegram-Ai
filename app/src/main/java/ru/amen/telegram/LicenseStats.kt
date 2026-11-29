package ru.amen.telegram
import java.time.LocalDate
import java.time.ZoneId

data class LicenseStats(val paid:Long,val free:Long){
 val total get()=paid+free
 val estimatedTon get()=paid*10L
}
object LicenseStatsPolicy{
 fun start(days:Int,today:LocalDate=LocalDate.now(),zone:ZoneId=ZoneId.systemDefault()):Long{
  require(days in listOf(0,7,30,90))
  return if(days==0)0L else today.minusDays(days.toLong()-1).atStartOfDay(zone).toInstant().toEpochMilli()
 }
 fun csv(days:Int,stats:LicenseStats):String="period_days,paid,free,total,estimated_ton\n"+days+","+stats.paid+","+stats.free+","+stats.total+","+stats.estimatedTon+"\n"
}
