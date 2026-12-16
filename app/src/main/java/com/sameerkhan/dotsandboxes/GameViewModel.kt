package com.sameerkhan.dotsandboxes

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerkhan.dotsandboxes.audio.FeedbackManager
import com.sameerkhan.dotsandboxes.data.AppSettings
import com.sameerkhan.dotsandboxes.data.GameType
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.data.PreferencesStore
import com.sameerkhan.dotsandboxes.game.Edge
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Move
import com.sameerkhan.dotsandboxes.game.MoveResult
import com.sameerkhan.dotsandboxes.game.Sos
import com.sameerkhan.dotsandboxes.game.TicTacToe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { HOME, GAME, RESULT, TTT, TTT_RESULT, SOS, SOS_RESULT }

/**
 * Single source of truth for the app. Lives across configuration changes, so the game
 * (and its timers) survive screen rotation untouched.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val store = PreferencesStore(application)
    private val feedback = FeedbackManager(application)

    var screen by mutableStateOf(Screen.HOME)
        private set

    /** All four seat profiles; a game uses the first `game.playerCount`. */
    var players by mutableStateOf(store.loadPlayers())
        private set
    var settings by mutableStateOf(store.loadSettings())
        private set
    var game by mutableStateOf(GameEngine.newGame(settings.boardSize, settings.playerCount))
        private set
    var isPaused by mutableStateOf(false)
        private set

    /** Increments on every newly played move; drives the board's draw-in animations. */
    var moveSerial by mutableIntStateOf(0)
        private set

    /** The move the board should animate. */
    var animatedMove by mutableStateOf<Move?>(null)
        private set

    /** Total thinking time per seat (ms) for the current game. */
    var playerTimesMs by mutableStateOf(List(GameEngine.MAX_PLAYERS) { 0L })
        private set

    /** How long each seat took for its most recent line (ms); -1 = has not played yet. */
    var lastTurnMs by mutableStateOf(List(GameEngine.MAX_PLAYERS) { -1L })
        private set

    // Turn clock: time already counted for this turn + when it last started running (null = stopped).
    private var turnAccumulatedMs = 0L
    private var turnRunningSince: Long? = null

    private var lastAcceptedTapAt = 0L
    private var resultJob: Job? = null

    /** True when a started, unfinished game can be continued from the home screen. */
    val canContinue: Boolean get() = game.history.isNotEmpty() && !game.isOver

    // ── Tic-Tac-Toe state ──
    var ttt by mutableStateOf(TicTacToe.newGame())
        private set

    /** Increments on every mark placed; drives the X / O draw-in animation. */
    var tttSerial by mutableIntStateOf(0)
        private set

    /** Match score across rounds: wins for Player 1 (X) and Player 2 (O), plus draws. */
    var tttWins by mutableStateOf(listOf(0, 0))
        private set
    var tttDraws by mutableIntStateOf(0)
        private set

    val tttCanContinue: Boolean get() = ttt.history.isNotEmpty() && !ttt.isOver

    // ── SOS state ──
    var sos by mutableStateOf(Sos.newGame(settings.sosSize, settings.playerCount))
        private set

    /** The letter the current player will write: 'S' or 'O'. */
    var sosLetter by mutableStateOf('S')
        private set

    /** Increments on every letter placed; drives the pop-in and SOS strike animations. */
    var sosSerial by mutableIntStateOf(0)
        private set

    /** SOS has its own turn timer, so a paused Dots & Boxes game keeps its times. */
    val sosClock = TurnClock(Sos.MAX_PLAYERS)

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

    // ── Game flow ──────────────────────────────────────────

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
        playerTimesMs = List(GameEngine.MAX_PLAYERS) { 0L }
        lastTurnMs = List(GameEngine.MAX_PLAYERS) { -1L }
        turnAccumulatedMs = 0L
        startClock()
        screen = Screen.GAME
    }

    /** Rematch with the same players: the next seat opens this time. */
    fun playAgain(size: Int = game.size) =
        startNewGame(size, game.playerCount, (game.startingPlayer + 1) % game.playerCount)

    fun continueGame() {
        if (!canContinue) return
        isPaused = false
        screen = Screen.GAME
        startClock()
    }

    fun onEdgeTapped(edge: Edge) {
        if (screen != Screen.GAME || isPaused || game.isOver) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAcceptedTapAt < TAP_DEBOUNCE_MS) return // guards against accidental double taps

        val result = GameEngine.play(game, edge) as? MoveResult.Applied ?: return
        lastAcceptedTapAt = now

        // Book this turn's time to the player who just drew, then restart the clock for the next turn.
        val mover = result.move.player
        val spent = currentTurnMs(now)
        playerTimesMs = playerTimesMs.toMutableList().also { it[mover] += spent }
        lastTurnMs = lastTurnMs.toMutableList().also { it[mover] = spent }
        turnAccumulatedMs = 0L
        turnRunningSince = if (result.state.isOver) null else now

        game = result.state
        animatedMove = result.move
        moveSerial++

        if (result.move.completedBoxes.isNotEmpty()) feedback.boxCompleted() else feedback.lineDrawn(mover)

        if (game.isOver) {
            resultJob = viewModelScope.launch {
                delay(RESULT_DELAY_MS) // let the last box animation land first
                screen = Screen.RESULT
                feedback.victory()
            }
        }
    }

    /** Time the current player has spent on this turn so far. */
    fun currentTurnMs(now: Long = SystemClock.elapsedRealtime()): Long =
        turnAccumulatedMs + (turnRunningSince?.let { now - it } ?: 0L)

    fun pause() {
        if (screen == Screen.GAME && !game.isOver) {
            isPaused = true
            stopClock()
        } else if (screen == Screen.TTT && !ttt.isOver) {
            isPaused = true
        } else if (screen == Screen.SOS && !sos.isOver) {
            isPaused = true
            sosClock.stop()
        }
    }

    fun resume() {
        if (!isPaused) return
        isPaused = false
        if (screen == Screen.GAME) startClock()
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
        val now = SystemClock.elapsedRealtime()
        if (now - lastAcceptedTapAt < TAP_DEBOUNCE_MS) return
        val mover = sos.currentPlayer
        val next = Sos.play(sos, cell, sosLetter) ?: return
        lastAcceptedTapAt = now
        sosClock.endTurn(mover, now, keepRunning = !next.isOver)
        sos = next
        sosSerial++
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
        screen = Screen.TTT
    }

    fun continueTicTacToe() {
        if (!tttCanContinue) return
        isPaused = false
        screen = Screen.TTT
    }

    fun onCellTapped(cell: Int) {
        if (screen != Screen.TTT || isPaused || ttt.isOver) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAcceptedTapAt < TAP_DEBOUNCE_MS) return
        val player = ttt.currentPlayer
        val next = TicTacToe.play(ttt, cell) ?: return
        lastAcceptedTapAt = now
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
        if (next.isOver) {
            resultJob = viewModelScope.launch {
                delay(RESULT_DELAY_MS + 200) // let the winning line glow first
                screen = Screen.TTT_RESULT
                if (next.winner != null) feedback.victory()
            }
        }
    }

    private fun cancelJobs() {
        resultJob?.cancel()
        resultJob = null
    }

    fun goHome() {
        cancelJobs()
        stopClock()
        sosClock.stop()
        isPaused = false
        screen = Screen.HOME
    }

    private fun startClock() {
        if (turnRunningSince == null && !game.isOver) turnRunningSince = SystemClock.elapsedRealtime()
    }

    private fun stopClock() {
        turnRunningSince?.let { turnAccumulatedMs += SystemClock.elapsedRealtime() - it }
        turnRunningSince = null
    }

    override fun onCleared() {
        feedback.release()
    }

    private companion object {
        const val TAP_DEBOUNCE_MS = 140L
        const val RESULT_DELAY_MS = 1100L
    }
}
