package ru.amen.telegram
import java.io.InputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource
import org.w3c.dom.Element

/** Bounded local text extraction. No macro execution, network, formula evaluation or external relationships. */
internal object DocumentText{
 const val MAX_FILE=16*1024*1024
 private const val MAX_EXPANDED=24*1024*1024
 private const val MAX_PART=4*1024*1024
 private const val MAX_TEXT=24000
 data class Result(val text:String,val limited:Boolean)
 fun format(name:String)=name.substringAfterLast('.',"").lowercase(java.util.Locale.ROOT).takeIf{it in listOf("txt","docx","xlsx","pptx","pdf")}
 private fun read(input:InputStream,limit:Int):ByteArray{
  val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
  while(true){val n=input.read(buffer);if(n<0)break;if(n==0)continue;require(n<=limit-out.size()){"Файл превышает лимит"};out.write(buffer,0,n)}
  return out.toByteArray()
 }
 private fun decode(bytes:ByteArray)=Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
 private fun xml(bytes:ByteArray):Element{
  val text=decode(bytes)
  require(!text.contains("<!DOCTYPE",true)&&!text.contains("<!ENTITY",true)){"DTD и внешние сущности запрещены"}
  val factory=DocumentBuilderFactory.newInstance().apply{isNamespaceAware=true;isExpandEntityReferences=false}
  val parser=factory.newDocumentBuilder()
  parser.setEntityResolver{_,_->throw org.xml.sax.SAXException("External entities disabled")}
  return parser.parse(InputSource(StringReader(text))).documentElement
 }
 private fun elements(root:Element,ns:String,name:String):List<Element>{
  val nodes=root.getElementsByTagNameNS(ns,name)
  require(nodes.length<=50000){"Слишком сложная структура документа"}
  return (0 until nodes.length).mapNotNull{nodes.item(it) as? Element}
 }
 private const val W="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
 private const val S="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
 private const val P="http://schemas.openxmlformats.org/drawingml/2006/main"
 private fun texts(root:Element,ns:String,name:String)=elements(root,ns,name).joinToString(""){it.textContent}
 private fun relevant(name:String,kind:String)=when(kind){
  "docx"->name=="word/document.xml"
  "xlsx"->name=="xl/sharedStrings.xml"||name.matches(Regex("xl/worksheets/sheet[1-9][0-9]{0,5}\\.xml"))
  "pptx"->name.matches(Regex("ppt/slides/slide[1-9][0-9]{0,5}\\.xml"))
  else->false
 }
 fun extract(input:InputStream,kind:String):Result{
  require(kind in listOf("txt","docx","xlsx","pptx"))
  val bytes=read(input,MAX_FILE)
  if(kind=="txt"){val t=decode(bytes);require(t.isNotBlank());return Result(t.take(MAX_TEXT),t.length>MAX_TEXT)}
  val parts=linkedMapOf<String,ByteArray>();var total=0;var entries=0
  ZipInputStream(ByteArrayInputStream(bytes)).use{zip->
   while(true){
    val entry=zip.nextEntry?:break
    require(++entries<=512){"Слишком много частей документа"}
    val data=read(zip,minOf(MAX_PART,MAX_EXPANDED-total));total+=data.size
    if(relevant(entry.name,kind)){require(!parts.containsKey(entry.name));parts[entry.name]=data}
    zip.closeEntry()
   }
  }
  require(parts.isNotEmpty()){"Формат файла не подтверждён"}
  val out=StringBuilder();var limited=false
  fun append(value:String){val left=MAX_TEXT-out.length;if(value.length>left)limited=true;if(left>0)out.append(value.take(left))}
  when(kind){
   "docx"->{
    val root=xml(checkNotNull(parts["word/document.xml"]));require(root.namespaceURI==W&&root.localName=="document")
    elements(root,W,"p").forEach{append(texts(it,W,"t")+"\n")}
   }
   "xlsx"->{
    val shared=parts["xl/sharedStrings.xml"]?.let{elements(xml(it),S,"si").map{cell->texts(cell,S,"t")}}.orEmpty()
    val sheets=parts.keys.filter{it.startsWith("xl/worksheets/")}.sortedBy{it.substringAfterLast("sheet").substringBefore('.').toInt()}
    require(sheets.isNotEmpty())
    sheets.forEach{name->
     val root=xml(parts.getValue(name));require(root.namespaceURI==S&&root.localName=="worksheet")
     append("\nЛист "+name.substringAfterLast("sheet").substringBefore('.')+" (номер XML-части)\n")
     elements(root,S,"row").forEach{row->
      val cells=elements(row,S,"c").map{cell->
       val raw=texts(cell,S,"v");val type=cell.getAttribute("t")
       val value=when(type){"s"->shared.getOrNull(raw.toIntOrNull()?:-1)?: "[строка недоступна]";"inlineStr"->texts(cell,S,"t");"b"->if(raw=="1")"TRUE" else if(raw=="0")"FALSE" else raw;else->raw}
       cell.getAttribute("r")+": "+value+(if(elements(cell,S,"f").isNotEmpty())" [сохранённое значение формулы]" else "")
      }
      append(cells.joinToString(" | ")+"\n")
     }
    }
   }
   "pptx"->parts.keys.sortedBy{it.substringAfterLast("slide").substringBefore('.').toInt()}.forEach{name->
    append("\nСлайд "+name.substringAfterLast("slide").substringBefore('.')+" (номер XML-части)\n")
    elements(xml(parts.getValue(name)),P,"p").forEach{append(texts(it,P,"t")+"\n")}
   }
  }
  require(out.toString().isNotBlank()){"Текст не найден"}
  return Result(out.toString().trim(),limited)
 }
}
