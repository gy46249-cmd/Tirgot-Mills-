package com.example.data

import androidx.annotation.Keep
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GameState
import com.example.game.MillsEngine
import com.example.game.Player
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player",
  val wins: Long = 0L,
  val losses: Long = 0L,
  val draws: Long = 0L,
  val rating: Long = 1000L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendLink(
  @DocumentId val id: String = "",
  val friendUid: String = "",
  val friendName: String = "Player",
  val friendFlag: String = "🇮🇳",
  val avatarIndex: Long = 0L,
  val elo: Long = 1000L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomChatMessage(
  @DocumentId val id: String = "",
  val senderId: String = "",
  val senderName: String = "Player",
  val memberUids: List<String> = emptyList(),
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DirectChatThread(
  @DocumentId val id: String = "",
  val memberUids: List<String> = emptyList(),
  val lastMessage: String = "",
  val lastSenderId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DirectChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val senderId: String = "",
  val senderName: String = "Player",
  val memberUids: List<String> = emptyList(),
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MillsRoom(
  @DocumentId val id: String = "",
  val hostId: String = "",
  val hostName: String = "Host",
  val guestId: String = "",
  val guestName: String = "",
  val memberUids: List<String> = emptyList(),
  val publicMatch: Boolean = false,
  val status: String = "waiting", // waiting, playing, finished, abandoned
  val allowFlying: Boolean = true,
  val board: List<String> = List(24) { "" },
  val currentPlayer: String = "IVORY",
  val ivoryInHand: Long = 9L,
  val obsidianInHand: Long = 9L,
  val ivoryCaptured: Long = 0L,
  val obsidianCaptured: Long = 0L,
  val mustRemove: Boolean = false,
  val movesSinceCapture: Long = 0L,
  val moveCount: Long = 0L,
  val lastMoveFrom: Long = -1L,
  val lastMoveTo: Long = -1L,
  val winner: String = "",
  val drawMatch: Boolean = false,
  val winReason: String = "",
  val lastEmote: String = "",
  val lastEmoteBy: String = "",
  val rematchRoomId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun localPlayerSide(uid: String): Player {
    return if (uid == hostId) Player.IVORY else Player.OBSIDIAN
  }

  fun opponentName(uid: String): String {
    return if (uid == hostId) {
      guestName.ifBlank { "Waiting for friend..." }
    } else {
      hostName.ifBlank { "Opponent" }
    }
  }

  fun opponentUid(uid: String): String {
    return if (uid == hostId) guestId else hostId
  }

  fun toGameState(localUid: String, selectedIndex: Int? = null): GameState {
    val parsedBoard: List<Player?> =
      List(24) { idx ->
        when (board.getOrNull(idx)) {
          "IVORY" -> Player.IVORY
          "OBSIDIAN" -> Player.OBSIDIAN
          else -> null
        }
      }
    val turnPlayer = enumValues<Player>().firstOrNull { it.name == currentPlayer } ?: Player.IVORY
    val winnerPlayer = enumValues<Player>().firstOrNull { it.name == winner }
    val localSide = localPlayerSide(localUid)

    val base =
      GameState(
        board = parsedBoard,
        currentPlayer = turnPlayer,
        ivoryInHand = ivoryInHand.toInt().coerceIn(0, 9),
        obsidianInHand = obsidianInHand.toInt().coerceIn(0, 9),
        ivoryCaptured = ivoryCaptured.toInt().coerceIn(0, 9),
        obsidianCaptured = obsidianCaptured.toInt().coerceIn(0, 9),
        selectedIndex = selectedIndex,
        mustRemove = mustRemove,
        activeMills = MillsEngine.findAllActiveMills(parsedBoard),
        lastMoveFrom = lastMoveFrom.toInt().takeIf { it in 0..23 },
        lastMoveTo = lastMoveTo.toInt().takeIf { it in 0..23 },
        winner = winnerPlayer,
        isDraw = drawMatch,
        winReason = winReason.ifBlank { null },
        movesSinceCapture = movesSinceCapture.toInt().coerceAtLeast(0),
        moveCount = moveCount.toInt().coerceAtLeast(0),
        allowFlying = allowFlying,
        gameMode = GameMode.PASS_AND_PLAY, // rules use local side for online display
        aiDifficulty = AiDifficulty.MEDIUM,
        humanPlayer = localSide,
        isAiThinking = false,
      )

    val validTargets =
      if (status == "playing" && turnPlayer == localSide) {
        MillsEngine.computeValidTargets(base)
      } else {
        emptySet()
      }

    val statusText =
      when {
        status == "waiting" -> "Waiting for opponent to join room $id..."
        status == "abandoned" -> winReason.ifBlank { "Match ended" }
        winnerPlayer != null -> {
          val wName = if (winnerPlayer == Player.IVORY) hostName else guestName.ifBlank { "Obsidian" }
          "$wName wins the match!"
        }
        drawMatch -> "Match ended in a draw"
        turnPlayer != localSide -> "${opponentName(localUid)}'s turn..."
        mustRemove -> "Mill formed! Tap ${opponentName(localUid)}'s piece to capture"
        else -> {
          val phaseLabel =
            when (base.currentPhase()) {
              com.example.game.GamePhase.PLACING -> "Place a piece (${base.piecesInHand(localSide)} left)"
              com.example.game.GamePhase.FLYING ->
                if (selectedIndex != null) "Tap any empty point to fly"
                else "Flying mode • Select any piece"
              com.example.game.GamePhase.MOVING ->
                if (selectedIndex != null) "Tap a highlighted point to slide"
                else "Your turn • Select a piece to slide"
              com.example.game.GamePhase.GAME_OVER -> "Game Over"
            }
          phaseLabel
        }
      }

    return base.copy(validTargets = validTargets, statusMessage = statusText)
  }
}
