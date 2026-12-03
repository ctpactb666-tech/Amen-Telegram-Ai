package ru.amen.telegram
internal data class PrivateMemoryRule(val id:String,val prompt:String,val answer:String)
internal object PrivateMemoryRules{
 const val KEY="private_memory_rules_v1"
 private fun norm(t:String)=t.lowercase(java.util.Locale.ROOT).replace('ё','е').replace(Regex("""[^\p{L}\p{N}]+""")," ").trim()
 fun parse(raw:String):List<PrivateMemoryRule>{
  require(raw.length<=30000){"Список слишком большой"}
  val rows=raw.lines().filter{it.isNotBlank()}.map{line->
   val p=line.split('|',limit=3).map{it.trim()}
   require(p.size==3&&p[0].matches(Regex("[1-9][0-9]{0,18}"))&&norm(p[1]).isNotBlank()&&p[1].length<=250&&p[2].length in 1..1000){"Формат: Telegram ID | вопрос | ответ"}
   PrivateMemoryRule(p[0],p[1],p[2])
  }
  require(rows.size<=100&&rows.map{it.id to norm(it.prompt)}.distinct().size==rows.size){"Повторяющиеся правила"}
  return rows
 }
 fun match(raw:String,id:String,query:String):String?=parse(raw).firstOrNull{it.id==id&&norm(it.prompt)==norm(query)}?.answer
 fun answer(s:Store,t:WebReplyPolicy.Target,sender:String,query:String):String?{
  val id=ParticipantMemoryPolicy.participant(t,sender)?:return null
  return runCatching{match(s.secret(KEY),id,query)}.getOrNull()
 }
 fun save(s:Store,raw:String){parse(raw);s.saveSecret(KEY,raw.trim(),true)}
}
