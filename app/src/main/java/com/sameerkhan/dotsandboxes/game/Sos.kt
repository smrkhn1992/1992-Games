package com.sameerkhan.dotsandboxes.game

/** A scored S-O-S: from the first S to the last S, owned by the player who completed it. */
data class SosLine(val from: Int, val to: Int, val player: Int)

/** One placed letter and the SOS lines it completed. */
data class SosMove(val cell: Int, val letter: Char, val player: Int, val lines: List<SosLine>)

/**
 * Immutable SOS game snapshot. Players take turns writing S or O in an empty square.
 * Completing S-O-S in a line (across, down or diagonally) scores 1 point per SOS and the
 * same player goes again. When the grid is full, the most points wins.
 */
data class SosState(
    val size: Int,
    val playerCount: Int,
    val cells: List<Char?> = List(size * size) { null },
    val lines: List<SosLine> = emptyList(),
    val currentPlayer: Int = 0,
    val startingPlayer: Int = 0,
    val history: List<SosMove> = emptyList(),
) {
    val totalCells: Int get() = size * size
    val filled: Int get() = history.size
    val isOver: Boolean get() = filled == totalCells
    val lastMove: SosMove? get() = history.lastOrNull()

    fun score(player: Int): Int = lines.count { it.player == player }
    fun lettersPlaced(player: Int): Int = history.count { it.player == player }

    /** Seats with the top score once the grid is full (several = shared win). */
    val winners: List<Int>
        get() {
            if (!isOver) return emptyList()
            val best = (0 until playerCount).maxOf { score(it) }
            return (0 until playerCount).filter { score(it) == best }
        }

    /** Seats ordered by score (highest first), ties keep seat order. */
    val ranking: List<Int> get() = (0 until playerCount).sortedByDescending { score(it) }

    /** 1-based rank; tied scores share a rank. */
    fun rank(player: Int): Int = 1 + (0 until playerCount).count { score(it) > score(player) }
}

object Sos {
    val SIZES = listOf(5, 6, 7, 8)
    const val DEFAULT_SIZE = 6
    const val MIN_PLAYERS = 2
    const val MAX_PLAYERS = 4

    private val ALL_DIRECTIONS = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1, 0 to -1, -1 to 0, -1 to -1, -1 to 1)
    private val HALF_DIRECTIONS = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)

    fun newGame(size: Int = DEFAULT_SIZE, playerCount: Int = 2, startingPlayer: Int = 0): SosState {
        require(size in SIZES) { "Unsupported SOS size $size" }
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) { "Unsupported player count $playerCount" }
        val start = startingPlayer.coerceIn(0, playerCount - 1)
        return SosState(size = size, playerCount = playerCount, currentPlayer = start, startingPlayer = start)
    }

    /** Places [letter] ('S' or 'O') in [cell]. Returns null for a taken / invalid cell or a finished game. */
    fun play(state: SosState, cell: Int, letter: Char): SosState? {
        if (state.isOver || cell !in 0 until state.totalCells || state.cells[cell] != null) return null
        val l = letter.uppercaseChar()
        if (l != 'S' && l != 'O') return null

        val cells = state.cells.toMutableList().also { it[cell] = l }
        val player = state.currentPlayer
        val found = findSos(cells, state.size, cell).map { (a, b) -> SosLine(a, b, player) }
        val move = SosMove(cell, l, player, found)
        val next = state.copy(
            cells = cells,
            lines = state.lines + found,
            history = state.history + move,
        )
        if (next.isOver) return next
        // Scoring earns another turn; otherwise the next seat plays.
        return next.copy(currentPlayer = if (found.isNotEmpty()) player else (player + 1) % state.playerCount)
    }

    /** Every S-O-S that passes through [cell], as (first S, last S) index pairs with first < last. */
    fun findSos(cells: List<Char?>, size: Int, cell: Int): List<Pair<Int, Int>> {
        val row = cell / size
        val col = cell % size
        fun at(r: Int, c: Int): Char? = if (r in 0 until size && c in 0 until size) cells[r * size + c] else null
        fun idx(r: Int, c: Int) = r * size + c
        val result = mutableListOf<Pair<Int, Int>>()
        when (cells[cell]) {
            'O' -> HALF_DIRECTIONS.forEach { (dr, dc) ->
                if (at(row - dr, col - dc) == 'S' && at(row + dr, col + dc) == 'S') {
                    val a = idx(row - dr, col - dc)
                    val b = idx(row + dr, col + dc)
                    result += minOf(a, b) to maxOf(a, b)
                }
            }
            'S' -> ALL_DIRECTIONS.forEach { (dr, dc) ->
                if (at(row + dr, col + dc) == 'O' && at(row + 2 * dr, col + 2 * dc) == 'S') {
                    val b = idx(row + 2 * dr, col + 2 * dc)
                    result += minOf(cell, b) to maxOf(cell, b)
                }
            }
        }
        return result
    }
}
