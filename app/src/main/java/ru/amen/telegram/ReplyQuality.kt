package ru.amen.telegram

internal object ReplyQuality {
 const val FAILURE="Не удалось подготовить достаточно точный ответ на этот вопрос."
 const val INSTRUCTION="Соблюдай исходное задание и контекст. Используй грамотный русский язык, если не запрошен другой. Не вставляй случайные иноязычные слова, псевдонаучные объяснения, выдуманные слова, детский сленг, лишние эмодзи и шутки. На замечание об ошибке отвечай конкретным исправлением. Не оправдывайся устройством модели и не выдумывай её настройки. Не обещай файлы, если их создание не подтверждено приложением. Если задан вопрос о слове, дай его значение, ударение или перевод точно по запросу."
 const val VERSE=" Требуется ровно четыре строки четырёхстопного ямба: чередуй безударный и ударный слоги, допустимы обычные пиррихии; 8 или 9 слогов в строке. Выбери осмысленные рифмы AABB или ABAB с совпадением от ударной гласной, не повторяй одно и то же слово. Проверь смысл, ударения и размер каждой строки. Выведи только четыре строки без названия, комментариев и эмодзи."
 private val four=Regex("четверостиш|четыр[её]хстроч|четыре строк|4 строк",RegexOption.IGNORE_CASE)
 private val iamb=Regex("ямб",RegexOption.IGNORE_CASE)
 private val revise=Regex("^(переделай|исправь|перепиши|попробуй снова|еще раз|ещё раз|нет рифмы)",RegexOption.IGNORE_CASE)
 private val cjk=Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}]")
 private val word=Regex("[а-яё]+",RegexOption.IGNORE_CASE)
 private val vowels="аеёиоуыэюя"
 fun verseRequested(query:String,history:String=""):Boolean{
  val all=query+" "+history
  return (four.containsMatchIn(query)&&iamb.containsMatchIn(query))||
   ((iamb.containsMatchIn(query)||revise.containsMatchIn(query.trim()))&&four.containsMatchIn(all)&&iamb.containsMatchIn(all)&&!query.contains('?'))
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
   return lines.joinToString("\n")
  }
  return safe
 }
}
