package ru.amen.telegram

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

data class UsageTotals(val calls:Long,val errors:Long,val measuredCalls:Long,val input:Long,val output:Long,
    val pricedCalls:Long,val onlineSuccess:Long,val estimatedUsd:Double,val avgMs:Double?,
    val rateTokens:Long,val rateMs:Long)
data class UsageRow(val time:Long,val provider:String,val model:String,val success:Boolean,val ms:Long,
    val input:Long?,val output:Long?,val usd:Double?)
data class ResourcePoint(val time:Long,val pssKb:Long,val cpu:Double?,val battery:Int?,val watts:Double?)
data class TokenCounts(val input:Long?,val output:Long?)
object UsageMath {
    fun tokens(usage:JSONObject?):TokenCounts{
        fun count(k:String):Long? = usage?.optLong(k,-1)?.takeIf{it>=0}
        return TokenCounts(count("prompt_tokens"),count("completion_tokens"))
    }
    fun estimate(input:Long?,output:Long?,inputRate:Double?,outputRate:Double?):Double?{
        if(input==null||output==null||input<0||output<0||inputRate==null||outputRate==null||
            !inputRate.isFinite()||!outputRate.isFinite()||inputRate<0||outputRate<0)return null
        return (input*inputRate/1_000_000.0+output*outputRate/1_000_000.0).takeIf{it.isFinite()}
    }
}
class MetricsDb private constructor(context:Context):SQLiteOpenHelper(context,"amen_metrics.db",null,1){
    override fun onCreate(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE usage(id INTEGER PRIMARY KEY,time INTEGER NOT NULL,provider TEXT NOT NULL,model TEXT NOT NULL,success INTEGER NOT NULL,ms INTEGER NOT NULL,input_tokens INTEGER,output_tokens INTEGER,usd REAL)")
        db.execSQL("CREATE INDEX usage_time ON usage(time)")
        db.execSQL("CREATE TABLE resources(time INTEGER PRIMARY KEY,pss_kb INTEGER NOT NULL,cpu REAL,battery INTEGER,watts REAL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){}
    fun record(provider:String,model:String,success:Boolean,ms:Long,tokens:TokenCounts=TokenCounts(null,null),usd:Double?=null){
        val now=System.currentTimeMillis()
        val row=ContentValues().apply{
            put("time",now);put("provider",provider);put("model",model);put("success",(if(success)1 else 0).toInt());put("ms",ms)
            put("input_tokens",tokens.input);put("output_tokens",tokens.output);put("usd",usd)
        }
        writableDatabase.insertOrThrow("usage",null,row)
        writableDatabase.delete("usage","time < ?",arrayOf((now-30L*86400000).toString()))
    }
    fun totals(since:Long):UsageTotals{
        val sql="""SELECT COUNT(*),COALESCE(SUM(CASE WHEN success=0 THEN 1 ELSE 0 END),0),
            COUNT(CASE WHEN success=1 AND input_tokens IS NOT NULL AND output_tokens IS NOT NULL THEN 1 END),
            COALESCE(SUM(input_tokens),0),COALESCE(SUM(output_tokens),0),COUNT(usd),
            COUNT(CASE WHEN success=1 AND provider!='Локальная модель' THEN 1 END),
            COALESCE(SUM(usd),0),AVG(CASE WHEN success=1 THEN ms END),
            COALESCE(SUM(CASE WHEN success=1 AND output_tokens IS NOT NULL AND ms>0 THEN output_tokens ELSE 0 END),0),
            COALESCE(SUM(CASE WHEN success=1 AND output_tokens IS NOT NULL AND ms>0 THEN ms ELSE 0 END),0)
            FROM usage WHERE time>=?"""
        return readableDatabase.rawQuery(sql,arrayOf(since.toString())).use{c->c.moveToFirst()
            UsageTotals(c.getLong(0),c.getLong(1),c.getLong(2),c.getLong(3),c.getLong(4),c.getLong(5),c.getLong(6),c.getDouble(7),if(c.isNull(8))null else c.getDouble(8),c.getLong(9),c.getLong(10))
        }
    }
    fun recent(since:Long):List<UsageRow> = readableDatabase.rawQuery(
        "SELECT time,provider,model,success,ms,input_tokens,output_tokens,usd FROM usage WHERE time>=? ORDER BY time DESC,id DESC LIMIT 50",arrayOf(since.toString())
    ).use{c->buildList{while(c.moveToNext())add(UsageRow(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3)==1,c.getLong(4),if(c.isNull(5))null else c.getLong(5),if(c.isNull(6))null else c.getLong(6),if(c.isNull(7))null else c.getDouble(7)))}}
    @Synchronized fun sample(v:ResourceSnapshot){
        val now=System.currentTimeMillis()
        val bucket=now/60000*60000
        val row=ContentValues().apply{put("time",bucket);put("pss_kb",v.pssKb);put("cpu",v.cpuAllCoresPercent);put("battery",v.batteryPercent);put("watts",v.dischargeW)}
        writableDatabase.insertWithOnConflict("resources",null,row,SQLiteDatabase.CONFLICT_IGNORE)
        writableDatabase.delete("resources","time < ?",arrayOf((now-86400000L).toString()))
    }
    fun history():List<ResourcePoint> = readableDatabase.rawQuery("SELECT time,pss_kb,cpu,battery,watts FROM resources WHERE time>=? ORDER BY time",arrayOf((System.currentTimeMillis()-86400000L).toString())).use{c->
        buildList{while(c.moveToNext())add(ResourcePoint(c.getLong(0),c.getLong(1),if(c.isNull(2))null else c.getDouble(2),if(c.isNull(3))null else c.getInt(3),if(c.isNull(4))null else c.getDouble(4)))}
    }
    fun clearUsage(){writableDatabase.delete("usage",null,null)}
    fun clearResources(){writableDatabase.delete("resources",null,null)}
    companion object{
        @Volatile private var instance:MetricsDb?=null
        fun get(context:Context):MetricsDb=instance?:synchronized(this){instance?:MetricsDb(context.applicationContext).also{instance=it}}
    }
}
