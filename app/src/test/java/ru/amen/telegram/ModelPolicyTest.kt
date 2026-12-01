package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ModelPolicyTest{
 @Test fun correctQwen3FileNames(){
  val rows=ModelCatalog.entries.filter{it.repo.contains("Qwen3-4B")}
  assertEquals(3,rows.size)
  assertEquals(setOf("Qwen_Qwen3-4B-Instruct-2507-Q4_K_M.gguf","Qwen_Qwen3-4B-Instruct-2507-Q5_K_M.gguf","Qwen_Qwen3-4B-Instruct-2507-Q6_K.gguf"),rows.map{it.file}.toSet())
 }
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
