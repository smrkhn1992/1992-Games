package com.sameerkhan.dotsandboxes

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Per-game turn timer: total thinking time per seat, the time of each seat's last turn,
 * and a live clock for the current turn that stops while paused or in the background.
 *
 * [now] is a monotonic clock in milliseconds; tests pass a fake one.
 */
class TurnClock(
    private val seats: Int,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    /** Total thinking time per seat (ms). */
    var totalsMs by mutableStateOf(List(seats) { 0L })
        private set

    /** How long each seat took on its most recent turn (ms); -1 = has not played yet. */
    var lastTurnMs by mutableStateOf(List(seats) { -1L })
        private set

    private var accumulatedMs = 0L
    private var runningSince: Long? = null

    val isRunning: Boolean get() = runningSince != null

    fun reset() {
        totalsMs = List(seats) { 0L }
        lastTurnMs = List(seats) { -1L }
        accumulatedMs = 0L
        runningSince = null
    }

    fun start() {
        if (runningSince == null) runningSince = now()
    }

    fun stop() {
        runningSince?.let { accumulatedMs += now() - it }
        runningSince = null
    }

    /** Time spent on the current turn so far. */
    fun currentMs(): Long = accumulatedMs + (runningSince?.let { now() - it } ?: 0L)

    /** Books the current turn to [seat] and starts timing the next turn (unless the game ended). */
    fun endTurn(seat: Int, keepRunning: Boolean = true) {
        val spent = currentMs()
        totalsMs = totalsMs.toMutableList().also { it[seat] += spent }
        lastTurnMs = lastTurnMs.toMutableList().also { it[seat] = spent }
        accumulatedMs = 0L
        runningSince = if (keepRunning) now() else null
    }

    /** "C1;totals;lasts;currentTurn" — the clock is saved stopped. */
    fun encode(): String =
        "C1;${totalsMs.joinToString(",")};${lastTurnMs.joinToString(",")};${currentMs()}"

    /** Restores a saved clock (stopped). Returns false and resets if the text is unusable. */
    fun restore(text: String?): Boolean {
        val parsed = runCatching {
            val p = text!!.split(";")
            require(p.size == 4 && p[0] == "C1")
            val totals = p[1].split(",").map { it.toLong() }
            val lasts = p[2].split(",").map { it.toLong() }
            val current = p[3].toLong()
            require(totals.size == seats && lasts.size == seats && totals.all { it >= 0 } && current >= 0)
            Triple(totals, lasts, current)
        }.getOrNull()
        reset()
        parsed ?: return false
        totalsMs = parsed.first
        lastTurnMs = parsed.second
        accumulatedMs = parsed.third
        return true
    }
}
