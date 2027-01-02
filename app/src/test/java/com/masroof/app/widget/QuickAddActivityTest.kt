package com.masroof.app.widget

import android.app.Application
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.masroof.app.budget.Budget
import com.masroof.app.category.Category
import com.masroof.app.data.Repo
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // rounded keys only react to taps with real graphics
class QuickAddActivityTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = Repo.get(app)

    @Before fun setUp() {
        repo.db.writableDatabase.delete("tx", null, null) // the app keeps one database open across tests
        repo.prefs.apply {
            periodStart = Budget.toMillis(LocalDate.now())
            periodEnd = Budget.toMillis(LocalDate.now().plusDays(10))
            periodBudget = 4000.0
            setupDone = true
        }
    }

    private fun saved() = repo.db.list(0, Long.MAX_VALUE).map { it.amount to it.category }

    private fun swipeTo(fraction: Float) = compose.onNode(hasContentDescription("Swipe to add")).performTouchInput {
        swipe(centerLeft.copy(x = 50f), centerLeft.copy(x = width * fraction))
    }

    @Test fun calculatesAndSavesOnceAfterAFullSwipe() {
        ActivityScenario.launch<QuickAddActivity>(QuickAddActivity.intent(app, Category.DINING)).use {
            "85×2".forEach { compose.onNodeWithText("$it").performClick() }
            compose.onNodeWithText("= 170 EGP").assertExists()

            swipeTo(0.5f)
            compose.waitForIdle()
            assertEquals(emptyList<Any>(), saved())

            swipeTo(1f)
            compose.waitUntil(5000) { saved().isNotEmpty() }
            compose.waitUntil(5000) { compose.onAllNodes(hasText("230 EGP left today")).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(listOf(170.0 to Category.DINING), saved())
        }
    }
}
