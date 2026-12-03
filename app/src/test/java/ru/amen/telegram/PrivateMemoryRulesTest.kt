package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class PrivateMemoryRulesTest{
 @Test fun onlyMatchingParticipant(){val raw="123 | Помнишь нашу шутку? | Конечно!";assertEquals("Конечно!",PrivateMemoryRules.match(raw,"123","помнишь нашу шутку"));assertNull(PrivateMemoryRules.match(raw,"456","помнишь нашу шутку"));assertNull(PrivateMemoryRules.match(raw,"123","другая шутка"))}
}
