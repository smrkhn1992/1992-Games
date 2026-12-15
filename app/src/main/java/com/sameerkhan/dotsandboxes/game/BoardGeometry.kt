package com.sameerkhan.dotsandboxes.game

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Maps a touch point to a line. Coordinates are in "cell units": the top-left dot is
 * (0, 0) and neighbouring dots are 1 unit apart. Kept free of Android types so it can
 * be unit tested.
 */
object BoardGeometry {

    /** Max distance (in cells) between a tap and a line. Box centres (0.5 away) are a dead zone. */
    const val TOUCH_TOLERANCE = 0.42f

    fun nearestEdge(size: Int, x: Float, y: Float, tolerance: Float = TOUCH_TOLERANCE): Edge? {
        if (size <= 0 || x.isNaN() || y.isNaN()) return null

        val hRow = y.roundToInt().coerceIn(0, size)
        val hCol = floor(x).toInt().coerceIn(0, size - 1)
        val hDist = distanceToSegment(x, y, hCol.toFloat(), hRow.toFloat(), hCol + 1f, hRow.toFloat())

        val vCol = x.roundToInt().coerceIn(0, size)
        val vRow = floor(y).toInt().coerceIn(0, size - 1)
        val vDist = distanceToSegment(x, y, vCol.toFloat(), vRow.toFloat(), vCol.toFloat(), vRow + 1f)

        return if (hDist <= vDist) {
            if (hDist <= tolerance) Edge(Orientation.HORIZONTAL, hRow, hCol) else null
        } else {
            if (vDist <= tolerance) Edge(Orientation.VERTICAL, vRow, vCol) else null
        }
    }

    /** Distance from a point to an axis-aligned segment. */
    private fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = when {
            px < min(ax, bx) -> min(ax, bx) - px
            px > max(ax, bx) -> px - max(ax, bx)
            else -> 0f
        }
        val dy = when {
            py < min(ay, by) -> min(ay, by) - py
            py > max(ay, by) -> py - max(ay, by)
            else -> 0f
        }
        return sqrt(dx * dx + dy * dy)
    }
}
