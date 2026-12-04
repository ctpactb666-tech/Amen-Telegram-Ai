package ru.amen.telegram

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

internal object DocumentLearningPolicy{
 fun valid(title:String,question:String,answer:String,approved:Boolean):Boolean=
  approved&&title.trim().length in 1..100&&question.trim().length in 1..250&&
  question.none{it.isISOControl()}&&ManualMatch.normalize(question).isNotBlank()&&answer.trim().length in 1..2500
}

/** Owner authors a separate, reviewed knowledge entry; never imports private document text automatically. */
@Composable internal fun DocumentLearningPanel(s:Store,enabled:Boolean,request:WebDocumentInbox.Entry?){
 var open by remember{mutableStateOf(false)}
 var title by remember{mutableStateOf("")}
 var question by remember{mutableStateOf("")}
 var answer by remember{mutableStateOf("")}
 var approved by remember{mutableStateOf(false)}
 var publicUse by remember{mutableStateOf(false)}
 var busy by remember{mutableStateOf(false)}
 var note by remember{mutableStateOf("")}
 val scope=rememberCoroutineScope()
 OutlinedButton(enabled=enabled&&!busy,onClick={open=!open},modifier=Modifier.fillMaxWidth()){Text(if(open)"Закрыть методичку" else "Добавить знание из документа")}
 if(open){
  Text("Сформулируй проверенный факт своими словами. Не сохраняй чужие личные данные, пароли или конфиденциальные сведения. Исходный документ не копируется.",fontSize=12.sp,color=AmenMuted)
  OutlinedTextField(title,{title=it.take(100);approved=false},label={Text("Название новой методички")},singleLine=true,enabled=enabled&&!busy,modifier=Modifier.fillMaxWidth())
  OutlinedTextField(question,{question=it.filterNot{ch->ch.isISOControl()}.take(250);approved=false},label={Text("Вопрос для будущих ответов")},enabled=enabled&&!busy,modifier=Modifier.fillMaxWidth())
  OutlinedTextField(answer,{answer=it.take(2500);approved=false},label={Text("Проверенный ответ")},minLines=3,maxLines=8,enabled=enabled&&!busy,modifier=Modifier.fillMaxWidth())
  Row(verticalAlignment=Alignment.CenterVertically){
   Checkbox(publicUse,{publicUse=it;approved=false},enabled=enabled&&!busy)
   Text("Разрешить использовать эту справку в автоответах согласно правилам чатов",fontSize=12.sp)
  }
  Row(verticalAlignment=Alignment.CenterVertically){
   Checkbox(approved,{approved=it},enabled=enabled&&!busy)
   Text("Проверено владельцем; разрешено сохранять и использовать в выбранном режиме",fontSize=12.sp)
  }
  Text(if(publicUse)"Справка может использоваться в разрешённых чатах. Облачные настройки не меняются." else "Сохранится как непубличная методичка. Для автоответов включи её позднее в обучении.",fontSize=11.sp,color=AmenMuted)
  AmenGradientButton("Сохранить методичку",enabled&&!busy&&DocumentLearningPolicy.valid(title,question,answer,approved)){
   val t=title;val q=question;val a=answer;val allow=publicUse;val reviewed=approved
   busy=true;note=""
   scope.launch{
    try{
     withContext(Dispatchers.IO){
      check(!AssistantService.running&&!WebBackgroundService.running){"Останови AI перед сохранением"}
      check(request==null||WebDocumentInbox.available(s,request)){"Запрос отозван или истёк"}
      LearnedManuals(s).saveDocumentReference(t,q,a,allow,reviewed)
     }
     note="Методичка сохранена до удаления";title="";question="";answer="";approved=false;publicUse=false;open=false
    }catch(e:CancellationException){throw e}catch(e:Exception){note="Не удалось сохранить: "+(e.message?:"ошибка").take(150)}finally{busy=false}
   }
  }
  if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
 }
 if(note.isNotBlank())Text(note,fontSize=12.sp,color=AmenMuted)
}
