package ru.amen.telegram
internal object ArtifactDeliveryPolicy{
 fun sameSource(entry:ChatArtifactQueue.Entry,target:WebReplyPolicy.Target,mid:Long)=
  mid>0L&&entry.sourceMid==mid&&entry.peer==target.peer&&entry.topic==target.topic&&entry.route==target.route
 fun claimable(entry:ChatArtifactQueue.Entry,target:WebReplyPolicy.Target,mid:Long)=
  target.valid()&&sameSource(entry,target,mid)&&entry.delivery=="ready"&&entry.ready&&entry.kind in listOf("pdf","txt","docx","xlsx","pptx","image")&&ChatArtifactQueue.validFile(entry.kind,entry.file)
 fun transition(from:String,to:String)=from=="attempting"&&to in setOf("submitted","uncertain","manual")
 fun finalState(clickPossible:Boolean,observed:Boolean)=when{observed->"submitted";clickPossible->"uncertain";else->"manual"}
 fun needsReview(entry:ChatArtifactQueue.Entry)=!entry.ready||entry.delivery in setOf("attempting","uncertain","manual")
 fun reason(code:String)=when(code){
  "file-target-changed","permission-changed"->"Разрешение или исходный чат изменились"
  "file-already-claimed"->"Запрос уже обработан или недоступен"
  "file-missing"->"Документ не найден"
  "file-size"->"Размер документа не поддерживается"
  "reply-unavailable"->"Не удалось подтвердить ответ на исходное сообщение"
  "attachment-unavailable","file-picker-unavailable"->"Telegram Web не открыл выбор вложения"
  "file-preview-unconfirmed"->"Не удалось подтвердить вложение перед отправкой"
  else->"Отправка документа не подтверждена"
 }
}
