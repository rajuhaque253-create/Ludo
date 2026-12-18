package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SoundManager
import com.example.data.LudoRepository
import com.example.data.SettingsRepository
import com.example.data.signOutUser
import com.example.ui.AppScreen
import com.example.ui.LudoViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalSetupScreen
import com.example.ui.screens.OnlineLobbyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LudoRoyaleTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        soundManager = SoundManager(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LudoRoyaleTheme {
                LudoRoyaleApp(soundManager = soundManager)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::soundManager.isInitialized) {
            soundManager.release()
        }
    }
}

@Composable
fun LudoRoyaleApp(soundManager: SoundManager) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, soundManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> soundManager.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> soundManager.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(authListener)
        onDispose { Firebase.auth.removeAuthStateListener(authListener) }
    }

    val user = currentUser
    if (user == null) {
        soundManager.updateSettings(sound = true, music = false, vibration = true)
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedLudoApp(
                currentUserId = user.uid,
                defaultUserName = user.displayName ?: "Royal Player",
                soundManager = soundManager
            )
        }
    }
}

@Composable
private fun AuthenticatedLudoApp(
    currentUserId: String,
    defaultUserName: String,
    soundManager: SoundManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LudoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = LudoRepository(db)
                val settingsRepo = SettingsRepository(app)
                LudoViewModel(
                    repository = repo,
                    settingsRepository = settingsRepo,
                    soundManager = soundManager,
                    currentUserId = currentUserId,
                    defaultUserName = defaultUserName
                )
            }
        }
    )

    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val activeRoomsState by viewModel.activeRoomsState.collectAsStateWithLifecycle()
    val matchState by viewModel.matchState.collectAsStateWithLifecycle()
    val onlineLobby by viewModel.onlineLobby.collectAsStateWithLifecycle()
    val setupDefaultVsAi by viewModel.setupDefaultVsAi.collectAsStateWithLifecycle()

    val playerName = viewModel.resolvedPlayerName()

    val performSignOut: () -> Unit = {
        soundManager.updateSettings(sound = false, music = false, vibration = false)
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            playerName = playerName,
            profileState = profileState,
            activeRoomsState = activeRoomsState,
            onPlayVsAi = { viewModel.openLocalSetup(vsAi = true) },
            onPlayPassAndPlay = { viewModel.openLocalSetup(vsAi = false) },
            onOpenOnlineLobby = { viewModel.openOnlineLobby() },
            onRejoinRoom = { room -> viewModel.openExistingRoom(room) },
            onOpenSettings = { viewModel.openSettings() },
            onSignOut = performSignOut
        )

        AppScreen.LOCAL_SETUP -> LocalSetupScreen(
            defaultVsAi = setupDefaultVsAi,
            defaultUserName = playerName,
            onBackHome = { viewModel.navigateHome() },
            onOpenSettings = { viewModel.openSettings() },
            onStartMatch = { mode, seats -> viewModel.startLocalMatch(mode, seats) }
        )

        AppScreen.ONLINE_LOBBY -> OnlineLobbyScreen(
            currentUserId = currentUserId,
            lobbyState = onlineLobby,
            onCreateRoom = { maxP -> viewModel.createPrivateRoom(maxP) },
            onJoinRoom = { code -> viewModel.joinPrivateRoom(code) },
            onLeaveRoom = { viewModel.leaveWaitingRoom() },
            onStartOnlineMatch = { fillAi -> viewModel.startOnlineMatch(fillAi) },
            onBackHome = { viewModel.navigateHome() },
            onOpenSettings = { viewModel.openSettings() }
        )

        AppScreen.GAME -> GameScreen(
            matchState = matchState,
            canLocalUserControl = viewModel.canLocalUserControlCurrentTurn(),
            onRollDice = { viewModel.onRollDiceClicked() },
            onTokenClick = { seatIdx, tokenIdx -> viewModel.onTokenClicked(seatIdx, tokenIdx) },
            onGoHome = { viewModel.navigateHome() },
            onRestart = { viewModel.restartCurrentMatch() },
            onOpenSettings = { viewModel.openSettings() }
        )

        AppScreen.SETTINGS -> SettingsScreen(
            settings = settings,
            currentDisplayName = playerName,
            onToggleSound = { viewModel.toggleSound(it) },
            onToggleMusic = { viewModel.toggleMusic(it) },
            onToggleVibration = { viewModel.toggleVibration(it) },
            onToggleAutoMoveSingle = { viewModel.toggleAutoMoveSingle(it) },
            onSaveDisplayName = { name, cb -> viewModel.updatePlayerDisplayName(name, cb) },
            onSignOut = performSignOut,
            onBack = { viewModel.closeSettings() }
        )
    }
}
