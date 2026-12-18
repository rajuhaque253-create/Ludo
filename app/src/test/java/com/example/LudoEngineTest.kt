package com.example

import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.PlayerSeat
import com.example.game.SeatType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    private fun twoPlayerSeats() = listOf(
        PlayerSeat(PlayerColor.RED, "Red", SeatType.HUMAN),
        PlayerSeat(PlayerColor.GREEN, "Empty", SeatType.EMPTY),
        PlayerSeat(PlayerColor.YELLOW, "Yellow", SeatType.AI),
        PlayerSeat(PlayerColor.BLUE, "Empty", SeatType.EMPTY)
    )

    @Test
    fun yardTokensOnlyDeployOnSix() {
        val tokens = List(16) { -1 }
        assertEquals(emptyList<Int>(), LudoEngine.getLegalTokenIndices(tokens, 0, 4))
        assertEquals(listOf(0, 1, 2, 3), LudoEngine.getLegalTokenIndices(tokens, 0, 6))
    }

    @Test
    fun exactRollRequiredToReachHome() {
        val tokens = MutableList(16) { -1 }
        tokens[0] = 54 // needs 2 to reach 56
        assertEquals(emptyList<Int>(), LudoEngine.getLegalTokenIndices(tokens, 0, 3))
        assertEquals(listOf(0), LudoEngine.getLegalTokenIndices(tokens, 0, 2))
    }

    @Test
    fun captureWorksOnNonSafeSquareAndProtectsSafeStar() {
        val seats = twoPlayerSeats()
        // Red at progress 12 -> global 12. Yellow at progress 38 -> (26+38)%52 = 12 (non-safe!)
        val tokens = MutableList(16) { -1 }
        tokens[0] = 10 // Red rolls 2 -> lands on global 12
        tokens[LudoEngine.tokenArrayIndex(2, 0)] = 38 // Yellow at global 12

        val outcome = LudoEngine.applyMove(tokens, seats, 0, 0, 2)
        assertEquals(listOf(2 to 0), outcome.capturedKeys)
        assertEquals(-1, outcome.nextTokens[LudoEngine.tokenArrayIndex(2, 0)])
        assertTrue(outcome.bonusTurn)

        // Safe star: Yellow at global 8 -> (26+34)%52 = 8 (star safe!)
        val safeTokens = MutableList(16) { -1 }
        safeTokens[0] = 6 // Red rolls 2 -> global 8
        safeTokens[LudoEngine.tokenArrayIndex(2, 0)] = 34 // Yellow at global 8 (star)
        val safeOutcome = LudoEngine.applyMove(safeTokens, seats, 0, 0, 2)
        assertTrue(safeOutcome.capturedKeys.isEmpty())
        assertTrue(safeOutcome.landedSafe)
        assertFalse(safeOutcome.bonusTurn)
    }

    @Test
    fun fourthTokenHomeTriggersWinAndAiPrefersHome() {
        val seats = twoPlayerSeats()
        val tokens = MutableList(16) { -1 }
        tokens[0] = 56
        tokens[1] = 56
        tokens[2] = 56
        tokens[3] = 52 // needs 4 to win

        val outcome = LudoEngine.applyMove(tokens, seats, 0, 3, 4)
        assertEquals(0, outcome.winnerSeat)
        assertTrue(outcome.reachedHome)

        // AI has token 0 ready to finish on 3, and token 1 in play at 10
        val aiTokens = MutableList(16) { -1 }
        aiTokens[LudoEngine.tokenArrayIndex(2, 0)] = 53
        aiTokens[LudoEngine.tokenArrayIndex(2, 1)] = 10
        val best = LudoEngine.chooseBestAiToken(aiTokens, seats, 2, 3)
        assertNotNull(best)
        assertEquals(0, best)
    }
}
