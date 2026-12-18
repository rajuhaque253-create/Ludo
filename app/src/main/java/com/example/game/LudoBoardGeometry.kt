package com.example.game

data class BoardPoint(val row: Float, val col: Float)

object LudoBoardGeometry {
    // 52-cell outer main track in clockwise order starting at Red's start (6, 1)
    val outerTrack: List<BoardPoint> = listOf(
        // Red arm top row moving right (0..4)
        BoardPoint(6f, 1f), // 0: Red Start (SAFE)
        BoardPoint(6f, 2f),
        BoardPoint(6f, 3f),
        BoardPoint(6f, 4f),
        BoardPoint(6f, 5f),
        // Top arm left col moving up (5..10)
        BoardPoint(5f, 6f),
        BoardPoint(4f, 6f),
        BoardPoint(3f, 6f),
        BoardPoint(2f, 6f), // 8: Star (SAFE)
        BoardPoint(1f, 6f),
        BoardPoint(0f, 6f),
        // Top edge turn (11..12)
        BoardPoint(0f, 7f),
        BoardPoint(0f, 8f),
        // Top arm right col moving down (13..17)
        BoardPoint(1f, 8f), // 13: Green Start (SAFE)
        BoardPoint(2f, 8f),
        BoardPoint(3f, 8f),
        BoardPoint(4f, 8f),
        BoardPoint(5f, 8f),
        // Right arm top row moving right (18..23)
        BoardPoint(6f, 9f),
        BoardPoint(6f, 10f),
        BoardPoint(6f, 11f),
        BoardPoint(6f, 12f), // 21: Star (SAFE)
        BoardPoint(6f, 13f),
        BoardPoint(6f, 14f),
        // Right edge turn (24..25)
        BoardPoint(7f, 14f),
        BoardPoint(8f, 14f),
        // Right arm bottom row moving left (26..30)
        BoardPoint(8f, 13f), // 26: Yellow Start (SAFE)
        BoardPoint(8f, 12f),
        BoardPoint(8f, 11f),
        BoardPoint(8f, 10f),
        BoardPoint(8f, 9f),
        // Bottom arm right col moving down (31..36)
        BoardPoint(9f, 8f),
        BoardPoint(10f, 8f),
        BoardPoint(11f, 8f),
        BoardPoint(12f, 8f), // 34: Star (SAFE)
        BoardPoint(13f, 8f),
        BoardPoint(14f, 8f),
        // Bottom edge turn (37..38)
        BoardPoint(14f, 7f),
        BoardPoint(14f, 6f),
        // Bottom arm left col moving up (39..43)
        BoardPoint(13f, 6f), // 39: Blue Start (SAFE)
        BoardPoint(12f, 6f),
        BoardPoint(11f, 6f),
        BoardPoint(10f, 6f),
        BoardPoint(9f, 6f),
        // Left arm bottom row moving left (44..49)
        BoardPoint(8f, 5f),
        BoardPoint(8f, 4f),
        BoardPoint(8f, 3f),
        BoardPoint(8f, 2f), // 47: Star (SAFE)
        BoardPoint(8f, 1f),
        BoardPoint(8f, 0f),
        // Left edge turn (50..51)
        BoardPoint(7f, 0f),
        BoardPoint(6f, 0f)
    )

    // Safe global indices: 4 starting squares + 4 star squares
    val safeGlobalIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val starGlobalIndices: Set<Int> = setOf(8, 21, 34, 47)

    // Home stretch 5 cells (progress 51..55) for each seat
    val homeStretches: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(7f, 1f), BoardPoint(7f, 2f), BoardPoint(7f, 3f), BoardPoint(7f, 4f), BoardPoint(7f, 5f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(1f, 7f), BoardPoint(2f, 7f), BoardPoint(3f, 7f), BoardPoint(4f, 7f), BoardPoint(5f, 7f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(7f, 13f), BoardPoint(7f, 12f), BoardPoint(7f, 11f), BoardPoint(7f, 10f), BoardPoint(7f, 9f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(13f, 7f), BoardPoint(12f, 7f), BoardPoint(11f, 7f), BoardPoint(10f, 7f), BoardPoint(9f, 7f)
        )
    )

    // Home finish triangle resting spots (progress == 56) inside center 3x3 (6..8, 6..8)
    val homeFinishSpots: Map<PlayerColor, BoardPoint> = mapOf(
        PlayerColor.RED to BoardPoint(7f, 6.35f),
        PlayerColor.GREEN to BoardPoint(6.35f, 7f),
        PlayerColor.YELLOW to BoardPoint(7f, 7.65f),
        PlayerColor.BLUE to BoardPoint(7.65f, 7f)
    )

    // Yard base centers (progress == -1) in grid coordinates (cell centers: e.g. 1.7 means center of col 1.7)
    val yardSpots: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(1.5f, 1.5f), BoardPoint(1.5f, 3.5f),
            BoardPoint(3.5f, 1.5f), BoardPoint(3.5f, 3.5f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(1.5f, 10.5f), BoardPoint(1.5f, 12.5f),
            BoardPoint(3.5f, 10.5f), BoardPoint(3.5f, 12.5f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(10.5f, 10.5f), BoardPoint(10.5f, 12.5f),
            BoardPoint(12.5f, 10.5f), BoardPoint(12.5f, 12.5f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(10.5f, 1.5f), BoardPoint(10.5f, 3.5f),
            BoardPoint(12.5f, 1.5f), BoardPoint(12.5f, 3.5f)
        )
    )

    fun toGlobalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (color.startTrackIndex + progress) % 52
    }

    fun getBoardPoint(color: PlayerColor, tokenIndex: Int, progress: Int): BoardPoint {
        return when {
            progress < 0 -> yardSpots[color]?.getOrNull(tokenIndex) ?: BoardPoint(1.5f, 1.5f)
            progress in 0..50 -> {
                val globalIdx = (color.startTrackIndex + progress) % 52
                outerTrack[globalIdx]
            }
            progress in 51..55 -> {
                homeStretches[color]?.getOrNull(progress - 51) ?: BoardPoint(7f, 7f)
            }
            else -> homeFinishSpots[color] ?: BoardPoint(7f, 7f)
        }
    }
}
