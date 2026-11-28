package ru.amen.telegram

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.UUID

enum class TaskStatus(val label:String){ OPEN("В работе"), REVIEW("Черновик готов"), DONE("Выполнено"), CANCELLED("Отменено") }
enum class TaskPriority(val label:String){ LOW("Низкий"), NORMAL("Обычный"), HIGH("Высокий") }
data class AmenTask(val id:String,val title:String,val details:String,val due:Long,val priority:TaskPriority,
 val status:TaskStatus=TaskStatus.OPEN,val draft:String="",val notified:Boolean=false,val revision:Long=0)
object TaskPolicy{
 fun active(t:AmenTask)=t.status==TaskStatus.OPEN||t.status==TaskStatus.REVIEW
 fun due(t:AmenTask,now:Long)=active(t)&&!t.notified&&t.due>0&&t.due<=now
 fun next(tasks:List<AmenTask>)=tasks.filter{active(it)&&!it.notified&&it.due>0}.minOfOrNull{it.due}
 fun sorted(tasks:List<AmenTask>)=tasks.sortedWith(compareBy<AmenTask>{!active(it)}.thenByDescending{it.priority.ordinal}.thenBy{if(it.due>0)it.due else Long.MAX_VALUE}.thenBy{it.title})
 private val formatter=DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT)
 fun parseDue(value:String):Long{
  if(value.isBlank())return 0
  val local=LocalDateTime.parse(value.trim(),formatter)
  val zone=ZoneId.systemDefault()
  val offsets=zone.rules.getValidOffsets(local)
  require(offsets.size==1){"Неоднозначное местное время из-за перевода часов"}
  return local.toInstant(offsets.single()).toEpochMilli().also{require(it>0)}
 }
 fun formatDue(value:Long)=if(value==0L)"" else java.time.Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).format(formatter)
}
class TaskStore(context:Context){
 private val s=Store(context)
 private fun read():List<AmenTask>{
  val raw=s.secret("owner_tasks_v1")
  val a=JSONArray(raw.ifBlank{"[]"})
  return (0 until a.length()).map{val o=a.getJSONObject(it);AmenTask(o.getString("id"),o.getString("title"),o.optString("details"),o.optLong("due"),TaskPriority.valueOf(o.getString("priority")),TaskStatus.valueOf(o.getString("status")),o.optString("draft"),o.optBoolean("notified"),o.optLong("revision"))}
 }
 private fun write(items:List<AmenTask>){
  val a=JSONArray()
  items.forEach{t->a.put(JSONObject().put("id",t.id).put("title",t.title).put("details",t.details).put("due",t.due).put("priority",t.priority.name).put("status",t.status.name).put("draft",t.draft).put("notified",t.notified).put("revision",t.revision))}
  s.saveSecret("owner_tasks_v1",a.toString())
 }
 fun all()=synchronized(lock){TaskPolicy.sorted(read())}
 private fun validate(title:String,details:String,due:Long){require(title.isNotBlank()&&title.length<=150&&details.length<=4000&&due>=0){"Название до 150, описание до 4000 символов"}}
 fun add(title:String,details:String,due:Long,priority:TaskPriority)=synchronized(lock){
  validate(title,details,due);val old=read();require(old.size<200){"Максимум 200 поручений; удали завершённые"}
  write(old+AmenTask(UUID.randomUUID().toString(),title.trim(),details.trim(),due,priority))
 }
 private fun modify(id:String,expected:Long,change:(AmenTask)->AmenTask)=synchronized(lock){
  val old=read();val t=old.find{it.id==id}?:error("Поручение удалено")
  check(t.revision==expected){"Поручение изменилось; обнови список"}
  write(old.map{if(it.id==id)change(t).copy(revision=t.revision+1) else it})
 }
 fun edit(t:AmenTask,title:String,details:String,due:Long,priority:TaskPriority)=modify(t.id,t.revision){old->
  validate(title,details,due)
  check(TaskPolicy.active(old)){"Поручение завершено"}
  val changed=title.trim()!=old.title||details.trim()!=old.details
  old.copy(title=title.trim(),details=details.trim(),due=due,priority=priority,notified=old.notified&&due==old.due,
   draft=if(changed)"" else old.draft,status=if(changed)TaskStatus.OPEN else old.status)
 }
 fun draft(t:AmenTask,value:String)=modify(t.id,t.revision){old->check(TaskPolicy.active(old));require(value.isNotBlank()&&value.length<=12000);old.copy(draft=value,status=TaskStatus.REVIEW)}
 fun status(t:AmenTask,value:TaskStatus)=modify(t.id,t.revision){old->
  require(value==TaskStatus.DONE||value==TaskStatus.CANCELLED||value==TaskStatus.OPEN)
  old.copy(status=value,notified=if(value==TaskStatus.OPEN)false else old.notified)
 }
 fun delete(t:AmenTask)=synchronized(lock){val old=read();check(old.any{it.id==t.id&&it.revision==t.revision}){"Поручение изменилось"};write(old.filterNot{it.id==t.id})}
 fun notified(snapshot:List<AmenTask>)=synchronized(lock){val revisions=snapshot.associate{it.id to it.revision};write(read().map{if(revisions[it.id]==it.revision&&TaskPolicy.due(it,System.currentTimeMillis()))it.copy(notified=true) else it})}
 companion object{private val lock=Any()}
}
