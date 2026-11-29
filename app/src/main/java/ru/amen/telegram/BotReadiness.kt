package ru.amen.telegram

/** Shared diagnostics: describe the actual missing prerequisites rather than a generic error. */
object BotReadiness {
 fun consent(operator:String,contact:String,permission:Boolean):List<String> = buildList {
  if(operator.isBlank())add("Укажи оператора персональных данных")
  if(contact.isBlank())add("Укажи контакт для отзыва согласия")
  if(!permission)add("Подтверди необходимое разрешение платформы")
 }
 fun model(local:Boolean,name:String,exists:Boolean,ggufAvailable:Boolean):String?=when {
  !local->"Выбери локальную модель вместо облачной"
  name.isBlank()->"Выбери или скачай локальную модель"
  !exists->"Файл выбранной модели отсутствует"
  name.endsWith(".gguf",true)&&!ggufAvailable->"Для GGUF требуется сборка Full ARM64"
  else->null
 }
 fun privateReply(auto:Boolean,privateAi:Boolean,activity:Boolean,consentProblems:List<String>):List<String> = buildList {
  if(!auto)add("Включи автоматическую отправку")
  if(!privateAi)add("Включи локальный ИИ в личке бота")
  if(!activity)add("Сними паузу или проверь расписание")
  addAll(consentProblems)
 }
 fun consent(s:Store)=consent(s.get("consent_operator"),s.get("consent_contact"),s.flag("consent_platform_permission"))
}
