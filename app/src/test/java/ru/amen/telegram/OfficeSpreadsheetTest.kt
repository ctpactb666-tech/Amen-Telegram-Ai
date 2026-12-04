package ru.amen.telegram
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.junit.Assert.*
class OfficeSpreadsheetTest{
 @Test fun parsesAndCreatesNumericAndSafeTextCells(){
  val rows=OfficeSpreadsheet.parse("| Товар | Цена | Код |\n| --- | --- | --- |\n| Книга & ручка | 12.50 | 001 |\n| =SUM(A1:A2) | -2 | 002 |")
  assertEquals(3,rows.size)
  val out=ByteArrayOutputStream();OfficeSpreadsheet.write(out,rows)
  val entries=mutableMapOf<String,String>()
  ZipInputStream(ByteArrayInputStream(out.toByteArray())).use{z->while(true){val e=z.nextEntry?:break;entries[e.name]=z.readBytes().toString(Charsets.UTF_8);z.closeEntry()}}
  assertEquals(5,entries.size)
  entries.values.forEach{xml->DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))}
  val sheet=entries.getValue("xl/worksheets/sheet1.xml")
  assertTrue(sheet.contains("<c r=\"B2\"><v>12.50</v></c>"))
  assertTrue(sheet.contains("Книга &amp; ручка"))
  assertTrue(sheet.contains(">001</t>"))
  assertTrue(sheet.contains("=SUM(A1:A2)"))
  assertFalse(sheet.contains("<f>"))
 }
 @Test fun rejectsProseAndRaggedRows(){
  assertEquals(listOf(listOf("A","B"),listOf("1","2")),OfficeSpreadsheet.parse("A\tB\n1\t2"))
  assertTrue(runCatching{OfficeSpreadsheet.parse("Обычный ответ без таблицы")}.isFailure)
  assertTrue(runCatching{OfficeSpreadsheet.parse("A\tB\n1\t2\t3")}.isFailure)
 }
}
