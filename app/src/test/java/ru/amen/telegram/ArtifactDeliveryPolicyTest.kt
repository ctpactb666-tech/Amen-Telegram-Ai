package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ArtifactDeliveryPolicyTest{
 @Test fun interruptedDeliveryNeverBecomesReady(){
  assertEquals("manual",ArtifactDeliveryPolicy.finalState(false,false))
  assertEquals("uncertain",ArtifactDeliveryPolicy.finalState(true,false))
  assertEquals("submitted",ArtifactDeliveryPolicy.finalState(true,true))
  for(state in listOf("manual","uncertain","submitted"))assertTrue(ArtifactDeliveryPolicy.transition("attempting",state))
 }
 @Test fun manualAndUncertainRequestsStayInReview(){
  val entry=ChatArtifactQueue.Entry("id","Chat","pdf","Task","amen-123456ab.pdf",1000L)
  for(state in listOf("manual","attempting","uncertain"))assertTrue(ArtifactDeliveryPolicy.needsReview(entry.copy(delivery=state)))
  for(state in listOf("ready","submitted"))assertFalse(ArtifactDeliveryPolicy.needsReview(entry.copy(delivery=state)))
 }
 @Test fun exactSourceAndSingleClaim(){
  val target=WebReplyPolicy.Target("-123","5","#-123?thread=5")
  val entry=ChatArtifactQueue.Entry("id","Chat","pdf","Task","amen-123456ab.pdf",1000L,target.peer,target.topic,target.route,sourceMid=42L)
  assertTrue(ArtifactDeliveryPolicy.claimable(entry,target,42L))
  assertFalse(ArtifactDeliveryPolicy.claimable(entry,target,43L))
  assertFalse(ArtifactDeliveryPolicy.claimable(entry,WebReplyPolicy.Target("-123","6","#-123?thread=6"),42L))
  assertFalse(ArtifactDeliveryPolicy.claimable(entry.copy(sourceMid=0L),target,42L))
  for(state in listOf("attempting","submitted","uncertain","manual"))assertFalse(ArtifactDeliveryPolicy.claimable(entry.copy(delivery=state),target,42L))
  assertFalse(ArtifactDeliveryPolicy.claimable(entry.copy(file="../secret.pdf"),target,42L))
  assertTrue(ArtifactDeliveryPolicy.transition("attempting","submitted"))
  assertTrue(ArtifactDeliveryPolicy.transition("attempting","uncertain"))
  assertFalse(ArtifactDeliveryPolicy.transition("submitted","uncertain"))
  assertFalse(ArtifactDeliveryPolicy.transition("ready","submitted"))
 }
}
