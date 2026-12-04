package ru.amen.telegram
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

@Composable internal fun WebDocumentInboxPanel(c:Context,s:Store,enabled:Boolean,shared:android.net.Uri?=null,visible:Boolean=true,onSharedConsumed:()->Unit={}){
 var requests by remember{mutableStateOf(emptyList<WebDocumentInbox.Entry>())}
 var selected by remember{mutableStateOf("")}
 var message by remember{mutableStateOf("")}
 var search by remember{mutableStateOf("")}
 var remove by remember{mutableStateOf<String?>(null)}
 val scope=rememberCoroutineScope()
 LaunchedEffect(visible,enabled){if(visible)while(isActive){requests=withContext(Dispatchers.IO){runCatching{WebDocumentInbox.purge(s)}.getOrDefault(emptyList())};delay(if(WebBackgroundService.running)2000 else 5000)}}
 val active=requests.firstOrNull{it.id==selected}
 AmenSection("Входящие документы Web","Запросы ожидают локального анализа")
 if(requests.isEmpty())Text("Нет запросов. Участник может приложить файл с подписью /amen_doc и вопросом.",fontSize=12.sp,color=AmenMuted)
 if(requests.isNotEmpty())AmenSearch(search){search=it}
 if(shared!=null)Text("Вложение получено. Выбери запрос либо прочитай файл отдельно.",fontSize=12.sp,color=AmenGreen)
 requests.filter{entry->listOf(entry.filename,entry.title,entry.question).any{it.contains(search,true)}}.forEach{entry->
  Card(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=AmenPanel),border=BorderStroke(1.dp,if(selected==entry.id)AmenGreen else AmenBorder)){
   Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
    Text(entry.filename,color=AmenWhite,fontSize=14.sp)
    Text(entry.title+" · сообщение "+entry.mid,color=AmenMuted,fontSize=11.sp)
    Text(entry.question,fontSize=12.sp)
    Text("Ожидает выбора файла",color=AmenGreen,fontSize=11.sp)
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
     TextButton(enabled=enabled,onClick={selected=entry.id}){Text("Открыть")}
     TextButton(enabled=enabled,onClick={remove=entry.id}){Text("Убрать")}
    }
   }
  }
 }
 if(remove!=null)AlertDialog(onDismissRequest={remove=null},title={Text("Убрать запрос?")},text={Text("Удалится только локальная запись о запросе. Файлы и сообщения Telegram не изменятся.")},confirmButton={TextButton(enabled=enabled,onClick={
  val id=remove;remove=null
  if(id!=null)scope.launch{try{withContext(Dispatchers.IO){WebDocumentInbox.remove(s,id)};requests=requests.filterNot{it.id==id};if(selected==id)selected=""}catch(e:CancellationException){throw e}catch(e:Exception){message="Не удалось удалить запрос"}}
 }){Text("Убрать")}},dismissButton={TextButton(onClick={remove=null}){Text("Отмена")}})
 if(selected.isNotBlank())TextButton(onClick={selected=""}){Text("Закрыть запрос")}
 if(selected.isBlank()||active!=null)key(selected){DocumentReaderPanel(c,s,enabled,active,shared,onSharedConsumed)}
 else Text("Запрос больше недоступен.",fontSize=12.sp,color=AmenMuted)
 if(message.isNotBlank())Text(message,fontSize=12.sp,color=AmenMuted)
 Text("Очередь хранит только сведения о запросах до 24 часов. Файл скачивается владельцем через Telegram; ответ копируется и отправляется вручную. Имя файла не является доказательством его содержимого.",fontSize=11.sp,color=AmenMuted)
}
