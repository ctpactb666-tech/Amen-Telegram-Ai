package ru.amen.telegram

internal object ParticipantMemoryPolicy {
 sealed interface Intent {
  data class Remember(val alias:String):Intent
  object Recall:Intent
  object Forget:Intent
 }
 private val nickname=Regex("""[\p{L}\p{N}][\p{L}\p{N} -]{0,31}""")
 private val explicit=Regex("""^(?:запомни[, :]+(?:что )?(?:меня зовут|мо[её] прозвище|называй меня)|называй меня)\s+(.+?)$""",RegexOption.IGNORE_CASE)
 private val playful=Regex("""^я\s+(богиня|бог|королева|король|легенда|принцесса|принц|императрица|император)[, ]+запомни(?: это)?$""",RegexOption.IGNORE_CASE)
 fun validAlias(value:String)=value==value.trim()&&nickname.matches(value)&&value.split(Regex("""\s+""")).size<=3
 fun parse(text:String):Intent? {
  val q=text.trim().replace(Regex("""[😂🤣😊😉😄❤️]+$"""),"").trim().trimEnd('!','.','?','…').trim()
  val lower=q.lowercase(java.util.Locale.ROOT)
  if(lower in setOf("забудь меня","удали мою память","забудь моё прозвище","забудь мое прозвище","очисти мою память"))return Intent.Forget
  if(lower in setOf("помнишь меня","ты помнишь меня","ты меня помнишь","ну что, помнишь меня","ну что помнишь меня","как меня зовут","как ты меня называешь","какое у меня прозвище","что ты обо мне помнишь"))return Intent.Recall
  val alias=(explicit.matchEntire(q)?:playful.matchEntire(q))?.groupValues?.get(1)?.trim()?:return null
  return alias.takeIf(::validAlias)?.let{Intent.Remember(it)}
 }
 fun participant(target:WebReplyPolicy.Target,sender:String):String? {
  if(!target.valid())return null
  if(target.peer.startsWith("-"))return sender.takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))}
  return target.peer.takeIf{sender=="private"&&it.matches(Regex("[1-9][0-9]{0,18}"))}
 }
}
