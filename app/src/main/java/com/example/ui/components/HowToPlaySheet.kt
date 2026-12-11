package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CaptureCrimson
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.LocalMillsBoardColors
import com.example.ui.theme.MillGoldGlow
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ValidMoveSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToPlaySheet(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = modifier.testTag("how_to_play_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "How to Play Mills",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Nine Men's Morris Rules",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_rules_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close rules",
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      RuleSectionCard(
        step = "01",
        title = "Placing Phase",
        body =
          "Each player starts with 9 pieces. Take turns placing one piece onto any empty intersection on the board until all 18 pieces have been placed.",
        diagramType = DiagramType.PLACING,
      )

      RuleSectionCard(
        step = "02",
        title = "Forming a Mill & Capturing",
        body =
          "Align 3 of your pieces along any straight line to form a Mill. Whenever you form a Mill, remove 1 opponent piece. Pieces inside an opponent's existing Mill are protected unless all their pieces are in Mills.",
        diagramType = DiagramType.MILL,
      )

      RuleSectionCard(
        step = "03",
        title = "Moving & Flying",
        body =
          "Once all 9 pieces are placed, slide a piece along a line to an adjacent empty point. If you are reduced to just 3 pieces (and Flying is enabled), your pieces can fly to any empty point on the board!",
        diagramType = DiagramType.FLYING,
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Winning the Match",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text =
              "You win when your opponent has fewer than 3 pieces remaining after placing, or when your opponent is completely blocked with no legal moves left.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
          )
        }
      }
    }
  }
}

private enum class DiagramType {
  PLACING,
  MILL,
  FLYING,
}

@Composable
private fun RuleSectionCard(
  step: String,
  title: String,
  body: String,
  diagramType: DiagramType,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MiniRuleDiagram(type = diagramType, modifier = Modifier.size(64.dp))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = step,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MiniRuleDiagram(type: DiagramType, modifier: Modifier = Modifier) {
  val boardColors = LocalMillsBoardColors.current
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val pad = w * 0.14f
    val left = pad
    val right = w - pad
    val mid = w * 0.5f
    val top = pad
    val bottom = h - pad
    val midY = h * 0.5f

    // Simple 3-by-3 mini grid motif
    drawLine(boardColors.lineColor, Offset(left, top), Offset(right, top), strokeWidth = 2.5f)
    drawLine(boardColors.lineColor, Offset(left, midY), Offset(right, midY), strokeWidth = 2.5f)
    drawLine(boardColors.lineColor, Offset(left, bottom), Offset(right, bottom), strokeWidth = 2.5f)
    drawLine(boardColors.lineColor, Offset(mid, top), Offset(mid, bottom), strokeWidth = 2.5f)

    val r = w * 0.095f
    when (type) {
      DiagramType.PLACING -> {
        drawCircle(IvoryPieceBase, r, Offset(left, top))
        drawCircle(ObsidianPieceBase, r, Offset(right, midY))
        drawCircle(ValidMoveSage, r * 1.1f, Offset(mid, bottom), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
      }
      DiagramType.MILL -> {
        drawLine(
          MillGoldGlow,
          Offset(left, top),
          Offset(right, top),
          strokeWidth = 5f,
          cap = StrokeCap.Round,
        )
        drawCircle(IvoryPieceBase, r, Offset(left, top))
        drawCircle(IvoryPieceBase, r, Offset(mid, top))
        drawCircle(IvoryPieceBase, r, Offset(right, top))
        drawCircle(ObsidianPieceBase, r, Offset(right, bottom))
        drawCircle(CaptureCrimson, r * 1.35f, Offset(right, bottom), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
      }
      DiagramType.FLYING -> {
        drawLine(ValidMoveSage, Offset(left, bottom), Offset(right, top), strokeWidth = 3f, cap = StrokeCap.Round)
        drawCircle(IvoryPieceBase, r, Offset(left, bottom))
        drawCircle(ValidMoveSage, r * 1.15f, Offset(right, top), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        drawCircle(IvoryPieceBase, r, Offset(mid, midY))
      }
    }
  }
}
