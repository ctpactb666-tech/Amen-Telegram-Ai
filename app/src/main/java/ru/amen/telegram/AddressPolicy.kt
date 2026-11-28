package ru.amen.telegram
import java.util.Locale
enum class AddressTrigger { MENTION, REPLY, NAME, QUESTION }
data class AddressSignals(val mention:Boolean,val reply:Boolean,val name:Boolean,val question:Boolean)
object AddressPolicy{
 fun normalize(s:String)=s.trim().lowercase(Locale.ROOT).replace('ё','е')
 fun byName(text:String,aliases:String):Boolean{
  val normalized=normalize(text).take(1000)
  return aliases.split(',', ';','\n').map{normalize(it)}.filter{it.length in 2..40}.distinct().take(20).any{alias->
   Regex("^"+Regex.escape(alias)+"(?:\\s*[,!:—–]|\\s*\\?)").containsMatchIn(normalized)
  }
 }
 fun question(text:String)=text.trimEnd().endsWith("?")
 fun choose(signals:AddressSignals,enabled:Set<AddressTrigger>):AddressTrigger?=when{
  signals.mention&&AddressTrigger.MENTION in enabled->AddressTrigger.MENTION
  signals.reply&&AddressTrigger.REPLY in enabled->AddressTrigger.REPLY
  signals.name&&AddressTrigger.NAME in enabled->AddressTrigger.NAME
  signals.question&&(signals.mention||signals.reply||signals.name)&&AddressTrigger.QUESTION in enabled->AddressTrigger.QUESTION
  else->null
 }
 fun acknowledgment(ai:Boolean,context:Boolean):String=if(ai)
  "Amen AI: Я автоматический помощник. Для ответа локальной нейросети отправь /amen_ai_local и свой вопрос."+
  (if(context)" Для диалога с памятью — /amen_ai_context и вопрос." else "")
 else "Amen AI: Это автоматический помощник. Для содержательного ответа дождись владельца аккаунта."
}
