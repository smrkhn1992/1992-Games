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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.TicTacToe
import com.sameerkhan.dotsandboxes.ui.components.AnimatedDotsBackground
import com.sameerkhan.dotsandboxes.ui.components.BrandFooter
import com.sameerkhan.dotsandboxes.ui.components.Confetti
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.PrimaryButton
import com.sameerkhan.dotsandboxes.ui.components.SecondaryButton
import com.sameerkhan.dotsandboxes.ui.game.tttRound
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.playerColor

@Composable
fun TicTacToeResultScreen(vm: GameViewModel) {
    val state = vm.ttt
    val players = vm.tttPlayers.take(2)
    val winner = state.winner
    val accent = winner?.let { playerColor(players[it].colorIndex) } ?: Palette.Gold

    BackHandler { vm.goHome() }

    val glow by rememberInfiniteTransition(label = "tttWin").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "tttWinGlow",
    )
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }

    Box(Modifier.fillMaxSize()) {
        AnimatedDotsBackground()
        if (winner != null) Confetti(colors = listOf(accent, Palette.Gold, Color.White))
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
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                if (winner == null) Icons.Filled.Handshake else Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = Palette.Gold,
                                modifier = Modifier.size(44.dp).graphicsLayer {
                                    scaleX = 0.92f + 0.08f * glow
                                    scaleY = 0.92f + 0.08f * glow
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (winner == null) "IT'S A DRAW" else "ROUND ${tttRound(vm)} WINNER",
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 5.sp),
                                color = Palette.Gold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(20.dp))
                            if (winner != null) {
                                PlayerAvatar(TicTacToe.mark(winner), accent, 124.dp, glow = glow)
                            } else {
                                WinnerAvatars(
                                    players.mapIndexed { i, p -> p.copy(initial = TicTacToe.mark(i)) },
                                    glow,
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(
                                if (winner == null) "Nobody got three in a row" else players[winner].name,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Palette.TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (winner == null) "The board is full — round ${tttRound(vm)} is shared" else "three in a row with ${TicTacToe.mark(winner)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Palette.TextSecondary,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(22.dp))
                            MatchScore(players, vm.tttWins, vm.tttDraws)

                            Spacer(Modifier.height(24.dp))
                            PrimaryButton(
                                "Next round",
                                onClick = vm::tttPlayAgain,
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Filled.Replay,
                                colors = listOf(accent, Palette.Violet),
                            )
                            Spacer(Modifier.height(12.dp))
                            SecondaryButton("Home", vm::goHome, Modifier.fillMaxWidth(), icon = Icons.Filled.Home)
                            Spacer(Modifier.height(28.dp))
                            BrandFooter()
                        }
                    }
                }
            }
        }
    }
}

/** Running match score: Player 1 (X) — draws — Player 2 (O). */
@Composable
private fun MatchScore(players: List<PlayerProfile>, wins: List<Int>, draws: Int) {
    GlassPanel(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MATCH SCORE", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ScoreSide(players[0], 0, wins[0], Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("$draws", style = MaterialTheme.typography.titleLarge, color = Palette.TextSecondary, fontWeight = FontWeight.Bold)
                    Text(if (draws == 1) "DRAW" else "DRAWS", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
                }
                ScoreSide(players[1], 1, wins[1], Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScoreSide(profile: PlayerProfile, seat: Int, wins: Int, modifier: Modifier) {
    val color = playerColor(profile.colorIndex)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PlayerAvatar(TicTacToe.mark(seat), color, 44.dp, glow = 0.4f)
        Spacer(Modifier.height(6.dp))
        Text(
            profile.name,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("$wins", style = MaterialTheme.typography.displaySmall, color = color, fontWeight = FontWeight.Black)
        Text(if (wins == 1) "WIN" else "WINS", style = MaterialTheme.typography.labelSmall, color = Palette.TextMuted)
    }
}
