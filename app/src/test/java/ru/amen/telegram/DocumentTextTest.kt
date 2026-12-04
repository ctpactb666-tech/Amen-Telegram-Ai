package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
class DocumentTextTest{
 private fun packageWith(name:String,xml:String):ByteArray{
  val out=ByteArrayOutputStream();ZipOutputStream(out).use{z->z.putNextEntry(ZipEntry(name));z.write(xml.toByteArray());z.closeEntry()};return out.toByteArray()
 }
 @Test fun readsGeneratedOfficeFiles(){
  val doc=ByteArrayOutputStream();OfficeDocument.write(doc,"Привет & мир\nВторая строка")
  assertTrue(DocumentText.extract(ByteArrayInputStream(doc.toByteArray()),"docx").text.contains("Привет & мир"))
  val sheet=ByteArrayOutputStream();OfficeSpreadsheet.write(sheet,listOf(listOf("Имя","Цена"),listOf("Книга","12")))
  val cells=DocumentText.extract(ByteArrayInputStream(sheet.toByteArray()),"xlsx").text
  assertTrue(cells.contains("A2: Книга"));assertTrue(cells.contains("B2: 12"))
  val slides=ByteArrayOutputStream();OfficeSlides.write(slides,listOf(OfficeSlides.Slide("Тема",listOf("Факт"))))
  assertTrue(DocumentText.extract(ByteArrayInputStream(slides.toByteArray()),"pptx").text.contains("Факт"))
 }
 @Test fun rejectsExternalEntitiesAndWrongFormat(){
  val xml="""<!DOCTYPE x [<!ENTITY leak SYSTEM "file:///etc/passwd">]><x>&leak;</x>"""
  assertTrue(runCatching{DocumentText.extract(ByteArrayInputStream(packageWith("word/document.xml",xml)),"docx")}.isFailure)
  assertTrue(runCatching{DocumentText.extract(ByteArrayInputStream("plain".toByteArray()),"docx")}.isFailure)
  val large="я".repeat(25000)
  val result=DocumentText.extract(ByteArrayInputStream(large.toByteArray()),"txt")
  assertEquals(24000,result.text.length);assertTrue(result.limited)
 }
}
