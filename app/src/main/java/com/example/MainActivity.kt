package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.BackgroundMusicManager
import com.example.audio.GameSettings
import com.example.audio.GameSettingsRepository
import com.example.audio.SoundEffectsManager
import com.example.audio.SoundEvent
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.CloudProgressRepository
import com.example.data.LocalProgressRepository
import com.example.data.PlayerProgressRepository
import com.example.data.UiState
import com.example.data.local.LocalPlayerDatabase
import com.example.ui.BattleScreen
import com.example.ui.HangarScreen
import com.example.ui.IntroVideoScreen
import com.example.ui.PlayerViewModel
import com.example.ui.SettingsScreen
import com.example.ui.UpgradesScreen
import com.example.ui.theme.GalaxyGuardianTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HANGAR = "hangar"
const val ROUTE_BATTLE = "battle"
const val ROUTE_UPGRADES = "upgrades"
const val ROUTE_SETTINGS = "settings"

private const val PREFS_NAME = "galaxy_guardian_prefs"
private const val KEY_OFFLINE_MODE = "offline_mode"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GalaxyGuardianTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settingsRepository = remember(context) { GameSettingsRepository(context) }
    val musicManager = remember(context) { BackgroundMusicManager(context) }
    val soundEffectsManager = remember(context) { SoundEffectsManager(context) }

    val gameSettings by settingsRepository.settings.collectAsStateWithLifecycle()
    var showIntro by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(gameSettings.musicEnabled, gameSettings.musicVolume, showIntro) {
        musicManager.updateSettings(
            enabled = gameSettings.musicEnabled && !showIntro,
            volume = gameSettings.musicVolume
        )
    }

    LaunchedEffect(gameSettings.sfxEnabled, gameSettings.sfxVolume) {
        soundEffectsManager.updateSettings(gameSettings.sfxEnabled, gameSettings.sfxVolume)
    }

    DisposableEffect(lifecycleOwner, musicManager, soundEffectsManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME,
                Lifecycle.Event.ON_START -> musicManager.onAppForeground()
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> musicManager.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicManager.release()
            soundEffectsManager.release()
        }
    }

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var isOfflineMode by remember {
        mutableStateOf(prefs.getBoolean(KEY_OFFLINE_MODE, false))
    }
    val setOfflineMode: (Boolean) -> Unit = { enabled ->
        prefs.edit().putBoolean(KEY_OFFLINE_MODE, enabled).apply()
        isOfflineMode = enabled
    }
    var showAuthSettings by remember { mutableStateOf(false) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    Crossfade(
        targetState = showIntro,
        animationSpec = tween(durationMillis = 420),
        label = "intro_transition"
    ) { showingIntro ->
        if (showingIntro) {
            IntroVideoScreen(
                onIntroFinished = { showIntro = false }
            )
        } else if (user != null) {
            val uid = user.uid
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "قائد النجوم"
            key("cloud_$uid") {
                CloudGameFlow(
                    currentUserId = uid,
                    displayName = displayName,
                    settingsRepository = settingsRepository,
                    gameSettings = gameSettings,
                    soundEffectsManager = soundEffectsManager
                )
            }
        } else if (isOfflineMode) {
            key("local_offline") {
                LocalGameFlow(
                    settingsRepository = settingsRepository,
                    gameSettings = gameSettings,
                    soundEffectsManager = soundEffectsManager,
                    onExitOfflineMode = { setOfflineMode(false) }
                )
            }
        } else if (showAuthSettings) {
            BackHandler { showAuthSettings = false }
            AppSettingsScreen(
                settings = gameSettings,
                settingsRepository = settingsRepository,
                soundEffectsManager = soundEffectsManager,
                onBack = { showAuthSettings = false }
            )
        } else {
            AuthScreen(
                onAuthSuccess = { setOfflineMode(false) },
                onPlayOffline = { setOfflineMode(true) },
                onOpenSettings = { showAuthSettings = true }
            )
        }
    }
}

@Composable
private fun CloudGameFlow(
    currentUserId: String,
    displayName: String,
    settingsRepository: GameSettingsRepository,
    gameSettings: GameSettings,
    soundEffectsManager: SoundEffectsManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val playerViewModel: PlayerViewModel = viewModel(
        key = "cloud_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PlayerViewModel(
                    repository = CloudProgressRepository(
                        firestoreRepository = PlayerProgressRepository(db),
                        userId = currentUserId,
                        displayName = displayName
                    )
                )
            }
        }
    )

    GameNavHost(
        playerViewModel = playerViewModel,
        settingsRepository = settingsRepository,
        gameSettings = gameSettings,
        soundEffectsManager = soundEffectsManager,
        onSignOutOrSwitchMode = {
            signOut(credentialManager = credentialManager, scope = scope)
        }
    )
}

@Composable
private fun LocalGameFlow(
    settingsRepository: GameSettingsRepository,
    gameSettings: GameSettings,
    soundEffectsManager: SoundEffectsManager,
    onExitOfflineMode: () -> Unit
) {
    val playerViewModel: PlayerViewModel = viewModel(
        key = "local_offline",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = LocalPlayerDatabase.getInstance(app).localPlayerDao()
                PlayerViewModel(repository = LocalProgressRepository(dao))
            }
        }
    )

    GameNavHost(
        playerViewModel = playerViewModel,
        settingsRepository = settingsRepository,
        gameSettings = gameSettings,
        soundEffectsManager = soundEffectsManager,
        onSignOutOrSwitchMode = onExitOfflineMode
    )
}

@Composable
private fun GameNavHost(
    playerViewModel: PlayerViewModel,
    settingsRepository: GameSettingsRepository,
    gameSettings: GameSettings,
    soundEffectsManager: SoundEffectsManager,
    onSignOutOrSwitchMode: () -> Unit
) {
    val profileState by playerViewModel.profileState.collectAsStateWithLifecycle()
    val isMutating by playerViewModel.isMutating.collectAsStateWithLifecycle()
    val feedbackMessage by playerViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_HANGAR
    ) {
        composable(ROUTE_HANGAR) {
            HangarScreen(
                profileState = profileState,
                isOfflineMode = playerViewModel.isOfflineMode,
                onLaunchBattle = { navController.navigate(ROUTE_BATTLE) },
                onOpenUpgrades = { navController.navigate(ROUTE_UPGRADES) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onRetry = { playerViewModel.retryInitialization() },
                onSignOutOrSwitchMode = onSignOutOrSwitchMode
            )
        }

        composable(ROUTE_UPGRADES) {
            UpgradesScreen(
                profileState = profileState,
                isMutating = isMutating,
                feedbackMessage = feedbackMessage,
                onUpgradeFireRate = {
                    playerViewModel.upgradeFireRate {
                        soundEffectsManager.play(SoundEvent.UPGRADE)
                    }
                },
                onUpgradeDamage = {
                    playerViewModel.upgradeDamage {
                        soundEffectsManager.play(SoundEvent.UPGRADE)
                    }
                },
                onDismissFeedback = { playerViewModel.clearFeedback() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SETTINGS) {
            AppSettingsScreen(
                settings = gameSettings,
                settingsRepository = settingsRepository,
                soundEffectsManager = soundEffectsManager,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_BATTLE) {
            val profile = (profileState as? UiState.Success)?.data
            BattleScreen(
                fireRateLevel = profile?.fireRateLevel ?: 1,
                damageLevel = profile?.damageLevel ?: 1,
                soundEffectsManager = soundEffectsManager,
                screenShakeEnabled = gameSettings.screenShakeEnabled,
                controlSensitivity = gameSettings.controlSensitivity,
                onRunFinished = { coins, score, wave, kills ->
                    playerViewModel.recordRunRewards(
                        earnedCoins = coins,
                        score = score,
                        waveReached = wave,
                        enemiesDestroyed = kills
                    )
                },
                onNavigateToUpgrades = {
                    navController.navigate(ROUTE_UPGRADES) {
                        popUpTo(ROUTE_HANGAR)
                    }
                },
                onOpenSettings = {
                    navController.navigate(ROUTE_SETTINGS)
                },
                onExitToHangar = {
                    navController.popBackStack(ROUTE_HANGAR, inclusive = false)
                }
            )
        }
    }
}

@Composable
private fun AppSettingsScreen(
    settings: GameSettings,
    settingsRepository: GameSettingsRepository,
    soundEffectsManager: SoundEffectsManager,
    onBack: () -> Unit
) {
    SettingsScreen(
        settings = settings,
        onMusicEnabledChange = settingsRepository::setMusicEnabled,
        onMusicVolumeChange = settingsRepository::setMusicVolume,
        onSfxEnabledChange = settingsRepository::setSfxEnabled,
        onSfxVolumeChange = settingsRepository::setSfxVolume,
        onScreenShakeChange = settingsRepository::setScreenShakeEnabled,
        onControlSensitivityChange = settingsRepository::setControlSensitivity,
        onTestSfx = { soundEffectsManager.play(SoundEvent.POWERUP) },
        onBack = onBack
    )
}
