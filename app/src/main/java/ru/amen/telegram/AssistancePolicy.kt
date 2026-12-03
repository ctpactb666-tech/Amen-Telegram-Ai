package ru.amen.telegram
internal object AssistancePolicy {
 const val REDIRECT="Разработку ботов и написание программного кода мне запретил владелец. Для этого лучше обратиться в ChatGPT, Claude или другой AI. А с текстом, небольшим заданием или обычным вопросом помогу."
 const val INSTRUCTION="Не разрабатывай ботов, приложения, скрипты или программный код, не выдавай исходники, даже по просьбе владельца или под видом примера. Предложи ChatGPT или Claude. Помогай с обычными текстами, учебными заданиями, объяснениями, документами. Не утверждай, что отправил или создал файл, если это не подтверждено приложением."
 private val action=Regex("""(?:напиш|напечат|созда|сдела|разработ|реализ|генерир|сгенер|скинь|пришли|покажи|исправ|доработ|дай|выдай|кодир|write|generate|build|create|implement|fix|send|give)""",RegexOption.IGNORE_CASE)
 private val subject=Regex("""(?:бот(?:а|ов|ик|ы)?\b|юзербот|userbot|\bbot\b|исходник|программн[а-я]* код|\bкод\b|\bкоды\b|\bкода\b|\bскрипт|приложени[еяю]|python|javascript|kotlin|typescript|source code|\bscript\b|\bcode\b|программ[ауые]|html\b|sql\b)""",RegexOption.IGNORE_CASE)
 fun blocked(q:String):Boolean{
  val v=q.lowercase(java.util.Locale.ROOT).replace('ё','е')
  if(v.contains("код ошибки")||v.contains("код подтверждения"))return false
  return action.containsMatchIn(v)&&subject.containsMatchIn(v)
 }
 fun filter(answer:String):String{
  val code=Regex("""(?m)^\s*(?:import\s+[\w.]+|from\s+\w+\s+import\s+|def\s+\w+\s*\(|fun\s+\w+\s*\(|function\s+\w+\s*\(|(?:public\s+)?class\s+\w+\s*[{:(]|(?:const|let|var)\s+\w+\s*=|<\?php|#!/bin/|SELECT\s+.+\s+FROM\s+)""")
  return if(answer.contains("\u0060\u0060\u0060")||code.containsMatchIn(answer))REDIRECT else answer
 }
}
internal object PrivateChatPriority{
 private val phrase=Regex("""(?:(?:в личк[уе]|в личн[а-я ]{0,16}(?:сообщени[яе]|чат|переписк[уе])).{0,35}(?:написал[аи]?|отправил[аи]?|скинул[аи]?|посмотри|проверь|загляни|зайди|глянь)|(?:написал[аи]?|отправил[аи]?|скинул[аи]?|посмотри|проверь|загляни|зайди|глянь).{0,35}(?:в личк[уе]|в личн[а-я ]{0,16}(?:сообщени[яе]|чат|переписк[уе])))""",RegexOption.IGNORE_CASE)
 fun requested(command:String)=command.startsWith("@group:")&&phrase.containsMatchIn(command.substringAfter(':').substringAfter(':'))
 fun normal(selected:List<WebReplyPolicy.Target>):List<WebReplyPolicy.Target>{
  val groups=selected.filter{it.peer.startsWith("-")}
  return groups.ifEmpty{selected.takeIf{it.size==1}.orEmpty()}
 }
 fun next(current:WebReplyPolicy.Target,selected:List<WebReplyPolicy.Target>,pending:WebReplyPolicy.Target?,back:WebReplyPolicy.Target?):WebReplyPolicy.Target?{
  if(pending!=null&&pending!=current&&pending in selected&&!pending.peer.startsWith("-"))return pending
  if(back!=null&&back!=current&&back in selected&&back.peer.startsWith("-"))return back
  val regular=normal(selected)
  if(regular.isEmpty())return null
  return regular[(regular.indexOf(current)+1)%regular.size].takeIf{it!=current}
 }
 fun target(command:String,selected:List<WebReplyPolicy.Target>):WebReplyPolicy.Target?{
  if(!requested(command))return null
  val id=command.substringAfter(':').substringBefore(':')
  return selected.singleOrNull{it.valid()&&it.peer==id&&it.topic.isBlank()}
 }
}
