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

internal val AmenBackground=Color(0xFF030B0C)
internal val AmenPanel=Color(0xFF0B1C20)
internal val AmenBlue=Color(0xFF36E9C4)
internal val AmenViolet=Color(0xFF9AC9C1)
internal val AmenBorder=Color(0xFF28514E)
internal val AmenMuted=Color(0xFFB3C9C7)
internal val AmenGreen=Color(0xFF41E6A6)
internal val AmenWhite=Color(0xFFF2FAF8)
internal fun amenIcon(title:String):ImageVector=when{
 title=="Главная"->Icons.Outlined.Home
 title=="Чаты"->Icons.Outlined.Forum
 title=="Подключение"->Icons.Outlined.Link
 title=="AI"->Icons.Outlined.Psychology
 title.contains("Архив",true)->Icons.Outlined.FolderOpen
 title.contains("Документ",true)->Icons.Outlined.Description
 title.contains("Изображен",true)->Icons.Outlined.Image
 title.contains("Клиент",true)->Icons.Outlined.SupportAgent
 title.contains("Топик",true)->Icons.Outlined.Forum
 title.contains("Память бесед",true)->Icons.Outlined.History
 title.contains("Каналы уведомлений",true)->Icons.Outlined.NotificationsActive
 title.contains("Адаптация",true)->Icons.Outlined.Tune
 title.contains("Root PRO",true)->Icons.Outlined.Security
 title.contains("фон",true)->Icons.Outlined.BatteryChargingFull
 title.contains("Резерв",true)->Icons.Outlined.Memory
 title.contains("приглашен",true)->Icons.Outlined.PersonAdd
 title.contains("бесед",true)->Icons.Outlined.Forum
 title.contains("скриншот",true)->Icons.Outlined.Visibility
 title.contains("материал",true)->Icons.Outlined.MenuBook
 title.contains("Экономия",true)->Icons.Outlined.FlashOn
 title.contains("Уведомлен",true)->Icons.Outlined.Notifications
 title.contains("Безопасность",true)||title.contains("Разрешения",true)->Icons.Outlined.Security
 title.contains("Оформление",true)||title.contains("Интерфейс",true)->Icons.Outlined.Palette
 title.contains("Свой AI",true)->Icons.Outlined.Link
 title.contains("Данные и память",true)->Icons.Outlined.Storage
 title.contains("Обновлен",true)->Icons.Outlined.SystemUpdate
 title=="Инструменты"->Icons.Outlined.Settings
 title=="Помощь"->Icons.Outlined.HelpOutline
 title.contains("Диагност",true)->Icons.Outlined.Tune
 title.contains("Журнал",true)->Icons.Outlined.History
 title.contains("Telegram Web",true)->Icons.Outlined.Language
 title=="Быстрые ответы"->Icons.Outlined.FlashOn
 title=="Мои подключения"->Icons.Outlined.Link
 title=="Бот"||title=="Telegram Bot"->Icons.Outlined.SmartToy
 title=="Обучение"->Icons.Outlined.MenuBook
 title.contains("Постоянное обучение",true)->Icons.Outlined.Psychology
 title.contains("Исправление",true)->Icons.Outlined.Edit
 title.contains("Общая база",true)->Icons.Outlined.Storage
 title.contains("Методич",true)->Icons.Outlined.MenuBook
 title.contains("Примеры",true)->Icons.Outlined.Assignment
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
  val base=Brush.verticalGradient(listOf(Color(0xFF061C1C),AmenBackground,Color(0xFF071313)))
  val violetCenter=Offset(w*.96f,h*.12f);val blueCenter=Offset(w*.05f,h*.83f)
  val vr=(w*.7f).coerceAtLeast(1f);val br=(w*.75f).coerceAtLeast(1f)
  val halo=Brush.radialGradient(listOf(AmenViolet.copy(alpha=.27f*intensity),Color.Transparent),center=violetCenter,radius=vr)
  val lower=Brush.radialGradient(listOf(AmenBlue.copy(alpha=.24f*intensity),Color.Transparent),center=blueCenter,radius=br)
  val gradient=Brush.horizontalGradient(listOf(AmenBlue,AmenGreen,AmenBlue))
  val waves=List(3){i->
   val y=h*(.86f+i*.045f)
   Path().apply{moveTo(-w*.1f,y);cubicTo(w*.19f,y-h*.15f,w*.34f,y+h*.11f,w*.59f,y-h*.015f);cubicTo(w*.8f,y-h*.12f,w*.93f,y+h*.035f,w*1.1f,y-h*.095f)}
  }
  val glow=Stroke(8.dp.toPx());val line=Stroke(1.2.dp.toPx())
  onDrawBehind{
   drawRect(base)
   drawCircle(halo,radius=vr,center=violetCenter)
   drawCircle(lower,radius=br,center=blueCenter)
   waves.forEach{path->drawPath(path,gradient,alpha=.18f*intensity,style=glow);drawPath(path,gradient,alpha=.72f*intensity,style=line)}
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
@Composable internal fun AmenPower(running:Boolean,autoReply:Boolean,animate:Boolean=true,phase:WebStatusPhase?=null,onClick:()->Unit){
 val active=running&&autoReply
 val tone=if(active)AmenGreen else if(running)AmenViolet else AmenMuted
 val pulse=if(active&&animate){
  val transition=rememberInfiniteTransition(label="orb")
  transition.animateFloat(.52f,1f,infiniteRepeatable(tween(2600),RepeatMode.Reverse),label="orbGlow")
 }else remember{mutableStateOf(.78f)}
 BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
  val orbHeight=(maxWidth*.58f).coerceIn(156.dp,236.dp)
  Box(Modifier.fillMaxWidth().height(orbHeight),contentAlignment=Alignment.Center){
   Canvas(Modifier.matchParentSize()){
    val r=size.height*.36f
    val c=Offset(size.width*.5f,size.height*.44f)
    val aura=pulse.value
    val bright=if(active)AmenBlue else AmenMuted
    drawCircle(Brush.radialGradient(listOf(bright.copy(alpha=.28f*aura),Color.Transparent),center=c,radius=r*1.65f),radius=r*1.65f,center=c)
    val sphere=Brush.radialGradient(listOf(Color(0xFF1A846E),Color(0xFF0A423B),Color(0xFF041313)),center=Offset(c.x-r*.36f,c.y-r*.45f),radius=r*1.65f)
    val rim=Brush.sweepGradient(listOf(Color(0xFF116C59),bright,Color.White,Color(0xFF126C59),bright),center=c)
    val energy=if(active)aura else .35f
    drawCircle(sphere,radius=r,center=c)
    drawCircle(rim,radius=r,center=c,alpha=.20f*energy,style=Stroke(16.dp.toPx()))
    drawCircle(rim,radius=r,center=c,style=Stroke(2.4.dp.toPx()))
    drawCircle(bright.copy(alpha=.45f),radius=r*.94f,center=c,style=Stroke(.8.dp.toPx()))
    for(k in 1..3){
     val w=r*2f*k/4f
     drawOval(bright.copy(alpha=.14f),topLeft=Offset(c.x-w/2,c.y-r*.93f),size=androidx.compose.ui.geometry.Size(w,r*1.86f),style=Stroke(.7.dp.toPx()))
     val h=r*2f*k/4f
     drawOval(bright.copy(alpha=.13f),topLeft=Offset(c.x-r*.93f,c.y-h/2),size=androidx.compose.ui.geometry.Size(r*1.86f,h),style=Stroke(.7.dp.toPx()))
    }
    for(k in 0..27){
     val angle=k*2.39996323
     val rr=r*.88f*kotlin.math.sqrt((k+1)/28.0).toFloat()
     val spot=Offset(c.x+(kotlin.math.cos(angle)*rr).toFloat(),c.y+(kotlin.math.sin(angle)*rr).toFloat())
     drawCircle(bright.copy(alpha=.40f*energy),radius=1.dp.toPx(),center=spot)
    }
    // A decorative energy waveform, not a microphone or network activity meter.
    val wave=Path().apply{
     for(k in 0..96){
      val x=size.width*k/96f
      val envelope=(1f-kotlin.math.abs(x-c.x)/(size.width*.5f)).coerceIn(0f,1f)
      val y=c.y+(kotlin.math.sin(k*.43+energy*2).toFloat()*.7f+kotlin.math.sin(k*1.17).toFloat()*.3f)*r*.22f*envelope*energy
      if(k==0)moveTo(x,y) else lineTo(x,y)
     }
    }
    val waveBrush=Brush.horizontalGradient(listOf(Color.Transparent,bright.copy(alpha=.8f),Color.White,bright.copy(alpha=.8f),Color.Transparent))
    drawPath(wave,waveBrush,alpha=.17f,style=Stroke(9.dp.toPx()))
    drawPath(wave,waveBrush,alpha=.8f,style=Stroke(1.4.dp.toPx()))
    val plane=Path().apply{moveTo(c.x-r*.55f,c.y-r*.03f);lineTo(c.x+r*.57f,c.y-r*.48f);lineTo(c.x+r*.31f,c.y+r*.48f);lineTo(c.x-r*.02f,c.y+r*.19f);lineTo(c.x-r*.22f,c.y+r*.32f);lineTo(c.x-r*.17f,c.y+r*.02f);lineTo(c.x+r*.33f,c.y-r*.27f);lineTo(c.x-r*.35f,c.y+r*.11f);close()}
    drawPath(plane,Brush.verticalGradient(listOf(Color.White,AmenBlue,Color(0xFF168A69)),startY=c.y-r*.5f,endY=c.y+r*.5f),alpha=if(active)1f else .7f)
    drawCircle(Color.White.copy(alpha=.15f),radius=r*.12f,center=Offset(c.x-r*.43f,c.y-r*.6f))
    for(k in 0..2){
     val w=r*(1.9f+k*.35f);val h=r*(.19f+k*.06f)
     drawOval(Brush.horizontalGradient(listOf(Color.Transparent,bright,Color.Transparent)),topLeft=Offset(c.x-w/2,size.height*.87f-h/2),size=androidx.compose.ui.geometry.Size(w,h),alpha=.42f-k*.10f,style=Stroke(1.2.dp.toPx()))
    }
   }
   Text("AMEN AI",color=AmenMuted,fontSize=11.sp,fontWeight=FontWeight.Bold,modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp))
  }
 }
 Surface(color=Color(0xFF0B2227),shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,tone.copy(alpha=.6f)),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Box(Modifier.size(11.dp).background(tone,CircleShape))
   Column(Modifier.weight(1f)){Text(phase?.title?:if(active)"AI активен" else if(running)"AI подключается / пауза" else "AI остановлен",fontWeight=FontWeight.Bold,fontSize=15.sp,color=AmenWhite);Text(if(active)"Автоответы в разрешённых чатах" else if(running)"Нажми для остановки" else "Нажми для запуска",fontSize=11.sp,color=AmenMuted)}
   Switch(running,{onClick()},colors=SwitchDefaults.colors(checkedTrackColor=Color(0xFF009E72),checkedThumbColor=Color.White))
  }
 }
}
@Composable internal fun AmenAiTabs(active:String,nav:(String)->Unit){
 val items=listOf(Triple("Модели","Модели",Icons.Outlined.Memory),Triple("Поведение","Правила ответов",Icons.Outlined.Tune),Triple("Обучение","Обучение",Icons.Outlined.Psychology),Triple("Память","База знаний",Icons.Outlined.Storage))
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val columns=if(maxWidth>=410.dp)4 else 2
  Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
   items.chunked(columns).forEach{group->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
     group.forEach{item->
      val selected=active==item.second
      Surface(onClick={nav(item.second)},modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics{this.selected=selected},color=if(selected)Color(0xFF0B4237) else AmenPanel,shape=RoundedCornerShape(13.dp),border=BorderStroke(1.dp,if(selected)AmenBlue else AmenBorder)){
       Row(Modifier.background(Brush.horizontalGradient(listOf(if(selected)AmenBlue.copy(alpha=.12f) else AmenViolet.copy(alpha=.05f),Color.Transparent))).padding(horizontal=5.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
        Icon(item.third,null,tint=if(selected)AmenBlue else AmenViolet,modifier=Modifier.size(17.dp))
        Spacer(Modifier.width(4.dp))
        Text(item.first,color=if(selected)AmenBlue else AmenWhite,fontWeight=FontWeight.SemiBold,fontSize=12.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
       }
      }
     }
    }
   }
  }
 }
}
@Composable internal fun AmenBottomBar(active:String,running:Boolean,nav:(String)->Unit,toggle:()->Unit){
 Surface(color=Color(0xFF061316),border=BorderStroke(1.dp,AmenBlue.copy(alpha=.36f)),shape=RoundedCornerShape(topStart=18.dp,topEnd=18.dp),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.fillMaxWidth().heightIn(min=66.dp).padding(horizontal=3.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly){
   listOf("Главная","Чаты","power","Модели","Настройки").forEach{item->
    if(item=="power"){
     val tint=if(running)AmenGreen else AmenBlue
     Box(Modifier.weight(1f),contentAlignment=Alignment.Center){
      Surface(onClick=toggle,shape=CircleShape,color=Color(0xFF0B302B),border=BorderStroke(2.dp,tint),modifier=Modifier.size(54.dp)){
       Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tint.copy(alpha=.22f),Color(0xFF061A18),AmenViolet.copy(alpha=.25f)))),contentAlignment=Alignment.Center){Icon(Icons.Outlined.PowerSettingsNew,if(running)"Остановить AI" else "Запустить AI",tint=tint,modifier=Modifier.size(27.dp))}
      }
     }
    }else{
     val selected=active==item
     val label=if(item=="Модели")"AI" else item
     Column(Modifier.weight(1f).heightIn(min=56.dp).clip(RoundedCornerShape(12.dp)).clickable{nav(item)}.semantics{this.selected=selected}.background(if(selected)AmenBlue.copy(alpha=.09f) else Color.Transparent).padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
      Icon(amenIcon(label),null,tint=if(selected)AmenBlue else AmenMuted,modifier=Modifier.size(22.dp))
      Text(label,fontSize=10.sp,color=if(selected)AmenBlue else AmenMuted,maxLines=1,overflow=TextOverflow.Ellipsis)
      Box(Modifier.padding(top=3.dp).size(18.dp,2.dp).background(if(selected)AmenBlue else Color.Transparent,RoundedCornerShape(2.dp)))
     }
    }
   }
  }
 }
}
internal data class AmenShortcut(val title:String,val detail:String,val target:String)
@Composable internal fun AmenShortcuts(items:List<AmenShortcut>,compact:Boolean=false,nav:(String)->Unit){
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val count=LayoutPolicy.shortcutColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale,compact)
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 items.chunked(count).forEach{group->
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
 group.forEachIndexed{i,item->
 val tint=AmenBlue
 Surface(onClick={nav(item.target)},modifier=Modifier.weight(1f).heightIn(min=if(compact)68.dp else 80.dp),color=AmenPanel,shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,tint.copy(alpha=.48f))){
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
 val destructive=title.startsWith("Удалить",true)||title.startsWith("Очистить",true)
 val accent=if(destructive)Color(0xFFFF8496) else AmenBlue
 val colors=if(!enabled)listOf(Color(0xFF242D3A),Color(0xFF242D3A)) else if(destructive)listOf(Color(0xFF431C2C),Color(0xFF72293D)) else listOf(Color(0xFF075A47),Color(0xFF08644C),Color(0xFF064637))
 Surface(onClick=onClick,enabled=enabled,shape=RoundedCornerShape(14.dp),color=Color.Transparent,modifier=Modifier.fillMaxWidth().heightIn(min=46.dp)){
 Box(Modifier.background(Brush.horizontalGradient(colors),RoundedCornerShape(14.dp)).border(1.dp,if(enabled)accent.copy(alpha=.85f) else AmenBorder,RoundedCornerShape(14.dp)).padding(horizontal=13.dp,vertical=11.dp),contentAlignment=Alignment.Center){
 val icon=when{
  title.startsWith("+")||title.startsWith("Добавить")->Icons.Outlined.Add
  title.contains("Сохранить")||title.contains("Запомнить")->Icons.Outlined.Check
  title.startsWith("Удалить")||title.startsWith("Очистить")->Icons.Outlined.Delete
  title.startsWith("Остановить")->Icons.Outlined.PowerSettingsNew
  title.startsWith("Включить")||title.startsWith("Запустить")->Icons.Outlined.PlayArrow
  title.startsWith("Открыть")->Icons.Outlined.ArrowForward
  title.startsWith("Проверить")->Icons.Outlined.Verified
  else->null
 }
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  if(icon!=null)Icon(icon,null,tint=if(enabled)accent else AmenMuted,modifier=Modifier.size(19.dp))
  Text(title,color=if(enabled)Color.White else AmenMuted,fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
 }
 }
 }
}
@Composable internal fun AmenHero(running:Boolean){
 Surface(color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
 Row(Modifier.background(Brush.horizontalGradient(listOf(AmenPanel,Color(0xFF103C34)))).padding(horizontal=10.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f)){Text("Привет, Amen! 👋",fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold);Text(if(running)"Я на связи и готов помогать в Telegram" else "Готов к настройке и запуску",fontSize=11.sp,lineHeight=15.sp,color=AmenMuted)}
 Box(Modifier.size(66.dp).background(Brush.radialGradient(listOf(Color(0xFF06A877).copy(alpha=.50f),Color.Transparent))),contentAlignment=Alignment.Center){Image(painterResource(R.drawable.amen_neural),contentDescription=null,modifier=Modifier.size(58.dp))}
 }
 }
}
@Composable internal fun AmenMetrics(replies:Long,groups:Int,knowledge:Int?,groupLabel:String="разрешено\nгрупп"){
 val entries=listOf(Triple("ответов\nсегодня",replies.toString(),Icons.Outlined.Forum),Triple(groupLabel,groups.toString(),Icons.Outlined.Groups),Triple("знаний\nв памяти",knowledge?.toString()?:"—",Icons.Outlined.MenuBook))
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val count=LayoutPolicy.metricColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale)
  Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   entries.chunked(count).forEach{row->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     row.forEach{item->
      val tint=if(item.third==Icons.Outlined.Groups)AmenViolet else AmenBlue
      Surface(color=AmenPanel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.weight(1f).heightIn(min=82.dp)){
       Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(tint.copy(alpha=.12f),Color.Transparent))).padding(vertical=9.dp,horizontal=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        Icon(item.third,contentDescription=null,tint=tint,modifier=Modifier.size(21.dp))
        Text(item.second,fontSize=19.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold)
        Text(item.first,fontSize=10.sp,lineHeight=13.sp,color=AmenMuted,textAlign=TextAlign.Center)
       }
      }
     }
     repeat(count-row.size){Spacer(Modifier.weight(1f))}
    }
   }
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
 val shape=RoundedCornerShape(13.dp)
 Surface(onClick=onClick,shape=shape,color=Color.Transparent,modifier=Modifier.heightIn(min=40.dp).semantics{this.selected=selected}){
 Box(Modifier.background(if(selected)Brush.horizontalGradient(listOf(Color(0xFF0B4A55),Color(0xFF16314F))) else Brush.horizontalGradient(listOf(AmenPanel,AmenPanel)),shape).border(1.dp,if(selected)AmenBlue.copy(alpha=.85f) else AmenBorder,shape).padding(horizontal=12.dp,vertical=8.dp),contentAlignment=Alignment.Center){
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
@Composable internal fun AmenLearningOverview(active:Int,total:Int,manuals:Int,answers:Int){
 Surface(color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenBlue.copy(alpha=.40f)),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0B2836),AmenPanel,Color(0xFF201D40)))).padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Box(Modifier.size(46.dp).background(Brush.radialGradient(listOf(AmenBlue.copy(alpha=.20f),Color.Transparent)),RoundedCornerShape(14.dp)).border(1.dp,AmenBlue.copy(alpha=.35f),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Psychology,null,tint=AmenBlue,modifier=Modifier.size(28.dp))}
    Column(Modifier.weight(1f)){Text("Центр обучения AI",fontSize=17.sp,fontWeight=FontWeight.Bold);Text("Единая память · локальные и онлайн-модели",fontSize=11.sp,color=AmenMuted)}
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(Triple("Методички",manuals.toString(),Icons.Outlined.MenuBook),Triple("Готовые ответы",answers.toString(),Icons.Outlined.Forum),Triple("Примеры",active.toString()+"/"+total,Icons.Outlined.AutoAwesome)).forEachIndexed{i,item->
     Column(Modifier.weight(1f).background(Color(0xFF081925),RoundedCornerShape(12.dp)).border(1.dp,AmenBorder,RoundedCornerShape(12.dp)).padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
      Icon(item.third,null,tint=if(i==2)AmenViolet else AmenBlue,modifier=Modifier.size(21.dp))
      Text(item.second,fontSize=19.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
      Text(item.first,fontSize=10.sp,color=AmenMuted,textAlign=TextAlign.Center,maxLines=2)
     }
    }
   }
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){Icon(Icons.Outlined.CheckCircle,null,tint=AmenGreen,modifier=Modifier.size(17.dp));Text("Утверждённые знания хранятся до удаления",fontSize=12.sp,color=AmenGreen)}
  }
 }
}
@Composable internal fun AmenSearch(query:String,change:(String)->Unit){
 OutlinedTextField(query,change,modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(18.dp),placeholder={Text("Поиск по названию или ID…",fontSize=13.sp)},leadingIcon={Icon(Icons.Outlined.Search,null,tint=AmenMuted)},trailingIcon={if(query.isNotEmpty())IconButton(onClick={change("")}){Icon(Icons.Outlined.Close,"Очистить поиск",tint=AmenMuted)}},colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=AmenPanel,focusedContainerColor=AmenPanel,unfocusedBorderColor=AmenBorder))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun AmenMemoryOverview(summary:MemoryArchiveSummary,lastExport:String,lastImport:String){
 Surface(color=AmenPanel,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Icon(Icons.Outlined.Lock,contentDescription=null,tint=AmenBlue,modifier=Modifier.size(24.dp))
    Column(Modifier.weight(1f)){Text("Память AI",fontWeight=FontWeight.Bold,color=AmenWhite);Text("Переносимый архив · AES-256",color=AmenMuted,fontSize=11.sp)}
   }
   FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
    listOf("Профили" to summary.contacts,"Прозвища" to summary.aliases,"Личные ответы" to summary.personalReplies,"Примеры" to summary.examples,"Методички" to summary.manuals,"Знания" to summary.knowledge,"Реплики" to summary.conversations,"Боты" to summary.bots).forEach{(label,count)->
     Surface(color=AmenBackground,shape=RoundedCornerShape(10.dp),modifier=Modifier.widthIn(min=82.dp)){
      Column(Modifier.padding(horizontal=10.dp,vertical=7.dp)){Text(count.toString(),color=AmenBlue,fontWeight=FontWeight.Bold,fontSize=18.sp);Text(label,color=AmenMuted,fontSize=11.sp)}
     }
    }
   }
   Text("Знания и новые разрешённые реплики сохраняются до удаления. Старые согласия сохраняют прежний срок.",color=AmenMuted,fontSize=12.sp)
   HorizontalDivider(color=AmenBorder)
   Text("Последняя копия: "+lastExport,color=AmenWhite,fontSize=12.sp)
   Text("Последнее восстановление: "+lastImport,color=AmenMuted,fontSize=12.sp)
  }
 }
}
