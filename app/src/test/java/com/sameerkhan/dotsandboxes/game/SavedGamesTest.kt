package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class SavedGamesTest {

    @Test
    fun dotsRoundTripsAtEveryPointOfRandomGames() {
        val rnd = Random(7)
        repeat(60) {
            val size = GameEngine.SUPPORTED_SIZES.random(rnd)
            val players = rnd.nextInt(GameEngine.MIN_PLAYERS, GameEngine.MAX_PLAYERS + 1)
            var s = GameEngine.newGame(size, players, rnd.nextInt(players))
            while (!s.isOver) {
                assertEquals(s, SavedGames.decodeDots(SavedGames.encodeDots(s)))
                val edge = GameEngine.allEdges(size).filter { GameEngine.isAvailable(s, it) }.random(rnd)
                s = (GameEngine.play(s, edge) as MoveResult.Applied).state
            }
            assertEquals(s, SavedGames.decodeDots(SavedGames.encodeDots(s)))
        }
    }

    @Test
    fun ticTacToeRoundTripsWithMatchScore() {
        var s = TicTacToe.newGame(1)
        for (c in listOf(4, 0, 8)) s = TicTacToe.play(s, c)!!
        val match = SavedGames.TicTacToeMatch(s, listOf(3, 2), 1)
        assertEquals(match, SavedGames.decodeTicTacToe(SavedGames.encodeTicTacToe(match)))
        val fresh = SavedGames.TicTacToeMatch(TicTacToe.newGame(), listOf(0, 0), 0)
        assertEquals(fresh, SavedGames.decodeTicTacToe(SavedGames.encodeTicTacToe(fresh)))
    }

    @Test
    fun sosRoundTripsAtEveryPointOfRandomGames() {
        val rnd = Random(11)
        repeat(40) {
            val size = Sos.SIZES.random(rnd)
            val players = rnd.nextInt(Sos.MIN_PLAYERS, Sos.MAX_PLAYERS + 1)
            var s = Sos.newGame(size, players, rnd.nextInt(players))
            while (!s.isOver) {
                assertEquals(s, SavedGames.decodeSos(SavedGames.encodeSos(s)))
                val cell = s.cells.indices.filter { s.cells[it] == null }.random(rnd)
                s = Sos.play(s, cell, if (rnd.nextBoolean()) 'S' else 'O')!!
            }
            assertEquals(s, SavedGames.decodeSos(SavedGames.encodeSos(s)))
        }
    }

    @Test
    fun damagedOrIllegalSavesAreRejected() {
        val bad = listOf(
            null, "", "garbage", "D1;4;2;0", "D2;4;2;0;", "D1;4;9;0;", "D1;4;2;0;H.0.0,H.0.0",
            "D1;4;2;0;X.0.0", "D1;4;2;0;H.9.9",
        )
        bad.forEach { assertNull("dots: $it", SavedGames.decodeDots(it)) }
        listOf(null, "T1;0;0;0;0;4,4", "T1;5;0;0;0;", "T1;0;-1;0;0;", "T1;0;0;0;0;9").forEach {
            assertNull("ttt: $it", SavedGames.decodeTicTacToe(it))
        }
        listOf(null, "S1;6;2;0;0S,0O", "S1;9;2;0;", "S1;6;2;0;0X", "S1;6;2;0;99S").forEach {
            assertNull("sos: $it", SavedGames.decodeSos(it))
        }
    }
}
