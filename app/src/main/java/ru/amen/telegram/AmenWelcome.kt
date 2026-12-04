package ru.amen.telegram
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun AmenWelcome(version:String,begin:()->Unit){
 val items=listOf("Подключение Telegram" to "Вход в свой аккаунт","Модели AI" to "Онлайн или на телефоне","Обучение и память" to "Свои инструкции и методички","Привязка чатов" to "Только выбранные переписки")
 Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
  Box(Modifier.widthIn(max=244.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(26.dp)).background(Brush.radialGradient(listOf(Color(0xFF125D4B),AmenBackground))).border(1.dp,AmenBlue.copy(alpha=.35f),RoundedCornerShape(26.dp)),contentAlignment=Alignment.Center){
   AmenMark(Modifier.fillMaxSize())
  }
  Text("Amen Telegram AI",fontSize=28.sp,lineHeight=32.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,color=AmenWhite)
  Text("Добро пожаловать",fontSize=18.sp,fontWeight=FontWeight.SemiBold,color=AmenBlue)
  Text("Настрой своего помощника в несколько понятных шагов.",fontSize=13.sp,lineHeight=18.sp,textAlign=TextAlign.Center,color=AmenMuted)
  items.forEach{item->
   Surface(color=AmenPanel,shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,AmenBorder),modifier=Modifier.fillMaxWidth()){
    Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
     Icon(amenIcon(item.first),null,tint=AmenBlue,modifier=Modifier.size(24.dp))
     Column(Modifier.weight(1f)){Text(item.first,fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=AmenWhite);Text(item.second,fontSize=12.sp,color=AmenMuted)}
    }
   }
  }
  AmenGradientButton("Начать настройку",onClick=begin)
  Text("Версия "+version,fontSize=11.sp,color=AmenMuted)
 }
}
