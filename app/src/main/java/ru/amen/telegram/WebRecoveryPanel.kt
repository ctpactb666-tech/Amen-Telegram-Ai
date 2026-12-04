package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable internal fun WebRecoveryPanel(state:WebBackgroundService.RecoveryStatus,visible:Boolean){
 var seconds by remember(state){mutableLongStateOf(WebReplyPolicy.retrySeconds(state.retryAt,android.os.SystemClock.elapsedRealtime()))}
 LaunchedEffect(state,visible){if(visible&&!state.offline){seconds=WebReplyPolicy.retrySeconds(state.retryAt,android.os.SystemClock.elapsedRealtime());while(isActive&&seconds>0){delay(1000);seconds=WebReplyPolicy.retrySeconds(state.retryAt,android.os.SystemClock.elapsedRealtime())}}}
 val amber=Color(0xFFFFC078)
 Surface(color=AmenPanel,shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,amber.copy(alpha=.45f)),modifier=Modifier.fillMaxWidth()){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(if(state.offline)"Ожидание сети" else "Восстановление соединения",color=amber,fontSize=14.sp)
   Text(state.reason,color=AmenMuted,fontSize=12.sp)
   Text(if(state.offline)"Ожидание Android · WebView не загружается" else if(seconds>0)"Повтор через "+seconds+" с · серия ошибок "+state.failures else "Подготовка следующей проверки",fontSize=12.sp)
   Text("Ответы не переотправляются. При ограничении Telegram нужна ручная проверка.",color=AmenMuted,fontSize=11.sp)
  }
 }
}
