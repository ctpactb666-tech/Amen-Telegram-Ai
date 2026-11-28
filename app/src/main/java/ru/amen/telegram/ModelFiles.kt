package ru.amen.telegram
import android.content.Context
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

object ModelFiles {
    fun directory(context: Context)=File(context.filesDir,"models").apply{mkdirs()}
    fun list(context: Context)=directory(context).listFiles()?.filter{it.isFile&&it.name.endsWith(".task",true)}?.sortedBy{it.name}?:emptyList()
    suspend fun download(context:Context,source:String,sha256:String,progress:(Long,Long)->Unit):File{
        val u=URL(source)
        require(u.protocol=="https"&&u.userInfo==null){"Нужна HTTPS-ссылка"}
        val name=File(u.path).name
        require(name.endsWith(".task",true)&&name.length<=180){"Ссылка должна вести на .task"}
        require(sha256.isBlank()||sha256.matches(Regex("[a-fA-F0-9]{64}"))){"SHA-256 должен содержать 64 шестнадцатеричных символа"}
        val dir=directory(context); val target=File(dir,name)
        require(!target.exists()){"Файл уже существует. Удали его или выбери существующую модель."}
        val temp=File.createTempFile("download-",".part",dir)
        val c=u.openConnection() as HttpsURLConnection
        try{
            c.instanceFollowRedirects=false;c.connectTimeout=15000;c.readTimeout=20000
            check(c.responseCode==200){"HTTP "+c.responseCode+"; требуется прямая ссылка без переадресации"}
            val total=c.contentLengthLong
            if(total>0)check(total<=dir.usableSpace-64L*1024*1024){"Недостаточно места"}
            val digest=MessageDigest.getInstance("SHA-256")
            var bytes=0L
            c.inputStream.use{input->temp.outputStream().use{out->
                val buffer=ByteArray(128*1024)
                while(true){
                    currentCoroutineContext().ensureActive()
                    val n=input.read(buffer);if(n<0)break
                    out.write(buffer,0,n);digest.update(buffer,0,n);bytes+=n
                    progress(bytes,total)
                }
            }}
            currentCoroutineContext().ensureActive()
            check(bytes>0&&(total<0||bytes==total)){"Неполная загрузка"}
            val hash=digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }
            check(sha256.isBlank()||hash.equals(sha256,true)){"SHA-256 не совпадает"}
            check(!target.exists()&&temp.renameTo(target)){"Не удалось сохранить модель"}
            return target
        }finally{c.disconnect();temp.delete()}
    }
}
