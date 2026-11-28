package ru.amen.telegram
enum class SenderMode(val title:String){
 PERSONAL("Только мой аккаунт"), BOT("Telegram Business / обычный бот")
}
object SenderPolicy{
 fun mode(s:Store)=runCatching{SenderMode.valueOf(s.get("sender_mode","PERSONAL"))}.getOrDefault(SenderMode.PERSONAL)
 fun permitsBotGroup(mode:SenderMode)=mode==SenderMode.BOT
}
