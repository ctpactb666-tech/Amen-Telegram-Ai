package ru.amen.telegram

import org.junit.Assert.*
import org.junit.Test

class AuthErrorsTest {
 @Test fun identifiesInvalidCode() = assertTrue(AuthErrors.describe(400,"PHONE_CODE_INVALID").contains("Неверный код"))
 @Test fun identifiesRateLimit() = assertTrue(AuthErrors.describe(429,"Too Many Requests").contains("много попыток"))
 @Test fun doesNotExposeServerMessage() = assertFalse(AuthErrors.describe(400,"secret value").contains("secret value"))
}
