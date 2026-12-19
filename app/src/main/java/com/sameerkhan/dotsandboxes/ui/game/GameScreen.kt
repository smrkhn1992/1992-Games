package com.sameerkhan.dotsandboxes.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.GameState
import com.sameerkhan.dotsandboxes.game.TimeFormat
import com.sameerkhan.dotsandboxes.ui.components.ConfirmDialog
import com.sameerkhan.dotsandboxes.ui.components.GameBackdrop
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.GlassSheet
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.PrimaryButton
import com.sameerkhan.dotsandboxes.ui.components.RoundIconButton
import com.sameerkhan.dotsandboxes.ui.components.SecondaryButton
import com.sameerkhan.dotsandboxes.ui.components.SettingSwitchRow
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor
import kotlinx.coroutines.delay

@Composable
fun GameScreen(vm: GameViewModel) {
    val state = vm.game
    val players = vm.dotsPlayers.take(state.playerCount)

    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if (vm.game.isOver) {
            vm.goHome()
        } else {
            vm.pause() // stops the turn timer while the player decides
            confirmExit = true
        }
    }

    BackHandler(enabled = !confirmExit) { if (vm.isPaused) vm.resume() else vm.pause() }

    // Live turn timer: re-reads the clock a few times a second (it resets on every line).
    val turnMs by produceState(0L) {
        while (true) {
            value = vm.currentTurnMs()
            delay(200)
        }
    }

    val activeColor by animateColorAsState(
        playerColor(players[state.currentPlayer].colorIndex),
        tween(500),
        label = "activeColor",
    )

    Box(Modifier.fillMaxSize()) {
        GameBackdrop(activeColor)

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(16.dp),
        ) {
            val landscape = maxWidth > maxHeight
            if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(
                        Modifier
                            .width(240.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    ) {
                        GameHeader(state)
                        players.forEachIndexed { i, p ->
                            PlayerScoreCard(p, i, state, vm.lastTurnMs[i], Modifier.fillMaxWidth())
                        }
                        TurnIndicator(state, players, turnMs, Modifier.align(Alignment.CenterHorizontally))
                    }
                    BoardFrame(vm, activeColor, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                    ) {
                        GameControls(vm, requestExit)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    GameHeader(state)
                    Spacer(Modifier.height(12.dp))
                    ScoreGrid(players, state, vm.lastTurnMs)
                    Spacer(Modifier.height(12.dp))
                    TurnIndicator(state, players, turnMs, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(12.dp))
                    BoardFrame(vm, activeColor, Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
                    ) {
                        GameControls(vm, requestExit)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = vm.isPaused && !confirmExit,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 1.04f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.04f),
        ) {
            val s = vm.game
            PauseOverlay(vm, "${s.size}×${s.size} board · ${s.totalBoxes - s.boxes.size} boxes left · timer stopped at ${TimeFormat.clock(turnMs)}")
        }
    }

    if (confirmExit) {
        ConfirmDialog(
            title = "Exit game?",
            message = "Your game is kept — tap Continue on the home screen to carry on where you left off.",
            confirmText = "Exit",
            onConfirm = {
                confirmExit = false
                vm.goHome()
            },
            onDismiss = {
                confirmExit = false
                vm.resume()
            },
        )
    }
}

@Composable
private fun GameHeader(state: GameState) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "DOTS & BOXES",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
            color = Palette.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                "${state.size}×${state.size} · ${state.lines.size}/${state.totalLines} LINES",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.TextSecondary,
            )
        }
    }
}

/** Score cards in rows of two (2 players: one row, 3–4 players: two rows). */
@Composable
private fun ScoreGrid(players: List<PlayerProfile>, state: GameState, lastTurnMs: List<Long>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        players.withIndex().chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (i, p) -> PlayerScoreCard(p, i, state, lastTurnMs[i], Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun GameControls(vm: GameViewModel, onExit: () -> Unit, pauseEnabled: Boolean = !vm.game.isOver) {
    val sound = vm.settings.soundEnabled
    RoundIconButton(Icons.Filled.Pause, "Pause", vm::pause, enabled = pauseEnabled)
    RoundIconButton(
        if (sound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        if (sound) "Sound" else "Muted",
        { vm.setSoundEnabled(!sound) },
        tint = if (sound) Palette.TextPrimary else Palette.TextMuted,
    )
    RoundIconButton(Icons.AutoMirrored.Filled.ExitToApp, "Exit", onExit)
}

@Composable
private fun BoardFrame(vm: GameViewModel, activeColor: Color, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        GlassPanel(
            Modifier.size(side),
            cornerRadius = 28.dp,
            borderColor = activeColor.copy(alpha = 0.45f),
            fill = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.02f))),
            contentPadding = PaddingValues(4.dp),
        ) {
            DotsBoard(
                state = vm.game,
                players = vm.dotsPlayers,
                animatedMove = vm.animatedMove,
                moveSerial = vm.moveSerial,
                enabled = !vm.isPaused && !vm.game.isOver && !vm.dotsCpuTurn,
                onEdgeTap = vm::onEdgeTapped,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Compact card: avatar, name, lines drawn, the time this player took for their last line
 * (so slow players are easy to spot) and boxes (points). Glows for the player to move.
 */
@Composable
private fun PlayerScoreCard(profile: PlayerProfile, seat: Int, state: GameState, lastTurnMs: Long, modifier: Modifier = Modifier) {
    val color = playerColor(profile.colorIndex)
    val active = state.currentPlayer == seat && !state.isOver
    val emphasis by animateFloatAsState(if (active) 1f else 0f, tween(420), label = "emphasis")
    GlassPanel(
        modifier.graphicsLayer {
            val s = 0.97f + 0.03f * emphasis
            scaleX = s
            scaleY = s
            alpha = 0.72f + 0.28f * emphasis
        },
        cornerRadius = 18.dp,
        borderColor = lerp(Color.White.copy(alpha = 0.10f), color.copy(alpha = 0.95f), emphasis),
        fill = Brush.verticalGradient(
            listOf(color.copy(alpha = 0.06f + 0.22f * emphasis), Color.White.copy(alpha = 0.03f)),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(profile.initial, color, 36.dp, glow = emphasis)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val lines = state.linesDrawn(seat)
                Text(
                    "$lines ${if (lines == 1) "LINE" else "LINES"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) color else Palette.TextMuted,
                    maxLines = 1,
                )
                LastTurnTime(lastTurnMs)
            }
            Column(horizontalAlignment = Alignment.End) {
                AnimatedContent(
                    targetState = state.score(seat),
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                    },
                    label = "score",
                ) { value ->
                    Text("$value", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black)
                }
                Text("PTS", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
            }
        }
    }
}

/** "⏱ LAST 0:12" — turns gold when the last move took 15 s or more, red from 30 s. */
@Composable
internal fun LastTurnTime(ms: Long) {
    val tint = when {
        ms >= SLOW_TURN_MS -> SlowRed
        ms >= STEADY_TURN_MS -> Palette.Gold
        else -> Palette.TextSecondary
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Timer, contentDescription = "Last turn time", tint = tint, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            if (ms < 0) "LAST —" else "LAST ${TimeFormat.clock(ms)}",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}

private const val STEADY_TURN_MS = 15_000L
private const val SLOW_TURN_MS = 30_000L
private val SlowRed = Color(0xFFFF5470)

@Composable
private fun TurnIndicator(state: GameState, players: List<PlayerProfile>, turnMs: Long, modifier: Modifier = Modifier) {
    val bonus = state.lastMove?.completedBoxes?.isNotEmpty() == true && !state.isOver
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(
            targetState = Triple(state.currentPlayer, bonus, state.isOver),
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn(tween(260))) togetherWith
                    (slideOutVertically { -it / 2 } + fadeOut(tween(200))) using SizeTransform(clip = false)
            },
            label = "turn",
        ) { (player, isBonus, over) ->
            val profile = players[player]
            val color = if (over) Palette.Gold else playerColor(profile.colorIndex)
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f))
                    .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (over) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Palette.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Board complete!", style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
                } else {
                    PulsingDot(color)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (isBonus) "${profile.name} scored · again!" else "${profile.name}'s turn",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(10.dp))
                    TimerChip(turnMs, color)
                }
            }
        }
    }
}

@Composable
internal fun TimerChip(ms: Long, color: Color) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Timer, contentDescription = "Turn time", tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(TimeFormat.clock(ms), style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
    }
}

@Composable
internal fun PulsingDot(color: Color) {
    val pulse by rememberInfiniteTransition(label = "dot").animateFloat(
        initialValue = 0.6f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "dotPulse",
    )
    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(16.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                    alpha = 1.5f - pulse
                }
                .clip(CircleShape)
                .background(color.copy(alpha = 0.5f)),
        )
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
    }
}

@Composable
internal fun PauseOverlay(vm: GameViewModel, subtitle: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        GlassSheet(Modifier.systemBarsPadding().padding(24.dp)) {
            Icon(Icons.Filled.Pause, contentDescription = null, tint = Palette.ElectricBlue, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(6.dp))
            Text("PAUSED", style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 4.sp), color = Palette.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            SettingSwitchRow(Icons.Filled.MusicNote, "Sound effects", "Line, box and victory sounds", vm.settings.soundEnabled, vm::setSoundEnabled)
            SettingSwitchRow(Icons.Filled.Vibration, "Vibration", "Haptic feedback on every move", vm.settings.vibrationEnabled, vm::setVibrationEnabled)
            Spacer(Modifier.height(18.dp))
            PrimaryButton("Resume", vm::resume, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow)
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Home", vm::goHome, Modifier.fillMaxWidth(), icon = Icons.Filled.Home)
        }
    }
}
