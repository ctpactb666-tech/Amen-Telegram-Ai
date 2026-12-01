package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ModelPolicyTest{
 @Test fun correctQwen3FileNames(){
  val rows=ModelCatalog.entries.filter{it.repo.contains("Qwen3-4B")}
  assertEquals(1,rows.size)
  assertEquals(setOf("Qwen_Qwen3-4B-Instruct-2507-Q4_K_M.gguf"),rows.map{it.file}.toSet())
 }
 @Test fun compactCatalog(){assertTrue(ModelCatalog.entries.any{it.file=="qwen2.5-1.5b-instruct-q4_k_m.gguf"});assertTrue(ModelCatalog.entries.none{it.file.endsWith("Q6_K.gguf")||it.file.endsWith("Q5_K_M.gguf")})}
 @Test fun providerGuide(){assertEquals(setOf("Groq","OpenRouter","Gemini"),ProviderGuides.entries.filter{it.freeOption}.map{it.name}.toSet());assertTrue(ProviderGuides.entries.filter{it.name!="Свой сервер"}.all{it.keys.startsWith("https://")&&it.docs.startsWith("https://")&&it.pricing.startsWith("https://")})}
 @Test fun validateResumeRange(){
  assertEquals(1000L,DownloadRange.total("bytes 100-999/1000",100L))
  assertNull(DownloadRange.total("bytes 0-999/1000",100L))
  assertNull(DownloadRange.total("bytes 100-500/1000",100L))
  assertNull(DownloadRange.strongTag("W/\"weak\""))
  assertEquals("\"abc\"",DownloadRange.strongTag("\"abc\""))
  assertEquals(60L,DownloadRange.retrySeconds(6))
 }
 @Test fun openCatalogAndMemory(){assertTrue(ModelCatalog.entries.none{it.requiresAccess});assertTrue(LocalRamPolicy.canLoad(3_000_000_000L,6_000_000_000L,1_000_000_000L));assertFalse(LocalRamPolicy.canLoad(3_000_000_000L,4_000_000_000L,1_000_000_000L))}
 @Test fun localRejectsCloud(){assertFalse(ModelPolicy.allowed(ModelMode.LOCAL,"OpenAI",true))}
 @Test fun localAllowsLocal(){assertTrue(ModelPolicy.allowed(ModelMode.LOCAL,"Локальная модель",false))}
 @Test fun freeRequiresConfirmation(){assertFalse(ModelPolicy.allowed(ModelMode.FREE,"Groq",false));assertTrue(ModelPolicy.allowed(ModelMode.FREE,"Groq",true))}
 @Test fun manualAllowsSelected(){assertTrue(ModelPolicy.allowed(ModelMode.MANUAL,"OpenAI",false))}
}
