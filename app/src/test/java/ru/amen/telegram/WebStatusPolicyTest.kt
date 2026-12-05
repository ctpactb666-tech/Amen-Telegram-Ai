package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebStatusPolicyTest{
 @Test fun distinguishesStoppedAndError(){
  assertEquals(WebStatusPhase.STOPPED,WebStatusPolicy.phase(false,false,true,false,false,false))
  assertEquals(WebStatusPhase.ERROR,WebStatusPolicy.phase(false,false,true,false,false,true))
 }
 @Test fun pauseAndRecoveryTakePrecedenceOverFreshness(){
  assertEquals(WebStatusPhase.PAUSED,WebStatusPolicy.phase(true,true,false,true,true,false))
  assertEquals(WebStatusPhase.OFFLINE,WebStatusPolicy.phase(true,true,true,true,true,false))
  assertEquals(WebStatusPhase.RECOVERING,WebStatusPolicy.phase(true,true,true,true,false,false))
 }
 @Test fun onlyFreshCheckIsActive(){
  assertEquals(WebStatusPhase.CONNECTING,WebStatusPolicy.phase(true,false,true,false,false,false))
  assertEquals(WebStatusPhase.ACTIVE,WebStatusPolicy.phase(true,true,true,false,false,false))
 }
}
