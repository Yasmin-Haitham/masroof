package com.masroof.app.ui

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.masroof.app.MainActivity
import com.masroof.app.budget.Budget
import com.masroof.app.data.Repo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GreetingTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun greetingFollowsTheClock() {
        fun at(hour: Int) = greeting(LocalTime.of(hour, 0))
        assertEquals(listOf("Good evening", "Good morning", "Good afternoon", "Good evening"), listOf(4, 5, 12, 17).map(::at))
    }

    @Test fun someoneAlreadySetUpIsAskedOnceForAName() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.POST_NOTIFICATIONS)
        Repo.get(app).prefs.apply {
            name = null
            periodStart = Budget.toMillis(LocalDate.now())
            periodEnd = Budget.toMillis(LocalDate.now().plusDays(10))
            periodBudget = 1000.0
            setupDone = true
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNode(hasSetTextAction()).performTextInput("Sara ")
            compose.onNodeWithText("Save").performClick()
            compose.onNode(hasText(", Sara 👋", substring = true)).assertExists()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("What's your name?").assertDoesNotExist()
            compose.onNode(hasText(", Sara 👋", substring = true)).assertExists()
        }
    }
}
