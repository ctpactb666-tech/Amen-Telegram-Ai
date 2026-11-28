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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val AmenBackground=Color(0xFF080B16)
internal val AmenPanel=Color(0xFF12192B)
internal val AmenBlue=Color(0xFF52CBFF)
internal val AmenViolet=Color(0xFFAE85FF)
internal val AmenBorder=Color(0xFF293451)
internal val AmenMuted=Color(0xFFABB6CE)
internal val AmenGreen=Color(0xFF62E5B5)
internal val AmenWhite=Color(0xFFF2F5FF)
internal fun amenIcon(title:String):ImageVector=when{
 title=="Главная"->Icons.Outlined.Home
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
 title=="Инструменты"->Icons.Outlined.Dashboard
 else->Icons.Outlined.Info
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
@Composable internal fun AmenPower(running:Boolean,onClick:()->Unit){
 val tone=if(running)AmenBlue else AmenViolet
 val pulse=if(running){
  val transition=rememberInfiniteTransition(label="power")
  val value by transition.animateFloat(.35f,.85f,infiniteRepeatable(tween(1900),RepeatMode.Reverse),label="glow")
  value
 }else .42f
 Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF171632),AmenPanel)),RoundedCornerShape(26.dp)).border(1.dp,AmenBorder,RoundedCornerShape(26.dp)).padding(18.dp),contentAlignment=Alignment.Center){
 Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
 Box(Modifier.size(180.dp),contentAlignment=Alignment.Center){
 Canvas(Modifier.matchParentSize()){
  val c=center;val radius=size.minDimension/2
  drawCircle(brush=Brush.radialGradient(listOf(tone.copy(alpha=.25f*pulse),Color.Transparent),center=c,radius=radius),radius=radius)
  drawCircle(tone.copy(alpha=.16f),radius*.94f,style=Stroke(1.dp.toPx()))
  drawCircle(tone.copy(alpha=.32f*pulse),radius*.83f,style=Stroke(2.dp.toPx()))
  drawArc(tone.copy(alpha=.75f),-74f,104f,false,topLeft=Offset(c.x-radius*.9f,c.y-radius*.9f),size=androidx.compose.ui.geometry.Size(radius*1.8f,radius*1.8f),style=Stroke(2.dp.toPx()))
 }
 Surface(onClick=onClick,shape=CircleShape,color=Color(0xFF212341),border=BorderStroke(2.dp,tone),modifier=Modifier.size(128.dp)){
 Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
 Icon(Icons.Outlined.PowerSettingsNew,contentDescription=null,tint=tone,modifier=Modifier.size(40.dp))
 Text(if(running)"Стоп" else "Запуск",color=AmenWhite,fontWeight=FontWeight.Bold,fontSize=16.sp)
 }
 }
 }
 Text(if(running)"Помощник работает" else "Помощник остановлен",color=AmenWhite,fontWeight=FontWeight.SemiBold,fontSize=17.sp)
 Text(if(running)"Автоматизация включена" else "Нажми для запуска",color=AmenMuted,fontSize=12.sp,textAlign=TextAlign.Center)
 }
 }
}
internal data class AmenShortcut(val title:String,val detail:String,val target:String)
@Composable internal fun AmenShortcuts(items:List<AmenShortcut>,nav:(String)->Unit){
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val count=if(maxWidth>=620.dp)3 else if(maxWidth>=270.dp)2 else 1
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 items.chunked(count).forEach{group->
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
 group.forEach{item->
 Surface(onClick={nav(item.target)},modifier=Modifier.weight(1f).heightIn(min=112.dp),color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenBorder)){
 Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
 Icon(amenIcon(item.title),contentDescription=null,tint=AmenBlue,modifier=Modifier.size(24.dp))
 Text(item.title,color=AmenWhite,fontWeight=FontWeight.SemiBold,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
 Text(item.detail,color=AmenMuted,fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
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
