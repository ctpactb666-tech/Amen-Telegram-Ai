package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class NetworkRecoveryTest{
 private val wifi=DefaultLink(true,1L,"Wi-Fi",true)
 private val mobile=DefaultLink(true,2L,"Мобильная сеть",true)
 private val vpn=DefaultLink(true,3L,"VPN",null)
 private val offline=DefaultLink(true,null,"Нет подключения",false)
 private val unknown=DefaultLink(false,null,"Недоступно",null)
 @Test fun networkChanges(){
  assertTrue(NetworkRecoveryPolicy.changed(wifi,mobile))
  assertTrue(NetworkRecoveryPolicy.changed(wifi,vpn))
  assertTrue(NetworkRecoveryPolicy.changed(offline,wifi))
  assertTrue(NetworkRecoveryPolicy.changed(wifi,offline))
  assertFalse(NetworkRecoveryPolicy.changed(wifi,wifi.copy(validated=false)))
  assertFalse(NetworkRecoveryPolicy.changed(null,wifi))
  assertFalse(NetworkRecoveryPolicy.changed(wifi,unknown))
  assertFalse(NetworkRecoveryPolicy.changed(unknown,wifi))
 }
 @Test fun onlyKnownAbsentNetworkIsOffline(){
  assertTrue(offline.offline)
  assertFalse(unknown.offline)
  assertFalse(vpn.offline)
  assertFalse(wifi.copy(validated=false).offline)
 }
 @Test fun boundedOfflineWait(){
  assertEquals(4000L,NetworkRecoveryPolicy.waitMillis(2000))
  assertEquals(10000L,NetworkRecoveryPolicy.waitMillis(8000))
  assertEquals(10000L,NetworkRecoveryPolicy.waitMillis(10000))
 }
}
