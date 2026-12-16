package com.sameerkhan.dotsandboxes

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Per-game turn timer: total thinking time per seat, the time of each seat's last turn,
 * and a live clock for the current turn that stops while paused or in the background.
 */
class TurnClock(private val seats: Int) {
    /** Total thinking time per seat (ms). */
    var totalsMs by mutableStateOf(List(seats) { 0L })
        private set

    /** How long each seat took on its most recent turn (ms); -1 = has not played yet. */
    var lastTurnMs by mutableStateOf(List(seats) { -1L })
        private set

    private var accumulatedMs = 0L
    private var runningSince: Long? = null

    fun reset() {
        totalsMs = List(seats) { 0L }
        lastTurnMs = List(seats) { -1L }
        accumulatedMs = 0L
        runningSince = null
    }

    fun start(now: Long = SystemClock.elapsedRealtime()) {
        if (runningSince == null) runningSince = now
    }

    fun stop(now: Long = SystemClock.elapsedRealtime()) {
        runningSince?.let { accumulatedMs += now - it }
        runningSince = null
    }

    /** Time spent on the current turn so far. */
    fun currentMs(now: Long = SystemClock.elapsedRealtime()): Long =
        accumulatedMs + (runningSince?.let { now - it } ?: 0L)

    /** Books the current turn to [seat] and starts timing the next turn (unless the game ended). */
    fun endTurn(seat: Int, now: Long = SystemClock.elapsedRealtime(), keepRunning: Boolean = true) {
        val spent = currentMs(now)
        totalsMs = totalsMs.toMutableList().also { it[seat] += spent }
        lastTurnMs = lastTurnMs.toMutableList().also { it[seat] = spent }
        accumulatedMs = 0L
        runningSince = if (keepRunning) now else null
    }
}
