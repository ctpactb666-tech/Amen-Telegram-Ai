package ru.amen.telegram
enum class ConnectionProfile(val label:String){WEB("Telegram Web"),BOT("Telegram Bot"),TDLIB("Telegram API")}
object ConnectionProfilePolicy {
 fun initial(web:Boolean,bot:Boolean,tdlib:Boolean):Set<ConnectionProfile>{
  val result=linkedSetOf<ConnectionProfile>()
  if(web)result.add(ConnectionProfile.WEB)
  if(bot)result.add(ConnectionProfile.BOT)
  if(tdlib)result.add(ConnectionProfile.WEB)
  return result.ifEmpty{setOf(ConnectionProfile.WEB)}
 }
 fun active(selected:Set<ConnectionProfile>,preferred:ConnectionProfile):ConnectionProfile?=
  preferred.takeIf{it!=ConnectionProfile.TDLIB&&it in selected}?:selected.filter{it!=ConnectionProfile.TDLIB}.singleOrNull()
 fun decode(raw:String)=raw.split(",").mapNotNull{value->if(value=="TDLIB")ConnectionProfile.WEB else ConnectionProfile.entries.firstOrNull{it.name==value}}.toSet()
 fun toggle(current:Set<ConnectionProfile>,item:ConnectionProfile,enabled:Boolean)=if(item==ConnectionProfile.TDLIB)current-ConnectionProfile.TDLIB else if(enabled)current+item else current-item
}
object ConnectionProfiles{
 fun selected(s:Store):Set<ConnectionProfile>{
  if(s.flag("connection_profiles_configured"))return ConnectionProfilePolicy.decode(s.get("connection_profiles"))
  return ConnectionProfilePolicy.initial(s.flag("web_mode_selected")||runCatching{WebBookmarks(s).all().isNotEmpty()}.getOrDefault(false),runCatching{s.secret("bot").isNotBlank()}.getOrDefault(false),s.get("td_api_id").isNotBlank())
 }
 fun active(s:Store):ConnectionProfile?=ConnectionProfilePolicy.active(selected(s),
  if(s.flag("web_mode_selected"))ConnectionProfile.WEB else if(SenderPolicy.mode(s)==SenderMode.BOT)ConnectionProfile.BOT else ConnectionProfile.WEB)
 fun migrate(s:Store){
  if(s.flag("connection_web_bot_v1"))return
  val selected=selected(s)
  s.putDurable("connection_profiles",selected.joinToString(","){it.name})
  s.setFlag("connection_profiles_configured",true)
  s.setFlag("personal_transport",false)
  active(s)?.let{activate(s,it)}
  s.setFlag("connection_web_bot_v1",true)
 }
 fun activate(s:Store,profile:ConnectionProfile){
  require(profile!=ConnectionProfile.TDLIB&&profile in selected(s)){"Способ подключения не выбран"}
  ServiceRecovery.clear(s)
  s.setFlag("web_mode_selected",profile==ConnectionProfile.WEB)
  s.setFlag("personal_transport",false)
  s.putDurable("sender_mode",if(profile==ConnectionProfile.BOT)SenderMode.BOT.name else SenderMode.PERSONAL.name)
 }
 fun set(s:Store,profile:ConnectionProfile,enabled:Boolean){
  val next=ConnectionProfilePolicy.toggle(selected(s),profile,enabled)
  s.putDurable("connection_profiles",next.joinToString(","){it.name});s.setFlag("connection_profiles_configured",true)
  ServiceRecovery.clear(s)
  active(s)?.let{activate(s,it)}
 }
}
