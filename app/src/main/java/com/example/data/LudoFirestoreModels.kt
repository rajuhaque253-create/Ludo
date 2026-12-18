package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Player",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val totalScore: Long = 0L,
    val captures: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    val roomCode: String = "",
    val hostUid: String = "",
    val maxPlayers: Long = 4L,
    val status: String = "WAITING",
    val memberUids: List<String> = emptyList(),
    val seatUids: List<String> = listOf("", "", "", ""),
    val seatTypes: List<String> = listOf("EMPTY", "EMPTY", "EMPTY", "EMPTY"),
    val seatNames: List<String> = listOf("Open Seat", "Open Seat", "Open Seat", "Open Seat"),
    val seatScores: List<Long> = listOf(0L, 0L, 0L, 0L),
    val tokens: List<Long> = List(16) { -1L },
    val currentTurnSeat: Long = 0L,
    val turnPhase: String = "ROLL",
    val diceValue: Long = 0L,
    val consecutiveSixes: Long = 0L,
    val winnerSeat: Long = -1L,
    val winnerName: String = "",
    val turnCounter: Long = 0L,
    val lastActionText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
