package ru.amen.telegram
import java.io.Reader
import java.io.IOException
import java.net.SocketTimeoutException
internal object BoundedResponse{
 fun read(reader:Reader,maxChars:Int,timeoutMs:Long,clock:()->Long):String{
  require(maxChars>0&&timeoutMs>0)
  val started=clock()
  val out=StringBuilder(minOf(8192,maxChars))
  val buf=CharArray(4096)
  while(true){
   if(clock()-started>timeoutMs)throw SocketTimeoutException("Response deadline")
   val n=reader.read(buf)
   if(clock()-started>timeoutMs)throw SocketTimeoutException("Response deadline")
   if(n<0)return out.toString()
   if(n>maxChars-out.length)throw IOException("Response too large")
   out.append(buf,0,n)
  }
 }
}
