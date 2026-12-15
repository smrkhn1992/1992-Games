package com.sameerkhan.dotsandboxes.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.BoardGeometry
import com.sameerkhan.dotsandboxes.game.Edge
import com.sameerkhan.dotsandboxes.game.GameState
import com.sameerkhan.dotsandboxes.game.Move
import com.sameerkhan.dotsandboxes.game.Orientation
import com.sameerkhan.dotsandboxes.ui.components.drawGlowingLine
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The playing field. Fills a square area; dots, lines and boxes scale with the
 * board size so nothing clips on any screen.
 */
@Composable
fun DotsBoard(
    state: GameState,
    players: List<PlayerProfile>,
    animatedMove: Move?,
    moveSerial: Int,
    enabled: Boolean,
    onEdgeTap: (Edge) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = players.map { playerColor(it.colorIndex) }
    val initials = players.map { it.initial }
    val textMeasurer = rememberTextMeasurer()

    // Animate only moves played while this screen is visible (not after rotation).
    var shownSerial by rememberSaveable { mutableIntStateOf(moveSerial) }
    val lineProgress = remember { Animatable(1f) }
    val boxProgress = remember { Animatable(1f) }
    LaunchedEffect(moveSerial) {
        if (moveSerial == shownSerial || animatedMove == null) {
            shownSerial = moveSerial
            return@LaunchedEffect
        }
        lineProgress.snapTo(0f)
        boxProgress.snapTo(if (animatedMove.completedBoxes.isEmpty()) 1f else 0f)
        shownSerial = moveSerial
        launch { lineProgress.animateTo(1f, tween(230, easing = FastOutSlowInEasing)) }
        if (animatedMove.completedBoxes.isNotEmpty()) {
            launch {
                delay(150)
                boxProgress.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }
    val pulse by rememberInfiniteTransition(label = "lastLine").animateFloat(
        initialValue = 0.9f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    val tapHandler by rememberUpdatedState(onEdgeTap)
    val tapsEnabled by rememberUpdatedState(enabled)
    val n = state.size

    Canvas(
        modifier.pointerInput(n) {
            detectTapGestures { pos ->
                if (!tapsEnabled) return@detectTapGestures
                val side = minOf(size.width, size.height).toFloat()
                val cell = side / (n + 1)
                val ox = (size.width - side) / 2f + cell / 2f
                val oy = (size.height - side) / 2f + cell / 2f
                BoardGeometry.nearestEdge(n, (pos.x - ox) / cell, (pos.y - oy) / cell)?.let(tapHandler)
            }
        },
    ) {
        val side = size.minDimension
        val cell = side / (n + 1)
        val ox = (size.width - side) / 2f + cell / 2f
        val oy = (size.height - side) / 2f + cell / 2f
        fun pt(r: Int, c: Int) = Offset(ox + c * cell, oy + r * cell)
        fun ends(e: Edge): Pair<Offset, Offset> = when (e.orientation) {
            Orientation.HORIZONTAL -> pt(e.row, e.col) to pt(e.row, e.col + 1)
            Orientation.VERTICAL -> pt(e.row, e.col) to pt(e.row + 1, e.col)
        }

        val stroke = (cell * 0.085f).coerceIn(3.dp.toPx(), 7.dp.toPx())
        val dotRadius = (cell * 0.1f).coerceIn(4.dp.toPx(), 8.dp.toPx())
        val pendingNewMove = moveSerial != shownSerial
        val lp = if (pendingNewMove) 0f else lineProgress.value
        val bp = if (pendingNewMove) 0f else boxProgress.value

        // 1 — claimed boxes with the owner's initial.
        state.boxes.forEach { (box, owner) ->
            val isNew = animatedMove?.completedBoxes?.contains(box) == true
            val p = if (isNew) bp else 1f
            if (p <= 0f) return@forEach
            val color = colors[owner]
            val topLeft = pt(box.row, box.col)
            val centre = topLeft + Offset(cell / 2, cell / 2)
            val inset = stroke * 0.9f
            scale(0.4f + 0.6f * p, pivot = centre) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(color.copy(alpha = 0.42f), color.copy(alpha = 0.14f)),
                        start = topLeft,
                        end = topLeft + Offset(cell, cell),
                    ),
                    topLeft = topLeft + Offset(inset, inset),
                    size = Size(cell - inset * 2, cell - inset * 2),
                    cornerRadius = CornerRadius(cell * 0.12f),
                    alpha = p.coerceIn(0f, 1f),
                )
                val initial = initials[owner]
                val layout = textMeasurer.measure(
                    initial,
                    style = TextStyle(
                        color = lerp(color, Color.White, 0.35f),
                        fontSize = (cell * if (initial.length > 1) 0.3f else 0.4f).toSp(),
                        fontWeight = FontWeight.Black,
                    ),
                )
                drawText(
                    layout,
                    topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f),
                    alpha = p.coerceIn(0f, 1f),
                )
            }
        }

        // 2 — faint guides for lines still available.
        if (enabled) {
            val guide = Color.White.copy(alpha = 0.055f)
            for (r in 0..n) for (c in 0 until n) {
                val e = Edge(Orientation.HORIZONTAL, r, c)
                if (e !in state.lines) ends(e).let { (a, b) -> drawLine(guide, a, b, stroke * 0.45f, StrokeCap.Round) }
            }
            for (r in 0 until n) for (c in 0..n) {
                val e = Edge(Orientation.VERTICAL, r, c)
                if (e !in state.lines) ends(e).let { (a, b) -> drawLine(guide, a, b, stroke * 0.45f, StrokeCap.Round) }
            }
        }

        // 3 — drawn lines, glowing in their player's colour. The newest grows from its middle and pulses.
        val lastEdge = state.lastMove?.edge
        state.lines.forEach { (edge, owner) ->
            val (a, b) = ends(edge)
            val progress = if (animatedMove?.edge == edge) lp else 1f
            if (progress <= 0f) return@forEach
            val mid = lerp(a, b, 0.5f)
            drawGlowingLine(
                colors[owner],
                lerp(mid, a, progress),
                lerp(mid, b, progress),
                stroke,
                glow = if (edge == lastEdge) pulse else 1f,
            )
        }

        // 4 — dots on top.
        for (r in 0..n) for (c in 0..n) {
            val p = pt(r, c)
            drawCircle(Color.White.copy(alpha = 0.08f), radius = dotRadius * 2.1f, center = p)
            drawCircle(Palette.Dot, radius = dotRadius, center = p)
        }
    }
}
