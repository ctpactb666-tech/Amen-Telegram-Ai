package ru.amen.telegram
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
private val stepIcons=listOf(Icons.Outlined.FolderOpen,Icons.Outlined.Link,Icons.Outlined.Memory,Icons.Outlined.Security,Icons.Outlined.Notifications,Icons.Outlined.PersonOutline,Icons.Outlined.Groups,Icons.Outlined.PlayArrow)
private val stepDescriptions=listOf("Восстановление знаний","Вход в аккаунт","Онлайн или локально","Видимость статуса","Работа в фоне","Условия ответов","Группы и личные чаты","Готовность службы")
@Composable internal fun AmenWizardRail(step:Int,select:(Int)->Unit){
 Text("Мастер настройки",fontSize=16.sp,fontWeight=FontWeight.Bold,color=AmenWhite)
 Text("Шаг "+(step+1)+" из "+WebSetupOrder.titles.size,fontSize=12.sp,color=AmenMuted)
 WebSetupOrder.titles.forEachIndexed{i,title->
  val active=i==step
  Surface(onClick={select(i)},modifier=Modifier.fillMaxWidth().semantics{selected=active},shape=RoundedCornerShape(12.dp),color=if(active)Color(0xFF10483C) else AmenPanel,border=BorderStroke(1.dp,if(active)AmenBlue else AmenBorder.copy(alpha=.6f))){
   Row(Modifier.padding(8.dp).heightIn(min=40.dp),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(24.dp).background(if(active)AmenBlue else Color.Transparent,CircleShape).border(1.dp,if(active)AmenBlue else AmenBorder,CircleShape),contentAlignment=Alignment.Center){Text((i+1).toString(),fontSize=11.sp,fontWeight=FontWeight.Bold,color=if(active)AmenBackground else AmenMuted)}
    Column(Modifier.weight(1f)){Text(title,fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.SemiBold,color=if(active)AmenBlue else AmenWhite);Text(stepDescriptions[i],fontSize=10.sp,lineHeight=13.sp,color=AmenMuted)}
   }
  }
 }
}
@Composable internal fun AmenWizardHeader(step:Int,showSteps:Boolean,select:(Int)->Unit){
 Surface(shape=RoundedCornerShape(18.dp),color=AmenPanel,border=BorderStroke(1.dp,AmenBlue.copy(alpha=.4f)),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF103A31),AmenPanel))).padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
   Text("ШАГ "+(step+1)+" ИЗ "+WebSetupOrder.titles.size,fontSize=11.sp,fontWeight=FontWeight.Bold,color=AmenBlue)
   LinearProgressIndicator(progress={(step+1)/WebSetupOrder.titles.size.toFloat()},modifier=Modifier.fillMaxWidth(),color=AmenBlue,trackColor=AmenBorder)
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Box(Modifier.size(54.dp).background(Color(0xFF0E5140),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){Icon(stepIcons[step],null,tint=AmenBlue,modifier=Modifier.size(30.dp))}
    Column(Modifier.weight(1f)){Text(WebSetupOrder.titles[step],fontSize=21.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=AmenWhite);Text(stepDescriptions[step],fontSize=12.sp,color=AmenMuted)}
   }
   if(showSteps)BoxWithConstraints(Modifier.fillMaxWidth()){
    val columns=LayoutPolicy.wizardColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale)
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
     WebSetupOrder.titles.indices.toList().chunked(columns).forEach{group->
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
       group.forEach{i->Surface(onClick={select(i)},modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics{selected=i==step},shape=RoundedCornerShape(8.dp),color=if(i==step)AmenBlue else AmenBackground,border=BorderStroke(1.dp,if(i==step)AmenBlue else AmenBorder)){
        Box(contentAlignment=Alignment.Center){Text((i+1).toString(),fontSize=12.sp,fontWeight=FontWeight.Bold,color=if(i==step)AmenBackground else AmenMuted)}
       }}
      }
     }
    }
   }
  }
 }
}
@Composable internal fun AmenHomeConnection(profile:String,connected:Boolean,previousLogin:Boolean,onClick:()->Unit){
 Surface(onClick=onClick,modifier=Modifier.fillMaxWidth(),color=AmenPanel,shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,if(connected)AmenGreen.copy(alpha=.7f) else AmenBorder)){
  Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   TelegramMark(Modifier.size(30.dp))
   Column(Modifier.weight(1f)){Text(if(connected)"Telegram на связи" else if(previousLogin)"Вход ранее подтверждён" else "Подключение Telegram",fontWeight=FontWeight.Bold,fontSize=14.sp,color=if(connected)AmenGreen else AmenWhite);Text(profile,fontSize=11.sp,color=AmenMuted)}
   Icon(if(connected)Icons.Outlined.CheckCircle else Icons.Outlined.ChevronRight,null,tint=if(connected)AmenGreen else AmenMuted)
  }
 }
}
@Composable internal fun AmenHomeBanner(running:Boolean,active:Boolean,phase:WebStatusPhase?=null,toggle:()->Unit){
 Surface(shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth(),color=AmenPanel,border=BorderStroke(1.dp,if(active)AmenGreen else AmenBorder)){
  Row(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0D4639),Color(0xFF071718)))).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   AmenMark(Modifier.size(68.dp))
   Column(Modifier.weight(1f)){Text(phase?.title?:if(active)"AI запущен" else if(running)"AI подключается / пауза" else "AI остановлен",fontSize=21.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=AmenWhite);Text(if(active)"Автоответы активны · фоновая служба" else "Управление помощником",fontSize=12.sp,color=AmenMuted)}
   Switch(running,{toggle()},colors=SwitchDefaults.colors(checkedTrackColor=Color(0xFF009E72),checkedThumbColor=Color.White))
  }
 }
}
@Composable internal fun AmenDashboardTiles(items:List<AmenShortcut>,nav:(String)->Unit){
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val columns=if(maxWidth.value/androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)>=390f)2 else 1
  Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   items.chunked(columns).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    group.forEach{item->Surface(onClick={nav(item.target)},modifier=Modifier.weight(1f).heightIn(min=82.dp),shape=RoundedCornerShape(16.dp),color=AmenPanel,border=BorderStroke(1.dp,AmenBlue.copy(alpha=.4f))){
     Row(Modifier.background(Brush.verticalGradient(listOf(Color(0xFF12352F),AmenPanel))).padding(11.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(42.dp).background(Brush.linearGradient(listOf(Color(0xFF13674F),Color(0xFF0B322C))),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Icon(amenIcon(item.title),null,tint=AmenBlue,modifier=Modifier.size(25.dp))}
      Column(Modifier.weight(1f)){Text(item.title,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Bold,color=AmenWhite);Text(item.detail,fontSize=11.sp,lineHeight=15.sp,color=AmenMuted,maxLines=3,overflow=TextOverflow.Ellipsis)}
      Icon(Icons.Outlined.ChevronRight,null,tint=AmenBlue,modifier=Modifier.size(18.dp))
     }
    }}
    repeat(columns-group.size){Spacer(Modifier.weight(1f))}
   }}
  }
 }
}
