package com.sameerkhan.dotsandboxes.data

/** On-device storage the game uses. [PreferencesStore] is the real one; tests use an in-memory fake. */
interface GameStore {
    fun loadPlayers(): List<PlayerProfile>
    fun savePlayers(players: List<PlayerProfile>)
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)

    /** A saved unfinished game (see game.SavedGames), or null. */
    fun loadGame(key: String): String?

    /** Saves [value] under [key]; null deletes it. */
    fun saveGame(key: String, value: String?)
}
