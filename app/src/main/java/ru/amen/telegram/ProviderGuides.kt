package ru.amen.telegram
data class ProviderGuide(val name:String,val keys:String,val docs:String,val pricing:String,val suggestion:String,val summary:String,val freeOption:Boolean)
object ProviderGuides {
 val entries=listOf(
  ProviderGuide("Groq","https://console.groq.com/keys","https://console.groq.com/docs/quickstart","https://console.groq.com/docs/rate-limits","qwen/qwen3.8-27b","Быстрые текстовые ответы. Бесплатная квота зависит от аккаунта.",true),
  ProviderGuide("OpenRouter","https://openrouter.ai/keys","https://openrouter.ai/docs/quickstart","https://openrouter.ai/collections/free-models","openrouter/free","Бесплатный маршрутизатор; конкретная модель может меняться. Лимиты действуют.",true),
  ProviderGuide("Gemini","https://aistudio.google.com/apikey","https://ai.google.dev/gemini-api/docs/openai","https://ai.google.dev/gemini-api/docs/pricing","","Выбери Flash-модель с бесплатным тарифом в своём регионе. Не все модели бесплатны.",true),
  ProviderGuide("Grok / xAI","https://console.x.ai/","https://docs.x.ai/","https://docs.x.ai/developers/pricing","","Grok API обычно платный; бесплатный чат Grok не означает бесплатный API.",false),
  ProviderGuide("OpenAI","https://platform.openai.com/api-keys","https://platform.openai.com/docs/quickstart","https://openai.com/api/pricing/","","API с отдельной оплатой; подписка ChatGPT не покрывает API.",false),
  ProviderGuide("Mistral AI","https://console.mistral.ai/","https://docs.mistral.ai/","https://mistral.ai/pricing","","Проверь тариф и баланс API. Бесплатный ключ не гарантирует бесплатные ответы.",false),
  ProviderGuide("DeepSeek","https://platform.deepseek.com/api_keys","https://api-docs.deepseek.com/","https://api-docs.deepseek.com/quick_start/pricing","","API с отдельным балансом; проверь стоимость.",false),
  ProviderGuide("Свой сервер","","","","","Свой AI-помощник через совместимый HTTPS API. Адрес, ключ, модель и проверка.",false)
 )
 fun find(name:String)=entries.firstOrNull{it.name==name}
}
