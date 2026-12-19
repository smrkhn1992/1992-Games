package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ComputerPlayerTest {

    private fun h(r: Int, c: Int) = Edge(Orientation.HORIZONTAL, r, c)
    private fun v(r: Int, c: Int) = Edge(Orientation.VERTICAL, r, c)

    private fun GameState.draw(vararg edges: Edge): GameState =
        edges.fold(this) { s, e -> (GameEngine.play(s, e) as MoveResult.Applied).state }

    private fun free(s: GameState) = GameEngine.allEdges(s.size).filter { GameEngine.isAvailable(s, it) }

    /** Lines that would leave a box with three sides (or close one). */
    private fun givesOrTakes(s: GameState, e: Edge) = GameEngine.adjacentBoxes(s.size, e).any { b ->
        b !in s.boxes && GameEngine.edgesOf(b).count { it in s.lines } >= 2
    }

    /** Plays a whole Dots & Boxes game between two levels; returns seat 0's margin. */
    private fun dotsMatch(size: Int, first: CpuLevel, second: CpuLevel, seed: Int): Int {
        val rnd = Random(seed)
        var s = GameEngine.newGame(size, 2, startingPlayer = seed % 2)
        while (!s.isOver) {
            val level = if (s.currentPlayer == 0) first else second
            val e = ComputerPlayer.dotsMove(s, level, rnd)!!
            s = (GameEngine.play(s, e) as MoveResult.Applied).state
        }
        return s.score(0) - s.score(1)
    }

    // ── Dots & Boxes ──

    @Test
    fun dotsTakesAnOfferedBox() {
        val s = GameEngine.newGame(3).draw(h(0, 0), h(1, 0), v(0, 0))
        val move = ComputerPlayer.dotsMove(s, CpuLevel.MEDIUM, Random(1))
        assertEquals(v(0, 1), move)
    }

    @Test
    fun hardNeverHandsOutABoxWhileASafeLineExists() {
        val rnd = Random(11)
        repeat(60) { game ->
            var s = GameEngine.newGame(GameEngine.SUPPORTED_SIZES[game % 4], 2)
            while (!s.isOver) {
                val safeExists = free(s).any { !givesOrTakes(s, it) }
                val takes = free(s).any { e ->
                    GameEngine.adjacentBoxes(s.size, e).any { b -> b !in s.boxes && GameEngine.edgesOf(b).count { it in s.lines } == 3 }
                }
                val e = ComputerPlayer.dotsMove(s, CpuLevel.HARD, rnd)!!
                if (safeExists && !takes) assertTrue("gave a box away in $s with $e", !givesOrTakes(s, e))
                // The other side plays randomly so all kinds of positions come up.
                s = (GameEngine.play(s, e) as MoveResult.Applied).state
                if (!s.isOver) s = (GameEngine.play(s, free(s).random(rnd)) as MoveResult.Applied).state
            }
        }
    }

    @Test
    fun hardUsesTheDoubleCrossToKeepControl() {
        // Whenever Hard declines a capture, it hands back exactly two boxes with one line.
        var doubleCrosses = 0
        for (seed in 0 until 80) {
            val rnd = Random(seed)
            var s = GameEngine.newGame(5, 2, startingPlayer = seed % 2)
            while (!s.isOver) {
                val level = if (s.currentPlayer == 0) CpuLevel.HARD else CpuLevel.MEDIUM
                val e = ComputerPlayer.dotsMove(s, level, rnd)!!
                val captures = free(s).filter { x ->
                    GameEngine.adjacentBoxes(s.size, x).any { b -> b !in s.boxes && GameEngine.edgesOf(b).count { it in s.lines } == 3 }
                }
                val r = GameEngine.play(s, e) as MoveResult.Applied
                if (level == CpuLevel.HARD && captures.isNotEmpty() && r.move.completedBoxes.isEmpty()) {
                    doubleCrosses++
                    val next = r.state
                    val doubles = free(next).filter { x ->
                        (GameEngine.play(next, x) as MoveResult.Applied).move.completedBoxes.size == 2
                    }
                    assertEquals("double-cross must leave one line that takes two boxes", 1, doubles.size)
                    assertEquals(1, free(next).count { x -> (GameEngine.play(next, x) as MoveResult.Applied).move.completedBoxes.isNotEmpty() })
                }
                s = r.state
            }
        }
        println("double-crosses by Hard in 80 games: $doubleCrosses")
        assertTrue("no double-cross happened in 80 games", doubleCrosses > 0)
    }

    @Test
    fun levelsAreOrderedByStrength() {
        val games = 40
        val mediumBeatsEasy = (0 until games).count { dotsMatch(4, CpuLevel.MEDIUM, CpuLevel.EASY, it) > 0 }
        val hardBeatsEasy = (0 until games).count { dotsMatch(4, CpuLevel.HARD, CpuLevel.EASY, it) > 0 }
        val hardVsMedium = (0 until games).sumOf { dotsMatch(5, CpuLevel.HARD, CpuLevel.MEDIUM, it) }
        val hardBeatsMedium = (0 until games).count { dotsMatch(5, CpuLevel.HARD, CpuLevel.MEDIUM, it) > 0 }
        println("Dots & Boxes over $games games: medium beat easy $mediumBeatsEasy, hard beat easy $hardBeatsEasy, hard beat medium $hardBeatsMedium (margin $hardVsMedium)")
        assertTrue("medium beat easy only $mediumBeatsEasy/$games", mediumBeatsEasy >= games * 3 / 4)
        assertTrue("hard beat easy only $hardBeatsEasy/$games", hardBeatsEasy >= games * 3 / 4)
        assertTrue("hard lost to medium overall ($hardVsMedium)", hardVsMedium > 0)
    }

    // ── Tic-Tac-Toe ──

    @Test
    fun ticTacToeMediumWinsAndBlocks() {
        // X: 0, 1 · O: 3, 4 → O (to move) wins at 5.
        var s = TicTacToe.newGame(0)
        listOf(0, 3, 1, 4).forEach { s = TicTacToe.play(s, it)!! }
        s = s.copy(currentPlayer = 1)
        assertEquals(5, ComputerPlayer.tttMove(s, CpuLevel.MEDIUM, Random(1)))
        // X: 0, 1 · O: 4 → O must block at 2.
        var b = TicTacToe.newGame(0)
        listOf(0, 4, 1).forEach { b = TicTacToe.play(b, it)!! }
        assertEquals(2, ComputerPlayer.tttMove(b, CpuLevel.MEDIUM, Random(1)))
    }

    @Test
    fun ticTacToeHardNeverLoses() {
        // Try every possible reply from the other player, with Hard opening and with Hard second.
        fun explore(s: TicTacToeState, hardSeat: Int, rnd: Random) {
            if (s.isOver) {
                assertNotEquals("Hard lost: ${s.history}", 1 - hardSeat, s.winner)
                return
            }
            if (s.currentPlayer == hardSeat) {
                explore(TicTacToe.play(s, ComputerPlayer.tttMove(s, CpuLevel.HARD, rnd)!!)!!, hardSeat, rnd)
            } else {
                (0 until 9).filter { s.cells[it] == null }.forEach { explore(TicTacToe.play(s, it)!!, hardSeat, rnd) }
            }
        }
        for (seed in 0 until 3) {
            explore(TicTacToe.newGame(0), hardSeat = 1, rnd = Random(seed))
            explore(TicTacToe.newGame(1), hardSeat = 1, rnd = Random(seed))
        }
    }

    // ── SOS ──

    @Test
    fun sosTakesTheBiggestScore() {
        // S _ S on the top row and S below the gap: an O in the gap makes 1; nothing makes more.
        val s = Sos.newGame(5, 2).let { Sos.play(it, 0, 'S')!! }.let { Sos.play(it, 2, 'S')!! }
        val move = ComputerPlayer.sosMove(s, CpuLevel.MEDIUM, Random(1))!!
        assertEquals(ComputerPlayer.SosChoice(1, 'O'), move)
    }

    @Test
    fun sosHardAvoidsSettingUpTheOpponent() {
        val rnd = Random(5)
        repeat(20) {
            var s = Sos.newGame(5, 2, startingPlayer = 1)
            while (!s.isOver) {
                if (s.currentPlayer == 1) {
                    val before = s
                    val m = ComputerPlayer.sosMove(s, CpuLevel.HARD, rnd)!!
                    s = Sos.play(s, m.cell, m.letter)!!
                    val scored = s.lastMove!!.lines.isNotEmpty()
                    val safeExisted = safeMoveExists(before)
                    if (!scored && safeExisted && !s.isOver) {
                        assertEquals("Hard set up an SOS at ${before.cells}", 0, bestReply(s))
                    }
                } else {
                    val empty = s.cells.indices.filter { s.cells[it] == null }
                    s = Sos.play(s, empty.random(rnd), if (rnd.nextBoolean()) 'S' else 'O')!!
                }
            }
        }
    }

    private fun bestReply(s: SosState): Int = s.cells.indices.filter { s.cells[it] == null }.maxOfOrNull { c ->
        listOf('S', 'O').maxOf { l -> Sos.findSos(s.cells.toMutableList().also { it[c] = l }, s.size, c).size }
    } ?: 0

    private fun safeMoveExists(s: SosState): Boolean = s.cells.indices.filter { s.cells[it] == null }.any { c ->
        listOf('S', 'O').any { l ->
            val next = Sos.play(s, c, l)!!
            next.isOver || bestReply(next) == 0
        }
    }

    @Test
    fun everyLevelOnlyPicksLegalMoves() {
        val rnd = Random(2)
        CpuLevel.entries.forEach { level ->
            var d = GameEngine.newGame(3, 2)
            while (!d.isOver) d = (GameEngine.play(d, ComputerPlayer.dotsMove(d, level, rnd)!!) as MoveResult.Applied).state
            var t = TicTacToe.newGame(0)
            while (!t.isOver) t = TicTacToe.play(t, ComputerPlayer.tttMove(t, level, rnd)!!)!!
            var s = Sos.newGame(5, 2)
            while (!s.isOver) s = ComputerPlayer.sosMove(s, level, rnd)!!.let { Sos.play(s, it.cell, it.letter)!! }
        }
    }
}
