package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
class ScmPublicHelpTest {
 @Test fun publicOnly(){
  assertTrue(ScmPublicHelp.answer("@scm:777:guest")!!.contains("14 суток"))
  assertTrue(ScmPublicHelp.answer("@scm:777:admin")!!.contains("администратор"))
  assertNull(ScmPublicHelp.answer("@scm:777:secret"))
 }
}
