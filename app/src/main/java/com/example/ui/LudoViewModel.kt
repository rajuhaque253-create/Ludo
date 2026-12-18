package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.AppSettings
import com.example.data.LudoRepository
import com.example.data.OnlineRoom
import com.example.data.SettingsRepository
import com.example.data.UserProfile
import com.example.game.GameMode
import com.example.game.LocalMatchState
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.PlayerSeat
import com.example.game.SeatType
import com.example.game.TurnPhase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen {
    HOME,
    LOCAL_SETUP,
    ONLINE_LOBBY,
    GAME,
    SETTINGS
}

data class OnlineLobbyUiState(
    val activeRoomCode: String? = null,
    val room: OnlineRoom? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class LudoViewModel(
    private val repository: LudoRepository,
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundManager,
    val currentUserId: String,
    defaultUserName: String
) : ViewModel() {

    private val _screen = MutableStateFlow(AppScreen.HOME)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private var screenBeforeSettings: AppScreen = AppScreen.HOME

    private val _setupDefaultVsAi = MutableStateFlow(true)
    val setupDefaultVsAi: StateFlow<Boolean> = _setupDefaultVsAi.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .onEach { appSettings ->
            soundManager.updateSettings(
                sound = appSettings.soundEnabled,
                music = appSettings.musicEnabled,
                vibration = appSettings.vibrationEnabled
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val activeRoomsState: StateFlow<UiState<List<OnlineRoom>>> = repository.observeActiveRooms(currentUserId)
        .map<List<OnlineRoom>, UiState<List<OnlineRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing active rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _matchState = MutableStateFlow(LocalMatchState())
    val matchState: StateFlow<LocalMatchState> = _matchState.asStateFlow()

    private val _onlineLobby = MutableStateFlow(OnlineLobbyUiState())
    val onlineLobby: StateFlow<OnlineLobbyUiState> = _onlineLobby.asStateFlow()

    private var roomObserverJob: Job? = null
    private var turnPipelineJob: Job? = null
    private var aiTriggerJob: Job? = null
    private var lastSyncedTurnCounter: Long = -1L

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, defaultUserName)
        }
    }

    fun resolvedPlayerName(): String {
        val profileName = (userProfileState.value as? UiState.Success)?.data?.displayName
        val prefName = settings.value.preferredName
        return when {
            !profileName.isNullOrBlank() -> profileName
            prefName.isNotBlank() -> prefName
            else -> "Royal Player"
        }
    }

    fun navigateHome() {
        soundManager.playTap()
        turnPipelineJob?.cancel()
        aiTriggerJob?.cancel()
        _screen.value = AppScreen.HOME
    }

    fun openLocalSetup(vsAi: Boolean) {
        soundManager.playTap()
        _setupDefaultVsAi.value = vsAi
        _screen.value = AppScreen.LOCAL_SETUP
    }

    fun openOnlineLobby() {
        soundManager.playTap()
        _onlineLobby.update { it.copy(errorMessage = null, statusMessage = null) }
        _screen.value = AppScreen.ONLINE_LOBBY
    }

    fun openSettings() {
        soundManager.playTap()
        if (_screen.value != AppScreen.SETTINGS) {
            screenBeforeSettings = _screen.value
        }
        _screen.value = AppScreen.SETTINGS
    }

    fun closeSettings() {
        soundManager.playTap()
        _screen.value = screenBeforeSettings
    }

    fun handleBackPress() {
        when (_screen.value) {
            AppScreen.SETTINGS -> closeSettings()
            AppScreen.LOCAL_SETUP, AppScreen.ONLINE_LOBBY -> navigateHome()
            AppScreen.GAME -> navigateHome()
            AppScreen.HOME -> Unit
        }
    }

    // --- Settings Actions ---

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(enabled)
            if (enabled) soundManager.playTap()
        }
    }

    fun toggleMusic(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setMusicEnabled(enabled) }
    }

    fun toggleVibration(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setVibrationEnabled(enabled) }
    }

    fun toggleAutoMoveSingle(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setAutoMoveSingle(enabled) }
    }

    fun updatePlayerDisplayName(newName: String, onDone: (Result<Unit>) -> Unit = {}) {
        val trimmed = newName.trim().take(30)
        if (trimmed.isEmpty()) {
            onDone(Result.failure(IllegalArgumentException("Name cannot be empty")))
            return
        }
        viewModelScope.launch {
            settingsRepository.setPreferredName(trimmed)
            val res = repository.updateDisplayName(currentUserId, trimmed)
            onDone(res)
        }
    }

    // --- Local & AI Match Setup ---

    fun startLocalMatch(
        mode: GameMode,
        seatConfigs: List<PlayerSeat>
    ) {
        soundManager.playTap()
        turnPipelineJob?.cancel()
        aiTriggerJob?.cancel()
        roomObserverJob?.cancel()

        val firstSeat = seatConfigs.firstOrNull { it.type != SeatType.EMPTY }?.color?.seatIndex ?: 0
        _matchState.value = LocalMatchState(
            mode = mode,
            roomCode = null,
            seats = seatConfigs,
            tokens = List(16) { -1 },
            currentTurnSeat = firstSeat,
            turnPhase = TurnPhase.ROLL,
            diceValue = 1,
            hasRolledThisTurn = false,
            consecutiveSixes = 0,
            lastActionText = "${seatConfigs.getOrNull(firstSeat)?.name ?: "Red"}'s turn — Tap Roll!",
            turnCounter = 0,
            statsRecorded = false
        )
        _screen.value = AppScreen.GAME
        scheduleAiTurnIfNeeded()
    }

    fun restartCurrentMatch() {
        val current = _matchState.value
        soundManager.playTap()
        if (current.mode == GameMode.ONLINE_MULTIPLAYER) {
            // Finished or live online rooms create a fresh private room or return to lobby
            val roomCode = current.roomCode
            if (roomCode != null) {
                viewModelScope.launch {
                    repository.leavePrivateRoom(roomCode)
                }
            }
            _onlineLobby.value = OnlineLobbyUiState()
            _screen.value = AppScreen.ONLINE_LOBBY
            return
        }
        val resetSeats = current.seats.map { it.copy(score = 0, captures = 0) }
        startLocalMatch(current.mode, resetSeats)
    }

    // --- Online Private Room Actions ---

    fun createPrivateRoom(maxPlayers: Int) {
        soundManager.playTap()
        viewModelScope.launch {
            _onlineLobby.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val result = repository.createPrivateRoom(resolvedPlayerName(), maxPlayers)
            result.onSuccess { code ->
                _onlineLobby.update {
                    it.copy(
                        activeRoomCode = code,
                        isBusy = false,
                        statusMessage = "Room $code created! Share this code with friends."
                    )
                }
                startObservingRoom(code)
            }.onFailure { err ->
                _onlineLobby.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Failed to create room")
                }
            }
        }
    }

    fun joinPrivateRoom(rawCode: String) {
        soundManager.playTap()
        viewModelScope.launch {
            _onlineLobby.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val result = repository.joinPrivateRoom(rawCode, resolvedPlayerName())
            result.onSuccess { room ->
                _onlineLobby.update {
                    it.copy(
                        activeRoomCode = room.roomCode,
                        room = room,
                        isBusy = false,
                        statusMessage = "Joined room ${room.roomCode}!"
                    )
                }
                startObservingRoom(room.roomCode)
            }.onFailure { err ->
                _onlineLobby.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Could not join room")
                }
            }
        }
    }

    fun openExistingRoom(room: OnlineRoom) {
        soundManager.playTap()
        _onlineLobby.update {
            it.copy(activeRoomCode = room.roomCode, room = room, errorMessage = null)
        }
        startObservingRoom(room.roomCode)
        if (room.status == "PLAYING" || room.status == "FINISHED") {
            syncMatchFromOnlineRoom(room, animateChanges = false)
            _screen.value = AppScreen.GAME
        } else {
            _screen.value = AppScreen.ONLINE_LOBBY
        }
    }

    fun leaveWaitingRoom() {
        soundManager.playTap()
        val code = _onlineLobby.value.activeRoomCode ?: return
        roomObserverJob?.cancel()
        viewModelScope.launch {
            repository.leavePrivateRoom(code)
            _onlineLobby.value = OnlineLobbyUiState()
        }
    }

    fun startOnlineMatch(fillWithAi: Boolean) {
        val room = _onlineLobby.value.room ?: return
        soundManager.playTap()
        viewModelScope.launch {
            _onlineLobby.update { it.copy(isBusy = true, errorMessage = null) }
            val res = repository.startOnlineRoom(room, fillWithAi)
            _onlineLobby.update {
                it.copy(
                    isBusy = false,
                    errorMessage = res.exceptionOrNull()?.message
                )
            }
        }
    }

    private fun startObservingRoom(roomCode: String) {
        roomObserverJob?.cancel()
        lastSyncedTurnCounter = -1L
        roomObserverJob = repository.observeRoom(roomCode)
            .onEach { room ->
                if (room == null) {
                    _onlineLobby.update {
                        it.copy(activeRoomCode = null, room = null, statusMessage = "Room closed by host.")
                    }
                    if (_screen.value == AppScreen.GAME && _matchState.value.mode == GameMode.ONLINE_MULTIPLAYER) {
                        _screen.value = AppScreen.ONLINE_LOBBY
                    }
                    return@onEach
                }
                _onlineLobby.update { it.copy(room = room, activeRoomCode = room.roomCode) }
                if (room.status == "PLAYING" || room.status == "FINISHED") {
                    if (_screen.value == AppScreen.ONLINE_LOBBY) {
                        _screen.value = AppScreen.GAME
                    }
                    syncMatchFromOnlineRoom(room, animateChanges = true)
                }
            }
            .catch { err ->
                val firestoreError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                val root = firestoreError ?: err
                _onlineLobby.update {
                    it.copy(errorMessage = root.message ?: "Lost room connection")
                }
            }
            .launchIn(viewModelScope)
    }

    private fun syncMatchFromOnlineRoom(room: OnlineRoom, animateChanges: Boolean) {
        val seats = (0..3).map { seatIdx ->
            PlayerSeat(
                color = PlayerColor.fromSeat(seatIdx),
                name = room.seatNames.getOrElse(seatIdx) { "Open Seat" },
                type = SeatType.safeParse(room.seatTypes.getOrElse(seatIdx) { "EMPTY" }),
                uid = room.seatUids.getOrElse(seatIdx) { "" },
                score = room.seatScores.getOrElse(seatIdx) { 0L }.toInt()
            )
        }
        val tokens = (0 until 16).map { i -> room.tokens.getOrElse(i) { -1L }.toInt() }
        val turnSeat = room.currentTurnSeat.toInt().coerceIn(0, 3)
        val dice = room.diceValue.toInt().coerceIn(0, 6).let { if (it == 0) 1 else it }
        val phase = TurnPhase.safeParse(room.turnPhase)
        val winner = if (room.winnerSeat >= 0L) room.winnerSeat.toInt() else null
        val isNewEvent = animateChanges && room.turnCounter > lastSyncedTurnCounter
        lastSyncedTurnCounter = room.turnCounter

        val legalTokens = if (phase == TurnPhase.MOVE) {
            LudoEngine.getLegalTokenIndices(tokens, turnSeat, dice)
        } else emptyList()

        if (isNewEvent) {
            if (phase == TurnPhase.MOVE) soundManager.playDiceRoll()
            else if (phase == TurnPhase.GAME_OVER && winner != null) soundManager.playVictory()
            else soundManager.playTokenHop()
        }

        _matchState.update { prev ->
            prev.copy(
                mode = GameMode.ONLINE_MULTIPLAYER,
                roomCode = room.roomCode,
                seats = seats,
                tokens = tokens,
                currentTurnSeat = turnSeat,
                turnPhase = phase,
                diceValue = dice,
                hasRolledThisTurn = phase == TurnPhase.MOVE,
                consecutiveSixes = room.consecutiveSixes.toInt().coerceIn(0, 3),
                isDiceRolling = false,
                isAnimatingMove = false,
                movableTokenIndices = legalTokens,
                winnerSeat = winner,
                lastActionText = room.lastActionText.ifBlank { "Online match live!" },
                turnCounter = room.turnCounter.toInt()
            )
        }

        if (winner != null && !_matchState.value.statsRecorded) {
            recordStatsIfNeeded(winner)
        }
        scheduleAiTurnIfNeeded()
    }

    // --- Core Gameplay Actions (Dice Roll + Token Selection) ---

    fun canLocalUserControlCurrentTurn(): Boolean {
        val state = _matchState.value
        if (state.turnPhase == TurnPhase.GAME_OVER || state.isDiceRolling || state.isAnimatingMove) {
            return false
        }
        val activeSeat = state.seats.getOrNull(state.currentTurnSeat) ?: return false
        if (activeSeat.type != SeatType.HUMAN) return false
        if (state.mode == GameMode.ONLINE_MULTIPLAYER) {
            return activeSeat.uid == currentUserId
        }
        return true
    }

    fun onRollDiceClicked() {
        if (!canLocalUserControlCurrentTurn()) return
        if (_matchState.value.turnPhase != TurnPhase.ROLL) return
        executeRollSequence()
    }

    fun onTokenClicked(seatIndex: Int, tokenIndex: Int) {
        if (!canLocalUserControlCurrentTurn()) return
        val state = _matchState.value
        if (state.turnPhase != TurnPhase.MOVE) return
        if (seatIndex != state.currentTurnSeat) return
        if (tokenIndex !in state.movableTokenIndices) return
        executeTokenMoveSequence(seatIndex, tokenIndex)
    }

    private fun executeRollSequence() {
        turnPipelineJob?.cancel()
        turnPipelineJob = viewModelScope.launch {
            val startState = _matchState.value
            if (startState.turnPhase != TurnPhase.ROLL) return@launch

            soundManager.playDiceRoll()
            _matchState.update { it.copy(isDiceRolling = true, movableTokenIndices = emptyList()) }

            // Visual dice tumble animation frames
            repeat(7) {
                delay(55)
                _matchState.update { it.copy(diceValue = Random.nextInt(1, 7)) }
            }

            val rolled = Random.nextInt(1, 7)
            val currentSeat = _matchState.value.currentTurnSeat
            val activePlayer = _matchState.value.seats.getOrNull(currentSeat)
            val playerName = activePlayer?.name ?: PlayerColor.fromSeat(currentSeat).label
            val newSixCount = if (rolled == 6) _matchState.value.consecutiveSixes + 1 else 0

            // Classic Ludo rule: 3 consecutive 6s forfeits turn!
            if (newSixCount >= 3) {
                val nextSeat = LudoEngine.nextActiveSeat(currentSeat, _matchState.value.seats)
                val nextName = _matchState.value.seats.getOrNull(nextSeat)?.name ?: "Next"
                val msg = "$playerName rolled three 6s! Turn forfeited to $nextName."
                _matchState.update {
                    it.copy(
                        diceValue = rolled,
                        isDiceRolling = false,
                        hasRolledThisTurn = false,
                        consecutiveSixes = 0,
                        currentTurnSeat = nextSeat,
                        turnPhase = TurnPhase.ROLL,
                        movableTokenIndices = emptyList(),
                        lastActionText = msg,
                        turnCounter = it.turnCounter + 1
                    )
                }
                pushOnlineIfNeeded()
                delay(350)
                scheduleAiTurnIfNeeded()
                return@launch
            }

            val legalTokens = LudoEngine.getLegalTokenIndices(_matchState.value.tokens, currentSeat, rolled)
            if (legalTokens.isEmpty()) {
                _matchState.update {
                    it.copy(
                        diceValue = rolled,
                        isDiceRolling = false,
                        hasRolledThisTurn = true,
                        consecutiveSixes = newSixCount,
                        movableTokenIndices = emptyList(),
                        lastActionText = "$playerName rolled $rolled — no legal moves!"
                    )
                }
                delay(700)
                val nextSeat = LudoEngine.nextActiveSeat(currentSeat, _matchState.value.seats)
                val nextName = _matchState.value.seats.getOrNull(nextSeat)?.name ?: "Next"
                _matchState.update {
                    it.copy(
                        hasRolledThisTurn = false,
                        consecutiveSixes = 0,
                        currentTurnSeat = nextSeat,
                        turnPhase = TurnPhase.ROLL,
                        lastActionText = "$nextName's turn — Tap Roll!",
                        turnCounter = it.turnCounter + 1
                    )
                }
                pushOnlineIfNeeded()
                scheduleAiTurnIfNeeded()
                return@launch
            }

            // Legal moves available -> MOVE phase
            _matchState.update {
                it.copy(
                    diceValue = rolled,
                    isDiceRolling = false,
                    hasRolledThisTurn = true,
                    consecutiveSixes = newSixCount,
                    turnPhase = TurnPhase.MOVE,
                    movableTokenIndices = legalTokens,
                    lastActionText = "$playerName rolled $rolled! Select a glowing token.",
                    turnCounter = it.turnCounter + 1
                )
            }
            pushOnlineIfNeeded()

            // Auto-move if AI, or if human has auto-move single enabled & only 1 token (or all legal tokens are in yard)
            val isAi = activePlayer?.type == SeatType.AI
            val allInYard = legalTokens.all {
                _matchState.value.tokens[LudoEngine.tokenArrayIndex(currentSeat, it)] == -1
            }
            if (isAi) {
                delay(420)
                val chosen = LudoEngine.chooseBestAiToken(
                    _matchState.value.tokens,
                    _matchState.value.seats,
                    currentSeat,
                    rolled
                ) ?: legalTokens.first()
                executeTokenMoveInternal(currentSeat, chosen)
            } else if (settings.value.autoMoveSingle && (legalTokens.size == 1 || allInYard)) {
                delay(240)
                executeTokenMoveInternal(currentSeat, legalTokens.first())
            }
        }
    }

    private fun executeTokenMoveSequence(seatIndex: Int, tokenIndex: Int) {
        turnPipelineJob?.cancel()
        turnPipelineJob = viewModelScope.launch {
            executeTokenMoveInternal(seatIndex, tokenIndex)
        }
    }

    private suspend fun executeTokenMoveInternal(seatIndex: Int, tokenIndex: Int) {
        val state = _matchState.value
        if (state.turnPhase != TurnPhase.MOVE) return
        val dice = state.diceValue
        val arrIdx = LudoEngine.tokenArrayIndex(seatIndex, tokenIndex)
        val startProgress = state.tokens[arrIdx]
        val endProgress = LudoEngine.targetProgress(startProgress, dice)

        _matchState.update {
            it.copy(
                isAnimatingMove = true,
                animatingTokenKey = seatIndex to tokenIndex,
                movableTokenIndices = emptyList()
            )
        }

        // Step-by-step animated hop
        if (startProgress == -1) {
            soundManager.playTokenHop()
            val stepTokens = _matchState.value.tokens.toMutableList()
            stepTokens[arrIdx] = 0
            _matchState.update { it.copy(tokens = stepTokens) }
            delay(170)
        } else {
            for (step in (startProgress + 1)..endProgress) {
                soundManager.playTokenHop()
                val stepTokens = _matchState.value.tokens.toMutableList()
                stepTokens[arrIdx] = step
                _matchState.update { it.copy(tokens = stepTokens) }
                delay(125)
            }
        }

        // Compute official post-move outcome (captures, scores, bonus turn, win)
        val outcome = LudoEngine.applyMove(
            tokens = state.tokens,
            seats = state.seats,
            seatIndex = seatIndex,
            tokenIndex = tokenIndex,
            diceValue = dice
        )

        when {
            outcome.winnerSeat != null -> soundManager.playVictory()
            outcome.capturedKeys.isNotEmpty() -> soundManager.playCapture()
            outcome.reachedHome -> soundManager.playHomeFinish()
            outcome.landedSafe -> soundManager.playSafeStar()
        }

        val updatedSeats = state.seats.mapIndexed { idx, seat ->
            if (idx == seatIndex) {
                seat.copy(
                    score = seat.score + outcome.scoreDelta,
                    captures = seat.captures + outcome.capturedKeys.size
                )
            } else seat
        }

        val nextTurnSeat = if (outcome.winnerSeat != null || outcome.bonusTurn) {
            seatIndex
        } else {
            LudoEngine.nextActiveSeat(seatIndex, updatedSeats)
        }
        val nextPhase = if (outcome.winnerSeat != null) TurnPhase.GAME_OVER else TurnPhase.ROLL
        val nextSixes = if (outcome.bonusTurn && dice == 6) state.consecutiveSixes else 0

        _matchState.update {
            it.copy(
                seats = updatedSeats,
                tokens = outcome.nextTokens,
                currentTurnSeat = nextTurnSeat,
                turnPhase = nextPhase,
                hasRolledThisTurn = false,
                consecutiveSixes = nextSixes,
                isAnimatingMove = false,
                animatingTokenKey = null,
                movableTokenIndices = emptyList(),
                winnerSeat = outcome.winnerSeat,
                lastActionText = outcome.actionText,
                turnCounter = it.turnCounter + 1
            )
        }

        pushOnlineIfNeeded()

        if (outcome.winnerSeat != null) {
            recordStatsIfNeeded(outcome.winnerSeat)
        } else {
            scheduleAiTurnIfNeeded()
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        aiTriggerJob?.cancel()
        val state = _matchState.value
        if (state.turnPhase == TurnPhase.GAME_OVER || state.isDiceRolling || state.isAnimatingMove) return

        val currentSeat = state.seats.getOrNull(state.currentTurnSeat) ?: return
        if (currentSeat.type != SeatType.AI) return

        // In online multiplayer, only the host drives AI seats so moves aren't duplicated
        if (state.mode == GameMode.ONLINE_MULTIPLAYER) {
            val room = _onlineLobby.value.room ?: return
            if (room.hostUid != currentUserId) return
        }

        aiTriggerJob = viewModelScope.launch {
            delay(480)
            val latest = _matchState.value
            if (latest.turnPhase == TurnPhase.ROLL) {
                executeRollSequence()
            } else if (latest.turnPhase == TurnPhase.MOVE) {
                val chosen = LudoEngine.chooseBestAiToken(
                    latest.tokens,
                    latest.seats,
                    latest.currentTurnSeat,
                    latest.diceValue
                )
                if (chosen != null) {
                    executeTokenMoveSequence(latest.currentTurnSeat, chosen)
                }
            }
        }
    }

    private fun pushOnlineIfNeeded() {
        val state = _matchState.value
        if (state.mode != GameMode.ONLINE_MULTIPLAYER) return
        val code = state.roomCode ?: return
        val status = if (state.winnerSeat != null) "FINISHED" else "PLAYING"
        val winnerIdx = state.winnerSeat ?: -1
        val winnerName = if (winnerIdx >= 0) state.seats.getOrNull(winnerIdx)?.name ?: "" else ""
        lastSyncedTurnCounter = state.turnCounter.toLong()

        viewModelScope.launch {
            repository.pushTurnState(
                roomCode = code,
                status = status,
                currentTurnSeat = state.currentTurnSeat,
                turnPhase = state.turnPhase.name,
                diceValue = state.diceValue,
                consecutiveSixes = state.consecutiveSixes,
                tokens = state.tokens,
                seatScores = state.seats.map { it.score },
                winnerSeat = winnerIdx,
                winnerName = winnerName,
                turnCounter = state.turnCounter.toLong(),
                lastActionText = state.lastActionText
            )
        }
    }

    private fun recordStatsIfNeeded(winnerSeat: Int) {
        val state = _matchState.value
        if (state.statsRecorded) return
        _matchState.update { it.copy(statsRecorded = true) }

        val mySeat = if (state.mode == GameMode.ONLINE_MULTIPLAYER) {
            state.seats.firstOrNull { it.uid == currentUserId }
        } else {
            state.seats.firstOrNull { it.type == SeatType.HUMAN }
        } ?: return

        val won = mySeat.color.seatIndex == winnerSeat
        viewModelScope.launch {
            repository.recordMatchStats(
                userId = currentUserId,
                won = won,
                scoreDelta = mySeat.score,
                capturesDelta = mySeat.captures
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        roomObserverJob?.cancel()
        turnPipelineJob?.cancel()
        aiTriggerJob?.cancel()
    }

    private companion object {
        const val TAG = "LudoViewModel"
    }
}
