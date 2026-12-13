package com.example.data

import com.example.game.GameState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

object InviteLinks {
  private const val ROOM_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  const val SCHEME_BASE_URL = "millsplay://join"

  fun generateRoomCode(): String {
    return buildString(6) {
      repeat(6) {
        append(ROOM_CHARS[Random.nextInt(ROOM_CHARS.length)])
      }
    }
  }

  fun buildShareMessage(playerName: String, roomCode: String): String {
    val cleanName = playerName.trim().ifBlank { "Player" }
    return "Hi 👋 Let's play Mills together! In the game I'm $cleanName.\nTap to join (Mills installed): $SCHEME_BASE_URL?room=$roomCode\nOr open Mills -> Play Online -> Room Code: $roomCode"
  }

  fun extractRoomCode(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null

    // Look for query param ?room=XXXXXX or &room=XXXXXX
    val queryMatch = Regex("[?&]room=([A-Za-z0-9_\\-]{4,16})").find(trimmed)
    if (queryMatch != null) {
      return queryMatch.groupValues[1].uppercase()
    }

    // Look for "Room Code: XXXXXX"
    val codeLabelMatch = Regex("Room Code:\\s*([A-Za-z0-9]{4,12})", RegexOption.IGNORE_CASE).find(trimmed)
    if (codeLabelMatch != null) {
      return codeLabelMatch.groupValues[1].uppercase()
    }

    // Plain code entry
    val cleanCode = trimmed.uppercase().filter { it.isLetterOrDigit() }
    return cleanCode.takeIf { it.length in 4..12 }
  }

  fun directChatIdFor(uidA: String, uidB: String): String {
    val pair = listOf(uidA.trim(), uidB.trim()).sorted()
    return "${pair[0]}_${pair[1]}"
  }
}

class OnlineMillsRepository(private val db: FirebaseFirestore) {

  private val auth = Firebase.auth
  private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    if (userId.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "users/$userId"
    emitAll(
      db.collection("users")
        .document(userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(defaultName: String): Result<UserProfile> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing =
        docRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      if (existing != null) {
        return Result.success(existing)
      }
      val cleanName = sanitizeDisplayName(defaultName)
      val payload =
        mapOf(
          "userId" to uid,
          "displayName" to cleanName,
          "wins" to 0L,
          "losses" to 0L,
          "draws" to 0L,
          "rating" to 1000L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(
        UserProfile(
          id = uid,
          userId = uid,
          displayName = cleanName,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateDisplayName(newName: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanName = sanitizeDisplayName(newName)
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val snapshot = docRef.get().await()
      if (!snapshot.exists()) {
        return ensureUserProfile(cleanName).map {}
      }
      docRef
        .update(
          mapOf(
            "displayName" to cleanName,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordOnlineOutcome(won: Boolean, isDraw: Boolean): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val updates =
        when {
          isDraw ->
            mapOf(
              "draws" to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          won ->
            mapOf(
              "wins" to FieldValue.increment(1L),
              "rating" to FieldValue.increment(20L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          else ->
            mapOf(
              "losses" to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
        }
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createRoom(
    hostName: String,
    publicMatch: Boolean,
    allowFlying: Boolean,
    customRoomId: String? = null,
  ): Result<String> {
    var docPath = "rooms"
    return try {
      val uid = requireUserId()
      val roomCode = customRoomId?.takeIf { it.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$")) }
        ?: InviteLinks.generateRoomCode()
      val docRef = db.collection("rooms").document(roomCode)
      docPath = docRef.path
      val cleanHostName = sanitizeDisplayName(hostName)

      val payload =
        mapOf(
          "hostId" to uid,
          "hostName" to cleanHostName,
          "guestId" to "",
          "guestName" to "",
          "memberUids" to listOf(uid),
          "publicMatch" to publicMatch,
          "status" to "waiting",
          "allowFlying" to allowFlying,
          "board" to List(24) { "" },
          "currentPlayer" to "IVORY",
          "ivoryInHand" to 9L,
          "obsidianInHand" to 9L,
          "ivoryCaptured" to 0L,
          "obsidianCaptured" to 0L,
          "mustRemove" to false,
          "movesSinceCapture" to 0L,
          "moveCount" to 0L,
          "lastMoveFrom" to -1L,
          "lastMoveTo" to -1L,
          "winner" to "",
          "drawMatch" to false,
          "winReason" to "",
          "lastEmote" to "",
          "lastEmoteBy" to "",
          "rematchRoomId" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(roomCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun joinRoom(roomCodeInput: String, guestName: String): Result<String> {
    val cleanCode = InviteLinks.extractRoomCode(roomCodeInput)
      ?: return Result.failure(IllegalArgumentException("Please enter a valid room code or invite link."))
    val docPath = "rooms/$cleanCode"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("rooms").document(cleanCode)
      val snapshot = docRef.get().await()
      if (!snapshot.exists()) {
        return Result.failure(IllegalStateException("Room $cleanCode was not found."))
      }
      val room =
        snapshot.toObject(MillsRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return Result.failure(IllegalStateException("Could not read room $cleanCode."))

      // Already a participant in this room -> re-enter smoothly
      if (uid == room.hostId || uid == room.guestId) {
        return Result.success(cleanCode)
      }

      if (room.status != "waiting" || room.guestId.isNotBlank()) {
        return Result.failure(IllegalStateException("Room $cleanCode is already full or finished."))
      }

      val cleanGuestName = sanitizeDisplayName(guestName)
      docRef
        .update(
          mapOf(
            "guestId" to uid,
            "guestName" to cleanGuestName,
            "memberUids" to listOf(room.hostId, uid),
            "status" to "playing",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      Result.success(cleanCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun findOrCreateQuickMatch(playerName: String, allowFlying: Boolean): Result<String> {
    val path = "rooms"
    return try {
      val uid = requireUserId()
      val querySnapshot =
        db.collection(path)
          .whereEqualTo("status", "waiting")
          .whereEqualTo("publicMatch", true)
          .limit(10)
          .get()
          .await()

      val openRoom =
        querySnapshot.documents
          .mapNotNull { it.toObject(MillsRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
          .firstOrNull { it.hostId != uid && it.guestId.isBlank() && it.allowFlying == allowFlying }

      if (openRoom != null) {
        val joinResult = joinRoom(openRoom.id, playerName)
        if (joinResult.isSuccess) return joinResult
      }

      createRoom(hostName = playerName, publicMatch = true, allowFlying = allowFlying)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  fun observeRoom(roomCode: String): Flow<MillsRoom?> = flow {
    val uid = requireUserId()
    val path = "rooms/$roomCode"
    emitAll(
      db.collection("rooms")
        .document(roomCode)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(MillsRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeMyRooms(userId: String): Flow<List<MillsRoom>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(MillsRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            .take(5)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun submitRoomMove(roomCode: String, nextState: GameState): Result<Unit> {
    val docPath = "rooms/$roomCode"
    return try {
      requireUserId()
      val newStatus = if (nextState.isGameOver) "finished" else "playing"
      val payload =
        mapOf(
          "board" to nextState.board.map { it?.name ?: "" },
          "currentPlayer" to nextState.currentPlayer.name,
          "ivoryInHand" to nextState.ivoryInHand.toLong(),
          "obsidianInHand" to nextState.obsidianInHand.toLong(),
          "ivoryCaptured" to nextState.ivoryCaptured.toLong(),
          "obsidianCaptured" to nextState.obsidianCaptured.toLong(),
          "mustRemove" to nextState.mustRemove,
          "movesSinceCapture" to nextState.movesSinceCapture.toLong(),
          "moveCount" to nextState.moveCount.toLong(),
          "lastMoveFrom" to (nextState.lastMoveFrom?.toLong() ?: -1L),
          "lastMoveTo" to (nextState.lastMoveTo?.toLong() ?: -1L),
          "winner" to (nextState.winner?.name ?: ""),
          "drawMatch" to nextState.isDraw,
          "winReason" to (nextState.winReason ?: "").take(160),
          "status" to newStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("rooms").document(roomCode).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun resignRoom(room: MillsRoom): Result<Unit> {
    val docPath = "rooms/${room.id}"
    return try {
      val uid = requireUserId()
      if (room.status != "playing") return Result.success(Unit)
      val resigningSide = room.localPlayerSide(uid)
      val winningSide = resigningSide.opponent()
      val resignerName = if (resigningSide == com.example.game.Player.IVORY) room.hostName else room.guestName
      val payload =
        mapOf(
          "board" to room.board,
          "currentPlayer" to room.currentPlayer,
          "ivoryInHand" to room.ivoryInHand,
          "obsidianInHand" to room.obsidianInHand,
          "ivoryCaptured" to room.ivoryCaptured,
          "obsidianCaptured" to room.obsidianCaptured,
          "mustRemove" to false,
          "movesSinceCapture" to room.movesSinceCapture,
          "moveCount" to room.moveCount,
          "lastMoveFrom" to room.lastMoveFrom,
          "lastMoveTo" to room.lastMoveTo,
          "winner" to winningSide.name,
          "drawMatch" to false,
          "winReason" to "${resignerName.ifBlank { "Opponent" }} resigned.",
          "status" to "finished",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("rooms").document(room.id).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendEmote(roomCode: String, emote: String): Result<Unit> {
    val docPath = "rooms/$roomCode"
    return try {
      val uid = requireUserId()
      db.collection("rooms")
        .document(roomCode)
        .update(
          mapOf(
            "lastEmote" to emote.take(32),
            "lastEmoteBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun linkRematchRoom(oldRoomCode: String, newRoomCode: String): Result<Unit> {
    val docPath = "rooms/$oldRoomCode"
    return try {
      requireUserId()
      db.collection("rooms")
        .document(oldRoomCode)
        .update(
          mapOf(
            "rematchRoomId" to newRoomCode,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelWaitingRoom(roomCode: String): Result<Unit> {
    val docPath = "rooms/$roomCode"
    return try {
      requireUserId()
      db.collection("rooms")
        .document(roomCode)
        .update(
          mapOf(
            "status" to "abandoned",
            "winReason" to "Room closed by host.",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun getRoomOnce(roomCode: String): MillsRoom? {
    val docPath = "rooms/$roomCode"
    return try {
      requireUserId()
      val snapshot = db.collection("rooms").document(roomCode).get().await()
      snapshot.toObject(MillsRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      null
    }
  }

  suspend fun deleteWaitingRoom(roomCode: String): Result<Unit> {
    val docPath = "rooms/$roomCode"
    return try {
      requireUserId()
      db.collection("rooms").document(roomCode).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeFriends(userId: String): Flow<List<FriendLink>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$userId/friends"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("friends")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FriendLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveFriend(friend: FriendRecord): Result<Unit> {
    val cleanFriendUid = friend.uid.trim()
    if (!cleanFriendUid.matches(validIdRegex)) {
      return Result.failure(IllegalArgumentException("Invalid friend identifier"))
    }
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/friends/$cleanFriendUid"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("friends").document(cleanFriendUid)
      docPath = docRef.path
      val cleanName = sanitizeDisplayName(friend.name)
      val cleanFlag = friend.flag.trim().take(16).ifBlank { "🇮🇳" }
      val cleanAvatar = friend.avatarIndex.coerceIn(0, 20).toLong()
      val cleanElo = friend.elo.coerceIn(0, 10_000).toLong()
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef
          .set(
            mapOf(
              "friendUid" to cleanFriendUid,
              "friendName" to cleanName,
              "friendFlag" to cleanFlag,
              "avatarIndex" to cleanAvatar,
              "elo" to cleanElo,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "friendName" to cleanName,
              "friendFlag" to cleanFlag,
              "avatarIndex" to cleanAvatar,
              "elo" to cleanElo,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun removeFriend(friendUid: String): Result<Unit> {
    val cleanFriendUid = friendUid.trim()
    if (!cleanFriendUid.matches(validIdRegex)) return Result.success(Unit)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/friends/$cleanFriendUid"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("friends").document(cleanFriendUid)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeRoomMessages(roomCode: String): Flow<List<RoomChatMessage>> = flow {
    val uid = requireUserId()
    val path = "rooms/$roomCode/messages"
    emitAll(
      db.collection("rooms")
        .document(roomCode)
        .collection("messages")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(RoomChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<RoomChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                .thenBy { it.id }
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  suspend fun sendRoomMessage(
    roomCode: String,
    senderName: String,
    memberUids: List<String>,
    text: String,
  ): Result<Unit> {
    val cleanText = text.trim().take(240)
    if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
    val docPath = "rooms/$roomCode/messages"
    return try {
      val uid = requireUserId()
      val payload =
        mapOf(
          "senderId" to uid,
          "senderName" to sanitizeDisplayName(senderName),
          "memberUids" to memberUids,
          "text" to cleanText,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection("rooms").document(roomCode).collection("messages").add(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  fun observeDirectChats(userId: String): Flow<List<DirectChatThread>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "directChats"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DirectChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  fun observeDirectMessages(peerUid: String): Flow<List<DirectChatMessage>> = flow {
    val uid = requireUserId()
    val cleanPeer = peerUid.trim()
    if (cleanPeer.isBlank() || cleanPeer == uid || !cleanPeer.matches(validIdRegex)) {
      emit(emptyList())
      return@flow
    }
    val chatId = InviteLinks.directChatIdFor(uid, cleanPeer)
    if (!chatId.matches(validIdRegex)) {
      emit(emptyList())
      return@flow
    }

    emitAll(
      observeDirectChats(uid).flatMapLatest { threads ->
        val exists = threads.any { it.id == chatId }
        if (!exists) {
          flowOf(emptyList())
        } else {
          val msgPath = "directChats/$chatId/messages"
          db.collection("directChats")
            .document(chatId)
            .collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
              snapshot
                .toObjects(DirectChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(
                  compareBy<DirectChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                    .thenBy { it.id }
                )
            }
            .catch { error ->
              val firestoreError =
                generateSequence(error) { it.cause }
                  .filterIsInstance<FirebaseFirestoreException>()
                  .firstOrNull()
              if (firestoreError == null && error is CancellationException) throw error
              val toLog = firestoreError ?: (error as? Exception)
              if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, msgPath)
              }
              emit(emptyList())
            }
        }
      }
    )
  }

  suspend fun sendDirectMessage(
    peerUid: String,
    senderName: String,
    text: String,
  ): Result<Unit> {
    val cleanPeer = peerUid.trim()
    val cleanText = text.trim().take(240)
    if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
    if (!cleanPeer.matches(validIdRegex)) {
      return Result.failure(IllegalArgumentException("Invalid recipient"))
    }
    var docPath = "directChats"
    return try {
      val uid = requireUserId()
      if (cleanPeer == uid) return Result.failure(IllegalArgumentException("Cannot message yourself"))
      val members = listOf(uid, cleanPeer).sorted()
      val chatId = InviteLinks.directChatIdFor(uid, cleanPeer)
      val chatRef = db.collection("directChats").document(chatId)
      docPath = chatRef.path

      // Step 1: Ensure parent directChat exists BEFORE writing message so rules' exists() check succeeds
      val existing = chatRef.get().await()
      if (!existing.exists()) {
        chatRef
          .set(
            mapOf(
              "memberUids" to members,
              "lastMessage" to cleanText,
              "lastSenderId" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        chatRef
          .update(
            mapOf(
              "lastMessage" to cleanText,
              "lastSenderId" to uid,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      // Step 2: Create immutable direct message document
      val msgRef = chatRef.collection("messages")
      docPath = msgRef.path
      msgRef
        .add(
          mapOf(
            "chatId" to chatId,
            "senderId" to uid,
            "senderName" to sanitizeDisplayName(senderName),
            "memberUids" to members,
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private fun sanitizeDisplayName(raw: String): String {
    val trimmed = raw.trim().take(24)
    return trimmed.ifEmpty { "Player" }
  }
}
