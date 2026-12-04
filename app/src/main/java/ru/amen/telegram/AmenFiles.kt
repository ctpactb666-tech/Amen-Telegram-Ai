package ru.amen.telegram
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID
import java.io.ByteArrayOutputStream
import android.util.Base64

internal object AmenFiles{
 private fun output(c:Context,ext:String):File{
  return ArtifactStorage.stage(c,ext)
 }
 fun uri(c:Context,f:File):Uri=FileProvider.getUriForFile(c,c.packageName+".files",f)
 fun pdf(c:Context,body:String):File{
  require(body.isNotBlank()&&body.length<=50000){"Текст до 50 000 символов"}
  val file=output(c,"pdf")
  val doc=PdfDocument()
  try{
   val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=12f;typeface=Typeface.create("sans-serif",Typeface.NORMAL)}
   val layout=StaticLayout.Builder.obtain(body,0,body.length,paint,499).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(3f,1f).setIncludePad(true).build()
   var line=0;var pageNo=1
   while(line<layout.lineCount){
    val top=layout.getLineTop(line)
    var end=line+1
    while(end<layout.lineCount&&layout.getLineTop(end+1)-top<=722)end++
    val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create())
    val cv=page.canvas
    cv.drawText("Amen Telegram AI",48f,35f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.DKGRAY;textSize=11f})
    cv.save();cv.clipRect(48f,56f,547f,56f+layout.getLineTop(end)-top);cv.translate(48f,56f-top);layout.draw(cv);cv.restore()
    cv.drawText(pageNo.toString(),535f,815f,paint)
    doc.finishPage(page);line=end;pageNo++
   }
   file.outputStream().use{doc.writeTo(it)}
   return ArtifactStorage.commit(c,file)
  }catch(e:Exception){file.delete();throw e}finally{doc.close()}
 }
 fun text(c:Context,body:String):File{
  require(body.isNotBlank()&&body.length<=50000)
  val file=output(c,"txt");try{file.writeText(body,Charsets.UTF_8);return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}
 }
 fun docx(c:Context,body:String):File{
  require(body.isNotBlank()&&body.length<=50000){"Текст до 50 000 символов"}
  val file=output(c,"docx")
  try{file.outputStream().use{OfficeDocument.write(it,body)};return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}
 }
 fun xlsx(c:Context,body:String):File{
  val rows=OfficeSpreadsheet.parse(body)
  val file=output(c,"xlsx")
  try{file.outputStream().use{OfficeSpreadsheet.write(it,rows)};return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}
 }
 fun pptx(c:Context,body:String):File{
  val slides=OfficeSlides.parse(body)
  val file=output(c,"pptx")
  try{file.outputStream().use{OfficeSlides.write(it,slides)};return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}
 }
 fun mime(file:File)=when(file.extension.lowercase(java.util.Locale.ROOT)){"pdf"->"application/pdf";"txt"->"text/plain";"docx"->"application/vnd.openxmlformats-officedocument.wordprocessingml.document";"xlsx"->"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";"pptx"->"application/vnd.openxmlformats-officedocument.presentationml.presentation";"png"->"image/png";"webp"->"image/webp";"jpg"->"image/jpeg";else->"application/octet-stream"}
 fun bitmap(c:Context,uri:Uri):Bitmap{
  val source=ImageDecoder.createSource(c.contentResolver,uri)
  return ImageDecoder.decodeBitmap(source){decoder,info,_->
   val size=info.size;require(size.width>0&&size.height>0&&size.width.toLong()*size.height<=100000000L){"Слишком большое изображение"}
   val scale=minOf(1.0,1600.0/maxOf(size.width,size.height))
   decoder.setTargetSize((size.width*scale).toInt().coerceAtLeast(1),(size.height*scale).toInt().coerceAtLeast(1))
   decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
  }
 }
 fun firstPdfPage(c:Context,uri:Uri):Bitmap{
  val fd=c.contentResolver.openFileDescriptor(uri,"r")?:error("Файл недоступен")
  fd.use{PdfRenderer(it).use{pdf->
   require(pdf.pageCount>0)
   pdf.openPage(0).use{page->
    val scale=minOf(2.0,1600.0/maxOf(page.width,page.height))
    return Bitmap.createBitmap((page.width*scale).toInt().coerceAtLeast(1),(page.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888).also{b->b.eraseColor(Color.WHITE);page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)}
   }
  }}
 }
 fun pdfFrames(c:Context,uri:Uri,start:Int,count:Int):List<String>{
  require(start>=1&&count in 1..3)
  val fd=c.contentResolver.openFileDescriptor(uri,"r")?:error("Файл недоступен")
  fd.use{require(it.statSize in 1L..16*1024*1024L){"PDF должен быть доступен локально и не превышать 16 МБ"};PdfRenderer(it).use{pdf->
   require(start<=pdf.pageCount){"Страница отсутствует"}
   return (start-1 until minOf(pdf.pageCount,start-1+count)).map{index->pdf.openPage(index).use{page->
    val scale=minOf(2.0,1500.0/maxOf(page.width,page.height))
    val bitmap=Bitmap.createBitmap((page.width*scale).toInt().coerceAtLeast(1),(page.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
    try{bitmap.eraseColor(Color.WHITE);page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);jpeg(bitmap)}finally{bitmap.recycle()}
   }}
  }}
 }
 fun jpeg(b:Bitmap):String{
  val out=ByteArrayOutputStream()
  check(b.compress(Bitmap.CompressFormat.JPEG,82,out))
  return "data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
 }
 fun rotate(c:Context,source:Uri):File{
  val b=bitmap(c,source)
  try{val rotated=Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(90f)},true)
   try{val file=output(c,"jpg");try{file.outputStream().use{check(rotated.compress(Bitmap.CompressFormat.JPEG,92,it))};return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}}finally{if(rotated!==b)rotated.recycle()}
  }finally{b.recycle()}
 }
 fun imageResult(c:Context,bytes:ByteArray):File{
  require(bytes.size in 1..8*1024*1024)
  val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
  BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
  require(opts.outWidth>0&&opts.outHeight>0&&opts.outWidth.toLong()*opts.outHeight<=25000000L){"Некорректный результат изображения"}
  val ext=when(opts.outMimeType){"image/png"->"png";"image/jpeg"->"jpg";"image/webp"->"webp";else->error("Неподдерживаемый формат изображения")}
  val file=output(c,ext);try{file.writeBytes(bytes);return ArtifactStorage.commit(c,file)}catch(e:Exception){file.delete();throw e}
 }
}
