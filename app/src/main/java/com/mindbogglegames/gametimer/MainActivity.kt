package com.mindbogglegames.gametimer

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var store: TimerStore
    private lateinit var backgroundBuzz: BackgroundBuzz
    private var timer by mutableStateOf(TurnTimer())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TimerStore(this)
        backgroundBuzz = BackgroundBuzz(this)
        timer = store.load()

        // The game lasts as long as the app is open, so the screen stays on for all of it.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            LaunchedEffect(timer) {
                repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    val wait = timer.msUntilTarget(SystemClock.elapsedRealtime())
                    if (wait != null) {
                        delay(wait)
                        buzzTargetReached(this@MainActivity)
                    }
                }
            }
            GameTimerApp(timer, onChange = ::update)
        }
    }

    override fun onResume() {
        super.onResume()
        backgroundBuzz.cancel()
    }

    override fun onPause() {
        backgroundBuzz.schedule(timer)
        super.onPause()
    }

    private fun update(changed: TurnTimer) {
        timer = changed
        store.save(changed)
    }
}
