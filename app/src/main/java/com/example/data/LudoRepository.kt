package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class LudoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, defaultName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write refused" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = defaultName.trim().ifBlank { "Royal Player" }.take(30)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "totalScore" to 0L,
                    "captures" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, newName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write refused" }
            val safeName = newName.trim().take(30)
            require(safeName.isNotEmpty()) { "Display name cannot be empty" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchStats(
        userId: String,
        won: Boolean,
        scoreDelta: Int,
        capturesDelta: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write refused" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfile(uid, auth.currentUser?.displayName ?: "Royal Player").getOrThrow()
            }
            docRef.update(
                mapOf(
                    "gamesPlayed" to FieldValue.increment(1L),
                    "wins" to FieldValue.increment(if (won) 1L else 0L),
                    "totalScore" to FieldValue.increment(scoreDelta.coerceAtLeast(0).toLong()),
                    "captures" to FieldValue.increment(capturesDelta.coerceAtLeast(0).toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveRooms(userId: String): Flow<List<OnlineRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OnlineRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.status != "FINISHED" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoom?> = flow {
        val uid = requireUserId()
        val normalized = roomCode.trim().uppercase()
        val docRef = db.collection("rooms").document(normalized)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            OnlineRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPrivateRoom(hostName: String, maxPlayers: Int): Result<String> {
        val clampedMax = maxPlayers.coerceIn(2, 4)
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val safeHostName = hostName.trim().ifBlank { "Host" }.take(30)
            val code = generateUniqueRoomCode()
            val docRef = db.collection("rooms").document(code)
            docPath = docRef.path

            val activeSeats = LudoEngine.activeSeatsForPlayerCount(clampedMax)
            val seatUids = MutableList(4) { "" }
            val seatTypes = MutableList(4) { "EMPTY" }
            val seatNames = MutableList(4) { "Open Seat" }

            val firstSeat = activeSeats.first()
            seatUids[firstSeat] = uid
            seatTypes[firstSeat] = "HUMAN"
            seatNames[firstSeat] = safeHostName

            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "maxPlayers" to clampedMax,
                "status" to "WAITING",
                "memberUids" to listOf(uid),
                "seatUids" to seatUids,
                "seatTypes" to seatTypes,
                "seatNames" to seatNames,
                "seatScores" to listOf(0, 0, 0, 0),
                "tokens" to List(16) { -1 },
                "currentTurnSeat" to firstSeat,
                "turnPhase" to "ROLL",
                "diceValue" to 0,
                "consecutiveSixes" to 0,
                "winnerSeat" to -1,
                "winnerName" to "",
                "turnCounter" to 0,
                "lastActionText" to "$safeHostName created room $code".take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinPrivateRoom(rawCode: String, playerName: String): Result<OnlineRoom> {
        val code = rawCode.trim().uppercase()
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
                "Room code must be 6 letters or numbers."
            }
            val safeName = playerName.trim().ifBlank { "Player" }.take(30)
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room $code not found."))
            }
            val room = snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid room data."))

            if (uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.status != "WAITING") {
                return Result.failure(IllegalStateException("Match already in progress."))
            }
            val maxP = room.maxPlayers.toInt().coerceIn(2, 4)
            if (room.memberUids.size >= maxP) {
                return Result.failure(IllegalStateException("Room $code is already full."))
            }

            val activeSeats = LudoEngine.activeSeatsForPlayerCount(maxP)
            val openSeat = activeSeats.firstOrNull { room.seatTypes.getOrNull(it) == "EMPTY" }
                ?: return Result.failure(IllegalStateException("No open seats left in room $code."))

            val newMembers = room.memberUids + uid
            val newSeatUids = room.seatUids.toMutableList()
            val newSeatTypes = room.seatTypes.toMutableList()
            val newSeatNames = room.seatNames.toMutableList()
            newSeatUids[openSeat] = uid
            newSeatTypes[openSeat] = "HUMAN"
            newSeatNames[openSeat] = safeName

            docRef.update(
                mapOf(
                    "memberUids" to newMembers,
                    "seatUids" to newSeatUids,
                    "seatTypes" to newSeatTypes,
                    "seatNames" to newSeatNames,
                    "lastActionText" to "$safeName joined as ${PlayerColor.fromSeat(openSeat).label}".take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedSnap = docRef.get().await()
            val updatedRoom = updatedSnap.toObject(
                OnlineRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: room
            Result.success(updatedRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leavePrivateRoom(roomCode: String): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            val room = snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(Unit)
            if (room.hostUid == uid) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            if (room.status != "WAITING" || uid !in room.memberUids) {
                return Result.success(Unit)
            }
            val newMembers = room.memberUids.filter { it != uid }
            val newSeatUids = room.seatUids.toMutableList()
            val newSeatTypes = room.seatTypes.toMutableList()
            val newSeatNames = room.seatNames.toMutableList()
            for (i in 0..3) {
                if (newSeatUids[i] == uid) {
                    newSeatUids[i] = ""
                    newSeatTypes[i] = "EMPTY"
                    newSeatNames[i] = "Open Seat"
                }
            }
            docRef.update(
                mapOf(
                    "memberUids" to newMembers,
                    "seatUids" to newSeatUids,
                    "seatTypes" to newSeatTypes,
                    "seatNames" to newSeatNames,
                    "lastActionText" to "A player left the room",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startOnlineRoom(room: OnlineRoom, fillEmptyWithAi: Boolean): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            require(room.hostUid == uid) { "Only the room host can start the match." }
            val maxP = room.maxPlayers.toInt().coerceIn(2, 4)
            val activeSeats = LudoEngine.activeSeatsForPlayerCount(maxP)
            val newSeatTypes = room.seatTypes.toMutableList()
            val newSeatNames = room.seatNames.toMutableList()

            if (fillEmptyWithAi) {
                for (seatIdx in activeSeats) {
                    if (newSeatTypes[seatIdx] == "EMPTY") {
                        newSeatTypes[seatIdx] = "AI"
                        newSeatNames[seatIdx] = "Bot ${PlayerColor.fromSeat(seatIdx).label}"
                    }
                }
            }

            val totalPlayers = activeSeats.count { newSeatTypes[it] != "EMPTY" }
            require(totalPlayers >= 2) { "Need at least 2 players (or enable AI fill) to start." }

            val firstTurn = activeSeats.first { newSeatTypes[it] != "EMPTY" }
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "status" to "PLAYING",
                    "seatTypes" to newSeatTypes,
                    "seatNames" to newSeatNames,
                    "currentTurnSeat" to firstTurn,
                    "turnPhase" to "ROLL",
                    "diceValue" to 0,
                    "consecutiveSixes" to 0,
                    "tokens" to List(16) { -1 },
                    "seatScores" to listOf(0, 0, 0, 0),
                    "turnCounter" to room.turnCounter + 1L,
                    "lastActionText" to "Match started! ${newSeatNames[firstTurn]}'s turn".take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pushTurnState(
        roomCode: String,
        status: String,
        currentTurnSeat: Int,
        turnPhase: String,
        diceValue: Int,
        consecutiveSixes: Int,
        tokens: List<Int>,
        seatScores: List<Int>,
        winnerSeat: Int,
        winnerName: String,
        turnCounter: Long,
        lastActionText: String
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to status,
                    "currentTurnSeat" to currentTurnSeat,
                    "turnPhase" to turnPhase,
                    "diceValue" to diceValue,
                    "consecutiveSixes" to consecutiveSixes,
                    "tokens" to tokens,
                    "seatScores" to seatScores,
                    "winnerSeat" to winnerSeat,
                    "winnerName" to winnerName.take(40),
                    "turnCounter" to turnCounter,
                    "lastActionText" to lastActionText.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun generateUniqueRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(8) {
            val code = buildString {
                repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
            }
            val snap = db.collection("rooms").document(code).get().await()
            if (!snap.exists()) return code
        }
        return buildString {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }
}
