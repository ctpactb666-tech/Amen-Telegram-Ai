package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class PerformancePolicyTest{
 @Test fun fast(){assertEquals(PerformancePlan(300,4,128),PerformancePolicy.plan(PerformanceMode.FAST,8,false,0,true))}
 @Test fun heat(){assertEquals(PerformancePlan(15,2,64),PerformancePolicy.plan(PerformanceMode.FAST,8,false,2,true))}
 @Test fun battery(){assertEquals(15,PerformancePolicy.plan(PerformanceMode.BALANCED,8,true,null,true).keepSeconds)}
 @Test fun noRetention(){assertEquals(0,PerformancePolicy.plan(PerformanceMode.FAST,8,false,0,false).keepSeconds)}
 @Test fun limitedCores(){assertEquals(1,PerformancePolicy.plan(PerformanceMode.FAST,1,false,null,true).threads)}
}
