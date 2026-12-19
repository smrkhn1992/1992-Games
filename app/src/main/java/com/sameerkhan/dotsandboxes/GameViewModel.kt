package com.sameerkhan.dotsandboxes

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sameerkhan.dotsandboxes.audio.FeedbackManager
import com.sameerkhan.dotsandboxes.audio.GameFeedback
import com.sameerkhan.dotsandboxes.data.AppSettings
import com.sameerkhan.dotsandboxes.data.GameStore
import com.sameerkhan.dotsandboxes.data.GameType
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.data.PreferencesStore
import com.sameerkhan.dotsandboxes.game.Edge
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Move
import com.sameerkhan.dotsandboxes.game.MoveResult
import com.sameerkhan.dotsandboxes.game.SavedGames
import com.sameerkhan.dotsandboxes.game.Sos
import com.sameerkhan.dotsandboxes.game.TicTacToe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { HOME, GAME, RESULT, TTT, TTT_RESULT, SOS, SOS_RESULT }

/**
 * Single source of truth for the app. Lives across configuration changes, so games and timers
 * survive rotation untouched. Unfinished games are also saved to [store] after every move and
 * when the app is paused, so they survive Android closing the app; they load back on start and
 * show up as "Continue" on the home screen.
 *
 * [now] is a monotonic clock in milliseconds (injected so tests can control time).
 */
class GameViewModel(
    private val store: GameStore,
    private val feedback: GameFeedback,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    var screen by mutableStateOf(Screen.HOME)
        private set

    /** All four seat profiles; a game uses the first `game.playerCount`. */
    var players by mutableStateOf(store.loadPlayers())
        private set
    var settings by mutableStateOf(store.loadSettings())
        private set
    var isPaused by mutableStateOf(false)
        private set

    private var lastAcceptedTapAt: Long? = null
    private var resultJob: Job? = null

    // ── Dots & Boxes state ──
    var game by mutableStateOf(
        SavedGames.decodeDots(store.loadGame(SAVE_DOTS)) ?: GameEngine.newGame(settings.boardSize, settings.playerCount),
    )
        private set

    /** Increments on every newly played move; drives the board's draw-in animations. */
    var moveSerial by mutableIntStateOf(0)
        private set

    /** The move the board should animate. */
    var animatedMove by mutableStateOf<Move?>(null)
        private set

    val dotsClock = TurnClock(GameEngine.MAX_PLAYERS, now).apply { restore(store.loadGame(SAVE_DOTS_CLOCK)) }

    /** Total thinking time per seat (ms) for the current Dots & Boxes game. */
    val playerTimesMs: List<Long> get() = dotsClock.totalsMs

    /** How long each seat took for its most recent line (ms); -1 = has not played yet. */
    val lastTurnMs: List<Long> get() = dotsClock.lastTurnMs

    /** Time the current player has spent on this turn so far. */
    fun currentTurnMs(): Long = dotsClock.currentMs()

    /** True when a started, unfinished game can be continued from the home screen. */
    val canContinue: Boolean get() = game.history.isNotEmpty() && !game.isOver

    // ── Tic-Tac-Toe state ──
    private val savedTtt = SavedGames.decodeTicTacToe(store.loadGame(SAVE_TTT))

    var ttt by mutableStateOf(savedTtt?.state ?: TicTacToe.newGame())
        private set

    /** Increments on every mark placed; drives the X / O draw-in animation. */
    var tttSerial by mutableIntStateOf(0)
        private set

    /** Match score across rounds: wins for Player 1 (X) and Player 2 (O), plus draws. */
    var tttWins by mutableStateOf(savedTtt?.wins ?: listOf(0, 0))
        private set
    var tttDraws by mutableIntStateOf(savedTtt?.draws ?: 0)
        private set

    val tttCanContinue: Boolean get() = ttt.history.isNotEmpty() && !ttt.isOver

    // ── SOS state ──
    var sos by mutableStateOf(
        SavedGames.decodeSos(store.loadGame(SAVE_SOS)) ?: Sos.newGame(settings.sosSize, settings.playerCount.coerceIn(Sos.MIN_PLAYERS, Sos.MAX_PLAYERS)),
    )
        private set

    /** The letter the current player will write: 'S' or 'O'. */
    var sosLetter by mutableStateOf('S')
        private set

    /** Increments on every letter placed; drives the pop-in and SOS strike animations. */
    var sosSerial by mutableIntStateOf(0)
        private set

    /** SOS has its own turn timer, so a paused Dots & Boxes game keeps its times. */
    val sosClock = TurnClock(Sos.MAX_PLAYERS, now).apply { restore(store.loadGame(SAVE_SOS_CLOCK)) }

    val sosCanContinue: Boolean get() = sos.history.isNotEmpty() && !sos.isOver

    init {
        feedback.soundEnabled = settings.soundEnabled
        feedback.vibrationEnabled = settings.vibrationEnabled
    }

    // ── Setup ──────────────────────────────────────────────

    fun selectBoardSize(size: Int) {
        if (size in GameEngine.SUPPORTED_SIZES) updateSettings(settings.copy(boardSize = size))
    }

    fun selectPlayerCount(count: Int) {
        if (count in GameEngine.MIN_PLAYERS..GameEngine.MAX_PLAYERS) updateSettings(settings.copy(playerCount = count))
    }

    fun selectGame(type: GameType) = updateSettings(settings.copy(game = type))

    fun selectSosSize(size: Int) {
        if (size in Sos.SIZES) updateSettings(settings.copy(sosSize = size))
    }

    fun updatePlayer(index: Int, profile: PlayerProfile) {
        if (index !in players.indices) return
        val takenByOthers = players.filterIndexed { i, _ -> i != index }.map { it.colorIndex }.toSet()
        val safe = profile.copy(
            name = PlayerProfile.sanitizeName(profile.name).trim().ifEmpty { players[index].name },
            initial = PlayerProfile.sanitizeInitial(profile.initial).ifEmpty { players[index].initial },
            colorIndex = if (profile.colorIndex in takenByOthers) players[index].colorIndex else profile.colorIndex,
        )
        players = players.toMutableList().also { it[index] = safe }
        store.savePlayers(players)
    }

    fun setSoundEnabled(enabled: Boolean) {
        feedback.soundEnabled = enabled
        updateSettings(settings.copy(soundEnabled = enabled))
    }

    fun setVibrationEnabled(enabled: Boolean) {
        feedback.vibrationEnabled = enabled
        updateSettings(settings.copy(vibrationEnabled = enabled))
    }

    private fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        store.saveSettings(newSettings)
    }

    /** Accepts a tap unless it comes within [TAP_DEBOUNCE_MS] of the last accepted one (double-tap guard). */
    private fun acceptTap(): Boolean {
        val t = now()
        val last = lastAcceptedTapAt
        if (last != null && t - last < TAP_DEBOUNCE_MS) return false
        lastAcceptedTapAt = t
        return true
    }

    // ── Dots & Boxes flow ──────────────────────────────────

    fun startNewGame(
        size: Int = settings.boardSize,
        playerCount: Int = settings.playerCount,
        startingPlayer: Int = 0,
    ) {
        cancelJobs()
        if (size != settings.boardSize) selectBoardSize(size)
        game = GameEngine.newGame(size, playerCount, startingPlayer.coerceIn(0, playerCount - 1))
        animatedMove = null
        isPaused = false
        dotsClock.reset()
        dotsClock.start()
        saveDots()
        screen = Screen.GAME
    }

    /** Rematch with the same players: the next seat opens this time. */
    fun playAgain(size: Int = game.size) =
        startNewGame(size, game.playerCount, (game.startingPlayer + 1) % game.playerCount)

    fun continueGame() {
        if (!canContinue) return
        isPaused = false
        screen = Screen.GAME
        dotsClock.start()
    }

    fun onEdgeTapped(edge: Edge) {
        if (screen != Screen.GAME || isPaused || game.isOver) return
        if (!GameEngine.isAvailable(game, edge)) return
        if (!acceptTap()) return
        val result = GameEngine.play(game, edge) as? MoveResult.Applied ?: return

        val mover = result.move.player
        dotsClock.endTurn(mover, keepRunning = !result.state.isOver)
        game = result.state
        animatedMove = result.move
        moveSerial++
        saveDots()

        if (result.move.completedBoxes.isNotEmpty()) feedback.boxCompleted() else feedback.lineDrawn(mover)

        if (game.isOver) {
            resultJob = viewModelScope.launch {
                delay(RESULT_DELAY_MS) // let the last box animation land first
                screen = Screen.RESULT
                feedback.victory()
            }
        }
    }

    // ── Pause / resume (shared) ────────────────────────────

    fun pause() {
        when {
            screen == Screen.GAME && !game.isOver -> {
                isPaused = true
                dotsClock.stop()
                saveDots()
            }
            screen == Screen.TTT && !ttt.isOver -> isPaused = true
            screen == Screen.SOS && !sos.isOver -> {
                isPaused = true
                sosClock.stop()
                saveSos()
            }
        }
    }

    fun resume() {
        if (!isPaused) return
        isPaused = false
        if (screen == Screen.GAME && !game.isOver) dotsClock.start()
        if (screen == Screen.SOS && !sos.isOver) sosClock.start()
    }

    // ── SOS flow ───────────────────────────────────────────

    fun startSos(
        size: Int = settings.sosSize,
        playerCount: Int = settings.playerCount,
        startingPlayer: Int = 0,
    ) {
        cancelJobs()
        if (size != settings.sosSize) selectSosSize(size)
        sos = Sos.newGame(size, playerCount, startingPlayer.coerceIn(0, playerCount - 1))
        sosLetter = 'S'
        sosClock.reset()
        sosClock.start()
        isPaused = false
        saveSos()
        screen = Screen.SOS
    }

    /** Rematch with the same players and grid: the next seat opens this time. */
    fun sosPlayAgain() = startSos(sos.size, sos.playerCount, (sos.startingPlayer + 1) % sos.playerCount)

    fun continueSos() {
        if (!sosCanContinue) return
        isPaused = false
        screen = Screen.SOS
        sosClock.start()
    }

    fun selectSosLetter(letter: Char) {
        if (letter == 'S' || letter == 'O') sosLetter = letter
    }

    fun onSosCellTapped(cell: Int) {
        if (screen != Screen.SOS || isPaused || sos.isOver) return
        if (cell !in 0 until sos.totalCells || sos.cells[cell] != null) return
        if (!acceptTap()) return
        val mover = sos.currentPlayer
        val next = Sos.play(sos, cell, sosLetter) ?: return
        sosClock.endTurn(mover, keepRunning = !next.isOver)
        sos = next
        sosSerial++
        saveSos()
        if (next.lastMove!!.lines.isNotEmpty()) feedback.boxCompleted() else feedback.lineDrawn(mover)
        if (next.isOver) {
            resultJob = viewModelScope.launch {
                delay(RESULT_DELAY_MS + 200) // let the last SOS strike land first
                screen = Screen.SOS_RESULT
                feedback.victory()
            }
        }
    }

    // ── Tic-Tac-Toe flow ───────────────────────────────────

    /** New match from the home screen: the score starts at 0–0. */
    fun startTicTacToe() {
        tttWins = listOf(0, 0)
        tttDraws = 0
        startTttRound(startingPlayer = 0)
    }

    /** Next round of the same match; the other player opens. */
    fun tttPlayAgain() = startTttRound(1 - ttt.startingPlayer)

    private fun startTttRound(startingPlayer: Int) {
        cancelJobs()
        ttt = TicTacToe.newGame(startingPlayer)
        isPaused = false
        saveTtt()
        screen = Screen.TTT
    }

    fun continueTicTacToe() {
        if (!tttCanContinue) return
        isPaused = false
        screen = Screen.TTT
    }

    fun onCellTapped(cell: Int) {
        if (screen != Screen.TTT || isPaused || ttt.isOver) return
        if (cell !in 0 until TicTacToe.CELLS || ttt.cells[cell] != null) return
        if (!acceptTap()) return
        val player = ttt.currentPlayer
        val next = TicTacToe.play(ttt, cell) ?: return
        ttt = next
        tttSerial++
        when {
            next.winner != null -> {
                tttWins = tttWins.toMutableList().also { it[next.winner!!] += 1 }
                feedback.boxCompleted()
            }
            next.isDraw -> tttDraws++
            else -> feedback.lineDrawn(player)
        }
        saveTtt()
        if (next.isOver) {
            resultJob = viewModelScope.launch {
                delay(RESULT_DELAY_MS + 200) // let the winning line glow first
                screen = Screen.TTT_RESULT
                if (next.winner != null) feedback.victory()
            }
        }
    }

    // ── Shared ─────────────────────────────────────────────

    private fun cancelJobs() {
        resultJob?.cancel()
        resultJob = null
    }

    fun goHome() {
        cancelJobs()
        dotsClock.stop()
        sosClock.stop()
        saveDots()
        saveSos()
        isPaused = false
        screen = Screen.HOME
    }

    // Saves keep only unfinished games; a finished or untouched game clears its slot.
    private fun saveDots() {
        val keep = game.history.isNotEmpty() && !game.isOver
        store.saveGame(SAVE_DOTS, if (keep) SavedGames.encodeDots(game) else null)
        store.saveGame(SAVE_DOTS_CLOCK, if (keep) dotsClock.encode() else null)
    }

    private fun saveSos() {
        val keep = sos.history.isNotEmpty() && !sos.isOver
        store.saveGame(SAVE_SOS, if (keep) SavedGames.encodeSos(sos) else null)
        store.saveGame(SAVE_SOS_CLOCK, if (keep) sosClock.encode() else null)
    }

    // The match score is kept even between rounds, so Tic-Tac-Toe always saves.
    private fun saveTtt() {
        store.saveGame(SAVE_TTT, SavedGames.encodeTicTacToe(SavedGames.TicTacToeMatch(ttt, tttWins, tttDraws)))
    }

    override fun onCleared() {
        feedback.release()
    }

    companion object {
        const val TAP_DEBOUNCE_MS = 140L
        const val RESULT_DELAY_MS = 1100L

        const val SAVE_DOTS = "dots"
        const val SAVE_DOTS_CLOCK = "dots_clock"
        const val SAVE_TTT = "ttt"
        const val SAVE_SOS = "sos"
        const val SAVE_SOS_CLOCK = "sos_clock"

        /** Builds the real ViewModel with on-device storage, sound and vibration. */
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { GameViewModel(PreferencesStore(application), FeedbackManager(application)) }
        }
    }
}
