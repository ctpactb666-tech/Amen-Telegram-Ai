package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class CabinetSessionTest{
 @Test fun expiryAndExplicitLock(){
  val s=CabinetSession()
  assertFalse(s.allowed(1000,false,true))
  s.unlock(1000)
  assertTrue(s.allowed(1000,false,true))
  assertTrue(s.allowed(300999,false,true))
  assertFalse(s.allowed(301000,false,true))
  s.lock()
  assertFalse(s.allowed(2000,false,true))
 }
 @Test fun needsSecureUnlockedDevice(){
  val s=CabinetSession();s.unlock(1000)
  assertFalse(s.allowed(1000,true,true))
  assertFalse(s.allowed(1000,false,false))
  assertFalse(s.allowed(999,false,true))
 }
}
