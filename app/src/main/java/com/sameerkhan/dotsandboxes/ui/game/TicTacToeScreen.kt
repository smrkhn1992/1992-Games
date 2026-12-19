package com.sameerkhan.dotsandboxes.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.TicTacToe
import com.sameerkhan.dotsandboxes.game.TicTacToeState
import com.sameerkhan.dotsandboxes.ui.components.ConfirmDialog
import com.sameerkhan.dotsandboxes.ui.components.GameBackdrop
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.drawGlowingLine
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor
import kotlinx.coroutines.delay

/** Round number shown to players (the finished round still counts as the current one). */
internal fun tttRound(vm: GameViewModel): Int = vm.tttWins.sum() + vm.tttDraws + if (vm.ttt.isOver) 0 else 1

@Composable
fun TicTacToeScreen(vm: GameViewModel) {
    val state = vm.ttt
    val players = vm.tttPlayers.take(2)

    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if (vm.ttt.isOver) {
            vm.goHome()
        } else {
            vm.pause()
            confirmExit = true
        }
    }
    BackHandler(enabled = !confirmExit) { if (vm.isPaused) vm.resume() else vm.pause() }

    val activeColor by animateColorAsState(
        playerColor(players[state.currentPlayer].colorIndex),
        tween(500),
        label = "tttActive",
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
                            .width(250.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    ) {
                        TttHeader(vm)
                        players.forEachIndexed { i, p -> TttPlayerCard(p, i, state, vm.tttWins[i], Modifier.fillMaxWidth()) }
                        TttTurnIndicator(state, players, Modifier.align(Alignment.CenterHorizontally))
                    }
                    TttBoardFrame(vm, players, activeColor, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                    ) {
                        GameControls(vm, requestExit, pauseEnabled = !state.isOver)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TttHeader(vm)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        players.forEachIndexed { i, p -> TttPlayerCard(p, i, state, vm.tttWins[i], Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(14.dp))
                    TttTurnIndicator(state, players, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(14.dp))
                    TttBoardFrame(vm, players, activeColor, Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
                    ) {
                        GameControls(vm, requestExit, pauseEnabled = !state.isOver)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = vm.isPaused && !confirmExit,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 1.04f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.04f),
        ) {
            PauseOverlay(
                vm,
                "Tic-Tac-Toe · round ${tttRound(vm)} · score ${vm.tttWins[0]}–${vm.tttWins[1]}" +
                    if (vm.tttDraws > 0) " · ${vm.tttDraws} drawn" else "",
            )
        }
    }

    if (confirmExit) {
        ConfirmDialog(
            title = "Exit game?",
            message = "Your round is kept — tap Continue on the home screen to carry on where you left off.",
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
private fun TttHeader(vm: GameViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "TIC-TAC-TOE",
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
                "ROUND ${tttRound(vm)}" + if (vm.tttDraws > 0) " · ${vm.tttDraws} ${if (vm.tttDraws == 1) "DRAW" else "DRAWS"}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.TextSecondary,
            )
        }
    }
}

/** Mark (X / O) in the player's colour, name, and rounds won in this match. */
@Composable
private fun TttPlayerCard(profile: PlayerProfile, seat: Int, state: TicTacToeState, wins: Int, modifier: Modifier = Modifier) {
    val color = playerColor(profile.colorIndex)
    val active = state.currentPlayer == seat && !state.isOver
    val emphasis by animateFloatAsState(if (active || state.winner == seat) 1f else 0f, tween(420), label = "tttEmphasis")
    GlassPanel(
        modifier.graphicsLayer {
            val s = 0.97f + 0.03f * emphasis
            scaleX = s
            scaleY = s
            alpha = 0.72f + 0.28f * emphasis
        },
        cornerRadius = 18.dp,
        borderColor = androidx.compose.ui.graphics.lerp(Color.White.copy(alpha = 0.10f), color.copy(alpha = 0.95f), emphasis),
        fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.06f + 0.22f * emphasis), Color.White.copy(alpha = 0.03f))),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(TicTacToe.mark(seat), color, 38.dp, glow = emphasis)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "PLAYS ${TicTacToe.mark(seat)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) color else Palette.TextMuted,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                AnimatedContent(
                    targetState = wins,
                    transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                    label = "tttWins",
                ) { value ->
                    Text("$value", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black)
                }
                Text("WINS", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
            }
        }
    }
}

@Composable
private fun TttTurnIndicator(state: TicTacToeState, players: List<PlayerProfile>, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = Triple(state.currentPlayer, state.winner, state.isDraw),
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(260))) togetherWith
                (slideOutVertically { -it / 2 } + fadeOut(tween(200))) using SizeTransform(clip = false)
        },
        modifier = modifier,
        label = "tttTurn",
    ) { (player, winner, draw) ->
        val who = players[winner ?: player]
        val color = when {
            draw -> Palette.Gold
            else -> playerColor(who.colorIndex)
        }
        Row(
            Modifier
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f))
                .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                winner != null -> {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Palette.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${who.name} gets three in a row!", style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
                }
                draw -> {
                    Icon(Icons.Filled.Handshake, contentDescription = null, tint = Palette.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("It's a draw!", style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
                }
                else -> {
                    Text(
                        TicTacToe.mark(player),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = color,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${who.name}'s turn",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TttBoardFrame(vm: GameViewModel, players: List<PlayerProfile>, activeColor: Color, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        GlassPanel(
            Modifier.size(side),
            cornerRadius = 28.dp,
            borderColor = activeColor.copy(alpha = 0.45f),
            fill = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.02f))),
            contentPadding = PaddingValues(4.dp),
        ) {
            TicTacToeBoard(
                state = vm.ttt,
                players = players,
                serial = vm.tttSerial,
                enabled = !vm.isPaused && !vm.ttt.isOver && !vm.tttCpuTurn,
                onCellTap = vm::onCellTapped,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** 3×3 neon grid. The newest mark draws itself in; a winning row gets a glowing strike line. */
@Composable
fun TicTacToeBoard(
    state: TicTacToeState,
    players: List<PlayerProfile>,
    serial: Int,
    enabled: Boolean,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = players.map { playerColor(it.colorIndex) }
    var shownSerial by rememberSaveable { mutableIntStateOf(serial) }
    val markProgress = remember { Animatable(1f) }
    val strikeProgress = remember { Animatable(if (state.winLine != null) 1f else 0f) }
    LaunchedEffect(serial) {
        if (serial == shownSerial) return@LaunchedEffect
        shownSerial = serial
        strikeProgress.snapTo(0f)
        markProgress.snapTo(0f)
        markProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        if (state.winLine != null) {
            delay(80)
            strikeProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(state.history.isEmpty()) {
        if (state.history.isEmpty()) strikeProgress.snapTo(0f)
    }
    val pulse by rememberInfiniteTransition(label = "ttt").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tttPulse",
    )

    val tap by rememberUpdatedState(onCellTap)
    val tapsEnabled by rememberUpdatedState(enabled)

    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures { pos ->
                if (!tapsEnabled) return@detectTapGestures
                val side = minOf(size.width, size.height).toFloat()
                val margin = side * MARGIN
                val cell = (side - 2 * margin) / 3f
                val ox = (size.width - side) / 2f + margin
                val oy = (size.height - side) / 2f + margin
                val col = ((pos.x - ox) / cell).toInt()
                val row = ((pos.y - oy) / cell).toInt()
                if (pos.x >= ox && pos.y >= oy && col in 0..2 && row in 0..2) tap(row * 3 + col)
            }
        },
    ) {
        val side = size.minDimension
        val margin = side * MARGIN
        val cell = (side - 2 * margin) / 3f
        val ox = (size.width - side) / 2f + margin
        val oy = (size.height - side) / 2f + margin
        fun centre(i: Int) = Offset(ox + (i % 3 + 0.5f) * cell, oy + (i / 3 + 0.5f) * cell)

        val gridStroke = (cell * 0.045f).coerceIn(3.dp.toPx(), 6.dp.toPx())
        val markStroke = (cell * 0.11f).coerceIn(5.dp.toPx(), 12.dp.toPx())
        val pending = serial != shownSerial
        val mp = if (pending) 0f else markProgress.value

        // 1 — the # grid.
        val gridColor = Palette.Violet
        for (k in 1..2) {
            val x = ox + k * cell
            val y = oy + k * cell
            drawGlowingLine(gridColor.copy(alpha = 0.7f), Offset(x, oy + cell * 0.08f), Offset(x, oy + 3 * cell - cell * 0.08f), gridStroke, glow = 0.7f)
            drawGlowingLine(gridColor.copy(alpha = 0.7f), Offset(ox + cell * 0.08f, y), Offset(ox + 3 * cell - cell * 0.08f, y), gridStroke, glow = 0.7f)
        }

        // 2 — marks. The newest one draws itself in.
        val r = cell * 0.30f
        state.cells.forEachIndexed { i, owner ->
            owner ?: return@forEachIndexed
            val p = if (i == state.lastCell) mp else 1f
            if (p <= 0f) return@forEachIndexed
            val c = centre(i)
            val color = colors[owner]
            val glow = if (i == state.lastCell && !state.isOver) 1.2f + 0.6f * pulse else 1f
            if (owner == 0) drawX(color, c, r, markStroke, p, glow) else drawO(color, c, r, markStroke, p, glow)
        }

        // 3 — the winning strike.
        val line = state.winLine
        val sp = if (pending) 0f else strikeProgress.value
        if (line != null && sp > 0f) {
            val a = centre(line.first())
            val b = centre(line.last())
            val ext = (b - a) * (0.32f / 2f)
            val start = a - ext
            val end = b + ext
            drawGlowingLine(Palette.Gold, start, lerp(start, end, sp), markStroke * 0.8f, glow = 1.4f + 0.8f * pulse)
        }
    }
}

private const val MARGIN = 0.06f

private fun DrawScope.drawX(color: Color, c: Offset, r: Float, stroke: Float, progress: Float, glow: Float) {
    val first = (progress * 2f).coerceIn(0f, 1f)
    val second = (progress * 2f - 1f).coerceIn(0f, 1f)
    val a1 = c + Offset(-r, -r)
    val b1 = c + Offset(r, r)
    val a2 = c + Offset(r, -r)
    val b2 = c + Offset(-r, r)
    if (first > 0f) drawGlowingLine(color, a1, lerp(a1, b1, first), stroke, glow)
    if (second > 0f) drawGlowingLine(color, a2, lerp(a2, b2, second), stroke, glow)
}

private fun DrawScope.drawO(color: Color, c: Offset, r: Float, stroke: Float, progress: Float, glow: Float) {
    val sweep = 360f * progress
    val topLeft = c - Offset(r, r)
    val size = Size(r * 2, r * 2)
    drawArc(color.copy(alpha = (0.10f * glow).coerceAtMost(1f)), -90f, sweep, false, topLeft, size, style = Stroke(stroke * 3.6f, cap = StrokeCap.Round))
    drawArc(color.copy(alpha = (0.24f * glow).coerceAtMost(1f)), -90f, sweep, false, topLeft, size, style = Stroke(stroke * 2.1f, cap = StrokeCap.Round))
    drawArc(color, -90f, sweep, false, topLeft, size, style = Stroke(stroke, cap = StrokeCap.Round))
    drawArc(Color.White.copy(alpha = 0.35f), -90f, sweep, false, topLeft, size, style = Stroke(stroke * 0.3f, cap = StrokeCap.Round))
}
