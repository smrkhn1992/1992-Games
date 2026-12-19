package com.sameerkhan.dotsandboxes.game

import kotlin.random.Random

/** How strong the computer opponent plays. */
enum class CpuLevel(val title: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
}

/**
 * The computer opponent for all three games. It always plays seat [SEAT] (Player 2) and only
 * picks a move: the caller applies it through the normal rules engine, exactly like a tap.
 *
 *  * Easy   — often misses chances and plays loose moves.
 *  * Medium — takes what it can and avoids handing out points, with the odd slip.
 *  * Hard   — never slips; Dots & Boxes adds the "double-cross" to keep control of long chains,
 *             Tic-Tac-Toe plays perfectly.
 */
object ComputerPlayer {
    const val SEAT = 1

    // ── Dots & Boxes ─────────────────────────────────────────

    fun dotsMove(state: GameState, level: CpuLevel, random: Random = Random.Default): Edge? {
        val all = GameEngine.allEdges(state.size)
        val free = all.filter { GameEngine.isAvailable(state, it) }
        if (free.isEmpty()) return null
        val captures = free.filter { closes(state, it) > 0 }
        val safe = free.filter { closes(state, it) == 0 && !opensBox(state, it) }

        if (level == CpuLevel.EASY) {
            if (captures.isNotEmpty() && random.nextInt(100) < 60) return captures.random(random)
            if (safe.isNotEmpty() && random.nextBoolean()) return safe.random(random)
            return free.random(random)
        }

        if (captures.isNotEmpty()) {
            if (level == CpuLevel.HARD) {
                // Take everything else first; the last two boxes of a chain may be worth handing back.
                val plain = captures.filter { dominoEnd(state, it) == null }
                if (plain.isNotEmpty()) return plain.maxBy { closes(state, it) }
                if (safe.isEmpty() && captures.size == 1) {
                    val end = dominoEnd(state, captures[0])
                    val leftAfter = state.totalBoxes - state.boxes.size - 2
                    if (end != null && leftAfter >= DOUBLE_CROSS_MIN_LEFT) return end
                }
            }
            return captures.maxBy { closes(state, it) }
        }

        if (safe.isNotEmpty() && (level == CpuLevel.HARD || random.nextInt(100) >= MEDIUM_SLIP_PERCENT)) {
            return safe.random(random)
        }
        if (safe.isNotEmpty()) return free.random(random)
        // Every move hands out boxes: open the smallest chain.
        return free.shuffled(random).minBy { giveaway(state, it, all) }
    }

    /** How many boxes drawing [edge] would close right now. */
    private fun closes(state: GameState, edge: Edge): Int =
        GameEngine.adjacentBoxes(state.size, edge).count { box ->
            box !in state.boxes && GameEngine.edgesOf(box).count { it in state.lines } == 3
        }

    /** True when drawing [edge] leaves a box with three sides for the next player. */
    private fun opensBox(state: GameState, edge: Edge): Boolean =
        GameEngine.adjacentBoxes(state.size, edge).any { box ->
            box !in state.boxes && GameEngine.edgesOf(box).count { it in state.lines } == 2
        }

    private fun sides(state: GameState, box: Box): Int = GameEngine.edgesOf(box).count { it in state.lines }

    /**
     * If [capture] closes one box whose neighbour across it is the last box of a two-box chain,
     * returns that neighbour's far side. Drawing it instead hands both boxes over with one line,
     * so the opponent must then open the next chain (the double-cross).
     */
    private fun dominoEnd(state: GameState, capture: Edge): Edge? {
        val boxes = GameEngine.adjacentBoxes(state.size, capture).filter { it !in state.boxes }
        if (boxes.size != 2) return null
        val partner = boxes.firstOrNull { sides(state, it) == 2 } ?: return null
        if (boxes.none { it != partner && sides(state, it) == 3 }) return null
        val far = GameEngine.edgesOf(partner).singleOrNull { it != capture && it !in state.lines } ?: return null
        val beyond = GameEngine.adjacentBoxes(state.size, far).filter { it != partner && it !in state.boxes }
        // The chain must really end here: the far side may not feed a further box.
        if (beyond.any { sides(state, it) >= 2 }) return null
        return far
    }

    /** Boxes the opponent could grab in a row if we drew [edge]. */
    private fun giveaway(state: GameState, edge: Edge, all: List<Edge>): Int {
        var s = (GameEngine.play(state, edge) as? MoveResult.Applied)?.state ?: return Int.MAX_VALUE
        var taken = 0
        while (true) {
            val grab = all.firstOrNull { GameEngine.isAvailable(s, it) && closes(s, it) > 0 } ?: break
            val r = GameEngine.play(s, grab) as MoveResult.Applied
            taken += r.move.completedBoxes.size
            s = r.state
        }
        return taken
    }

    // ── Tic-Tac-Toe ──────────────────────────────────────────

    fun tttMove(state: TicTacToeState, level: CpuLevel, random: Random = Random.Default): Int? {
        if (state.isOver) return null
        val empty = (0 until TicTacToe.CELLS).filter { state.cells[it] == null }
        if (empty.isEmpty()) return null
        val me = state.currentPlayer
        val them = 1 - me
        fun winningCell(player: Int) = empty.filter { completesLine(state.cells, it, player) }.randomOrNull(random)

        return when (level) {
            CpuLevel.EASY ->
                (if (random.nextBoolean()) winningCell(me) else null) ?: empty.random(random)
            CpuLevel.MEDIUM ->
                winningCell(me) ?: winningCell(them)
                    ?: (if (4 in empty && random.nextBoolean()) 4 else empty.random(random))
            CpuLevel.HARD -> {
                // On an empty grid every opening is equal for perfect play; vary it.
                if (empty.size == TicTacToe.CELLS) return listOf(0, 2, 4, 6, 8).random(random)
                val cells = IntArray(TicTacToe.CELLS) { state.cells[it] ?: -1 }
                val scored = empty.map { c ->
                    cells[c] = me
                    val v = -negamax(cells, them, 1)
                    cells[c] = -1
                    c to v
                }
                val best = scored.maxOf { it.second }
                scored.filter { it.second == best }.random(random).first
            }
        }
    }

    private fun completesLine(cells: List<Int?>, cell: Int, player: Int): Boolean =
        TicTacToe.WIN_LINES.any { line -> cell in line && line.all { it == cell || cells[it] == player } }

    /** Score for [toMove]: a win counts more the sooner it comes. */
    private fun negamax(cells: IntArray, toMove: Int, depth: Int): Int {
        val last = 1 - toMove
        if (TicTacToe.WIN_LINES.any { l -> l.all { cells[it] == last } }) return -(10 - depth)
        if (cells.none { it == -1 }) return 0
        var best = Int.MIN_VALUE
        for (c in cells.indices) {
            if (cells[c] != -1) continue
            cells[c] = toMove
            best = maxOf(best, -negamax(cells, last, depth + 1))
            cells[c] = -1
        }
        return best
    }

    // ── SOS ──────────────────────────────────────────────────

    /** A cell and the letter to write there. */
    data class SosChoice(val cell: Int, val letter: Char)

    fun sosMove(state: SosState, level: CpuLevel, random: Random = Random.Default): SosChoice? {
        if (state.isOver) return null
        val options = state.cells.indices
            .filter { state.cells[it] == null }
            .flatMap { c -> listOf(SosChoice(c, 'S'), SosChoice(c, 'O')) }
        if (options.isEmpty()) return null
        val cells = state.cells.toMutableList()
        fun gain(o: SosChoice): Int {
            cells[o.cell] = o.letter
            val n = Sos.findSos(cells, state.size, o.cell).size
            cells[o.cell] = null
            return n
        }
        /** The most the next player could score straight after [o]. */
        fun threat(o: SosChoice): Int {
            cells[o.cell] = o.letter
            var worst = 0
            for (c in cells.indices) {
                if (cells[c] != null) continue
                for (l in LETTERS) {
                    cells[c] = l
                    worst = maxOf(worst, Sos.findSos(cells, state.size, c).size)
                    cells[c] = null
                }
            }
            cells[o.cell] = null
            return worst
        }

        val gains = options.associateWith { gain(it) }
        val bestGain = gains.values.max()
        val scoring = options.filter { gains[it] == bestGain && bestGain > 0 }

        if (level == CpuLevel.EASY) {
            return if (scoring.isNotEmpty() && random.nextBoolean()) scoring.random(random) else options.random(random)
        }
        // Scoring earns another turn, so take the biggest score first.
        if (scoring.isNotEmpty()) return scoring.random(random)
        if (level == CpuLevel.MEDIUM && random.nextInt(100) < MEDIUM_SLIP_PERCENT) return options.random(random)
        val shuffled = options.shuffled(random)
        val threats = shuffled.associateWith { threat(it) }
        return shuffled.minBy { threats.getValue(it) }
    }

    private val LETTERS = charArrayOf('S', 'O')

    /** Hard only hands back a chain's last two boxes when at least this many boxes are still open after it. */
    private const val DOUBLE_CROSS_MIN_LEFT = 3

    /** How often Medium plays a careless move when a careful one exists. */
    private const val MEDIUM_SLIP_PERCENT = 15
}
