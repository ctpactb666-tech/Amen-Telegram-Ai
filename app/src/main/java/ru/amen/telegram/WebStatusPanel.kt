package ru.amen.telegram

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class WebStatusPhase(val title:String){
 ACTIVE("AI активен"), CONNECTING("Подключение AI"), OFFLINE("Ожидание сети"),
 RECOVERING("Восстановление связи"), PAUSED("AI на паузе"),
 ERROR("AI остановлен · ошибка"), STOPPED("AI остановлен")
}
internal object WebStatusPolicy{
 fun phase(running:Boolean,fresh:Boolean,scheduleAllowed:Boolean,recovering:Boolean,offline:Boolean,error:Boolean)=when{
  !running->if(error)WebStatusPhase.ERROR else WebStatusPhase.STOPPED
  !scheduleAllowed->WebStatusPhase.PAUSED
  offline->WebStatusPhase.OFFLINE
  recovering->WebStatusPhase.RECOVERING
  fresh->WebStatusPhase.ACTIVE
  else->WebStatusPhase.CONNECTING
 }
}
@Composable internal fun AmenWebStatusPanel(phase:WebStatusPhase,status:String,recovery:WebBackgroundService.RecoveryStatus?,visible:Boolean,onDiagnostics:(()->Unit)?=null){
 val tone=when(phase){
  WebStatusPhase.ACTIVE->AmenGreen
  WebStatusPhase.CONNECTING->AmenBlue
  WebStatusPhase.OFFLINE,WebStatusPhase.RECOVERING,WebStatusPhase.PAUSED->Color(0xFFFFC078)
  WebStatusPhase.ERROR->MaterialTheme.colorScheme.error
  WebStatusPhase.STOPPED->AmenMuted
 }
 Surface(color=AmenPanel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,tone.copy(alpha=.45f)),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Box(Modifier.size(10.dp).background(tone,CircleShape))
    Text("Состояние Telegram Web",fontWeight=FontWeight.Bold,fontSize=14.sp,color=AmenWhite,modifier=Modifier.weight(1f))
   }
   Text(phase.title,color=tone,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
   val explanation=when(phase){
    WebStatusPhase.ACTIVE->status.ifBlank{"Последняя проверка чата актуальна"}
    WebStatusPhase.CONNECTING->status.ifBlank{"Ожидается подтверждение чата"}
    WebStatusPhase.OFFLINE->"Нет доступной сети Android. Ожидается подключение."
    WebStatusPhase.RECOVERING->"Служба восстанавливает соединение."
    WebStatusPhase.PAUSED->"Автоответы приостановлены расписанием или временной паузой."
    WebStatusPhase.ERROR->status.ifBlank{"Требуется ручная проверка"}
    WebStatusPhase.STOPPED->"Запусти AI для проверки связи."
   }
   Text(explanation,fontSize=12.sp,color=AmenMuted)
   if(recovery!=null&&phase in setOf(WebStatusPhase.OFFLINE,WebStatusPhase.RECOVERING))WebRecoveryPanel(recovery,visible)
   if(onDiagnostics!=null)TextButton(onClick=onDiagnostics,modifier=Modifier.fillMaxWidth()){Text("Открыть диагностику")}
   if(phase==WebStatusPhase.ACTIVE)Text("Проверка чата не является гарантией доставки следующего сообщения.",fontSize=11.sp,color=AmenMuted)
  }
 }
}
