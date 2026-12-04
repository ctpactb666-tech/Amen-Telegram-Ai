package ru.amen.telegram
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.Locale

internal data class LearningRevision(val manuals:String,val examples:String,val guidance:String,val enabled:Boolean,val useExamples:Boolean,val publicExamples:Boolean,val cloud:Boolean)
internal data class ManualRule(val id:String,val questions:List<String>,val answer:String)
internal data class LearnedManual(val id:String,val title:String,val enabled:Boolean,val publicUse:Boolean,val rules:List<ManualRule>)
internal object ManualMatch {
 fun normalize(s:String)=Regex("[^\\p{L}\\p{N}]+").replace(s.lowercase(Locale.ROOT).replace('ё','е')," ").trim()
 fun match(question:String,rules:List<ManualRule>):ManualRule?{
  val q=normalize(question)
  if(q.isBlank())return null
  return rules.firstOrNull{r->r.questions.any{normalize(it)==q}}
 }
 fun outputLimit(question:String,economy:Boolean):Int=if(!economy)640 else if(question.length>160||Regex("(?iu)подроб|пошаг|инструкц|реферат|объясни|переустанов|настроить").containsMatchIn(question))640 else 256
}
internal class LearnedManuals(private val s:Store){
 companion object {
  private val lock=Any();const val SCM="scm"
  private var cachedCipher:String?=null
  private var cachedItems:List<LearnedManual> = emptyList()
 }
 private fun creator()=LearnedManual("creator","Иван Амен — создатель Amen Telegram AI",true,true,listOf(
  ManualRule("bio",listOf("Кто такой Иван Амен","Кто такой Иван Амин","Кто такой Ivan Amen","Кто твой хозяин","Кто твой создатель","Кто тебя создал","Кто твой разработчик","Кто разработал тебя","Кто твой владелец","Как зовут твоего создателя","Расскажи об Иване Амене","Кто создал Amen Telegram AI"),"Мой создатель — Иван Амен (Ivan Amen), создатель приложения Amen Telegram AI."),
  ManualRule("work",listOf("Чем занимается Иван Амен","Что разрабатывает Иван Амен","Чем занимается твой создатель","Какие проекты у Ивана Амена"),"Иван Амен создал Amen Telegram AI."),
  ManualRule("scm_customer",listOf("Кто заказчик SCM Bot","Кто заказал SCM бот","Кто такая Мария SCM","Кто такая Мария Тамана","Кто такая @Scm_maria","Кто @Scm_maria"),"Мария (@Scm_maria) — заказчица SCM Bot."),
  ManualRule("scm_developer",listOf("Кто разработчик SCM Bot","Кто создал SCM Bot","Кто создал бота SCM","Кто разработал SCM бот"),"Мария (@Scm_maria) — заказчица SCM Bot. Имя разработчика SCM Bot не подтверждено.")
 ))
 private fun product()=LearnedManual("amen_product","Amen Telegram AI — программа и приобретение",true,true,listOf(
  ManualRule("description",listOf("Что умеет эта программа","Что умеет программа","Что умеет Amen Telegram AI","Что ты умеешь","Что ты можешь","Какие у тебя возможности","Расскажи о своих возможностях","Что умеет приложение","Расскажи о программе Amen Telegram AI","Что такое Amen Telegram AI","Что за программа","Для чего нужна эта программа","Что ты умеешь делать","Как работает Amen Telegram AI"),"Amen Telegram AI — персональный ИИ-помощник для Telegram, созданный Иваном Аменом. Он подключается к личному аккаунту через Telegram Web либо к боту через BotFather и Telegram Business. В разрешённых чатах, группах и топиках помощник может вести переписку, отвечать на вопросы, помогать с программами, компьютерами, телефонами, учебой, рассказывать анекдоты и играть в текстовые игры. Поддерживает облачные модели, включая Groq и OpenAI, локальные GGUF-модели и собственный совместимый HTTPS AI-сервер. Есть редактируемая база знаний, методички, примеры общения, экономия облачных токенов, локальный резерв и бесплатные расширенные настройки Root PRO. Фоновая работа предусмотрена, но зависит от Android и Telegram Web. Пользователь сам выбирает разрешённые чаты, модель и правила ответов. Для обычной беседы требуется согласие собеседника; публичные справки могут отвечать на явные вопросы без него. Для прекращения общения можно написать «Отключить»."),
  ManualRule("access",listOf("Какие у тебя доступы","К чему у тебя есть доступ","Какие доступы имеет программа","Какие права у приложения","Какие разрешения нужны программе","Ты видишь все чаты","Какие чаты ты видишь","Ты можешь читать чужие переписки","Есть ли у тебя root доступ"),"Я работаю только в чатах и топиках, разрешённых владельцем приложения, через подключённый Telegram Web или Bot API. Личный аккаунт видит те чаты, к которым у него уже есть доступ; бот — только доступные ему сообщения и подключённые Business-диалоги. Я не получаю автоматически доступ ко всем чатам, чужим аккаунтам, паролям, SMS, банковским данным, контактам телефона или системному Root. Владелец управляет доступом, настройками фоновой работы, уведомлениями, выбором модели и локальными знаниями. Облачная обработка обычного диалога требует согласия на выбранного провайдера. Локальная модель работает на телефоне. Я не выполняю административные действия SCM Bot без соответствующих полномочий."),
  ManualRule("buy",listOf("Сколько стоит программа","Сколько стоит Amen Telegram AI","Как купить программу","Где купить Amen Telegram AI","Где скачать Amen Telegram AI","Можно скачать бесплатно","Сколько стоит приложение","Где скачать приложение","Как приобрести приложение","Как купить Amen Telegram AI","Сколько стоит Root PRO"),"По условиям разработчика Amen Telegram AI не распространяется свободно и стоит 100 TON. Для покупки обратись непосредственно к Ивану Амену. Root PRO в самом приложении бесплатный: отдельной покупки или ключа активации не требуется. Я не принимаю оплату и не выдаю лицензии самостоятельно."),
  ManualRule("name",listOf("Как называется программа","Как называется приложение","Через какую программу ты пишешь","С какого приложения ты пишешь","Кто создатель программы с которой ты пишешь","Как называется твоя программа"),"Я общаюсь через Amen Telegram AI — приложение, созданное Иваном Аменом, создателем Amen Telegram AI.")
 ))
 private fun seed():List<LearnedManual>{
  val aliases=mapOf(
   "start" to listOf("Как пользоваться SCM Bot","Помогите с ботом","Как пользоваться ботом"),
   "register" to listOf("Как зарегистрироваться в SCM","Как добавить ник и тег","Как изменить ник и тег"),
   "party" to listOf("Как записаться на сбор","Как участвовать в сборе","Как стать спонсором"),
   "ticket" to listOf("Как купить билеты","Как купить билеты на сбор","Как докупить билеты"),
   "receipt" to listOf("Как отправить чек","Как загрузить чек"),
   "guest" to listOf("Как стать гостем","Как использовать гостевой пропуск","Как стать гостем за ебалы"),
   "profile" to listOf("Как добавить второй профиль","Как отменить участие"),
   "status" to listOf("Как проверить запись на сбор","Где посмотреть список участников"),
   "support" to listOf("Где поддержка SCM","Как обратиться в поддержку SCM"),
   "admin" to listOf("Почему админ не подтвердил чек","Как вернуть деньги за сбор","Как разблокировать аккаунт SCM")
  )
  return listOf(LearnedManual(SCM,"Помощь пользователям SCM Bot",true,s.flag("web_scm_help",true),ScmPublicHelp.replies.map{(id,answer)->ManualRule(id,aliases[id].orEmpty(),answer)}))
 }
 private fun write(items:List<LearnedManual>){
  val a=JSONArray()
  items.forEach{m->a.put(JSONObject().put("id",m.id).put("title",m.title).put("enabled",m.enabled).put("public",m.publicUse).put("rules",JSONArray(m.rules.map{r->JSONObject().put("id",r.id).put("questions",JSONArray(r.questions)).put("answer",r.answer)})))}
  s.saveSecret("learned_manuals_v1",a.toString(),true)
  cachedCipher=s.get("secret_learned_manuals_v1");cachedItems=items
 }
 private fun read():List<LearnedManual>{
  val cipher=s.get("secret_learned_manuals_v1")
  if(cipher.isNotBlank()&&cipher==cachedCipher)return cachedItems
  val raw=s.secret("learned_manuals_v1")
  if(raw.isBlank()){val initial=seed();write(initial);return initial}
  val a=JSONArray(raw)
  val items=(0 until a.length()).map{i->val m=a.getJSONObject(i);val rs=m.getJSONArray("rules");LearnedManual(m.getString("id"),m.getString("title"),m.optBoolean("enabled"),m.optBoolean("public"),(0 until rs.length()).map{j->val r=rs.getJSONObject(j);val qs=r.getJSONArray("questions");ManualRule(r.getString("id"),(0 until qs.length()).map{qs.getString(it)},r.getString("answer"))})}
  cachedCipher=cipher;cachedItems=items
  return items
 }
 fun revision():LearningRevision{all();return LearningRevision(s.get("secret_learned_manuals_v1"),s.get("secret_learning_examples"),s.get("secret_shared_learning_guidance_v1"),s.flag("learning",true),s.flag("learn_examples",true),s.flag("public_examples",false),s.flag("web_learning_cloud",false))}
 fun all()=synchronized(lock){
  var rows=read()
  if(!s.flag("amen_product_manual_seed_v1")){
   if(rows.none{it.id=="amen_product"}){rows=rows+product();write(rows)}
   s.setFlag("amen_product_manual_seed_v1",true)
  }
  if(!s.flag("creator_manual_seed_v1")){
   val updated=if(rows.any{it.id=="creator"})rows else rows+creator()
   write(updated)
   s.setFlag("creator_manual_seed_v1",true)
   rows=updated
  }
  if(!s.flag("scm_roles_corrected_v3")){
   val canonical=creator()
   val reserved=canonical.rules.map{it.id}.toSet()+setOf("city")
   rows=read().map{m->
    if(m.id=="creator")m.copy(title=canonical.title,rules=canonical.rules+m.rules.filterNot{it.id in reserved}) else if(m.id=="amen_product")m.copy(rules=m.rules.map{r->if(r.id=="name")r.copy(answer="Я общаюсь через Amen Telegram AI — приложение, созданное Иваном Аменом.") else r}) else m
   }
   write(rows);s.setFlag("scm_roles_corrected_v3",true)
  }
  rows
 }
 fun active()=if(s.flag("learning",true))all().filter{it.enabled} else emptyList()
 fun remove(ids:Set<String>)=synchronized(lock){write(read().filterNot{it.id in ids})}
 fun configure(id:String,enabled:Boolean,publicUse:Boolean)=synchronized(lock){write(read().map{if(it.id==id)it.copy(enabled=enabled,publicUse=publicUse) else it})}
 fun save(title:String,questions:String,answer:String,publicUse:Boolean,packId:String?=null,ruleId:String?=null)=synchronized(lock){
  val name=title.trim();val qs=questions.lines().map{it.trim()}.filter{ManualMatch.normalize(it).isNotBlank()}.distinctBy{ManualMatch.normalize(it)}
  require(name.length in 1..100&&qs.size in 1..20&&qs.all{it.length<=250}&&answer.trim().length in 1..2500){"Заполни название, варианты вопроса и ответ (до 2500 символов)"}
  val old=read()
  val previous=if(packId!=null)old.firstOrNull{it.id==packId}?:error("Набор удалён") else old.firstOrNull{it.title.equals(name,true)}
  require(previous!=null||old.size<30){"Удалите ненужный набор"}
  require(old.sumOf{it.rules.size}<200||ruleId!=null){"Удалите ненужный ответ"}
  val rule=ManualRule(ruleId?:UUID.randomUUID().toString(),qs,answer.trim())
  val new=LearnedManual(previous?.id?:UUID.randomUUID().toString(),name,previous?.enabled?:true,publicUse,(previous?.rules.orEmpty().filterNot{it.id==ruleId}+rule))
  val updated=old.filterNot{it.id==new.id}+new
  require(updated.sumOf{m->m.rules.sumOf{r->r.questions.sumOf{it.length}}}<=50000){"Слишком много вариантов вопросов; сократи список"}
  write(updated)
 }
 fun saveDocumentReference(title:String,question:String,answer:String,publicUse:Boolean,approved:Boolean)=synchronized(lock){
  require(DocumentLearningPolicy.valid(title,question,answer,approved)){"Проверь название, вопрос, ответ и разрешение"}
  require(read().none{it.title.equals(title.trim(),true)}){"Название уже занято. Выбери другое название для новой методички."}
  save(title,question,answer,publicUse)
 }
 fun removeRule(pack:String,rule:String)=synchronized(lock){write(read().map{if(it.id==pack)it.copy(rules=it.rules.filterNot{r->r.id==rule}) else it}.filter{it.rules.isNotEmpty()})}
 fun direct(question:String,filter:(String)->Boolean={true}):String?{
  if(!s.flag("learning",true))return null
  val norm=ManualMatch.normalize(question)
  if(norm.isBlank())return null
  if(filter("examples")&&s.flag("learn_examples",true)&&s.flag("public_examples",false)){
   runCatching{LearningStore(s).examples().firstOrNull{it.enabled&&it.publicUse&&ManualMatch.normalize(it.prompt)==norm}?.answer}.getOrNull()?.let{return it}
  }
  return active().filter{it.publicUse&&filter(it.id)}.firstNotNullOfOrNull{m->ManualMatch.match(question,m.rules)?.answer}
 }
 fun publicRules(filter:(String)->Boolean={true}):JSONArray=JSONArray(active().filter{it.publicUse&&filter(it.id)}.flatMap{m->m.rules.map{r->JSONObject().put("id",m.id+"."+r.id).put("questions",JSONArray(r.questions.map{ManualMatch.normalize(it)}))}})
 fun publicAnswer(key:String,question:String):String?=active().filter{it.publicUse}.firstNotNullOfOrNull{m->m.rules.firstOrNull{m.id+"."+it.id==key&&ManualMatch.match(question,listOf(it))!=null}?.answer}
 fun scmAnswer(key:String,consented:Boolean):String?=active().firstOrNull{it.id==SCM&&(it.publicUse||consented)}?.rules?.firstOrNull{it.id==key}?.answer
 fun scmAvailable()=active().any{it.id==SCM&&it.rules.isNotEmpty()}
 fun scmPublic()=active().any{it.id==SCM&&it.publicUse&&it.rules.isNotEmpty()}
}
