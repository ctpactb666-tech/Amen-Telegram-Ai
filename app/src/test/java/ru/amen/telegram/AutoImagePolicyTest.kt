package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class AutoImagePolicyTest{
 @Test fun explicitModelConsent(){
  val model="example/image-model"
  assertEquals("кот",AutoImagePolicy.consentedPrompt("кот; разрешаю OpenRouter "+model,model))
  assertNull(AutoImagePolicy.consentedPrompt("кот",model))
  assertNull(AutoImagePolicy.consentedPrompt("кот; разрешаю OpenRouter other/model",model))
  assertNull(AutoImagePolicy.consentedPrompt("; разрешаю OpenRouter "+model,model))
  assertNull(AutoImagePolicy.consentedPrompt("кот; разрешаю OpenRouter ", ""))
 }
 @Test fun noRepeatAfterClaim(){
  val target=WebReplyPolicy.Target("-123","5","#-123?thread=5")
  val e=ChatArtifactQueue.Entry("id","Chat","image","кот","",1000L,target.peer,target.topic,target.route,sourceMid=42L)
  assertTrue(AutoImagePolicy.claimable(e,target,42L))
  assertFalse(AutoImagePolicy.claimable(e,target,43L))
  for(state in listOf("generating","generation-review","attempting","submitted","uncertain"))assertFalse(AutoImagePolicy.claimable(e.copy(delivery=state),target,42L))
  assertFalse(AutoImagePolicy.claimable(e.copy(file="amen-123456ab.png"),target,42L))
 }
}
