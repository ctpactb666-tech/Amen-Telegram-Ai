package ru.amen.telegram
data class CatalogEntry(val title:String,val repo:String,val file:String,val size:String,val notes:String){
 val requiresAccess get()=false
 val page get()="https://huggingface.co/"+repo
 val download get()=page+"/resolve/main/"+file+"?download=true"
}
object LocalRamPolicy{
 const val EXTRA_BYTES=768L*1024*1024
 fun canLoad(fileBytes:Long,available:Long,threshold:Long)=fileBytes>0&&available>=threshold&&available-threshold>=fileBytes+EXTRA_BYTES
}
object ModelCatalog{
 val entries=listOf(
 CatalogEntry("Qwen 2.5 1.5B · Q4_K_M","Qwen/Qwen2.5-1.5B-Instruct-GGUF","qwen2.5-1.5b-instruct-q4_k_m.gguf","1,12 ГБ","Рекомендуемая лёгкая модель. Короткие ответы и повседневное общение."),
 CatalogEntry("Qwen 2.5 0.5B · Q4_K_M","Qwen/Qwen2.5-0.5B-Instruct-GGUF","qwen2.5-0.5b-instruct-q4_k_m.gguf","491 МБ","Минимальный размер. Для приветствий и простых реплик; сложные ответы могут быть неточными."),
 CatalogEntry("Qwen 2.5 Coder 1.5B · Q4_K_M","Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF","qwen2.5-coder-1.5b-instruct-q4_k_m.gguf","≈1 ГБ","Лёгкая специализированная модель для кода и команд. Не основной собеседник."),
 CatalogEntry("Qwen 3 4B Instruct · Q4_K_M","bartowski/Qwen_Qwen3-4B-Instruct-2507-GGUF","Qwen_Qwen3-4B-Instruct-2507-Q4_K_M.gguf","2,50 ГБ","Опциональный баланс качества и памяти. Требует заметно больше ОЗУ, чем 1.5B."),
 CatalogEntry("Qwen 2.5 1.5B · INT8","litert-community/Qwen2.5-1.5B-Instruct","Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task","1,6 ГБ","Резерв MediaPipe для устройств без GGUF. Проверяй совместимость.")
 )
}
enum class ModelMode(val label:String){
 MANUAL("Ручной выбор"), LOCAL("Только локальные"), FREE("Бесплатный онлайн (подтверждённый вручную)")
}
object ModelPolicy{
 fun mode(s:Store)=runCatching{ModelMode.valueOf(s.get("model_mode","MANUAL"))}.getOrDefault(ModelMode.MANUAL)
 fun provider(s:Store)=if(mode(s)==ModelMode.LOCAL)"Локальная модель" else s.get("provider","OpenAI")
 fun allowed(mode:ModelMode,provider:String,confirmedFree:Boolean)=when(mode){
 ModelMode.MANUAL->true
 ModelMode.LOCAL->provider=="Локальная модель"
 ModelMode.FREE->provider=="Локальная модель"||confirmedFree
 }
 fun freeKey(provider:String,model:String)="free_confirmed_"+provider+"_"+model
 fun freeConfirmed(s:Store,provider:String,model:String)=s.flag(freeKey(provider,model))
}
