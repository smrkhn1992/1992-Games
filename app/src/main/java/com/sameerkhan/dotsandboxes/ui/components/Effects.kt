package com.sameerkhan.dotsandboxes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Node(
    val x: Float, val y: Float, val ax: Float, val ay: Float,
    val phase: Float, val speed: Int, val kind: Int,
)

/** Navy gradient with slowly drifting dots that link up when close — the home screen backdrop. */
@Composable
fun AnimatedDotsBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bg")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(70_000, easing = LinearEasing)),
        label = "bgTime",
    )
    val nodes = remember {
        val r = Random(7)
        List(26) {
            Node(
                x = r.nextFloat(), y = r.nextFloat(),
                ax = 0.02f + r.nextFloat() * 0.05f, ay = 0.02f + r.nextFloat() * 0.05f,
                phase = r.nextFloat() * 6.28f, speed = 1 + r.nextInt(3), kind = r.nextInt(6),
            )
        }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Palette.Navy950, Palette.Navy900, Palette.Navy800)))
        drawGlow(Palette.ElectricBlue, Offset(size.width * 0.1f, size.height * 0.12f), size.maxDimension * 0.6f, 0.20f)
        drawGlow(Palette.VibrantOrange, Offset(size.width * 0.95f, size.height * 0.92f), size.maxDimension * 0.55f, 0.14f)

        val pts = nodes.map { n ->
            Offset(
                (n.x + n.ax * sin(t * n.speed + n.phase)) * size.width,
                (n.y + n.ay * cos(t * n.speed + n.phase)) * size.height,
            )
        }
        val link = size.minDimension * 0.3f
        val stroke = 1.dp.toPx()
        for (i in pts.indices) for (j in i + 1 until pts.size) {
            val d = (pts[i] - pts[j]).getDistance()
            if (d < link) {
                drawLine(nodeColor(nodes[i].kind), pts[i], pts[j], stroke, alpha = (1f - d / link) * 0.16f)
            }
        }
        pts.forEachIndexed { i, p ->
            drawCircle(nodeColor(nodes[i].kind), radius = 2.4.dp.toPx(), center = p, alpha = 0.55f)
        }
    }
}

private fun nodeColor(kind: Int) = when (kind) {
    0 -> Palette.ElectricBlue
    1 -> Palette.VibrantOrange
    else -> Palette.Dot
}

fun DrawScope.drawGlow(color: Color, center: Offset, radius: Float, alpha: Float) {
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

/** Calmer backdrop for the game screen, glowing in the colour of the player to move. */
@Composable
fun GameBackdrop(accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Palette.Navy950, Palette.Navy900, Palette.Navy950)))
        drawGlow(accent, Offset(size.width / 2, size.height * 0.55f), size.maxDimension * 0.65f, 0.17f)
        val step = 26.dp.toPx()
        val r = 1.dp.toPx()
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(Color.White, radius = r, center = Offset(x, y), alpha = 0.035f)
                x += step
            }
            y += step
        }
    }
}

/** Animated logo: a 2 × 2 grid where a blue and an orange box draw themselves in. */
@Composable
fun LogoMark(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(1600, easing = FastOutSlowInEasing)) }
    val glow by rememberInfiniteTransition(label = "logo").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "logoGlow",
    )
    Canvas(modifier) {
        val cell = size.minDimension / 2.6f
        val origin = Offset((size.width - cell * 2) / 2, (size.height - cell * 2) / 2)
        fun p(r: Int, c: Int) = origin + Offset(c * cell, r * cell)
        val stroke = cell * 0.11f
        val blue = Palette.ElectricBlue
        val orange = Palette.VibrantOrange
        val segs = listOf(
            Triple(p(0, 0), p(0, 1), blue), Triple(p(0, 1), p(1, 1), blue),
            Triple(p(1, 1), p(1, 0), blue), Triple(p(1, 0), p(0, 0), blue),
            Triple(p(1, 1), p(1, 2), orange), Triple(p(1, 2), p(2, 2), orange),
            Triple(p(2, 2), p(2, 1), orange), Triple(p(2, 1), p(1, 1), orange),
        )
        val pr = progress.value
        val blueFill = (pr * 8f - 4f).coerceIn(0f, 1f)
        val orangeFill = ((pr - 0.9f) / 0.1f).coerceIn(0f, 1f)
        val inset = stroke
        drawRoundRect(
            blue.copy(alpha = 0.28f * blueFill), p(0, 0) + Offset(inset, inset),
            Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.14f),
        )
        drawRoundRect(
            orange.copy(alpha = 0.28f * orangeFill), p(1, 1) + Offset(inset, inset),
            Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.14f),
        )
        // Ghost lines still to play.
        listOf(p(0, 1) to p(0, 2), p(0, 2) to p(1, 2), p(1, 0) to p(2, 0), p(2, 0) to p(2, 1)).forEach { (a, b) ->
            drawLine(Color.White.copy(alpha = 0.1f), a, b, stroke * 0.45f, StrokeCap.Round)
        }
        val each = 1f / segs.size
        segs.forEachIndexed { i, (a, b, color) ->
            val local = ((pr - i * each) / each).coerceIn(0f, 1f)
            if (local > 0f) drawGlowingLine(color, a, lerp(a, b, local), stroke, glow)
        }
        for (r in 0..2) for (c in 0..2) {
            drawCircle(Color.White.copy(alpha = 0.12f), radius = cell * 0.17f, center = p(r, c))
            drawCircle(Palette.Dot, radius = cell * 0.09f, center = p(r, c))
        }
    }
}

/** Neon line: soft wide halo, brighter inner halo, solid core and a white highlight. */
fun DrawScope.drawGlowingLine(color: Color, a: Offset, b: Offset, stroke: Float, glow: Float = 1f) {
    drawLine(color.copy(alpha = (0.10f * glow).coerceAtMost(1f)), a, b, stroke * 3.6f, StrokeCap.Round)
    drawLine(color.copy(alpha = (0.24f * glow).coerceAtMost(1f)), a, b, stroke * 2.1f, StrokeCap.Round)
    drawLine(color, a, b, stroke, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.35f), a, b, stroke * 0.3f, StrokeCap.Round)
}

private class Confetto(
    val x: Float, val delay: Float, val life: Float, val sway: Float, val phase: Float,
    val spin: Float, val w: Float, val h: Float, val color: Color, val round: Boolean,
)

private class Spark(val angle: Float, val speed: Float, val color: Color, val size: Float, val spin: Float)

/** Celebration: an opening burst followed by continuous falling confetti. */
@Composable
fun Confetti(colors: List<Color>, modifier: Modifier = Modifier, count: Int = 110) {
    val pieces = remember(colors) {
        val r = Random(42)
        List(count) {
            Confetto(
                x = r.nextFloat(), delay = r.nextFloat() * 3f, life = 3.2f + r.nextFloat() * 2.6f,
                sway = 0.6f + r.nextFloat() * 1.6f, phase = r.nextFloat() * 6.28f, spin = 0.5f + r.nextFloat() * 2f,
                w = 6f + r.nextFloat() * 6f, h = 9f + r.nextFloat() * 8f,
                color = colors[r.nextInt(colors.size)], round = r.nextInt(5) == 0,
            )
        }
    }
    val sparks = remember(colors) {
        val r = Random(99)
        List(70) {
            Spark(
                angle = (r.nextFloat() * 2 * PI).toFloat(), speed = 0.35f + r.nextFloat() * 0.85f,
                color = colors[r.nextInt(colors.size)], size = 5f + r.nextFloat() * 6f, spin = r.nextFloat() * 4f,
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { now -> time = (now - start) / 1_000_000_000f }
    }
    Canvas(modifier.fillMaxSize()) {
        val d = density
        // Opening burst.
        if (time < 2.4f) {
            val origin = Offset(size.width / 2, size.height * 0.32f)
            val fade = (1f - time / 2.4f).coerceIn(0f, 1f)
            sparks.forEach { s ->
                val v = s.speed * size.minDimension * 1.4f
                val x = origin.x + cos(s.angle) * v * time
                val y = origin.y + sin(s.angle) * v * time + 0.5f * size.height * 0.9f * time * time
                rotate(s.spin * time * 180f, Offset(x, y)) {
                    drawRect(s.color, Offset(x, y), Size(s.size * d, s.size * d * 0.5f), alpha = fade)
                }
            }
        }
        // Falling confetti.
        pieces.forEach { c ->
            if (time < c.delay * 0.4f) return@forEach
            val local = (time - c.delay * 0.4f) % c.life
            val progress = local / c.life
            val y = -40f * d + progress * (size.height + 80f * d)
            val x = c.x * size.width + sin(local * c.sway * 2f + c.phase) * 26f * d
            val flip = abs(cos(local * c.spin * 3f + c.phase))
            if (c.round) {
                drawCircle(c.color, radius = c.w * d * 0.45f, center = Offset(x, y), alpha = 0.9f)
            } else {
                rotate(local * c.spin * 220f, Offset(x, y)) {
                    drawRect(
                        c.color,
                        topLeft = Offset(x - c.w * d / 2, y - c.h * d * flip / 2),
                        size = Size(c.w * d, c.h * d * flip.coerceAtLeast(0.15f)),
                        alpha = 0.9f,
                    )
                }
            }
        }
    }
}
