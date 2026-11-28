package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ModelPolicyTest{
 @Test fun localRejectsCloud(){assertFalse(ModelPolicy.allowed(ModelMode.LOCAL,"OpenAI",true))}
 @Test fun localAllowsLocal(){assertTrue(ModelPolicy.allowed(ModelMode.LOCAL,"Локальная модель",false))}
 @Test fun freeRequiresConfirmation(){assertFalse(ModelPolicy.allowed(ModelMode.FREE,"Groq",false));assertTrue(ModelPolicy.allowed(ModelMode.FREE,"Groq",true))}
 @Test fun manualAllowsSelected(){assertTrue(ModelPolicy.allowed(ModelMode.MANUAL,"OpenAI",false))}
}
