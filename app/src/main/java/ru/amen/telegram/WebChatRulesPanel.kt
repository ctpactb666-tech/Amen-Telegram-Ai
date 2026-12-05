package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable internal fun WebChatRulesPanel(s:Store,t:WebReplyPolicy.Target,enabled:Boolean,onSaved:()->Unit){
 val rules=remember(s,t){WebChatRules(s)}
 val initial=remember(t){rules.get(t)}
 var mode by remember(t){mutableStateOf(initial.mode)}
 var saveError by remember(t){mutableStateOf("")}
 var topics by remember(t){mutableStateOf(initial.topics)}
 var custom by remember(t){mutableStateOf(initial.custom)}
 var selected by remember(t){mutableStateOf(initial.manuals)}
 var documents by remember(t){mutableStateOf(initial.documents)}
 var images by remember(t){mutableStateOf(initial.images)}
 var autoSend by remember(t){mutableStateOf(initial.autoSendDocuments)}
 var autoImageModel by remember(t){mutableStateOf(initial.autoImageModel)}
 var readDocuments by remember(t){mutableStateOf(initial.readDocuments)}
 val configuredImage=s.get("image_generation_model").takeIf{AutoImagePolicy.validModel(it)}.orEmpty()
 val packs=remember(t){runCatching{LearnedManuals(s).active()}.getOrDefault(emptyList())}
 AmenSection("Назначение чата","Выбери, на какие вопросы отвечать")
 if(!initial.valid())Text("Правила повреждены. Автоответы заблокированы. Выбери назначение чата и сохрани новые правила.",color=MaterialTheme.colorScheme.error,fontSize=12.sp)
 val options=listOf("general" to "Свободная беседа","scm" to "Помощь SCM Bot","clients" to "Клиенты / компьютеры","custom" to "Свои темы")
 options.forEach{(id,title)->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(mode==id,{mode=id;if(id=="scm"){custom=true;selected=setOf("scm")}},enabled=enabled);Text(title,fontSize=13.sp)}}
 if(mode=="clients"||mode=="custom")OutlinedTextField(topics,{topics=it.take(800)},enabled=enabled,label={Text("Темы / ключевые слова через запятую")},modifier=Modifier.fillMaxWidth(),minLines=2)
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(custom,{v->custom=v;if(v&&selected.isEmpty())selected=packs.map{it.id}.toSet()},enabled=enabled);Text("Только выбранные методички",fontSize=12.sp)}
 if(custom)packs.forEach{pack->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(pack.id in selected,{v->selected=if(v)selected+pack.id else selected-pack.id},enabled=enabled);Text(pack.title,fontSize=12.sp)}}
 AmenSection("Создание файлов","Дополнительные возможности этого чата")
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(documents,{documents=it;if(!it)autoSend=false},enabled=enabled);Text("Разрешить создание PDF / TXT / DOCX / XLSX / PPTX",fontSize=12.sp)}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(images,{images=it;if(!it)autoImageModel=""},enabled=enabled);Text("Принимать запросы на изображения",fontSize=12.sp)}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(autoSend,{autoSend=it},enabled=enabled&&documents&&mode!="scm");Text("Автоотправка документов · экспериментально",fontSize=12.sp)}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(autoImageModel.isNotBlank(),{autoImageModel=if(it)configuredImage else ""},enabled=enabled&&images&&mode!="scm"&&configuredImage.isNotBlank());Text("Автогенерация и отправка изображений · экспериментально",fontSize=12.sp)}
 if(autoImageModel.isNotBlank()){
  Text("Модель этого чата: "+autoImageModel,fontSize=12.sp,color=AmenGreen)
  Text("Команда участника: Нарисуй картинку кота; разрешаю OpenRouter "+autoImageModel,fontSize=11.sp,color=AmenMuted)
  if(configuredImage.isNotBlank()&&configuredImage!=autoImageModel)TextButton(enabled=enabled,onClick={autoImageModel=configuredImage}){Text("Использовать новую модель")}
 }
 if(configuredImage.isBlank())Text("Сначала сохрани модель изображений в разделе «Документы и медиа».",fontSize=11.sp,color=AmenMuted)
 Text("Автогенерация требует явного согласия участника на передачу описания в указанную модель OpenRouter, платного режима и проверенного лимита API-ключа. Отправка изображений как файлов — только в исходный чат. Без автоматического повтора.",fontSize=12.sp,color=AmenMuted)
 AmenSection("Входящие документы","Очередь локального анализа")
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(readDocuments,{readDocuments=it},enabled=enabled&&mode!="scm");Text("Принимать запросы по документам",fontSize=12.sp)}
 if(readDocuments)Text("В локальном режиме: TXT, DOCX, XLSX, PPTX. Участник добавляет /amen_doc и вопрос в подпись файла. Владелец скачивает файл штатно и открывает запрос в разделе «Документы и медиа». Автоматическая загрузка пока недоступна.",fontSize=12.sp,color=AmenMuted)
 Text("Справка — локально. Обычная беседа — после согласия. Правила применяются только к этому чату или топику.",fontSize=11.sp,color=AmenMuted)
 val proposed=ChatRule(mode,topics,selected,custom,documents,images,autoSend&&documents&&mode!="scm",autoImageModel.takeIf{images&&mode!="scm"}.orEmpty(),readDocuments&&mode!="scm")
 if(saveError.isNotBlank())Text(saveError,color=MaterialTheme.colorScheme.error,fontSize=12.sp)
 AmenGradientButton("Сохранить правила",enabled&&proposed.valid()&&(mode!="custom"||topics.isNotBlank()||selected.isNotEmpty())){runCatching{rules.save(t,proposed)}.onSuccess{saveError="";onSaved()}.onFailure{saveError="Не удалось сохранить правила. Проверь настройки и повтори."}}
}
