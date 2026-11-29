package ru.amen.telegram
import java.io.File

internal object GgufEngine{
 val available:Boolean=try{System.loadLibrary("amen_gguf");true}catch(_:UnsatisfiedLinkError){false}catch(_:SecurityException){false}
 private external fun load(path:ByteArray):Boolean
 private external fun generateBoundedNative(prompt:ByteArray,threads:Int,maxTokens:Int,timeoutMs:Int):ByteArray?
 private external fun closeNative()
 fun open(file:File){check(available){"Движок GGUF отсутствует в сборке"};check(load(file.absolutePath.toByteArray(Charsets.UTF_8))){"Не удалось загрузить GGUF"}}
 fun generate(prompt:String,threads:Int,maxTokens:Int,timeoutMs:Int=120000):String{
  check(available){"Движок GGUF отсутствует"}
  val start=android.os.SystemClock.elapsedRealtime()
  val result=generateBoundedNative(prompt.toByteArray(Charsets.UTF_8),threads.coerceIn(1,4),maxTokens.coerceIn(1,128),timeoutMs.coerceIn(15000,120000))?:error(if(android.os.SystemClock.elapsedRealtime()-start>=timeoutMs)"GGUF: превышено время генерации; движок будет выгружен" else "Ошибка GGUF или слишком длинный запрос")
  return String(result,Charsets.UTF_8).trim().also{check(it.isNotBlank()){"Пустой ответ модели"}}
 }
 fun close(){if(available)closeNative()}
}
