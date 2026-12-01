package ru.amen.telegram
enum class ConnectionProfile(val label:String){WEB("Telegram Web"),BOT("Telegram Bot"),TDLIB("Telegram API")}
object ConnectionProfilePolicy {
 fun initial(web:Boolean,bot:Boolean,tdlib:Boolean):Set<ConnectionProfile>{
  val result=linkedSetOf<ConnectionProfile>()
  if(web)result.add(ConnectionProfile.WEB)
  if(bot)result.add(ConnectionProfile.BOT)
  if(tdlib)result.add(ConnectionProfile.TDLIB)
  return result.ifEmpty{setOf(ConnectionProfile.WEB)}
 }
 fun active(selected:Set<ConnectionProfile>,preferred:ConnectionProfile):ConnectionProfile?=
  preferred.takeIf{it in selected}?:selected.singleOrNull()
 fun decode(raw:String)=raw.split(",").mapNotNull{value->ConnectionProfile.entries.firstOrNull{it.name==value}}.toSet()
 fun toggle(current:Set<ConnectionProfile>,item:ConnectionProfile,enabled:Boolean)=if(enabled)current+item else current-item
}
object ConnectionProfiles{
 fun selected(s:Store):Set<ConnectionProfile>{
  if(s.flag("connection_profiles_configured"))return ConnectionProfilePolicy.decode(s.get("connection_profiles"))
  return ConnectionProfilePolicy.initial(s.flag("web_mode_selected")||runCatching{WebBookmarks(s).all().isNotEmpty()}.getOrDefault(false),runCatching{s.secret("bot").isNotBlank()}.getOrDefault(false),s.get("td_api_id").isNotBlank())
 }
 fun active(s:Store):ConnectionProfile?=ConnectionProfilePolicy.active(selected(s),
  if(s.flag("web_mode_selected"))ConnectionProfile.WEB else if(SenderPolicy.mode(s)==SenderMode.BOT)ConnectionProfile.BOT else ConnectionProfile.TDLIB)
 fun activate(s:Store,profile:ConnectionProfile){
  require(profile in selected(s)){"Способ подключения не выбран"}
  ServiceRecovery.clear(s)
  s.setFlag("web_mode_selected",profile==ConnectionProfile.WEB)
  if(profile!=ConnectionProfile.WEB)s.putDurable("sender_mode",if(profile==ConnectionProfile.BOT)SenderMode.BOT.name else SenderMode.PERSONAL.name)
 }
 fun set(s:Store,profile:ConnectionProfile,enabled:Boolean){
  val next=ConnectionProfilePolicy.toggle(selected(s),profile,enabled)
  s.putDurable("connection_profiles",next.joinToString(","){it.name});s.setFlag("connection_profiles_configured",true)
  ServiceRecovery.clear(s)
  active(s)?.let{activate(s,it)}
 }
}
