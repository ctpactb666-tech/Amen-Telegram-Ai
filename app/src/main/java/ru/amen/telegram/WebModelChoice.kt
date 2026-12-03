package ru.amen.telegram
import android.content.Context
import android.os.SystemClock
import java.net.URI

internal object WebModelChoice {
 val providers=listOf("Groq","OpenRouter","Gemini","OpenAI","Mistral AI","Grok / xAI","DeepSeek","Свой сервер")
 data class Online(val provider:String,val model:String)
 fun encode(provider:String,model:String)="online:"+provider+"|"+model
 fun online(value:String):Online? {
  if(!value.startsWith("online:"))return null
  val parts=value.removePrefix("online:").split('|',limit=2)
  if(parts.size!=2||parts[0] !in providers||parts[1].isBlank()||parts[1].length>180||parts[1].any{it.isISOControl()||it=='|'})return null
  return Online(parts[0],parts[1])
 }
 fun valid(value:String)=ReplyModel.validName(value)||online(value)!=null
 fun label(value:String)=online(value)?.let{it.provider+" · "+it.model}?:value
 fun endpoint(s:Store,o:Online):String?=runCatching {
  val u=URI(Api.endpoint(o.provider,s))
  require(u.scheme=="https"&&!u.host.isNullOrBlank()&&u.userInfo==null&&u.query==null&&u.fragment==null)
  u.toString().trimEnd('/')
 }.getOrNull()
 fun ready(context:Context,s:Store,value:String):Boolean {
  val o=online(value)?:return ReplyModel.ready(context,value)
  return endpoint(s,o)!=null&&runCatching{s.secret("key_"+o.provider).trim().let{it.isNotBlank()&&it.none{c->c.isWhitespace()||c.isISOControl()}}}.getOrDefault(false)&&ModelPolicy.allowed(ModelPolicy.mode(s),o.provider,ModelPolicy.freeConfirmed(s,o.provider,o.model))
 }
 fun cloudBody(s:Store,value:String):String? {
  val o=online(value)?:return null
  val endpoint=endpoint(s,o)?:return null
  val host=URI(endpoint).host
  return "Хочешь пообщаться? Я ИИ, новые сообщения и контекст беседы обрабатывает "+o.provider+(if(o.provider=="Свой сервер")" ("+host+")" else "")+". Напиши «Да» в чат или ответом на это сообщение. Для остановки напиши «Отключить»."
 }
 fun cloudNotice(s:Store,value:String):String=cloudBody(s,value)?.let{LocalReplyProtocol.webDisclose(it)}.orEmpty()
 fun consentConfig(s:Store,value:String):String?=online(value)?.let{o->endpoint(s,o)?.let{value+"|"+it}}
 fun configured(s:Store)=providers.mapNotNull{p->s.get("model_"+p).trim().takeIf{it.isNotBlank()}?.let{encode(p,it)}?.takeIf{online(it)!=null}}
 fun options(context:Context,s:Store)=configured(s)+ReplyModel.installed(context).map{it.name}
 fun fallback(context:Context,s:Store):String{
  if(!s.flag("web_auto_fallback",true))return ""
  return s.get("web_local_fallback").takeIf{ReplyModel.ready(context,it)}?:ReplyModel.installed(context).singleOrNull()?.name.orEmpty()
 }
}
internal class WebOnlineSession {
 private val grants=mutableSetOf<String>()
 private val notices=mutableSetOf<String>()
 private val blocked=mutableMapOf<String,Long>()
 private data class Turn(val question:String,val answer:String,val at:Long)
 private val turns=mutableMapOf<String,Turn>()
 private val contextGrants=mutableSetOf<String>()
 fun clear(){grants.clear();notices.clear();turns.clear();contextGrants.clear()}
 fun clearContext(){turns.clear()}
 fun forget(t:WebReplyPolicy.Target){val prefix=t.peer+"|"+t.topic+"|";grants.removeAll{it.startsWith(prefix)};notices.removeAll{it.startsWith(prefix)};contextGrants.removeAll{it.startsWith(prefix)};turns.keys.removeAll{it.startsWith(prefix)}}
 fun forget(t:WebReplyPolicy.Target,sender:String){val prefix=t.peer+"|"+t.topic+"|"+sender+"|";grants.removeAll{it.startsWith(prefix)};notices.removeAll{it.startsWith(prefix)};contextGrants.removeAll{it.startsWith(prefix)};turns.keys.removeAll{it.startsWith(prefix)}}
 fun sender(command:String):String?=when {
  command.startsWith("@text:")->"private"
  command.startsWith("@group:")->command.substringAfter(':').substringBefore(':').takeIf{it.matches(Regex("[1-9][0-9]{0,18}"))}
  else->null
 }
 fun phrase(provider:String,endpoint:String)="Разрешаю передавать мои новые сообщения в "+provider+" ("+endpoint+")"
 private fun key(t:WebReplyPolicy.Target,sender:String,config:String)=t.peer+"|"+t.topic+"|"+sender+"|"+config
 fun allowed(t:WebReplyPolicy.Target,sender:String,config:String)=key(t,sender,config) in grants
 fun grant(t:WebReplyPolicy.Target,sender:String,config:String){forget(t,sender);grants.add(key(t,sender,config))}
 fun acceptNotice(s:Store,t:WebReplyPolicy.Target,sender:String,model:String,notice:String):Boolean {
  val config=WebModelChoice.consentConfig(s,model)?:return false
  if(notice.isBlank()||notice!=WebModelChoice.cloudNotice(s,model))return false
  if(if(t.peer.startsWith("-"))!sender.matches(Regex("[1-9][0-9]{0,18}")) else sender!="private")return false
  grant(t,sender,config);contextGrants.add(key(t,sender,config));return true
 }
 fun granted(s:Store,t:WebReplyPolicy.Target,sender:String,model:String):Boolean=WebModelChoice.consentConfig(s,model)?.let{allowed(t,sender,it)}?:false
 fun recordAnswer(s:Store,t:WebReplyPolicy.Target,command:String,model:String,question:String,answer:String){
  val who=sender(command)?:return
  val config=WebModelChoice.consentConfig(s,model)?:return
  val k=key(t,who,config)
  if(k !in contextGrants||k !in grants)return
  val now=SystemClock.elapsedRealtime()
  turns.entries.removeAll{now-it.value.at>300000L}
  if(turns.size>=200&&!turns.containsKey(k))turns.remove(turns.keys.minBy{turns.getValue(it).at})
  turns[k]=Turn(question.take(500),answer.removePrefix("Amen AI: ").take(900),SystemClock.elapsedRealtime())
 }
 fun noticeOnce(t:WebReplyPolicy.Target,sender:String,config:String)=notices.add(key(t,sender,config))
 fun fallbackStatus(status:Int)=status==402||status==429
 fun answer(context:Context,s:Store,target:WebReplyPolicy.Target,command:String,query:String,model:String,conversation:String):String?{
  LearnedManuals(s).direct(query)?.let{return it}
  val o=WebModelChoice.online(model)?:return WeatherReply.answer(s,query)?:Api.localReply(context,s,query,conversation,model)
  val endpoint=WebModelChoice.endpoint(s,o)?:return null
  val config=model+"|"+endpoint
  val sender=sender(command)
  val fallback by lazy(LazyThreadSafetyMode.NONE){WebModelChoice.fallback(context,s)}
  fun local():String?{
   if(fallback.isBlank())return null
   return try{Api.localReply(context,s,query,conversation,fallback,keepOverride=false)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){s.log("Локальная резервная модель недоступна");null}
  }
  if(sender==null)return local() // Voice and legacy local-only requests never go to cloud.
  val phrase=phrase(o.provider,endpoint)
  if(query.trim().equals(phrase,true)){
   grant(target,sender,config)
   return "Спасибо! Теперь могу отвечать через "+o.provider+". Для отзыва напиши «Отключить ответы ИИ»."
  }
  // Local quick replies are permitted only after the existing local opt-in gate. Never send this text to a provider.
  DialoguePolicy.quick(query,java.time.LocalTime.now().hour,s.flag("reply_social_emoji",true),conversation.isNotBlank())?.let{return "Amen AI: "+it}
  if(!allowed(target,sender,config)){
   if(noticeOnce(target,sender,config))return WebModelChoice.cloudBody(s,model)
   return local()
  }
  if(SystemClock.elapsedRealtime()<(blocked[config]?:0L))return local()?: "Сейчас облачная модель на паузе. Локальный резерв не настроен."
  val k=key(target,sender,config)
  val turn=turns[k]?.takeIf{ k in contextGrants && SystemClock.elapsedRealtime()-it.at in 0L..300000L }
  val weather=WeatherReply.answer(s,query)
  if(weather!=null)return weather
  return try{Api.webCloudReply(context,s,o,endpoint,query,turn?.question.orEmpty(),turn?.answer.orEmpty())}
  catch(e:Api.HttpFailure){
   if(!fallbackStatus(e.status)&&e.status !in 500..599&&e.status!=408) return local()?: "Сейчас модель недоступна. Попробуй немного позже."
   val pause=when(e.status){402->3600000L;429->maxOf(900000L,e.retryAfterMs);else->120000L}
   blocked[config]=SystemClock.elapsedRealtime()+pause
   s.log("Онлайн-модель на паузе (HTTP "+e.status+"); "+if(fallback.isBlank())"локальный резерв не настроен" else "включён локальный резерв")
   local()?: "Облачная модель временно недоступна ("+e.status+"). Попробуй позже."
  }catch(e:java.io.IOException){
   blocked[config]=SystemClock.elapsedRealtime()+120000L
   local()?: "Облачная модель недоступна из-за сети. Попробуй позже."
  }
 }
}
