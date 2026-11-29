package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class RootWatchdogTest{
 @Test fun thresholdAndDeduplication(){
  assertFalse(WatchdogPolicy.overdue(0,900000))
  assertFalse(WatchdogPolicy.overdue(1000,120999))
  assertTrue(WatchdogPolicy.overdue(1000,121000))
  assertFalse(WatchdogPolicy.shouldNotify(false,1000,121000,0))
  assertFalse(WatchdogPolicy.shouldNotify(true,1000,121000,1000))
  assertTrue(WatchdogPolicy.shouldNotify(true,1000,121000,0))
 }
}
