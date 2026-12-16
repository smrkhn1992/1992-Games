package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SosTest {

    private fun SosState.put(cell: Int, letter: Char): SosState =
        Sos.play(this, cell, letter).also { assertNotNull("move $letter at $cell rejected", it) }!!

    @Test
    fun newGameIsEmpty() {
        val s = Sos.newGame(6, 3)
        assertEquals(36, s.cells.size)
        assertTrue(s.cells.all { it == null })
        assertEquals(0, s.currentPlayer)
        assertTrue(!s.isOver)
    }

    @Test
    fun noScorePassesTheTurn() {
        val s = Sos.newGame(5, 3).put(0, 'S').put(1, 'S').put(2, 'O')
        assertEquals(0, s.currentPlayer) // three plays → back to seat 0
        assertEquals(0, s.lines.size)
    }

    @Test
    fun completingSosScoresAndPlaysAgain() {
        // Seat 0: S at 0, seat 1: O at 1, seat 0: S at 2 → SOS across for seat 0.
        val s = Sos.newGame(5, 2).put(0, 'S').put(1, 'O').put(2, 'S')
        assertEquals(1, s.score(0))
        assertEquals(0, s.score(1))
        assertEquals(listOf(SosLine(0, 2, 0)), s.lines)
        assertEquals(0, s.currentPlayer) // extra turn
    }

    @Test
    fun oInTheMiddleCanScoreSeveralAtOnce() {
        // S's around the centre (row 2, col 2 of a 5×5) on a row, a column and both diagonals.
        var s = Sos.newGame(5, 2)
        for (c in listOf(11, 13, 7, 17, 6, 18, 8, 16)) s = s.put(c, 'S')
        val seat = s.currentPlayer
        s = s.put(12, 'O')
        assertEquals(4, s.lastMove!!.lines.size)
        assertEquals(4, s.score(seat))
        assertEquals(seat, s.currentPlayer)
    }

    @Test
    fun sScoresInAnyDirectionIncludingDiagonals() {
        // O at 6, S at 12 → placing S at 0 makes a diagonal S(0)-O(6)-S(12).
        val s = Sos.newGame(5, 2).put(6, 'O').put(12, 'S').put(0, 'S')
        assertEquals(listOf(0 to 12), s.lastMove!!.lines.map { it.from to it.to })
        // Anti-diagonal: S(4)-O(8)-S(12) on a fresh board.
        val t = Sos.newGame(5, 2).put(8, 'O').put(12, 'S').put(4, 'S')
        assertEquals(listOf(4 to 12), t.lastMove!!.lines.map { it.from to it.to })
        // Vertical, built from the bottom S: S(2)-O(7)-S(12).
        val u = Sos.newGame(5, 2).put(2, 'S').put(7, 'O').put(12, 'S')
        assertEquals(listOf(2 to 12), u.lastMove!!.lines.map { it.from to it.to })
    }

    @Test
    fun linesDoNotWrapAroundTheEdge() {
        // Cells 3, 4 end row 0 and 5 starts row 1 — not a line.
        val s = Sos.newGame(5, 2).put(3, 'S').put(4, 'O').put(5, 'S')
        assertEquals(0, s.lines.size)
    }

    @Test
    fun invalidMovesAreRejected() {
        val s = Sos.newGame(5, 2).put(0, 'S')
        assertNull(Sos.play(s, 0, 'O'))   // taken
        assertNull(Sos.play(s, -1, 'S'))  // off the board
        assertNull(Sos.play(s, 25, 'S'))
        assertNull(Sos.play(s, 1, 'X'))   // not S or O
        assertNotNull(Sos.play(s, 1, 'o')) // lower case is fine
    }

    @Test
    fun randomGamesStayConsistent() {
        val rnd = Random(1992)
        repeat(400) {
            val size = Sos.SIZES.random(rnd)
            val players = rnd.nextInt(Sos.MIN_PLAYERS, Sos.MAX_PLAYERS + 1)
            var s = Sos.newGame(size, players, rnd.nextInt(players))
            while (!s.isOver) {
                val empty = s.cells.indices.filter { s.cells[it] == null }
                val mover = s.currentPlayer
                val next = Sos.play(s, empty.random(rnd), if (rnd.nextBoolean()) 'S' else 'O')!!
                val scored = next.lastMove!!.lines.isNotEmpty()
                if (!next.isOver) {
                    assertEquals(if (scored) mover else (mover + 1) % players, next.currentPlayer)
                }
                // Every recorded line really spells S-O-S.
                next.lastMove!!.lines.forEach { line ->
                    val mid = (line.from + line.to) / 2
                    assertEquals('S', next.cells[line.from])
                    assertEquals('O', next.cells[mid])
                    assertEquals('S', next.cells[line.to])
                }
                s = next
            }
            assertEquals(size * size, s.filled)
            assertEquals(s.lines.size, (0 until players).sumOf { s.score(it) })
            assertEquals(size * size, (0 until players).sumOf { s.lettersPlaced(it) })
            assertTrue(s.winners.isNotEmpty())
            assertEquals(s.lines.distinct().size, s.lines.size)
            assertNull(Sos.play(s, 0, 'S'))
        }
    }
}
