package com.mindbogglegames.gametimer

import android.app.AlarmManager
import android.content.Intent
import android.os.Vibrator
import android.view.WindowManager
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = WATCH)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private val vibrator get() = shadowOf(app.activity.getSystemService(Vibrator::class.java))
    private val alarms get() = shadowOf(app.activity.getSystemService(AlarmManager::class.java))

    /** Moves both the test's coroutine clock and the watch's own clock. */
    private fun pass(seconds: Long) {
        repeat(seconds.toInt()) {
            ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
            app.mainClock.advanceTimeBy(1_000)
        }
        app.waitForIdle()
    }

    private fun tapScreen() = app.onRoot().performClick()

    @Test fun `screen stays on`() {
        val flags = app.activity.window.attributes.flags
        assertNotEquals(0, flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    @Test fun `tap starts, tap stops, resume carries on`() {
        app.onNodeWithText("Tap to start").assertIsDisplayed()
        tapScreen()
        pass(5)
        app.onNodeWithText("0:05").assertIsDisplayed()
        tapScreen()
        pass(5)
        app.onNodeWithText("0:05").assertIsDisplayed()
        app.onNodeWithText("Resume").performClick()
        pass(2)
        app.onNodeWithText("0:07").assertIsDisplayed()
    }

    @Test fun `ring fills as the turn runs`() {
        tapScreen()
        pass(90)
        // Three quarters of the way to the target: filled at 6 o'clock, not yet at 11 o'clock.
        assertTrue(ringIsFilledAt(degrees = 180))
        assertFalse(ringIsFilledAt(degrees = 330))
        pass(28)
        assertTrue(ringIsFilledAt(degrees = 330))
    }

    /** Whether the ring is green at an angle, clockwise from the top. */
    private fun ringIsFilledAt(degrees: Int): Boolean {
        val pixels = app.onRoot().captureToImage().toPixelMap()
        val centre = pixels.width / 2f
        val radius = centre - 16 // 4 dp of padding and half the 8 dp stroke, at 2 pixels per dp
        val angle = Math.toRadians(degrees - 90.0)
        return pixels[(centre + radius * cos(angle)).toInt(), (centre + radius * sin(angle)).toInt()]
            .green > 0.5f
    }

    @Test fun `buzzes at the target and shows time over`() {
        tapScreen()
        pass(118)
        assertNotEquals(6, vibrator.pattern?.size)
        pass(5)
        assertEquals(6, vibrator.pattern.size)
        app.onNodeWithText("0:03 over").assertIsDisplayed()
    }

    @Test fun `target can be changed`() {
        app.onNodeWithText("Target 2:00").performClick()
        app.onNodeWithContentDescription("Longer").performClick()
        app.onNodeWithText("2:30").assertIsDisplayed()
        app.onNodeWithText("Done").performClick()
        app.onNodeWithText("Target 2:30").assertIsDisplayed()
    }

    @Test fun `swiping the target screen away goes back to the timer`() {
        app.onNodeWithText("Target 2:00").performClick()
        app.onNodeWithText("Done").assertIsDisplayed()
        app.onRoot().performTouchInput { swipeRight() }
        app.onNodeWithText("Tap to start").assertIsDisplayed()
        app.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test fun `background alarm buzzes`() {
        BuzzReceiver().onReceive(app.activity, Intent())
        assertEquals(6, vibrator.pattern.size)
    }

    @Test fun `background buzz is set only while the app is not in front`() {
        tapScreen()
        pass(1)
        assertTrue(alarms.scheduledAlarms.isEmpty())
        app.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        assertEquals(1, alarms.scheduledAlarms.size)
        app.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test fun `turn survives the app being recreated`() {
        tapScreen()
        pass(3)
        app.activityRule.scenario.recreate()
        pass(1)
        app.onNodeWithText("0:04").assertIsDisplayed()
    }
}
