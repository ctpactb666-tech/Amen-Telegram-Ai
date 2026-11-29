package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class RootCenterTest{
 @Test fun boundedThreads(){assertEquals(4,RootCenterPolicy.threads(99,8));assertEquals(1,RootCenterPolicy.threads(4,1))}
 @Test fun tempOnly(){assertTrue(RootCenterPolicy.temporary("download-123.part"));assertFalse(RootCenterPolicy.temporary("model.gguf"));assertFalse(RootCenterPolicy.temporary("database.part"))}
 @Test fun continuousProfile(){assertEquals(PerformancePlan(60,2,96),PerformancePolicy.plan(PerformanceMode.CONTINUOUS,8,false,0,true));assertEquals(15,PerformancePolicy.plan(PerformanceMode.CONTINUOUS,8,true,0,true).keepSeconds)}
}
