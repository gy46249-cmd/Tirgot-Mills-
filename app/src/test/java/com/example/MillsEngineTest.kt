package com.example

import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.MillsAi
import com.example.game.MillsEngine
import com.example.game.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MillsEngineTest {

  @Test
  fun placingPhase_formsMillAndProtectsMillPieces() {
    var state = MillsEngine.newGame(GameMode.PASS_AND_PLAY, AiDifficulty.MEDIUM)
    // Ivory: 0, Obsidian: 8, Ivory: 1, Obsidian: 9, Ivory: 2 (Mill 0-1-2!)
    state = MillsEngine.applyVertexTap(state, 0).first
    state = MillsEngine.applyVertexTap(state, 8).first
    state = MillsEngine.applyVertexTap(state, 1).first
    state = MillsEngine.applyVertexTap(state, 9).first
    state = MillsEngine.applyVertexTap(state, 2).first

    assertTrue(state.mustRemove)
    assertEquals(Player.IVORY, state.currentPlayer)
    assertTrue(8 in state.validTargets)
    assertTrue(9 in state.validTargets)

    // Capture Obsidian piece at 8
    state = MillsEngine.applyVertexTap(state, 8).first
    assertFalse(state.mustRemove)
    assertNull(state.board[8])
    assertEquals(1, state.obsidianCaptured)
    assertEquals(Player.OBSIDIAN, state.currentPlayer)
  }

  @Test
  fun protectedMillRule_cannotCaptureMillPieceUnlessAllAreInMills() {
    // Build a board where Obsidian has a mill at 8-9-10 AND a free piece at 12
    val board = MutableList<Player?>(24) { null }
    board[8] = Player.OBSIDIAN
    board[9] = Player.OBSIDIAN
    board[10] = Player.OBSIDIAN
    board[12] = Player.OBSIDIAN

    val removableWithFreePiece = MillsEngine.getRemovablePieces(board, Player.OBSIDIAN)
    assertEquals(listOf(12), removableWithFreePiece)

    // Remove the free piece at 12 -> now ALL Obsidian pieces are in a mill, so all are removable
    board[12] = null
    val removableAllInMill = MillsEngine.getRemovablePieces(board, Player.OBSIDIAN)
    assertEquals(listOf(8, 9, 10), removableAllInMill)
  }

  @Test
  fun flyingPhase_activatesAtThreePiecesAndWinsWhenOpponentDropsToTwo() {
    val board = MutableList<Player?>(24) { null }
    // Ivory has 3 pieces (0, 1, 16) -> can fly!
    board[0] = Player.IVORY
    board[1] = Player.IVORY
    board[16] = Player.IVORY
    // Obsidian has 3 pieces (8, 9, 20)
    board[8] = Player.OBSIDIAN
    board[9] = Player.OBSIDIAN
    board[20] = Player.OBSIDIAN

    var state =
      MillsEngine.newGame(GameMode.PASS_AND_PLAY, AiDifficulty.MEDIUM, allowFlying = true)
        .copy(
          board = board,
          ivoryInHand = 0,
          obsidianInHand = 0,
          currentPlayer = Player.IVORY,
        )
    assertEquals(GamePhase.FLYING, state.currentPhase())

    // Select piece at 16 and fly to 2 to complete mill (0, 1, 2)
    state = MillsEngine.applyVertexTap(state, 16).first
    assertEquals(16, state.selectedIndex)
    assertTrue(2 in state.validTargets)

    state = MillsEngine.applyVertexTap(state, 2).first
    assertTrue(state.mustRemove)

    // Capture Obsidian piece at 20 -> Obsidian drops to 2 pieces -> Ivory wins!
    state = MillsEngine.applyVertexTap(state, 20).first
    assertTrue(state.isGameOver)
    assertEquals(Player.IVORY, state.winner)
  }

  @Test
  fun ai_choosesValidMove() {
    val state = MillsEngine.newGame(GameMode.VS_AI, AiDifficulty.HARD)
    val afterHuman = MillsEngine.applyVertexTap(state, 9).first
    val aiMove = MillsAi.chooseMove(afterHuman)
    assertNotNull(aiMove)
    assertNull(afterHuman.board[aiMove!!.to])
  }

  @Test
  fun inviteLinks_extractsCodeFromMessageAndUrls() {
    val msg = com.example.data.InviteLinks.buildShareMessage("govind", "M7K4PQ")
    assertTrue(msg.contains("In the game I'm govind"))
    assertEquals("M7K4PQ", com.example.data.InviteLinks.extractRoomCode(msg))
    assertEquals(
      "M7K4PQ",
      com.example.data.InviteLinks.extractRoomCode("millsplay://join?room=m7k4pq"),
    )
    assertEquals("M7K4PQ", com.example.data.InviteLinks.extractRoomCode("m7k4pq"))
  }
}
