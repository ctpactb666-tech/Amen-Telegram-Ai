package ru.amen.telegram
import android.content.Context
import java.io.File
import java.util.UUID

internal object ArtifactQuota {
 const val MIB=1024L*1024L
 val choices=listOf(512,1024,2048,5120,10240,20480)
 fun limit(mib:Int)=mib.takeIf{it in choices}?:2048
 fun fits(used:Long,extra:Long,limit:Long)=used>=0&&extra>=0&&limit>=used&&extra<=limit-used
 fun valid(name:String)=name.matches(Regex("amen-[a-f0-9]{8}\\.(pdf|txt|docx|xlsx|pptx|png|jpg|webp)"))
}
internal object ArtifactStorage{
 private fun dir(c:Context)=File(c.filesDir,"amen-artifacts").apply{check(isDirectory||mkdirs()){"Не удалось открыть хранилище"}}
 private fun staging(c:Context)=File(c.filesDir,"amen-artifacts-staging").apply{check(isDirectory||mkdirs())}
 private fun legacy(c:Context)=File(c.cacheDir,"share")
 fun limitMiB(s:Store)=ArtifactQuota.limit(s.get("artifact_storage_mib").toIntOrNull()?:2048)
 fun setLimit(s:Store,mib:Int){require(mib in ArtifactQuota.choices);s.putDurable("artifact_storage_mib",mib.toString())}
 private fun validFiles(dir:File)=dir.listFiles().orEmpty().filter{it.isFile&&ArtifactQuota.valid(it.name)}
 @Synchronized fun files(c:Context):List<File> = (validFiles(dir(c))+validFiles(legacy(c))).distinctBy{it.name}.sortedByDescending{it.lastModified()}
 @Synchronized fun migrateLegacy(c:Context){
  val destination=dir(c)
  validFiles(legacy(c)).forEach{old->val next=File(destination,old.name);if(!next.exists())old.renameTo(next)}
 }
 @Synchronized fun used(c:Context)=files(c).sumOf{it.length()}
 fun free(c:Context)=dir(c).usableSpace
 @Synchronized fun find(c:Context,name:String):File?{
  if(!ArtifactQuota.valid(name))return null
  return File(dir(c),name).takeIf{it.isFile}?:File(legacy(c),name).takeIf{it.isFile}
 }
 @Synchronized fun stage(c:Context,ext:String):File{
  require(ext in listOf("pdf","txt","docx","xlsx","pptx","png","jpg","webp"))
  val s=Store(c);val limit=limitMiB(s)*ArtifactQuota.MIB
  check(ArtifactQuota.fits(used(c),1,limit)){"Лимит файлов исчерпан. Удали ненужные файлы или увеличь лимит."}
  check(free(c)>=ArtifactQuota.MIB){"Недостаточно места на устройстве"}
  val d=staging(c)
  d.listFiles().orEmpty().filter{it.isFile&&ArtifactQuota.valid(it.name)&&System.currentTimeMillis()-it.lastModified()>86400000L}.forEach{it.delete()}
  repeat(10){
   val file=File(d,"amen-"+UUID.randomUUID().toString().take(8)+"."+ext)
   if(find(c,file.name)==null&&file.createNewFile())return file
  }
  error("Не удалось создать временный файл")
 }
 @Synchronized fun commit(c:Context,file:File):File{
  require(file.parentFile==staging(c)&&ArtifactQuota.valid(file.name)&&file.isFile)
  val limit=limitMiB(Store(c))*ArtifactQuota.MIB
  check(file.length()>0&&ArtifactQuota.fits(used(c),file.length(),limit)){"Лимит хранилища исчерпан"}
  val dest=File(dir(c),file.name);check(!dest.exists()&&file.renameTo(dest)){"Не удалось сохранить файл"}
  return dest
 }
 @Synchronized fun delete(c:Context,name:String):Boolean{
  if(!ArtifactQuota.valid(name))return false
  val targets=listOf(File(dir(c),name),File(legacy(c),name)).filter{it.isFile}
  return targets.isNotEmpty()&&targets.map{it.delete()}.all{it}
 }
}
