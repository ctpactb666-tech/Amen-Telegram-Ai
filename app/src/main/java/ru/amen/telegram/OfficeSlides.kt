package ru.amen.telegram
import java.io.OutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

/** Editable, bounded 16:9 slides. Only literal text and local shapes, no external resources. */
internal object OfficeSlides{
 const val INSTRUCTION="Составь презентацию: от 1 до 8 слайдов. Каждый начни строкой ## Заголовок, затем 1–5 коротких строк текста. Заголовок до 70 символов, строка до 100 символов. Без пояснений вне слайдов, без выдуманных фактов."
 data class Slide(val title:String,val lines:List<String>)
 fun parse(text:String):List<Slide>{
  require(text.length<=12000)
  val rows=text.trim().lines().map{it.trim()}.filter{it.isNotBlank()}.let{r->if(r.size>2&&r.first().startsWith("\u0060\u0060\u0060")&&r.last()=="\u0060\u0060\u0060")r.drop(1).dropLast(1) else r}
  val result=mutableListOf<Slide>();var title="";val lines=mutableListOf<String>()
  fun flush(){if(title.isNotEmpty()){result.add(Slide(title,lines.toList()));lines.clear()}}
  rows.forEach{line->
   if(line.startsWith("## ")){flush();title=line.removePrefix("## ").trim();require(title.isNotBlank())}
   else{require(title.isNotEmpty());lines.add(line.removePrefix("- ").removePrefix("* ").trim())}
  }
  flush();validate(result);return result
 }
 private fun validate(slides:List<Slide>){
  require(slides.size in 1..8&&slides.all{it.title.isNotBlank()&&it.title.length<=70&&it.lines.size in 1..5&&it.lines.all{line->line.isNotBlank()&&line.length<=100}})
 }
 private const val NS="http://schemas.openxmlformats.org"
 private const val P="http://schemas.openxmlformats.org/presentationml/2006/main"
 private const val A="http://schemas.openxmlformats.org/drawingml/2006/main"
 private const val R="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
 private const val HEADER="<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
 private fun esc(text:String)=buildString{
  text.codePoints().forEach{cp->when(cp){38->append("&amp;");60->append("&lt;");62->append("&gt;");else->if(cp in 32..0xD7FF||cp in 0xE000..0xFFFD||cp in 0x10000..0x10FFFF)appendCodePoint(cp)}}
 }
 private fun rel(vararg entries:Triple<String,String,String>)=HEADER+"<Relationships xmlns=\"$NS/package/2006/relationships\">"+entries.joinToString(""){(id,type,target)->"<Relationship Id=\"$id\" Type=\"$R/$type\" Target=\"$target\"/>"}+"</Relationships>"
 private const val GROUP="<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/><a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>"
 private const val MAP="<p:clrMap accent1=\"accent1\" accent2=\"accent2\" accent3=\"accent3\" accent4=\"accent4\" accent5=\"accent5\" accent6=\"accent6\" bg1=\"lt1\" bg2=\"lt2\" tx1=\"dk1\" tx2=\"dk2\" hlink=\"hlink\" folHlink=\"folHlink\"/>"
 private fun wrap(tag:String,inner:String,extra:String="")=HEADER+"<p:$tag xmlns:p=\"$P\" xmlns:a=\"$A\" xmlns:r=\"$R\" $extra>"+inner+"</p:$tag>"
 private fun shape(id:Int,x:Int,y:Int,cx:Int,cy:Int,text:String,size:Int,color:String,bold:Boolean=false):String{
  val b=if(bold)" b=\"1\"" else "";val value=esc(text)
  return """<p:sp><p:nvSpPr><p:cNvPr id="$id" name="Text $id"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln></p:spPr><p:txBody><a:bodyPr wrap="square" lIns="0" rIns="0" tIns="0" bIns="0"><a:normAutofit/></a:bodyPr><a:lstStyle/><a:p><a:r><a:rPr lang="ru-RU" sz="$size"$b><a:solidFill><a:srgbClr val="$color"/></a:solidFill><a:latin typeface="Arial"/></a:rPr><a:t>$value</a:t></a:r><a:endParaRPr lang="ru-RU"/></a:p></p:txBody></p:sp>"""
 }
 private fun slideXml(slide:Slide,index:Int):String{
  val bg="<p:bg><p:bgPr><a:solidFill><a:srgbClr val=\"071B17\"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>"
  val title=shape(2,680000,480000,10800000,1420000,slide.title,3100,"42E6B0",true)
  val rows=slide.lines.mapIndexed{i,line->shape(3+i,900000,2050000+i*790000,10300000,760000,"• "+line,1900,"F2FAF8")}.joinToString("")
  val footer=shape(9,680000,6400000,10800000,300000,"AMEN AI  /  "+index,1000,"89B8AC")
  return wrap("sld","<p:cSld>$bg<p:spTree>$GROUP$title$rows$footer</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>")
 }
 private fun theme():String{
  val colors=listOf("dk1" to "071B17","lt1" to "F2FAF8","dk2" to "12352B","lt2" to "B3C9C7","accent1" to "42E6B0","accent2" to "36C8B2","accent3" to "78B6A1","accent4" to "D4B65F","accent5" to "719BCE","accent6" to "C48786","hlink" to "36C8B2","folHlink" to "78B6A1").joinToString(""){(n,v)->"<a:$n><a:srgbClr val=\"$v\"/></a:$n>"}
  val fonts=listOf("majorFont","minorFont").joinToString(""){"<a:$it><a:latin typeface=\"Arial\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:$it>"}
  val fills=(1..3).joinToString(""){"<a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill>"}
  val ln=(1..3).joinToString(""){"<a:ln w=\"12700\"><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln>"}
  val effects=(1..3).joinToString(""){"<a:effectStyle><a:effectLst/></a:effectStyle>"}
  return HEADER+"<a:theme xmlns:a=\"$A\" name=\"Amen\"><a:themeElements><a:clrScheme name=\"Amen\">$colors</a:clrScheme><a:fontScheme name=\"Arial\">$fonts</a:fontScheme><a:fmtScheme name=\"Amen\"><a:fillStyleLst>$fills</a:fillStyleLst><a:lnStyleLst>$ln</a:lnStyleLst><a:effectStyleLst>$effects</a:effectStyleLst><a:bgFillStyleLst>$fills</a:bgFillStyleLst></a:fmtScheme></a:themeElements></a:theme>"
 }
 fun write(out:OutputStream,slides:List<Slide>){
  validate(slides)
  val files=linkedMapOf<String,String>()
  val ids=slides.indices.joinToString(""){"<p:sldId id=\""+(256+it)+"\" r:id=\"rId"+(it+2)+"\"/>"}
  files["ppt/presentation.xml"]=wrap("presentation","<p:sldMasterIdLst><p:sldMasterId id=\"2147483648\" r:id=\"rId1\"/></p:sldMasterIdLst><p:sldIdLst>$ids</p:sldIdLst><p:sldSz cx=\"12192000\" cy=\"6858000\"/><p:notesSz cx=\"6858000\" cy=\"9144000\"/>")
  files["_rels/.rels"]=rel(Triple("rId1","officeDocument","ppt/presentation.xml"))
  files["ppt/_rels/presentation.xml.rels"]=rel(*(listOf(Triple("rId1","slideMaster","slideMasters/slideMaster1.xml"))+slides.indices.map{Triple("rId"+(it+2),"slide","slides/slide"+(it+1)+".xml")}).toTypedArray())
  files["ppt/slideMasters/slideMaster1.xml"]=wrap("sldMaster","<p:cSld><p:spTree>$GROUP</p:spTree></p:cSld>$MAP<p:sldLayoutIdLst><p:sldLayoutId id=\"2147483649\" r:id=\"rId1\"/></p:sldLayoutIdLst><p:txStyles><p:titleStyle/><p:bodyStyle/><p:otherStyle/></p:txStyles>")
  files["ppt/slideMasters/_rels/slideMaster1.xml.rels"]=rel(Triple("rId1","slideLayout","../slideLayouts/slideLayout1.xml"),Triple("rId2","theme","../theme/theme1.xml"))
  files["ppt/slideLayouts/slideLayout1.xml"]=wrap("sldLayout","<p:cSld name=\"Blank\"><p:spTree>$GROUP</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>","type=\"blank\" preserve=\"1\"")
  files["ppt/slideLayouts/_rels/slideLayout1.xml.rels"]=rel(Triple("rId1","slideMaster","../slideMasters/slideMaster1.xml"))
  files["ppt/theme/theme1.xml"]=theme()
  slides.forEachIndexed{i,slide->
   val n=i+1;files["ppt/slides/slide$n.xml"]=slideXml(slide,n)
   files["ppt/slides/_rels/slide$n.xml.rels"]=rel(Triple("rId1","slideLayout","../slideLayouts/slideLayout1.xml"))
  }
  val types=files.keys.filter{it.endsWith(".xml")}.joinToString(""){path->
   val type=when{path=="ppt/presentation.xml"->"application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml";path.contains("/slideMasters/")->"application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml";path.contains("/slideLayouts/")->"application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml";path.contains("/theme/")->"application/vnd.openxmlformats-officedocument.theme+xml";else->"application/vnd.openxmlformats-officedocument.presentationml.slide+xml"}
   "<Override PartName=\"/$path\" ContentType=\"$type\"/>"
  }
  files["[Content_Types].xml"]=HEADER+"<Types xmlns=\"$NS/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>$types</Types>"
  ZipOutputStream(out).use{zip->files.forEach{(name,xml)->zip.putNextEntry(ZipEntry(name));zip.write(xml.toByteArray(Charsets.UTF_8));zip.closeEntry()}}
 }
}
