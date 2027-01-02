package com.masroof.app.lock

import android.app.Application
import android.app.KeyguardManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.masroof.app.MainActivity
import com.masroof.app.budget.Budget
import com.masroof.app.data.Repo
import com.masroof.app.widget.QuickAddActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xhdpi")
class AppLockTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = Repo.get(app)
    private val keyguard = shadowOf(app.getSystemService(KeyguardManager::class.java))

    @Before fun setUp() {
        repo.db.writableDatabase.delete("tx", null, null)
        repo.prefs.apply {
            periodStart = Budget.toMillis(LocalDate.now())
            periodEnd = Budget.toMillis(LocalDate.now().plusDays(10))
            periodBudget = 4000.0
            setupDone = true
            appLock = true
            name = ""
        }
        keyguard.setIsDeviceSecure(true)
        lockNow()
    }

    @After fun tearDown() { repo.prefs.appLock = false }

    private fun lockNow() {
        AppLock.onLeave()
        away(AppLock.GRACE_MS)
        AppLock.onReturn()
    }

    private fun away(ms: Long) = ShadowSystemClock.advanceBy(Duration.ofMillis(ms))

    private fun assertLocked() {
        compose.onNodeWithText("Masroof is locked").assertExists()
        compose.onAllNodes(hasText("EGP", substring = true)).assertCountEquals(0)
    }

    private fun assertOpen() {
        compose.onNodeWithText("Masroof is locked").assertDoesNotExist()
        compose.waitUntil(5000) { compose.onAllNodes(hasText("400", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun staysClosedUntilUnlockedAndLocksAgainAfterAWhile() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertLocked()
            AppLock.unlock()
            assertOpen()

            it.moveToState(Lifecycle.State.CREATED)
            away(AppLock.GRACE_MS - 1000)
            it.moveToState(Lifecycle.State.RESUMED)
            assertOpen()

            it.moveToState(Lifecycle.State.CREATED)
            away(AppLock.GRACE_MS)
            it.moveToState(Lifecycle.State.RESUMED)
            assertLocked()
        }
    }

    @Test fun opensNormallyWhenOffOrWithoutAScreenLock() {
        keyguard.setIsDeviceSecure(false)
        ActivityScenario.launch(MainActivity::class.java).use { assertOpen() }
        keyguard.setIsDeviceSecure(true)
        repo.prefs.appLock = false
        ActivityScenario.launch(MainActivity::class.java).use { assertOpen() }
    }

    @Test fun widgetKeypadWorksWhileLockedWithoutShowingWhatsLeft() {
        fun leftTexts() = compose.onAllNodes(hasText("left today", substring = true)).fetchSemanticsNodes().size
        ActivityScenario.launch<QuickAddActivity>(QuickAddActivity.intent(app, null)).use {
            compose.onNodeWithText("7").assertExists()
            Thread.sleep(300) // long enough for the amount to load if it were going to
            compose.waitForIdle()
            assertEquals(0, leftTexts())
        }
        AppLock.unlock()
        ActivityScenario.launch<QuickAddActivity>(QuickAddActivity.intent(app, null)).use {
            compose.waitUntil(5000) { leftTexts() > 0 }
        }
    }
}
