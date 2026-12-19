package com.sameerkhan.dotsandboxes.game

/**
 * Compact text saves for unfinished games, so a game survives Android closing the app.
 *
 * A save holds only the setup and the moves; loading replays the moves through the rules
 * engine, so a damaged or tampered save is rejected (null) instead of producing a broken board.
 */
object SavedGames {

    // ── Dots & Boxes: "D1;size;players;start;H.r.c,V.r.c,…" ──

    fun encodeDots(state: GameState): String =
        listOf("D1", state.size, state.playerCount, state.startingPlayer).joinToString(";") + ";" +
            state.history.joinToString(",") { m ->
                val o = if (m.edge.orientation == Orientation.HORIZONTAL) "H" else "V"
                "$o.${m.edge.row}.${m.edge.col}"
            }

    fun decodeDots(text: String?): GameState? = runCatching {
        val parts = text!!.split(";")
        require(parts.size == 5 && parts[0] == "D1")
        var state = GameEngine.newGame(parts[1].toInt(), parts[2].toInt(), parts[3].toInt())
        for (token in parts[4].split(",").filter { it.isNotEmpty() }) {
            val (o, r, c) = token.split(".")
            val orientation = when (o) {
                "H" -> Orientation.HORIZONTAL
                "V" -> Orientation.VERTICAL
                else -> error("bad orientation")
            }
            state = (GameEngine.play(state, Edge(orientation, r.toInt(), c.toInt())) as MoveResult.Applied).state
        }
        state
    }.getOrNull()

    // ── Tic-Tac-Toe round + match score: "T1;start;winsX;winsO;draws;c,c,…" ──

    data class TicTacToeMatch(val state: TicTacToeState, val wins: List<Int>, val draws: Int)

    fun encodeTicTacToe(match: TicTacToeMatch): String =
        listOf("T1", match.state.startingPlayer, match.wins[0], match.wins[1], match.draws).joinToString(";") + ";" +
            match.state.history.joinToString(",")

    fun decodeTicTacToe(text: String?): TicTacToeMatch? = runCatching {
        val parts = text!!.split(";")
        require(parts.size == 6 && parts[0] == "T1")
        val wins = listOf(parts[2].toInt(), parts[3].toInt())
        val draws = parts[4].toInt()
        require(wins.all { it >= 0 } && draws >= 0)
        var state = TicTacToe.newGame(parts[1].toInt().also { require(it in 0..1) })
        for (token in parts[5].split(",").filter { it.isNotEmpty() }) {
            state = TicTacToe.play(state, token.toInt())!!
        }
        TicTacToeMatch(state, wins, draws)
    }.getOrNull()

    // ── SOS: "S1;size;players;start;12S,13O,…" ──

    fun encodeSos(state: SosState): String =
        listOf("S1", state.size, state.playerCount, state.startingPlayer).joinToString(";") + ";" +
            state.history.joinToString(",") { "${it.cell}${it.letter}" }

    fun decodeSos(text: String?): SosState? = runCatching {
        val parts = text!!.split(";")
        require(parts.size == 5 && parts[0] == "S1")
        var state = Sos.newGame(parts[1].toInt(), parts[2].toInt(), parts[3].toInt())
        for (token in parts[4].split(",").filter { it.isNotEmpty() }) {
            state = Sos.play(state, token.dropLast(1).toInt(), token.last())!!
        }
        state
    }.getOrNull()
}
