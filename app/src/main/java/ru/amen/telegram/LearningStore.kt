package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.Locale

enum class ExampleCategory(val label:String){
 AUTO("Авто"), NORMAL("Обычное общение"), RUDE("Конфликт"), SERIOUS("Серьёзный вопрос")
}
data class Example(val id:String,val prompt:String,val answer:String,
 val category:ExampleCategory=ExampleCategory.AUTO,val priority:Int=1,val enabled:Boolean=true,val publicUse:Boolean=false)
object ExampleSearch {
 private val stop=setOf("это","как","что","для","мне","тебе","его","она","они","или","так","там","вот","при","чтобы","который","когда","где")
 fun normalized(s:String)=Regex("[\\p{L}\\p{N}]+").findAll(s.lowercase(Locale.ROOT).replace('ё','е')).joinToString(" "){it.value}
 private fun words(s:String)=normalized(s).split(' ').filter{it.length>=3&&it !in stop}.toSet()
 fun select(query:String,items:List<Example>,publicOnly:Boolean=false):List<Example>{
  val q=words(query);val norm=normalized(query)
  val situation=TonePolicy.classify(query)
  return items.filter{it.enabled&&(!publicOnly||it.publicUse)}.mapNotNull{e->
   val category=when(e.category){ExampleCategory.AUTO->TonePolicy.classify(e.prompt);ExampleCategory.NORMAL->Situation.NORMAL;ExampleCategory.RUDE->Situation.RUDE;ExampleCategory.SERIOUS->Situation.SERIOUS}
   if(category!=situation)return@mapNotNull null
   val w=words(e.prompt);val overlap=w.intersect(q).size
   val exact=norm.isNotBlank()&&norm==normalized(e.prompt)
   if(!exact&&overlap==0)return@mapNotNull null
   if(publicOnly&&!exact&&(overlap<2||overlap.toDouble()/maxOf(1,w.size)<0.6))return@mapNotNull null
   val score=(if(exact)100.0 else 10.0*overlap/maxOf(1,w.union(q).size))+e.priority.coerceIn(0,2)*0.25
   e to score
  }.sortedWith(compareByDescending<Pair<Example,Double>>{it.second}.thenBy{it.first.id}).take(3).map{it.first}
 }
}
class LearningStore(private val store:Store) {
 private fun read():List<Example>{
  val cipher=store.get("secret_learning_examples")
  if(cipher==cachedCipher)return cachedExamples
  val raw=store.secret("learning_examples");val a=JSONArray(if(raw.isBlank())"[]" else raw)
  val rows=(0 until a.length()).map{val o=a.getJSONObject(it);Example(o.getString("id"),o.getString("prompt"),o.getString("answer"),
   runCatching{ExampleCategory.valueOf(o.optString("category","AUTO"))}.getOrDefault(ExampleCategory.AUTO),o.optInt("priority",1).coerceIn(0,2),o.optBoolean("enabled",true),o.optBoolean("publicUse",false))}
  cachedCipher=cipher;cachedExamples=rows
  return rows
 }
 fun examples()=synchronized(lock){read()}
 private fun write(items:List<Example>){
  val a=JSONArray();items.forEach{a.put(JSONObject().put("id",it.id).put("prompt",it.prompt).put("answer",it.answer).put("category",it.category.name).put("priority",it.priority).put("enabled",it.enabled).put("publicUse",it.publicUse))}
  store.saveSecret("learning_examples",a.toString(),true)
  cachedCipher=store.get("secret_learning_examples");cachedExamples=items
 }
 private fun validate(prompt:String,answer:String){
  require(prompt.isNotBlank()&&answer.isNotBlank()){"Заполни ситуацию и ответ"}
  require(prompt.length<=2000&&answer.length<=4000){"Слишком длинный пример"}
 }
 fun add(prompt:String,answer:String,publicUse:Boolean=false)=synchronized(lock){
  validate(prompt,answer)
  val old=read()
  val previous=old.find{ExampleSearch.normalized(it.prompt)==ExampleSearch.normalized(prompt)}
  val e=Example(previous?.id?:UUID.randomUUID().toString(),prompt.trim(),answer.trim(),publicUse=publicUse)
  // Owner-authored examples have no expiry or count quota. Replaced examples require renewed public approval.
  write(listOf(e)+old.filterNot{it.id==e.id})
 }
 fun update(example:Example)=synchronized(lock){
  validate(example.prompt,example.answer);require(example.priority in 0..2)
  val old=read();require(old.any{it.id==example.id}){"Пример не найден"}
  require(old.none{it.id!=example.id&&ExampleSearch.normalized(it.prompt)==ExampleSearch.normalized(example.prompt)}){"Такой пример уже есть"}
  write(old.map{if(it.id==example.id)example.copy(prompt=example.prompt.trim(),answer=example.answer.trim()) else it})
 }
 fun remove(id:String)=synchronized(lock){write(read().filterNot{it.id==id})}
 companion object{private val lock=Any();private var cachedCipher:String?=null;private var cachedExamples:List<Example> = emptyList()}
}
