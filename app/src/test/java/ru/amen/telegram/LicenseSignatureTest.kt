package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
import java.security.KeyPairGenerator
class LicenseSignatureTest{
 @Test fun permanentInstallationLicense(){
  val keys=KeyPairGenerator.getInstance("RSA").apply{initialize(3072)}.generateKeyPair()
  val target="ab".repeat(32);val serial="cd".repeat(16)
  val code=LicenseSignature.sign(keys.private,target,serial)
  assertTrue(LicenseSignature.verify(keys.public,code,target))
  assertFalse(LicenseSignature.verify(keys.public,code,"ef".repeat(32)))
  assertFalse(LicenseSignature.verify(keys.public,code.dropLast(8)+"abcdefgh",target))
  assertFalse(LicenseSignature.verify(keys.public,"invalid",target))
  assertEquals(code,LicenseSignature.sign(keys.private,target,serial))
 }
}
