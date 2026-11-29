package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ModelHealthTest{
 @Test fun preflight(){
  assertNotNull(ModelHealthPolicy.problem(false,true,true,false,true))
  assertNotNull(ModelHealthPolicy.problem(true,false,false,false,true))
  assertNotNull(ModelHealthPolicy.problem(true,true,false,false,true))
  assertNotNull(ModelHealthPolicy.problem(true,true,true,true,false))
  assertNull(ModelHealthPolicy.problem(true,true,true,true,true))
  assertNull(ModelHealthPolicy.problem(true,true,true,false,false))
 }
}
