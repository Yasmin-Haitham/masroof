package com.masroof.app.data

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.masroof.app.budget.Budget
import com.masroof.app.category.Category
import com.masroof.app.sms.TxType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepoTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private lateinit var repo: Repo

    private val hour = 3_600_000L
    private val body = "Your credit card **5678 was used for EGP 50.00 at BLUE CAFE."
    private val noon = Budget.toMillis(LocalDate.now()) + 12 * hour
    private val from = noon - 100 * 24 * hour
    private val to = noon + 100 * 24 * hour

    @Before fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.READ_SMS, Manifest.permission.POST_NOTIFICATIONS)
        FakeInbox.rows.clear()
        Robolectric.buildContentProvider(FakeInbox::class.java).create("sms")
        repo = Repo(app, Db(app))
        repo.prefs.apply {
            periodStart = Budget.toMillis(LocalDate.now().minusDays(5))
            periodEnd = Budget.toMillis(LocalDate.now().plusDays(5))
            periodBudget = 100_000.0
            setupDone = true
        }
    }

    @After fun tearDown() = repo.db.close()

    private fun live(sent: Long, received: Long = sent, text: String = body, notify: Boolean = false) =
        repo.processSms("CIB", text, sent, received, notify)

    private fun list() = repo.db.list(from, to)

    @Test fun deletedSmsStaysDeletedAfterRescan() {
        FakeInbox.add(body, noon)
        assertEquals(1, repo.importInbox(from))
        repo.db.delete(list().single().id)
        assertEquals(0, repo.importInbox(from))
        assertTrue(list().isEmpty())
        assertEquals(0.0, repo.db.sumExpenses(from, to), 0.0)
        assertTrue(repo.db.sumByCategory(from, to).isEmpty())
    }

    @Test fun rebuildBringsDeletedSmsBackButKeepsOlderHistory() {
        FakeInbox.add(body, noon)
        live(noon - 30 * 24 * hour)
        repo.importInbox(repo.prefs.periodStart)
        repo.db.delete(list().first().id)
        repo.db.clearSmsSince(repo.prefs.periodStart)
        assertEquals(1, list().size)
        assertEquals(1, repo.importInbox(repo.prefs.periodStart))
        assertEquals(2, list().size)
    }

    @Test fun identicalPurchasesAtDifferentTimesBothCount() {
        assertEquals(TxType.EXPENSE, live(noon))
        assertEquals(TxType.EXPENSE, live(noon + hour))
        FakeInbox.add(body, noon)
        FakeInbox.add(body, noon + hour)
        assertEquals(0, repo.importInbox(from))
        assertEquals(100.0, repo.db.sumExpenses(from, to), 0.001)
    }

    @Test fun lateDeliveryIsNotCountedAgainByTheScan() {
        live(sent = noon, received = noon + 3 * hour)
        FakeInbox.add(body, received = noon + 3 * hour, sent = noon)
        assertEquals(0, repo.importInbox(from))
        // Same again when the inbox has no sent time.
        FakeInbox.rows.clear()
        FakeInbox.add(body, received = noon + 3 * hour, sent = 0)
        assertEquals(0, repo.importInbox(from))
        assertEquals(1, list().size)
    }

    @Test fun merchantChoiceAppliesToOldAndNewEntries() {
        live(noon)
        assertEquals(Category.DINING, list().single().category)
        repo.db.setMerchantCategory("BLUE CAFE", Category.ENTERTAINMENT)
        live(noon + hour)
        assertEquals(listOf(Category.ENTERTAINMENT, Category.ENTERTAINMENT), list().map { it.category })
    }

    @Test fun categoryLimitWarnsOnceAtEachLevel() {
        repo.prefs.notifyEachTx = false
        repo.prefs.setCategoryLimit(Category.DINING, 120.0)
        val nm = shadowOf(app.getSystemService(NotificationManager::class.java))
        fun titles() = nm.allNotifications.map { it.extras.getString("android.title") }
        live(noon, notify = true)
        assertTrue(titles().isEmpty())
        live(noon + hour, notify = true)
        assertEquals(listOf("Close to your Dining & coffee limit"), titles())
        live(noon + 2 * hour, notify = true)
        assertEquals(listOf("Over your Dining & coffee limit"), titles())
        app.getSystemService(NotificationManager::class.java).cancelAll()
        live(noon + 3 * hour, notify = true)
        assertTrue(titles().isEmpty())
    }

    @Test fun manualEntriesAreCategorisedAndDeletable() {
        repo.addManual(85.0, "قهوة")
        repo.addManual(20.0, "قهوة", Category.OTHER)
        assertEquals(setOf(Category.DINING, Category.OTHER), list().map { it.category }.toSet())
        list().forEach { repo.db.delete(it.id) }
        assertTrue(list().isEmpty())
    }

    @Test fun upgradeFromVersion1KeepsEntries() {
        // Get a real version 1 key by storing the message once.
        live(noon)
        val hash = repo.db.readableDatabase.rawQuery("SELECT sms_hash FROM tx", null)
            .use { it.moveToFirst(); it.getString(0) }
        repo.db.close()
        app.deleteDatabase("masroof.db")
        SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath("masroof.db"), null).use { v1 ->
            v1.execSQL(
                "CREATE TABLE tx (id INTEGER PRIMARY KEY AUTOINCREMENT, sms_key TEXT UNIQUE, time INTEGER NOT NULL, " +
                    "amount REAL NOT NULL, type TEXT NOT NULL, merchant TEXT, sender TEXT, body TEXT, " +
                    "source TEXT NOT NULL, excluded INTEGER NOT NULL DEFAULT 0, note TEXT)"
            )
            v1.execSQL("CREATE INDEX idx_tx_time ON tx(time)")
            v1.insert("tx", null, ContentValues().apply {
                put("sms_key", hash); put("time", noon); put("amount", 50.0); put("type", "EXPENSE")
                put("merchant", "BLUE CAFE"); put("sender", "CIB"); put("body", body); put("source", "sms"); put("excluded", 1)
            })
            v1.version = 1
        }
        repo = Repo(app, Db(app))
        val tx = list().single()
        assertEquals(Category.DINING, tx.category)
        assertEquals("5678", tx.card)
        assertTrue(tx.excluded)
        assertNull(live(noon))
        assertEquals(TxType.EXPENSE, live(noon + hour))
    }

    @Test fun cardsKeepTheirOrderAndMatchThePeriodTotal() {
        live(noon)
        live(noon - hour, text = "Your credit card **1111 was used for EGP 20.00 at UBER.")
        repo.addManual(5.0, null)
        assertEquals(listOf(CardKey("cib", "1111"), CardKey("cib", "5678")), repo.db.cards())
        val cards = cardSpending(list())
        assertEquals(listOf(50.0, 20.0, 5.0), cards.map { it.spent })
        assertEquals(repo.db.sumExpenses(from, to), cards.sumOf { it.spent }, 0.0)
    }

    class FakeInbox : ContentProvider() {
        companion object {
            val rows = mutableListOf<Triple<String, Long, Long>>()
            fun add(body: String, received: Long, sent: Long = received) { rows += Triple(body, received, sent) }
        }
        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor =
            MatrixCursor(arrayOf("address", "body", "date", "date_sent")).apply {
                val since = args?.firstOrNull()?.toLong() ?: 0
                rows.filter { it.second >= since }.forEach { addRow(arrayOf<Any>("CIB", it.first, it.second, it.third)) }
            }
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
        override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
    }
}
