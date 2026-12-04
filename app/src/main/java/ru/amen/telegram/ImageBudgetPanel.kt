package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun ImageBudgetPanel(s:Store,enabled:Boolean,visible:Boolean=true){
 var max by remember{mutableIntStateOf(ImageBudget.max(s))}
 var cents by remember{mutableIntStateOf(ImageBudget.cents(s))}
 var ledger by remember{mutableStateOf<ImageBudget.Snapshot?>(null)}
 var keyStatus by remember{mutableStateOf<ImageBudget.KeyStatus?>(null)}
 var message by remember{mutableStateOf("")}
 var checking by remember{mutableStateOf(false)}
 var confirm by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 fun usd(n:Double)=String.format(java.util.Locale.US,"$%.2f",n)
 LaunchedEffect(enabled,visible){if(visible)while(true){ledger=withContext(Dispatchers.IO){runCatching{ImageBudget.snapshot(s)}.getOrNull()};kotlinx.coroutines.delay(if(WebBackgroundService.running)3000 else 5000)}}
 Card(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=AmenPanel),border=BorderStroke(1.dp,AmenBorder)){
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Расходы на изображения",color=AmenWhite,fontSize=15.sp)
   val data=ledger
   Text(if(data==null)"Данные расходов не подтверждены" else "Попыток сегодня: "+data.attempts+" / "+max,color=AmenGreen,fontSize=18.sp)
   if(data!=null){
    LinearProgressIndicator(progress={(data.attempts.toFloat()/max).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=AmenGreen,trackColor=AmenBorder)
    Text("Подтверждённая стоимость изображений: "+usd(data.knownCost),color=AmenMuted,fontSize=12.sp)
    if(data.unknown>0||data.pending)Text("Неизвестная стоимость: "+(data.unknown+if(data.pending)1 else 0)+" попыток. Сверь расходы с OpenRouter.",fontSize=12.sp,color=Color(0xFFFFC078))
   }
   Text("Лимит попыток в сутки (UTC)",fontSize=12.sp,color=AmenMuted)
   ImageBudgetPolicy.counts.chunked(3).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){group.forEach{n->FilterChip(selected=n==max,onClick={runCatching{ImageBudget.setMax(s,n)}.onSuccess{max=n}.onFailure{message="Не удалось сохранить лимит"}},enabled=enabled&&!checking,label={Text(n.toString())},modifier=Modifier.weight(1f))}}}
   Text("Порог общих дневных расходов ключа",fontSize=12.sp,color=AmenMuted)
   ImageBudgetPolicy.cents.chunked(3).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){group.forEach{n->FilterChip(selected=n==cents,onClick={runCatching{ImageBudget.setCents(s,n)}.onSuccess{cents=n}.onFailure{message="Не удалось сохранить порог"}},enabled=enabled&&!checking,label={Text(usd(n/100.0),fontSize=11.sp)},modifier=Modifier.weight(1f))}}}
   OutlinedButton(enabled=enabled&&!checking,onClick={scope.launch{checking=true;message="";try{keyStatus=withContext(Dispatchers.IO){ImageBudget.keyStatus(s.secret("key_OpenRouter").trim())};message="Лимит ключа проверен"}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){keyStatus=null;message="Не удалось проверить ключ или расходы"}finally{checking=false}}},modifier=Modifier.fillMaxWidth()){Text(if(checking)"Проверка..." else "Проверить расходы OpenRouter")}
   keyStatus?.let{info->Text("Сегодня по ключу: "+(info.daily?.let{usd(it)}?:"неизвестно")+" · остаток: "+(info.remaining?.let{usd(it)}?:"не указан"),fontSize=12.sp,color=AmenMuted)}
   Text("Порог учитывает все запросы данного ключа. Уже запущенная генерация может превысить его. Для дополнительного ограничения задай бюджет ключа в OpenRouter. Каждая отправленная попытка учитывается, даже если ответ потерян.",fontSize=11.sp,color=AmenMuted)
   if(data?.pending==true)TextButton(enabled=enabled&&!checking,onClick={confirm=true}){Text("Я проверил предыдущую попытку")}
   if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Разблокировать новые запросы?")},text={Text("Сначала проверь расходы и результат предыдущей генерации в OpenRouter. Попытка останется учтённой; повторной отправки не будет.")},confirmButton={TextButton(onClick={confirm=false;runCatching{ImageBudget.acknowledge(s);ImageBudget.snapshot(s)}.onSuccess{ledger=it}.onFailure{message="Не удалось обновить состояние"}}){Text("Проверил")}},dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}})
   if(message.isNotBlank())Text(message,color=AmenMuted,fontSize=12.sp)
  }
 }
}
