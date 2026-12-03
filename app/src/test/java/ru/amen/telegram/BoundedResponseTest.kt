package ru.amen.telegram
import org.junit.Test
import org.junit.Assert.*
import java.io.StringReader
import java.io.IOException
import java.net.SocketTimeoutException
class BoundedResponseTest{
 @Test fun small(){assertEquals("abc",BoundedResponse.read(StringReader("abc"),3,100){0L})}
 @Test(expected=IOException::class) fun tooLarge(){BoundedResponse.read(StringReader("abcd"),3,100){0L}}
 @Test(expected=SocketTimeoutException::class) fun deadline(){var t=0L;BoundedResponse.read(StringReader("abc"),10,100){t+=101;t}}
 @Test fun missingAdapterOnly(){assertTrue(WebAdapterCall.missing("\"__amen_adapter_missing_v1__\""));assertFalse(WebAdapterCall.missing(null));assertFalse(WebAdapterCall.missing("\"submitted\""));assertFalse(WebAdapterCall.missing("\"unconfirmed-send\""))}
 @Test fun cachedInvocation(){val expr=WebAdapterCall.expression("commit","{}",false);assertFalse(expr.contains("Object.freeze"));assertTrue(expr.contains("a.commit({})"));assertTrue(WebAdapterCall.expression("snapshot","null",true,"({snapshot(){return 1}})").contains("Object.freeze"))}
}
