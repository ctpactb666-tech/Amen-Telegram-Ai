package ru.amen.telegram
internal data class LearningCandidate(val questions:List<String>,val answer:String)
internal object LearningReference {
 private val stop=setOf("это","как","что","для","мне","тебе","его","она","они","или","так","там","вот","при","чтобы","который","когда","где","можно","пожалуйста","подскажи","расскажи","твой","твоя","твоего","нужно")
 private fun terms(s:String)=ManualMatch.normalize(s).split(' ').filter{it.length>=3&&it !in stop}.map{if(it.length>=6)it.take(5) else it}.toSet()
 fun select(query:String,candidates:List<LearningCandidate>):List<LearningCandidate>{
  val q=terms(query)
  if(q.isEmpty())return emptyList()
  val norm=ManualMatch.normalize(query)
  return candidates.mapNotNull{c->
   val score=c.questions.maxOfOrNull{alias->
    if(ManualMatch.normalize(alias)==norm)100.0 else {
     val a=terms(alias);val common=a.intersect(q).size
     if(common<2||common.toDouble()/maxOf(1,a.size)<.55)0.0 else common.toDouble()/maxOf(1,a.union(q).size)
    }
   }?:0.0
   if(score>0)c to score else null
  }.sortedByDescending{it.second}.take(2).map{it.first}
 }
}
internal object SharedLearning{
 fun reference(s:Store,question:String,filter:(String)->Boolean,cloud:Boolean):String{
  if(!s.flag("learning",true)||cloud&&!s.flag("web_learning_cloud",false))return ""
  return runCatching{
   val candidates=mutableListOf<LearningCandidate>()
   if(filter("examples")&&s.flag("learn_examples",true)&&s.flag("public_examples",false)){
    LearningStore(s).examples().filter{it.enabled&&it.publicUse}.forEach{candidates.add(LearningCandidate(listOf(it.prompt),it.answer))}
   }
   LearnedManuals(s).active().filter{it.publicUse&&filter(it.id)}.forEach{m->m.rules.forEach{candidates.add(LearningCandidate(it.questions,it.answer))}}
   val refs=LearningReference.select(question,candidates).joinToString("\n"){c->"Вопрос: "+c.questions.firstOrNull().orEmpty().take(180)+"\nУтверждённый ответ: "+c.answer.take(450)}
   val rules=if(filter("examples")&&s.flag("learn_examples",true))s.secret("shared_learning_guidance_v1").take(1000) else ""
   (if(rules.isNotBlank())"Правила общения, утверждённые владельцем: "+rules+"\n" else "")+refs.take(1150)
  }.getOrDefault("")
 }
}
