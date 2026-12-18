package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight

enum class PlayerColor(
    val seatIndex: Int,
    val label: String,
    val mainColor: Color,
    val darkColor: Color,
    val lightColor: Color,
    val startTrackIndex: Int
) {
    RED(0, "Red", LudoRed, LudoRedDark, LudoRedLight, 0),
    GREEN(1, "Green", LudoGreen, LudoGreenDark, LudoGreenLight, 13),
    YELLOW(2, "Yellow", LudoYellow, LudoYellowDark, LudoYellowLight, 26),
    BLUE(3, "Blue", LudoBlue, LudoBlueDark, LudoBlueLight, 39);

    companion object {
        fun fromSeat(seatIndex: Int): PlayerColor =
            entries.firstOrNull { it.seatIndex == seatIndex } ?: RED
    }
}

enum class SeatType {
    HUMAN,
    AI,
    EMPTY;

    companion object {
        fun safeParse(raw: String): SeatType =
            entries.firstOrNull { it.name == raw } ?: EMPTY
    }
}

enum class TurnPhase {
    ROLL,
    MOVE,
    GAME_OVER;

    companion object {
        fun safeParse(raw: String): TurnPhase =
            entries.firstOrNull { it.name == raw } ?: ROLL
    }
}

enum class GameMode {
    PASS_AND_PLAY,
    VS_AI,
    ONLINE_MULTIPLAYER
}

data class PlayerSeat(
    val color: PlayerColor,
    val name: String,
    val type: SeatType,
    val uid: String = "",
    val score: Int = 0,
    val captures: Int = 0
)

data class MoveOutcome(
    val nextTokens: List<Int>,
    val capturedKeys: List<Pair<Int, Int>>, // (seatIndex, tokenIndex)
    val reachedHome: Boolean,
    val bonusTurn: Boolean,
    val scoreDelta: Int,
    val landedSafe: Boolean,
    val actionText: String,
    val winnerSeat: Int?
)

data class LocalMatchState(
    val mode: GameMode = GameMode.VS_AI,
    val roomCode: String? = null,
    val seats: List<PlayerSeat> = emptyList(),
    val tokens: List<Int> = List(16) { -1 },
    val currentTurnSeat: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.ROLL,
    val diceValue: Int = 1,
    val hasRolledThisTurn: Boolean = false,
    val consecutiveSixes: Int = 0,
    val isDiceRolling: Boolean = false,
    val isAnimatingMove: Boolean = false,
    val animatingTokenKey: Pair<Int, Int>? = null, // (seat, tokenIndex)
    val movableTokenIndices: List<Int> = emptyList(),
    val winnerSeat: Int? = null,
    val lastActionText: String = "Roll the dice to begin!",
    val turnCounter: Int = 0,
    val statsRecorded: Boolean = false
)
