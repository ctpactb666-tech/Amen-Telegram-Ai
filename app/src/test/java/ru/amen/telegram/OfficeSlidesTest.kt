package ru.amen.telegram
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.junit.Assert.*
class OfficeSlidesTest{
 @Test fun buildsEditableSlides(){
  val slides=OfficeSlides.parse("## Компьютеры & сети\n- Первое поколение\n## Сегодня\n- <Данные>")
  assertEquals(2,slides.size)
  val out=ByteArrayOutputStream();OfficeSlides.write(out,slides)
  val entries=mutableMapOf<String,String>()
  ZipInputStream(ByteArrayInputStream(out.toByteArray())).use{z->while(true){val e=z.nextEntry?:break;entries[e.name]=z.readBytes().toString(Charsets.UTF_8);z.closeEntry()}}
  assertEquals(13,entries.size)
  entries.values.forEach{xml->DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))}
  assertTrue(entries.getValue("ppt/slides/slide1.xml").contains("Компьютеры &amp; сети"))
  assertTrue(entries.getValue("ppt/slides/slide2.xml").contains("&lt;Данные&gt;"))
  assertTrue(entries.getValue("ppt/presentation.xml").contains("cx=\"12192000\""))
 }
 @Test fun rejectsIncompleteSlides(){
  assertTrue(runCatching{OfficeSlides.parse("Обычный ответ")}.isFailure)
  assertTrue(runCatching{OfficeSlides.parse("## Заголовок")}.isFailure)
  assertTrue(runCatching{OfficeSlides.parse("## Заголовок\n"+"а".repeat(101))}.isFailure)
 }
}
