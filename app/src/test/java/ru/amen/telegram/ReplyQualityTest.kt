package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ReplyQualityTest{
 @Test fun catchesStructuralErrors(){
  assertTrue(ReplyQuality.verseRequested("составь четверостишье четырехстопным ямбом, тема кот"))
  assertTrue(ReplyQuality.verseRequested("нет рифмы","составь четверостишье ямбом"))
  assertFalse(ReplyQuality.verseRequested("какое ударение?","составь четверостишье ямбом"))
  assertNull(ReplyQuality.clean("Красота не обязана быть 强行ной","а где красота?",false))
  assertNull(ReplyQuality.clean("Сидит у окна кот,\nСидит у окна кот,\nСидит у окна кот,\nСидит у окна кот.","четверостишье ямбом",true))
  assertNotNull(ReplyQuality.clean("На мягких лапах ходит кот,\nУ печки песенку поёт.\nКогда весь дом уходит спать,\nОн будет звёзды охранять.","четверостишье ямбом",true))
  assertNull(ReplyQuality.clean(AssistancePolicy.REDIRECT,"нарисуешь картинку кота?",false))
 }
}
