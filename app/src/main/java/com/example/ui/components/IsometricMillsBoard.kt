package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.IvoryPieceEdge
import com.example.ui.theme.IvoryPieceHighlight
import com.example.ui.theme.LocalMillsBoardColors
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ObsidianPieceEdge
import com.example.ui.theme.ObsidianPieceHighlight

/**
 * Crisp 3D isometric wooden Nine Men's Morris board illustration with white & black pieces
 * and two floating accent pieces, matching the signature Mills home screen visual.
 */
@Composable
fun IsometricMillsBoard(modifier: Modifier = Modifier) {
  val boardColors = LocalMillsBoardColors.current
  val infiniteTransition = rememberInfiniteTransition(label = "iso_float")
  val floatOffset by
    infiniteTransition.animateFloat(
      initialValue = -3f,
      targetValue = 3f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "float_y",
    )

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    val cx = w * 0.50f
    val cy = h * 0.48f
    val rx = w * 0.36f
    val ry = h * 0.28f
    val slabDepth = h * 0.085f

    // Iso projection helper: u in [-1..1], v in [-1..1]
    fun iso(u: Float, v: Float): Offset =
      Offset(
        x = cx + (u - v) * rx * 0.62f,
        y = cy + (u + v) * ry * 0.56f,
      )

    val topCorner = iso(-1.12f, -1.12f)
    val rightCorner = iso(1.12f, -1.12f)
    val bottomCorner = iso(1.12f, 1.12f)
    val leftCorner = iso(-1.12f, 1.12f)

    // Soft ambient shadow under the wooden board
    val shadowPath =
      Path().apply {
        moveTo(leftCorner.x, leftCorner.y + slabDepth * 1.45f)
        lineTo(bottomCorner.x, bottomCorner.y + slabDepth * 1.55f)
        lineTo(rightCorner.x, rightCorner.y + slabDepth * 1.45f)
        lineTo(topCorner.x, topCorner.y + slabDepth * 1.35f)
        close()
      }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.28f))

    // Left-bottom 3D bevel face
    val leftFace =
      Path().apply {
        moveTo(leftCorner.x, leftCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y + slabDepth)
        lineTo(leftCorner.x, leftCorner.y + slabDepth)
        close()
      }
    drawPath(
      leftFace,
      brush = Brush.verticalGradient(listOf(boardColors.boardSurfaceBottom, boardColors.boardBorder)),
    )

    // Right-bottom 3D bevel face
    val rightFace =
      Path().apply {
        moveTo(bottomCorner.x, bottomCorner.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(rightCorner.x, rightCorner.y + slabDepth)
        lineTo(bottomCorner.x, bottomCorner.y + slabDepth)
        close()
      }
    drawPath(
      rightFace,
      brush = Brush.verticalGradient(listOf(boardColors.boardBorder, boardColors.nodeSocketFill)),
    )

    // Top wooden slab face
    val topFace =
      Path().apply {
        moveTo(topCorner.x, topCorner.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(leftCorner.x, leftCorner.y)
        close()
      }
    drawPath(
      topFace,
      brush =
        Brush.linearGradient(
          colors = listOf(boardColors.boardSurfaceTop, boardColors.boardSurfaceBottom, boardColors.boardSurfaceTop),
          start = topCorner,
          end = bottomCorner,
        ),
    )

    // Crisp rim highlight along front edges
    drawLine(
      color = boardColors.boardInnerFrame.copy(alpha = 0.85f),
      start = leftCorner,
      end = bottomCorner,
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = boardColors.boardInnerFrame.copy(alpha = 0.85f),
      start = bottomCorner,
      end = rightCorner,
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )

    // Draw the 3 concentric Nine Men's Morris squares + 4 spokes on top face
    val lineStroke = w * 0.0085f
    val rings = listOf(0.86f, 0.56f, 0.27f)
    for (r in rings) {
      val ringPath =
        Path().apply {
          val a = iso(-r, -r)
          val b = iso(r, -r)
          val c = iso(r, r)
          val d = iso(-r, r)
          moveTo(a.x, a.y)
          lineTo(b.x, b.y)
          lineTo(c.x, c.y)
          lineTo(d.x, d.y)
          close()
        }
      drawPath(
        ringPath,
        color = boardColors.lineColor,
        style = Stroke(width = lineStroke, join = StrokeJoin.Round),
      )
    }

    // 4 radial spokes connecting outer to inner square
    val spokePairs =
      listOf(
        iso(0f, -0.86f) to iso(0f, -0.27f),
        iso(0.86f, 0f) to iso(0.27f, 0f),
        iso(0f, 0.86f) to iso(0f, 0.27f),
        iso(-0.86f, 0f) to iso(-0.27f, 0f),
      )
    for ((p1, p2) in spokePairs) {
      drawLine(boardColors.lineColor, p1, p2, strokeWidth = lineStroke, cap = StrokeCap.Round)
    }

    // Place sample white and black discs on board intersections
    val pieceRx = w * 0.036f
    val pieceRy = pieceRx * 0.64f

    val whiteBoardSpots =
      listOf(
        iso(-0.86f, 0.86f),
        iso(-0.56f, 0.56f),
        iso(-0.27f, 0.27f),
        iso(-0.56f, 0f),
        iso(0.56f, 0.56f),
        iso(0.86f, 0f),
      )
    val blackBoardSpots =
      listOf(
        iso(0f, -0.86f),
        iso(0.56f, -0.56f),
        iso(0.27f, -0.27f),
        iso(0f, -0.27f),
        iso(-0.27f, -0.27f),
        iso(0f, 0.56f),
      )

    for (pos in blackBoardSpots) {
      drawIsoDisc(pos, pieceRx, pieceRy, isWhite = false)
    }
    for (pos in whiteBoardSpots) {
      drawIsoDisc(pos, pieceRx, pieceRy, isWhite = true)
    }

    // Floating white piece top-left & floating black piece bottom-right (just like screenshot!)
    val floatWhitePos = Offset(w * 0.16f, h * 0.14f + floatOffset)
    drawCircle(
      color = Color.Black.copy(alpha = 0.28f),
      radius = w * 0.022f,
      center = Offset(floatWhitePos.x, floatWhitePos.y + h * 0.10f),
    )
    drawFloatingSphere(floatWhitePos, w * 0.026f, isWhite = true)

    val floatBlackPos = Offset(w * 0.84f, h * 0.78f - floatOffset)
    drawCircle(
      color = Color.Black.copy(alpha = 0.28f),
      radius = w * 0.020f,
      center = Offset(floatBlackPos.x, floatBlackPos.y + h * 0.075f),
    )
    drawFloatingSphere(floatBlackPos, w * 0.024f, isWhite = false)
  }
}

private fun DrawScope.drawIsoDisc(
  center: Offset,
  rx: Float,
  ry: Float,
  isWhite: Boolean,
) {
  val thickness = ry * 0.45f
  val edgeColor = if (isWhite) IvoryPieceEdge else ObsidianPieceEdge
  val topColor = if (isWhite) IvoryPieceBase else ObsidianPieceBase
  val highlight = if (isWhite) IvoryPieceHighlight else ObsidianPieceHighlight

  // Shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.35f),
    topLeft = Offset(center.x - rx * 0.95f, center.y - ry * 0.4f + thickness),
    size = androidx.compose.ui.geometry.Size(rx * 1.9f, ry * 1.8f),
  )

  // Bottom cylinder thickness
  drawOval(
    color = edgeColor,
    topLeft = Offset(center.x - rx, center.y - ry + thickness),
    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
  )

  // Top face
  drawOval(
    brush =
      Brush.radialGradient(
        colors = listOf(highlight, topColor, edgeColor),
        center = Offset(center.x - rx * 0.25f, center.y - ry * 0.25f),
        radius = rx * 1.4f,
      ),
    topLeft = Offset(center.x - rx, center.y - ry),
    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
  )
}

private fun DrawScope.drawFloatingSphere(center: Offset, radius: Float, isWhite: Boolean) {
  val base = if (isWhite) IvoryPieceBase else ObsidianPieceBase
  val edge = if (isWhite) IvoryPieceEdge else ObsidianPieceEdge
  val hi = if (isWhite) IvoryPieceHighlight else ObsidianPieceHighlight
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(hi, base, edge),
        center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
        radius = radius * 1.35f,
      ),
    radius = radius,
    center = center,
  )
}
