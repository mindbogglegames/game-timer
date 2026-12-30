package com.mindbogglegames.gametimer

import android.content.Context
import android.provider.Settings
import androidx.core.content.edit

/** Saves the timer, so a turn survives the system closing the app in the background. */
class TimerStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("timer", Context.MODE_PRIVATE)

    fun load(): TurnTimer {
        val target = prefs.getLong(TARGET, TurnTimer.DEFAULT_TARGET_MS)
        // The clock restarts from zero when the watch does, so a turn from before that is void.
        if (prefs.getInt(BOOT, -1) != bootCount()) return TurnTimer(targetMs = target)
        return TurnTimer(
            targetMs = target,
            runningSince = prefs.getLong(SINCE, -1).takeIf { it >= 0 },
            bankedMs = prefs.getLong(BANKED, 0),
        )
    }

    fun save(timer: TurnTimer) = prefs.edit {
        putLong(TARGET, timer.targetMs)
        putLong(SINCE, timer.runningSince ?: -1)
        putLong(BANKED, timer.bankedMs)
        putInt(BOOT, bootCount())
    }

    private fun bootCount() =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private companion object {
        const val TARGET = "target"
        const val SINCE = "since"
        const val BANKED = "banked"
        const val BOOT = "boot"
    }
}
