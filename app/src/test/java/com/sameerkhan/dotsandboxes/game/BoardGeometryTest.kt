package com.sameerkhan.dotsandboxes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoardGeometryTest {

    private fun h(r: Int, c: Int) = Edge(Orientation.HORIZONTAL, r, c)
    private fun v(r: Int, c: Int) = Edge(Orientation.VERTICAL, r, c)

    @Test
    fun tapsNearLinesPickThatLine() {
        assertEquals(h(0, 0), BoardGeometry.nearestEdge(3, 0.5f, 0.05f))
        assertEquals(v(0, 0), BoardGeometry.nearestEdge(3, 0.03f, 0.5f))
        assertEquals(v(2, 3), BoardGeometry.nearestEdge(3, 3.0f, 2.5f))
        assertEquals(h(3, 2), BoardGeometry.nearestEdge(3, 2.5f, 3.1f))
        assertEquals(h(1, 1), BoardGeometry.nearestEdge(4, 1.6f, 0.75f))
    }

    @Test
    fun boxCentresAndFarTapsAreIgnored() {
        assertNull(BoardGeometry.nearestEdge(3, 0.5f, 0.5f))
        assertNull(BoardGeometry.nearestEdge(8, 4.5f, 6.5f))
        assertNull(BoardGeometry.nearestEdge(3, -1f, -1f))
        assertNull(BoardGeometry.nearestEdge(3, 5f, 1f))
        assertNull(BoardGeometry.nearestEdge(3, Float.NaN, 1f))
    }

    @Test
    fun everyLineMidpointMapsToItself() {
        for (n in GameEngine.SUPPORTED_SIZES) {
            for (edge in GameEngine.allEdges(n)) {
                val (x, y) = when (edge.orientation) {
                    Orientation.HORIZONTAL -> edge.col + 0.5f to edge.row.toFloat()
                    Orientation.VERTICAL -> edge.col.toFloat() to edge.row + 0.5f
                }
                assertEquals(edge, BoardGeometry.nearestEdge(n, x, y))
            }
        }
    }
}
