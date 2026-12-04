package ru.amen.telegram
internal object AutoImagePolicy{
 fun validModel(model:String)=model.matches(Regex("[A-Za-z0-9._:/-]{1,180}"))&&model.contains('/')
 /** Explicit, per-request consent names the external service and the exact owner-selected model. */
 fun consentedPrompt(prompt:String,model:String):String?{
  if(!validModel(model))return null
  val marker="; разрешаю OpenRouter "+model
  if(!prompt.endsWith(marker))return null
  val text=prompt.removeSuffix(marker).trim()
  return text.takeIf{it.isNotBlank()&&it.length<=500&&!AssistancePolicy.blocked(it)}
 }
 fun claimable(entry:ChatArtifactQueue.Entry,target:WebReplyPolicy.Target,mid:Long)=
  target.valid()&&ArtifactDeliveryPolicy.sameSource(entry,target,mid)&&entry.kind=="image"&&!entry.ready&&entry.delivery=="ready"
}
