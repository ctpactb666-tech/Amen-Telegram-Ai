package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun LearnedManualsPanel(s:Store,revision:Int,changed:()->Unit){
 val store=remember(s){LearnedManuals(s)}
 var refresh by remember{mutableIntStateOf(0)}
 val items=remember(revision,refresh){runCatching{store.all()}.getOrDefault(emptyList())}
 var selected by remember{mutableStateOf(emptySet<String>())}
 var editing by remember{mutableStateOf(false)}
 var pack by remember{mutableStateOf<LearnedManual?>(null)}
 var rule by remember{mutableStateOf<ManualRule?>(null)}
 var delete by remember{mutableStateOf(false)}
 var expanded by remember{mutableStateOf(emptySet<String>())}
 var note by remember{mutableStateOf("")}
 var query by remember{mutableStateOf("")}
 var manage by remember{mutableStateOf(false)}
 var filter by remember{mutableStateOf("Все")}
 var removeRule by remember{mutableStateOf<Pair<String,String>?>(null)}
 fun mutate(action:()->Unit){runCatching(action).onSuccess{refresh++;changed();note=""}.onFailure{note=it.message?:"Не удалось сохранить"}}
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
 Icon(Icons.Outlined.MenuBook,null,tint=AmenBlue,modifier=Modifier.size(23.dp))
 Column(Modifier.weight(1f)){Text("Методички и справки",fontSize=17.sp,fontWeight=FontWeight.Bold);Text(items.size.toString()+" наборов · "+items.sumOf{it.rules.size}+" ответов · без срока хранения",fontSize=11.sp,color=AmenMuted)}
 }
 AmenGradientButton("+ Добавить материал"){pack=null;rule=null;editing=true}
 if(items.isNotEmpty()){
  AmenSearch(query){query=it}
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   listOf("Все","Активные","Личные").forEach{label->FilterChip(filter==label,{filter=label},label={Text(label,fontSize=11.sp)},modifier=Modifier.weight(1f))}
  }
  TextButton(onClick={manage=!manage;if(!manage)selected=emptySet()}){Text(if(manage)"Завершить выбор" else "Выбрать для удаления")}
 }
 if(items.isEmpty())Text("Нет методичек. Добавь свой вопрос и проверенный ответ.",color=AmenMuted)
 val visible=items.filter{(when(filter){"Активные"->it.enabled;"Личные"->!it.publicUse;else->true})&&(it.title.contains(query,true)||it.rules.any{r->r.answer.contains(query,true)||r.questions.any{q->q.contains(query,true)}})}
 if(items.isNotEmpty()&&visible.isEmpty())Text("Материалы не найдены",color=AmenMuted)
 visible.forEach{m->
  Card(colors=CardDefaults.cardColors(containerColor=AmenPanel),shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,if(m.enabled)AmenBlue.copy(alpha=.34f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
   Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
    Row(verticalAlignment=Alignment.CenterVertically){
     if(manage)Checkbox(m.id in selected,{v->selected=if(v)selected+m.id else selected-m.id})
     Column(Modifier.weight(1f)){Text(m.title,fontWeight=FontWeight.SemiBold,fontSize=13.sp);Text(m.rules.size.toString()+" ответов · "+if(m.enabled)"Активен" else "Выключен",fontSize=11.sp,color=if(m.enabled)AmenGreen else AmenMuted);Text(if(m.publicUse)"Разрешён для автоответов" else "Личный материал",fontSize=10.sp,color=AmenMuted)}
     Switch(m.enabled,{v->mutate{store.configure(m.id,v,m.publicUse)}},colors=SwitchDefaults.colors(checkedTrackColor=Color(0xFF009E72),checkedThumbColor=Color.White))
     IconButton(onClick={expanded=if(m.id in expanded)expanded-m.id else expanded+m.id},modifier=Modifier.size(40.dp)){Icon(Icons.Outlined.MoreVert,"Настройки методички",tint=AmenBlue)}
    }
    if(m.id in expanded){
    Row(verticalAlignment=Alignment.CenterVertically){
     Checkbox(m.publicUse,{v->mutate{store.configure(m.id,m.enabled,v)}})
     Text("Разрешить использование в автоответах (публичная справка)",fontSize=12.sp,modifier=Modifier.weight(1f))
    }
    Row{TextButton(onClick={pack=m;rule=null;editing=true}){Text("Добавить ответ")}
     TextButton(onClick={expanded=expanded-m.id}){Text("Свернуть")}}
    m.rules.forEach{r->
     HorizontalDivider(color=AmenBorder)
     Text(r.questions.firstOrNull()?:r.id,fontWeight=FontWeight.Medium)
     Text(r.answer,fontSize=12.sp,color=AmenMuted)
     Row{TextButton(onClick={pack=m;rule=r;editing=true}){Text("Изменить")};TextButton(onClick={removeRule=m.id to r.id}){Text("Удалить ответ")}}
    }
    }
   }
  }
 }
 if(manage)OutlinedButton(onClick={delete=true},enabled=selected.isNotEmpty(),modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.outlinedButtonColors(contentColor=Color(0xFFFF9AAB))){Icon(Icons.Outlined.Delete,null,modifier=Modifier.size(18.dp));Text("Удалить выбранные ("+selected.size+")")}
 removeRule?.let{ids->AlertDialog(onDismissRequest={removeRule=null},containerColor=AmenPanel,title={Text("Удалить ответ?")},text={Text("Этот ответ больше не будет использоваться в методичке.")},confirmButton={TextButton(onClick={mutate{store.removeRule(ids.first,ids.second)};removeRule=null}){Text("Удалить")}},dismissButton={TextButton(onClick={removeRule=null}){Text("Отмена")}})}
 if(note.isNotBlank())Text(note,color=MaterialTheme.colorScheme.error,fontSize=12.sp)
 if(delete)AlertDialog(onDismissRequest={delete=false},containerColor=AmenPanel,title={Text("Удалить выбранные наборы?")},text={Text("Все ответы внутри выбранных наборов удалятся из рабочей памяти. Они не будут восстановлены при перезапуске.")},confirmButton={TextButton(onClick={mutate{store.remove(selected)};selected=emptySet();delete=false}){Text("Удалить")}},dismissButton={TextButton(onClick={delete=false}){Text("Отмена")}})
 if(editing){
  var title by remember(pack?.id,rule?.id){mutableStateOf(pack?.title.orEmpty())}
  var questions by remember(pack?.id,rule?.id){mutableStateOf(rule?.questions?.joinToString("\n").orEmpty())}
  var answer by remember(pack?.id,rule?.id){mutableStateOf(rule?.answer.orEmpty())}
  var publicUse by remember(pack?.id,rule?.id){mutableStateOf(pack?.publicUse?:false)}
  var error by remember{mutableStateOf("")}
  AlertDialog(onDismissRequest={editing=false},containerColor=AmenPanel,title={Text(if(rule!=null)"Изменить ответ" else "Новый учебный материал")},text={Column(Modifier.fillMaxWidth().heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedTextField(title,{title=it},label={Text("Название набора")},modifier=Modifier.fillMaxWidth(),singleLine=true)
   OutlinedTextField(questions,{questions=it},label={Text("Варианты вопроса")},supportingText={Text("Каждый вариант с новой строки")},modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=5)
   OutlinedTextField(answer,{answer=it},label={Text("Проверенный ответ")},modifier=Modifier.fillMaxWidth(),minLines=3,maxLines=7)
   Row(verticalAlignment=Alignment.CenterVertically){Checkbox(publicUse,{publicUse=it});Text("Разрешить публичную справку и использование в автоответах",fontSize=12.sp)}
   Text("В автоответах используй только сведения, которые можно сообщать другим людям.",fontSize=11.sp,color=AmenMuted)
   if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
  }},confirmButton={TextButton(enabled=title.isNotBlank()&&questions.isNotBlank()&&answer.isNotBlank(),onClick={runCatching{store.save(title,questions,answer,publicUse,pack?.id,rule?.id)}.onSuccess{editing=false;refresh++;changed()}.onFailure{error=it.message?:"Ошибка сохранения"}}){Text("Сохранить")}},dismissButton={TextButton(onClick={editing=false}){Text("Отмена")}})
 }
}
