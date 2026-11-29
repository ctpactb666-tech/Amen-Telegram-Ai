package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class RootRuntimeTest{
 @Test fun requiresLicenseAndUserChoice(){
  assertTrue(RootRuntimePolicy.enabled(true,true,1L))
  assertFalse(RootRuntimePolicy.enabled(false,true,1L))
  assertFalse(RootRuntimePolicy.enabled(true,false,1L))
  assertFalse(RootRuntimePolicy.enabled(true,true,0L))
 }
 @Test fun bootRequiresPreviouslyRunningService(){
  assertTrue(RootRuntimePolicy.boot(true,true,true))
  assertFalse(RootRuntimePolicy.boot(true,true,false))
  assertFalse(RootRuntimePolicy.boot(false,true,true))
 }
 @Test fun wakeProtection(){
  assertTrue(RootRuntimePolicy.wake(true,true,false,true,false,0))
  assertFalse(RootRuntimePolicy.wake(true,true,true,true,false,0))
  assertFalse(RootRuntimePolicy.wake(true,true,false,false,false,0))
  assertFalse(RootRuntimePolicy.wake(true,true,false,true,true,0))
  assertFalse(RootRuntimePolicy.wake(true,true,false,true,false,2))
 }
}
