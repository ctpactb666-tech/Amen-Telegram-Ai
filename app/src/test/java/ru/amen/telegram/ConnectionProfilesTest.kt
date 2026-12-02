package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ConnectionProfilesTest{
 @Test fun activeSelectionDoesNotUseDisabledTransport(){
  val web=ConnectionProfile.WEB;val bot=ConnectionProfile.BOT;val td=ConnectionProfile.TDLIB
  assertEquals(bot,ConnectionProfilePolicy.active(setOf(bot),td))
  assertEquals(web,ConnectionProfilePolicy.active(setOf(web,bot),web))
  assertNull(ConnectionProfilePolicy.active(setOf(web,bot),td))
  assertNull(ConnectionProfilePolicy.active(emptySet(),bot))
 }
 @Test fun retiredTransportCannotBeActivated(){
  assertEquals(setOf(ConnectionProfile.WEB),ConnectionProfilePolicy.decode("TDLIB"))
  assertEquals(setOf(ConnectionProfile.WEB),ConnectionProfilePolicy.toggle(setOf(ConnectionProfile.WEB),ConnectionProfile.TDLIB,true))
  assertNull(ConnectionProfilePolicy.active(setOf(ConnectionProfile.TDLIB),ConnectionProfile.TDLIB))
 }
 @Test fun independentSelection(){
  val web=setOf(ConnectionProfile.WEB)
  assertEquals(web,ConnectionProfilePolicy.initial(false,false,false))
  assertEquals(setOf(ConnectionProfile.WEB,ConnectionProfile.BOT),ConnectionProfilePolicy.toggle(web,ConnectionProfile.BOT,true))
  assertEquals(setOf(ConnectionProfile.BOT,ConnectionProfile.WEB),ConnectionProfilePolicy.initial(false,true,true))
  assertEquals(emptySet<ConnectionProfile>(),ConnectionProfilePolicy.toggle(web,ConnectionProfile.WEB,false))
  assertEquals(setOf(ConnectionProfile.WEB),ConnectionProfilePolicy.decode("WEB,TDLIB,invalid"))
 }
}
