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
    fun supported(name:String)=name.endsWith(".task",true)||name.endsWith(".gguf",true)
    fun validate(file:File,name:String){
        require(supported(name)&&file.length()>0){"Неверный формат модели"}
        if(name.endsWith(".gguf",true))require(file.inputStream().use{input-> val header=ByteArray(4);var n=0;while(n<4){val read=input.read(header,n,4-n);if(read<=0)break;n+=read};n==4&&header.contentEquals(byteArrayOf(71,71,85,70))}){"Файл не содержит заголовок GGUF"}
    }
    fun list(context: Context)=directory(context).listFiles()?.filter{it.isFile&&supported(it.name)}?.sortedBy{it.name}?:emptyList()
    suspend fun download(context:Context,source:String,sha256:String,hfToken:String="",progress:(Long,Long)->Unit):File{
        val u=URL(source)
        require(hfToken.isBlank()||hfToken.matches(Regex("hf_[A-Za-z0-9]+"))){"Неверный формат HF-токена. Нужен токен чтения Hugging Face."}
        require(u.protocol=="https"&&u.userInfo==null){"Нужна HTTPS-ссылка"}
        val name=File(u.path).name
        require(supported(name)&&name.length<=180){"Ссылка должна вести на .task или .gguf"}
        require(sha256.isBlank()||sha256.matches(Regex("[a-fA-F0-9]{64}"))){"SHA-256 должен содержать 64 шестнадцатеричных символа"}
        val dir=directory(context); val target=File(dir,name)
        require(!target.exists()){"Файл уже существует. Удали его или выбери существующую модель."}
        val temp=File.createTempFile("download-",".part",dir)
        var connection:HttpsURLConnection?=null
        try{
            var next=u
            var redirects=0
            while(true){
                currentCoroutineContext().ensureActive()
                require(next.protocol=="https"&&next.userInfo==null){"Небезопасное перенаправление"}
                val c=next.openConnection() as HttpsURLConnection
                connection=c
                c.instanceFollowRedirects=false;c.connectTimeout=15000;c.readTimeout=20000
                if(redirects==0&&next.host.equals("huggingface.co",true)&&hfToken.isNotBlank())c.setRequestProperty("Authorization","Bearer "+hfToken)
                if(c.responseCode in listOf(301,302,303,307,308)){
                    val location=c.getHeaderField("Location")?:error("Нет адреса перенаправления")
                    next=URL(next,location);c.disconnect();connection=null
                    redirects++;check(redirects<=5){"Слишком много перенаправлений"};continue
                }
                val code=c.responseCode
                if(code!=200){
                    val hf=next.host.equals("huggingface.co",true)
                    val gated=hf&&c.getHeaderField("X-Error-Code").equals("GatedRepo",true)
                    error(when{
                        gated->"HTTP "+code+": прими условия модели на Hugging Face и сохрани токен чтения."
                        hf&&code==401->"HTTP 401: Hugging Face требует вход или действительный HF-токен."
                        hf&&code==403->"HTTP 403: проверь разрешения токена и доступ к модели."
                        code==403&&!hf->"HTTP 403: файловый сервер отклонил загрузку. Проверь сеть/VPN."
                        code==404->"HTTP 404: файл модели не найден."
                        code==429->"HTTP 429: сервер ограничил загрузки. Повтори позже."
                        else->"HTTP "+code+": не удалось скачать файл модели."
                    })
                }
                break
            }
            val c=checkNotNull(connection)
            check(!c.contentType.orEmpty().contains("text/html",true)){"Ссылка вернула HTML вместо модели"}
            val total=c.contentLengthLong
            if(total>0)check(total<=dir.usableSpace-64L*1024*1024){"Недостаточно места"}
            val digest=MessageDigest.getInstance("SHA-256")
            var bytes=0L
            c.inputStream.use{input->temp.outputStream().use{out->
                val buffer=ByteArray(128*1024)
                while(true){
                    currentCoroutineContext().ensureActive()
                    val n=input.read(buffer);if(n<0)break
                    check(dir.usableSpace>64L*1024*1024+n){"Недостаточно места"}
                    out.write(buffer,0,n);digest.update(buffer,0,n);bytes+=n
                    progress(bytes,total)
                }
            }}
            currentCoroutineContext().ensureActive()
            check(bytes>0&&(total<0||bytes==total)){"Неполная загрузка"}
            val hash=digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }
            check(sha256.isBlank()||hash.equals(sha256,true)){"SHA-256 не совпадает"}
            validate(temp,name)
            check(!target.exists()&&temp.renameTo(target)){"Не удалось сохранить модель"}
            return target
        }finally{connection?.disconnect();temp.delete()}
    }
}
