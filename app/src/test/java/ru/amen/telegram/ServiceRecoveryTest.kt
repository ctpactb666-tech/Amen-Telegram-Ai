package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ServiceRecoveryTest{
 private val h="ab".repeat(32)
 @Test fun requiresOptInAndMatchingBot(){
  assertTrue(ServiceRecoveryPolicy.permitted(true,true,false,false,h,h))
  assertFalse(ServiceRecoveryPolicy.permitted(false,true,false,false,h,h))
  assertFalse(ServiceRecoveryPolicy.permitted(true,false,false,false,h,h))
  assertFalse(ServiceRecoveryPolicy.permitted(true,true,true,false,h,h))
  assertFalse(ServiceRecoveryPolicy.permitted(true,true,false,true,h,h))
  assertFalse(ServiceRecoveryPolicy.permitted(true,true,false,false,h,"cd".repeat(32)))
  assertFalse(ServiceRecoveryPolicy.permitted(true,true,false,false,"",""))
 }
 @Test fun retryBoundaries(){
  assertTrue(ServiceRecoveryPolicy.terminalHttp(409));assertTrue(ServiceRecoveryPolicy.terminalHttp(401))
  assertFalse(ServiceRecoveryPolicy.terminalHttp(429));assertFalse(ServiceRecoveryPolicy.terminalHttp(503))
  assertEquals(2000L,ServiceRecoveryPolicy.nextDelay(1000))
  assertEquals(60000L,ServiceRecoveryPolicy.nextDelay(60000))
 }
}
