package com.sameerkhan.dotsandboxes.game

/** Orientation of a line segment joining two neighbouring dots. */
enum class Orientation { HORIZONTAL, VERTICAL }

/**
 * A line on the board. Coordinates are dot coordinates (row, col) of the line's
 * top/left end-point.
 *
 *  * HORIZONTAL joins dot (row, col) → (row, col + 1); row ∈ 0..size, col ∈ 0 until size
 *  * VERTICAL   joins dot (row, col) → (row + 1, col); row ∈ 0 until size, col ∈ 0..size
 */
data class Edge(val orientation: Orientation, val row: Int, val col: Int)

/** A box addressed by the dot at its top-left corner. */
data class Box(val row: Int, val col: Int)

/** One played move: who drew which line, and which boxes that line closed. */
data class Move(val edge: Edge, val player: Int, val completedBoxes: List<Box>)

/**
 * Immutable snapshot of a game. Every move produces a new snapshot.
 *
 * @param size number of boxes per side (a 4 × 4 board has 5 × 5 dots).
 * @param playerCount 2 to 4 players, seated 0 until playerCount and playing in that order.
 * @param lines every drawn line → the player who drew it.
 * @param boxes every claimed box → its owner.
 */
data class GameState(
    val size: Int,
    val playerCount: Int = 2,
    val lines: Map<Edge, Int> = emptyMap(),
    val boxes: Map<Box, Int> = emptyMap(),
    val currentPlayer: Int = 0,
    val startingPlayer: Int = 0,
    val history: List<Move> = emptyList(),
) {
    val totalBoxes: Int get() = size * size
    val totalLines: Int get() = 2 * size * (size + 1)
    val isOver: Boolean get() = boxes.size == totalBoxes
    val lastMove: Move? get() = history.lastOrNull()
    val players: IntRange get() = 0 until playerCount

    /** Boxes claimed by [player]. */
    fun score(player: Int): Int = boxes.values.count { it == player }

    /** Lines drawn by [player]. */
    fun linesDrawn(player: Int): Int = lines.values.count { it == player }

    /** Everyone with the top score once the game is over (more than one = a shared win); empty while running. */
    val winners: List<Int>
        get() {
            if (!isOver) return emptyList()
            val best = players.maxOf { score(it) }
            return players.filter { score(it) == best }
        }

    val isDraw: Boolean get() = winners.size > 1

    /** Players by score, highest first; equal scores keep seat order. */
    val ranking: List<Int> get() = players.sortedByDescending { score(it) }

    /** Standing position (1 = first); tied scores share a position. */
    fun rank(player: Int): Int = 1 + players.count { score(it) > score(player) }
}

sealed interface MoveResult {
    data class Applied(val state: GameState, val move: Move) : MoveResult
    data object Rejected : MoveResult
}

/** Pure, side-effect free rules of Dots & Boxes for 2–4 players. */
object GameEngine {

    val SUPPORTED_SIZES = listOf(3, 4, 5, 6, 8)
    const val MIN_PLAYERS = 2
    const val MAX_PLAYERS = 4

    fun newGame(size: Int, playerCount: Int = 2, startingPlayer: Int = 0): GameState {
        require(size in 1..12) { "Unsupported board size $size" }
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) { "Unsupported player count $playerCount" }
        require(startingPlayer in 0 until playerCount) { "Starting player out of range" }
        return GameState(
            size = size,
            playerCount = playerCount,
            currentPlayer = startingPlayer,
            startingPlayer = startingPlayer,
        )
    }

    fun isInBounds(size: Int, edge: Edge): Boolean = when (edge.orientation) {
        Orientation.HORIZONTAL -> edge.row in 0..size && edge.col in 0 until size
        Orientation.VERTICAL -> edge.row in 0 until size && edge.col in 0..size
    }

    /** A line can be drawn if it is on the board, not drawn yet, and the game is still running. */
    fun isAvailable(state: GameState, edge: Edge): Boolean =
        !state.isOver && isInBounds(state.size, edge) && edge !in state.lines

    /** The four sides of a box. */
    fun edgesOf(box: Box): List<Edge> = listOf(
        Edge(Orientation.HORIZONTAL, box.row, box.col),
        Edge(Orientation.HORIZONTAL, box.row + 1, box.col),
        Edge(Orientation.VERTICAL, box.row, box.col),
        Edge(Orientation.VERTICAL, box.row, box.col + 1),
    )

    /** The one or two boxes that share [edge] as a side. */
    fun adjacentBoxes(size: Int, edge: Edge): List<Box> = buildList {
        when (edge.orientation) {
            Orientation.HORIZONTAL -> {
                if (edge.row > 0) add(Box(edge.row - 1, edge.col))
                if (edge.row < size) add(Box(edge.row, edge.col))
            }
            Orientation.VERTICAL -> {
                if (edge.col > 0) add(Box(edge.row, edge.col - 1))
                if (edge.col < size) add(Box(edge.row, edge.col))
            }
        }
    }

    fun allEdges(size: Int): List<Edge> = buildList {
        for (r in 0..size) for (c in 0 until size) add(Edge(Orientation.HORIZONTAL, r, c))
        for (r in 0 until size) for (c in 0..size) add(Edge(Orientation.VERTICAL, r, c))
    }

    /**
     * Draws [edge] for the current player.
     * Closing one or two boxes awards them to the player, who then moves again;
     * otherwise the turn passes to the next player in seat order.
     */
    fun play(state: GameState, edge: Edge): MoveResult {
        if (!isAvailable(state, edge)) return MoveResult.Rejected

        val player = state.currentPlayer
        val lines = state.lines + (edge to player)
        val completed = adjacentBoxes(state.size, edge).filter { box ->
            box !in state.boxes && edgesOf(box).all { it in lines }
        }
        val boxes = if (completed.isEmpty()) state.boxes else state.boxes + completed.associateWith { player }
        val nextPlayer = if (completed.isEmpty()) (player + 1) % state.playerCount else player
        val move = Move(edge, player, completed)

        return MoveResult.Applied(
            state = state.copy(
                lines = lines,
                boxes = boxes,
                currentPlayer = nextPlayer,
                history = state.history + move,
            ),
            move = move,
        )
    }

    /** Reverses the last move exactly (used by tests to verify every move is reversible). */
    fun undo(state: GameState): GameState {
        val move = state.history.lastOrNull() ?: return state
        return state.copy(
            lines = state.lines - move.edge,
            boxes = state.boxes - move.completedBoxes.toSet(),
            currentPlayer = move.player,
            history = state.history.dropLast(1),
        )
    }
}

/** Formats durations as m:ss (or h:mm:ss), independent of the phone's locale. */
object TimeFormat {
    fun clock(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L)) / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        val ss = s.toString().padStart(2, '0')
        return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$ss" else "$m:$ss"
    }
}
