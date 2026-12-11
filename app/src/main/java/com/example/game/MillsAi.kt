package com.example.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class AiTurnAction(
  val from: Int?, // null during PLACING phase
  val to: Int,
  val remove: Int?, // non-null if move completes a mill
)

object MillsAi {

  private const val WIN_SCORE = 100_000

  fun chooseMove(state: GameState): AiTurnAction? {
    val aiPlayer = state.currentPlayer
    val searchState = SearchState.fromGameState(state)
    val moves = generateMoves(searchState, aiPlayer)
    if (moves.isEmpty()) return null

    if (state.aiDifficulty == AiDifficulty.EASY) {
      val scored =
        moves.map { move ->
          val child = applyMove(searchState, move, aiPlayer)
          move to evaluate(child, aiPlayer) + Random.nextInt(-18, 19)
        }.sortedByDescending { it.second }
      val poolSize = min(3, scored.size)
      return scored[Random.nextInt(poolSize)].first
    }

    val depth =
      when (state.aiDifficulty) {
        AiDifficulty.EASY -> 1
        AiDifficulty.MEDIUM -> 2
        AiDifficulty.HARD -> if (searchState.inHand(aiPlayer) > 0) 3 else 4
      }

    var bestScore = Int.MIN_VALUE
    val bestMoves = mutableListOf<AiTurnAction>()
    var alpha = Int.MIN_VALUE / 2
    val beta = Int.MAX_VALUE / 2

    val orderedMoves = orderMoves(searchState, moves, aiPlayer)
    for (move in orderedMoves) {
      val child = applyMove(searchState, move, aiPlayer)
      val score = -negamax(child, depth - 1, -beta, -alpha, aiPlayer.opponent())
      if (score > bestScore) {
        bestScore = score
        bestMoves.clear()
        bestMoves.add(move)
      } else if (score == bestScore) {
        bestMoves.add(move)
      }
      alpha = max(alpha, score)
    }

    return bestMoves.randomOrNull() ?: moves.first()
  }

  private fun negamax(
    state: SearchState,
    depth: Int,
    alphaInit: Int,
    beta: Int,
    player: Player,
  ): Int {
    val opponent = player.opponent()

    // Terminal checks for player about to move
    val playerHand = state.inHand(player)
    val playerBoardCount = state.countOnBoard(player)
    if (playerHand == 0 && playerBoardCount < 3) {
      return -WIN_SCORE - depth
    }
    val moves = generateMoves(state, player)
    if (moves.isEmpty()) {
      return -WIN_SCORE - depth
    }
    if (depth <= 0) {
      return evaluate(state, player)
    }

    var alpha = alphaInit
    var best = Int.MIN_VALUE / 2
    val ordered = if (depth >= 2) orderMoves(state, moves, player) else moves

    for (move in ordered) {
      val child = applyMove(state, move, player)
      val score = -negamax(child, depth - 1, -beta, -alpha, opponent)
      if (score > best) best = score
      if (best > alpha) alpha = best
      if (alpha >= beta) break
    }
    return best
  }

  private fun orderMoves(
    state: SearchState,
    moves: List<AiTurnAction>,
    player: Player,
  ): List<AiTurnAction> {
    val opponent = player.opponent()
    return moves.sortedByDescending { move ->
      var priority = 0
      if (move.remove != null) priority += 1000
      // Prefer blocking opponent's 2-in-a-row threats
      if (wouldBlockMill(state.board, move.to, opponent)) priority += 250
      // Prefer building 2-in-a-row
      if (wouldCreateThreat(state.board, move.to, move.from, player)) priority += 120
      // Central intersections (9, 11, 13, 15) are stronger strategically
      if (move.to in intArrayOf(9, 11, 13, 15)) priority += 25
      priority
    }
  }

  private fun wouldBlockMill(board: IntArray, index: Int, opponent: Player): Boolean {
    val oppCode = opponent.code()
    for (mill in MillsBoardTopology.millsByVertex[index]) {
      var oppCount = 0
      for (v in mill) {
        if (board[v] == oppCode) oppCount++
      }
      if (oppCount == 2) return true
    }
    return false
  }

  private fun wouldCreateThreat(
    board: IntArray,
    to: Int,
    from: Int?,
    player: Player,
  ): Boolean {
    val pCode = player.code()
    for (mill in MillsBoardTopology.millsByVertex[to]) {
      var ownCount = 0
      var emptyCount = 0
      for (v in mill) {
        if (v == to || v == from) continue
        if (board[v] == pCode) ownCount++ else if (board[v] == 0) emptyCount++
      }
      if (ownCount == 1 && emptyCount == 1) return true
    }
    return false
  }

  private fun evaluate(state: SearchState, perspective: Player): Int {
    val me = perspective.code()
    val opp = perspective.opponent().code()
    val b = state.board

    var myCount = 0
    var oppCount = 0
    var myMobility = 0
    var oppMobility = 0
    var myBlocked = 0
    var oppBlocked = 0

    for (i in 0 until 24) {
      when (b[i]) {
        me -> {
          myCount++
          var freeNeighbors = 0
          for (n in MillsBoardTopology.adjacency[i]) {
            if (b[n] == 0) freeNeighbors++
          }
          myMobility += freeNeighbors
          if (freeNeighbors == 0) myBlocked++
        }
        opp -> {
          oppCount++
          var freeNeighbors = 0
          for (n in MillsBoardTopology.adjacency[i]) {
            if (b[n] == 0) freeNeighbors++
          }
          oppMobility += freeNeighbors
          if (freeNeighbors == 0) oppBlocked++
        }
      }
    }

    var myMills = 0
    var oppMills = 0
    var myTwoInRow = 0
    var oppTwoInRow = 0

    for (mill in MillsBoardTopology.allMills) {
      val a = b[mill[0]]
      val c = b[mill[1]]
      val d = b[mill[2]]
      val myInMill = (if (a == me) 1 else 0) + (if (c == me) 1 else 0) + (if (d == me) 1 else 0)
      val oppInMill = (if (a == opp) 1 else 0) + (if (c == opp) 1 else 0) + (if (d == opp) 1 else 0)
      val emptyInMill = 3 - myInMill - oppInMill

      if (myInMill == 3) myMills++
      else if (oppInMill == 3) oppMills++
      else if (myInMill == 2 && emptyInMill == 1) myTwoInRow++
      else if (oppInMill == 2 && emptyInMill == 1) oppTwoInRow++
    }

    val myTotal = myCount + state.inHand(perspective)
    val oppTotal = oppCount + state.inHand(perspective.opponent())

    val pieceScore = (myTotal - oppTotal) * 140
    val millScore = (myMills - oppMills) * 55
    val threatScore = (myTwoInRow - oppTwoInRow) * 28
    val mobilityScore = (myMobility - oppMobility) * 8
    val blockedScore = (oppBlocked - myBlocked) * 18

    return pieceScore + millScore + threatScore + mobilityScore + blockedScore
  }

  private fun generateMoves(state: SearchState, player: Player): List<AiTurnAction> {
    val result = ArrayList<AiTurnAction>(32)
    val b = state.board
    val pCode = player.code()
    val opp = player.opponent()
    val inHand = state.inHand(player)

    if (inHand > 0) {
      for (to in 0 until 24) {
        if (b[to] == 0) {
          b[to] = pCode
          if (isMillAt(b, to, pCode)) {
            val removables = removableIndices(b, opp.code())
            for (rem in removables) {
              result.add(AiTurnAction(from = null, to = to, remove = rem))
            }
          } else {
            result.add(AiTurnAction(from = null, to = to, remove = null))
          }
          b[to] = 0
        }
      }
      return result
    }

    val onBoard = state.countOnBoard(player)
    if (onBoard < 3) return emptyList()
    val canFly = state.allowFlying && onBoard == 3

    for (from in 0 until 24) {
      if (b[from] != pCode) continue
      if (canFly) {
        for (to in 0 until 24) {
          if (b[to] == 0) {
            appendSlideMove(b, from, to, pCode, opp.code(), result)
          }
        }
      } else {
        for (to in MillsBoardTopology.adjacency[from]) {
          if (b[to] == 0) {
            appendSlideMove(b, from, to, pCode, opp.code(), result)
          }
        }
      }
    }
    return result
  }

  private fun appendSlideMove(
    b: IntArray,
    from: Int,
    to: Int,
    pCode: Int,
    oppCode: Int,
    out: MutableList<AiTurnAction>,
  ) {
    b[from] = 0
    b[to] = pCode
    if (isMillAt(b, to, pCode)) {
      val removables = removableIndices(b, oppCode)
      for (rem in removables) {
        out.add(AiTurnAction(from = from, to = to, remove = rem))
      }
    } else {
      out.add(AiTurnAction(from = from, to = to, remove = null))
    }
    b[to] = 0
    b[from] = pCode
  }

  private fun applyMove(state: SearchState, move: AiTurnAction, player: Player): SearchState {
    val nextBoard = state.board.copyOf()
    val pCode = player.code()
    if (move.from != null) {
      nextBoard[move.from] = 0
    }
    nextBoard[move.to] = pCode
    if (move.remove != null) {
      nextBoard[move.remove] = 0
    }
    return SearchState(
      board = nextBoard,
      ivoryHand = if (player == Player.IVORY && move.from == null) state.ivoryHand - 1 else state.ivoryHand,
      obsidianHand =
        if (player == Player.OBSIDIAN && move.from == null) state.obsidianHand - 1
        else state.obsidianHand,
      allowFlying = state.allowFlying,
    )
  }

  private fun isMillAt(b: IntArray, index: Int, pCode: Int): Boolean {
    for (mill in MillsBoardTopology.millsByVertex[index]) {
      if (b[mill[0]] == pCode && b[mill[1]] == pCode && b[mill[2]] == pCode) return true
    }
    return false
  }

  private fun removableIndices(b: IntArray, oppCode: Int): List<Int> {
    val allOpp = ArrayList<Int>(9)
    val nonMillOpp = ArrayList<Int>(9)
    for (i in 0 until 24) {
      if (b[i] == oppCode) {
        allOpp.add(i)
        if (!isMillAt(b, i, oppCode)) {
          nonMillOpp.add(i)
        }
      }
    }
    return nonMillOpp.ifEmpty { allOpp }
  }

  private fun Player.code(): Int = if (this == Player.IVORY) 1 else 2

  private class SearchState(
    val board: IntArray,
    val ivoryHand: Int,
    val obsidianHand: Int,
    val allowFlying: Boolean,
  ) {
    fun inHand(player: Player): Int = if (player == Player.IVORY) ivoryHand else obsidianHand

    fun countOnBoard(player: Player): Int {
      val c = player.code()
      var count = 0
      for (v in board) if (v == c) count++
      return count
    }

    companion object {
      fun fromGameState(state: GameState): SearchState {
        val arr = IntArray(24) { idx ->
          when (state.board[idx]) {
            Player.IVORY -> 1
            Player.OBSIDIAN -> 2
            null -> 0
          }
        }
        return SearchState(arr, state.ivoryInHand, state.obsidianInHand, state.allowFlying)
      }
    }
  }
}
