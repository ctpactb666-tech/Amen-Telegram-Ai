package ru.amen.telegram
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

private data class StoredArtifact(val name:String,val bytes:Long)
private data class StorageSnapshot(val entries:List<StoredArtifact>,val used:Long,val free:Long)

@Composable internal fun ArtifactStoragePanel(c:Context,s:Store,manage:Boolean,enabled:Boolean){
 var limit by remember{mutableIntStateOf(ArtifactStorage.limitMiB(s))}
 var entries by remember{mutableStateOf(emptyList<StoredArtifact>())}
 var used by remember{mutableLongStateOf(0L)}
 var free by remember{mutableLongStateOf(0L)}
 var refresh by remember{mutableIntStateOf(0)}
 var message by remember{mutableStateOf("")}
 var query by remember{mutableStateOf("")}
 var loading by remember{mutableStateOf(true)}
 var shown by remember{mutableIntStateOf(30)}
 val filtered=remember(entries,query){entries.filter{it.name.contains(query.trim(),ignoreCase=true)}}
 var selected by remember{mutableStateOf(emptySet<String>())}
 var confirm by remember{mutableStateOf(false)}
 var processing by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 fun size(n:Long)=android.text.format.Formatter.formatFileSize(c,n)
 LaunchedEffect(refresh){
  loading=true
  try{
   val info=withContext(Dispatchers.IO){
    ArtifactStorage.migrateLegacy(c)
    val list=ArtifactStorage.files(c).map{StoredArtifact(it.name,it.length())}
    StorageSnapshot(list,list.sumOf{it.bytes},ArtifactStorage.free(c))
   }
   entries=info.entries;used=info.used;free=info.free;selected=selected.intersect(entries.map{it.name}.toSet())
  }catch(e:CancellationException){throw e}catch(e:Exception){message="Не удалось прочитать хранилище"}finally{loading=false}
 }
 AmenSection("Хранилище AI","Документы и изображения · отдельная папка")
 Text(if(loading)"Обновление данных хранилища…" else "Занято "+size(used)+" из "+size(limit*ArtifactQuota.MIB)+" · свободно на устройстве "+size(free),fontSize=13.sp)
 LinearProgressIndicator(progress={(used.toDouble()/(limit*ArtifactQuota.MIB)).coerceIn(0.0,1.0).toFloat()},modifier=Modifier.fillMaxWidth(),color=AmenBlue,trackColor=AmenBorder)
 Text("Лимит файлов",fontSize=12.sp,color=AmenMuted)
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val columns=LayoutPolicy.quotaColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale)
 Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
 ArtifactQuota.choices.chunked(columns).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
  group.forEach{n->FilterChip(selected=limit==n,onClick={processing=true;scope.launch{try{withContext(Dispatchers.IO){ArtifactStorage.setLimit(s,n)};limit=n;message=if(used>n*ArtifactQuota.MIB)"Новый лимит меньше занятого места. Удали файлы или увеличь лимит." else "Лимит сохранён";refresh++}catch(e:CancellationException){throw e}catch(e:Exception){message="Не удалось сохранить лимит"}finally{processing=false}}},enabled=enabled&&!processing&&!loading,label={Text(if(n==512)"0,5 ГБ" else (n/1024).toString()+" ГБ",fontSize=11.sp)},modifier=Modifier.weight(1f))}
 repeat(columns-group.size){Spacer(Modifier.weight(1f))}
 }}
 
 }
 }
 Text("Лимит не резервирует место заранее. При заполнении новые файлы не сохраняются. Модели и память обучения учитываются отдельно.",fontSize=12.sp,color=AmenMuted)
 if(manage){
  Text("Файлов: "+entries.size,fontSize=13.sp)
  TextButton(enabled=!loading&&!processing,onClick={refresh++}){Text("Обновить список")}
  if(entries.isEmpty()&&!loading)Text("Пока нет сохранённых файлов",fontSize=12.sp,color=AmenMuted)
  if(entries.isNotEmpty()){
   OutlinedTextField(value=query,onValueChange={query=it;shown=30},label={Text("Поиск по имени или формату")},singleLine=true,modifier=Modifier.fillMaxWidth())
   Text("Найдено: "+filtered.size+" · выбрано: "+selected.size,fontSize=12.sp,color=AmenMuted)
   if(filtered.isEmpty())Text("Нет файлов по этому запросу",fontSize=12.sp,color=AmenMuted)
   val visibleNames=remember(filtered){filtered.map{it.name}.toSet()}
   val allVisibleSelected=visibleNames.isNotEmpty()&&selected.containsAll(visibleNames)
   TextButton(enabled=enabled&&!processing&&!loading&&visibleNames.isNotEmpty(),onClick={selected=if(allVisibleSelected)selected-visibleNames else selected+visibleNames}){Text(if(allVisibleSelected)"Снять выбор найденных" else "Выбрать найденные")}
   if(selected.isNotEmpty())TextButton(enabled=!processing,onClick={selected=emptySet()}){Text("Снять весь выбор")}
  }
  filtered.take(shown).forEach{file->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
   Checkbox(checked=file.name in selected,onCheckedChange={v->selected=if(v)selected+file.name else selected-file.name},enabled=enabled&&!processing&&!loading)
   Column(Modifier.weight(1f)){Text(file.name,fontSize=12.sp);Text(size(file.bytes),fontSize=11.sp,color=AmenMuted)}
   TextButton(enabled=!processing&&!loading,onClick={processing=true;scope.launch{try{
    val existing=withContext(Dispatchers.IO){checkNotNull(ArtifactStorage.find(c,file.name)){"Файл уже удалён"}}
    val uri=AmenFiles.uri(c,existing)
    val intent=android.content.Intent(android.content.Intent.ACTION_SEND).apply{type=AmenFiles.mime(existing);putExtra(android.content.Intent.EXTRA_STREAM,uri);clipData=android.content.ClipData.newRawUri("Amen",uri);addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}
    c.startActivity(android.content.Intent.createChooser(intent,"Выбери Telegram и получателя"))
   }catch(e:CancellationException){throw e}catch(e:Exception){message="Не удалось открыть отправку"}finally{processing=false}}}){Text("Отправить",fontSize=11.sp)}
  }}
  if(filtered.size>shown)TextButton(onClick={shown+=30}){Text("Показать ещё")}
  OutlinedButton(onClick={confirm=true},enabled=enabled&&!processing&&!loading&&selected.isNotEmpty(),modifier=Modifier.fillMaxWidth()){Text("Удалить выбранные ("+selected.size+")")}
  if(!enabled)Text("Останови AI перед удалением файлов.",fontSize=12.sp,color=AmenMuted)
  if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Удалить файлы?")},text={Text("Будут удалены все выбранные локальные файлы, включая скрытые текущим поиском. Отправленные сообщения, модели и обучение не затрагиваются.")},confirmButton={TextButton(onClick={
   confirm=false;val names=selected;processing=true
   scope.launch{try{val count=withContext(Dispatchers.IO){names.count{ArtifactStorage.delete(c,it)}};message="Удалено: "+count+" из "+names.size;selected=emptySet();refresh++}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){message="Не удалось удалить файлы"}finally{processing=false}}
  }){Text("Удалить")}},dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}})
 }
 if(message.isNotBlank())Text(message,fontSize=12.sp,color=AmenMuted)
}
