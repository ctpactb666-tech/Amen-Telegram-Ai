package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ArtifactQuotaTest{
 @Test fun exactLimitAndNoOverflow(){
  assertTrue(ArtifactQuota.fits(80,20,100))
  assertFalse(ArtifactQuota.fits(80,21,100))
  assertFalse(ArtifactQuota.fits(120,0,100))
  assertFalse(ArtifactQuota.fits(Long.MAX_VALUE,1,Long.MAX_VALUE))
  assertFalse(ArtifactQuota.fits(-1,1,100))
  assertEquals(2048,ArtifactQuota.limit(123))
  assertTrue(ArtifactQuota.valid("amen-123456ab.docx"))
  assertFalse(ArtifactQuota.valid("../amen-123456ab.docx"))
 }
}
