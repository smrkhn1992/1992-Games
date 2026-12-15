package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private fun h(r: Int, c: Int) = Edge(Orientation.HORIZONTAL, r, c)
    private fun v(r: Int, c: Int) = Edge(Orientation.VERTICAL, r, c)

    private fun GameState.play(edge: Edge): GameState {
        val result = GameEngine.play(this, edge)
        assertTrue("Expected $edge to be accepted", result is MoveResult.Applied)
        return (result as MoveResult.Applied).state
    }

    @Test
    fun newGameIsEmptyForEverySizeAndPlayerCount() {
        for (n in GameEngine.SUPPORTED_SIZES) for (p in 2..4) {
            val s = GameEngine.newGame(n, p)
            val edges = GameEngine.allEdges(n)
            assertEquals(2 * n * (n + 1), edges.size)
            assertEquals(edges.size, edges.toSet().size)
            assertTrue(edges.all { GameEngine.isInBounds(n, it) })
            assertEquals(p, s.playerCount)
            assertEquals(0, s.lines.size)
            assertTrue(s.players.all { s.score(it) == 0 && s.linesDrawn(it) == 0 })
            assertFalse(s.isOver)
            assertTrue(s.winners.isEmpty())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun fivePlayersAreRejected() {
        GameEngine.newGame(4, 5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun startingPlayerMustBeSeated() {
        GameEngine.newGame(4, 3, startingPlayer = 3)
    }

    @Test
    fun turnsRotateThroughAllFourPlayers() {
        var s = GameEngine.newGame(4, 4)
        val order = mutableListOf(s.currentPlayer)
        listOf(h(0, 0), h(0, 2), h(4, 0), h(4, 2), v(1, 4)).forEach {
            s = s.play(it)
            order += s.currentPlayer
        }
        assertEquals(listOf(0, 1, 2, 3, 0, 1), order)
    }

    @Test
    fun threePlayersWrapAround() {
        var s = GameEngine.newGame(5, 3, startingPlayer = 2)
        s = s.play(h(0, 0))
        assertEquals(0, s.currentPlayer)
        s = s.play(h(0, 3))
        assertEquals(1, s.currentPlayer)
    }

    @Test
    fun linesAreCountedPerPlayer() {
        var s = GameEngine.newGame(4, 4)
        listOf(h(0, 0), h(0, 2), h(4, 0), h(4, 2), v(1, 4)).forEach { s = s.play(it) }
        assertEquals(2, s.linesDrawn(0))
        assertEquals(1, s.linesDrawn(1))
        assertEquals(1, s.linesDrawn(2))
        assertEquals(1, s.linesDrawn(3))
    }

    @Test
    fun closingABoxScoresAndGrantsAnotherTurn() {
        var s = GameEngine.newGame(3, 4)
        s = s.play(h(0, 0)) // P1 → P2
        s = s.play(v(0, 0)) // P2 → P3
        s = s.play(h(1, 0)) // P3 → P4
        assertEquals(3, s.currentPlayer)
        s = s.play(v(0, 1)) // P4 closes box (0,0)
        assertEquals(1, s.score(3))
        assertEquals(3, s.boxes[Box(0, 0)])
        assertEquals("Scorer keeps the turn", 3, s.currentPlayer)
    }

    @Test
    fun oneLineCanCloseTwoBoxes() {
        var s = GameEngine.newGame(3, 2)
        listOf(h(0, 0), h(1, 0), v(0, 0), h(0, 1), h(1, 1), v(0, 2)).forEach { s = s.play(it) }
        assertEquals(0, s.score(0) + s.score(1))
        assertEquals(0, s.currentPlayer)
        s = s.play(v(0, 1))
        assertEquals(2, s.score(0))
        assertEquals(2, s.lastMove!!.completedBoxes.size)
        assertEquals(0, s.currentPlayer)
    }

    @Test
    fun duplicateLinesAreRejected() {
        val s = GameEngine.newGame(4, 4).play(h(2, 1))
        assertSame(MoveResult.Rejected, GameEngine.play(s, h(2, 1)))
        assertFalse(GameEngine.isAvailable(s, h(2, 1)))
    }

    @Test
    fun outOfBoundsLinesAreRejected() {
        val s = GameEngine.newGame(3, 4)
        listOf(h(4, 0), h(0, 3), h(-1, 0), v(3, 0), v(0, 4), v(0, -1)).forEach {
            assertSame("$it should be rejected", MoveResult.Rejected, GameEngine.play(s, it))
        }
    }

    @Test
    fun randomFullGamesKeepEveryInvariant() {
        val rnd = Random(2024)
        for (n in GameEngine.SUPPORTED_SIZES) for (p in 2..4) {
            repeat(20) { game ->
                var s = GameEngine.newGame(n, p, startingPlayer = game % p)
                val snapshots = mutableListOf(s)
                while (!s.isOver) {
                    val available = GameEngine.allEdges(n).filter { GameEngine.isAvailable(s, it) }
                    assertTrue(available.isNotEmpty())
                    val mover = s.currentPlayer
                    s = s.play(available.random(rnd))
                    val move = s.lastMove!!
                    assertEquals(mover, move.player)
                    // Extra-turn rule, with seat-order rotation otherwise.
                    val expectedNext = if (move.completedBoxes.isEmpty()) (mover + 1) % p else mover
                    assertEquals(expectedNext, s.currentPlayer)
                    // Boxes are owned exactly when all four sides are drawn.
                    for (r in 0 until n) for (c in 0 until n) {
                        val box = Box(r, c)
                        assertEquals(GameEngine.edgesOf(box).all { it in s.lines }, box in s.boxes)
                    }
                    assertEquals(s.boxes.size, s.players.sumOf { s.score(it) })
                    assertEquals(s.lines.size, s.players.sumOf { s.linesDrawn(it) })
                    snapshots += s
                }
                assertEquals(s.totalLines, s.lines.size)
                assertEquals(n * n, s.players.sumOf { s.score(it) })
                assertTrue(s.winners.isNotEmpty())
                val best = s.players.maxOf { s.score(it) }
                assertTrue(s.winners.all { s.score(it) == best && s.rank(it) == 1 })
                assertEquals(s.players.toSet(), s.ranking.toSet())
                assertSame(MoveResult.Rejected, GameEngine.play(s, h(0, 0)))
                for (i in snapshots.size - 2 downTo 0) {
                    s = GameEngine.undo(s)
                    assertEquals(snapshots[i], s)
                }
            }
        }
    }

    @Test
    fun winnersTiesAndRanking() {
        val tie = GameState(
            size = 2,
            playerCount = 4,
            boxes = mapOf(Box(0, 0) to 0, Box(0, 1) to 2, Box(1, 0) to 0, Box(1, 1) to 2),
        )
        assertEquals(listOf(0, 2), tie.winners)
        assertTrue(tie.isDraw)
        assertEquals(listOf(0, 2, 1, 3), tie.ranking)
        assertEquals(1, tie.rank(2))
        assertEquals(3, tie.rank(1))
        assertEquals(3, tie.rank(3))

        val solo = tie.copy(boxes = tie.boxes + (Box(1, 1) to 3) + (Box(0, 1) to 0))
        assertEquals(listOf(0), solo.winners)
        assertFalse(solo.isDraw)
        assertEquals(0, solo.ranking.first())
    }

    @Test
    fun timeFormatting() {
        assertEquals("0:00", TimeFormat.clock(0))
        assertEquals("0:07", TimeFormat.clock(7_900))
        assertEquals("1:05", TimeFormat.clock(65_000))
        assertEquals("1:00:01", TimeFormat.clock(3_601_000))
        assertEquals("0:00", TimeFormat.clock(-5))
    }
}
