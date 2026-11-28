package ru.amen.telegram
object ActivityWindow{
 fun parse(value:String):Int?{
  if(!value.matches(Regex("[0-9]{2}:[0-9]{2}")))return null
  val h=value.substring(0,2).toInt();val m=value.substring(3,5).toInt()
  return if(h in 0..23&&m in 0..59)h*60+m else null
 }
 fun permits(minute:Int,scheduled:Boolean,start:Int?,end:Int?,now:Long,pauseUntil:Long):Boolean{
  if(minute !in 0..1439||now<pauseUntil)return false
  if(!scheduled)return true
  if(start==null||end==null||start !in 0..1439||end !in 0..1439||start==end)return false
  return if(start<end)minute>=start&&minute<end else minute>=start||minute<end
 }
}
