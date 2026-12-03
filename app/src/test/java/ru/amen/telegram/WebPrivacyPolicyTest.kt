package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class WebPrivacyPolicyTest{
 @Test fun explicitChoiceMustBeVerified(){
  assertTrue(WebPrivacyPolicy.ready("keep",""))
  assertFalse(WebPrivacyPolicy.ready("hidden",""))
  assertFalse(WebPrivacyPolicy.ready("hidden","open"))
  assertTrue(WebPrivacyPolicy.ready("hidden","hidden"))
  assertFalse(WebPrivacyPolicy.ready("unknown","unknown"))
 }
}
