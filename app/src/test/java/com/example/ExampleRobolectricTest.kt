package com.example

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.HabitEntity
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appName_isLife60() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("LIFE 60", context.getString(R.string.app_name))
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun mainActivity_showsOnboardingWelcomeAndAdvancesToFirstQuestion() {
        composeRule.waitUntilAtLeastOneExists(hasTestTag("welcome_start_btn"), timeoutMillis = 5_000)
        composeRule.onNodeWithTag("welcome_start_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.waitUntilAtLeastOneExists(hasTestTag("onboarding_name_input"), timeoutMillis = 5_000)
        composeRule.onNodeWithTag("onboarding_name_input").assertIsDisplayed()
    }

    @Test
    fun roomDatabase_persistsProfileAndHabits() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.userProfileDao().upsertProfile(
                UserProfileEntity(fullName = "सूरज", age = 17, onboardingCompleted = true)
            )
            db.habitDao().insertHabit(
                HabitEntity(name = "पानी पीना", emoji = "💧", category = "स्वास्थ्य")
            )

            val savedProfile = db.userProfileDao().getProfileOnce()
            val savedHabits = db.habitDao().getHabitsOnce()

            assertNotNull(savedProfile)
            assertEquals("सूरज", savedProfile?.fullName)
            assertEquals(1, savedHabits.size)
            assertEquals("💧", savedHabits.first().emoji)
        } finally {
            db.close()
        }
    }
}
