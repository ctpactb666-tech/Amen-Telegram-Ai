package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class LicenseLedgerTest {
 @Test fun validateRequest(){val id="ab".repeat(32);assertEquals(id,LicenseLedgerPolicy.target("AMEN-REQUEST-V1:"+id));assertNull(LicenseLedgerPolicy.target(id));assertNull(LicenseLedgerPolicy.target("AMEN-REQUEST-V1:123"))}
 @Test fun normalizePayment(){assertEquals("ab".repeat(32),LicenseLedgerPolicy.paymentHash("AB".repeat(32)));assertNull(LicenseLedgerPolicy.paymentHash("fake"))}
}
