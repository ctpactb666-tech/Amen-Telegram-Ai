package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
class LicenseStatsTest{
 @Test fun calendarAndTotals(){
  val today=LocalDate.of(2026,11,29)
  assertEquals(0L,LicenseStatsPolicy.start(0,today,ZoneOffset.UTC))
  assertEquals(LocalDate.of(2026,11,23).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),LicenseStatsPolicy.start(7,today,ZoneOffset.UTC))
  assertEquals(30L,LicenseStats(3,2).estimatedTon)
  assertEquals(5L,LicenseStats(3,2).total)
  assertEquals("period_days,paid,free,total,estimated_ton\n7,3,2,5,30\n",LicenseStatsPolicy.csv(7,LicenseStats(3,2)))
 }
}
