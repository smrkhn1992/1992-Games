package com.sameerkhan.dotsandboxes.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.SosState
import com.sameerkhan.dotsandboxes.ui.components.ConfirmDialog
import com.sameerkhan.dotsandboxes.ui.components.GameBackdrop
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.drawGlowingLine
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor
import com.sameerkhan.dotsandboxes.game.TimeFormat
import kotlinx.coroutines.delay

@Composable
fun SosScreen(vm: GameViewModel) {
    val state = vm.sos
    val players = vm.sosPlayers.take(state.playerCount)

    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if (vm.sos.isOver) {
            vm.goHome()
        } else {
            vm.pause()
            confirmExit = true
        }
    }
    BackHandler(enabled = !confirmExit) { if (vm.isPaused) vm.resume() else vm.pause() }

    val turnMs by produceState(0L) {
        while (true) {
            value = vm.sosClock.currentMs()
            delay(200)
        }
    }

    val activeColor by animateColorAsState(
        playerColor(players[state.currentPlayer].colorIndex),
        tween(500),
        label = "sosActive",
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
                        SosHeader(state)
                        players.forEachIndexed { i, p -> SosScoreCard(p, i, state, vm.sosClock.lastTurnMs[i], Modifier.fillMaxWidth()) }
                        SosTurnIndicator(state, players, turnMs, Modifier.align(Alignment.CenterHorizontally))
                    }
                    SosBoardFrame(vm, players, activeColor, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    ) {
                        LetterPicker(vm.sosLetter, activeColor, vm::selectSosLetter, enabled = !state.isOver && !vm.sosCpuTurn, vertical = true)
                        GameControls(vm, requestExit, pauseEnabled = !state.isOver)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    SosHeader(state)
                    Spacer(Modifier.height(12.dp))
                    players.withIndex().chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (i, p) -> SosScoreCard(p, i, state, vm.sosClock.lastTurnMs[i], Modifier.weight(1f)) }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    SosTurnIndicator(state, players, turnMs, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    SosBoardFrame(vm, players, activeColor, Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    LetterPicker(
                        vm.sosLetter,
                        activeColor,
                        vm::selectSosLetter,
                        enabled = !state.isOver && !vm.sosCpuTurn,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(12.dp))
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
            val s = vm.sos
            PauseOverlay(
                vm,
                "SOS · ${s.size}×${s.size} · ${s.totalCells - s.filled} squares left · timer stopped at ${TimeFormat.clock(turnMs)}",
            )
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
private fun SosHeader(state: SosState) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "SOS",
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
                "${state.size}×${state.size} · ${state.filled}/${state.totalCells} SQUARES",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.TextSecondary,
            )
        }
    }
}

/** Name, letters written, last turn time and SOS points. Glows for the player to move. */
@Composable
private fun SosScoreCard(profile: PlayerProfile, seat: Int, state: SosState, lastTurnMs: Long, modifier: Modifier = Modifier) {
    val color = playerColor(profile.colorIndex)
    val active = state.currentPlayer == seat && !state.isOver
    val emphasis by animateFloatAsState(if (active) 1f else 0f, tween(420), label = "sosEmphasis")
    GlassPanel(
        modifier.graphicsLayer {
            val s = 0.97f + 0.03f * emphasis
            scaleX = s
            scaleY = s
            alpha = 0.72f + 0.28f * emphasis
        },
        cornerRadius = 18.dp,
        borderColor = lerp(Color.White.copy(alpha = 0.10f), color.copy(alpha = 0.95f), emphasis),
        fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.06f + 0.22f * emphasis), Color.White.copy(alpha = 0.03f))),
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
                val letters = state.lettersPlaced(seat)
                Text(
                    "$letters ${if (letters == 1) "LETTER" else "LETTERS"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) color else Palette.TextMuted,
                    maxLines = 1,
                )
                LastTurnTime(lastTurnMs)
            }
            Column(horizontalAlignment = Alignment.End) {
                AnimatedContent(
                    targetState = state.score(seat),
                    transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                    label = "sosScore",
                ) { value ->
                    Text("$value", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black)
                }
                Text("SOS", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
            }
        }
    }
}

@Composable
private fun SosTurnIndicator(state: SosState, players: List<PlayerProfile>, turnMs: Long, modifier: Modifier = Modifier) {
    val scored = state.lastMove?.lines?.size ?: 0
    AnimatedContent(
        targetState = Triple(state.currentPlayer, scored > 0 && !state.isOver, state.isOver),
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(260))) togetherWith
                (slideOutVertically { -it / 2 } + fadeOut(tween(200))) using SizeTransform(clip = false)
        },
        modifier = modifier,
        label = "sosTurn",
    ) { (player, bonus, over) ->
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
                Text("Grid complete!", style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
            } else {
                PulsingDot(color)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (bonus) "${profile.name} made SOS · again!" else "${profile.name}'s turn",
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

/** Two big buttons: choose whether your next tap writes S or O. */
@Composable
private fun LetterPicker(
    selected: Char,
    color: Color,
    onSelect: (Char) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    @Composable
    fun LetterButton(letter: Char) {
        val isSelected = letter == selected
        val bg by animateColorAsState(if (isSelected) color.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.05f), label = "letterBg")
        val border by animateColorAsState(if (isSelected) color else Color.White.copy(alpha = 0.14f), label = "letterBorder")
        val shape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .size(width = 84.dp, height = 56.dp)
                .clip(shape)
                .background(bg)
                .border(1.5.dp, border, shape)
                .clickable(enabled = enabled) { onSelect(letter) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$letter",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = if (isSelected) Color.White else Palette.TextSecondary,
            )
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("WRITE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp), color = Palette.TextMuted)
        Spacer(Modifier.height(6.dp))
        if (vertical) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LetterButton('S')
                LetterButton('O')
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LetterButton('S')
                LetterButton('O')
            }
        }
    }
}

@Composable
private fun SosBoardFrame(vm: GameViewModel, players: List<PlayerProfile>, activeColor: Color, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        GlassPanel(
            Modifier.size(side),
            cornerRadius = 24.dp,
            borderColor = activeColor.copy(alpha = 0.45f),
            fill = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.02f))),
            contentPadding = PaddingValues(6.dp),
        ) {
            SosBoard(
                state = vm.sos,
                players = players,
                serial = vm.sosSerial,
                enabled = !vm.isPaused && !vm.sos.isOver && !vm.sosCpuTurn,
                onCellTap = vm::onSosCellTapped,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** The SOS grid: letters in the writer's colour, glowing strike lines in the scorer's colour. */
@Composable
fun SosBoard(
    state: SosState,
    players: List<PlayerProfile>,
    serial: Int,
    enabled: Boolean,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = players.map { playerColor(it.colorIndex) }
    val measurer = rememberTextMeasurer()
    var shownSerial by rememberSaveable { mutableIntStateOf(serial) }
    val pop = remember { Animatable(1f) }
    val strike = remember { Animatable(1f) }
    LaunchedEffect(serial) {
        if (serial == shownSerial) return@LaunchedEffect
        shownSerial = serial
        strike.snapTo(0f)
        pop.snapTo(0f)
        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(serial, "strike") {
        if (state.lastMove?.lines?.isNotEmpty() == true) {
            delay(120)
            strike.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        } else {
            strike.snapTo(1f)
        }
    }
    val pulse by rememberInfiniteTransition(label = "sos").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sosPulse",
    )

    val tap by rememberUpdatedState(onCellTap)
    val tapsEnabled by rememberUpdatedState(enabled)
    val n = state.size
    val owners = remember(state.history) {
        val o = arrayOfNulls<Int>(state.totalCells)
        state.history.forEach { o[it.cell] = it.player }
        o.toList()
    }

    Canvas(
        modifier.pointerInput(n) {
            detectTapGestures { pos ->
                if (!tapsEnabled) return@detectTapGestures
                val side = minOf(size.width, size.height).toFloat()
                val cell = side / n
                val ox = (size.width - side) / 2f
                val oy = (size.height - side) / 2f
                if (pos.x < ox || pos.y < oy) return@detectTapGestures
                val col = ((pos.x - ox) / cell).toInt()
                val row = ((pos.y - oy) / cell).toInt()
                if (col in 0 until n && row in 0 until n) tap(row * n + col)
            }
        },
    ) {
        val side = size.minDimension
        val cell = side / n
        val ox = (size.width - side) / 2f
        val oy = (size.height - side) / 2f
        fun centre(i: Int) = Offset(ox + (i % n + 0.5f) * cell, oy + (i / n + 0.5f) * cell)
        val gap = cell * 0.07f
        val corner = CornerRadius(cell * 0.18f)
        val last = state.lastMove
        val pending = serial != shownSerial

        // 1 — squares.
        for (i in 0 until state.totalCells) {
            val tl = Offset(ox + (i % n) * cell + gap, oy + (i / n) * cell + gap)
            val sz = Size(cell - 2 * gap, cell - 2 * gap)
            val owner = owners[i]
            val fill = when {
                owner == null -> Color.White.copy(alpha = 0.05f)
                i == last?.cell -> colors[owner].copy(alpha = 0.22f + 0.10f * pulse)
                else -> colors[owner].copy(alpha = 0.10f)
            }
            drawRoundRect(fill, tl, sz, corner)
            drawRoundRect(
                if (owner == null) Color.White.copy(alpha = 0.08f) else colors[owner].copy(alpha = 0.35f),
                tl,
                sz,
                corner,
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
            )
        }

        // 2 — SOS strike lines (under the letters so the letters stay readable).
        val stroke = (cell * 0.12f).coerceIn(3.dp.toPx(), 8.dp.toPx())
        val lastLines = last?.lines.orEmpty().toSet()
        state.lines.forEach { line ->
            val isNew = line in lastLines
            val p = if (isNew) (if (pending) 0f else strike.value) else 1f
            if (p <= 0f) return@forEach
            val a = centre(line.from)
            val b = centre(line.to)
            val ext = (b - a) * 0.18f
            val start = a - ext
            val end = b + ext
            drawGlowingLine(colors[line.player].copy(alpha = 0.85f), start, lerp(start, end, p), stroke, glow = if (isNew) 1.3f + 0.6f * pulse else 0.8f)
        }

        // 3 — letters.
        val style = TextStyle(fontSize = (cell * 0.56f).toSp(), fontWeight = FontWeight.Black)
        val sLayout = measurer.measure("S", style)
        val oLayout = measurer.measure("O", style)
        state.cells.forEachIndexed { i, letter ->
            letter ?: return@forEachIndexed
            val owner = owners[i] ?: return@forEachIndexed
            val layout = if (letter == 'S') sLayout else oLayout
            val c = centre(i)
            val topLeft = Offset(c.x - layout.size.width / 2f, c.y - layout.size.height / 2f)
            val s = if (i == last?.cell) (if (pending) 0f else pop.value) else 1f
            if (s <= 0f) return@forEachIndexed
            scale(s, pivot = c) {
                drawText(layout, color = colors[owner].copy(alpha = 0.35f), topLeft = topLeft + Offset(0f, cell * 0.02f))
                drawText(layout, color = Color.White, topLeft = topLeft)
            }
        }
    }
}
