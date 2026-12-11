package com.example.game

import androidx.compose.ui.geometry.Offset

object MillsBoardTopology {
  const val VERTEX_COUNT = 24

  // Normalized [0f..1f] coordinates for all 24 board intersections
  val vertexOffsets: List<Offset> =
    listOf(
      // Outer ring (0..7)
      Offset(0.08f, 0.08f), // 0: Top-Left
      Offset(0.50f, 0.08f), // 1: Top-Mid
      Offset(0.92f, 0.08f), // 2: Top-Right
      Offset(0.92f, 0.50f), // 3: Right-Mid
      Offset(0.92f, 0.92f), // 4: Bottom-Right
      Offset(0.50f, 0.92f), // 5: Bottom-Mid
      Offset(0.08f, 0.92f), // 6: Bottom-Left
      Offset(0.08f, 0.50f), // 7: Left-Mid
      // Middle ring (8..15)
      Offset(0.22f, 0.22f), // 8
      Offset(0.50f, 0.22f), // 9
      Offset(0.78f, 0.22f), // 10
      Offset(0.78f, 0.50f), // 11
      Offset(0.78f, 0.78f), // 12
      Offset(0.50f, 0.78f), // 13
      Offset(0.22f, 0.78f), // 14
      Offset(0.22f, 0.50f), // 15
      // Inner ring (16..23)
      Offset(0.36f, 0.36f), // 16
      Offset(0.50f, 0.36f), // 17
      Offset(0.64f, 0.36f), // 18
      Offset(0.64f, 0.50f), // 19
      Offset(0.64f, 0.64f), // 20
      Offset(0.50f, 0.64f), // 21
      Offset(0.36f, 0.64f), // 22
      Offset(0.36f, 0.50f), // 23
    )

  val adjacency: Array<IntArray> =
    arrayOf(
      intArrayOf(1, 7), // 0
      intArrayOf(0, 2, 9), // 1
      intArrayOf(1, 3), // 2
      intArrayOf(2, 4, 11), // 3
      intArrayOf(3, 5), // 4
      intArrayOf(4, 6, 13), // 5
      intArrayOf(5, 7), // 6
      intArrayOf(6, 0, 15), // 7
      intArrayOf(9, 15), // 8
      intArrayOf(8, 10, 1, 17), // 9
      intArrayOf(9, 11), // 10
      intArrayOf(10, 12, 3, 19), // 11
      intArrayOf(11, 13), // 12
      intArrayOf(12, 14, 5, 21), // 13
      intArrayOf(13, 15), // 14
      intArrayOf(14, 8, 7, 23), // 15
      intArrayOf(17, 23), // 16
      intArrayOf(16, 18, 9), // 17
      intArrayOf(17, 19), // 18
      intArrayOf(18, 20, 11), // 19
      intArrayOf(19, 21), // 20
      intArrayOf(20, 22, 13), // 21
      intArrayOf(21, 23), // 22
      intArrayOf(22, 16, 15), // 23
    )

  // Unique edges for drawing the board lines
  val edges: List<Pair<Int, Int>> = buildList {
    for (u in 0 until VERTEX_COUNT) {
      for (v in adjacency[u]) {
        if (u < v) add(u to v)
      }
    }
  }

  // All 16 possible 3-in-a-row mills
  val allMills: List<IntArray> =
    listOf(
      // Outer square
      intArrayOf(0, 1, 2),
      intArrayOf(2, 3, 4),
      intArrayOf(4, 5, 6),
      intArrayOf(6, 7, 0),
      // Middle square
      intArrayOf(8, 9, 10),
      intArrayOf(10, 11, 12),
      intArrayOf(12, 13, 14),
      intArrayOf(14, 15, 8),
      // Inner square
      intArrayOf(16, 17, 18),
      intArrayOf(18, 19, 20),
      intArrayOf(20, 21, 22),
      intArrayOf(22, 23, 16),
      // Radial spokes
      intArrayOf(1, 9, 17),
      intArrayOf(3, 11, 19),
      intArrayOf(5, 13, 21),
      intArrayOf(7, 15, 23),
    )

  val millsByVertex: Array<List<IntArray>> =
    Array(VERTEX_COUNT) { vertex -> allMills.filter { mill -> vertex in mill } }
}
