package com.sameerkhan.dotsandboxes.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerkhan.dotsandboxes.data.AppInfo
import com.sameerkhan.dotsandboxes.data.AppSettings
import com.sameerkhan.dotsandboxes.data.GameType
import com.sameerkhan.dotsandboxes.data.PlayerProfile
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Sos
import com.sameerkhan.dotsandboxes.ui.components.BrandFooter
import com.sameerkhan.dotsandboxes.ui.components.ConfirmDialog
import com.sameerkhan.dotsandboxes.ui.components.GlassDialog
import com.sameerkhan.dotsandboxes.ui.components.LogoMark
import com.sameerkhan.dotsandboxes.ui.components.PlayerAvatar
import com.sameerkhan.dotsandboxes.ui.components.PrimaryButton
import com.sameerkhan.dotsandboxes.ui.components.SecondaryButton
import com.sameerkhan.dotsandboxes.ui.components.SectionLabel
import com.sameerkhan.dotsandboxes.ui.components.SettingSwitchRow
import com.sameerkhan.dotsandboxes.ui.theme.Palette
import com.sameerkhan.dotsandboxes.ui.theme.PlayerColors

@Composable
fun PlayerEditorDialog(
    index: Int,
    profile: PlayerProfile,
    takenColors: Set<Int>,
    onDismiss: () -> Unit,
    onSave: (PlayerProfile) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var initial by rememberSaveable { mutableStateOf(profile.initial) }
    var initialTouched by rememberSaveable { mutableStateOf(false) }
    var colorIndex by rememberSaveable { mutableIntStateOf(profile.colorIndex) }
    val color = PlayerColors[colorIndex].color
    val canSave = name.isNotBlank() && initial.isNotEmpty()

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Palette.TextPrimary,
        unfocusedTextColor = Palette.TextPrimary,
        focusedBorderColor = color,
        unfocusedBorderColor = Palette.GlassBorder,
        focusedLabelColor = color,
        unfocusedLabelColor = Palette.TextSecondary,
        cursorColor = color,
    )

    GlassDialog(onDismiss) {
        SectionLabel("Player ${index + 1}")
        Spacer(Modifier.height(14.dp))
        PlayerAvatar(initial.ifEmpty { "?" }, color, 76.dp, glow = 0.8f)
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = name,
            onValueChange = {
                name = PlayerProfile.sanitizeName(it)
                if (!initialTouched) initial = PlayerProfile.initialFromName(name)
            },
            label = { Text("Name") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = initial,
            onValueChange = {
                initial = PlayerProfile.sanitizeInitial(it)
                initialTouched = true
            },
            label = { Text("Initial (1–2 letters)") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(20.dp))
        SectionLabel("Colour · ${PlayerColors[colorIndex].name}", Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        PlayerColors.indices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { i ->
                    ColorSwatch(
                        color = PlayerColors[i].color,
                        selected = i == colorIndex,
                        taken = i in takenColors,
                        onClick = { colorIndex = i },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Cancel", onDismiss, Modifier.weight(1f))
            PrimaryButton(
                "Save",
                onClick = { onSave(PlayerProfile(name.trim(), initial, colorIndex)) },
                modifier = Modifier.weight(1f),
                colors = listOf(color, lerpToViolet(color)),
                enabled = canSave,
            )
        }
    }
}

private fun lerpToViolet(c: Color) = androidx.compose.ui.graphics.lerp(c, Palette.Violet, 0.45f)

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, taken: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(if (selected) Color.White else Color.Transparent, label = "ring")
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .border(2.dp, ring, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(if (taken) color.copy(alpha = 0.18f) else color)
            .clickable(enabled = !taken, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            selected -> Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
            taken -> Text("✕", color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun RulesDialog(game: GameType = GameType.DOTS_AND_BOXES, onDismiss: () -> Unit) {
    val ttt = game == GameType.TIC_TAC_TOE
    val sos = game == GameType.SOS
    GlassDialog(onDismiss) {
        LogoMark(Modifier.size(64.dp))
        Spacer(Modifier.height(10.dp))
        Text("HOW TO PLAY", style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
        Text(game.title.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp), color = Palette.Gold)
        Spacer(Modifier.height(18.dp))
        val rules = if (sos) {
            listOf(
                "2 to 4 players share a grid of empty squares.",
                "On your turn choose S or O at the bottom, then tap any empty square to write it.",
                "Spell S-O-S in a straight line — across, down or diagonally — to score 1 point. One letter can make several SOS at once.",
                "Made an SOS? You play again straight away. Otherwise the turn passes to the next player.",
                "When every square is filled, the most SOS wins. Players tied on the top score share the win.",
            )
        } else if (ttt) {
            listOf(
                "Two players share a 3×3 grid. Player 1 plays X, Player 2 plays O.",
                "Take turns tapping an empty square to place your mark.",
                "Get three of your marks in a row — across, down or diagonally — to win the round.",
                "If all nine squares fill up with no three in a row, the round is a draw.",
                "Play as many rounds as you like; the match score counts wins and draws. The other player opens each new round.",
            )
        } else listOf(
            "2 to 4 players take turns drawing one line between two neighbouring dots — horizontal or vertical.",
            "Draw the fourth side of a box to claim it. Your initial appears inside.",
            "Claiming a box earns you another turn straight away.",
            "No box closed? The turn passes to the next player.",
            "When every box is claimed, the most boxes wins. Players tied on the top score share the win.",
        )
        rules.forEachIndexed { i, rule ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (i % 2 == 0) Palette.ElectricBlue.copy(alpha = 0.25f) else Palette.VibrantOrange.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Palette.TextPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Text(rule, style = MaterialTheme.typography.bodyMedium, color = Palette.TextPrimary.copy(alpha = 0.9f))
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.Gold.copy(alpha = 0.10f))
                .border(1.dp, Palette.Gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) {
            Text(
                if (sos) {
                    "Pro tip: don't write a letter that leaves S _ S or S O _ open — the next player will finish the SOS."
                } else if (ttt) {
                    "Pro tip: the centre square is part of four winning lines — grab it when you can."
                } else {
                    "Pro tip: avoid drawing the third side of a box — you hand it to your opponent."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Gold,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (sos) {
                "Every letter is final — there is no undo. Each card shows SOS points, letters written and the last turn " +
                    "time; total time per player appears at the end."
            } else if (ttt) {
                "Every mark is final — there is no undo. Use Pause, Sound and Exit at the bottom of the game screen."
            } else {
                "Every line is final — there is no undo. Each player's lines are counted, and a timer shows how " +
                    "long the current player is taking. Total time per player appears at the end."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        PrimaryButton("Got it", onDismiss, Modifier.fillMaxWidth())
    }
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onExitApp: () -> Unit,
) {
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    GlassDialog(onDismiss) {
        Text("SETTINGS", style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
        Spacer(Modifier.height(16.dp))
        SettingSwitchRow(Icons.Filled.MusicNote, "Sound effects", "Line, box and victory sounds", settings.soundEnabled, onSoundChange)
        SettingSwitchRow(Icons.Filled.Vibration, "Vibration", "Haptic feedback on every move", settings.vibrationEnabled, onVibrationChange)
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.GlassBorder))
        Spacer(Modifier.height(20.dp))
        SectionLabel("About")
        Spacer(Modifier.height(12.dp))
        LogoMark(Modifier.size(56.dp))
        Spacer(Modifier.height(6.dp))
        Text(AppInfo.APP_NAME, style = MaterialTheme.typography.titleLarge, color = Palette.TextPrimary, fontWeight = FontWeight.Bold)
        Text(
            "Version ${AppInfo.versionName} (build ${AppInfo.versionCode})",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
        )
        Spacer(Modifier.height(16.dp))
        BrandFooter()
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Done", onDismiss, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            "Exit game",
            { confirmExit = true },
            Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Filled.ExitToApp,
            accent = Color(0xFFFF5470),
        )
    }
    if (confirmExit) {
        ConfirmDialog(
            title = "Exit 1992 Games?",
            message = "The app closes completely. Unfinished games are saved — tap Continue next time.",
            confirmText = "Exit",
            onConfirm = onExitApp,
            onDismiss = { confirmExit = false },
        )
    }
}

/** Board-size picker used by the winner screen's "Change board size". */
@Composable
fun BoardSizeDialog(current: Int, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(current) }
    GlassDialog(onDismiss) {
        Text("BOARD SIZE", style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
        Spacer(Modifier.height(18.dp))
        BoardSizeSelector(selected, onSelect = { selected = it })
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Cancel", onDismiss, Modifier.weight(1f))
            PrimaryButton("Start", { onStart(selected) }, Modifier.weight(1f))
        }
    }
}

@Composable
fun BoardSizeSelector(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameEngine.SUPPORTED_SIZES.forEach { n ->
                val isSelected = n == selected
                val bg by animateColorAsState(
                    if (isSelected) Palette.ElectricBlue.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                    label = "sizeBg",
                )
                val border by animateColorAsState(
                    if (isSelected) Palette.ElectricBlue else Color.White.copy(alpha = 0.10f),
                    label = "sizeBorder",
                )
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(shape)
                        .background(bg)
                        .border(1.dp, border, shape)
                        .clickable { onSelect(n) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$n×$n",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Palette.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val label = when (selected) {
            3 -> "Quick"
            4 -> "Classic"
            5 -> "Standard"
            6 -> "Long"
            else -> "Epic"
        }
        Text(
            "$label · ${selected * selected} boxes · ${2 * selected * (selected + 1)} lines",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
        )
    }
}

@Composable
fun SosSizeSelector(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Sos.SIZES.forEach { n ->
                val isSelected = n == selected
                val bg by animateColorAsState(
                    if (isSelected) Palette.Violet.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                    label = "sizeBg",
                )
                val border by animateColorAsState(
                    if (isSelected) Palette.Violet else Color.White.copy(alpha = 0.10f),
                    label = "sizeBorder",
                )
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(shape)
                        .background(bg)
                        .border(1.dp, border, shape)
                        .clickable { onSelect(n) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$n×$n",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Palette.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val label = when (selected) {
            5 -> "Quick"
            6 -> "Classic"
            7 -> "Long"
            else -> "Epic"
        }
        Text(
            "$label · ${selected * selected} squares to fill",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
        )
    }
}
