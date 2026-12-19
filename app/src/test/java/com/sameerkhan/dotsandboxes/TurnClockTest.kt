package com.sameerkhan.dotsandboxes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnClockTest {
    private var t = 1_000L
    private val clock = TurnClock(4) { t }

    @Test
    fun countsOnlyWhileRunning() {
        assertEquals(0L, clock.currentMs())
        clock.start()
        t += 500
        assertEquals(500L, clock.currentMs())
        clock.stop()
        t += 10_000 // paused: not counted
        assertEquals(500L, clock.currentMs())
        clock.start()
        t += 250
        assertEquals(750L, clock.currentMs())
    }

    @Test
    fun endTurnBooksTimeToTheSeatAndRestarts() {
        clock.start()
        t += 3_000
        clock.endTurn(seat = 1)
        assertEquals(listOf(0L, 3_000L, 0L, 0L), clock.totalsMs)
        assertEquals(listOf(-1L, 3_000L, -1L, -1L), clock.lastTurnMs)
        assertEquals(0L, clock.currentMs())
        assertTrue(clock.isRunning)
        t += 2_000
        clock.endTurn(seat = 1, keepRunning = false)
        assertEquals(5_000L, clock.totalsMs[1])
        assertEquals(2_000L, clock.lastTurnMs[1])
        assertFalse(clock.isRunning)
    }

    @Test
    fun startTwiceDoesNotResetTheTurn() {
        clock.start()
        t += 400
        clock.start()
        t += 100
        assertEquals(500L, clock.currentMs())
    }

    @Test
    fun encodeRestoreKeepsTotalsLastTurnsAndCurrentTurn() {
        clock.start()
        t += 1_200
        clock.endTurn(seat = 2)
        t += 700
        val text = clock.encode()

        val other = TurnClock(4) { t }
        assertTrue(other.restore(text))
        assertEquals(clock.totalsMs, other.totalsMs)
        assertEquals(clock.lastTurnMs, other.lastTurnMs)
        assertEquals(700L, other.currentMs())
        assertFalse(other.isRunning) // restored stopped; Continue starts it
    }

    @Test
    fun badSavesResetTheClock() {
        listOf(null, "", "C1;1,2;3,4;0", "C1;a,b,c,d;0,0,0,0;0", "C1;-5,0,0,0;0,0,0,0;0").forEach {
            assertFalse("restore $it", clock.restore(it))
            assertEquals(listOf(0L, 0L, 0L, 0L), clock.totalsMs)
        }
    }
}
