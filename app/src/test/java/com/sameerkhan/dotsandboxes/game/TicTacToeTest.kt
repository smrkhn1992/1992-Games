package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TicTacToeTest {

    private fun playAll(vararg cells: Int, start: TicTacToeState = TicTacToe.newGame()): TicTacToeState =
        cells.fold(start) { s, c -> TicTacToe.play(s, c) ?: error("cell $c rejected") }

    @Test
    fun newGameIsEmptyAndXStarts() {
        val s = TicTacToe.newGame()
        assertTrue(s.cells.all { it == null })
        assertEquals(0, s.currentPlayer)
        assertFalse(s.isOver)
        assertNull(s.winner)
        assertEquals("X", TicTacToe.mark(0))
        assertEquals("O", TicTacToe.mark(1))
    }

    @Test
    fun turnsAlternate() {
        val s = playAll(4, 0, 8)
        assertEquals(listOf(0, 1, 0), listOf(s.cells[4], s.cells[0], s.cells[8]))
        assertEquals(1, s.currentPlayer)
        assertEquals(2, s.marks(0))
        assertEquals(1, s.marks(1))
    }

    @Test
    fun takenCellsAndGameOverAreRejected() {
        val s = playAll(4)
        assertNull(TicTacToe.play(s, 4))
        assertNull(TicTacToe.play(s, 9))
        assertNull(TicTacToe.play(s, -1))
        val won = playAll(0, 3, 1, 4, 2) // X: top row
        assertNull(TicTacToe.play(won, 8))
    }

    @Test
    fun everyWinningLineIsDetected() {
        for (line in TicTacToe.WIN_LINES) {
            // X plays the line, O plays two cells off the line.
            val others = (0 until 9).filter { it !in line }
            val s = playAll(line[0], others[0], line[1], others[1], line[2])
            assertEquals(0, s.winner)
            assertEquals(line, s.winLine)
            assertTrue(s.isOver)
            assertFalse(s.isDraw)
        }
    }

    @Test
    fun oCanWinWhenOStarts() {
        val s = playAll(2, 0, 4, 1, 6, start = TicTacToe.newGame(startingPlayer = 1)) // O: 2-4-6 diagonal
        assertEquals(1, s.winner)
        assertEquals(listOf(2, 4, 6), s.winLine)
    }

    @Test
    fun fullBoardWithoutLineIsADraw() {
        // X O X / X O O / O X X
        val s = playAll(0, 1, 2, 4, 3, 5, 7, 6, 8)
        assertTrue(s.isDraw)
        assertNull(s.winner)
        assertTrue(s.isOver)
    }

    @Test
    fun randomGamesEndCorrectly() {
        val rnd = Random(1992)
        repeat(2000) {
            var s = TicTacToe.newGame(rnd.nextInt(2))
            while (!s.isOver) {
                val free = (0 until 9).filter { s.cells[it] == null }
                val mover = s.currentPlayer
                s = TicTacToe.play(s, free[rnd.nextInt(free.size)])!!
                if (!s.isOver) assertEquals(1 - mover, s.currentPlayer)
            }
            assertTrue(s.winner != null || s.cells.all { it != null })
            val diff = s.marks(s.startingPlayer) - s.marks(1 - s.startingPlayer)
            assertTrue("starter has the same or one more mark", diff == 0 || diff == 1)
        }
    }
}
