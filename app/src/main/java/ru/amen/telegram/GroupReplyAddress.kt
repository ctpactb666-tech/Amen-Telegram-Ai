package ru.amen.telegram
internal object GroupReplyAddress {
 private val general=Regex("""^(?:всем|ребята|друзья|народ|коллеги)(?:[,\s!:]|$)""",RegexOption.IGNORE_CASE)
 fun format(command:String,senderName:String,answer:String):String{
  if(!command.startsWith("@group:"))return answer
  val question=command.substringAfter(':').substringAfter(':').trim()
  if(general.containsMatchIn(question))return answer
  val name=senderName.trim().take(40).replace(Regex("""[^\p{L}\p{N} _-]"""),"").trim()
  if(name.isBlank())return answer
  val body=answer.trim().removePrefix("Amen AI: ").removePrefix("AI: ").trim()
  if(body.startsWith(name,true)||body.startsWith("@"+name,true))return answer
  return name+", "+body
 }
}
