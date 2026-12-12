package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoardSkin
import com.example.data.DirectMessageRecord
import com.example.data.FriendRecord
import com.example.data.MillsSettings
import com.example.data.PreferencesRepository
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GameState
import com.example.game.MillsAi
import com.example.game.MillsEngine
import com.example.game.Player
import com.example.game.SoundCue
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OfflineMillsViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val prefsRepo = PreferencesRepository(application.applicationContext)

  val settings: StateFlow<MillsSettings> =
    prefsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = MillsSettings(),
    )

  private val _gameState =
    MutableStateFlow(
      MillsEngine.newGame(
        gameMode = GameMode.VS_AI,
        aiDifficulty = AiDifficulty.MEDIUM,
        humanPlayer = Player.IVORY,
        allowFlying = true,
      )
    )
  val gameState: StateFlow<GameState> = _gameState.asStateFlow()

  private val undoStack = mutableListOf<GameState>()
  private val _canUndo = MutableStateFlow(false)
  val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

  private val _soundCues = MutableSharedFlow<SoundCue>(extraBufferCapacity = 4)
  val soundCues: SharedFlow<SoundCue> = _soundCues.asSharedFlow()

  private var aiJob: Job? = null
  private var matchRecorded = false

  fun startNewGame(
    mode: GameMode,
    difficulty: AiDifficulty = _gameState.value.aiDifficulty,
    humanPlayer: Player = _gameState.value.humanPlayer,
  ) {
    aiJob?.cancel()
    undoStack.clear()
    _canUndo.value = false
    matchRecorded = false

    val initial =
      MillsEngine.newGame(
        gameMode = mode,
        aiDifficulty = difficulty,
        humanPlayer = humanPlayer,
        allowFlying = settings.value.allowFlying,
      )
    _gameState.value = initial
    maybeTriggerAiTurn()
  }

  fun restartGame() {
    val current = _gameState.value
    startNewGame(
      mode = current.gameMode,
      difficulty = current.aiDifficulty,
      humanPlayer = current.humanPlayer,
    )
  }

  fun onVertexTapped(index: Int) {
    val current = _gameState.value
    if (current.isGameOver || current.isAiThinking) return
    if (current.gameMode == GameMode.VS_AI && current.currentPlayer != current.humanPlayer) return

    val (nextState, cue) = MillsEngine.applyVertexTap(current, index)
    if (nextState === current) return

    val stateChanged =
      nextState.moveCount != current.moveCount ||
        nextState.mustRemove != current.mustRemove ||
        nextState.currentPlayer != current.currentPlayer ||
        nextState.isGameOver != current.isGameOver

    if (stateChanged) {
      undoStack.add(current.copy(selectedIndex = null, isAiThinking = false))
      _canUndo.value = undoStack.isNotEmpty()
    }

    _gameState.value = nextState
    if (cue != null) _soundCues.tryEmit(cue)

    checkAndRecordCompletion(nextState)
    maybeTriggerAiTurn()
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    aiJob?.cancel()

    val current = _gameState.value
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
        _gameState.value =
          target.copy(
            validTargets = MillsEngine.computeValidTargets(target),
            statusMessage = MillsEngine.buildStatusMessage(target),
            isAiThinking = false,
          )
      }
    } else {
      val prev = undoStack.removeAt(undoStack.lastIndex)
      _gameState.value =
        prev.copy(
          validTargets = MillsEngine.computeValidTargets(prev),
          statusMessage = MillsEngine.buildStatusMessage(prev),
          isAiThinking = false,
        )
    }

    matchRecorded = _gameState.value.isGameOver
    _canUndo.value = undoStack.isNotEmpty()
  }

  private fun maybeTriggerAiTurn() {
    val state = _gameState.value
    if (state.isGameOver || state.gameMode != GameMode.VS_AI || state.currentPlayer == state.humanPlayer) {
      return
    }

    aiJob?.cancel()
    aiJob =
      viewModelScope.launch {
        _gameState.value = state.copy(isAiThinking = true, statusMessage = "Bot is thinking...")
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
          _gameState.value = updated.copy(isAiThinking = true)
          if (lastCue != null) _soundCues.tryEmit(lastCue)
          delay(320L)
          val (captured, capCue) = MillsEngine.applyVertexTap(updated, action.remove)
          updated = captured
          lastCue = capCue
        }

        _gameState.value = updated.copy(isAiThinking = false)
        if (lastCue != null) _soundCues.tryEmit(lastCue)
        checkAndRecordCompletion(updated)
      }
  }

  private fun checkAndRecordCompletion(state: GameState) {
    if (!state.isGameOver || matchRecorded) return
    matchRecorded = true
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

  fun setLocalPlayerName(name: String) {
    viewModelScope.launch { prefsRepo.setLocalPlayerName(name) }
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

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun cycleThemeMode() {
    viewModelScope.launch { prefsRepo.cycleThemeMode(settings.value.themeMode) }
  }

  fun addFriend(uid: String, name: String, flag: String, avatarIndex: Int, elo: Int) {
    val cleanUid =
      uid.trim().ifBlank {
        "player_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
      }
    viewModelScope.launch {
      prefsRepo.addOrUpdateFriend(
        FriendRecord(
          uid = cleanUid,
          name = name,
          flag = flag,
          avatarIndex = avatarIndex,
          elo = elo,
        )
      )
    }
  }

  fun removeFriend(friendUid: String) {
    viewModelScope.launch { prefsRepo.removeFriend(friendUid) }
  }

  fun sendDirectMessage(friend: FriendRecord, text: String) {
    val clean = text.trim().take(240)
    if (clean.isEmpty()) return
    val now = System.currentTimeMillis()
    viewModelScope.launch {
      prefsRepo.addDirectMessage(
        DirectMessageRecord(
          id = "loc_${now}_${clean.hashCode()}",
          friendUid = friend.uid,
          senderId = "local",
          senderName = settings.value.localPlayerName,
          text = clean,
          timestampMs = now,
        )
      )
    }
  }
}
