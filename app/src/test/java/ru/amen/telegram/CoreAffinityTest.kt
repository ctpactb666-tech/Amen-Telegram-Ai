package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class CoreAffinityTest{
 private val cpus=setOf(2,3,5,6)
 private val f=mapOf(2 to 1000L,3 to 1000L,5 to 2000L,6 to 3000L,0 to 999L)
 @Test fun permittedCoresOnly(){
  assertArrayEquals(intArrayOf(2,3),CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.EFFICIENT,cpus,f))
  assertArrayEquals(intArrayOf(6),CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.FAST,cpus,f))
  assertArrayEquals(intArrayOf(),CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.AUTO,cpus,f))
  assertArrayEquals(intArrayOf(),CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.FAST,cpus,f-6))
  assertArrayEquals(intArrayOf(),CoreAffinityPolicy.select(CoreAffinityPolicy.Mode.FAST,setOf(2,3),f))
 }
 @Test fun thermalSafety(){
  assertEquals(CoreAffinityPolicy.Mode.AUTO,CoreAffinityPolicy.effective(CoreAffinityPolicy.Mode.FAST,true,false,2))
  assertEquals(CoreAffinityPolicy.Mode.AUTO,CoreAffinityPolicy.effective(CoreAffinityPolicy.Mode.FAST,true,true,0))
  assertEquals(CoreAffinityPolicy.Mode.AUTO,CoreAffinityPolicy.effective(CoreAffinityPolicy.Mode.FAST,false,false,0))
  assertEquals(CoreAffinityPolicy.Mode.FAST,CoreAffinityPolicy.effective(CoreAffinityPolicy.Mode.FAST,true,false,0))
 }
}
