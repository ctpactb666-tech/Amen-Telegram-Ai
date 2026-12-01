package ru.amen.telegram

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val AmenBackground=Color(0xFF080D1C)
internal val AmenPanel=Color(0xFF10182B)
internal val AmenBlue=Color(0xFF38CFFF)
internal val AmenViolet=Color(0xFFB28AFF)
internal val AmenBorder=Color(0xFF36476C)
internal val AmenMuted=Color(0xFFAAB9D7)
internal val AmenGreen=Color(0xFF43E6B0)
internal val AmenWhite=Color(0xFFF2F5FF)
internal fun amenIcon(title:String):ImageVector=when{
 title=="Главная"->Icons.Outlined.Home
 title=="Инструменты"->Icons.Outlined.Settings
 title=="Помощь"->Icons.Outlined.HelpOutline
 title.contains("Диагност",true)->Icons.Outlined.Tune
 title.contains("Журнал",true)->Icons.Outlined.History
 title.contains("Telegram Web",true)->Icons.Outlined.Language
 title=="Быстрые ответы"->Icons.Outlined.FlashOn
 title=="Мои подключения"->Icons.Outlined.Link
 title=="Бот"||title=="Telegram Bot"->Icons.Outlined.SmartToy
 title=="Обучение"->Icons.Outlined.Storage
 title.contains("Стиль общения",true)->Icons.Outlined.AutoAwesome
 title.contains("Самообучение",true)->Icons.Outlined.Psychology
 title.contains("исправлен",true)->Icons.Outlined.Forum
 title.contains("QR",true)->Icons.Outlined.QrCode
 title.contains("номеру",true)->Icons.Outlined.PhoneAndroid
 title.contains("бота",true)||title.contains("Telegram Business",true)->Icons.Outlined.SmartToy
 title.contains("От чьего имени",true)->Icons.Outlined.AccountCircle
 title.contains("Telegram API",true)->Icons.Outlined.VpnKey
 title.contains("упоминан",true)->Icons.Outlined.AlternateEmail
 title.contains("ответе",true)->Icons.Outlined.Reply
 title.contains("обращении",true)->Icons.Outlined.PersonOutline
 title.contains("вопрос",true)->Icons.Outlined.HelpOutline
 title.contains("активности",true)->Icons.Outlined.Schedule
 title.contains("предпочт",true)->Icons.Outlined.FavoriteBorder
 title.contains("знани",true)->Icons.Outlined.FolderOpen
 title.contains("Правила",true)||title.contains("Манера",true)->Icons.Outlined.Tune
 title.contains("Поручения",true)->Icons.Outlined.Assignment
 title.contains("Модел",true)||title.contains("Ресурс",true)->Icons.Outlined.Memory
 title.contains("Производительность",true)->Icons.Outlined.Speed
 title.contains("Статистика",true)->Icons.Outlined.BarChart
 title.contains("Обучение",true)||title.contains("Контекст",true)->Icons.Outlined.Psychology
 title.contains("База знаний",true)||title.contains("Примеры",true)->Icons.Outlined.MenuBook
 title.contains("История",true)->Icons.Outlined.History
 title.contains("Черновики",true)->Icons.Outlined.Edit
 title.contains("Настройки",true)->Icons.Outlined.Settings
 title.contains("Подключение",true)||title.contains("TDLib",true)->Icons.Outlined.Link
 title.contains("Личный аккаунт",true)||title.contains("Отправитель",true)->Icons.Outlined.AccountCircle
 title.contains("Групп",true)||title.contains("Контакт",true)->Icons.Outlined.Groups
 title.contains("Чаты",true)||title.contains("сообщения",true)->Icons.Outlined.Forum
 else->Icons.Outlined.Info
}
@Composable internal fun AmenAtmosphere(modifier:Modifier=Modifier,intensity:Float=.55f){
 Spacer(modifier.drawWithCache{
  val w=size.width;val h=size.height
  val base=Brush.verticalGradient(listOf(Color(0xFF090E22),AmenBackground,Color(0xFF080F25)))
  val violetCenter=Offset(w*.96f,h*.22f);val blueCenter=Offset(w*.05f,h*.9f)
  val vr=(w*.7f).coerceAtLeast(1f);val br=(w*.75f).coerceAtLeast(1f)
  val halo=Brush.radialGradient(listOf(AmenViolet.copy(alpha=.18f*intensity),Color.Transparent),center=violetCenter,radius=vr)
  val lower=Brush.radialGradient(listOf(AmenBlue.copy(alpha=.16f*intensity),Color.Transparent),center=blueCenter,radius=br)
  val gradient=Brush.horizontalGradient(listOf(AmenBlue,AmenViolet,AmenBlue))
  val waves=List(3){i->
   val y=h*(.86f+i*.045f)
   Path().apply{moveTo(-w*.1f,y);cubicTo(w*.19f,y-h*.15f,w*.34f,y+h*.11f,w*.59f,y-h*.015f);cubicTo(w*.8f,y-h*.12f,w*.93f,y+h*.035f,w*1.1f,y-h*.095f)}
  }
  val glow=Stroke(8.dp.toPx());val line=Stroke(1.2.dp.toPx())
  onDrawBehind{
   drawRect(base)
   drawCircle(halo,radius=vr,center=violetCenter)
   drawCircle(lower,radius=br,center=blueCenter)
   waves.forEach{path->drawPath(path,gradient,alpha=.10f*intensity,style=glow);drawPath(path,gradient,alpha=.52f*intensity,style=line)}
  }
 })
}
@Composable internal fun AmenMark(modifier:Modifier=Modifier){
 Image(painterResource(R.drawable.amen_hood),contentDescription=null,modifier=modifier)
}
@Composable internal fun AmenStatus(active:Boolean,activeText:String="Активен",inactiveText:String="Остановлен"){
 val tone=if(active)AmenGreen else AmenMuted
 Row(Modifier.background(tone.copy(alpha=.09f),RoundedCornerShape(50)).border(1.dp,tone.copy(alpha=.35f),RoundedCornerShape(50)).padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
 Box(Modifier.size(7.dp).background(tone,CircleShape));Text(if(active)activeText else inactiveText,fontSize=11.sp,color=tone)
 }
}
@Composable internal fun AmenPower(running:Boolean,autoReply:Boolean,animate:Boolean=true,onClick:()->Unit){
 val active=running&&autoReply
 val tone=if(active)AmenGreen else AmenViolet
 val pulse=if(active&&animate){
  val transition=rememberInfiniteTransition(label="power")
  transition.animateFloat(.35f,.85f,infiniteRepeatable(tween(2400),RepeatMode.Reverse),label="glow")
 }else remember{mutableStateOf(.60f)}
 Box(Modifier.fillMaxWidth().padding(vertical=2.dp),contentAlignment=Alignment.Center){
 Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)){
 Box(Modifier.size(182.dp),contentAlignment=Alignment.Center){
 Canvas(Modifier.matchParentSize()){
  val c=center;val radius=size.minDimension/2;val glow=pulse.value
  drawCircle(brush=Brush.radialGradient(listOf(tone.copy(alpha=.25f*glow),Color.Transparent),center=c,radius=radius),radius=radius)
  drawCircle(tone.copy(alpha=.16f),radius*.94f,style=Stroke(1.dp.toPx()))
  drawCircle(tone.copy(alpha=.32f*glow),radius*.83f,style=Stroke(2.dp.toPx()))
  val ring=if(active) listOf(AmenBlue,Color(0xFFA84DFF),Color(0xFF1BE8FF),AmenGreen,AmenBlue) else listOf(AmenBlue,Color(0xFF7757CE),Color(0xFF4774F0),AmenBlue)
  val gradient=Brush.sweepGradient(ring,center=c)
  drawCircle(brush=gradient,radius=radius*.76f,alpha=.26f*glow,style=Stroke(28.dp.toPx()))
  drawCircle(brush=gradient,radius=radius*.76f,alpha=.24f*glow,style=Stroke(10.dp.toPx()))
  drawCircle(brush=gradient,radius=radius*.76f,style=Stroke(4.dp.toPx()))
  drawCircle(brush=gradient,radius=radius*.72f,alpha=.6f,style=Stroke(1.dp.toPx()))
  drawArc(tone.copy(alpha=.75f),-74f,104f,false,topLeft=Offset(c.x-radius*.9f,c.y-radius*.9f),size=androidx.compose.ui.geometry.Size(radius*1.8f,radius*1.8f),style=Stroke(2.dp.toPx()))
 }
 Surface(onClick=onClick,shape=CircleShape,color=Color(0xFF0C142B),modifier=Modifier.size(126.dp)){
 Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
 Icon(Icons.Outlined.PowerSettingsNew,contentDescription=null,tint=AmenWhite,modifier=Modifier.size(32.dp))
 Text(if(active)"Автоответ" else if(running)"Служба" else "Запуск",color=AmenWhite,fontWeight=FontWeight.Bold,fontSize=13.sp,lineHeight=16.sp)
 Text(if(active)"включён" else if(running)"ожидает" else "помощника",color=tone,fontSize=11.sp,lineHeight=14.sp)
 }
 }
 }
 Text(if(active)"Нажми, чтобы остановить" else if(running)"Подключение или пауза · нажми для остановки" else "Нажми для запуска",color=AmenMuted,fontSize=11.sp,lineHeight=14.sp,textAlign=TextAlign.Center)
 }
 }
}
internal data class AmenShortcut(val title:String,val detail:String,val target:String)
@Composable internal fun AmenShortcuts(items:List<AmenShortcut>,compact:Boolean=false,nav:(String)->Unit){
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val count=if(compact&&maxWidth>=620.dp)4 else if(maxWidth>=620.dp)3 else if(maxWidth>=240.dp)2 else 1
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 items.chunked(count).forEach{group->
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
 group.forEachIndexed{i,item->
 val tint=if(item.title=="Быстрые ответы"||i%2==1)AmenViolet else AmenBlue
 Surface(onClick={nav(item.target)},modifier=Modifier.weight(1f).heightIn(min=if(compact)74.dp else 86.dp),color=AmenPanel,shape=RoundedCornerShape(13.dp),border=BorderStroke(1.dp,tint.copy(alpha=.30f))){
 Column(Modifier.background(Brush.verticalGradient(listOf(tint.copy(alpha=.16f),Color.Transparent))).padding(8.dp),horizontalAlignment=if(compact)Alignment.CenterHorizontally else Alignment.Start,verticalArrangement=Arrangement.spacedBy(3.dp)){
 Icon(amenIcon(item.title),contentDescription=null,tint=tint,modifier=Modifier.size(22.dp))
 Text(item.title,color=AmenWhite,fontWeight=FontWeight.SemiBold,fontSize=if(compact)12.sp else 14.sp,lineHeight=16.sp,textAlign=if(compact)TextAlign.Center else TextAlign.Start,maxLines=2,overflow=TextOverflow.Ellipsis)
 if(!compact)Text(item.detail,color=AmenMuted,fontSize=11.sp,lineHeight=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
 }
 }
 }
 repeat(count-group.size){Spacer(Modifier.weight(1f))}
 }
 }
 }
 }
}
@Composable internal fun AmenSection(title:String,subtitle:String){
 Row(Modifier.fillMaxWidth().padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
 Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(AmenViolet.copy(alpha=.23f),AmenBlue.copy(alpha=.09f))),RoundedCornerShape(15.dp)).border(1.dp,AmenBorder,RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){Icon(amenIcon(title),contentDescription=null,tint=AmenBlue,modifier=Modifier.size(26.dp))}
 Column(Modifier.weight(1f)){Text(title,fontSize=19.sp,fontWeight=FontWeight.Bold,color=AmenWhite);Text(subtitle,fontSize=12.sp,color=AmenMuted)}
 }
}

@Composable internal fun TelegramMark(modifier:Modifier=Modifier){
 Image(painterResource(R.drawable.ic_amen),contentDescription=null,modifier=modifier)
}
@Composable internal fun AmenGradientButton(title:String,enabled:Boolean=true,onClick:()->Unit){
 val colors=if(enabled)listOf(Color(0xFF0875DC),Color(0xFF5145E8),Color(0xFFA52BE0)) else listOf(Color(0xFF30374C),Color(0xFF30374C))
 Surface(onClick=onClick,enabled=enabled,shape=RoundedCornerShape(24.dp),color=Color.Transparent,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
 Box(Modifier.background(Brush.horizontalGradient(colors),RoundedCornerShape(24.dp)).border(1.dp,if(enabled)AmenBlue.copy(alpha=.55f) else AmenBorder,RoundedCornerShape(24.dp)).padding(horizontal=16.dp,vertical=13.dp),contentAlignment=Alignment.Center){
 Text(title,color=if(enabled)Color.White else AmenMuted,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
 }
 }
}
@Composable internal fun AmenHero(running:Boolean){
 Surface(color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.background(Brush.horizontalGradient(listOf(AmenPanel,Color(0xFF20204D)))).padding(horizontal=10.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f)){Text("Привет, Amen! 👋",fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold);Text(if(running)"Я на связи и готов помогать в Telegram" else "Готов к настройке и запуску",fontSize=11.sp,lineHeight=15.sp,color=AmenMuted)}
 Box(Modifier.size(66.dp).background(Brush.radialGradient(listOf(Color(0xFF774AFF).copy(alpha=.50f),Color.Transparent))),contentAlignment=Alignment.Center){Image(painterResource(R.drawable.amen_neural),contentDescription=null,modifier=Modifier.size(58.dp))}
 }
 }
}
@Composable internal fun AmenMetrics(replies:Long,groups:Int,knowledge:Int,groupLabel:String="разрешено\nгрупп"){
 val entries=listOf(Triple("ответов\nсегодня",replies.toString(),Icons.Outlined.Forum),Triple(groupLabel,groups.toString(),Icons.Outlined.Groups),Triple("знаний\nв памяти",knowledge.toString(),Icons.Outlined.MenuBook))
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val count=if(maxWidth>=240.dp)3 else 1
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 entries.chunked(count).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
 row.forEachIndexed{i,item->Surface(color=AmenPanel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.weight(1f).height(88.dp)){
 Column(Modifier.fillMaxSize().padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
 Icon(item.third,contentDescription=null,tint=if(i==1)AmenViolet else AmenBlue,modifier=Modifier.size(21.dp))
 Text(item.second,fontSize=19.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold)
 Text(item.first,fontSize=10.sp,lineHeight=13.sp,color=AmenMuted,textAlign=TextAlign.Center,maxLines=2)
 }
 }}
 }}
 }
 }
}
@Composable internal fun AmenAvatar(title:String,group:Boolean,owner:Long=0,photoId:Int=0){
 val paths by PersonalAvatars.paths.collectAsState()
 val path=if(owner>0&&photoId>0)paths[photoId] else null
 LaunchedEffect(owner,photoId,path){if(owner>0&&photoId>0&&path==null){repeat(10){PersonalAccount.requestAvatar(owner,photoId);delay(8000)}}}
 var bitmap by remember(owner,photoId,path){mutableStateOf<android.graphics.Bitmap?>(null)}
 LaunchedEffect(owner,photoId,path){
  if(path!=null&&owner>0)bitmap=withContext(Dispatchers.IO){runCatching{
   val options=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
   android.graphics.BitmapFactory.decodeFile(path,options)
   if(options.outWidth !in 1..1024||options.outHeight !in 1..1024)return@runCatching null
   options.inJustDecodeBounds=false;options.inSampleSize=if(maxOf(options.outWidth,options.outHeight)>320)2 else 1
   android.graphics.BitmapFactory.decodeFile(path,options)
  }.getOrNull()}
 }
 val hue=listOf(AmenBlue,AmenViolet,Color(0xFF67CFFF),Color(0xFFD395FF))[(title.hashCode() and Int.MAX_VALUE)%4]
 Box(Modifier.size(40.dp).background(hue.copy(alpha=.13f),CircleShape).border(1.dp,hue.copy(alpha=.35f),CircleShape),contentAlignment=Alignment.Center){
 val decoded=bitmap
 if(decoded!=null)Image(bitmap=decoded.asImageBitmap(),contentDescription=null,modifier=Modifier.fillMaxSize().clip(CircleShape),contentScale=ContentScale.Crop)
 else if(group)Icon(Icons.Outlined.Groups,contentDescription=null,tint=hue,modifier=Modifier.size(22.dp))
 else Text(title.trim().take(2).uppercase(),fontWeight=FontWeight.Bold,color=hue,fontSize=14.sp)
 }
}
@Composable internal fun AmenHistoryItem(event:String,date:String){
 val type=HistoryCategory.type(event);val hue=if(type==1)AmenGreen else if(type==0)AmenBlue else AmenViolet
 Surface(color=if(type==1)Color(0xFF123139) else AmenPanel,shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,hue.copy(alpha=.22f)),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.Top){
 Box(Modifier.size(36.dp).background(hue.copy(alpha=.12f),CircleShape),contentAlignment=Alignment.Center){Icon(if(type==1)Icons.Outlined.School else if(type==0)Icons.Outlined.Forum else Icons.Outlined.History,contentDescription=null,tint=hue,modifier=Modifier.size(21.dp))}
 Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(event,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=17.sp);Text(date,fontSize=11.sp,lineHeight=14.sp,color=AmenMuted)}
 }
 }
}

@Composable internal fun AmenResult(message:String,busy:Boolean,onDismiss:()->Unit){
 val isError=message.startsWith("Ошибка")||message.startsWith("Не удалось")
 val accent=if(isError)Color(0xFFFF9B9B) else if(busy)AmenBlue else AmenGreen
 Surface(color=Color(0xFF151E32),shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,accent.copy(alpha=.45f)),modifier=Modifier.fillMaxWidth()){
 Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
 Icon(if(isError)Icons.Outlined.ErrorOutline else if(busy)Icons.Outlined.HourglassEmpty else Icons.Outlined.Info,contentDescription=null,tint=accent,modifier=Modifier.size(21.dp))
 Text(if(busy)"Выполняется операция…" else message,modifier=Modifier.weight(1f),fontSize=12.sp,maxLines=3,overflow=TextOverflow.Ellipsis,color=AmenWhite)
 if(!busy)IconButton(onClick=onDismiss,modifier=Modifier.size(42.dp)){Icon(Icons.Outlined.Close,contentDescription="Закрыть результат",tint=AmenMuted)}
 }
 if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
 }
 }
}
@Composable internal fun AmenFilter(selected:Boolean,onClick:()->Unit,label:@Composable ()->Unit){
 val shape=RoundedCornerShape(22.dp)
 Surface(onClick=onClick,shape=shape,color=Color.Transparent,modifier=Modifier.heightIn(min=40.dp).semantics{this.selected=selected}){
 Box(Modifier.background(if(selected)Brush.horizontalGradient(listOf(Color(0xFF146AC9),Color(0xFF7137DB))) else Brush.horizontalGradient(listOf(AmenPanel,AmenPanel)),shape).border(1.dp,if(selected)AmenBlue.copy(alpha=.6f) else AmenBorder,shape).padding(horizontal=12.dp,vertical=8.dp),contentAlignment=Alignment.Center){
 CompositionLocalProvider(LocalContentColor provides if(selected)Color.White else AmenMuted){ProvideTextStyle(MaterialTheme.typography.labelMedium.copy(fontSize=11.sp,lineHeight=14.sp)){label()}}
 }
 }
}

@Composable internal fun AmenFolderRow(folder:KnowledgeFolder,count:Int,onClick:()->Unit){
 val tone=when(folder){KnowledgeFolder.GENERAL->AmenViolet;KnowledgeFolder.SCM->Color(0xFFF9CA68);KnowledgeFolder.PROJECTS->Color(0xFFFF9869);KnowledgeFolder.GUIDES->AmenGreen;KnowledgeFolder.PREFERENCES->AmenBlue;KnowledgeFolder.STYLE->AmenViolet}
 val image=when(folder){KnowledgeFolder.PREFERENCES->Icons.Outlined.Search;KnowledgeFolder.STYLE->Icons.Outlined.MenuBook;else->Icons.Outlined.FolderOpen}
 Surface(onClick=onClick,color=AmenPanel,shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.padding(9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
 Box(Modifier.size(34.dp).background(tone.copy(alpha=.10f),RoundedCornerShape(12.dp)).border(1.dp,tone.copy(alpha=.22f),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Icon(image,null,tint=tone,modifier=Modifier.size(25.dp))}
 Column(Modifier.weight(1f)){Text(folder.label,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp);Text("Записей: "+count,color=AmenMuted,fontSize=11.sp,lineHeight=14.sp)}
 Icon(Icons.Outlined.ChevronRight,null,tint=AmenMuted)
 }
 }
}
@Composable internal fun AmenLearningProgress(active:Int,total:Int,knowledge:Int){
 val fraction=if(total>0)active.toFloat()/total else 0f
 Surface(color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenViolet.copy(alpha=.4f)),modifier=Modifier.fillMaxWidth()){
 Column(Modifier.background(Brush.horizontalGradient(listOf(AmenPanel,Color(0xFF26204A)))).padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
 Text("Прогресс обучения",fontWeight=FontWeight.Bold,fontSize=16.sp)
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
 Box(Modifier.size(78.dp),contentAlignment=Alignment.Center){
 Canvas(Modifier.matchParentSize().padding(4.dp)){
 val stroke=Stroke(7.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
 drawCircle(AmenBorder,style=stroke)
 drawArc(brush=Brush.sweepGradient(listOf(AmenBlue,AmenViolet,AmenBlue),center),startAngle=-90f,sweepAngle=360f*fraction,useCenter=false,style=stroke)
 }
 Text(active.toString()+"/"+total,fontSize=15.sp,fontWeight=FontWeight.Bold)
 }
 Column(Modifier.weight(1f)){
 Text("Активные примеры",fontWeight=FontWeight.SemiBold)
 Text("Записей знаний: "+knowledge,color=AmenMuted,fontSize=12.sp)
 Text("Кольцо показывает долю включённых примеров, а не качество ИИ.",color=AmenMuted,fontSize=11.sp)
 }
 }
 }
 }
}
@Composable internal fun AmenSearch(query:String,change:(String)->Unit){
 OutlinedTextField(query,change,modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(18.dp),placeholder={Text("Поиск по названию или ID",fontSize=13.sp)},leadingIcon={Icon(Icons.Outlined.Search,null,tint=AmenMuted)},trailingIcon={if(query.isNotEmpty())IconButton(onClick={change("")}){Icon(Icons.Outlined.Close,"Очистить поиск",tint=AmenMuted)}},colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=AmenPanel,focusedContainerColor=AmenPanel,unfocusedBorderColor=AmenBorder))
}

@Composable internal fun AmenCheckRow(item:ReadinessItem,onClick:()->Unit){
 val tone=if(item.ok)AmenGreen else AmenViolet
 Surface(onClick=onClick,enabled=item.destination!=null,color=AmenPanel,shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
 Icon(if(item.ok)Icons.Outlined.CheckCircle else Icons.Outlined.Info,contentDescription=if(item.ok)"Условие выполнено" else "Требуется проверка",tint=tone,modifier=Modifier.size(25.dp))
 Column(Modifier.weight(1f)){Text(item.title,fontWeight=FontWeight.SemiBold,fontSize=14.sp);Text(item.detail,fontSize=12.sp,color=AmenMuted)}
 if(item.destination!=null)Icon(Icons.Outlined.ChevronRight,null,tint=AmenMuted)
 }
 }
}
@Composable internal fun AmenAuthProgress(phase:String){
 val current=when(phase){"phone","code","password","qr"->1;"identifying"->2;"ready"->3;else->0}
 val labels=listOf("API","Вход","Проверка","Готово")
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
 labels.forEachIndexed{i,label->Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
 Box(Modifier.fillMaxWidth().height(4.dp).background(if(i<=current)Brush.horizontalGradient(listOf(AmenBlue,AmenViolet)) else Brush.horizontalGradient(listOf(AmenBorder,AmenBorder)),RoundedCornerShape(4.dp)))
 Text(label,fontSize=11.sp,color=if(i<=current)AmenWhite else AmenMuted)
 }}
 }
}

@Composable internal fun AmenConnectionCard(title:String,description:String,selected:Boolean,enabled:Boolean,onToggle:(Boolean)->Unit,onConfigure:()->Unit){
 val tint=if(title=="Telegram Bot")AmenViolet else AmenBlue
 val shape=RoundedCornerShape(18.dp)
 Surface(color=AmenPanel,shape=shape,border=BorderStroke(1.dp,if(selected)tint.copy(alpha=.82f) else AmenBorder),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.background(Brush.horizontalGradient(listOf(tint.copy(alpha=if(selected).13f else .04f),Color.Transparent))).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Box(Modifier.size(46.dp).background(tint.copy(alpha=.12f),RoundedCornerShape(14.dp)).border(1.dp,tint.copy(alpha=.35f),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(amenIcon(title),null,tint=tint,modifier=Modifier.size(27.dp))}
    Column(Modifier.weight(1f)){Text(title,color=AmenWhite,fontWeight=FontWeight.Bold,fontSize=16.sp);Text(description,color=AmenMuted,fontSize=12.sp,lineHeight=16.sp)}
    Checkbox(checked=selected,onCheckedChange=onToggle,enabled=enabled)
   }
   if(selected)TextButton(onClick=onConfigure,modifier=Modifier.fillMaxWidth()){Text("Настроить подключение",modifier=Modifier.weight(1f));Icon(Icons.Outlined.ChevronRight,null)}
  }
 }
}

@Composable internal fun AmenWebState(running:Boolean,fresh:Boolean,status:String,allowed:Int,total:Int,stableLayout:Boolean=false){
 val tint=if(fresh)AmenGreen else if(running)AmenBlue else AmenViolet
 val shape=RoundedCornerShape(20.dp)
 Surface(color=AmenPanel,shape=shape,border=BorderStroke(1.dp,tint.copy(alpha=.48f)),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.background(Brush.horizontalGradient(listOf(tint.copy(alpha=.12f),Color.Transparent))).padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Box(Modifier.size(44.dp).background(tint.copy(alpha=.15f),RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Language,null,tint=tint,modifier=Modifier.size(26.dp))}
    Column(Modifier.weight(1f)){Text("Telegram Web",fontWeight=FontWeight.Bold,color=AmenWhite,fontSize=16.sp);Text("Личный аккаунт · без API",color=AmenMuted,fontSize=11.sp)}
    Box(Modifier.size(9.dp).background(tint,CircleShape))
   }
   Text(if(fresh)"Чат проверен" else if(running)"Служба ожидает подтверждения чата" else "Служба остановлена",color=tint,fontWeight=FontWeight.SemiBold,fontSize=13.sp,minLines=if(stableLayout)2 else 1,maxLines=if(stableLayout)2 else Int.MAX_VALUE,overflow=TextOverflow.Ellipsis)
   Text(status,color=AmenMuted,fontSize=12.sp,lineHeight=16.sp,minLines=if(stableLayout)3 else 1,maxLines=if(stableLayout)3 else Int.MAX_VALUE,overflow=TextOverflow.Ellipsis)
   HorizontalDivider(color=AmenBorder)
   Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Outlined.Forum,null,tint=AmenBlue,modifier=Modifier.size(19.dp));Spacer(Modifier.width(7.dp));Text("Разрешено: "+allowed+" из "+total,color=AmenWhite,fontSize=12.sp);Spacer(Modifier.weight(1f));Text("ИИ",color=AmenViolet,fontSize=11.sp)}
  }
 }
}

@Composable internal fun AmenPermissionRow(title:String,granted:Boolean,detail:String){
 val tint=if(granted)AmenGreen else AmenViolet
 Surface(color=AmenPanel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,tint.copy(alpha=.40f)),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Icon(if(granted)Icons.Outlined.CheckCircle else Icons.Outlined.Info,null,tint=tint,modifier=Modifier.size(26.dp))
   Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.Bold,color=AmenWhite,fontSize=14.sp);Text(detail,color=tint,fontSize=12.sp,lineHeight=16.sp)}
  }
 }
}
