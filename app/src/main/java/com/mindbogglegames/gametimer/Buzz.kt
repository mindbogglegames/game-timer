package com.mindbogglegames.gametimer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator

/** Three long pulses. Sent as an alarm, because other vibrations are dropped in the background. */
fun buzzTargetReached(context: Context) {
    val pattern = longArrayOf(0, 400, 150, 400, 150, 600)
    context.getSystemService(Vibrator::class.java).vibrate(
        VibrationEffect.createWaveform(pattern, -1),
        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
    )
}

/**
 * Buzzes when the target passes while the app is not in front. While it is in front, the app
 * times the buzz itself and this is cancelled, so there is only ever one buzz.
 */
class BackgroundBuzz(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val intent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, BuzzReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun schedule(timer: TurnTimer) {
        val now = SystemClock.elapsedRealtime()
        val wait = timer.msUntilTarget(now) ?: return
        alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, now + wait, intent)
    }

    fun cancel() = alarms.cancel(intent)
}

class BuzzReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = buzzTargetReached(context)
}
