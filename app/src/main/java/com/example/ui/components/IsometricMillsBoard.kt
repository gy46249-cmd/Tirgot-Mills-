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
    val cy = h * 0.49f
    val rx = w * 0.37f
    val ry = h * 0.27f
    val slabDepth = h * 0.082f

    // Iso projection helper: u in [-1..1], v in [-1..1]
    fun iso(u: Float, v: Float): Offset =
      Offset(
        x = cx + (u - v) * rx * 0.62f,
        y = cy + (u + v) * ry * 0.56f,
      )

    fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
      Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

    fun roundedDiamondPath(
      top: Offset,
      right: Offset,
      bottom: Offset,
      left: Offset,
      cornerRatio: Float = 0.11f,
      yOffset: Float = 0f,
    ): Path {
      val t = Offset(top.x, top.y + yOffset)
      val r = Offset(right.x, right.y + yOffset)
      val b = Offset(bottom.x, bottom.y + yOffset)
      val l = Offset(left.x, left.y + yOffset)
      return Path().apply {
        moveTo(lerpOffset(t, l, cornerRatio).x, lerpOffset(t, l, cornerRatio).y)
        quadraticTo(t.x, t.y, lerpOffset(t, r, cornerRatio).x, lerpOffset(t, r, cornerRatio).y)
        lineTo(lerpOffset(r, t, cornerRatio).x, lerpOffset(r, t, cornerRatio).y)
        quadraticTo(r.x, r.y, lerpOffset(r, b, cornerRatio).x, lerpOffset(r, b, cornerRatio).y)
        lineTo(lerpOffset(b, r, cornerRatio).x, lerpOffset(b, r, cornerRatio).y)
        quadraticTo(b.x, b.y, lerpOffset(b, l, cornerRatio).x, lerpOffset(b, l, cornerRatio).y)
        lineTo(lerpOffset(l, b, cornerRatio).x, lerpOffset(l, b, cornerRatio).y)
        quadraticTo(l.x, l.y, lerpOffset(l, t, cornerRatio).x, lerpOffset(l, t, cornerRatio).y)
        close()
      }
    }

    val topCorner = iso(-1.12f, -1.12f)
    val rightCorner = iso(1.12f, -1.12f)
    val bottomCorner = iso(1.12f, 1.12f)
    val leftCorner = iso(-1.12f, 1.12f)

    // Soft ambient shadow under the wooden board
    val shadowPath =
      roundedDiamondPath(topCorner, rightCorner, bottomCorner, leftCorner, yOffset = slabDepth * 1.38f)
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.25f))

    // Smooth 3D bevel base slab (left-to-right metallic/wood rim)
    val baseSlabPath = Path().apply {
      val c = 0.11f
      val lStart = lerpOffset(leftCorner, topCorner, c)
      val bMid = bottomCorner
      val rEnd = lerpOffset(rightCorner, topCorner, c)
      moveTo(lStart.x, lStart.y)
      lineTo(lStart.x, lStart.y + slabDepth)
      lineTo(lerpOffset(leftCorner, bottomCorner, c).x, lerpOffset(leftCorner, bottomCorner, c).y + slabDepth)
      lineTo(lerpOffset(bMid, leftCorner, c).x, lerpOffset(bMid, leftCorner, c).y + slabDepth)
      quadraticTo(bMid.x, bMid.y + slabDepth, lerpOffset(bMid, rightCorner, c).x, lerpOffset(bMid, rightCorner, c).y + slabDepth)
      lineTo(lerpOffset(rightCorner, bottomCorner, c).x, lerpOffset(rightCorner, bottomCorner, c).y + slabDepth)
      lineTo(rEnd.x, rEnd.y + slabDepth)
      lineTo(rEnd.x, rEnd.y)
      lineTo(bMid.x, bMid.y)
      close()
    }
    drawPath(
      baseSlabPath,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              boardColors.boardBorder,
              boardColors.boardSurfaceBottom,
              Color(0xFFFBE6CC),
              boardColors.boardSurfaceBottom,
              boardColors.boardBorder,
            ),
        ),
    )

    // Top rounded wooden face with warm glossy diagonal sheen
    val topFace = roundedDiamondPath(topCorner, rightCorner, bottomCorner, leftCorner)
    drawPath(
      topFace,
      brush =
        Brush.linearGradient(
          colors =
            listOf(
              boardColors.boardSurfaceBottom,
              boardColors.boardSurfaceTop,
              Color(0xFFF6D9B3),
              boardColors.boardSurfaceBottom,
            ),
          start = topCorner,
          end = bottomCorner,
        ),
    )

    // Subtle crisp bevel rim highlight
    drawPath(
      topFace,
      color = boardColors.boardInnerFrame.copy(alpha = 0.72f),
      style = Stroke(width = 2.2f, join = StrokeJoin.Round),
    )

    // Draw the 3 concentric Nine Men's Morris squares + 4 spokes on top face
    val lineStroke = w * 0.0068f
    val rings = listOf(0.84f, 0.56f, 0.28f)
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
        color = boardColors.lineColor.copy(alpha = 0.86f),
        style = Stroke(width = lineStroke, join = StrokeJoin.Round),
      )
    }

    // 4 radial spokes connecting outer to inner square
    val spokePairs =
      listOf(
        iso(0f, -0.84f) to iso(0f, -0.28f),
        iso(0.84f, 0f) to iso(0.28f, 0f),
        iso(0f, 0.84f) to iso(0f, 0.28f),
        iso(-0.84f, 0f) to iso(-0.28f, 0f),
      )
    for ((p1, p2) in spokePairs) {
      drawLine(boardColors.lineColor.copy(alpha = 0.86f), p1, p2, strokeWidth = lineStroke, cap = StrokeCap.Round)
    }

    // Sample white and black discs on board intersections
    val pieceRx = w * 0.042f
    val pieceRy = pieceRx * 0.60f

    val whiteBoardSpots =
      listOf(
        iso(-0.56f, 0.56f),
        iso(-0.28f, 0.28f),
        iso(0.28f, 0.28f),
        iso(0.56f, 0.56f),
        iso(0.84f, 0f),
      )
    val blackBoardSpots =
      listOf(
        iso(0f, -0.84f),
        iso(0.56f, -0.56f),
        iso(0.28f, -0.28f),
        iso(0f, -0.28f),
        iso(-0.28f, -0.28f),
      )

    for (pos in blackBoardSpots) {
      drawIsoDisc(pos, pieceRx, pieceRy, isWhite = false)
    }
    for (pos in whiteBoardSpots) {
      drawIsoDisc(pos, pieceRx, pieceRy, isWhite = true)
    }

    // Floating white piece top-left & floating black piece bottom-right (matching screenshot!)
    val floatWhitePos = Offset(w * 0.16f, h * 0.14f + floatOffset)
    drawOval(
      color = Color.Black.copy(alpha = 0.34f),
      topLeft = Offset(floatWhitePos.x - w * 0.021f, floatWhitePos.y + h * 0.115f),
      size = androidx.compose.ui.geometry.Size(w * 0.042f, w * 0.019f),
    )
    drawFloatingSphere(floatWhitePos, w * 0.025f, isWhite = true)

    val floatBlackPos = Offset(w * 0.85f, h * 0.77f - floatOffset)
    drawOval(
      color = Color.Black.copy(alpha = 0.34f),
      topLeft = Offset(floatBlackPos.x - w * 0.020f, floatBlackPos.y + h * 0.072f),
      size = androidx.compose.ui.geometry.Size(w * 0.040f, w * 0.018f),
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
