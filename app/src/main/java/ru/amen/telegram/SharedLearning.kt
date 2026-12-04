package ru.amen.telegram
internal data class LearningCandidate(val questions:List<String>,val answer:String)
internal data class LearningSource(val packId:String,val title:String,val candidate:LearningCandidate)
internal object LearningReference {
 private val stop=setOf("это","как","что","для","мне","тебе","его","она","они","или","так","там","вот","при","чтобы","который","когда","где","можно","пожалуйста","подскажи","расскажи","твой","твоя","твоего","нужно")
 private fun terms(normalized:String)=normalized.split(' ').filter{it.length>=3&&it !in stop}.map{if(it.length>=6)it.take(5) else it}.toSet()
 private data class Alias(val source:Int,val norm:String,val terms:Set<String>)
 /** Index only approved material. Chat-specific permissions are evaluated at every lookup. */
 internal class Index(private val sources:List<LearningSource>){
  private val aliases=mutableListOf<Alias>()
  private val postings=hashMapOf<String,MutableList<Int>>()
  private val exact=hashMapOf<String,MutableList<Int>>()
  init{
   sources.forEachIndexed{source,item->
    item.candidate.questions.forEach{question->
     val norm=ManualMatch.normalize(question)
     if(norm.isNotBlank()){
      val words=terms(norm);val id=aliases.size
      aliases.add(Alias(source,norm,words))
      exact.getOrPut(norm){mutableListOf()}.add(id)
      words.forEach{postings.getOrPut(it){mutableListOf()}.add(id)}
     }
    }
   }
  }
  fun select(query:String,filter:(String)->Boolean={true}):List<LearningSource>{
   val norm=ManualMatch.normalize(query);if(norm.isBlank())return emptyList()
   val q=terms(norm)
   val ids=linkedSetOf<Int>();exact[norm]?.let{ids.addAll(it)}
   q.forEach{postings[it]?.let{rows->ids.addAll(rows)}}
   val scores=hashMapOf<Int,Double>()
   ids.forEach{id->
    val a=aliases[id]
    if(filter(sources[a.source].packId)){
     val common=a.terms.count{it in q}
     val score=if(a.norm==norm)100.0 else if(common<2||common.toDouble()/maxOf(1,a.terms.size)<.55)0.0 else common.toDouble()/maxOf(1,a.terms.size+q.size-common)
     if(score>0)scores[a.source]=maxOf(scores[a.source]?:0.0,score)
    }
   }
   return scores.entries.sortedWith(compareByDescending<Map.Entry<Int,Double>>{it.value}.thenBy{it.key}).take(2).map{sources[it.key]}
  }
 }
 fun select(query:String,candidates:List<LearningCandidate>):List<LearningCandidate> =
  Index(candidates.map{LearningSource("","",it)}).select(query).map{it.candidate}
}
internal object SharedLearning{
 private var revision:Pair<String,String>?=null
 private var cached:LearningReference.Index?=null
 @Synchronized private fun index(s:Store):LearningReference.Index{
  val current=LearnedManuals(s).revision()
  if(current==revision)cached?.let{return it}
  val sources=mutableListOf<LearningSource>()
  if(s.flag("learn_examples",true)&&s.flag("public_examples",false)){
   LearningStore(s).examples().filter{it.enabled&&it.publicUse}.forEach{sources.add(LearningSource("examples","Примеры ответов",LearningCandidate(listOf(it.prompt),it.answer)))}
  }
  LearnedManuals(s).active().filter{it.publicUse}.forEach{m->m.rules.forEach{sources.add(LearningSource(m.id,m.title,LearningCandidate(it.questions,it.answer)))}}
  val next=LearningReference.Index(sources)
  cached=next;revision=current;return next
 }
 fun selected(s:Store,question:String,filter:(String)->Boolean,cloud:Boolean):List<LearningSource>{
  if(!s.flag("learning",true)||cloud&&!s.flag("web_learning_cloud",false))return emptyList()
  return index(s).select(question,filter)
 }
 fun reference(s:Store,question:String,filter:(String)->Boolean,cloud:Boolean):String{
  if(!s.flag("learning",true)||cloud&&!s.flag("web_learning_cloud",false))return ""
  return runCatching{
   val refs=selected(s,question,filter,cloud).joinToString("\n"){source->val c=source.candidate;"Вопрос: "+c.questions.firstOrNull().orEmpty().take(180)+"\nУтверждённый ответ: "+c.answer.take(450)}
   val rules=if(filter("examples")&&s.flag("learn_examples",true))s.secret("shared_learning_guidance_v1").take(1000) else ""
   (if(rules.isNotBlank())"Правила общения, утверждённые владельцем: "+rules+"\n" else "")+refs.take(1150)
  }.getOrDefault("")
 }
}
