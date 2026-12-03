package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class OwnerContactPolicyTest{
 @Test fun matchOnlyNumericId(){val t=WebReplyPolicy.Target("-100","7","#-100");assertNull(OwnerContactPolicy.match("@example | друг",t,"123"));assertEquals("друг",OwnerContactPolicy.match("@example | друг | 123",t,"123")?.role);assertNull(OwnerContactPolicy.match("@example | друг | 123",t,"456"))}
 @Test fun rejectDuplicateId(){assertTrue(runCatching{OwnerContactPolicy.parse("@example | друг | 123\n@another | тестер | 123")}.isFailure)}
}
