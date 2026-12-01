package ru.amen.telegram
import android.content.Context
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.io.EOFException
import javax.net.ssl.SSLException
import kotlinx.coroutines.delay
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
    private class Retryable(message:String,cause:Throwable?=null):IOException(message,cause)
    private fun <T> network(block:()->T):T=try{block()}catch(e:SSLException){throw e}catch(e:IOException){throw Retryable("Соединение прервано",e)}
    suspend fun download(context:Context,source:String,sha256:String,hfToken:String="",waiting:(String)->Unit={},progress:(Long,Long)->Unit):File{
        val u=URL(source)
        require(hfToken.isBlank()||hfToken.matches(Regex("hf_[A-Za-z0-9]+"))){"Неверный формат HF-токена"}
        require(u.protocol=="https"&&u.userInfo==null){"Нужна HTTPS-ссылка"}
        val name=File(u.path).name
        require(supported(name)&&name.length<=180){"Ссылка должна вести на .task или .gguf"}
        require(sha256.isBlank()||sha256.matches(Regex("[a-fA-F0-9]{64}"))){"Некорректная контрольная сумма SHA-256"}
        val dir=directory(context);val target=File(dir,name)
        require(!target.exists()){"Файл уже существует. Выбери установленную модель."}
        val temp=File.createTempFile("download-",".part",dir)
        var validator:String?=null
        var expectedTotal=-1L
        var attempts=0
        try{
            while(true){
                currentCoroutineContext().ensureActive()
                var connection:HttpsURLConnection?=null
                try{
                    if(validator==null&&temp.length()>0)temp.outputStream().use{}
                    val offset=temp.length()
                    var next=u
                    var redirects=0
                    while(true){
                        currentCoroutineContext().ensureActive()
                        require(next.protocol=="https"&&next.userInfo==null){"Небезопасное перенаправление"}
                        val c=next.openConnection() as HttpsURLConnection
                        connection=c
                        c.instanceFollowRedirects=false;c.connectTimeout=30000;c.readTimeout=60000
                        c.setRequestProperty("Accept-Encoding","identity")
                        if(offset>0){c.setRequestProperty("Range","bytes="+offset+"-");c.setRequestProperty("If-Range",checkNotNull(validator))}
                        if(redirects==0&&next.host.equals("huggingface.co",true)&&hfToken.isNotBlank())c.setRequestProperty("Authorization","Bearer "+hfToken)
                        val code=network{c.responseCode}
                        if(code in listOf(301,302,303,307,308)){
                            val location=c.getHeaderField("Location")?:error("Нет адреса перенаправления")
                            next=URL(next,location);c.disconnect();connection=null
                            redirects++;check(redirects<=8){"Слишком много перенаправлений"};continue
                        }
                        if(code==416&&offset>0){validator=null;expectedTotal=-1L;throw Retryable("Сервер изменил диапазон загрузки")}
                        if(code in listOf(408,425,500,502,503,504))throw Retryable("HTTP "+code)
                        if(code!=200&&code!=206){
                            error(when(code){401,403->"HTTP "+code+": сервер отклонил доступ к модели.";404->"HTTP 404: файл модели не найден.";429->"HTTP 429: сервер ограничил загрузки. Повтори позже.";else->"HTTP "+code+": не удалось скачать файл модели."})
                        }
                        break
                    }
                    val c=checkNotNull(connection)
                    check(!c.contentType.orEmpty().contains("text/html",true)){"Ссылка вернула HTML вместо модели"}
                    val encoding=c.getHeaderField("Content-Encoding")
                    check(encoding.isNullOrBlank()||encoding.equals("identity",true)){"Сервер вернул неподдерживаемое кодирование"}
                    val tag=DownloadRange.strongTag(c.getHeaderField("ETag"))
                    val resumed=network{c.responseCode}==206
                    var bytes=if(resumed)offset else 0L
                    val total=if(resumed){
                        val range=DownloadRange.total(c.getHeaderField("Content-Range"),offset)
                        if(offset<=0||tag==null||tag!=validator||range==null||(expectedTotal>0&&range!=expectedTotal)){
                            validator=null;expectedTotal=-1L;throw Retryable("Сервер не подтвердил докачку; начинаю заново")
                        }
                        range
                    }else c.contentLengthLong
                    if(!resumed){validator=tag;expectedTotal=total;temp.outputStream().use{}}
                    if(total>0)check(total-bytes<=dir.usableSpace-64L*1024*1024){"Недостаточно места"}
                    progress(bytes,total)
                    val input=network{c.inputStream}
                    input.use{stream->java.io.FileOutputStream(temp,resumed).use{out->
                        val buffer=ByteArray(128*1024)
                        while(true){
                            currentCoroutineContext().ensureActive()
                            val n=network{stream.read(buffer)};if(n<0)break
                            check(dir.usableSpace>64L*1024*1024+n){"Недостаточно места"}
                            check(total<0||bytes+n<=total){"Сервер прислал лишние данные"}
                            out.write(buffer,0,n);bytes+=n;progress(bytes,total)
                        }
                    }}
                    if(bytes<=0||(total>=0&&bytes!=total))throw Retryable("Неполная загрузка")
                    break
                }catch(e:Retryable){
                    attempts++
                    if(attempts>6)throw IllegalStateException("Сеть недоступна после шести повторов: "+e.message)
                    val wait=DownloadRange.retrySeconds(attempts)
                    waiting("Ожидание сети · повтор через "+wait+" с")
                    delay(wait*1000L)
                }finally{connection?.disconnect()}
            }
            currentCoroutineContext().ensureActive()
            if(sha256.isNotBlank()){
                waiting("Проверка SHA-256")
                val digest=MessageDigest.getInstance("SHA-256")
                temp.inputStream().use{input->val buffer=ByteArray(128*1024);while(true){currentCoroutineContext().ensureActive();val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
                val hash=digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
                check(hash.equals(sha256,true)){"SHA-256 не совпадает"}
            }
            validate(temp,name)
            check(!target.exists()&&temp.renameTo(target)){"Не удалось сохранить модель"}
            return target
        }finally{temp.delete()}
    }
}
internal object DownloadRange{
    fun strongTag(value:String?)=value?.trim()?.takeIf{it.length>=2&&it.first()=='"'&&it.last()=='"'}
    fun total(header:String?,offset:Long):Long?{
        val m=Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+)").matchEntire(header.orEmpty())?:return null
        val start=m.groupValues[1].toLongOrNull()?:return null
        val end=m.groupValues[2].toLongOrNull()?:return null
        val total=m.groupValues[3].toLongOrNull()?:return null
        return total.takeIf{start==offset&&start>=0&&end>=start&&end==total-1}
    }
    fun retrySeconds(attempt:Int)=when(attempt){1->5L;2->15L;3->30L;else->60L}
}
