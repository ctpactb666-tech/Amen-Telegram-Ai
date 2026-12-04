package ru.amen.telegram
import android.app.Presentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebView
import java.util.concurrent.atomic.AtomicBoolean

/** Private presentation containing only Amen's WebView. Never mirrors the device display. */
internal class WebServiceDisplay(private val context:Context):AutoCloseable {
 private var display:VirtualDisplay?=null
 private var reader:ImageReader?=null
 private var worker:HandlerThread?=null
 private var presentation:Presentation?=null
 private var view:WebView?=null
 private val requested=AtomicBoolean(false)
 private val frameLock=Any()
 internal data class Frame(val bitmap:Bitmap,val capturedAt:Long)
 private var frame:Frame?=null
 private var closed=false
 fun attach(web:WebView){
  check(!closed&&display==null)
  val w=540;val h=960
  val thread=HandlerThread("AmenWebFrames").apply{start()};worker=thread
  val input=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);reader=input
  input.setOnImageAvailableListener({source->
   runCatching{
    source.acquireLatestImage()?.use{image->
     if(requested.getAndSet(false)){
      val plane=image.planes[0];val padded=plane.rowStride/plane.pixelStride
      val buffer=plane.buffer
      val bitmap=Bitmap.createBitmap(padded,h,Bitmap.Config.ARGB_8888)
      try{
       buffer.rewind()
       if(buffer.remaining()>=bitmap.byteCount)bitmap.copyPixelsFromBuffer(buffer)
       else {
        val row=IntArray(w)
        for(y in 0 until h){
         for(x in 0 until w){
          val i=y*plane.rowStride+x*plane.pixelStride
          val r=buffer.get(i).toInt() and 255;val g=buffer.get(i+1).toInt() and 255;val b=buffer.get(i+2).toInt() and 255;val a=buffer.get(i+3).toInt() and 255
          row[x]=(a shl 24) or (r shl 16) or (g shl 8) or b
         }
         bitmap.setPixels(row,0,w,0,y,w,1)
        }
       }
       val cropped=Bitmap.createBitmap(bitmap,0,0,w,h)
       synchronized(frameLock){if(closed)cropped.recycle() else {frame?.bitmap?.recycle();frame=Frame(cropped,android.os.SystemClock.elapsedRealtime())}}
       if(cropped!==bitmap)bitmap.recycle()
      }catch(e:Exception){bitmap.recycle();throw e}
     }
    }
   }
  },Handler(thread.looper))
  val manager=context.getSystemService(DisplayManager::class.java)
  val vd=checkNotNull(manager.createVirtualDisplay("Amen Web",w,h,180,input.surface,DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY))
  display=vd
  val window=Presentation(context,vd.display)
  presentation=window;view=web
  window.window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
  window.setContentView(web)
  window.show()
  window.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT)
 }
 fun preview():Frame?=synchronized(frameLock){
  if(closed)return null
  requested.set(true);view?.postInvalidateOnAnimation()
  val result=frame;frame=null;result
 }
 fun discardPreview(){synchronized(frameLock){requested.set(false);frame?.bitmap?.recycle();frame=null}}
 override fun close(){
  synchronized(frameLock){closed=true;frame?.bitmap?.recycle();frame=null}
  requested.set(false)
  runCatching{view?.let{v->(v.parent as? ViewGroup)?.removeView(v)}}
  runCatching{presentation?.dismiss()};presentation=null;view=null
  runCatching{display?.release()};display=null
  runCatching{reader?.setOnImageAvailableListener(null,null);reader?.close()};reader=null
  worker?.quitSafely();worker=null
 }
}
