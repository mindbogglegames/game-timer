package com.mindbogglegames.gametimer

/**
 * One player's turn, counting up towards a target.
 *
 * Holds no clock and knows nothing about Android: every call that depends on time takes [now], in
 * milliseconds from a clock that never jumps (SystemClock.elapsedRealtime in the app).
 */
data class TurnTimer(
    val targetMs: Long = DEFAULT_TARGET_MS,
    val runningSince: Long? = null,
    /** Time already counted in this turn, before [runningSince]. */
    val bankedMs: Long = 0,
    val lastTapAt: Long? = null,
) {
    val isRunning get() = runningSince != null

    /** A turn has been stopped, so it can be resumed. */
    val isStopped get() = !isRunning && bankedMs > 0

    fun elapsedMs(now: Long): Long =
        bankedMs + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)

    fun isOver(now: Long): Boolean = elapsedMs(now) >= targetMs

    /** Time left until the buzz, or null when no buzz is due: not running, or already past it. */
    fun msUntilTarget(now: Long): Long? =
        (targetMs - elapsedMs(now)).takeIf { isRunning && it > 0 }

    /** Stops a running turn, or starts a new one from zero. Ignores an accidental double tap. */
    fun tap(now: Long): TurnTimer = when {
        lastTapAt != null && now - lastTapAt in 0 until DOUBLE_TAP_MS -> this
        isRunning -> copy(runningSince = null, bankedMs = elapsedMs(now), lastTapAt = now)
        else -> copy(runningSince = now, bankedMs = 0, lastTapAt = now)
    }

    /** Carries on with the stopped turn, for when it was stopped by mistake. */
    fun resume(now: Long): TurnTimer =
        if (isStopped) copy(runningSince = now, lastTapAt = now) else this

    companion object {
        const val DEFAULT_TARGET_MS = 120_000L
        const val DOUBLE_TAP_MS = 350L
    }
}

/** The targets to choose from, in seconds: fine steps for short turns, coarse for long ones. */
val TARGET_STEPS_SECONDS: List<Int> =
    (15..120 step 15) + (150..300 step 30) + (360..1800 step 60) + (2100..3600 step 300)

/** The next target up ([steps] = 1) or down (-1) from [currentMs], kept within the list. */
fun stepTarget(currentMs: Long, steps: Int): Long {
    val index = TARGET_STEPS_SECONDS.indexOfLast { it * 1000L <= currentMs }.coerceAtLeast(0)
    return TARGET_STEPS_SECONDS[(index + steps).coerceIn(TARGET_STEPS_SECONDS.indices)] * 1000L
}

/** 0:07, 12:34, 65:00. Whole seconds, rounded down. */
fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
