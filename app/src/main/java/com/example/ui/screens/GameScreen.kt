package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InviteLinks
import com.example.data.MillsRoom
import com.example.data.MillsSettings
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.Player
import com.example.game.SoundCue
import com.example.ui.components.MillsBoardCanvas
import com.example.ui.theme.CaptureCrimson
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.IvoryPieceEdge
import com.example.ui.theme.MillGoldGlow
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ObsidianPieceHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest

private val QUICK_EMOTES = listOf("👋", "👏", "🔥", "🤝", "😅")

@Composable
fun GameScreen(
  gameState: GameState,
  onlineRoom: MillsRoom?,
  currentUserId: String,
  localDisplayName: String,
  settings: MillsSettings,
  canUndo: Boolean,
  soundCues: SharedFlow<SoundCue>,
  onVertexTapped: (Int) -> Unit,
  onUndo: () -> Unit,
  onRestart: () -> Unit,
  onResign: () -> Unit,
  onSendEmote: (String) -> Unit,
  onRematch: () -> Unit,
  onBackToHome: () -> Unit,
  onOpenRules: () -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleTheme: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  LaunchedEffect(soundCues, settings.hapticsEnabled) {
    soundCues.collectLatest { cue ->
      if (settings.hapticsEnabled) {
        val type =
          when (cue) {
            SoundCue.MILL,
            SoundCue.CAPTURE,
            SoundCue.WIN -> HapticFeedbackType.LongPress
            SoundCue.PLACE,
            SoundCue.SLIDE -> HapticFeedbackType.TextHandleMove
          }
        haptics.performHapticFeedback(type)
      }
    }
  }

  val isOnline = onlineRoom != null
  val waitingRoom = onlineRoom?.takeIf { it.status == "waiting" }
  val isWaitingForOpponent = waitingRoom != null
  val isDark = settings.darkThemeOverride ?: true

  val topPlayer =
    when {
      onlineRoom != null -> onlineRoom.localPlayerSide(currentUserId).opponent()
      gameState.gameMode == GameMode.VS_AI -> gameState.humanPlayer.opponent()
      else -> Player.OBSIDIAN
    }
  val bottomPlayer =
    when {
      onlineRoom != null -> onlineRoom.localPlayerSide(currentUserId)
      gameState.gameMode == GameMode.VS_AI -> gameState.humanPlayer
      else -> Player.IVORY
    }

  val topPlayerLabel =
    if (onlineRoom != null) {
      onlineRoom.opponentName(currentUserId)
    } else {
      topPlayer.displayName(gameState.gameMode == GameMode.VS_AI, gameState.humanPlayer)
    }
  val bottomPlayerLabel =
    if (onlineRoom != null) {
      "You • $localDisplayName"
    } else {
      bottomPlayer.displayName(gameState.gameMode == GameMode.VS_AI, gameState.humanPlayer)
    }

  val opponentUid =
    if (onlineRoom != null) {
      if (onlineRoom.hostId == currentUserId) onlineRoom.guestId else onlineRoom.hostId
    } else ""

  val topEmote =
    if (onlineRoom != null && onlineRoom.lastEmote.isNotBlank() && onlineRoom.lastEmoteBy == opponentUid) {
      onlineRoom.lastEmote
    } else null
  val bottomEmote =
    if (onlineRoom != null && onlineRoom.lastEmote.isNotBlank() && onlineRoom.lastEmoteBy == currentUserId) {
      onlineRoom.lastEmote
    } else null

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding()
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth > maxHeight && maxWidth >= 600.dp

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            MillsBoardCanvas(
              gameState = gameState,
              onVertexTapped = onVertexTapped,
              modifier = Modifier.fillMaxHeight().padding(8.dp),
            )
            if (waitingRoom != null) {
              WaitingForFriendCard(
                room = waitingRoom,
                playerName = localDisplayName,
                onCancel = onBackToHome,
                modifier = Modifier.padding(16.dp),
              )
            }
          }

          Column(
            modifier = Modifier.widthIn(min = 280.dp, max = 380.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            GameTopBar(
              gameState = gameState,
              onlineRoom = onlineRoom,
              isDark = isDark,
              hapticsEnabled = settings.hapticsEnabled,
              onBack = onBackToHome,
              onToggleHaptics = onToggleHaptics,
              onCycleTheme = onCycleTheme,
              onOpenRules = onOpenRules,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              PlayerTrayCard(
                player = topPlayer,
                displayLabel = topPlayerLabel,
                emote = topEmote,
                gameState = gameState,
              )
              TurnStatusBanner(gameState = gameState)
              PlayerTrayCard(
                player = bottomPlayer,
                displayLabel = bottomPlayerLabel,
                emote = bottomEmote,
                gameState = gameState,
              )
              if (isOnline && !isWaitingForOpponent) {
                EmoteReactionBar(onSendEmote = onSendEmote)
              }
            }

            GameBottomActions(
              isOnline = isOnline,
              isPlaying = onlineRoom?.status == "playing",
              canUndo = canUndo && !gameState.isAiThinking,
              onUndo = onUndo,
              onRestart = onRestart,
              onResign = onResign,
              onOpenRules = onOpenRules,
            )
          }
        }
      } else {
        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .align(Alignment.Center)
              .fillMaxSize()
              .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          GameTopBar(
            gameState = gameState,
            onlineRoom = onlineRoom,
            isDark = isDark,
            hapticsEnabled = settings.hapticsEnabled,
            onBack = onBackToHome,
            onToggleHaptics = onToggleHaptics,
            onCycleTheme = onCycleTheme,
            onOpenRules = onOpenRules,
          )

          PlayerTrayCard(
            player = topPlayer,
            displayLabel = topPlayerLabel,
            emote = topEmote,
            gameState = gameState,
            modifier = Modifier.fillMaxWidth(),
          )

          TurnStatusBanner(
            gameState = gameState,
            modifier = Modifier.fillMaxWidth(),
          )

          Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            MillsBoardCanvas(
              gameState = gameState,
              onVertexTapped = onVertexTapped,
              modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            )
            if (waitingRoom != null) {
              WaitingForFriendCard(
                room = waitingRoom,
                playerName = localDisplayName,
                onCancel = onBackToHome,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          if (isOnline && !isWaitingForOpponent) {
            EmoteReactionBar(
              onSendEmote = onSendEmote,
              modifier = Modifier.padding(bottom = 6.dp),
            )
          }

          PlayerTrayCard(
            player = bottomPlayer,
            displayLabel = bottomPlayerLabel,
            emote = bottomEmote,
            gameState = gameState,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(6.dp))

          GameBottomActions(
            isOnline = isOnline,
            isPlaying = onlineRoom?.status == "playing",
            canUndo = canUndo && !gameState.isAiThinking,
            onUndo = onUndo,
            onRestart = onRestart,
            onResign = onResign,
            onOpenRules = onOpenRules,
          )
        }
      }
    }

    AnimatedVisibility(
      visible = gameState.isGameOver || onlineRoom?.status == "finished" || onlineRoom?.status == "abandoned",
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      GameOverOverlay(
        gameState = gameState,
        onlineRoom = onlineRoom,
        onPlayAgain = if (isOnline) onRematch else onRestart,
        onChangeMode = onBackToHome,
      )
    }
  }
}

@Composable
private fun WaitingForFriendCard(
  room: MillsRoom,
  playerName: String,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var copiedNotice by remember { mutableStateOf(false) }

  LaunchedEffect(copiedNotice) {
    if (copiedNotice) {
      delay(1800L)
      copiedNotice = false
    }
  }

  val shareMessage = remember(playerName, room.id) { InviteLinks.buildShareMessage(playerName, room.id) }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
    tonalElevation = 10.dp,
    modifier = modifier.widthIn(max = 360.dp).fillMaxWidth().testTag("waiting_friend_card"),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CircularProgressIndicator(
        modifier = Modifier.size(28.dp),
        strokeWidth = 2.5.dp,
      )

      Text(
        text = if (room.publicMatch) "Finding Opponent..." else "Waiting for Friend",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (room.publicMatch) {
        Text(
          text = "Searching for an online player...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        OutlinedButton(
          onClick = onCancel,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(46.dp),
        ) {
          Text("Cancel Search")
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = room.id,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            IconButton(
              onClick = {
                clipboard.setText(AnnotatedString(shareMessage))
                copiedNotice = true
              },
              modifier = Modifier.size(34.dp).testTag("copy_invite_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy invite link",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Text(
          text =
            if (copiedNotice) "Invite message copied to clipboard!"
            else "Share this invite so your friend can join directly:",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = shareMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(10.dp),
          )
        }

        Button(
          onClick = {
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareMessage)
              }
            context.startActivity(Intent.createChooser(sendIntent, "Invite friend to Mills"))
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_invite_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text("Send Invite Link")
        }

        OutlinedButton(
          onClick = onCancel,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
          Text("Cancel Room")
        }
      }
    }
  }
}

@Composable
private fun EmoteReactionBar(
  onSendEmote: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      QUICK_EMOTES.forEach { emote ->
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .clickable { onSendEmote(emote) },
          contentAlignment = Alignment.Center,
        ) {
          Text(text = emote, style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}

@Composable
private fun GameTopBar(
  gameState: GameState,
  onlineRoom: MillsRoom?,
  isDark: Boolean,
  hapticsEnabled: Boolean,
  onBack: () -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleTheme: () -> Unit,
  onOpenRules: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("game_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back to lobby",
        )
      }
      Column {
        Text(
          text = "MILLS",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text =
            when {
              onlineRoom != null -> "Online • Room ${onlineRoom.id}"
              gameState.gameMode == GameMode.VS_AI -> "vs Bot (${gameState.aiDifficulty.label})"
              else -> "Pass & Play • 2 Players"
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      IconButton(
        onClick = onToggleHaptics,
        modifier = Modifier.testTag("toggle_haptics_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Vibration,
          contentDescription = if (hapticsEnabled) "Disable haptics" else "Enable haptics",
          tint =
            if (hapticsEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        )
      }
      IconButton(
        onClick = onCycleTheme,
        modifier = Modifier.testTag("game_theme_button"),
      ) {
        Icon(
          imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
          contentDescription = "Switch board theme",
        )
      }
      IconButton(
        onClick = onOpenRules,
        modifier = Modifier.testTag("game_rules_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.HelpOutline,
          contentDescription = "How to play",
        )
      }
    }
  }
}

@Composable
private fun PlayerTrayCard(
  player: Player,
  displayLabel: String,
  emote: String?,
  gameState: GameState,
  modifier: Modifier = Modifier,
) {
  val isActive = !gameState.isGameOver && gameState.currentPlayer == player
  val inHand = gameState.piecesInHand(player)
  val onBoard = gameState.piecesOnBoard(player)
  val lost = if (player == Player.IVORY) gameState.ivoryCaptured else gameState.obsidianCaptured

  Surface(
    shape = RoundedCornerShape(16.dp),
    color =
      if (isActive) MaterialTheme.colorScheme.surfaceVariant
      else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
    border =
      BorderStroke(
        width = if (isActive) 1.5.dp else 1.dp,
        color =
          if (isActive) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = modifier.testTag("player_tray_${player.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(CircleShape)
              .background(if (player == Player.IVORY) IvoryPieceBase else ObsidianPieceBase)
              .border(
                1.5.dp,
                if (player == Player.IVORY) IvoryPieceEdge else ObsidianPieceHighlight,
                CircleShape,
              )
        )
        Column {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = displayLabel,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isActive) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = if (gameState.mustRemove) "CAPTURE" else "TURN",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            if (!emote.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = emote,
                  style = MaterialTheme.typography.labelLarge,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
              }
            }
          }
          Text(
            text = "On board: $onBoard • Captured: $lost",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(inHand) {
          Box(
            modifier =
              Modifier.size(9.dp)
                .clip(CircleShape)
                .background(if (player == Player.IVORY) IvoryPieceBase else ObsidianPieceBase)
                .border(
                  0.8.dp,
                  if (player == Player.IVORY) IvoryPieceEdge else ObsidianPieceHighlight,
                  CircleShape,
                )
          )
        }
        if (inHand == 0 && gameState.allowFlying && onBoard == 3 && !gameState.isGameOver) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
          ) {
            Text(
              text = "FLYING",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TurnStatusBanner(
  gameState: GameState,
  modifier: Modifier = Modifier,
) {
  val bgColor =
    when {
      gameState.mustRemove -> CaptureCrimson.copy(alpha = 0.16f)
      gameState.currentPhase() == GamePhase.FLYING ->
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
      else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }
  val borderColor =
    when {
      gameState.mustRemove -> CaptureCrimson.copy(alpha = 0.65f)
      gameState.currentPhase() == GamePhase.FLYING ->
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
      else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }
  val textColor =
    when {
      gameState.mustRemove -> MaterialTheme.colorScheme.error
      else -> MaterialTheme.colorScheme.onSurface
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier.testTag("turn_status_banner"),
  ) {
    Text(
      text = gameState.statusMessage,
      style = MaterialTheme.typography.labelLarge,
      color = textColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
    )
  }
}

@Composable
private fun GameBottomActions(
  isOnline: Boolean,
  isPlaying: Boolean,
  canUndo: Boolean,
  onUndo: () -> Unit,
  onRestart: () -> Unit,
  onResign: () -> Unit,
  onOpenRules: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (isOnline) {
      OutlinedButton(
        onClick = onResign,
        enabled = isPlaying,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("resign_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Flag,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Resign")
      }
    } else {
      OutlinedButton(
        onClick = onUndo,
        enabled = canUndo,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("undo_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Undo,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Undo")
      }

      OutlinedButton(
        onClick = onRestart,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("restart_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Restart")
      }
    }

    OutlinedButton(
      onClick = onOpenRules,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.height(48.dp).testTag("rules_bottom_button"),
    ) {
      Text("Rules")
    }
  }
}

@Composable
private fun GameOverOverlay(
  gameState: GameState,
  onlineRoom: MillsRoom?,
  onPlayAgain: () -> Unit,
  onChangeMode: () -> Unit,
) {
  val winnerName =
    when {
      onlineRoom != null && gameState.winner == Player.IVORY -> onlineRoom.hostName
      onlineRoom != null && gameState.winner == Player.OBSIDIAN -> onlineRoom.guestName.ifBlank { "Obsidian" }
      else -> gameState.winner?.displayName(gameState.gameMode == GameMode.VS_AI, gameState.humanPlayer)
    }

  val playAgainLabel =
    when {
      onlineRoom == null -> "Play Again"
      onlineRoom.rematchRoomId.isNotBlank() -> "Join Rematch!"
      else -> "Play Rematch"
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.58f))
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
      tonalElevation = 10.dp,
      modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth().testTag("game_over_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = MillGoldGlow,
              modifier = Modifier.size(34.dp),
            )
          }
        }

        Text(
          text = if (winnerName != null) "$winnerName Wins!" else "Match Ended",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Text(
          text = gameState.winReason ?: onlineRoom?.winReason?.ifBlank { "Well played!" } ?: "Well played!",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          MiniSummaryStat(label = "Moves", value = gameState.moveCount.toString())
          MiniSummaryStat(label = "Ivory Lost", value = gameState.ivoryCaptured.toString())
          MiniSummaryStat(label = "Obsidian Lost", value = gameState.obsidianCaptured.toString())
        }

        Button(
          onClick = onPlayAgain,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("play_again_button"),
        ) {
          Text(playAgainLabel)
        }

        OutlinedButton(
          onClick = onChangeMode,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("change_mode_button"),
        ) {
          Text("Back to Lobby")
        }
      }
    }
  }
}

@Composable
private fun MiniSummaryStat(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
