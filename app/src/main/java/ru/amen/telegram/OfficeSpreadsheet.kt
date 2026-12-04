package ru.amen.telegram
import java.io.OutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

/** Plain editable cells, no formulas, macros, hyperlinks or external relationships. */
internal object OfficeSpreadsheet{
 const val INSTRUCTION="Выведи только прямоугольную таблицу: первая строка — заголовки; столбцы разделены символом TAB, строки — переносом. Допустима Markdown-таблица с |. Не добавляй пояснений, формул и выдуманных исходных чисел. Не больше 20 столбцов и 200 строк."
 private val number=Regex("-?(?:0|[1-9][0-9]{0,11})(?:\\.[0-9]{1,6})?")
 private val divider=Regex(":?-{3,}:?")
 fun parse(body:String):List<List<String>>{
  require(body.length<=50000)
  val lines=body.trim().lines().map{it.trimEnd('\r')}.filter{it.isNotBlank()}.let{rows->
   if(rows.size>=3&&rows.first().trim().startsWith("\u0060\u0060\u0060")&&rows.last().trim()=="\u0060\u0060\u0060")rows.drop(1).dropLast(1) else rows
  }
  require(lines.size in 2..201){"Требуется таблица с заголовками"}
  val markdown=lines.first().trim().startsWith("|")
  val rows=if(markdown){
   require(lines.all{it.trim().startsWith("|")&&it.trim().endsWith("|")})
   val cells=lines.map{it.trim().removePrefix("|").removeSuffix("|").split('|').map(String::trim)}
   require(cells.size>=3&&cells[1].size==cells[0].size&&cells[1].all{divider.matches(it)})
   listOf(cells[0])+cells.drop(2)
  }else{
   require(lines.all{it.contains('\t')})
   lines.map{it.split('\t').map(String::trim)}
  }
  validate(rows)
  return rows
 }
 private fun validate(rows:List<List<String>>){
  require(rows.size in 2..200)
  val width=rows.first().size
  require(width in 2..20&&rows.first().all{it.isNotBlank()}&&rows.all{it.size==width&&it.all{cell->cell.length<=2000}})
 }
 private fun xml(text:String)=buildString{
  text.codePoints().forEach{cp->
   when(cp){38->append("&amp;");60->append("&lt;");62->append("&gt;");else->if(cp in 32..0xD7FF||cp in 0xE000..0xFFFD||cp in 0x10000..0x10FFFF)appendCodePoint(cp)}
  }
 }
 fun write(out:OutputStream,rows:List<List<String>>){
  validate(rows)
  val types="""<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>"""
  val root="""<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
  val book="""<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Таблица" sheetId="1" r:id="rId1"/></sheets></workbook>"""
  val rel="""<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>"""
  val sheet=buildString{
   append("""<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>""")
   rows.first().indices.forEach{i->
    val width=(rows.maxOf{it[i].length}+3).coerceIn(12,55)
    append("<col min=\""+(i+1)+"\" max=\""+(i+1)+"\" width=\""+width+"\" customWidth=\"1\"/>")
   }
   append("</cols><sheetData>")
   rows.forEachIndexed{r,row->
    append("<row r=\""+(r+1)+"\">")
    row.forEachIndexed{c,value->
     val cell=('A'+c).toString()+(r+1)
     if(r>0&&number.matches(value))append("<c r=\""+cell+"\"><v>"+value+"</v></c>")
     else append("<c r=\""+cell+"\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"+xml(value)+"</t></is></c>")
    }
    append("</row>")
   }
   append("</sheetData></worksheet>")
  }
  ZipOutputStream(out).use{zip->
   listOf("[Content_Types].xml" to types,"_rels/.rels" to root,"xl/workbook.xml" to book,"xl/_rels/workbook.xml.rels" to rel,"xl/worksheets/sheet1.xml" to sheet).forEach{(name,xml)->zip.putNextEntry(ZipEntry(name));zip.write(xml.toByteArray(Charsets.UTF_8));zip.closeEntry()}
  }
 }
}
