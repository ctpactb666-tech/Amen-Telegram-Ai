package ru.amen.telegram

/** Pure, testable decision logic. Times are epoch milliseconds. */
object ReplyPolicy {
    const val MAX_AGE = 5 * 60_000L
    const val MIN_INTERVAL = 120_000L
    const val OWNER_PAUSE = 10 * 60_000L
    fun eligible(now: Long, date: Long, lastReply: Long, lastOwner: Long,
                 allowed: Boolean, enabled: Boolean, running: Boolean, interval:Long=MIN_INTERVAL): Boolean =
        allowed && enabled && running &&
        date > 0 && date <= now + 60_000 && now - date <= MAX_AGE &&
        (lastReply == 0L || now - lastReply >= interval) &&
        (lastOwner == 0L || now - lastOwner >= OWNER_PAUSE)
}
