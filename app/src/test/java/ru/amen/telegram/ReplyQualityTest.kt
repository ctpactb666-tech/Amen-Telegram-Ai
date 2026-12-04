package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ReplyQualityTest{
 @Test fun catchesStructuralErrors(){
  assertTrue(ReplyQuality.verseRequested("составь четверостишье четырехстопным ямбом, тема кот"))
  assertTrue(ReplyQuality.verseRequested("нет рифмы","составь четверостишье ямбом"))
  assertFalse(ReplyQuality.verseRequested("какое ударение?","составь четверостишье ямбом"))
  assertTrue(ReplyQuality.verseRequested("А где рифма?","составь четверостишье ямбом"))
  assertFalse(ReplyQuality.verseRequested("перевод слова culpa","составь четверостишье ямбом"))
  assertEquals(TokenCounts(12L,24L),ReplyQuality.addUsage(TokenCounts(5L,9L),TokenCounts(7L,15L)))
  assertEquals(TokenCounts(null,24L),ReplyQuality.addUsage(TokenCounts(null,9L),TokenCounts(7L,15L)))
  assertNull(ReplyQuality.clean("Красота не обязана быть 强行ной","а где красота?",false))
  assertNull(ReplyQuality.clean("Сидит у окна кот,\nСидит у окна кот,\nСидит у окна кот,\nСидит у окна кот.","четверостишье ямбом",true))
  assertNotNull(ReplyQuality.clean("На мягких лапах ходит кот,\nУ печки песенку поёт.\nКогда весь дом уходит спать,\nОн будет звёзды охранять.","четверостишье ямбом",true))
  assertNull(ReplyQuality.clean(AssistancePolicy.REDIRECT,"нарисуешь картинку кота?",false))
  assertNull(ReplyQuality.clean("На мягких лапах ходит кот,\nОн тихо смотрит на луну.\nКогда весь дом уходит спать,\nОн видит свет в окне домов.","четверостишье ямбом",true))
 }
}
