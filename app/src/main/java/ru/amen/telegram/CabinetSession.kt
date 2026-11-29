package ru.amen.telegram

/** In-memory UI authorization. Never stores the device PIN or an unlock token. */
class CabinetSession {
 companion object { const val DURATION_MS=300000L }
 @Volatile private var until=0L
 fun unlock(now:Long){require(now>=0&&now<=Long.MAX_VALUE-DURATION_MS);until=now+DURATION_MS}
 fun lock(){until=0L}
 fun allowed(now:Long,deviceLocked:Boolean,secure:Boolean)=secure&&!deviceLocked&&now>=0&&until>now&&until-now<=DURATION_MS
}
