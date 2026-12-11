package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.MillsBoardTopology
import com.example.game.MillsEngine
import com.example.game.Player
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.IvoryPieceEdge
import com.example.ui.theme.IvoryPieceHighlight
import com.example.ui.theme.LocalMillsBoardColors
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ObsidianPieceEdge
import com.example.ui.theme.ObsidianPieceHighlight
import kotlin.math.roundToInt

@Composable
fun MillsBoardCanvas(
  gameState: GameState,
  onVertexTapped: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val boardColors = LocalMillsBoardColors.current
  val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
  val pulseProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_progress",
    )

  val phase = gameState.currentPhase()
  val movableVertices =
    remember(gameState.board, gameState.currentPlayer, phase, gameState.mustRemove) {
      if (
        !gameState.isGameOver &&
          !gameState.mustRemove &&
          !gameState.isAiThinking &&
          (phase == GamePhase.MOVING || phase == GamePhase.FLYING) &&
          gameState.selectedIndex == null
      ) {
        gameState.board.indices
          .filter { idx ->
            gameState.board[idx] == gameState.currentPlayer &&
              MillsEngine.getLegalDestinations(gameState, idx).isNotEmpty()
          }
          .toSet()
      } else {
        emptySet()
      }
    }

  val millVertices = remember(gameState.activeMills) { gameState.activeMills.flatten().toSet() }

  Box(
    modifier =
      modifier
        .aspectRatio(1f)
        .shadow(
          elevation = 14.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = Color.Black.copy(alpha = 0.45f),
          spotColor = Color.Black.copy(alpha = 0.55f),
        )
        .clip(RoundedCornerShape(22.dp))
        .background(
          brush =
            Brush.verticalGradient(
              colors = listOf(boardColors.boardSurfaceTop, boardColors.boardSurfaceBottom)
            )
        )
        .border(
          width = 2.dp,
          color = boardColors.boardBorder,
          shape = RoundedCornerShape(22.dp),
        )
        .padding(8.dp)
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val density = LocalDensity.current
      val widthPx = with(density) { maxWidth.toPx() }
      val heightPx = with(density) { maxHeight.toPx() }
      val hitTargetSize = (maxWidth * 0.132f).coerceIn(40.dp, 54.dp)
      val hitTargetPx = with(density) { hitTargetSize.toPx() }

      val primaryColor = MaterialTheme.colorScheme.primary

      Canvas(modifier = Modifier.fillMaxSize()) {
        val boardSize = size.minDimension
        val lineStroke = boardSize * 0.011f

        // Subtle recessed inner wooden inlay border
        drawRoundRect(
          color = boardColors.boardInnerFrame.copy(alpha = 0.35f),
          topLeft = Offset(boardSize * 0.025f, boardSize * 0.025f),
          size = Size(boardSize * 0.95f, boardSize * 0.95f),
          cornerRadius = CornerRadius(boardSize * 0.045f, boardSize * 0.045f),
          style = Stroke(width = boardSize * 0.006f),
        )

        // Draw standard board edges
        for ((u, v) in MillsBoardTopology.edges) {
          val p1 = MillsBoardTopology.vertexOffsets[u] * boardSize
          val p2 = MillsBoardTopology.vertexOffsets[v] * boardSize
          drawLine(
            color = boardColors.lineColor.copy(alpha = 0.88f),
            start = p1,
            end = p2,
            strokeWidth = lineStroke,
            cap = StrokeCap.Round,
          )
        }

        // Glow lines for any active formed mills
        for (mill in gameState.activeMills) {
          val p1 = MillsBoardTopology.vertexOffsets[mill[0]] * boardSize
          val p3 = MillsBoardTopology.vertexOffsets[mill[2]] * boardSize
          drawLine(
            color = boardColors.millGlow.copy(alpha = 0.42f + 0.18f * pulseProgress),
            start = p1,
            end = p3,
            strokeWidth = lineStroke * 2.8f,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = boardColors.millGlow,
            start = p1,
            end = p3,
            strokeWidth = lineStroke * 1.15f,
            cap = StrokeCap.Round,
          )
        }

        // Draw vertex sockets and valid targets / pieces
        val pieceRadius = boardSize * 0.048f
        val socketRadius = boardSize * 0.017f

        for (index in 0 until MillsBoardTopology.VERTEX_COUNT) {
          val center = MillsBoardTopology.vertexOffsets[index] * boardSize
          val occupant = gameState.board[index]
          val isTarget = index in gameState.validTargets
          val isSelected = gameState.selectedIndex == index
          val isMovable = index in movableVertices
          val isLastTo = gameState.lastMoveTo == index
          val isLastFrom = gameState.lastMoveFrom == index
          val isInMill = index in millVertices

          // Base socket at every intersection
          drawCircle(
            color = boardColors.nodeSocketFill,
            radius = socketRadius,
            center = center,
          )
          drawCircle(
            color = boardColors.nodeSocketStroke,
            radius = socketRadius,
            center = center,
            style = Stroke(width = boardSize * 0.005f),
          )

          // Last move departure marker
          if (isLastFrom && occupant == null) {
            drawCircle(
              color = boardColors.lineColor.copy(alpha = 0.45f),
              radius = pieceRadius * 0.45f,
              center = center,
              style = Stroke(width = boardSize * 0.006f),
            )
          }

          // Valid move destination highlight (empty vertex)
          if (occupant == null && isTarget && phase != GamePhase.PLACING && !gameState.mustRemove) {
            val ringRadius = pieceRadius * (0.72f + 0.18f * pulseProgress)
            drawCircle(
              color = boardColors.validMove.copy(alpha = 0.28f),
              radius = ringRadius,
              center = center,
            )
            drawCircle(
              color = boardColors.validMove,
              radius = ringRadius,
              center = center,
              style = Stroke(width = boardSize * 0.009f),
            )
          } else if (occupant == null && isTarget && phase == GamePhase.PLACING && !gameState.isAiThinking) {
            // Subtle placement socket dot
            drawCircle(
              color = boardColors.lineColor.copy(alpha = 0.22f),
              radius = socketRadius * 1.45f,
              center = center,
            )
          }

          // Draw player token if occupied
          if (occupant != null) {
            val scale = if (isSelected) 1.14f + 0.05f * pulseProgress else 1f
            val r = pieceRadius * scale

            // Movable piece soft halo
            if (isMovable) {
              drawCircle(
                color = primaryColor.copy(alpha = 0.22f + 0.15f * pulseProgress),
                radius = r * 1.24f,
                center = center,
                style = Stroke(width = boardSize * 0.006f),
              )
            }

            // Selected piece glow
            if (isSelected) {
              drawCircle(
                color = boardColors.millGlow.copy(alpha = 0.4f),
                radius = r * 1.32f,
                center = center,
              )
            }

            // Capture target crimson ring
            if (gameState.mustRemove && isTarget) {
              drawCircle(
                color = boardColors.captureHighlight.copy(alpha = 0.35f + 0.25f * pulseProgress),
                radius = r * 1.38f,
                center = center,
              )
              drawCircle(
                color = boardColors.captureHighlight,
                radius = r * 1.26f,
                center = center,
                style = Stroke(width = boardSize * 0.01f),
              )
            }

            drawPieceToken(
              center = center,
              radius = r,
              player = occupant,
              isInMill = isInMill,
              isLastTo = isLastTo,
              millGlowColor = boardColors.millGlow,
            )
          }
        }
      }

      // Accessible 48dp-ish touch targets positioned over every intersection
      for (index in 0 until MillsBoardTopology.VERTEX_COUNT) {
        val norm = MillsBoardTopology.vertexOffsets[index]
        val xOffset = (norm.x * widthPx - hitTargetPx / 2f).roundToInt()
        val yOffset = (norm.y * heightPx - hitTargetPx / 2f).roundToInt()
        val occupant = gameState.board[index]
        val desc =
          buildString {
            append("Board point ${index + 1}, ")
            when (occupant) {
              Player.IVORY -> append("Ivory piece")
              Player.OBSIDIAN -> append("Obsidian piece")
              null -> append("empty")
            }
            if (index in gameState.validTargets) {
              append(if (gameState.mustRemove) ", tap to capture" else ", valid target")
            }
          }

        Box(
          modifier =
            Modifier.offset { IntOffset(xOffset, yOffset) }
              .size(hitTargetSize)
              .clip(CircleShape)
              .testTag("board_vertex_$index")
              .semantics { contentDescription = desc }
              .clickable(
                enabled = !gameState.isGameOver && !gameState.isAiThinking,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = boardColors.millGlow),
                onClick = { onVertexTapped(index) },
              )
        )
      }
    }
  }
}

private operator fun Offset.times(scalar: Float): Offset = Offset(x * scalar, y * scalar)

private fun DrawScope.drawPieceToken(
  center: Offset,
  radius: Float,
  player: Player,
  isInMill: Boolean,
  isLastTo: Boolean,
  millGlowColor: Color,
) {
  val baseColor = if (player == Player.IVORY) IvoryPieceBase else ObsidianPieceBase
  val edgeColor = if (player == Player.IVORY) IvoryPieceEdge else ObsidianPieceEdge
  val highlightColor =
    if (player == Player.IVORY) IvoryPieceHighlight else ObsidianPieceHighlight

  // Drop shadow
  drawCircle(
    color = Color.Black.copy(alpha = 0.42f),
    radius = radius * 1.03f,
    center = center + Offset(radius * 0.10f, radius * 0.16f),
  )

  // Outer stone rim
  drawCircle(
    color = edgeColor,
    radius = radius,
    center = center,
  )

  // Main tactile radial gradient body
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(highlightColor, baseColor, edgeColor),
        center = center - Offset(radius * 0.28f, radius * 0.28f),
        radius = radius * 1.35f,
      ),
    radius = radius * 0.92f,
    center = center,
  )

  // Carved inner ring detail
  drawCircle(
    color =
      if (player == Player.IVORY) Color(0xFFB5A48B).copy(alpha = 0.55f)
      else Color(0xFF6A616D).copy(alpha = 0.45f),
    radius = radius * 0.58f,
    center = center,
    style = Stroke(width = radius * 0.08f),
  )

  // Mill emblem ring or last-move dot
  if (isInMill) {
    drawCircle(
      color = millGlowColor,
      radius = radius * 1.04f,
      center = center,
      style = Stroke(width = radius * 0.11f),
    )
  } else if (isLastTo) {
    drawCircle(
      color = millGlowColor.copy(alpha = 0.85f),
      radius = radius * 0.20f,
      center = center,
    )
  }
}
