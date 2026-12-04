package ru.amen.telegram
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.junit.Assert.*
class OfficeDocumentTest{
 @Test fun writesValidEditablePackage(){
  val out=ByteArrayOutputStream();OfficeDocument.write(out,"Привет & <мир>\nВторая строка 🐈")
  val entries=mutableMapOf<String,String>()
  ZipInputStream(ByteArrayInputStream(out.toByteArray())).use{zip->
   while(true){val e=zip.nextEntry?:break;entries[e.name]=zip.readBytes().toString(Charsets.UTF_8);zip.closeEntry()}
  }
  assertEquals(setOf("[Content_Types].xml","_rels/.rels","word/document.xml"),entries.keys)
  assertTrue(entries.getValue("word/document.xml").contains("Привет &amp; &lt;мир&gt;"))
  entries.values.forEach{xml->DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))}
 }
}
