package ru.amen.telegram

enum class KnowledgeFolder(val label:String,val key:String){
 GENERAL("Мои знания","knowledge"), SCM("SCM — правила и процессы","knowledge_scm"),
 PROJECTS("Проекты и задачи","knowledge_projects"), GUIDES("Инструкции и гайды","knowledge_guides"),
 PREFERENCES("Личные предпочтения","knowledge_preferences"), STYLE("Стиль общения","knowledge_style")
}
object KnowledgeFolders{
 fun count(s:Store,folder:KnowledgeFolder)=s.get(folder.key).lineSequence().count{it.isNotBlank()}
 fun count(s:Store)=KnowledgeFolder.entries.sumOf{count(s,it)}
 fun combined(s:Store)=KnowledgeFolder.entries.mapNotNull{f->s.get(f.key).trim().takeIf{it.isNotEmpty()}?.let{f.label+":\n"+it.takeLast(8000)}}.joinToString("\n\n")
 fun append(s:Store,folder:KnowledgeFolder,body:String){
  require(body.isNotBlank()&&body.length<=4000){"Запись до 4000 символов"}
  val value=(s.get(folder.key)+"\n"+body.trim()).trim()
  require(value.length<=100000){"Папка заполнена; сократи содержимое"}
  s.put(folder.key,value);s.log("Владелец добавил знание")
 }
}
object HistoryCategory{
 private fun botSent(event:String)=listOf("Отправлено приветствие в личный чат ","Отправлен локальный ИИ-ответ в личный чат ","Отправлено описание ИИ в личный чат ","Отправлен шаблон в личный чат ","Приветствие обычного бота: группа ").any{event.startsWith(it)}
 fun type(event:String)=when{
  event.startsWith("Владелец")||event.startsWith("Импорт базы") -> 1
  botSent(event)||event.startsWith("Личный аккаунт: сообщение")||event.startsWith("Личный аккаунт: доставка")||event.startsWith("Ручной ответ") -> 0
  else->2
 }
 fun confirmed(event:String)=botSent(event)||event=="Личный аккаунт: сообщение принято Telegram"||event=="Личный аккаунт: доставка подтверждена"
}
