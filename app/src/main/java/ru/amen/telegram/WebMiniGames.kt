package ru.amen.telegram
/** In-memory game state per consenting participant and chat. Advance only after observed send. */
internal class WebMiniGames {
 private data class Game(val kind:String,val board:String="",val hint:Int=0)
 private data class Entry(val game:Game,val at:Long)
 private data class Pending(val question:String,val answer:String,val game:Game?,val at:Long)
 private val states=mutableMapOf<String,Entry>()
 private val pending=mutableMapOf<String,Pending>()
 fun clear(){states.clear();pending.clear()}
 fun removePrefix(prefix:String){states.keys.removeAll{it.startsWith(prefix)};pending.keys.removeAll{it.startsWith(prefix)}}
 fun active(key:String,now:Long):Boolean{
  states.entries.removeAll{now-it.value.at !in 0L..300000L}
  pending.entries.removeAll{now-it.value.at !in 0L..120000L}
  return states.containsKey(key)
 }
 private val lines=listOf(listOf(0,1,2),listOf(3,4,5),listOf(6,7,8),listOf(0,3,6),listOf(1,4,7),listOf(2,5,8),listOf(0,4,8),listOf(2,4,6))
 private fun win(b:String,c:Char)=lines.any{line->line.all{b[it]==c}}
 private fun place(b:String,i:Int,c:Char)=b.replaceRange(i,i+1,c.toString())
 private fun board(b:String)=(0..2).joinToString("\n"){r->(0..2).joinToString(" | "){c->val i=r*3+c;if(b[i]=='-')(i+1).toString() else b[i].toString()}}
 fun reply(key:String,question:String,now:Long):String?{
  val current=if(active(key,now))states[key]?.game else null
  val q=question.trim().lowercase(java.util.Locale.ROOT).replace('ё','е').trimEnd('!','?','.')
  fun result(text:String,next:Game?):String{
   if(pending.size>=100&&!pending.containsKey(key))pending.remove(pending.keys.first())
   pending[key]=Pending(question,text,next,now);return text
  }
  if(q.contains("крестики")&&q.contains("нолики")){val b="---------";return result("Играем! Ты — X, я — O. Выбери свободную клетку от 1 до 9.\n"+board(b),Game("ttt",b))}
  if((q.contains("угадай")||q.contains("угадывать")||q.contains("угадаем"))&&q.contains("фильм"))return result("Загадал фильм! Подсказка: главный герой узнаёт, что мир вокруг него — компьютерная симуляция. Назови фильм или попроси подсказку.",Game("film"))
  if(current==null)return null
  if(q in setOf("закончить игру","стоп игра","не хочу играть","выход из игры"))return result("Хорошо, закончили игру.",null)
  if(current.kind=="film"){
   if(q.contains("матрица"))return result("Верно! Это «Матрица». Отлично угадал! 🎬",null)
   if(q in setOf("сдаюсь","не знаю","ответ","что за фильм"))return result("Это «Матрица». Хочешь сыграть ещё?",null)
   if(q in setOf("старт","начали","ты загадывай","я буду","да","готов","готова"))return result("Я загадал фильм, ты угадываешь. Герой узнаёт, что мир вокруг — симуляция. Как называется фильм?",current)
   if(q.contains("подсказ")||q.length<=70&&!q.contains("?")&&!q.startsWith("как ")&&!q.startsWith("кто ")){
    val hints=listOf("Не совсем. Подсказка: фильм вышел в 1999 году.","Ещё подсказка: главного героя зовут Нео.","Последняя подсказка: красная и синяя таблетки.")
    return result(hints[current.hint.coerceAtMost(2)],current.copy(hint=current.hint+1))
   }
   return null
  }
  if(current.kind=="ttt"){
   val move=q.toIntOrNull()?.minus(1)?:Regex("([abcабв])([123])").matchEntire(q)?.let{m->(m.groupValues[2].toInt()-1)*3+"abcабв".indexOf(m.groupValues[1])%3}
   if(move==null)return if(q in setOf("старт","да","мой ход"))result("Твой ход. Выбери свободную клетку.\n"+board(current.board),current) else null
   if(move !in 0..8||current.board[move]!='-')return result("Клетка занята или не существует. Выбери свободную.\n"+board(current.board),current)
   var b=place(current.board,move,'X')
   if(win(b,'X'))return result(board(b)+"\nТы выиграл! 🎉",null)
   if('-' !in b)return result(board(b)+"\nНичья!",null)
   val free=b.indices.filter{b[it]=='-'}
   val ai=free.firstOrNull{win(place(b,it,'O'),'O')}?:free.firstOrNull{win(place(b,it,'X'),'X')}?:free.firstOrNull{it==4}?:free.first()
   b=place(b,ai,'O')
   return when{win(b,'O')->result(board(b)+"\nЯ выиграл! Сыграем ещё?",null);'-' !in b->result(board(b)+"\nНичья!",null);else->result(board(b)+"\nМой ход: "+(ai+1)+". Теперь твой!",Game("ttt",b))}
  }
  return null
 }
 fun confirm(key:String,question:String,answer:String,now:Long){
  val p=pending.remove(key)?:return
  if(p.question!=question||p.answer!=answer||now-p.at !in 0L..120000L)return
  if(p.game==null)states.remove(key) else {
   if(states.size>=100&&!states.containsKey(key))states.remove(states.keys.first())
   states[key]=Entry(p.game,now)
  }
 }
}
