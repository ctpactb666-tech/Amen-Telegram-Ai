package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class WebInvitationRunTest{
 @Test fun explicitRestartResendsButReconnectDoesNot(){
  val first=WebInvitationRun.create(10000L)
  val second=WebInvitationRun.create(20000L)
  assertTrue(WebInvitationRun.pending(first,""))
  val attempted=WebInvitationRun.state(first,"attempted")
  val sent=WebInvitationRun.state(first,"submitted")
  assertFalse(WebInvitationRun.pending(first,attempted))
  assertFalse(WebInvitationRun.pending(first,sent))
  assertTrue(WebInvitationRun.pending(second,sent))
  assertEquals("",WebInvitationRun.read(second,WebInvitationRun.state(first,"11")))
  assertEquals(20L,WebInvitationRun.since(second))
 }
}
