package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ImageBudgetPolicyTest{
 @Test fun gateIsConservative(){
  assertTrue(ImageBudgetPolicy.canStart(0,5,0.0,200,1.0))
  assertFalse(ImageBudgetPolicy.canStart(5,5,0.0,200,1.0))
  assertFalse(ImageBudgetPolicy.canStart(0,5,2.0,200,1.0))
  assertFalse(ImageBudgetPolicy.canStart(0,5,null,200,1.0))
  assertFalse(ImageBudgetPolicy.canStart(0,5,Double.NaN,200,1.0))
  assertFalse(ImageBudgetPolicy.canStart(0,5,0.0,200,0.0))
  assertNull(ImageBudgetPolicy.money(Double.POSITIVE_INFINITY))
  assertNull(ImageBudgetPolicy.money(-1.0))
  assertEquals(0.0,ImageBudgetPolicy.money(0.0)!!,0.0)
 }
}
