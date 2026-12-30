package com.mindbogglegames.gametimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnTimerTest {
    private val idle = TurnTimer(targetMs = 60_000)

    @Test fun `counts up from the tap that started it`() {
        val running = idle.tap(1_000)
        assertTrue(running.isRunning)
        assertEquals(0, running.elapsedMs(1_000))
        assertEquals(5_000, running.elapsedMs(6_000))
    }

    @Test fun `second tap stops and holds the time`() {
        val stopped = idle.tap(1_000).tap(6_000)
        assertFalse(stopped.isRunning)
        assertEquals(5_000, stopped.elapsedMs(99_000))
    }

    @Test fun `tap after a stop starts a new turn from zero`() {
        val next = idle.tap(1_000).tap(6_000).tap(20_000)
        assertTrue(next.isRunning)
        assertEquals(2_000, next.elapsedMs(22_000))
    }

    @Test fun `resume carries on with the stopped turn`() {
        val resumed = idle.tap(1_000).tap(6_000).resume(20_000)
        assertEquals(7_000, resumed.elapsedMs(22_000))
    }

    @Test fun `resume does nothing before the first turn or while running`() {
        assertEquals(idle, idle.resume(5_000))
        val running = idle.tap(1_000)
        assertEquals(running, running.resume(5_000))
    }

    @Test fun `accidental double tap does not stop the turn`() {
        val running = idle.tap(1_000)
        assertEquals(running, running.tap(1_100))
        assertFalse(running.tap(1_000 + TurnTimer.DOUBLE_TAP_MS).isRunning)
    }

    @Test fun `keeps counting past the target`() {
        val running = idle.tap(0)
        assertFalse(running.isOver(59_999))
        assertTrue(running.isOver(60_000))
        assertEquals(75_000, running.elapsedMs(75_000))
    }

    @Test fun `buzz is due once, at the target, and only while running`() {
        assertNull(idle.msUntilTarget(0))
        val running = idle.tap(0)
        assertEquals(20_000L, running.msUntilTarget(40_000))
        assertNull(running.msUntilTarget(60_000))
        assertNull(running.tap(40_000).msUntilTarget(41_000))
    }

    @Test fun `resumed turn buzzes after the time that was left`() {
        val resumed = idle.tap(0).tap(40_000).resume(100_000)
        assertEquals(20_000L, resumed.msUntilTarget(100_000))
    }

    @Test fun `target steps up and down and stops at the ends`() {
        assertEquals(150_000L, stepTarget(120_000, 1))
        assertEquals(105_000L, stepTarget(120_000, -1))
        assertEquals(15_000L, stepTarget(15_000, -1))
        assertEquals(3_600_000L, stepTarget(3_600_000, 1))
    }

    @Test fun `every target can be reached in both directions`() {
        val all = TARGET_STEPS_SECONDS.map { it * 1000L }
        assertEquals(all.drop(1), all.dropLast(1).map { stepTarget(it, 1) })
        assertEquals(all.dropLast(1), all.drop(1).map { stepTarget(it, -1) })
    }

    @Test fun `formats time`() {
        assertEquals("0:00", formatTime(999))
        assertEquals("0:07", formatTime(7_000))
        assertEquals("12:34", formatTime(754_000))
        assertEquals("65:00", formatTime(3_900_000))
    }
}
