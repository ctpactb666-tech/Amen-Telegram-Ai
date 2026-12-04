package ru.amen.telegram
internal data class LearningCandidate(val questions:List<String>,val answer:String)
internal data class LearningSource(val packId:String,val title:String,val candidate:LearningCandidate)
internal object LearningReference {
 private val stop=setOf("это","как","что","для","мне","тебе","его","она","они","или","так","там","вот","при","чтобы","который","когда","где","можно","пожалуйста","подскажи","расскажи","твой","твоя","твоего","нужно")
 private fun terms(normalized:String)=normalized.split(' ').filter{(it.length>=3||it.any(Char::isDigit))&&it !in stop}.map{if(it.length>=6&&it.none(Char::isDigit))it.take(5) else it}.toSet()
 private fun numbers(normalized:String)=Regex("[0-9]+").findAll(normalized).map{it.value}.toSet()
 private fun answerKey(answer:String)=answer.trim().replace(Regex("\\s+")," ")
 private data class Alias(val source:Int,val norm:String,val terms:Set<String>,val numbers:Set<String>)
 private fun matchingQuestion(query:String,candidate:LearningCandidate):String{
  val norm=ManualMatch.normalize(query);val q=terms(norm)
  return candidate.questions.maxByOrNull{alias->
   val a=ManualMatch.normalize(alias)
   if(a==norm)Int.MAX_VALUE else terms(a).count{it in q}
  }.orEmpty()
 }
 fun context(query:String,sources:List<LearningSource>,economy:Boolean):String{
  val limit=if(economy)750 else 1150
  val unique=sources.distinctBy{answerKey(it.candidate.answer)}.take(2)
  val answerLimit=if(unique.size==1)if(economy)540 else 850 else if(economy)220 else 400
  return unique.joinToString("\n"){source->
   val c=source.candidate
   "Вопрос: "+matchingQuestion(query,c).take(if(economy)110 else 140)+"\nУтверждённый ответ: "+c.answer.take(answerLimit)+(if(c.answer.length>answerLimit)" [фрагмент]" else "")
  }.take(limit)
 }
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
      aliases.add(Alias(source,norm,words,numbers(norm)))
      exact.getOrPut(norm){mutableListOf()}.add(id)
      words.forEach{postings.getOrPut(it){mutableListOf()}.add(id)}
     }
    }
   }
  }
  fun select(query:String,filter:(String)->Boolean={true}):List<LearningSource>{
   val norm=ManualMatch.normalize(query);if(norm.isBlank())return emptyList()
   val exactMatches=exact[norm].orEmpty().map{sources[aliases[it].source]}.filter{filter(it.packId)}.distinctBy{answerKey(it.candidate.answer)}
   if(exactMatches.isNotEmpty())return exactMatches.take(2)
   val q=terms(norm);val queryNumbers=numbers(norm)
   val ids=linkedSetOf<Int>()
   q.forEach{postings[it]?.let{rows->ids.addAll(rows)}}
   val scores=hashMapOf<Int,Double>()
   fun weight(term:String)=1.0+kotlin.math.ln((aliases.size+1.0)/((postings[term]?.size?:0)+1.0))
   ids.forEach{id->
    val a=aliases[id]
    if(filter(sources[a.source].packId)&&(queryNumbers.isEmpty()||a.numbers.isEmpty()||queryNumbers.containsAll(a.numbers))){
     val common=a.terms.intersect(q)
     if(common.size>=2&&common.size.toDouble()/maxOf(1,a.terms.size)>=.55){
      val score=common.sumOf{weight(it)}/a.terms.union(q).sumOf{weight(it)}
      scores[a.source]=maxOf(scores[a.source]?:0.0,score)
     }
    }
   }
   return scores.entries.sortedWith(compareByDescending<Map.Entry<Int,Double>>{it.value}.thenBy{it.key}).map{sources[it.key]}.distinctBy{answerKey(it.candidate.answer)}.take(2)
  }
 }
 fun select(query:String,candidates:List<LearningCandidate>):List<LearningCandidate> =
  Index(candidates.map{LearningSource("","",it)}).select(query).map{it.candidate}
}
internal object SharedLearning{
 private var revision:LearningRevision?=null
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
   val refs=LearningReference.context(question,selected(s,question,filter,cloud),cloud&&s.flag("web_token_economy",true))
   val rules=if(filter("examples")&&s.flag("learn_examples",true))s.secret("shared_learning_guidance_v1").take(1000) else ""
   (if(rules.isNotBlank())"Правила общения, утверждённые владельцем: "+rules+"\n" else "")+refs
  }.getOrDefault("")
 }
}
