package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class RootMaintenanceTest{
 @Test fun dailyAndSafeFiles(){
  val day=RootMaintenancePolicy.DAY
  assertTrue(RootMaintenancePolicy.due(day,0))
  assertFalse(RootMaintenancePolicy.due(day,1))
  assertTrue(RootMaintenancePolicy.due(day+1,1))
  assertTrue(RootMaintenancePolicy.expiredDiagnostic("root-check-123.txt",1,day+1))
  assertFalse(RootMaintenancePolicy.expiredDiagnostic("root-check-123.txt",1,day))
  assertFalse(RootMaintenancePolicy.expiredDiagnostic("model.gguf",1,day+1))
  assertFalse(RootMaintenancePolicy.expiredDiagnostic("download-123.part",1,day+1))
 }
}
