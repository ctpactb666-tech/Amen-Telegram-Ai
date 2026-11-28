package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ReplyPolicyTest {
    private val now = 1_000_000L
    @Test fun recentAllowed() = assertTrue(ReplyPolicy.eligible(now,now-1000,0,0,true,true,true))
    @Test fun staleDenied() = assertFalse(ReplyPolicy.eligible(now,now-ReplyPolicy.MAX_AGE-1,0,0,true,true,true))
    @Test fun repeatDenied() = assertFalse(ReplyPolicy.eligible(now,now,now-1000,0,true,true,true))
    @Test fun manualReplyPauses() = assertFalse(ReplyPolicy.eligible(now,now,0,now-1000,true,true,true))
    @Test fun disabledDenied() = assertFalse(ReplyPolicy.eligible(now,now,0,0,true,false,true))
    @Test fun stoppedDenied() = assertFalse(ReplyPolicy.eligible(now,now,0,0,true,true,false))
    @Test fun unknownChatDenied() = assertFalse(ReplyPolicy.eligible(now,now,0,0,false,true,true))
    @Test fun futureTimestampDenied() = assertFalse(ReplyPolicy.eligible(now,now+120000,0,0,true,true,true))
}
