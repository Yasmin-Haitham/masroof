package com.masroof.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.masroof.app.sms.TxType

data class Tx(
    val id: Long,
    val smsKey: String?,
    val time: Long,
    val amount: Double,
    val type: TxType,
    val merchant: String?,
    val sender: String?,
    val body: String?,
    val source: String, // "sms" or "manual"
    val excluded: Boolean,
    val note: String?,
)

class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "masroof.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE tx (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sms_key TEXT UNIQUE,
                time INTEGER NOT NULL,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                merchant TEXT,
                sender TEXT,
                body TEXT,
                source TEXT NOT NULL,
                excluded INTEGER NOT NULL DEFAULT 0,
                note TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_time ON tx(time)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 only.
    }

    /** Returns the new row id, or -1 if this SMS was already stored. */
    fun insert(
        smsKey: String?, time: Long, amount: Double, type: TxType, merchant: String?,
        sender: String?, body: String?, source: String, note: String? = null,
    ): Long {
        val cv = ContentValues().apply {
            put("sms_key", smsKey)
            put("time", time)
            put("amount", amount)
            put("type", type.name)
            put("merchant", merchant)
            put("sender", sender)
            put("body", body)
            put("source", source)
            put("excluded", 0)
            put("note", note)
        }
        return writableDatabase.insertWithOnConflict("tx", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun exists(smsKey: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM tx WHERE sms_key = ? LIMIT 1", arrayOf(smsKey)).use { it.moveToFirst() }

    fun setExcluded(id: Long, excluded: Boolean) {
        val cv = ContentValues().apply { put("excluded", if (excluded) 1 else 0) }
        writableDatabase.update("tx", cv, "id = ?", arrayOf(id.toString()))
    }

    fun setType(id: Long, type: TxType) {
        val cv = ContentValues().apply { put("type", type.name) }
        writableDatabase.update("tx", cv, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("tx", "id = ?", arrayOf(id.toString()))
    }

    fun deleteAllSms() {
        writableDatabase.delete("tx", "source = 'sms'", null)
    }

    /** Sum of counted expenses in [from, to). */
    fun sumExpenses(from: Long, to: Long): Double =
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM tx WHERE type = 'EXPENSE' AND excluded = 0 AND time >= ? AND time < ?",
            arrayOf(from.toString(), to.toString())
        ).use { if (it.moveToFirst()) it.getDouble(0) else 0.0 }

    fun list(from: Long, to: Long): List<Tx> =
        readableDatabase.rawQuery(
            "SELECT * FROM tx WHERE time >= ? AND time < ? ORDER BY time DESC",
            arrayOf(from.toString(), to.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toTx()) } }

    private fun Cursor.toTx(): Tx {
        fun str(col: String): String? = getColumnIndexOrThrow(col).let { if (isNull(it)) null else getString(it) }
        return Tx(
            id = getLong(getColumnIndexOrThrow("id")),
            smsKey = str("sms_key"),
            time = getLong(getColumnIndexOrThrow("time")),
            amount = getDouble(getColumnIndexOrThrow("amount")),
            type = runCatching { TxType.valueOf(str("type") ?: "EXPENSE") }.getOrDefault(TxType.EXPENSE),
            merchant = str("merchant"),
            sender = str("sender"),
            body = str("body"),
            source = str("source") ?: "sms",
            excluded = getInt(getColumnIndexOrThrow("excluded")) == 1,
            note = str("note"),
        )
    }

    companion object {
        @Volatile private var instance: Db? = null
        fun get(context: Context): Db =
            instance ?: synchronized(this) { instance ?: Db(context).also { instance = it } }
    }
}
