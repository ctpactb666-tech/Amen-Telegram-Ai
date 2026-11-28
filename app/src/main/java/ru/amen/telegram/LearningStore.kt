package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Example(val id:String,val prompt:String,val answer:String)
object ExampleSearch {
    private fun words(s:String)=Regex("[\\p{L}\\p{N}]+").findAll(s.lowercase(java.util.Locale.ROOT)).map{it.value}.filter{it.length>=3}.toSet()
    fun select(query:String,items:List<Example>):List<Example>{
        val q=words(query)
        return items.map{it to words(it.prompt).intersect(q).size}.filter{it.second>0}.sortedByDescending{it.second}.take(3).map{it.first}
    }
}
class LearningStore(private val store:Store) {
    private fun read():List<Example>{
        val raw=store.secret("learning_examples")
        val a=JSONArray(if(raw.isBlank())"[]" else raw)
        return (0 until a.length()).map{val o=a.getJSONObject(it);Example(o.getString("id"),o.getString("prompt"),o.getString("answer"))}
    }
    fun examples()=synchronized(lock){read()}
    private fun write(items:List<Example>){
        val a=JSONArray();items.forEach{a.put(JSONObject().put("id",it.id).put("prompt",it.prompt).put("answer",it.answer))}
        store.saveSecret("learning_examples",a.toString())
    }
    fun add(prompt:String,answer:String)=synchronized(lock){
        require(prompt.isNotBlank()&&answer.isNotBlank()){"Заполни ситуацию и ответ"}
        require(prompt.length<=2000&&answer.length<=4000){"Слишком длинный пример"}
        val old=read()
        require(old.size<200){"Удалите ненужные примеры"}
        write(listOf(Example(UUID.randomUUID().toString(),prompt.trim(),answer.trim()))+old)
    }
    fun remove(id:String)=synchronized(lock){write(read().filterNot{it.id==id})}
    companion object{private val lock=Any()}
}
