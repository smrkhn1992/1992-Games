package com.sameerkhan.dotsandboxes.data

import android.content.Context
import androidx.core.content.edit
import com.sameerkhan.dotsandboxes.game.CpuLevel
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Sos

/** Persists player profiles and settings between launches (all on-device, nothing leaves the phone). */
class PreferencesStore(context: Context) : GameStore {

    private val prefs = context.applicationContext
        .getSharedPreferences("dots_boxes_duo", Context.MODE_PRIVATE)

    override fun loadPlayers(): List<PlayerProfile> {
        val used = mutableSetOf<Int>()
        return DefaultPlayers.mapIndexed { i, d ->
            val name = prefs.getString("p${i}_name", d.name)?.takeIf { it.isNotBlank() } ?: d.name
            val initial = PlayerProfile.sanitizeInitial(prefs.getString("p${i}_initial", d.initial) ?: d.initial)
                .ifEmpty { d.initial }
            var color = prefs.getInt("p${i}_color", d.colorIndex).coerceIn(0, COLOR_COUNT - 1)
            // Never let two players share a colour.
            if (color in used) color = (0 until COLOR_COUNT).first { it !in used }
            used += color
            PlayerProfile(name, initial, color)
        }
    }

    override fun savePlayers(players: List<PlayerProfile>) {
        prefs.edit {
            players.forEachIndexed { i, p ->
                putString("p${i}_name", p.name)
                putString("p${i}_initial", p.initial)
                putInt("p${i}_color", p.colorIndex)
            }
        }
    }

    override fun loadSettings(): AppSettings {
        val size = prefs.getInt("board_size", 4)
        val count = prefs.getInt("player_count", GameEngine.MAX_PLAYERS)
        val sosSize = prefs.getInt("sos_size", Sos.DEFAULT_SIZE)
        return AppSettings(
            soundEnabled = prefs.getBoolean("sound", true),
            vibrationEnabled = prefs.getBoolean("vibration", true),
            boardSize = if (size in GameEngine.SUPPORTED_SIZES) size else 4,
            playerCount = count.coerceIn(GameEngine.MIN_PLAYERS, GameEngine.MAX_PLAYERS),
            game = GameType.entries.firstOrNull { it.name == prefs.getString("game", null) } ?: GameType.DOTS_AND_BOXES,
            sosSize = if (sosSize in Sos.SIZES) sosSize else Sos.DEFAULT_SIZE,
            vsComputer = prefs.getBoolean("vs_computer", false),
            cpuLevel = CpuLevel.entries.firstOrNull { it.name == prefs.getString("cpu_level", null) } ?: CpuLevel.MEDIUM,
        )
    }

    override fun saveSettings(settings: AppSettings) {
        prefs.edit {
            putBoolean("sound", settings.soundEnabled)
            putBoolean("vibration", settings.vibrationEnabled)
            putInt("board_size", settings.boardSize)
            putInt("player_count", settings.playerCount)
            putString("game", settings.game.name)
            putInt("sos_size", settings.sosSize)
            putBoolean("vs_computer", settings.vsComputer)
            putString("cpu_level", settings.cpuLevel.name)
        }
    }

    override fun loadGame(key: String): String? = prefs.getString("save_$key", null)

    override fun saveGame(key: String, value: String?) {
        prefs.edit {
            if (value == null) remove("save_$key") else putString("save_$key", value)
        }
    }

    companion object {
        /** Must match the number of entries in ui.theme.PlayerColors. */
        const val COLOR_COUNT = 8
    }
}
