package com.example.game

object LudoEngine {
    const val HOME_PROGRESS = 56
    const val TRACK_END_PROGRESS = 50

    fun activeSeatsForPlayerCount(count: Int): List<Int> = when (count) {
        2 -> listOf(0, 2) // Diagonally opposite: Red & Yellow
        3 -> listOf(0, 1, 2) // Red, Green, Yellow
        else -> listOf(0, 1, 2, 3) // All 4
    }

    fun tokenArrayIndex(seatIndex: Int, tokenIndex: Int): Int = seatIndex * 4 + tokenIndex

    fun getLegalTokenIndices(tokens: List<Int>, seatIndex: Int, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        val legal = mutableListOf<Int>()
        for (tokenIdx in 0..3) {
            val progress = tokens.getOrElse(tokenArrayIndex(seatIndex, tokenIdx)) { -1 }
            if (progress == -1) {
                if (diceValue == 6) legal.add(tokenIdx)
            } else if (progress < HOME_PROGRESS && progress + diceValue <= HOME_PROGRESS) {
                legal.add(tokenIdx)
            }
        }
        return legal
    }

    fun targetProgress(currentProgress: Int, diceValue: Int): Int {
        return if (currentProgress == -1) 0 else (currentProgress + diceValue).coerceAtMost(HOME_PROGRESS)
    }

    fun applyMove(
        tokens: List<Int>,
        seats: List<PlayerSeat>,
        seatIndex: Int,
        tokenIndex: Int,
        diceValue: Int
    ): MoveOutcome {
        val color = PlayerColor.fromSeat(seatIndex)
        val playerName = seats.getOrNull(seatIndex)?.name ?: color.label
        val updated = tokens.toMutableList()
        val idx = tokenArrayIndex(seatIndex, tokenIndex)
        val currentProgress = updated[idx]
        val nextProgress = targetProgress(currentProgress, diceValue)
        updated[idx] = nextProgress

        val capturedKeys = mutableListOf<Pair<Int, Int>>()
        val targetGlobal = LudoBoardGeometry.toGlobalTrackIndex(color, nextProgress)
        val landedSafe = targetGlobal != null && targetGlobal in LudoBoardGeometry.safeGlobalIndices

        // Capture opponent tokens if landing on a non-safe outer track cell
        if (targetGlobal != null && !landedSafe) {
            for (otherSeat in 0..3) {
                if (otherSeat == seatIndex) continue
                val seatType = seats.getOrNull(otherSeat)?.type ?: SeatType.EMPTY
                if (seatType == SeatType.EMPTY) continue
                val otherColor = PlayerColor.fromSeat(otherSeat)
                for (otherToken in 0..3) {
                    val otherIdx = tokenArrayIndex(otherSeat, otherToken)
                    val otherProgress = updated[otherIdx]
                    val otherGlobal = LudoBoardGeometry.toGlobalTrackIndex(otherColor, otherProgress)
                    if (otherGlobal == targetGlobal) {
                        updated[otherIdx] = -1
                        capturedKeys.add(otherSeat to otherToken)
                    }
                }
            }
        }

        val reachedHome = nextProgress == HOME_PROGRESS
        val hasWon = (0..3).all { updated[tokenArrayIndex(seatIndex, it)] == HOME_PROGRESS }

        var scoreDelta = if (currentProgress == -1) 15 else diceValue * 2
        if (capturedKeys.isNotEmpty()) scoreDelta += capturedKeys.size * 50
        if (reachedHome) scoreDelta += 100
        if (hasWon) scoreDelta += 250

        val bonusTurn = !hasWon && (diceValue == 6 || capturedKeys.isNotEmpty() || reachedHome)

        val actionText = when {
            hasWon -> "$playerName finished all 4 tokens and won!"
            capturedKeys.isNotEmpty() -> "$playerName captured an opponent! Bonus roll!"
            reachedHome -> "$playerName reached Home! Bonus roll!"
            currentProgress == -1 -> "$playerName deployed a token on a 6!"
            diceValue == 6 -> "$playerName moved $diceValue — bonus roll!"
            else -> "$playerName moved $diceValue steps"
        }

        return MoveOutcome(
            nextTokens = updated,
            capturedKeys = capturedKeys,
            reachedHome = reachedHome,
            bonusTurn = bonusTurn,
            scoreDelta = scoreDelta,
            landedSafe = landedSafe,
            actionText = actionText,
            winnerSeat = if (hasWon) seatIndex else null
        )
    }

    fun nextActiveSeat(currentSeat: Int, seats: List<PlayerSeat>): Int {
        for (offset in 1..4) {
            val candidate = (currentSeat + offset) % 4
            val type = seats.getOrNull(candidate)?.type ?: SeatType.EMPTY
            if (type != SeatType.EMPTY) return candidate
        }
        return currentSeat
    }

    /**
     * Heuristic AI selecting the highest-value legal token move.
     */
    fun chooseBestAiToken(
        tokens: List<Int>,
        seats: List<PlayerSeat>,
        seatIndex: Int,
        diceValue: Int
    ): Int? {
        val legal = getLegalTokenIndices(tokens, seatIndex, diceValue)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val myColor = PlayerColor.fromSeat(seatIndex)
        var bestToken = legal.first()
        var bestScore = Int.MIN_VALUE

        for (tokenIdx in legal) {
            val curr = tokens[tokenArrayIndex(seatIndex, tokenIdx)]
            val next = targetProgress(curr, diceValue)
            var heuristic = 0

            // 1. Reaching Home is top priority
            if (next == HOME_PROGRESS) heuristic += 10_000

            // 2. Capture opponent check
            val nextGlobal = LudoBoardGeometry.toGlobalTrackIndex(myColor, next)
            val isNextSafe = nextGlobal != null && nextGlobal in LudoBoardGeometry.safeGlobalIndices
            if (nextGlobal != null && !isNextSafe) {
                var captures = 0
                var maxVictimProgress = 0
                for (otherSeat in 0..3) {
                    if (otherSeat == seatIndex) continue
                    if (seats.getOrNull(otherSeat)?.type == SeatType.EMPTY) continue
                    val otherColor = PlayerColor.fromSeat(otherSeat)
                    for (ot in 0..3) {
                        val op = tokens[tokenArrayIndex(otherSeat, ot)]
                        if (LudoBoardGeometry.toGlobalTrackIndex(otherColor, op) == nextGlobal) {
                            captures++
                            maxVictimProgress = maxOf(maxVictimProgress, op)
                        }
                    }
                }
                if (captures > 0) {
                    heuristic += 5_000 + captures * 800 + maxVictimProgress * 15
                }
            }

            // 3. Entering safe zone or home stretch
            if (isNextSafe) heuristic += 1_200
            if (curr <= TRACK_END_PROGRESS && next in 51..55) heuristic += 1_800

            // 4. Exiting yard on a 6 to maximize active tokens
            if (curr == -1) heuristic += 2_200

            // 5. Threat assessment: escape danger if currently vulnerable, avoid stepping right ahead of enemy
            val currGlobal = LudoBoardGeometry.toGlobalTrackIndex(myColor, curr)
            val currSafe = currGlobal != null && currGlobal in LudoBoardGeometry.safeGlobalIndices
            if (currGlobal != null && !currSafe) {
                val dangerNow = countOpponentsBehind(tokens, seats, seatIndex, currGlobal)
                heuristic += dangerNow * 450
            }
            if (nextGlobal != null && !isNextSafe) {
                val dangerNext = countOpponentsBehind(tokens, seats, seatIndex, nextGlobal)
                heuristic -= dangerNext * 400
            }

            // 6. Prefer advancing furthest token slightly for tie-breaking
            heuristic += next * 12

            if (heuristic > bestScore) {
                bestScore = heuristic
                bestToken = tokenIdx
            }
        }
        return bestToken
    }

    private fun countOpponentsBehind(
        tokens: List<Int>,
        seats: List<PlayerSeat>,
        mySeat: Int,
        targetGlobal: Int
    ): Int {
        var threats = 0
        for (otherSeat in 0..3) {
            if (otherSeat == mySeat) continue
            if (seats.getOrNull(otherSeat)?.type == SeatType.EMPTY) continue
            val otherColor = PlayerColor.fromSeat(otherSeat)
            for (ot in 0..3) {
                val op = tokens[tokenArrayIndex(otherSeat, ot)]
                val og = LudoBoardGeometry.toGlobalTrackIndex(otherColor, op) ?: continue
                val dist = (targetGlobal - og + 52) % 52
                if (dist in 1..6) threats++
            }
        }
        return threats
    }
}
