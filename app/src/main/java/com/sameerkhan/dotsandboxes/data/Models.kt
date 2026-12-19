package com.sameerkhan.dotsandboxes.data

import com.sameerkhan.dotsandboxes.BuildConfig
import com.sameerkhan.dotsandboxes.game.CpuLevel
import com.sameerkhan.dotsandboxes.game.GameEngine
import com.sameerkhan.dotsandboxes.game.Sos

data class PlayerProfile(
    val name: String,
    val initial: String,
    val colorIndex: Int,
) {
    companion object {
        const val MAX_NAME_LENGTH = 14

        fun sanitizeName(raw: String): String =
            raw.replace("\n", " ").take(MAX_NAME_LENGTH)

        /** One or two letters/digits, upper-case. */
        fun sanitizeInitial(raw: String): String =
            raw.filter { it.isLetterOrDigit() }.take(2).uppercase()

        /** "Sameer Khan" → "SK", "Alex" → "A". */
        fun initialFromName(name: String): String =
            sanitizeInitial(
                name.trim().split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                    .take(2)
                    .mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
                    .joinToString(""),
            )
    }
}

/** One profile per seat; games use the first `playerCount` of them. */
val DefaultPlayers = listOf(
    PlayerProfile(name = "Player 1", initial = "P1", colorIndex = 0), // Electric Blue
    PlayerProfile(name = "Player 2", initial = "P2", colorIndex = 1), // Vibrant Orange
    PlayerProfile(name = "Player 3", initial = "P3", colorIndex = 2), // Neon Pink
    PlayerProfile(name = "Player 4", initial = "P4", colorIndex = 3), // Emerald
)

/** How the computer opponent appears in a game: Player 2's colour, its own name. */
fun computerProfile(seatColor: Int) = PlayerProfile(name = "Computer", initial = "AI", colorIndex = seatColor)

/** The games on the home screen. */
enum class GameType(val title: String) {
    DOTS_AND_BOXES("Dots & Boxes"),
    TIC_TAC_TOE("Tic-Tac-Toe"),
    SOS("SOS"),
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val boardSize: Int = 4,
    val playerCount: Int = GameEngine.MAX_PLAYERS,
    val game: GameType = GameType.DOTS_AND_BOXES,
    val sosSize: Int = Sos.DEFAULT_SIZE,
    /** Play against the computer (it takes Player 2) instead of pass & play. */
    val vsComputer: Boolean = false,
    val cpuLevel: CpuLevel = CpuLevel.MEDIUM,
)

/** Brand & version information shown in the app. The version comes from app/build.gradle.kts. */
object AppInfo {
    const val APP_NAME = "1992 Games"
    const val DESIGNER = "Sameer Khan"
    val versionName: String = BuildConfig.VERSION_NAME
    val versionCode: Int = BuildConfig.VERSION_CODE
}
