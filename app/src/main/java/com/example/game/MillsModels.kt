package com.example.game

enum class Player {
  IVORY,
  OBSIDIAN;

  fun opponent(): Player = if (this == IVORY) OBSIDIAN else IVORY

  fun displayName(isVsAi: Boolean = false, humanPlayer: Player = IVORY): String {
    return when {
      isVsAi && this != humanPlayer -> "Bot"
      this == IVORY -> "Ivory"
      else -> "Obsidian"
    }
  }
}

enum class GameMode {
  VS_AI,
  PASS_AND_PLAY,
}

enum class AiDifficulty(val label: String, val subtitle: String) {
  EASY("Casual", "Relaxed play"),
  MEDIUM("Tactician", "Balanced challenge"),
  HARD("Master", "Deep lookahead"),
}

enum class GamePhase {
  PLACING,
  MOVING,
  FLYING,
  GAME_OVER,
}

enum class SoundCue {
  PLACE,
  SLIDE,
  MILL,
  CAPTURE,
  WIN,
}

data class GameState(
  val board: List<Player?> = List(24) { null },
  val currentPlayer: Player = Player.IVORY,
  val ivoryInHand: Int = 9,
  val obsidianInHand: Int = 9,
  val ivoryCaptured: Int = 0,
  val obsidianCaptured: Int = 0,
  val selectedIndex: Int? = null,
  val mustRemove: Boolean = false,
  val validTargets: Set<Int> = emptySet(),
  val activeMills: List<List<Int>> = emptyList(),
  val lastMoveFrom: Int? = null,
  val lastMoveTo: Int? = null,
  val winner: Player? = null,
  val isDraw: Boolean = false,
  val winReason: String? = null,
  val movesSinceCapture: Int = 0,
  val moveCount: Int = 0,
  val allowFlying: Boolean = true,
  val gameMode: GameMode = GameMode.VS_AI,
  val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
  val humanPlayer: Player = Player.IVORY,
  val isAiThinking: Boolean = false,
  val statusMessage: String = "Ivory's turn • Place a piece",
) {
  val isGameOver: Boolean
    get() = winner != null || isDraw

  fun piecesInHand(player: Player): Int = if (player == Player.IVORY) ivoryInHand else obsidianInHand

  fun piecesOnBoard(player: Player): Int = board.count { it == player }

  fun currentPhase(): GamePhase {
    if (isGameOver) return GamePhase.GAME_OVER
    val inHand = piecesInHand(currentPlayer)
    if (inHand > 0) return GamePhase.PLACING
    if (allowFlying && piecesOnBoard(currentPlayer) == 3) return GamePhase.FLYING
    return GamePhase.MOVING
  }
}
