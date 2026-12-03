package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun LearningReviewPanel(s:Store,onSaved:()->Unit){
 var question by rememberSaveable{mutableStateOf("")}
 var answer by rememberSaveable{mutableStateOf("")}
 var approved by rememberSaveable{mutableStateOf(false)}
 var rules by rememberSaveable{mutableStateOf(runCatching{s.secret("shared_learning_guidance_v1")}.getOrDefault(""))}
 var rulesApproved by rememberSaveable{mutableStateOf(false)}
 var saving by remember{mutableStateOf(false)}
 var note by remember{mutableStateOf("")}
 var open by rememberSaveable{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 Surface(color=AmenPanel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,AmenViolet.copy(alpha=.38f)),modifier=Modifier.fillMaxWidth()){
 Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   Icon(Icons.Outlined.AutoAwesome,null,tint=AmenViolet,modifier=Modifier.size(24.dp))
   Column(Modifier.weight(1f)){Text("Научить AI",fontSize=16.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold);Text("Исправить ответ или добавить правило",fontSize=11.sp,color=AmenMuted)}
   IconButton(onClick={open=!open}){Icon(if(open)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,if(open)"Свернуть" else "Развернуть",tint=AmenBlue)}
  }
  if(!open)AmenGradientButton("+ Добавить исправление или правило"){open=true}
  if(open){
  Text("Сохраняется до удаления. Используй собственные или обезличенные примеры без чужих личных данных.",fontSize=12.sp,color=AmenMuted)
  var showRules by rememberSaveable{mutableStateOf(false)}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(!showRules,{showRules=false},label={Text("Ответ",fontSize=12.sp)})
   FilterChip(showRules,{showRules=true},label={Text("Правила общения",fontSize=12.sp)})
  }
  if(!showRules){
  OutlinedTextField(question,{question=it.take(2000);approved=false},label={Text("Ситуация / вопрос")},modifier=Modifier.fillMaxWidth(),minLines=2)
  OutlinedTextField(answer,{answer=it.take(4000);approved=false},label={Text("Как правильно отвечать")},modifier=Modifier.fillMaxWidth(),minLines=3)
  Row(verticalAlignment=Alignment.CenterVertically){Checkbox(approved,{approved=it});Text("Разрешаю использовать этот обобщённый пример в автоответах. Нет чужих личных данных.",fontSize=12.sp)}
  AmenGradientButton("Запомнить правильный ответ",!saving&&approved&&question.isNotBlank()&&answer.isNotBlank()){
   val q=question;val a=answer;saving=true
   scope.launch{
    val result=withContext(Dispatchers.IO){runCatching{LearningStore(s).add(q,a,true);s.setFlag("public_examples",true);s.setFlag("learn_examples",true);s.log("Владелец сохранил обобщённый пример обучения")}}
    saving=false;note=if(result.isSuccess)"Исправление сохранено до удаления" else "Ошибка сохранения"
    if(result.isSuccess){question="";answer="";approved=false;onSaved()}
   }
  }
  }else{
  OutlinedTextField(rules,{rules=it.take(1000);rulesApproved=false},label={Text("Общие правила общения (до 1000 символов)")},modifier=Modifier.fillMaxWidth(),minLines=3)
  Row(verticalAlignment=Alignment.CenterVertically){Checkbox(rulesApproved,{rulesApproved=it});Text("Правила разрешены для общих автоответов",fontSize=12.sp)}
  AmenGradientButton("Сохранить правила",!saving&&rulesApproved){
   val value=rules;saving=true
   scope.launch{
    val result=withContext(Dispatchers.IO){runCatching{s.saveSecret("shared_learning_guidance_v1",value.trim(),true);s.log("Владелец обновил общие правила обучения")}}
    saving=false;note=if(result.isSuccess)"Правила сохранены" else "Ошибка сохранения"
    if(result.isSuccess){rulesApproved=false;onSaved()}
   }
  }
  TextButton(onClick={rules="";rulesApproved=true}){Text("Очистить правила (затем сохранить)")}
  }
 }
 if(note.isNotBlank())Text(note,fontSize=12.sp,color=if(note.startsWith("Ошибка"))MaterialTheme.colorScheme.error else AmenGreen)
 }
 }
}
