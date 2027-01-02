package com.masroof.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.masroof.app.category.Categorizer
import com.masroof.app.category.Category
import com.masroof.app.sms.SmsParser
import com.masroof.app.sms.TxType

data class Tx(
    val id: Long,
    val time: Long,
    val amount: Double,
    val type: TxType,
    val merchant: String?,
    val sender: String?,
    val body: String?,
    val source: String, // "sms" or "manual"
    val excluded: Boolean,
    val note: String?,
    val category: Category,
    val card: String?, // last four digits
)

class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "masroof.db", null, 3) {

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
                note TEXT,
                sms_hash TEXT,
                category TEXT,
                deleted INTEGER NOT NULL DEFAULT 0,
                card TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_time ON tx(time)")
        createV2Extras(db)
    }

    private fun createV2Extras(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX idx_tx_sms_hash ON tx(sms_hash)")
        db.execSQL("CREATE TABLE merchant_category (merchant_key TEXT PRIMARY KEY, category TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Add one step per version. Never drop the table: it holds the user's history.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE tx ADD COLUMN sms_hash TEXT")
            db.execSQL("ALTER TABLE tx ADD COLUMN category TEXT")
            db.execSQL("ALTER TABLE tx ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
            // In version 1 the key was the hash of the sender and text.
            db.execSQL("UPDATE tx SET sms_hash = sms_key")
            createV2Extras(db)
            db.rawQuery("SELECT id, merchant, body FROM tx", null).use { c ->
                while (c.moveToNext()) {
                    val cv = ContentValues().apply { put("category", Categorizer.guess(c.getString(1), c.getString(2)).name) }
                    db.update("tx", cv, "id = ?", arrayOf(c.getLong(0).toString()))
                }
            }
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE tx ADD COLUMN card TEXT")
            db.rawQuery("SELECT id, body FROM tx WHERE body IS NOT NULL", null).use { c ->
                while (c.moveToNext()) {
                    val card = SmsParser.cardDigits(c.getString(1)) ?: continue
                    db.update("tx", ContentValues().apply { put("card", card) }, "id = ?", arrayOf(c.getLong(0).toString()))
                }
            }
        }
    }

    /** Returns the new row id, or -1 if this SMS was already stored. */
    fun insert(
        smsHash: String?, time: Long, amount: Double, type: TxType, merchant: String?,
        sender: String?, body: String?, source: String, category: Category,
        note: String? = null, card: String? = null,
    ): Long {
        val cv = ContentValues().apply {
            put("sms_key", smsHash?.let { "$it:$time" })
            put("sms_hash", smsHash)
            put("time", time)
            put("amount", amount)
            put("type", type.name)
            put("merchant", merchant)
            put("sender", sender)
            put("body", body)
            put("source", source)
            put("excluded", 0)
            put("note", note)
            put("category", category.name)
            put("card", card)
        }
        return writableDatabase.insertWithOnConflict("tx", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    /** Times of all stored SMS with this sender and text, including ones the user deleted. */
    fun timesForHash(smsHash: String): List<Long> =
        readableDatabase.rawQuery("SELECT time FROM tx WHERE sms_hash = ?", arrayOf(smsHash))
            .use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

    fun setExcluded(id: Long, excluded: Boolean) {
        val cv = ContentValues().apply { put("excluded", if (excluded) 1 else 0) }
        writableDatabase.update("tx", cv, "id = ?", arrayOf(id.toString()))
    }

    fun setType(id: Long, type: TxType) {
        val cv = ContentValues().apply { put("type", type.name) }
        writableDatabase.update("tx", cv, "id = ?", arrayOf(id.toString()))
    }

    /**
     * Manual entries are removed. SMS entries leave a hidden row without their contents,
     * so the next inbox scan doesn't add the same message again.
     */
    fun delete(id: Long) {
        val args = arrayOf(id.toString())
        writableDatabase.delete("tx", "id = ? AND source != 'sms'", args)
        val cv = ContentValues().apply {
            put("deleted", 1)
            putNull("body")
            putNull("merchant")
            putNull("note")
        }
        writableDatabase.update("tx", cv, "id = ?", args)
    }

    /** Removes SMS entries from [from] on, including hidden deleted ones, so they can be read again. */
    fun clearSmsSince(from: Long) {
        writableDatabase.delete("tx", "source = 'sms' AND time >= ?", arrayOf(from.toString()))
    }

    fun setCategory(id: Long, category: Category) {
        val cv = ContentValues().apply { put("category", category.name) }
        writableDatabase.update("tx", cv, "id = ?", arrayOf(id.toString()))
    }

    /** Remembers [category] for this merchant and applies it to the merchant's existing entries. */
    fun setMerchantCategory(merchant: String, category: Category) {
        val key = Categorizer.merchantKey(merchant) ?: return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val rule = ContentValues().apply {
                put("merchant_key", key)
                put("category", category.name)
            }
            db.insertWithOnConflict("merchant_category", null, rule, SQLiteDatabase.CONFLICT_REPLACE)
            val ids = db.rawQuery("SELECT id, merchant FROM tx WHERE merchant IS NOT NULL", null).use { c ->
                buildList { while (c.moveToNext()) if (Categorizer.merchantKey(c.getString(1)) == key) add(c.getLong(0)) }
            }
            ids.forEach { setCategory(it, category) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** The user's remembered choice for this merchant, or a guess. */
    fun categoryFor(merchant: String?, body: String?): Category {
        val remembered = Categorizer.merchantKey(merchant)?.let { key ->
            readableDatabase.rawQuery("SELECT category FROM merchant_category WHERE merchant_key = ?", arrayOf(key))
                .use { if (it.moveToFirst()) Category.fromName(it.getString(0)) else null }
        }
        return remembered ?: Categorizer.guess(merchant, body)
    }

    /** Counted expenses in [from, to) per category. */
    fun sumByCategory(from: Long, to: Long): Map<Category, Double> =
        readableDatabase.rawQuery(
            "SELECT category, SUM(amount) FROM tx WHERE type = 'EXPENSE' AND excluded = 0 AND deleted = 0 " +
                "AND time >= ? AND time < ? GROUP BY category",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            val out = mutableMapOf<Category, Double>()
            while (c.moveToNext()) {
                val cat = Category.fromName(c.getString(0))
                out[cat] = (out[cat] ?: 0.0) + c.getDouble(1)
            }
            out
        }

    /** Sum of counted expenses in [from, to). */
    fun sumExpenses(from: Long, to: Long): Double =
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM tx WHERE type = 'EXPENSE' AND excluded = 0 AND deleted = 0 AND time >= ? AND time < ?",
            arrayOf(from.toString(), to.toString())
        ).use { if (it.moveToFirst()) it.getDouble(0) else 0.0 }

    fun list(from: Long, to: Long): List<Tx> =
        readableDatabase.rawQuery(
            "SELECT * FROM tx WHERE deleted = 0 AND time >= ? AND time < ? ORDER BY time DESC",
            arrayOf(from.toString(), to.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toTx()) } }

    /** Every card ever seen, oldest first, so each keeps its colour. */
    fun cards(): List<CardKey> =
        readableDatabase.rawQuery("SELECT sender, card FROM tx WHERE source = 'sms' AND deleted = 0 ORDER BY time", null)
            .use { c -> buildSet { while (c.moveToNext()) add(CardKey(c.getString(0).orEmpty().lowercase(), c.getString(1))) } }
            .toList()

    private fun Cursor.toTx(): Tx {
        fun str(col: String): String? = getColumnIndexOrThrow(col).let { if (isNull(it)) null else getString(it) }
        return Tx(
            id = getLong(getColumnIndexOrThrow("id")),
            time = getLong(getColumnIndexOrThrow("time")),
            amount = getDouble(getColumnIndexOrThrow("amount")),
            type = runCatching { TxType.valueOf(str("type") ?: "EXPENSE") }.getOrDefault(TxType.EXPENSE),
            merchant = str("merchant"),
            sender = str("sender"),
            body = str("body"),
            source = str("source") ?: "sms",
            excluded = getInt(getColumnIndexOrThrow("excluded")) == 1,
            note = str("note"),
            category = Category.fromName(str("category")),
            card = str("card"),
        )
    }

    companion object {
        @Volatile private var instance: Db? = null
        fun get(context: Context): Db =
            instance ?: synchronized(this) { instance ?: Db(context).also { instance = it } }
    }
}
