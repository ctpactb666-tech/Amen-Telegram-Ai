package ru.amen.telegram
import java.io.OutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

/** Minimal editable Office Open XML document; plain text only, no macros or external links. */
internal object OfficeDocument{
 private fun escape(text:String):String=buildString{
  text.codePoints().forEach{cp->
   when(cp){
    38->append("&amp;");60->append("&lt;");62->append("&gt;")
    9->append(" ");else->if(cp in 32..0xD7FF||cp in 0xE000..0xFFFD||cp in 0x10000..0x10FFFF)appendCodePoint(cp)
   }
  }
 }
 fun write(out:OutputStream,body:String){
  require(body.isNotBlank()&&body.length<=50000)
  val contentTypes="""<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
  val relations="""<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
  val document=buildString{
   append("""<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
   body.lines().forEach{line->append("""<w:p><w:r><w:rPr><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">""");append(escape(line));append("</w:t></w:r></w:p>")}
   append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr></w:body></w:document>""")
  }
  ZipOutputStream(out).use{zip->
   listOf("[Content_Types].xml" to contentTypes,"_rels/.rels" to relations,"word/document.xml" to document).forEach{(name,xml)->zip.putNextEntry(ZipEntry(name));zip.write(xml.toByteArray(Charsets.UTF_8));zip.closeEntry()}
  }
 }
}
