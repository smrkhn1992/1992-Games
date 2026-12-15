package com.sameerkhan.dotsandboxes.game

/**
 * TIC-TAC-TOE (X & O) for two players on a 3×3 grid.
 *
 * Player 1 (seat 0) is always X and Player 2 (seat 1) is always O; who opens alternates
 * between rounds. Three in a row — across, down or diagonally — wins; a full grid is a draw.
 * Cells are numbered 0..8 left-to-right, top-to-bottom.
 */
data class TicTacToeState(
    /** Owner of each cell: 0 (X), 1 (O) or null when empty. */
    val cells: List<Int?> = List(TicTacToe.CELLS) { null },
    val currentPlayer: Int,
    val startingPlayer: Int,
    /** Cells in the order they were played. */
    val history: List<Int> = emptyList(),
) {
    /** The three cells of the winning row, or null. */
    val winLine: List<Int>?
        get() = TicTacToe.WIN_LINES.firstOrNull { line ->
            val owner = cells[line[0]]
            owner != null && line.all { cells[it] == owner }
        }

    val winner: Int? get() = winLine?.let { cells[it[0]] }
    val isDraw: Boolean get() = winner == null && cells.all { it != null }
    val isOver: Boolean get() = winner != null || isDraw
    val lastCell: Int? get() = history.lastOrNull()

    fun marks(player: Int): Int = cells.count { it == player }
}

object TicTacToe {
    const val CELLS = 9

    val WIN_LINES: List<List<Int>> = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), // rows
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8), // columns
        listOf(0, 4, 8), listOf(2, 4, 6), // diagonals
    )

    /** "X" for Player 1, "O" for Player 2. */
    fun mark(player: Int): String = if (player == 0) "X" else "O"

    fun newGame(startingPlayer: Int = 0): TicTacToeState {
        require(startingPlayer in 0..1) { "Starting player must be 0 or 1" }
        return TicTacToeState(currentPlayer = startingPlayer, startingPlayer = startingPlayer)
    }

    /** Places the current player's mark, or returns null if the cell is taken / invalid / game over. */
    fun play(state: TicTacToeState, cell: Int): TicTacToeState? {
        if (state.isOver || cell !in 0 until CELLS || state.cells[cell] != null) return null
        val cells = state.cells.toMutableList().also { it[cell] = state.currentPlayer }
        val next = state.copy(cells = cells, history = state.history + cell)
        return if (next.isOver) next else next.copy(currentPlayer = 1 - state.currentPlayer)
    }
}
