package com.mindbogglegames.gametimer

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.MaterialTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Xiaomi Watch 2: 466 x 466 pixels, round. */
const val WATCH = "w233dp-h233dp-small-notlong-round-watch-xhdpi-keyshidden-nonav"

/** Draws each screen to app/build/screenshots, to look at without a watch. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = WATCH)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val running = TurnTimer(runningSince = 0)

    @Test fun ready() = shoot("1-ready") { Timer(TurnTimer(), 0) }
    @Test fun running() = shoot("2-running") { Timer(running, 83_000) }
    @Test fun over() = shoot("3-over") { Timer(running, 132_000) }
    @Test fun stopped() = shoot("4-stopped") { Timer(TurnTimer(bankedMs = 83_000), 0) }
    @Test fun target() = shoot("5-target") { TargetScreen(150_000, {}, {}) }
    @Test fun longest() = shoot("6-longest") {
        Timer(TurnTimer(targetMs = 3_600_000, runningSince = 0), 4_359_000)
    }

    @Composable
    private fun Timer(timer: TurnTimer, now: Long) = TimerScreen(timer, now, {}, {}, {})

    private fun shoot(name: String, screen: @Composable () -> Unit) {
        compose.setContent { MaterialTheme(colorScheme = Colors) { screen() } }
        val file = File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
