package ru.amen.telegram

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues

object LicenseLedgerPolicy {
 fun target(request:String):String?=request.trim().takeIf{it.startsWith("AMEN-REQUEST-V1:")}?.removePrefix("AMEN-REQUEST-V1:")?.takeIf{it.matches(Regex("[a-f0-9]{64}"))}
 fun paymentHash(value:String):String?=value.trim().lowercase().takeIf{it.matches(Regex("[a-f0-9]{64}"))}
}
data class IssuedLicense(val target:String,val serial:String,val payment:String?,val created:Long)
class LicenseLedger(context:Context):SQLiteOpenHelper(context.applicationContext,"root_licenses.db",null,1){
 override fun onCreate(db:SQLiteDatabase){
  db.execSQL("CREATE TABLE issued(target TEXT PRIMARY KEY,serial TEXT NOT NULL UNIQUE,payment TEXT UNIQUE,created INTEGER NOT NULL)")
 }
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){error("Unsupported license database version")}
 fun find(target:String):IssuedLicense?=readableDatabase.query("issued",null,"target=?",arrayOf(target),null,null,null).use{c->
  if(c.moveToFirst())IssuedLicense(c.getString(0),c.getString(1),if(c.isNull(2))null else c.getString(2),c.getLong(3)) else null
 }
 fun count():Long=readableDatabase.rawQuery("SELECT COUNT(*) FROM issued",null).use{it.moveToFirst();it.getLong(0)}
 fun statistics(since:Long):LicenseStats=readableDatabase.rawQuery("SELECT COUNT(*), COALESCE(SUM(CASE WHEN payment IS NOT NULL THEN 1 ELSE 0 END),0) FROM issued WHERE created>=?",arrayOf(since.toString())).use{c->c.moveToFirst();val total=c.getLong(0);val paid=c.getLong(1);LicenseStats(paid,total-paid)}
 fun paidCount():Long=readableDatabase.rawQuery("SELECT COUNT(*) FROM issued WHERE payment IS NOT NULL",null).use{it.moveToFirst();it.getLong(0)}
 fun search(query:String,offset:Int=0):List<IssuedLicense>{
  val q=query.trim().removePrefix("AMEN-REQUEST-V1:").lowercase()
  require(q.isEmpty()||q.matches(Regex("[a-f0-9]{1,64}"))){"Ищи по HEX-хешу, серийному номеру или коду запроса"}
  val pattern="%"+q+"%"
  return readableDatabase.query("issued",null,if(q.isEmpty())null else "target LIKE ? OR serial LIKE ? OR payment LIKE ?",if(q.isEmpty())null else arrayOf(pattern,pattern,pattern),null,null,"created DESC, target ASC",offset.coerceAtLeast(0).toString()+",51").use{c->buildList{while(c.moveToNext())add(IssuedLicense(c.getString(0),c.getString(1),if(c.isNull(2))null else c.getString(2),c.getLong(3)))}}
 }
 fun recent(limit:Int=50):List<IssuedLicense> = readableDatabase.query("issued",null,null,null,null,null,"created DESC",limit.coerceIn(1,100).toString()).use{c->
  buildList{while(c.moveToNext())add(IssuedLicense(c.getString(0),c.getString(1),if(c.isNull(2))null else c.getString(2),c.getLong(3)))}
 }
 fun allForBackup():List<IssuedLicense> = readableDatabase.query("issued",null,null,null,null,null,"target ASC","50001").use{c->
  buildList{while(c.moveToNext())add(IssuedLicense(c.getString(0),c.getString(1),if(c.isNull(2))null else c.getString(2),c.getLong(3)))}
 }.also{require(it.size<=50000){"Резервная копия ограничена 50000 записей"}}
 fun merge(records:List<IssuedLicense>):Int{
  require(records.size<=50000)
  val db=writableDatabase
  db.beginTransaction()
  try{
   var added=0
   records.forEach{row->
    val existing=find(row.target)
    if(existing!=null)check(existing==row){"Конфликт записи: импорт полностью отменён"}
    else{add(row);added++}
   }
   db.setTransactionSuccessful()
   return added
  }finally{db.endTransaction()}
 }
 fun add(record:IssuedLicense){
  require(record.target.matches(Regex("[a-f0-9]{64}"))&&record.serial.matches(Regex("[a-f0-9]{32}")))
  require(record.payment==null||LicenseLedgerPolicy.paymentHash(record.payment)==record.payment)
  try{writableDatabase.insertOrThrow("issued",null,ContentValues().apply{
   put("target",record.target);put("serial",record.serial);if(record.payment==null)putNull("payment") else put("payment",record.payment);put("created",record.created)
  })}catch(e:android.database.sqlite.SQLiteConstraintException){error("Запрос или платёж уже зарегистрирован. Для повторной выдачи найди исходный запрос.")}
 }
}
