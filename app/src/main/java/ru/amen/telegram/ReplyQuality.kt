package ru.amen.telegram

internal object ReplyQuality {
 const val FAILURE="Не удалось подготовить достаточно точный ответ на этот вопрос."
 const val INSTRUCTION="Соблюдай исходное задание и контекст. Используй грамотный русский язык, если не запрошен другой. Не вставляй случайные иноязычные слова, псевдонаучные объяснения, выдуманные слова, детский сленг, лишние эмодзи и шутки. На замечание об ошибке отвечай конкретным исправлением. Не оправдывайся устройством модели и не выдумывай её настройки. Не обещай файлы, если их создание не подтверждено приложением. Если собеседник критикует ответ, не заменяй исходное задание более простым без его просьбы. Не выдавай приблизительную проверку за доказательство. Если спрашивают о значении или ударении, не продолжай прежнее творческое задание вместо ответа. Если задан вопрос о слове, дай его значение, ударение или перевод точно по запросу."
 const val VERSE=" Требуется ровно четыре строки четырёхстопного ямба: чередуй безударный и ударный слоги, допустимы обычные пиррихии; 8 или 9 слогов в строке. Выбери осмысленные рифмы AABB или ABAB с совпадением от ударной гласной, не повторяй одно и то же слово. Проверь смысл, ударения и размер каждой строки. Выведи только четыре строки без названия, комментариев и эмодзи."
 private val four=Regex("четверостиш|четыр[её]хстроч|четыре строк|4 строк",RegexOption.IGNORE_CASE)
 private val iamb=Regex("ямб",RegexOption.IGNORE_CASE)
 private val revise=Regex("^(переделай|исправь|перепиши|попробуй снова|еще раз|ещё раз|нет рифмы|без рифмы|где рифма|а где рифма|рифма где)",RegexOption.IGNORE_CASE)
 private val explanation=Regex("^(?:что (?:значит|такое|за слово)|почему|зачем|какое ударение|где ударение|как произносится|перевод|переведи|объясни)",RegexOption.IGNORE_CASE)
 fun addUsage(first:TokenCounts,second:TokenCounts)=TokenCounts(if(first.input!=null&&second.input!=null)first.input+second.input else null,if(first.output!=null&&second.output!=null)first.output+second.output else null)
 private val cjk=Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}]")
 private val word=Regex("[а-яё]+",RegexOption.IGNORE_CASE)
 private val vowels="аеёиоуыэюя"
 fun verseRequested(query:String,history:String=""):Boolean{
  if(explanation.containsMatchIn(query.trim()))return false
  val all=query+" "+history
  return (four.containsMatchIn(query)&&iamb.containsMatchIn(query))||
   ((iamb.containsMatchIn(query)||revise.containsMatchIn(query.trim()))&&four.containsMatchIn(all)&&iamb.containsMatchIn(all))
 }
 private fun rhymeTail(word:String):String{
  val at=word.indexOfLast{it in vowels};if(at<0)return ""
  val raw=word.substring(at).replace('ё','о').replace('я','а').replace('ю','у')
  val last=raw.last();val devoiced=mapOf('б' to 'п','в' to 'ф','г' to 'к','д' to 'т','ж' to 'ш','з' to 'с')[last]?:last
  return raw.dropLast(1)+devoiced
 }
 fun clean(answer:String,query:String,verse:Boolean):String?{
  val raw=answer.trim().removePrefix("Amen AI: ").removePrefix("AI: ").trim()
  if(raw.isBlank()||cjk.containsMatchIn(raw)&&!cjk.containsMatchIn(query)&&!Regex("китайск|японск|перевод|переведи",RegexOption.IGNORE_CASE).containsMatchIn(query))return null
  val safe=TonePolicy.sanitize(AssistancePolicy.filter(raw))?:return null
  if(safe==AssistancePolicy.REDIRECT&&!AssistancePolicy.blocked(query))return null
  if(verse){
   val lines=safe.lines().map{it.trim().trim('*').trim()}.filter{it.isNotBlank()}
   if(lines.size!=4||lines.any{line->line.lowercase(java.util.Locale.ROOT).count{it in vowels} !in 8..9})return null
   val ends=lines.map{word.findAll(it).lastOrNull()?.value?.lowercase(java.util.Locale.ROOT)?:return null}
   if(ends.distinct().size!=4)return null
   // Orthographic plausibility only: never claims to verify lexical stress or poetic meter.
   val suffixes=ends.map(::rhymeTail)
   if(suffixes.any{it.isBlank()}||!(suffixes[0]==suffixes[1]&&suffixes[2]==suffixes[3]||suffixes[0]==suffixes[2]&&suffixes[1]==suffixes[3]||suffixes[0]==suffixes[3]&&suffixes[1]==suffixes[2]))return null
   return lines.joinToString("\n")
  }
  return safe
 }
}
