package com.sameerkhan.dotsandboxes.ui.result

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.GameState
import com.sameerkhan.dotsandboxes.game.TimeFormat
import com.sameerkhan.dotsandboxes.ui.components.AnimatedDotsBackground
import com.sameerkhan.dotsandboxes.ui.components.BrandFooter
import com.sameerkhan.dotsandboxes.ui.components.Confetti
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.PrimaryButton
import com.sameerkhan.dotsandboxes.ui.components.SecondaryButton
import com.sameerkhan.dotsandboxes.ui.home.BoardSizeDialog
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor

@Composable
fun ResultScreen(vm: GameViewModel) {
    val state = vm.game
    val players = vm.dotsPlayers.take(state.playerCount)
    val winners = state.winners.ifEmpty { listOf(state.ranking.first()) }
    val isTie = winners.size > 1
    val winnerColors = winners.map { playerColor(players[it].colorIndex) }
    val accent = if (isTie) Palette.Gold else winnerColors.first()
    val topScore = state.score(winners.first())
    var showSizes by rememberSaveable { mutableStateOf(false) }

    BackHandler { vm.goHome() }

    val glow by rememberInfiniteTransition(label = "win").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "winGlow",
    )
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }

    Box(Modifier.fillMaxSize()) {
        AnimatedDotsBackground()
        Confetti(colors = winnerColors + listOf(Palette.Gold, Color.White))
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            val screenHeight = maxHeight
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().heightIn(min = screenHeight), contentAlignment = Alignment.Center) {
                    AnimatedVisibility(
                        visibleState = appear,
                        enter = fadeIn(tween(500)) +
                            scaleIn(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), initialScale = 0.8f) +
                            slideInVertically(tween(500)) { it / 8 },
                    ) {
                        Column(
                            Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                if (isTie) Icons.Filled.Handshake else Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = Palette.Gold,
                                modifier = Modifier.size(44.dp).graphicsLayer {
                                    scaleX = 0.92f + 0.08f * glow
                                    scaleY = 0.92f + 0.08f * glow
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (isTie) "IT'S A TIE" else "WINNER",
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp),
                                color = Palette.Gold,
                            )
                            Spacer(Modifier.height(20.dp))

                            WinnerAvatars(winners.map { players[it] }, glow)

                            Spacer(Modifier.height(18.dp))
                            Text(
                                if (isTie) "Shared victory" else players[winners.first()].name,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Palette.TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (isTie) {
                                    winners.joinToString(" & ") { players[it].name } + " tie with $topScore boxes each"
                                } else {
                                    "wins with $topScore ${if (topScore == 1) "box" else "boxes"}"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = Palette.TextSecondary,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(22.dp))
                            Standings(state, players, vm.playerTimesMs)

                            Spacer(Modifier.height(24.dp))
                            PrimaryButton(
                                "Play again",
                                onClick = { vm.playAgain() },
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Filled.Replay,
                                colors = listOf(accent, Palette.Violet),
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SecondaryButton("Board size", { showSizes = true }, Modifier.weight(1f), icon = Icons.Filled.GridView)
                                SecondaryButton("Home", vm::goHome, Modifier.weight(1f), icon = Icons.Filled.Home)
                            }
                            Spacer(Modifier.height(28.dp))
                            BrandFooter()
                        }
                    }
                }
            }
        }
    }

    if (showSizes) {
        BoardSizeDialog(
            current = state.size,
            onDismiss = { showSizes = false },
            onStart = {
                showSizes = false
                vm.playAgain(it)
            },
        )
    }
}

/** One big avatar for a single winner, overlapping avatars for a shared win. */
@Composable
internal fun WinnerAvatars(winners: List<PlayerProfile>, glow: Float) {
    if (winners.size == 1) {
        val w = winners.first()
        PlayerAvatar(w.initial, playerColor(w.colorIndex), 124.dp, glow = glow)
        return
    }
    val size: Dp = if (winners.size == 2) 96.dp else 76.dp
    val step: Dp = size * 0.72f
    Box(contentAlignment = Alignment.Center) {
        winners.forEachIndexed { i, w ->
            val offset = step * (i - (winners.size - 1) / 2f)
            PlayerAvatar(w.initial, playerColor(w.colorIndex), size, Modifier.offset(x = offset), glow = glow)
        }
    }
}

/** Final table: rank, player, boxes (points), lines drawn and total thinking time. */
@Composable
private fun Standings(state: GameState, players: List<PlayerProfile>, timesMs: List<Long>) {
    val colW = 48.dp
    GlassPanel(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
        Column {
            Text(
                "FINAL STANDINGS · ${state.size}×${state.size} BOARD",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.TextMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(24.dp + 34.dp + 8.dp))
                Text("PLAYER", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted, modifier = Modifier.weight(1f))
                listOf("BOXES", "LINES", "TIME").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted, modifier = Modifier.width(colW), textAlign = TextAlign.End)
                }
            }
            Spacer(Modifier.height(6.dp))
            state.ranking.forEach { seat ->
                val p = players[seat]
                val color = playerColor(p.colorIndex)
                val rank = state.rank(seat)
                val first = rank == 1
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (first) color.copy(alpha = 0.14f) else Color.Transparent)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "$rank",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (first) Palette.Gold else Palette.TextMuted,
                        modifier = Modifier.width(24.dp),
                        textAlign = TextAlign.Center,
                    )
                    PlayerAvatar(p.initial, color, 34.dp, glow = if (first) 0.6f else 0f)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        p.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (first) FontWeight.Bold else FontWeight.Normal,
                        color = Palette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StatCell("${state.score(seat)}", colW, if (first) color else Palette.TextPrimary, bold = true)
                    StatCell("${state.linesDrawn(seat)}", colW, Palette.TextSecondary)
                    StatCell(TimeFormat.clock(timesMs.getOrElse(seat) { 0L }), colW, Palette.TextSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Total game time ${TimeFormat.clock(timesMs.take(state.playerCount).sum())} · ${state.totalLines} lines",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun StatCell(text: String, width: Dp, color: Color, bold: Boolean = false) {
    Text(
        text,
        style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
        fontWeight = if (bold) FontWeight.Black else FontWeight.Normal,
        color = color,
        maxLines = 1,
        modifier = Modifier.width(width),
        textAlign = TextAlign.End,
    )
}
