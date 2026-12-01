package ru.amen.telegram

import java.util.Locale

/** Short, in-memory private dialogue only; callers must obtain explicit session consent. */
internal object DialoguePolicy {
 fun greeting(message:String):String?=when(message.trim().lowercase(Locale.ROOT).trimEnd('!','.', ' ')){
  "доброе утро","с добрым утром"->"Доброе утро! Хорошего дня!"
  "добрый день"->"Добрый день! Чем могу помочь?"
  "добрый вечер"->"Добрый вечер! Чем могу помочь?"
  "привет","здравствуйте","здравствуй","шалом"->"Привет! Чем могу помочь?"
  else->null
 }
}
internal class WebDialogueMemory {
 private data class Turn(val text:String,val at:Long)
 private val turns=mutableMapOf<WebReplyPolicy.Target,Turn>()
 private fun privateChat(t:WebReplyPolicy.Target)=t.valid()&&!t.peer.startsWith("-")&&t.topic.isEmpty()
 fun context(t:WebReplyPolicy.Target,now:Long):String{
  if(!privateChat(t))return ""
  val item=turns[t]?:return ""
  if(now<item.at||now-item.at>300000L){turns.remove(t);return ""}
  return item.text
 }
 fun record(t:WebReplyPolicy.Target,question:String,answer:String,now:Long){
  if(!privateChat(t))return
  turns[t]=Turn("Собеседник: "+question.take(200)+"\nПомощник: "+answer.take(240),now)
 }
 fun forget(t:WebReplyPolicy.Target){turns.remove(t)}
 fun clear(){turns.clear()}
}
