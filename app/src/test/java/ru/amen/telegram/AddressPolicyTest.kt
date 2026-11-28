package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class AddressPolicyTest{
 @Test fun directName(){assertTrue(AddressPolicy.byName("Иван, привет","Иван, Amen"));assertFalse(AddressPolicy.byName("Иванов, привет","Иван"));assertFalse(AddressPolicy.byName("Вчера Иван сказал","Иван"))}
 @Test fun onlyDirectedQuestions(){assertNull(AddressPolicy.choose(AddressSignals(false,false,false,true),setOf(AddressTrigger.QUESTION)));assertEquals(AddressTrigger.QUESTION,AddressPolicy.choose(AddressSignals(true,false,false,true),setOf(AddressTrigger.QUESTION)))}
 @Test fun noDefault(){assertNull(AddressPolicy.choose(AddressSignals(true,true,true,true),emptySet()))}
 @Test fun mentionWins(){assertEquals(AddressTrigger.MENTION,AddressPolicy.choose(AddressSignals(true,true,true,true),AddressTrigger.entries.toSet()))}
 @Test fun noAiCommandWhenOff(){assertFalse(AddressPolicy.acknowledgment(false,false).contains("/amen_ai_local"))}
}
