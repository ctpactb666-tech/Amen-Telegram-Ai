package ru.amen.telegram

import android.content.Context
import android.os.SystemClock
import java.io.File

object ModelHealthPolicy{
 fun problem(nameValid:Boolean,fileExists:Boolean,nonEmpty:Boolean,gguf:Boolean,engineAvailable:Boolean):String?=when{
  !nameValid->"Модель не выбрана или имя недопустимо"
  !fileExists->"Файл модели отсутствует. Скачай или импортируй его."
  !nonEmpty->"Файл модели пуст. Удали и скачай заново."
  gguf&&!engineAvailable->"Для GGUF требуется сборка Full"
  else->null
 }
}
object ModelHealth{
 fun test(context:Context,name:String):String{
  val valid=ReplyModel.validName(name)
  require(valid){"Модель не выбрана или имя недопустимо"}
  val f=File(context.filesDir,"models/"+name)
  val problem=ModelHealthPolicy.problem(valid,f.isFile,f.length()>0,name.endsWith(".gguf",true),GgufEngine.available)
  check(problem==null){problem.orEmpty()}
  ModelFiles.validate(f,name)
  val start=SystemClock.elapsedRealtime()
  val answer=try{LocalEngine.generate(context,f,"Ответь одним коротким предложением по-русски: что такое компьютер?",false)}finally{LocalEngine.release()}
  check(answer.isNotBlank()){"Модель вернула пустой ответ"}
  val elapsed=SystemClock.elapsedRealtime()-start
  return "Модель: "+name+"\nЛокальная генерация выполнена за "+elapsed+" мс.\nОтвет: "+answer.take(600)
 }
}
