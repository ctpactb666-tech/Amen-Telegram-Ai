package ru.amen.telegram
import java.time.LocalDate
import java.time.ZoneOffset
import org.json.JSONObject

internal object ImageBudgetPolicy{
 val counts=listOf(1,3,5,10,20)
 val cents=listOf(25,50,100,200,500,1000)
 fun money(value:Double?)=value?.takeIf{it.isFinite()&&it>=0.0}
 fun canStart(attempts:Int,max:Int,used:Double?,thresholdCents:Int,remaining:Double?)=
  attempts in 0 until max&&max in counts&&thresholdCents in cents&&used!=null&&used.isFinite()&&used>=0.0&&used<thresholdCents/100.0&&(remaining==null||remaining.isFinite()&&remaining>0.0)
}
internal object ImageBudget{
 private const val KEY="image_budget_ledger_v1"
 data class Snapshot(val day:String,val attempts:Int,val knownCost:Double,val unknown:Int,val pending:Boolean)
 data class KeyStatus(val daily:Double?,val remaining:Double?,val hasLimit:Boolean)
 fun day()=LocalDate.now(ZoneOffset.UTC).toString()
 fun max(s:Store)=s.get("image_daily_attempts","5").toIntOrNull()?.takeIf{it in ImageBudgetPolicy.counts}?:5
 fun cents(s:Store)=s.get("image_daily_key_cents","200").toIntOrNull()?.takeIf{it in ImageBudgetPolicy.cents}?:200
 fun setMax(s:Store,n:Int){require(n in ImageBudgetPolicy.counts);s.putDurable("image_daily_attempts",n.toString())}
 fun setCents(s:Store,n:Int){require(n in ImageBudgetPolicy.cents);s.putDurable("image_daily_key_cents",n.toString())}
 @Synchronized fun snapshot(s:Store):Snapshot{
  val raw=s.get(KEY)
  if(raw.isBlank())return Snapshot(day(),0,0.0,0,false)
  val o=JSONObject(raw)
  if(o.getString("day")!=day())return Snapshot(day(),0,0.0,0,false)
  return Snapshot(o.getString("day"),o.getInt("attempts"),o.getDouble("knownCost"),o.getInt("unknown"),o.getBoolean("pending"))
 }
 private fun save(s:Store,x:Snapshot){s.putDurable(KEY,JSONObject().put("day",x.day).put("attempts",x.attempts).put("knownCost",x.knownCost).put("unknown",x.unknown).put("pending",x.pending).toString())}
 fun keyStatus(key:String):KeyStatus{
  require(key.isNotBlank()){"Настрой ключ OpenRouter"}
  val o=Api.request("https://openrouter.ai/api/v1/key",key=key,timeout=20000).getJSONObject("data")
  val hasLimit=o.has("limit")&&!o.isNull("limit")
  val keyRemaining=ImageBudgetPolicy.money(o.optDouble("limit_remaining",Double.NaN))
  val effective=o.optJSONObject("effective_budget")
  val remaining=ImageBudgetPolicy.money(effective?.optDouble("remaining_usd",Double.NaN))
  check(!hasLimit||keyRemaining!=null){"Не удалось проверить остаток лимита ключа"}
  return KeyStatus(ImageBudgetPolicy.money(o.optDouble("usage_daily",Double.NaN)),listOfNotNull(keyRemaining,remaining).minOrNull(),hasLimit||remaining!=null)
 }
 @Synchronized fun claim(s:Store,key:String,automatic:Boolean=false):String{
  val x=snapshot(s)
  check(!x.pending){"Предыдущая попытка не завершена. Проверь расходы в OpenRouter."}
  check(x.attempts<max(s)){"Дневной лимит попыток исчерпан"}
  val info=keyStatus(key)
  check(!automatic||info.hasLimit&&info.remaining!=null){"Для автоматической генерации нужен ограниченный API-ключ OpenRouter"}
  check(ImageBudgetPolicy.canStart(x.attempts,max(s),info.daily,cents(s),info.remaining)){"Дневной порог расходов достигнут или расходы ключа не подтверждены"}
  val ticket=x.day+":"+(x.attempts+1)
  save(s,x.copy(attempts=x.attempts+1,pending=true));return ticket
 }
 @Synchronized fun finish(s:Store,ticket:String,cost:Double?){
  val x=snapshot(s)
  if(!x.pending||ticket!=x.day+":"+x.attempts)return
  val known=ImageBudgetPolicy.money(cost)
  save(s,x.copy(knownCost=x.knownCost+(known?:0.0),unknown=x.unknown+if(known==null)1 else 0,pending=false))
 }
 /** Acknowledgement does not refund an attempt or reset the recorded expenditure. */
 @Synchronized fun acknowledge(s:Store){
  val x=snapshot(s)
  if(x.pending)save(s,x.copy(pending=false,unknown=x.unknown+1))
 }
}
