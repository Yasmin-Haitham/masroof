package com.masroof.app.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.masroof.app.MainActivity
import com.masroof.app.R
import com.masroof.app.budget.Budget
import com.masroof.app.category.Category
import com.masroof.app.data.Db
import com.masroof.app.data.Repo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BudgetWidgetTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private lateinit var repo: Repo

    @Before fun setUp() {
        repo = Repo(app, Db(app))
        share(repo)
        repo.prefs.apply {
            periodStart = Budget.toMillis(LocalDate.now())
            periodEnd = Budget.toMillis(LocalDate.now().plusDays(10))
            periodBudget = 4000.0
            setupDone = true
        }
    }

    @After fun tearDown() {
        share(null)
        repo.db.close()
    }

    /** Makes the widget use this test's data instead of a copy left over from another test. */
    private fun share(repo: Repo?) = Repo::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, repo)

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun rendered(layout: Int = R.layout.widget_budget): View = MasroofWidget.render(app, repo, layout).apply(app, FrameLayout(app))

    private fun waitForDrawing() =
        Thread.getAllStackTraces().keys.filter { it.name == MasroofWidget.DRAW_THREAD }.forEach { it.join() }

    @Test fun placedWidgetUpdatesWhenCashIsAdded() {
        val widgets = shadowOf(AppWidgetManager.getInstance(app))
        val id = widgets.createWidget(BudgetWidget::class.java, R.layout.widget_budget)
        waitForDrawing() // the first one would overlap with the changes below
        repo.addManual(100.0, null)
        val v = widgets.getViewFor(id)
        assertEquals("300 EGP", v.text(R.id.widget_amount))
        assertEquals("3,900 EGP\nuntil payday", v.text(R.id.widget_period))
        assertEquals("25% used", v.text(R.id.widget_used))
        repo.addManual(500.0, null)
        assertEquals("-200 EGP", widgets.getViewFor(id).text(R.id.widget_amount))
        assertEquals("Over", widgets.getViewFor(id).text(R.id.widget_used))
    }

    @Test fun buttonsOpenTheRightThing() {
        val v = rendered()
        fun tap(id: Int) = v.findViewById<View>(id).performClick().let { shadowOf(app).nextStartedActivity }
        mapOf(
            R.id.widget_groceries to Category.GROCERIES,
            R.id.widget_dining to Category.DINING,
            R.id.widget_transport to Category.TRANSPORT,
            R.id.widget_add to null,
        ).forEach { (id, category) ->
            val intent = tap(id)
            assertEquals(QuickAddActivity::class.java.name, intent.component?.className)
            assertEquals(category?.name, intent.getStringExtra("category"))
        }
        assertEquals(MainActivity::class.java.name, tap(android.R.id.background).component?.className)
    }

    @Test fun eachSizeShowsTodaysMoney() {
        repo.addManual(100.0, null)
        fun amounts() = listOf(R.layout.widget_quick_add, R.layout.widget_slim, R.layout.widget_ring).map { rendered(it).text(R.id.widget_amount) }
        assertEquals(listOf("300 left", "300 EGP", "300"), amounts())
        assertEquals("10 days to payday", rendered(R.layout.widget_ring).text(R.id.widget_days))
        repo.addManual(500.0, null)
        assertEquals(listOf("200 over", "-200 EGP", "200"), amounts())
        assertEquals("EGP over", rendered(R.layout.widget_ring).text(R.id.widget_unit))
    }

    @Test fun quickAddIsOneBigButton() {
        rendered(R.layout.widget_quick_add).performClick()
        assertEquals(QuickAddActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)
        repo.prefs.setupDone = false
        rendered(R.layout.widget_quick_add).performClick()
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)
    }

    @Test fun theEyeHidesEveryAmount() {
        fun tapEye() {
            rendered().findViewById<View>(R.id.widget_eye).performClick()
            shadowOf(Looper.getMainLooper()).idle() // delivers the tap to the widget
            waitForDrawing()
        }
        tapEye()
        listOf(R.layout.widget_budget, R.layout.widget_quick_add, R.layout.widget_slim, R.layout.widget_ring).forEach { layout ->
            val texts = ArrayList<View>().also { rendered(layout).findViewsWithText(it, "400", View.FIND_VIEWS_WITH_TEXT) } +
                ArrayList<View>().also { rendered(layout).findViewsWithText(it, "4,000", View.FIND_VIEWS_WITH_TEXT) }
            assertEquals(0, texts.size)
            assertEquals("••••", rendered(layout).text(R.id.widget_amount).take(4))
        }
        tapEye()
        assertEquals("400 EGP", rendered().text(R.id.widget_amount))
    }

    @Test fun beforeSetupItAsksForABudget() {
        repo.prefs.setupDone = false
        assertEquals(app.getString(R.string.widget_setup), rendered().text(R.id.widget_amount))
        assertEquals("", rendered().text(R.id.widget_period))
    }
}
