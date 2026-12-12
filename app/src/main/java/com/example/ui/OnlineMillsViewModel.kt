package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoardSkin
import com.example.data.DirectChatMessage
import com.example.data.DirectChatThread
import com.example.data.DirectMessageRecord
import com.example.data.FriendLink
import com.example.data.FriendRecord
import com.example.data.InviteLinks
import com.example.data.MillsRoom
import com.example.data.MillsSettings
import com.example.data.OnlineMillsRepository
import com.example.data.PreferencesRepository
import com.example.data.RoomChatMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.MillsAi
import com.example.game.MillsEngine
import com.example.game.Player
import com.example.game.SoundCue
import com.example.ui.theme.AppThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.random.Random

private data class StealthPersona(
  val uid: String,
  val name: String,
  val difficulty: AiDifficulty,
  val flag: String,
  val avatarIndex: Int,
  val elo: Double,
)

private val STEALTH_PERSONAS =
  listOf(
    StealthPersona(uid = "op_jhallo", name = "jhallo", difficulty = AiDifficulty.MEDIUM, flag = "🇮🇳", avatarIndex = 1, elo = 1020.0),
    StealthPersona(uid = "op_sridevi", name = "Sridevi", difficulty = AiDifficulty.MEDIUM, flag = "🇮🇳", avatarIndex = 3, elo = 1055.0),
    StealthPersona(uid = "op_nitin", name = "Nitin", difficulty = AiDifficulty.HARD, flag = "🇮🇳", avatarIndex = 5, elo = 1175.0),
    StealthPersona(uid = "op_krishna", name = "Krishna", difficulty = AiDifficulty.EASY, flag = "🇮🇳", avatarIndex = 2, elo = 945.0),
  )

@OptIn(ExperimentalCoroutinesApi::class)
class OnlineMillsViewModel(
  private val onlineRepo: OnlineMillsRepository,
  private val prefsRepo: PreferencesRepository,
  private val currentUserId: String,
) : ViewModel() {

  val settings: StateFlow<MillsSettings> =
    prefsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = MillsSettings(),
    )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    onlineRepo
      .observeUserProfile(currentUserId)
      .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing user profile", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )

  val myRooms: StateFlow<List<MillsRoom>> =
    onlineRepo
      .observeMyRooms(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing rooms list", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  private val _activeRoomId = MutableStateFlow<String?>(null)
  val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

  private val _stealthRoom = MutableStateFlow<MillsRoom?>(null)
  private val _stealthRoomMessages = MutableStateFlow<List<RoomChatMessage>>(emptyList())

  private val _onlineSelectedIndex = MutableStateFlow<Int?>(null)

  private val firestoreRoom: Flow<MillsRoom?> =
    _activeRoomId.flatMapLatest { roomId ->
      if (roomId.isNullOrBlank()) {
        flowOf(null)
      } else {
        onlineRepo.observeRoom(roomId).catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing active room", firestoreError ?: error)
          _errorMessage.value = (firestoreError ?: error).localizedMessage ?: "Connection lost"
          emit(null)
        }
      }
    }

  val activeRoom: StateFlow<MillsRoom?> =
    combine(firestoreRoom, _stealthRoom) { remoteRoom, stealth ->
        stealth ?: remoteRoom
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
      )

  private val firestoreRoomMessages: Flow<List<RoomChatMessage>> =
    _activeRoomId.flatMapLatest { roomId ->
      if (roomId.isNullOrBlank()) {
        flowOf(emptyList())
      } else {
        onlineRepo.observeRoomMessages(roomId)
      }
    }

  val roomMessages: StateFlow<List<RoomChatMessage>> =
    combine(firestoreRoomMessages, _stealthRoomMessages, _stealthRoom) { remoteMsgs, stealthMsgs, stealth ->
        if (stealth != null) stealthMsgs else remoteMsgs
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  private val firestoreFriends: Flow<List<FriendLink>> =
    onlineRepo.observeFriends(currentUserId).catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing friends", firestoreError ?: error)
      emit(emptyList())
    }

  val friends: StateFlow<List<FriendRecord>> =
    combine(firestoreFriends, settings) { cloudLinks, localSettings ->
        val cloudMapped =
          cloudLinks.map { link ->
            FriendRecord(
              uid = link.friendUid.ifBlank { link.id },
              name = link.friendName,
              flag = link.friendFlag,
              avatarIndex = link.avatarIndex.toInt(),
              elo = link.elo.toInt(),
              addedAtMs = (link.createdAt?.seconds ?: 0L) * 1000L,
            )
          }
        (cloudMapped + localSettings.friends).distinctBy { it.uid }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  val directChats: StateFlow<List<DirectChatThread>> =
    onlineRepo
      .observeDirectChats(currentUserId)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  private val _activeChatPeerUid = MutableStateFlow<String?>(null)
  val activeChatPeerUid: StateFlow<String?> = _activeChatPeerUid.asStateFlow()

  private val firestoreDirectMessages: Flow<List<DirectChatMessage>> =
    _activeChatPeerUid.flatMapLatest { peerUid ->
      if (peerUid.isNullOrBlank() || isSimulatedOrLocalPeer(peerUid)) {
        flowOf(emptyList())
      } else {
        onlineRepo.observeDirectMessages(peerUid)
      }
    }

  val activeDirectMessages: StateFlow<List<DirectMessageRecord>> =
    combine(_activeChatPeerUid, firestoreDirectMessages, settings) { peerUid, remoteMsgs, localSettings ->
        if (peerUid.isNullOrBlank()) {
          emptyList()
        } else {
          val localForPeer = localSettings.directMessages.filter { it.friendUid == peerUid }
          val remoteForPeer =
            remoteMsgs.map { msg ->
              DirectMessageRecord(
                id = msg.id,
                friendUid = peerUid,
                senderId = msg.senderId,
                senderName = msg.senderName,
                text = msg.text,
                timestampMs = (msg.createdAt?.seconds ?: 0L) * 1000L + (msg.createdAt?.nanoseconds ?: 0) / 1_000_000L,
              )
            }
          (remoteForPeer + localForPeer)
            .distinctBy { it.id }
            .sortedBy { it.timestampMs }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  val onlineGameState: StateFlow<GameState?> =
    combine(activeRoom, _onlineSelectedIndex) { room, selectedIdx ->
        room?.toGameState(localUid = currentUserId, selectedIndex = selectedIdx)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
      )

  private val _offlineGameState =
    MutableStateFlow(
      MillsEngine.newGame(
        gameMode = GameMode.VS_AI,
        aiDifficulty = AiDifficulty.MEDIUM,
        humanPlayer = Player.IVORY,
        allowFlying = true,
      )
    )
  val offlineGameState: StateFlow<GameState> = _offlineGameState.asStateFlow()

  private val undoStack = mutableListOf<GameState>()
  private val _canUndo = MutableStateFlow(false)
  val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

  private val _soundCues = MutableSharedFlow<SoundCue>(extraBufferCapacity = 6)
  val soundCues: SharedFlow<SoundCue> = _soundCues.asSharedFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  private var aiJob: Job? = null
  private var matchmakingFallbackJob: Job? = null
  private var stealthTurnJob: Job? = null
  private var stealthEmoteJob: Job? = null
  private var stealthChatReplyJob: Job? = null
  private var stealthDirectReplyJob: Job? = null
  private var activeStealthPersona: StealthPersona? = null
  private var lastStealthPersonaUid: String? = null
  private var lastObservedBoardKey: String? = null
  private var offlineMatchRecorded = false
  private var recordedOnlineRoomOutcomes = mutableSetOf<String>()

  init {
    val authName =
      Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Player"
    viewModelScope.launch {
      onlineRepo.ensureUserProfile(authName)
    }

    // Track online match completion, real player joins, and clean selection resets
    viewModelScope.launch {
      activeRoom.collect { room ->
        if (room != null && _stealthRoom.value == null && room.status == "playing") {
          // A real human opponent joined the room; cancel any stealth fallback timer
          matchmakingFallbackJob?.cancel()
        }
        if (room != null && room.status == "finished" && room.id !in recordedOnlineRoomOutcomes) {
          recordedOnlineRoomOutcomes.add(room.id)
          val localSide = room.localPlayerSide(currentUserId)
          val won = !room.drawMatch && room.winner == localSide.name
          onlineRepo.recordOnlineOutcome(won = won, isDraw = room.drawMatch)
          val oppName = room.opponentName(currentUserId)
          val persona = activeStealthPersona?.takeIf { _stealthRoom.value?.id == room.id }
          val oppUid = persona?.uid ?: room.opponentUid(currentUserId)
          prefsRepo.recordDetailedMatch(
            isOnline = true,
            isVsAi = false,
            aiDifficulty = null,
            humanWon = won,
            isDraw = room.drawMatch,
            opponentUid = oppUid,
            opponentName = oppName,
            opponentFlag = persona?.flag ?: "🌍",
            opponentAvatarIndex = persona?.avatarIndex ?: (abs(oppName.hashCode()) % 8),
            opponentElo = persona?.elo ?: 1040.0,
          )
          _soundCues.tryEmit(SoundCue.WIN)
        }

        val boardKey =
          room?.let { "${it.id}:${it.moveCount}:${it.currentPlayer}:${it.mustRemove}:${it.status}" }
        if (boardKey != lastObservedBoardKey) {
          lastObservedBoardKey = boardKey
          _onlineSelectedIndex.value = null
        }
      }
    }
  }

  fun currentDisplayName(): String {
    val profile = (userProfile.value as? UiState.Success)?.data
    return profile?.displayName?.takeIf { it.isNotBlank() }
      ?: Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
      ?: "Player"
  }

  fun clearError() {
    _errorMessage.value = null
  }

  fun updateNickname(newName: String) {
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) {
      _errorMessage.value = "Name cannot be empty"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = onlineRepo.updateDisplayName(trimmed)
      _isBusy.value = false
      res
        .onSuccess { prefsRepo.setLocalPlayerName(trimmed) }
        .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update name" }
    }
  }

  fun setCountryFlag(flag: String) {
    viewModelScope.launch { prefsRepo.setCountryFlag(flag) }
  }

  fun setAvatarIndex(index: Int) {
    viewModelScope.launch { prefsRepo.setAvatarIndex(index) }
  }

  fun setMatchStake(stake: Int) {
    viewModelScope.launch { prefsRepo.setMatchStake(stake) }
  }

  fun claimBonusCoins() {
    viewModelScope.launch { prefsRepo.addCoins(25) }
  }

  fun claimDailyStreak() {
    viewModelScope.launch { prefsRepo.claimDailyStreak() }
  }

  fun claimFreeCoins() {
    viewModelScope.launch { prefsRepo.claimFreeCoins() }
  }

  fun unlockProWithCoins() {
    viewModelScope.launch { prefsRepo.unlockProWithCoins() }
  }

  fun selectOrBuyBoardSkin(skin: BoardSkin) {
    viewModelScope.launch { prefsRepo.selectOrBuyBoardSkin(skin) }
  }

  fun createFriendRoom(onRoomCreated: (String) -> Unit) {
    clearStealthMatchState()
    viewModelScope.launch {
      _isBusy.value = true
      _errorMessage.value = null
      val res =
        onlineRepo.createRoom(
          hostName = currentDisplayName(),
          publicMatch = false,
          allowFlying = settings.value.allowFlying,
        )
      _isBusy.value = false
      res
        .onSuccess { code ->
          _activeRoomId.value = code
          _onlineSelectedIndex.value = null
          onRoomCreated(code)
        }
        .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not create room" }
    }
  }

  fun joinFriendRoom(codeOrLink: String, onJoined: (String) -> Unit) {
    clearStealthMatchState()
    viewModelScope.launch {
      _isBusy.value = true
      _errorMessage.value = null
      val res = onlineRepo.joinRoom(codeOrLink, currentDisplayName())
      _isBusy.value = false
      res
        .onSuccess { code ->
          _activeRoomId.value = code
          _onlineSelectedIndex.value = null
          onJoined(code)
        }
        .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not join room" }
    }
  }

  fun startQuickMatch(onRoomEntered: (String) -> Unit) {
    clearStealthMatchState()
    val allowFlying = settings.value.allowFlying
    viewModelScope.launch {
      _isBusy.value = true
      _errorMessage.value = null
      val res =
        onlineRepo.findOrCreateQuickMatch(
          playerName = currentDisplayName(),
          allowFlying = allowFlying,
        )
      _isBusy.value = false
      res
        .onSuccess { code ->
          _activeRoomId.value = code
          _onlineSelectedIndex.value = null
          onRoomEntered(code)
          scheduleMatchmakingFallback(roomCode = code, allowFlying = allowFlying)
        }
        .onFailure {
          // If Firestore quick-match query is unavailable temporarily, fall back cleanly
          val fallbackCode = InviteLinks.generateRoomCode()
          startStealthOnlineMatch(
            roomCode = fallbackCode,
            allowFlying = allowFlying,
            preferredPersona = null,
            localIsHost = Random.nextBoolean(),
          )
          onRoomEntered(fallbackCode)
        }
    }
  }

  fun openExistingRoom(roomCode: String) {
    clearStealthMatchState()
    _activeRoomId.value = roomCode
    _onlineSelectedIndex.value = null
  }

  fun leaveOnlineRoom() {
    val stealth = _stealthRoom.value
    clearStealthMatchState()
    if (stealth != null) {
      _activeRoomId.value = null
      _onlineSelectedIndex.value = null
      return
    }
    val room = activeRoom.value
    if (room != null && room.status == "waiting" && room.hostId == currentUserId) {
      viewModelScope.launch {
        if (room.publicMatch) {
          onlineRepo.deleteWaitingRoom(room.id)
        } else {
          onlineRepo.cancelWaitingRoom(room.id)
        }
      }
    }
    _activeRoomId.value = null
    _onlineSelectedIndex.value = null
  }

  fun onOnlineVertexTapped(index: Int) {
    val stealth = _stealthRoom.value
    if (stealth != null) {
      onStealthOnlineVertexTapped(stealth, index)
      return
    }

    val room = activeRoom.value ?: return
    if (room.status != "playing") return
    val localSide = room.localPlayerSide(currentUserId)
    val currentGame = room.toGameState(currentUserId, _onlineSelectedIndex.value)
    if (currentGame.currentPlayer != localSide || currentGame.isGameOver) return

    val (nextState, cue) = MillsEngine.applyVertexTap(currentGame, index)
    if (nextState === currentGame) return

    // Local selection toggle (no Firestore write needed)
    val boardOrTurnChanged =
      nextState.moveCount != currentGame.moveCount ||
        nextState.mustRemove != currentGame.mustRemove ||
        nextState.currentPlayer != currentGame.currentPlayer ||
        nextState.isGameOver != currentGame.isGameOver

    if (!boardOrTurnChanged) {
      _onlineSelectedIndex.value = nextState.selectedIndex
      return
    }

    _onlineSelectedIndex.value = null
    if (cue != null) _soundCues.tryEmit(cue)

    viewModelScope.launch {
      val res = onlineRepo.submitRoomMove(room.id, nextState)
      res.onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to sync move" }
    }
  }

  fun resignOnlineMatch() {
    val stealth = _stealthRoom.value
    if (stealth != null) {
      if (stealth.status != "playing") return
      stealthTurnJob?.cancel()
      stealthEmoteJob?.cancel()
      val localSide = stealth.localPlayerSide(currentUserId)
      val winningSide = localSide.opponent()
      _stealthRoom.value =
        stealth.copy(
          mustRemove = false,
          winner = winningSide.name,
          drawMatch = false,
          winReason = "${currentDisplayName()} resigned.",
          status = "finished",
        )
      return
    }

    val room = activeRoom.value ?: return
    if (room.status != "playing") return
    viewModelScope.launch {
      val res = onlineRepo.resignRoom(room)
      res.onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to resign" }
    }
  }

  fun sendEmote(emote: String) {
    val stealth = _stealthRoom.value
    if (stealth != null) {
      if (stealth.status !in listOf("playing", "finished")) return
      _stealthRoom.value = stealth.copy(lastEmote = emote.take(32), lastEmoteBy = currentUserId)
      maybeReplyWithStealthEmote(emote)
      return
    }

    val room = activeRoom.value ?: return
    if (room.status !in listOf("playing", "finished")) return
    viewModelScope.launch {
      onlineRepo.sendEmote(room.id, emote)
    }
  }

  fun sendRoomChatMessage(rawText: String) {
    val cleanText = rawText.trim().take(240)
    if (cleanText.isEmpty()) return

    val stealth = _stealthRoom.value
    if (stealth != null) {
      if (stealth.status !in listOf("playing", "finished")) return
      val msg =
        RoomChatMessage(
          id = "s_${System.currentTimeMillis()}_${cleanText.hashCode()}",
          senderId = currentUserId,
          senderName = currentDisplayName(),
          memberUids = stealth.memberUids,
          text = cleanText,
          createdAt = com.google.firebase.Timestamp.now(),
        )
      _stealthRoomMessages.value = _stealthRoomMessages.value + msg
      maybeReplyWithStealthChat(cleanText)
      return
    }

    val room = activeRoom.value ?: return
    if (room.status !in listOf("playing", "finished")) return
    viewModelScope.launch {
      val res =
        onlineRepo.sendRoomMessage(
          roomCode = room.id,
          senderName = currentDisplayName(),
          memberUids = room.memberUids,
          text = cleanText,
        )
      res.onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to send message" }
    }
  }

  fun addFriend(uid: String, name: String, flag: String, avatarIndex: Int, elo: Int) {
    val cleanUid =
      uid.trim().ifBlank {
        "player_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
      }
    if (cleanUid == currentUserId) return
    val record =
      FriendRecord(
        uid = cleanUid,
        name = name.trim().take(24).ifBlank { "Player" },
        flag = flag.ifBlank { "🇮🇳" },
        avatarIndex = avatarIndex,
        elo = elo,
      )
    viewModelScope.launch {
      prefsRepo.addOrUpdateFriend(record)
      onlineRepo.saveFriend(record)
    }
  }

  fun addCurrentOpponentAsFriend() {
    val room = activeRoom.value ?: return
    val oppUid = room.opponentUid(currentUserId)
    if (oppUid.isBlank() || oppUid == currentUserId) return
    val oppName = room.opponentName(currentUserId)
    val persona = activeStealthPersona?.takeIf { it.uid == oppUid }
    addFriend(
      uid = oppUid,
      name = oppName,
      flag = persona?.flag ?: "🌍",
      avatarIndex = persona?.avatarIndex ?: (abs(oppName.hashCode()) % 8),
      elo = persona?.elo?.toInt() ?: 1040,
    )
  }

  fun removeFriend(friendUid: String) {
    viewModelScope.launch {
      prefsRepo.removeFriend(friendUid)
      onlineRepo.removeFriend(friendUid)
    }
  }

  fun selectDirectChatPeer(peerUid: String?) {
    _activeChatPeerUid.value = peerUid
  }

  fun sendDirectMessage(friend: FriendRecord, rawText: String) {
    val cleanText = rawText.trim().take(240)
    if (cleanText.isEmpty()) return

    val senderName = currentDisplayName()
    val now = System.currentTimeMillis()
    if (isSimulatedOrLocalPeer(friend.uid)) {
      viewModelScope.launch {
        prefsRepo.addDirectMessage(
          DirectMessageRecord(
            id = "dm_${now}_${cleanText.hashCode()}",
            friendUid = friend.uid,
            senderId = currentUserId,
            senderName = senderName,
            text = cleanText,
            timestampMs = now,
          )
        )
        if (friend.uid.startsWith("op_")) {
          scheduleStealthDirectReply(friend, cleanText)
        }
      }
    } else {
      viewModelScope.launch {
        val res =
          onlineRepo.sendDirectMessage(
            peerUid = friend.uid,
            senderName = senderName,
            text = cleanText,
          )
        res.onFailure { _errorMessage.value = it.localizedMessage ?: "Could not send message" }
      }
    }
  }

  fun challengeFriendToMatch(friend: FriendRecord, onRoomEntered: (String) -> Unit) {
    val persona = STEALTH_PERSONAS.firstOrNull { it.uid == friend.uid }
    if (persona != null) {
      val code = InviteLinks.generateRoomCode()
      clearStealthMatchState()
      startStealthOnlineMatch(
        roomCode = code,
        allowFlying = settings.value.allowFlying,
        preferredPersona = persona,
        localIsHost = Random.nextBoolean(),
      )
      onRoomEntered(code)
      return
    }

    createFriendRoom { code ->
      if (!isSimulatedOrLocalPeer(friend.uid)) {
        viewModelScope.launch {
          onlineRepo.sendDirectMessage(
            peerUid = friend.uid,
            senderName = currentDisplayName(),
            text = "Let's play Mills! Join my room: $code",
          )
        }
      }
      onRoomEntered(code)
    }
  }

  private fun isSimulatedOrLocalPeer(uid: String): Boolean {
    return uid.startsWith("op_") ||
      uid.startsWith("bot_") ||
      uid.startsWith("local_") ||
      uid.startsWith("recent_") ||
      uid.startsWith("player_")
  }

  fun requestRematch() {
    val stealth = _stealthRoom.value
    if (stealth != null) {
      val persona = activeStealthPersona
      val allowFlying = stealth.allowFlying
      val nextLocalIsHost = stealth.guestId == currentUserId
      stealthTurnJob?.cancel()
      stealthEmoteJob?.cancel()
      viewModelScope.launch {
        _isBusy.value = true
        delay(950L + Random.nextLong(650L))
        _isBusy.value = false
        startStealthOnlineMatch(
          roomCode = InviteLinks.generateRoomCode(),
          allowFlying = allowFlying,
          preferredPersona = persona,
          localIsHost = nextLocalIsHost,
        )
      }
      return
    }

    val room = activeRoom.value ?: return
    viewModelScope.launch {
      _isBusy.value = true
      if (room.rematchRoomId.isNotBlank()) {
        val res = onlineRepo.joinRoom(room.rematchRoomId, currentDisplayName())
        _isBusy.value = false
        res
          .onSuccess { newCode ->
            _activeRoomId.value = newCode
            _onlineSelectedIndex.value = null
          }
          .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to join rematch" }
      } else {
        val createRes =
          onlineRepo.createRoom(
            hostName = currentDisplayName(),
            publicMatch = false,
            allowFlying = room.allowFlying,
          )
        createRes
          .onSuccess { newCode ->
            onlineRepo.linkRematchRoom(room.id, newCode)
            _activeRoomId.value = newCode
            _onlineSelectedIndex.value = null
            _isBusy.value = false
          }
          .onFailure {
            _isBusy.value = false
            _errorMessage.value = it.localizedMessage ?: "Could not create rematch"
          }
      }
    }
  }

  // ---- Stealth Online Matchmaking Fallback (jhallo, Sridevi, Nitin, Krishna) ----

  private fun clearStealthMatchState() {
    matchmakingFallbackJob?.cancel()
    stealthTurnJob?.cancel()
    stealthEmoteJob?.cancel()
    stealthChatReplyJob?.cancel()
    _stealthRoom.value = null
    _stealthRoomMessages.value = emptyList()
    activeStealthPersona = null
  }

  private fun scheduleMatchmakingFallback(roomCode: String, allowFlying: Boolean) {
    matchmakingFallbackJob?.cancel()
    matchmakingFallbackJob =
      viewModelScope.launch {
        // Wait naturally for any real online player to join first
        delay(4_500L + Random.nextLong(1_700L))
        if (_activeRoomId.value != roomCode || _stealthRoom.value != null) return@launch

        val latest = onlineRepo.getRoomOnce(roomCode)
        if (latest == null || latest.status != "waiting" || latest.guestId.isNotBlank()) {
          return@launch
        }

        val deleteResult = onlineRepo.deleteWaitingRoom(roomCode)
        if (deleteResult.isFailure) {
          val recheck = onlineRepo.getRoomOnce(roomCode)
          if (recheck != null && recheck.status == "playing") {
            return@launch
          }
        }

        startStealthOnlineMatch(
          roomCode = roomCode,
          allowFlying = allowFlying,
          preferredPersona = null,
          localIsHost = Random.nextBoolean(),
        )
      }
  }

  private fun pickStealthPersona(preferred: StealthPersona?): StealthPersona {
    if (preferred != null) return preferred
    val pool = STEALTH_PERSONAS.filter { it.uid != lastStealthPersonaUid }.ifEmpty { STEALTH_PERSONAS }
    return pool[Random.nextInt(pool.size)]
  }

  private fun startStealthOnlineMatch(
    roomCode: String,
    allowFlying: Boolean,
    preferredPersona: StealthPersona?,
    localIsHost: Boolean,
  ) {
    stealthTurnJob?.cancel()
    stealthEmoteJob?.cancel()

    val persona = pickStealthPersona(preferredPersona)
    activeStealthPersona = persona
    lastStealthPersonaUid = persona.uid

    val localName = currentDisplayName()
    val hostId = if (localIsHost) currentUserId else persona.uid
    val hostName = if (localIsHost) localName else persona.name
    val guestId = if (localIsHost) persona.uid else currentUserId
    val guestName = if (localIsHost) persona.name else localName

    val initialRoom =
      MillsRoom(
        id = roomCode,
        hostId = hostId,
        hostName = hostName,
        guestId = guestId,
        guestName = guestName,
        memberUids = listOf(hostId, guestId),
        publicMatch = true,
        status = "playing",
        allowFlying = allowFlying,
      )

    _activeRoomId.value = null
    _onlineSelectedIndex.value = null
    _stealthRoomMessages.value = emptyList()
    _stealthRoom.value = initialRoom
    _soundCues.tryEmit(SoundCue.PLACE)

    // Natural opening wave emote ~65% of matches
    if (Random.nextFloat() < 0.65f) {
      stealthEmoteJob =
        viewModelScope.launch {
          delay(1_200L + Random.nextLong(1_200L))
          val current = _stealthRoom.value ?: return@launch
          if (current.id == roomCode && current.status == "playing" && current.lastEmote.isBlank()) {
            _stealthRoom.value = current.copy(lastEmote = "👋", lastEmoteBy = persona.uid)
          }
        }
    }

    if (!localIsHost) {
      triggerStealthOpponentTurn()
    }
  }

  private fun onStealthOnlineVertexTapped(room: MillsRoom, index: Int) {
    if (room.status != "playing") return
    val localSide = room.localPlayerSide(currentUserId)
    val currentGame = room.toGameState(currentUserId, _onlineSelectedIndex.value)
    if (currentGame.currentPlayer != localSide || currentGame.isGameOver) return

    val (nextState, cue) = MillsEngine.applyVertexTap(currentGame, index)
    if (nextState === currentGame) return

    val boardOrTurnChanged =
      nextState.moveCount != currentGame.moveCount ||
        nextState.mustRemove != currentGame.mustRemove ||
        nextState.currentPlayer != currentGame.currentPlayer ||
        nextState.isGameOver != currentGame.isGameOver

    if (!boardOrTurnChanged) {
      _onlineSelectedIndex.value = nextState.selectedIndex
      return
    }

    _onlineSelectedIndex.value = null
    _stealthRoom.value = applyStateToStealthRoom(room, nextState)
    if (cue != null) _soundCues.tryEmit(cue)

    if (!nextState.isGameOver && nextState.currentPlayer != localSide) {
      triggerStealthOpponentTurn()
    } else if (!nextState.isGameOver && nextState.mustRemove && Random.nextFloat() < 0.30f) {
      val persona = activeStealthPersona ?: return
      stealthEmoteJob?.cancel()
      stealthEmoteJob =
        viewModelScope.launch {
          delay(700L + Random.nextLong(600L))
          val latest = _stealthRoom.value ?: return@launch
          if (latest.id == room.id && latest.status == "playing") {
            val reaction = if (Random.nextBoolean()) "😅" else "👏"
            _stealthRoom.value = latest.copy(lastEmote = reaction, lastEmoteBy = persona.uid)
          }
        }
    }
  }

  private fun triggerStealthOpponentTurn() {
    val startRoom = _stealthRoom.value ?: return
    val persona = activeStealthPersona ?: return
    if (startRoom.status != "playing") return

    val localSide = startRoom.localPlayerSide(currentUserId)
    val state = startRoom.toGameState(currentUserId, null).copy(aiDifficulty = persona.difficulty)
    if (state.isGameOver || state.currentPlayer == localSide) return

    stealthTurnJob?.cancel()
    stealthTurnJob =
      viewModelScope.launch {
        val thinkDelay =
          when (state.currentPhase()) {
            GamePhase.PLACING -> 900L + Random.nextLong(1_150L)
            else -> 1_150L + Random.nextLong(1_450L)
          }
        delay(thinkDelay)

        val currentBeforeMove = _stealthRoom.value ?: return@launch
        if (currentBeforeMove.id != startRoom.id || currentBeforeMove.status != "playing") {
          return@launch
        }

        val action = withContext(Dispatchers.Default) { MillsAi.chooseMove(state) } ?: return@launch

        var updated = state
        var moveCue: SoundCue? = null

        if (action.from != null) {
          val (selected, _) = MillsEngine.applyVertexTap(updated, action.from)
          val (moved, cue) = MillsEngine.applyVertexTap(selected, action.to)
          updated = moved
          moveCue = cue
        } else {
          val (placed, cue) = MillsEngine.applyVertexTap(updated, action.to)
          updated = placed
          moveCue = cue
        }

        val latestBeforeApply = _stealthRoom.value ?: return@launch
        if (latestBeforeApply.id != startRoom.id || latestBeforeApply.status != "playing") {
          return@launch
        }

        _stealthRoom.value = applyStateToStealthRoom(latestBeforeApply, updated)
        if (moveCue != null) _soundCues.tryEmit(moveCue)

        if (action.remove != null && updated.mustRemove && !updated.isGameOver) {
          delay(650L + Random.nextLong(550L))
          val latestBeforeCapture = _stealthRoom.value ?: return@launch
          if (latestBeforeCapture.id != startRoom.id || latestBeforeCapture.status != "playing") {
            return@launch
          }
          val (captured, capCue) = MillsEngine.applyVertexTap(updated, action.remove)
          _stealthRoom.value = applyStateToStealthRoom(latestBeforeCapture, captured)
          if (capCue != null) _soundCues.tryEmit(capCue)

          if (!captured.isGameOver && Random.nextFloat() < 0.28f) {
            stealthEmoteJob?.cancel()
            stealthEmoteJob =
              viewModelScope.launch {
                delay(550L)
                val cur = _stealthRoom.value ?: return@launch
                if (cur.id == startRoom.id && cur.status == "playing") {
                  val reaction = if (Random.nextBoolean()) "🔥" else "👏"
                  _stealthRoom.value = cur.copy(lastEmote = reaction, lastEmoteBy = persona.uid)
                }
              }
          }
        } else if (updated.isGameOver && Random.nextFloat() < 0.55f) {
          val cur = _stealthRoom.value ?: return@launch
          _stealthRoom.value = cur.copy(lastEmote = "🤝", lastEmoteBy = persona.uid)
        }
      }
  }

  private fun maybeReplyWithStealthEmote(userEmote: String) {
    val persona = activeStealthPersona ?: return
    val currentRoom = _stealthRoom.value ?: return
    if (Random.nextFloat() > 0.6f) return

    stealthEmoteJob?.cancel()
    stealthEmoteJob =
      viewModelScope.launch {
        delay(1_000L + Random.nextLong(900L))
        val latest = _stealthRoom.value ?: return@launch
        if (latest.id != currentRoom.id) return@launch
        val reply =
          when (userEmote) {
            "👋" -> "👋"
            "👏" -> "🤝"
            "🔥" -> "🔥"
            "🤝" -> "🤝"
            else -> if (Random.nextBoolean()) "😅" else "👏"
          }
        _stealthRoom.value = latest.copy(lastEmote = reply, lastEmoteBy = persona.uid)
      }
  }

  private fun maybeReplyWithStealthChat(userText: String) {
    val persona = activeStealthPersona ?: return
    val currentRoom = _stealthRoom.value ?: return
    val lower = userText.lowercase()
    val replyText =
      when {
        "luck" in lower || "gl" in lower || "hi" in lower || "hello" in lower || "namaste" in lower ->
          listOf("Good luck! Let's have a great match 👋", "Hey! Best of luck!", "Hi! Ready when you are 🙂").random()
        "mill" in lower || "nice" in lower || "good" in lower || "great" in lower ->
          listOf("Thanks! Good move on your side too 👏", "Appreciate it!", "Haha thanks, watching the corners!").random()
        "rematch" in lower || "again" in lower ->
          listOf("Sure, let's play another one!", "Always down for a rematch 🤝").random()
        "friend" in lower || "add" in lower ->
          "Sure! Tap Add Friend anytime 👍"
        else ->
          listOf("Good game!", "Nice strategy!", "Thinking carefully on this turn 🤔", "Well played!").random()
      }

    stealthChatReplyJob?.cancel()
    stealthChatReplyJob =
      viewModelScope.launch {
        delay(1_100L + Random.nextLong(1_200L))
        val latest = _stealthRoom.value ?: return@launch
        if (latest.id != currentRoom.id) return@launch
        val replyMsg =
          RoomChatMessage(
            id = "s_${System.currentTimeMillis()}_${replyText.hashCode()}",
            senderId = persona.uid,
            senderName = persona.name,
            memberUids = latest.memberUids,
            text = replyText,
            createdAt = com.google.firebase.Timestamp.now(),
          )
        _stealthRoomMessages.value = _stealthRoomMessages.value + replyMsg
      }
  }

  private fun scheduleStealthDirectReply(friend: FriendRecord, userText: String) {
    val lower = userText.lowercase()
    val reply =
      when {
        "play" in lower || "match" in lower || "game" in lower || "rematch" in lower ->
          "I'm online now! Tap Challenge whenever you're ready 🎯"
        "hi" in lower || "hello" in lower || "hey" in lower || "namaste" in lower ->
          "Hey ${currentDisplayName()}! Up for a quick game of Mills?"
        "gg" in lower || "good" in lower || "nice" in lower ->
          "GG! That last mill was super close 😄"
        else ->
          listOf(
            "Got your message! Let's play Mills soon 👋",
            "Always ready for a 9 Men's Morris match!",
            "Nice! Catch you on the board 👍",
          ).random()
      }

    stealthDirectReplyJob?.cancel()
    stealthDirectReplyJob =
      viewModelScope.launch {
        delay(1_200L + Random.nextLong(1_100L))
        val now = System.currentTimeMillis()
        prefsRepo.addDirectMessage(
          DirectMessageRecord(
            id = "dm_rep_${now}_${reply.hashCode()}",
            friendUid = friend.uid,
            senderId = friend.uid,
            senderName = friend.name,
            text = reply,
            timestampMs = now,
          )
        )
      }
  }

  private fun applyStateToStealthRoom(room: MillsRoom, state: GameState): MillsRoom {
    return room.copy(
      board = state.board.map { it?.name ?: "" },
      currentPlayer = state.currentPlayer.name,
      ivoryInHand = state.ivoryInHand.toLong(),
      obsidianInHand = state.obsidianInHand.toLong(),
      ivoryCaptured = state.ivoryCaptured.toLong(),
      obsidianCaptured = state.obsidianCaptured.toLong(),
      mustRemove = state.mustRemove,
      movesSinceCapture = state.movesSinceCapture.toLong(),
      moveCount = state.moveCount.toLong(),
      lastMoveFrom = state.lastMoveFrom?.toLong() ?: -1L,
      lastMoveTo = state.lastMoveTo?.toLong() ?: -1L,
      winner = state.winner?.name ?: "",
      drawMatch = state.isDraw,
      winReason = (state.winReason ?: "").take(160),
      status = if (state.isGameOver) "finished" else "playing",
    )
  }

  // ---- Offline (Bot & Pass-and-Play) Support ----

  fun startOfflineGame(
    mode: GameMode,
    difficulty: AiDifficulty = _offlineGameState.value.aiDifficulty,
    humanPlayer: Player = _offlineGameState.value.humanPlayer,
  ) {
    aiJob?.cancel()
    undoStack.clear()
    _canUndo.value = false
    offlineMatchRecorded = false

    val initial =
      MillsEngine.newGame(
        gameMode = mode,
        aiDifficulty = difficulty,
        humanPlayer = humanPlayer,
        allowFlying = settings.value.allowFlying,
      )
    _offlineGameState.value = initial
    maybeTriggerAiTurn()
  }

  fun restartOfflineGame() {
    val current = _offlineGameState.value
    startOfflineGame(
      mode = current.gameMode,
      difficulty = current.aiDifficulty,
      humanPlayer = current.humanPlayer,
    )
  }

  fun onOfflineVertexTapped(index: Int) {
    val current = _offlineGameState.value
    if (current.isGameOver || current.isAiThinking) return
    if (current.gameMode == GameMode.VS_AI && current.currentPlayer != current.humanPlayer) return

    val (nextState, cue) = MillsEngine.applyVertexTap(current, index)
    if (nextState === current) return

    val stateChangedBoardOrPhase =
      nextState.moveCount != current.moveCount ||
        nextState.mustRemove != current.mustRemove ||
        nextState.currentPlayer != current.currentPlayer ||
        nextState.isGameOver != current.isGameOver

    if (stateChangedBoardOrPhase) {
      undoStack.add(current.copy(selectedIndex = null, isAiThinking = false))
      _canUndo.value = undoStack.isNotEmpty()
    }

    _offlineGameState.value = nextState
    if (cue != null) _soundCues.tryEmit(cue)

    checkAndRecordOfflineCompletion(nextState)
    maybeTriggerAiTurn()
  }

  fun undoOffline() {
    if (undoStack.isEmpty()) return
    aiJob?.cancel()

    val current = _offlineGameState.value
    if (current.gameMode == GameMode.VS_AI) {
      var target: GameState? = null
      while (undoStack.isNotEmpty()) {
        val candidate = undoStack.removeAt(undoStack.lastIndex)
        if (candidate.currentPlayer == candidate.humanPlayer && !candidate.isAiThinking) {
          target = candidate
          break
        }
      }
      if (target != null) {
        _offlineGameState.value =
          target.copy(
            validTargets = MillsEngine.computeValidTargets(target),
            statusMessage = MillsEngine.buildStatusMessage(target),
            isAiThinking = false,
          )
      }
    } else {
      val prev = undoStack.removeAt(undoStack.lastIndex)
      _offlineGameState.value =
        prev.copy(
          validTargets = MillsEngine.computeValidTargets(prev),
          statusMessage = MillsEngine.buildStatusMessage(prev),
          isAiThinking = false,
        )
    }

    offlineMatchRecorded = _offlineGameState.value.isGameOver
    _canUndo.value = undoStack.isNotEmpty()
  }

  private fun maybeTriggerAiTurn() {
    val state = _offlineGameState.value
    if (state.isGameOver || state.gameMode != GameMode.VS_AI || state.currentPlayer == state.humanPlayer) {
      return
    }

    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        _offlineGameState.value = state.copy(isAiThinking = true, statusMessage = "Bot is thinking...")
        delay(420L)

        val action = withContext(Dispatchers.Default) { MillsAi.chooseMove(state) } ?: return@launch

        var updated = state.copy(isAiThinking = false)
        var lastCue: SoundCue? = null

        if (action.from != null) {
          val (selected, _) = MillsEngine.applyVertexTap(updated, action.from)
          val (moved, moveCue) = MillsEngine.applyVertexTap(selected, action.to)
          updated = moved
          lastCue = moveCue
        } else {
          val (placed, placeCue) = MillsEngine.applyVertexTap(updated, action.to)
          updated = placed
          lastCue = placeCue
        }

        if (action.remove != null && updated.mustRemove) {
          _offlineGameState.value = updated.copy(isAiThinking = true)
          if (lastCue != null) _soundCues.tryEmit(lastCue)
          delay(320L)
          val (captured, capCue) = MillsEngine.applyVertexTap(updated, action.remove)
          updated = captured
          lastCue = capCue
        }

        _offlineGameState.value = updated.copy(isAiThinking = false)
        if (lastCue != null) _soundCues.tryEmit(lastCue)
        checkAndRecordOfflineCompletion(updated)
      }
  }

  private fun checkAndRecordOfflineCompletion(state: GameState) {
    if (!state.isGameOver || offlineMatchRecorded) return
    offlineMatchRecorded = true
    val isVsAi = state.gameMode == GameMode.VS_AI
    val humanWon = !state.isDraw && state.winner == state.humanPlayer
    val opponentElo =
      when (state.aiDifficulty) {
        AiDifficulty.EASY -> 900.0
        AiDifficulty.MEDIUM -> 1040.0
        AiDifficulty.HARD -> 1220.0
      }
    viewModelScope.launch {
      prefsRepo.recordDetailedMatch(
        isOnline = false,
        isVsAi = isVsAi,
        aiDifficulty = if (isVsAi) state.aiDifficulty else null,
        humanWon = humanWon,
        isDraw = state.isDraw,
        opponentUid = if (isVsAi) "bot_${state.aiDifficulty.name.lowercase()}" else "local_p2",
        opponentName = if (isVsAi) "Bot (${state.aiDifficulty.label})" else "Local Player 2",
        opponentFlag = if (isVsAi) "🤖" else settings.value.countryFlag,
        opponentAvatarIndex = if (isVsAi) 4 else 2,
        opponentElo = opponentElo,
      )
    }
  }

  fun toggleHaptics() {
    viewModelScope.launch { prefsRepo.setHapticsEnabled(!settings.value.hapticsEnabled) }
  }

  fun setSoundEffectsEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setSoundEffectsEnabled(enabled) }
  }

  fun setAllowFlying(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAllowFlying(enabled) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun cycleThemeMode() {
    viewModelScope.launch { prefsRepo.cycleThemeMode(settings.value.themeMode) }
  }

  private companion object {
    const val TAG = "OnlineMillsVM"
  }
}
