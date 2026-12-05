package ru.amen.telegram
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable internal fun AmenDocumentFormats(selected:String,select:(String)->Unit){
 val items=listOf("pdf" to "PDF","docx" to "Word","xlsx" to "Excel","pptx" to "PowerPoint","txt" to "Текст")
 BoxWithConstraints(Modifier.fillMaxWidth()){
 val columns=LayoutPolicy.documentColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale)
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 items.chunked(columns).forEach{group->
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   group.forEach{(kind,name)->
    Surface(onClick={select(kind)},modifier=Modifier.weight(1f).heightIn(min=64.dp),shape=RoundedCornerShape(14.dp),color=if(selected==kind)AmenGreen.copy(alpha=.12f) else AmenPanel,border=BorderStroke(1.dp,if(selected==kind)AmenGreen else AmenBorder)){
     Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      Icon(amenIcon("Документ"),null,tint=AmenBlue,modifier=Modifier.size(24.dp))
      Column(Modifier.weight(1f)){Text(name,color=AmenWhite,fontSize=13.sp,fontWeight=FontWeight.Bold);Text(kind.uppercase(),color=AmenMuted,fontSize=11.sp)}
      if(selected==kind)Text("✓",color=AmenGreen,fontSize=16.sp)
     }
    }
   }
   repeat(columns-group.size){Spacer(Modifier.weight(1f))}
  }
 }
 }
 }
}
@Composable internal fun AmenArtifactOverview(items:List<ChatArtifactQueue.Entry>,filter:String,onFilter:(String)->Unit){
 val review=items.count{ArtifactDeliveryPolicy.needsReview(it)}
 val counts=listOf("Все" to items.size,"Готовые" to items.size-review,"Проверка" to review)
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val columns=LayoutPolicy.metricColumns(maxWidth.value.toInt(),androidx.compose.ui.platform.LocalDensity.current.fontScale)
  Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
   counts.chunked(columns).forEach{group->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
     group.forEach{(name,count)->
      Surface(onClick={onFilter(name)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp),color=AmenPanel,border=BorderStroke(1.dp,if(filter==name)AmenGreen else AmenBorder)){
       Column(Modifier.padding(9.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        Text(count.toString(),color=if(filter==name)AmenGreen else AmenWhite,fontWeight=FontWeight.Bold,fontSize=20.sp)
        Text(name,fontSize=11.sp,color=AmenMuted)
       }
      }
     }
     repeat(columns-group.size){Spacer(Modifier.weight(1f))}
    }
   }
  }
 }
}
