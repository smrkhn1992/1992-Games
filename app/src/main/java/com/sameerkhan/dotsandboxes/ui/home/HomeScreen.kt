package com.sameerkhan.dotsandboxes.ui.home

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.GameViewModel
import com.sameerkhan.dotsandboxes.data.GameType
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.data.computerProfile
import com.sameerkhan.dotsandboxes.game.CpuLevel
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.ui.components.AnimatedDotsBackground
import com.sameerkhan.dotsandboxes.ui.components.BrandFooter
import com.sameerkhan.dotsandboxes.ui.components.GlassIconButton
import com.sameerkhan.dotsandboxes.ui.components.GlassPanel
import com.sameerkhan.dotsandboxes.ui.components.LogoMark
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.PrimaryButton
import com.sameerkhan.dotsandboxes.ui.components.SecondaryButton
import com.sameerkhan.dotsandboxes.ui.components.SectionLabel
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.PlayerColors
import com.sameerkhan.dotsandboxes.ui.theme.playerColor

@Composable
fun HomeScreen(vm: GameViewModel) {
    var editing by rememberSaveable { mutableIntStateOf(-1) }
    var showRules by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    val players = vm.players
    val gameType = vm.settings.game
    val isTtt = gameType == GameType.TIC_TAC_TOE
    val isSos = gameType == GameType.SOS
    val vsCpu = vm.settings.vsComputer
    val count = if (isTtt || vsCpu) 2 else vm.settings.playerCount

    Box(Modifier.fillMaxSize()) {
        AnimatedDotsBackground()
        Box(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GlassIconButton(Icons.Outlined.Info, "How to play", { showRules = true })
                    Spacer(Modifier.width(10.dp))
                    GlassIconButton(Icons.Filled.Settings, "Settings", { showSettings = true })
                }

                LogoMark(Modifier.size(112.dp))
                Spacer(Modifier.height(14.dp))
                AnimatedContent(
                    targetState = gameType,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
                    label = "title",
                ) { type ->
                    Text(
                        buildAnnotatedString {
                            if (type == GameType.TIC_TAC_TOE) {
                                withStyle(SpanStyle(color = Palette.ElectricBlue)) { append("X") }
                                append(" & ")
                                withStyle(SpanStyle(color = Palette.VibrantOrange)) { append("O") }
                            } else if (type == GameType.SOS) {
                                append("S")
                                withStyle(SpanStyle(color = Palette.VibrantOrange)) { append("O") }
                                append("S")
                            } else {
                                append("DOTS ")
                                withStyle(SpanStyle(color = Palette.VibrantOrange)) { append("&") }
                                append(" BOXES")
                            }
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = Palette.TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(26.dp).height(2.dp).clip(CircleShape).background(Palette.ElectricBlue))
                    Text(
                        "1992 - By Sameer Khan",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                        color = Palette.TextSecondary,
                    )
                    Box(Modifier.width(26.dp).height(2.dp).clip(CircleShape).background(Palette.VibrantOrange))
                }

                Spacer(Modifier.height(24.dp))
                SectionLabel("Choose game", Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameType.entries.forEach { type ->
                        GameChoiceCard(type, type == gameType, { vm.selectGame(type) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }

                Spacer(Modifier.height(16.dp))
                ModeSelector(vsCpu, isTtt, vm::setVsComputer)

                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(
                        when {
                            vsCpu -> "You vs computer"
                            isTtt -> "Players · X & O"
                            else -> "Players"
                        },
                        Modifier.weight(1f),
                    )
                    if (!isTtt && !vsCpu) PlayerCountSelector(count, vm::selectPlayerCount)
                }
                Spacer(Modifier.height(12.dp))
                players.take(count).withIndex().chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (i, profile) ->
                            if (vsCpu && i == 1) {
                                ComputerCard(computerProfile(profile.colorIndex), vm.settings.cpuLevel, Modifier.weight(1f))
                            } else {
                                HomePlayerCard(i, profile, { editing = i }, Modifier.weight(1f))
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (vsCpu) {
                    SectionLabel("Computer level", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    CpuLevelSelector(vm.settings.cpuLevel, vm::selectCpuLevel)
                    Spacer(Modifier.height(if (isTtt) 12.dp else 4.dp))
                }
                if (isTtt) {
                    Text(
                        if (vsCpu) {
                            "You play X · the computer plays O · get three in a row to win the round"
                        } else {
                            "Player 1 plays X · Player 2 plays O · get three in a row to win the round"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (isSos) {
                    Spacer(Modifier.height(10.dp))
                    SectionLabel("Grid size", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    SosSizeSelector(vm.settings.sosSize, vm::selectSosSize)
                } else {
                    Spacer(Modifier.height(10.dp))
                    SectionLabel("Board size", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    BoardSizeSelector(vm.settings.boardSize, vm::selectBoardSize)
                }

                Spacer(Modifier.height(28.dp))
                val canContinue = when {
                    isTtt -> vm.tttCanContinue
                    isSos -> vm.sosCanContinue
                    else -> vm.canContinue
                }
                if (canContinue) {
                    SecondaryButton(
                        if (isTtt) {
                            if (vm.tttCpu != null) "Continue X & O vs computer" else "Continue X & O round"
                        } else if (isSos) {
                            "Continue ${vm.sos.size}×${vm.sos.size} SOS · " + if (vm.sosCpu != null) "vs computer" else "${vm.sos.playerCount}P"
                        } else {
                            "Continue ${vm.game.size}×${vm.game.size} · " + if (vm.dotsCpu != null) "vs computer" else "${vm.game.playerCount}P game"
                        },
                        when {
                            isTtt -> vm::continueTicTacToe
                            isSos -> vm::continueSos
                            else -> vm::continueGame
                        },
                        Modifier.fillMaxWidth(),
                        icon = Icons.Filled.PlayArrow,
                        accent = Palette.VibrantOrange,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(
                    "Play game",
                    onClick = {
                        when {
                            isTtt -> vm.startTicTacToe()
                            isSos -> vm.startSos()
                            else -> vm.startNewGame()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.PlayArrow,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("How to play", { showRules = true }, Modifier.weight(1f), icon = Icons.AutoMirrored.Outlined.MenuBook)
                    SecondaryButton("Settings", { showSettings = true }, Modifier.weight(1f), icon = Icons.Filled.Settings)
                }

                Spacer(Modifier.height(32.dp))
                BrandFooter()
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (editing in players.indices) {
        val i = editing
        PlayerEditorDialog(
            index = i,
            profile = players[i],
            takenColors = players.filterIndexed { j, _ -> j != i }.map { it.colorIndex }.toSet(),
            onDismiss = { editing = -1 },
            onSave = {
                vm.updatePlayer(i, it)
                editing = -1
            },
        )
    }
    if (showRules) RulesDialog(gameType) { showRules = false }
    if (showSettings) {
        SettingsDialog(
            settings = vm.settings,
            onSoundChange = vm::setSoundEnabled,
            onVibrationChange = vm::setVibrationEnabled,
            onDismiss = { showSettings = false },
            onExitApp = {
                vm.goHome() // stops timers and saves unfinished games
                activity?.finishAndRemoveTask() // closes the app and removes it from recent apps
            },
        )
    }
}

@Composable
private fun GameChoiceCard(type: GameType, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = when (type) {
        GameType.DOTS_AND_BOXES -> Palette.ElectricBlue
        GameType.TIC_TAC_TOE -> Palette.VibrantOrange
        GameType.SOS -> playerColor(2) // Neon Pink
    }
    val emphasis by animateFloatAsState(if (selected) 1f else 0f, tween(300), label = "gameChoice")
    GlassPanel(
        modifier,
        cornerRadius = 20.dp,
        borderColor = lerp(Color.White.copy(alpha = 0.10f), accent, emphasis),
        fill = Brush.verticalGradient(listOf(accent.copy(alpha = 0.04f + 0.2f * emphasis), Color.White.copy(alpha = 0.02f))),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f + 0.25f * emphasis)),
                contentAlignment = Alignment.Center,
            ) {
                if (type == GameType.SOS) {
                    Text("S", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (selected) Color.White else accent)
                } else {
                    Icon(
                        if (type == GameType.TIC_TAC_TOE) Icons.Filled.Tag else Icons.Filled.GridView,
                        contentDescription = null,
                        tint = if (selected) Color.White else accent,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                type.title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Palette.TextPrimary else Palette.TextSecondary,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                when (type) {
                    GameType.DOTS_AND_BOXES -> "Claim boxes"
                    GameType.TIC_TAC_TOE -> "3 in a row"
                    GameType.SOS -> "Spell S-O-S"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlayerCountSelector(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        (GameEngine.MIN_PLAYERS..GameEngine.MAX_PLAYERS).forEach { n ->
            val isSelected = n == selected
            val bg by animateColorAsState(
                if (isSelected) Palette.ElectricBlue else Color.Transparent,
                label = "countBg",
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onSelect(n) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${n}P",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Color.White else Palette.TextSecondary,
                )
            }
        }
    }
}

/** Pass & play on one phone, or one player against the computer. */
@Composable
private fun ModeSelector(vsComputer: Boolean, isTtt: Boolean, onSelect: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ModeOption(
            icon = Icons.Filled.Groups,
            title = "Pass & play",
            subtitle = if (isTtt) "2 players, one phone" else "2–4 players, one phone",
            selected = !vsComputer,
            onClick = { onSelect(false) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        ModeOption(
            icon = Icons.Filled.SmartToy,
            title = "vs Computer",
            subtitle = "Play solo",
            selected = vsComputer,
            onClick = { onSelect(true) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun ModeOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emphasis by animateFloatAsState(if (selected) 1f else 0f, tween(300), label = "mode")
    val accent = Palette.ElectricBlue
    GlassPanel(
        modifier,
        cornerRadius = 20.dp,
        borderColor = lerp(Color.White.copy(alpha = 0.10f), accent, emphasis),
        fill = Brush.verticalGradient(listOf(accent.copy(alpha = 0.04f + 0.18f * emphasis), Color.White.copy(alpha = 0.02f))),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            Brush.linearGradient(listOf(Palette.ElectricBlue, Palette.VibrantOrange))
                        } else {
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f)))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) Palette.TextPrimary else Palette.TextSecondary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Palette.TextPrimary else Palette.TextSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Easy / Medium / Hard for the computer opponent. */
@Composable
private fun CpuLevelSelector(selected: CpuLevel, onSelect: (CpuLevel) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CpuLevel.entries.forEach { level ->
            val isSelected = level == selected
            val accent = when (level) {
                CpuLevel.EASY -> playerColor(3) // Emerald
                CpuLevel.MEDIUM -> Palette.Gold
                CpuLevel.HARD -> playerColor(2) // Neon Pink
            }
            val bg by animateColorAsState(if (isSelected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f), label = "cpuBg")
            val border by animateColorAsState(if (isSelected) accent else Color.White.copy(alpha = 0.10f), label = "cpuBorder")
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .background(bg)
                    .border(1.dp, border, shape)
                    .clickable { onSelect(level) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    level.title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Palette.TextPrimary else Palette.TextSecondary,
                )
            }
        }
    }
}

/** Player 2's seat when the computer plays it: not editable. */
@Composable
private fun ComputerCard(profile: PlayerProfile, level: CpuLevel, modifier: Modifier = Modifier) {
    val color = playerColor(profile.colorIndex)
    GlassPanel(
        modifier,
        borderColor = color.copy(alpha = 0.45f),
        fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.16f), color.copy(alpha = 0.03f))),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(profile.initial, color, 40.dp, glow = 0.5f)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Palette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = Palette.TextSecondary, modifier = Modifier.size(14.dp))
                }
                Text("PLAYER 2", style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${level.title} level",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePlayerCard(index: Int, profile: PlayerProfile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = playerColor(profile.colorIndex)
    GlassPanel(
        modifier,
        borderColor = color.copy(alpha = 0.45f),
        fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.16f), color.copy(alpha = 0.03f))),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(profile.initial, color, 40.dp, glow = 0.5f)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Palette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Filled.Edit, contentDescription = "Customize", tint = Palette.TextSecondary, modifier = Modifier.size(14.dp))
                }
                Text("PLAYER ${index + 1}", style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        PlayerColors[profile.colorIndex.coerceIn(0, PlayerColors.lastIndex)].name,
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
