package com.sameerkhan.dotsandboxes

import com.sameerkhan.dotsandboxes.audio.GameFeedback
import com.sameerkhan.dotsandboxes.data.AppSettings
import com.sameerkhan.dotsandboxes.data.DefaultPlayers
import com.sameerkhan.dotsandboxes.data.GameStore
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.Edge
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Orientation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private class FakeStore : GameStore {
        var players = DefaultPlayers
        var settings = AppSettings(boardSize = 3, playerCount = 2)
        val games = mutableMapOf<String, String>()
        override fun loadPlayers() = players
        override fun savePlayers(players: List<PlayerProfile>) { this.players = players }
        override fun loadSettings() = settings
        override fun saveSettings(settings: AppSettings) { this.settings = settings }
        override fun loadGame(key: String) = games[key]
        override fun saveGame(key: String, value: String?) {
            if (value == null) games.remove(key) else games[key] = value
        }
    }

    private class RecordingFeedback : GameFeedback {
        override var soundEnabled = true
        override var vibrationEnabled = true
        val events = mutableListOf<String>()
        override fun lineDrawn(player: Int) { events += "line$player" }
        override fun boxCompleted() { events += "box" }
        override fun victory() { events += "victory" }
        override fun release() { events += "release" }
    }

    private lateinit var dispatcher: TestDispatcher
    private var t = 10_000L
    private val store = FakeStore()
    private val feedback = RecordingFeedback()

    private fun newVm() = GameViewModel(store, feedback) { t }
    private fun h(r: Int, c: Int) = Edge(Orientation.HORIZONTAL, r, c)
    private fun v(r: Int, c: Int) = Edge(Orientation.VERTICAL, r, c)

    /** Taps an edge after the double-tap guard has passed. */
    private fun GameViewModel.tap(edge: Edge, thinkMs: Long = 1_000) {
        t += thinkMs
        onEdgeTapped(edge)
    }

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ── Dots & Boxes ──

    @Test
    fun closingABoxScoresGivesAnotherTurnAndBooksTime() {
        val vm = newVm()
        vm.startNewGame()
        vm.tap(h(0, 0), 1_000) // P0
        vm.tap(h(1, 0), 2_000) // P1
        vm.tap(v(0, 0), 3_000) // P0
        vm.tap(v(0, 1), 4_000) // P1 closes box (0,0)
        assertEquals(1, vm.game.score(1))
        assertEquals(1, vm.game.currentPlayer) // extra turn
        assertEquals(listOf(4_000L, 6_000L, 0L, 0L), vm.playerTimesMs)
        assertEquals(4_000L, vm.lastTurnMs[1])
        assertEquals(listOf("line0", "line1", "line0", "box"), feedback.events)
    }

    @Test
    fun aSecondTapWithinTheGuardIsIgnored() {
        val vm = newVm()
        vm.startNewGame()
        vm.tap(h(0, 0))
        t += GameViewModel.TAP_DEBOUNCE_MS - 1
        vm.onEdgeTapped(h(0, 1))
        assertEquals(1, vm.game.history.size)
        t += 1
        vm.onEdgeTapped(h(0, 1))
        assertEquals(2, vm.game.history.size)
    }

    @Test
    fun takenLinesAndPausedGamesIgnoreTaps() {
        val vm = newVm()
        vm.startNewGame()
        vm.tap(h(0, 0))
        vm.tap(h(0, 0))
        assertEquals(1, vm.game.history.size)
        vm.pause()
        assertTrue(vm.isPaused)
        vm.tap(h(0, 1))
        assertEquals(1, vm.game.history.size)
        vm.resume()
        vm.tap(h(0, 1))
        assertEquals(2, vm.game.history.size)
    }

    @Test
    fun pauseStopsTheTurnTimer() {
        val vm = newVm()
        vm.startNewGame()
        t += 2_000
        vm.pause()
        t += 60_000
        assertEquals(2_000L, vm.currentTurnMs())
        vm.resume()
        t += 500
        assertEquals(2_500L, vm.currentTurnMs())
    }

    @Test
    fun finishingTheBoardShowsTheResultAfterTheAnimation() = runTest(dispatcher) {
        val vm = newVm()
        vm.startNewGame()
        GameEngine.allEdges(3).forEach { vm.tap(it) }
        assertTrue(vm.game.isOver)
        assertEquals(Screen.GAME, vm.screen)
        advanceTimeBy(GameViewModel.RESULT_DELAY_MS + 1)
        assertEquals(Screen.RESULT, vm.screen)
        assertEquals("victory", feedback.events.last())
        assertNull("a finished game is not kept as a save", store.games[GameViewModel.SAVE_DOTS])
    }

    @Test
    fun goingHomeBeforeTheResultCancelsIt() = runTest(dispatcher) {
        val vm = newVm()
        vm.startNewGame()
        GameEngine.allEdges(3).forEach { vm.tap(it) }
        vm.goHome()
        advanceTimeBy(GameViewModel.RESULT_DELAY_MS * 2)
        assertEquals(Screen.HOME, vm.screen)
    }

    @Test
    fun anUnfinishedGameSurvivesTheAppBeingClosed() {
        val vm = newVm()
        vm.startNewGame()
        vm.tap(h(0, 0), 1_500)
        vm.tap(h(1, 0), 2_500)
        t += 700
        vm.pause() // app goes to the background → saved
        val history = vm.game.history

        val reopened = newVm() // Android closed the app; a fresh ViewModel loads the save
        assertTrue(reopened.canContinue)
        assertEquals(history, reopened.game.history)
        assertEquals(listOf(1_500L, 2_500L, 0L, 0L), reopened.playerTimesMs)
        assertEquals(700L, reopened.currentTurnMs())
        reopened.continueGame()
        assertEquals(Screen.GAME, reopened.screen)
        t += 300
        assertEquals(1_000L, reopened.currentTurnMs())
    }

    @Test
    fun aDamagedSaveStartsCleanInsteadOfCrashing() {
        store.games[GameViewModel.SAVE_DOTS] = "D1;3;2;0;H.0.0,H.0.0"
        store.games[GameViewModel.SAVE_SOS] = "nonsense"
        store.games[GameViewModel.SAVE_TTT] = "T1;0;0;0;0;4,4"
        val vm = newVm()
        assertFalse(vm.canContinue)
        assertFalse(vm.sosCanContinue)
        assertFalse(vm.tttCanContinue)
        assertEquals(listOf(0, 0), vm.tttWins)
    }

    // ── Tic-Tac-Toe ──

    private fun GameViewModel.mark(cell: Int) {
        t += 1_000
        onCellTapped(cell)
    }

    @Test
    fun ticTacToeKeepsTheMatchScoreAndAlternatesTheOpener() = runTest(dispatcher) {
        val vm = newVm()
        vm.startTicTacToe()
        listOf(0, 3, 1, 4, 2).forEach { vm.mark(it) } // X wins the top row
        assertEquals(listOf(1, 0), vm.tttWins)
        advanceTimeBy(GameViewModel.RESULT_DELAY_MS + 201)
        assertEquals(Screen.TTT_RESULT, vm.screen)
        vm.tttPlayAgain()
        assertEquals(1, vm.ttt.currentPlayer) // O opens round 2
        listOf(0, 1, 2, 4, 3, 5, 7, 6, 8).forEach { vm.mark(it) } // full board, no line
        assertTrue(vm.ttt.isDraw)
        assertEquals(1, vm.tttDraws)

        val reopened = newVm()
        assertEquals(listOf(1, 0), reopened.tttWins)
        assertEquals(1, reopened.tttDraws)
        reopened.startTicTacToe() // a new match from home starts at 0–0
        assertEquals(listOf(0, 0), reopened.tttWins)
    }

    // ── SOS ──

    private fun GameViewModel.write(letter: Char, cell: Int) {
        selectSosLetter(letter)
        t += 1_000
        onSosCellTapped(cell)
    }

    @Test
    fun sosScoresGivesAnotherTurnAndIsSaved() {
        val vm = newVm()
        vm.startSos(size = 5, playerCount = 3)
        vm.write('S', 0) // P0
        vm.write('O', 1) // P1
        vm.write('S', 2) // P2 makes SOS
        assertEquals(1, vm.sos.score(2))
        assertEquals(2, vm.sos.currentPlayer)
        assertEquals(listOf("line0", "line1", "box"), feedback.events)
        vm.write('X', 3) // not a letter: picker keeps the last valid one ('S')
        assertEquals('S', vm.sos.cells[3])

        vm.goHome()
        val reopened = newVm()
        assertTrue(reopened.sosCanContinue)
        assertEquals(vm.sos, reopened.sos)
        assertEquals(vm.sosClock.totalsMs, reopened.sosClock.totalsMs)
    }
}
