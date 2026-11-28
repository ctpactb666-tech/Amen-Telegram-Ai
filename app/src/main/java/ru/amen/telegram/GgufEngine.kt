package ru.amen.telegram
import java.io.File

internal object GgufEngine{
 val available:Boolean=try{System.loadLibrary("amen_gguf");true}catch(_:UnsatisfiedLinkError){false}catch(_:SecurityException){false}
 private external fun load(path:ByteArray):Boolean
 private external fun generateNative(prompt:ByteArray,threads:Int,maxTokens:Int):ByteArray?
 private external fun closeNative()
 fun open(file:File){check(available){"Движок GGUF отсутствует в сборке"};check(load(file.absolutePath.toByteArray(Charsets.UTF_8))){"Не удалось загрузить GGUF"}}
 fun generate(prompt:String):String{
  check(available){"Движок GGUF отсутствует"}
  val threads=(Runtime.getRuntime().availableProcessors()/2).coerceIn(1,4)
  val result=generateNative(prompt.toByteArray(Charsets.UTF_8),threads,128)?:error("Ошибка GGUF или слишком длинный запрос")
  return String(result,Charsets.UTF_8).trim().also{check(it.isNotBlank()){"Пустой ответ модели"}}
 }
 fun close(){if(available)closeNative()}
}
