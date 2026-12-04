package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

@Composable internal fun LearningSearchPanel(s:Store,revision:Int){
 var question by remember{mutableStateOf("")}
 var selected by remember{mutableStateOf<WebReplyPolicy.Target?>(null)}
 var menu by remember{mutableStateOf(false)}
 var cloud by remember{mutableStateOf(false)}
 var matches by remember{mutableStateOf(emptyList<LearningSource>())}
 var direct by remember{mutableStateOf<String?>(null)}
 var note by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 val rows=remember(revision){runCatching{WebBookmarks(s).all().filter{it.enabled}}.getOrDefault(emptyList())}
 val scope=rememberCoroutineScope()
 fun clear(){matches=emptyList();direct=null;note=""}
 LaunchedEffect(revision){clear()}
 Card(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=AmenPanel),border=BorderStroke(1.dp,AmenBorder)){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   AmenSection("Проверка знаний","Поиск без запроса к модели")
   OutlinedTextField(question,{question=it.take(500);clear()},enabled=!busy,label={Text("Вопрос для проверки")},modifier=Modifier.fillMaxWidth(),minLines=2)
   Box{
    OutlinedButton(enabled=!busy,onClick={menu=true},modifier=Modifier.fillMaxWidth()){Text(rows.firstOrNull{it.target==selected}?.title?:"Общая публичная база")}
    DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
     DropdownMenuItem(text={Text("Общая публичная база")},onClick={selected=null;menu=false;clear()})
     rows.forEach{row->DropdownMenuItem(text={Text(row.title.take(90)+(if(row.target.topic.isNotBlank())" · топик "+row.target.topic else ""))},onClick={selected=row.target;menu=false;clear()})}
    }
   }
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    FilterChip(selected=!cloud,onClick={cloud=false;clear()},enabled=!busy,label={Text("Локальная")})
    FilterChip(selected=cloud,onClick={cloud=true;clear()},enabled=!busy,label={Text("Облачная")})
   }
   AmenGradientButton("Найти материалы",!busy&&question.isNotBlank()){
    val q=question;val target=selected;val online=cloud;busy=true;clear()
    scope.launch{try{
     val result=withContext(Dispatchers.IO){
      val rule=target?.let{WebChatRules(s).get(it)}
      val filter:(String)->Boolean={id->rule?.selected(id)?:true}
      val exact=LearnedManuals(s).direct(q,filter)
      Triple(exact,if(exact==null)SharedLearning.selected(s,q,filter,online) else emptyList(),if(online&&!s.flag("web_learning_cloud",false))"Передача подсказок в облако отключена." else "")
     }
     direct=result.first;matches=result.second
     note=if(direct!=null)"Найден готовый ответ. Модель не нужна." else if(matches.isEmpty())"Подходящие утверждённые материалы не найдены. "+result.third else "Подсказки для модели: "+matches.size
    }catch(e:CancellationException){throw e}catch(e:Exception){note="Не удалось проверить материалы"}finally{busy=false}}
   }
   direct?.let{Text("Готовый ответ",fontSize=12.sp,color=AmenGreen);Text(it,fontSize=13.sp)}
   matches.forEach{source->
    HorizontalDivider(color=AmenBorder)
    Text(source.title,fontSize=13.sp,color=AmenGreen)
    Text(source.candidate.questions.firstOrNull().orEmpty().take(180),fontSize=12.sp)
    Text(source.candidate.answer.take(450),fontSize=12.sp,color=AmenMuted)
   }
   if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
   if(note.isNotBlank())Text(note,fontSize=12.sp,color=AmenMuted)
   Text("Проверяется поиск утверждённых справок, а не фактический ответ модели. Согласие участника, режим чата и остальные ограничения проверяются отдельно при работе AI.",fontSize=11.sp,color=AmenMuted)
  }
 }
}
