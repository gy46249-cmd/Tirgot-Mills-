package com.example.ui.screens

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InviteLinks
import com.example.data.MillsRoom
import com.example.data.MillsSettings
import com.example.data.RoomChatMessage
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.Player
import com.example.game.SoundCue
import com.example.ui.components.MillsBoardCanvas
import com.example.ui.theme.AccentAmberGold
import com.example.ui.theme.CaptureCrimson
import com.example.ui.theme.IvoryPieceBase
import com.example.ui.theme.IvoryPieceEdge
import com.example.ui.theme.LocalMillsBackgroundBrush
import com.example.ui.theme.MillGoldGlow
import com.example.ui.theme.ObsidianPieceBase
import com.example.ui.theme.ObsidianPieceHighlight
import com.example.util.AppShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val QUICK_EMOTES = listOf("👋", "👏", "🔥", "🤝", "😅")
private val ROOM_QUICK_CHATS = listOf("Good luck!", "Nice mill!", "Well played!", "Rematch?", "Add friend?")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
  gameState: GameState,
  onlineRoom: MillsRoom?,
  currentUserId: String,
  localDisplayName: String,
  settings: MillsSettings,
  canUndo: Boolean,
  soundCues: SharedFlow<SoundCue>,
  isOpponentFriend: Boolean = false,
  roomMessages: List<RoomChatMessage> = emptyList(),
  onVertexTapped: (Int) -> Unit,
  onUndo: () -> Unit,
  onRestart: () -> Unit,
  onResign: () -> Unit,
  onSendEmote: (String) -> Unit,
  onAddOpponentFriend: () -> Unit = {},
  onSendChatMessage: (String) -> Unit = {},
  onRematch: () -> Unit,
  onBackToHome: () -> Unit,
  onOpenRules: () -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleTheme: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val view = LocalView.current
  val toneGenerator = remember {
    runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 60) }.getOrNull()
  }
  DisposableEffect(toneGenerator) {
    onDispose { runCatching { toneGenerator?.release() } }
  }

  LaunchedEffect(soundCues, settings.hapticsEnabled, settings.soundEffectsEnabled) {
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
      if (settings.soundEffectsEnabled) {
        runCatching {
          when (cue) {
            SoundCue.PLACE,
            SoundCue.SLIDE -> view.playSoundEffect(SoundEffectConstants.CLICK)
            SoundCue.CAPTURE -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 95)
            SoundCue.MILL -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 160)
            SoundCue.WIN -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
          }
        }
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

  var showRoomChatSheet by remember { mutableStateOf(false) }
  var seenMessageCount by remember(onlineRoom?.id) { mutableIntStateOf(0) }
  var latestIncomingPreview by remember { mutableStateOf<RoomChatMessage?>(null) }

  LaunchedEffect(roomMessages.size, showRoomChatSheet) {
    if (showRoomChatSheet) {
      seenMessageCount = roomMessages.size
      latestIncomingPreview = null
    } else if (roomMessages.size > seenMessageCount) {
      val newest = roomMessages.lastOrNull()
      if (newest != null && newest.senderId != currentUserId) {
        latestIncomingPreview = newest
      }
    }
  }

  LaunchedEffect(latestIncomingPreview) {
    if (latestIncomingPreview != null) {
      delay(4200L)
      latestIncomingPreview = null
    }
  }

  val unreadCount = (roomMessages.size - seenMessageCount).coerceAtLeast(0)
  val canFriendOpponent = isOnline && !isWaitingForOpponent && opponentUid.isNotBlank()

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
        .background(LocalMillsBackgroundBrush.current)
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
                showFriendAction = canFriendOpponent,
                isFriend = isOpponentFriend,
                onAddFriend = onAddOpponentFriend,
              )
              TurnStatusBanner(gameState = gameState)
              PlayerTrayCard(
                player = bottomPlayer,
                displayLabel = bottomPlayerLabel,
                emote = bottomEmote,
                gameState = gameState,
              )
              latestIncomingPreview?.let { preview ->
                IncomingChatToastPill(
                  message = preview,
                  onClick = { showRoomChatSheet = true },
                )
              }
              if (isOnline && !isWaitingForOpponent) {
                EmoteReactionBar(
                  unreadMessages = unreadCount,
                  onSendEmote = onSendEmote,
                  onOpenChat = { showRoomChatSheet = true },
                )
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
            showFriendAction = canFriendOpponent,
            isFriend = isOpponentFriend,
            onAddFriend = onAddOpponentFriend,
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

          latestIncomingPreview?.let { preview ->
            IncomingChatToastPill(
              message = preview,
              onClick = { showRoomChatSheet = true },
              modifier = Modifier.padding(bottom = 6.dp),
            )
          }

          if (isOnline && !isWaitingForOpponent) {
            EmoteReactionBar(
              unreadMessages = unreadCount,
              onSendEmote = onSendEmote,
              onOpenChat = { showRoomChatSheet = true },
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
        opponentName = topPlayerLabel,
        canAddFriend = canFriendOpponent,
        isOpponentFriend = isOpponentFriend,
        onAddFriend = onAddOpponentFriend,
        onOpenChat = { showRoomChatSheet = true },
        onPlayAgain = if (isOnline) onRematch else onRestart,
        onChangeMode = onBackToHome,
      )
    }

    if (showRoomChatSheet && onlineRoom != null) {
      RoomChatBottomSheet(
        opponentName = topPlayerLabel,
        currentUserId = currentUserId,
        messages = roomMessages,
        canAddFriend = canFriendOpponent,
        isOpponentFriend = isOpponentFriend,
        onAddFriend = onAddOpponentFriend,
        onSendMessage = onSendChatMessage,
        onDismiss = { showRoomChatSheet = false },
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
  val scope = rememberCoroutineScope()
  var copiedNotice by remember { mutableStateOf(false) }
  var isSharingApk by remember { mutableStateOf(false) }
  var apkShareError by remember { mutableStateOf<String?>(null) }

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
            else "Share this room code or send the app APK directly to your friend:",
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

        if (apkShareError != null) {
          Text(
            text = apkShareError.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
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
          onClick = {
            if (!isSharingApk) {
              isSharingApk = true
              apkShareError = null
              scope.launch {
                val res =
                  AppShareHelper.shareInstalledAppApk(
                    context = context,
                    playerName = playerName,
                    roomCode = room.id,
                  )
                isSharingApk = false
                if (res.isFailure) {
                  apkShareError = res.exceptionOrNull()?.localizedMessage ?: "Unable to share APK."
                }
              }
            }
          },
          enabled = !isSharingApk,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_apk_button"),
        ) {
          if (isSharingApk) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Filled.InstallMobile,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.size(8.dp))
          Text(if (isSharingApk) "Preparing App APK..." else "Send App APK (New Friend)")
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
private fun IncomingChatToastPill(
  message: RoomChatMessage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.primaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    modifier = modifier.testTag("incoming_chat_toast"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.ChatBubble,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = "${message.senderName}: ${message.text}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun EmoteReactionBar(
  unreadMessages: Int,
  onSendEmote: (String) -> Unit,
  onOpenChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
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

      Surface(
        onClick = onOpenChat,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.height(38.dp).testTag("open_room_chat_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.ChatBubble,
            contentDescription = "Open match chat",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (unreadMessages > 0) "Chat ($unreadMessages)" else "Chat",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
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
  showFriendAction: Boolean = false,
  isFriend: Boolean = false,
  onAddFriend: () -> Unit = {},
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showFriendAction) {
          Surface(
            onClick = { if (!isFriend) onAddFriend() },
            shape = RoundedCornerShape(50),
            color =
              if (isFriend) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
              else MaterialTheme.colorScheme.secondaryContainer,
            border =
              BorderStroke(
                1.dp,
                if (isFriend) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = Modifier.testTag("opponent_add_friend_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (isFriend) Icons.Filled.Check else Icons.Filled.PersonAdd,
                contentDescription = if (isFriend) "Already friends" else "Add opponent as friend",
                tint = if (isFriend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = if (isFriend) "Friend" else "Add",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isFriend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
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
  opponentName: String,
  canAddFriend: Boolean,
  isOpponentFriend: Boolean,
  onAddFriend: () -> Unit,
  onOpenChat: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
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

        if (canAddFriend) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { if (!isOpponentFriend) onAddFriend() },
              enabled = !isOpponentFriend,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("gameover_add_friend_button"),
            ) {
              Icon(
                imageVector = if (isOpponentFriend) Icons.Filled.Check else Icons.Filled.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isOpponentFriend) "Friend ✓" else "Add $opponentName",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            OutlinedButton(
              onClick = onOpenChat,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(48.dp).testTag("gameover_chat_button"),
            ) {
              Icon(Icons.Filled.ChatBubble, contentDescription = "Open chat", modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Chat")
            }
          }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomChatBottomSheet(
  opponentName: String,
  currentUserId: String,
  messages: List<RoomChatMessage>,
  canAddFriend: Boolean,
  isOpponentFriend: Boolean,
  onAddFriend: () -> Unit,
  onSendMessage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var inputText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .padding(bottom = 18.dp)
          .imePadding(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Match Chat • $opponentName",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Send a quick message to your opponent",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (canAddFriend) {
          OutlinedButton(
            onClick = { if (!isOpponentFriend) onAddFriend() },
            enabled = !isOpponentFriend,
            shape = RoundedCornerShape(50),
            modifier = Modifier.height(40.dp).testTag("chat_sheet_add_friend_button"),
          ) {
            Icon(
              imageVector = if (isOpponentFriend) Icons.Filled.Check else Icons.Filled.PersonAdd,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(if (isOpponentFriend) "Friend" else "Add Friend", style = MaterialTheme.typography.labelSmall)
          }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close chat")
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 280.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (messages.isEmpty()) {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "No messages yet. Say hello!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
            val isMe = msg.senderId == currentUserId
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color =
                  if (isMe) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.widthIn(max = 280.dp),
              ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  if (!isMe) {
                    Text(
                      text = msg.senderName,
                      style = MaterialTheme.typography.labelSmall,
                      color = AccentAmberGold,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                      if (isMe) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ROOM_QUICK_CHATS.forEach { phrase ->
          Surface(
            onClick = { onSendMessage(phrase) },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = phrase,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = inputText,
          onValueChange = { if (it.length <= 240) inputText = it },
          placeholder = { Text("Type a message...") },
          singleLine = true,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f).testTag("room_chat_input"),
        )
        Surface(
          onClick = {
            val trimmed = inputText.trim()
            if (trimmed.isNotEmpty()) {
              onSendMessage(trimmed)
              inputText = ""
            }
          },
          enabled = inputText.trim().isNotEmpty(),
          shape = CircleShape,
          color =
            if (inputText.trim().isNotEmpty()) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.size(48.dp).testTag("room_chat_send_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send match message",
              tint =
                if (inputText.trim().isNotEmpty()) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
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
