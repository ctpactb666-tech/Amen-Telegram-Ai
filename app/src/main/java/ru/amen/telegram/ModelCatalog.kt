package ru.amen.telegram
data class CatalogEntry(val title:String,val repo:String,val file:String,val size:String,val notes:String){
 val requiresAccess get()=repo.startsWith("litert-community/Gemma")
 val page get()="https://huggingface.co/"+repo
 val download get()=page+"/resolve/main/"+file+"?download=true"
}
object ModelCatalog{
 val entries=listOf(
 CatalogEntry("Qwen 2.5 0.5B · GGUF Q4_K_M","Qwen/Qwen2.5-0.5B-Instruct-GGUF","qwen2.5-0.5b-instruct-q4_k_m.gguf","около 400 МБ","Лёгкая модель; экспериментальный GGUF-движок"),
 CatalogEntry("Llama 3.2 1B · GGUF Q4_K_M","bartowski/Llama-3.2-1B-Instruct-GGUF","Llama-3.2-1B-Instruct-Q4_K_M.gguf","около 810 МБ","Проверь лицензию Meta; экспериментальный GGUF"),
 CatalogEntry("Qwen 2.5 0.5B · INT8","litert-community/Qwen2.5-0.5B-Instruct","Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task","547 МБ","Быстрые ответы, кандидат для русского языка"),
 CatalogEntry("SmolLM 135M · INT8","litert-community/SmolLM-135M-Instruct","SmolLM-135M-Instruct_multi-prefill-seq_q8_ekv1280.task","167 МБ","Экспериментальная лёгкая модель; русский язык ограничен"),
 CatalogEntry("Qwen 2.5 1.5B · INT8","litert-community/Qwen2.5-1.5B-Instruct","Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task","1,6 ГБ","Более сложные диалоги"),
 CatalogEntry("Phi-4 Mini · INT8","litert-community/Phi-4-mini-instruct","Phi-4-mini-instruct_multi-prefill-seq_q8_ekv1280.task","3,94 ГБ","Тяжёлая модель; только после теста ОЗУ"),
 CatalogEntry("Gemma 3 1B · INT4","litert-community/Gemma3-1B-IT","gemma3-1b-it-int4.task","555 МБ","Компактная модель; начать с неё"),
 CatalogEntry("Gemma 3 1B · INT8","litert-community/Gemma3-1B-IT","Gemma3-1B-IT_multi-prefill-seq_q8_ekv1280.task","1,05 ГБ","Больше памяти; качество нужно сравнить"),
 CatalogEntry("Gemma 2 2B · INT8","litert-community/Gemma2-2B-IT","Gemma2-2B-IT_multi-prefill-seq_q8_ekv1280.task","2,71 ГБ","Тяжёлая модель; проверь ОЗУ")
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
