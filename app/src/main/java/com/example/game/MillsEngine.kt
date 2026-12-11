package com.example.game

object MillsEngine {

  private const val MAX_MOVES_WITHOUT_CAPTURE = 50

  fun newGame(
    gameMode: GameMode,
    aiDifficulty: AiDifficulty,
    humanPlayer: Player = Player.IVORY,
    allowFlying: Boolean = true,
  ): GameState {
    val initial =
      GameState(
        gameMode = gameMode,
        aiDifficulty = aiDifficulty,
        humanPlayer = humanPlayer,
        allowFlying = allowFlying,
      )
    return initial.copy(
      validTargets = computeValidTargets(initial),
      statusMessage = buildStatusMessage(initial),
    )
  }

  fun isPartOfMill(board: List<Player?>, index: Int, player: Player): Boolean {
    if (board[index] != player) return false
    return MillsBoardTopology.millsByVertex[index].any { mill ->
      board[mill[0]] == player && board[mill[1]] == player && board[mill[2]] == player
    }
  }

  fun findAllActiveMills(board: List<Player?>): List<List<Int>> {
    return MillsBoardTopology.allMills.mapNotNull { mill ->
      val p = board[mill[0]]
      if (p != null && board[mill[1]] == p && board[mill[2]] == p) {
        mill.toList()
      } else {
        null
      }
    }
  }

  fun getRemovablePieces(board: List<Player?>, opponent: Player): List<Int> {
    val opponentIndices = board.indices.filter { board[it] == opponent }
    val nonMillIndices = opponentIndices.filter { !isPartOfMill(board, it, opponent) }
    return nonMillIndices.ifEmpty { opponentIndices }
  }

  fun getLegalDestinations(state: GameState, fromIndex: Int): List<Int> {
    if (state.board[fromIndex] != state.currentPlayer) return emptyList()
    val phase = state.currentPhase()
    return when (phase) {
      GamePhase.FLYING -> state.board.indices.filter { state.board[it] == null }
      GamePhase.MOVING ->
        MillsBoardTopology.adjacency[fromIndex].filter { state.board[it] == null }
      else -> emptyList()
    }
  }

  fun hasAnyLegalMove(
    board: List<Player?>,
    player: Player,
    inHand: Int,
    allowFlying: Boolean,
  ): Boolean {
    if (inHand > 0) {
      return board.any { it == null }
    }
    val onBoard = board.count { it == player }
    if (onBoard < 3) return false
    if (allowFlying && onBoard == 3) {
      return board.any { it == null }
    }
    for (i in board.indices) {
      if (board[i] == player) {
        if (MillsBoardTopology.adjacency[i].any { board[it] == null }) {
          return true
        }
      }
    }
    return false
  }

  fun applyVertexTap(state: GameState, index: Int): Pair<GameState, SoundCue?> {
    if (state.isGameOver || index !in 0 until MillsBoardTopology.VERTEX_COUNT) {
      return state to null
    }

    // 1. Capture sub-phase after forming a mill
    if (state.mustRemove) {
      val opponent = state.currentPlayer.opponent()
      val removable = getRemovablePieces(state.board, opponent)
      if (index !in removable) return state to null

      val newBoard = state.board.toMutableList()
      newBoard[index] = null

      val nextState =
        finalizeTurnAfterMove(
          state =
            state.copy(
              board = newBoard,
              mustRemove = false,
              selectedIndex = null,
              ivoryCaptured =
                if (opponent == Player.IVORY) state.ivoryCaptured + 1 else state.ivoryCaptured,
              obsidianCaptured =
                if (opponent == Player.OBSIDIAN) state.obsidianCaptured + 1
                else state.obsidianCaptured,
              movesSinceCapture = 0,
              lastMoveTo = index,
            ),
          justCaptured = true,
        )
      val cue = if (nextState.winner != null) SoundCue.WIN else SoundCue.CAPTURE
      return nextState to cue
    }

    // 2. Placing phase
    val phase = state.currentPhase()
    if (phase == GamePhase.PLACING) {
      if (state.board[index] != null) return state to null
      val player = state.currentPlayer
      val newBoard = state.board.toMutableList()
      newBoard[index] = player
      val newIvoryHand = if (player == Player.IVORY) state.ivoryInHand - 1 else state.ivoryInHand
      val newObsidianHand =
        if (player == Player.OBSIDIAN) state.obsidianInHand - 1 else state.obsidianInHand

      val formedMill = isPartOfMill(newBoard, index, player)
      if (formedMill) {
        val removable = getRemovablePieces(newBoard, player.opponent()).toSet()
        if (removable.isNotEmpty()) {
          val captureState =
            state.copy(
              board = newBoard,
              ivoryInHand = newIvoryHand,
              obsidianInHand = newObsidianHand,
              mustRemove = true,
              selectedIndex = null,
              validTargets = removable,
              activeMills = findAllActiveMills(newBoard),
              lastMoveFrom = null,
              lastMoveTo = index,
              moveCount = state.moveCount + 1,
            )
          return captureState.copy(statusMessage = buildStatusMessage(captureState)) to SoundCue.MILL
        }
      }

      val nextState =
        finalizeTurnAfterMove(
          state =
            state.copy(
              board = newBoard,
              ivoryInHand = newIvoryHand,
              obsidianInHand = newObsidianHand,
              selectedIndex = null,
              lastMoveFrom = null,
              lastMoveTo = index,
              moveCount = state.moveCount + 1,
            ),
          justCaptured = false,
        )
      val cue = if (nextState.winner != null) SoundCue.WIN else SoundCue.PLACE
      return nextState to cue
    }

    // 3. Moving or Flying phase
    val player = state.currentPlayer
    if (state.board[index] == player) {
      // Toggle off if tapping same piece, otherwise select piece
      if (state.selectedIndex == index) {
        val deselected = state.copy(selectedIndex = null)
        return deselected.copy(
          validTargets = computeValidTargets(deselected),
          statusMessage = buildStatusMessage(deselected),
        ) to null
      }
      val destinations = getLegalDestinations(state, index).toSet()
      val selected = state.copy(selectedIndex = index, validTargets = destinations)
      return selected.copy(statusMessage = buildStatusMessage(selected)) to null
    }

    val from = state.selectedIndex ?: return state to null
    if (index !in getLegalDestinations(state, from)) return state to null

    val newBoard = state.board.toMutableList()
    newBoard[from] = null
    newBoard[index] = player

    val formedMill = isPartOfMill(newBoard, index, player)
    if (formedMill) {
      val removable = getRemovablePieces(newBoard, player.opponent()).toSet()
      if (removable.isNotEmpty()) {
        val captureState =
          state.copy(
            board = newBoard,
            mustRemove = true,
            selectedIndex = null,
            validTargets = removable,
            activeMills = findAllActiveMills(newBoard),
            lastMoveFrom = from,
            lastMoveTo = index,
            moveCount = state.moveCount + 1,
          )
        return captureState.copy(statusMessage = buildStatusMessage(captureState)) to SoundCue.MILL
      }
    }

    val nextState =
      finalizeTurnAfterMove(
        state =
          state.copy(
            board = newBoard,
            selectedIndex = null,
            lastMoveFrom = from,
            lastMoveTo = index,
            movesSinceCapture = state.movesSinceCapture + 1,
            moveCount = state.moveCount + 1,
          ),
        justCaptured = false,
      )
    val cue = if (nextState.winner != null) SoundCue.WIN else SoundCue.SLIDE
    return nextState to cue
  }

  private fun finalizeTurnAfterMove(state: GameState, justCaptured: Boolean): GameState {
    val activePlayer = state.currentPlayer
    val nextPlayer = activePlayer.opponent()
    val activeMills = findAllActiveMills(state.board)

    val nextInHand = state.piecesInHand(nextPlayer)
    val nextOnBoard = state.board.count { it == nextPlayer }

    // Win Check 1: Opponent reduced below 3 pieces once placing finishes for them
    if (nextInHand == 0 && nextOnBoard < 3) {
      val winState =
        state.copy(
          activeMills = activeMills,
          winner = activePlayer,
          validTargets = emptySet(),
          winReason = "${nextPlayer.displayName(state.gameMode == GameMode.VS_AI, state.humanPlayer)} has fewer than 3 pieces left.",
        )
      return winState.copy(statusMessage = buildStatusMessage(winState))
    }

    // Win Check 2: Opponent has no legal moves on their upcoming turn
    if (!hasAnyLegalMove(state.board, nextPlayer, nextInHand, state.allowFlying)) {
      val winState =
        state.copy(
          activeMills = activeMills,
          winner = activePlayer,
          validTargets = emptySet(),
          winReason = "${nextPlayer.displayName(state.gameMode == GameMode.VS_AI, state.humanPlayer)} has no legal moves remaining.",
        )
      return winState.copy(statusMessage = buildStatusMessage(winState))
    }

    // Draw Check: 50 consecutive moving/flying half-moves without a capture
    val bothPlaced = state.ivoryInHand == 0 && state.obsidianInHand == 0
    if (bothPlaced && !justCaptured && state.movesSinceCapture >= MAX_MOVES_WITHOUT_CAPTURE) {
      val drawState =
        state.copy(
          activeMills = activeMills,
          isDraw = true,
          validTargets = emptySet(),
          winReason = "Draw agreed after $MAX_MOVES_WITHOUT_CAPTURE moves without a capture.",
        )
      return drawState.copy(statusMessage = buildStatusMessage(drawState))
    }

    val switched =
      state.copy(
        currentPlayer = nextPlayer,
        activeMills = activeMills,
      )
    return switched.copy(
      validTargets = computeValidTargets(switched),
      statusMessage = buildStatusMessage(switched),
    )
  }

  fun computeValidTargets(state: GameState): Set<Int> {
    if (state.isGameOver) return emptySet()
    if (state.mustRemove) {
      return getRemovablePieces(state.board, state.currentPlayer.opponent()).toSet()
    }
    return when (state.currentPhase()) {
      GamePhase.PLACING -> state.board.indices.filter { state.board[it] == null }.toSet()
      GamePhase.MOVING,
      GamePhase.FLYING -> {
        val selected = state.selectedIndex
        if (selected != null) {
          getLegalDestinations(state, selected).toSet()
        } else {
          // Highlight movable pieces belonging to currentPlayer subtly (handled by UI)
          emptySet()
        }
      }
      GamePhase.GAME_OVER -> emptySet()
    }
  }

  fun buildStatusMessage(state: GameState): String {
    val isVsAi = state.gameMode == GameMode.VS_AI
    val playerLabel = state.currentPlayer.displayName(isVsAi, state.humanPlayer)
    if (state.winner != null) {
      val winLabel = state.winner.displayName(isVsAi, state.humanPlayer)
      return "$winLabel wins the match!"
    }
    if (state.isDraw) {
      return "Match ended in a draw"
    }
    if (state.isAiThinking) {
      return "Bot is analyzing the board..."
    }
    if (state.mustRemove) {
      return "Mill formed! Tap an opponent piece to capture"
    }
    return when (state.currentPhase()) {
      GamePhase.PLACING -> {
        val left = state.piecesInHand(state.currentPlayer)
        "$playerLabel's turn • Place a piece ($left left)"
      }
      GamePhase.FLYING -> {
        if (state.selectedIndex != null) {
          "$playerLabel • Tap any empty point to fly"
        } else {
          "$playerLabel's turn • Flying mode (select any piece)"
        }
      }
      GamePhase.MOVING -> {
        if (state.selectedIndex != null) {
          "$playerLabel • Tap a highlighted point to move"
        } else {
          "$playerLabel's turn • Select a piece to slide"
        }
      }
      GamePhase.GAME_OVER -> "Game Over"
    }
  }
}
