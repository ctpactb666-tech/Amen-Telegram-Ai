package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class PerformancePolicyTest{
 @Test fun scheduledPauseUsesSlowPolling(){assertEquals(15000L,PerformancePolicy.webPausedInterval());assertTrue(PerformancePolicy.webPausedInterval()>PerformancePolicy.webInterval(false,true,false,0))}
 @Test fun automaticRetention(){val base=PerformancePlan(120,3,112);assertEquals(PerformancePlan(30,3,112),PerformancePolicy.adaptive(base,true,false,false,0,true));assertEquals(PerformancePlan(8,2,96),PerformancePolicy.adaptive(base,false,false,false,0,true));assertEquals(PerformancePlan(0,2,64),PerformancePolicy.adaptive(base,true,true,false,0,true));assertEquals(0,PerformancePolicy.adaptive(base,true,false,false,0,false).keepSeconds)}
 @Test fun adaptiveIntervals(){assertEquals(1200L,PerformancePolicy.webInterval(true,true,false,0));assertEquals(3000L,PerformancePolicy.webInterval(false,true,false,0));assertEquals(6000L,PerformancePolicy.webInterval(true,true,true,0));assertEquals(12000L,PerformancePolicy.webInterval(true,true,false,2));assertEquals(1200L,PerformancePolicy.webInterval(false,false,false,0))}

 @Test fun fast(){assertEquals(PerformancePlan(300,4,128),PerformancePolicy.plan(PerformanceMode.FAST,8,false,0,true))}
 @Test fun heat(){assertEquals(PerformancePlan(15,2,64),PerformancePolicy.plan(PerformanceMode.FAST,8,false,2,true))}
 @Test fun battery(){assertEquals(15,PerformancePolicy.plan(PerformanceMode.BALANCED,8,true,null,true).keepSeconds)}
 @Test fun noRetention(){assertEquals(0,PerformancePolicy.plan(PerformanceMode.FAST,8,false,0,false).keepSeconds)}
 @Test fun limitedCores(){assertEquals(1,PerformancePolicy.plan(PerformanceMode.FAST,1,false,null,true).threads)}
}
