package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SoundEngine
import com.example.auth.signOutUser
import com.example.data.PlayerRepository
import com.example.game.ColorJumpEngine
import com.example.model.CharacterCatalog
import com.example.model.GamePhase
import com.example.model.GameSnapshot
import com.example.model.PlayerProfile
import com.example.model.UiState
import com.example.ui.components.GameCanvasRenderer
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.GameOverOverlay
import com.example.ui.screens.HomeOverlay
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.PlayingHud
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.BerryCoralLight
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.ColorJumpTheme
import com.example.ui.theme.PlumInk
import com.example.ui.theme.PlumMuted
import com.example.viewmodel.GameProfileViewModel
import com.example.viewmodel.ProfileEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PLAY(R.string.tab_play, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_play"),
    CHARACTERS(R.string.tab_characters, Icons.Rounded.Pets, Icons.Outlined.Pets, "nav_characters"),
    LEADERBOARD(R.string.tab_leaderboard, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_leaderboard")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ColorJumpTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val viewModel: GameProfileViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GameProfileViewModel(
                            repository = PlayerRepository(db),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName
                        )
                    }
                }
            )
            ColorJumpAppShell(
                viewModel = viewModel,
                fallbackDisplayName = user.displayName ?: "Sky Jumper"
            )
        }
    }
}

@Composable
private fun ColorJumpAppShell(
    viewModel: GameProfileViewModel,
    fallbackDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: PlayerProfile(
        userId = viewModel.currentUserId,
        displayName = fallbackDisplayName
    )
    val activeCharacter = remember(profile.selectedCharacterId) {
        CharacterCatalog.byId(profile.selectedCharacterId)
    }

    var currentTab by remember { mutableStateOf(AppTab.PLAY) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editNameText by remember { mutableStateOf(profile.displayName) }

    // Procedural cartoon sound & music synthesizer
    val soundEngine = remember { SoundEngine() }
    DisposableEffect(Unit) {
        soundEngine.start()
        onDispose { soundEngine.release() }
    }

    // Pause audio when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> soundEngine.setForeground(true)
                Lifecycle.Event.ON_PAUSE -> soundEngine.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Local optimistic audio toggles synced to cloud
    var localMusicEnabled by remember(profile.musicEnabled) { mutableStateOf(profile.musicEnabled) }
    var localSfxEnabled by remember(profile.sfxEnabled) { mutableStateOf(profile.sfxEnabled) }
    LaunchedEffect(localMusicEnabled, localSfxEnabled) {
        soundEngine.musicEnabled = localMusicEnabled
        soundEngine.sfxEnabled = localSfxEnabled
    }

    // Game simulation engine
    val engine = remember {
        ColorJumpEngine(
            onJump = { soundEngine.playJump() },
            onDoubleJump = { soundEngine.playDoubleJump() },
            onLand = { soundEngine.playLand() },
            onCoin = { combo -> soundEngine.playCoin(combo) },
            onGameOver = { summary ->
                soundEngine.playGameOver()
                viewModel.recordRunCompleted(summary.score, summary.coinsCollected)
            }
        )
    }

    LaunchedEffect(activeCharacter, profile.bestScore) {
        engine.activeCharacter = activeCharacter
        engine.currentBestScore = profile.bestScore
    }

    var snapshot by remember { mutableStateOf(GameSnapshot()) }

    // Drive smooth 60/120fps frame loop while on Play tab
    LaunchedEffect(currentTab) {
        if (currentTab != AppTab.PLAY) {
            soundEngine.setGameplayActive(false)
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameNanos
                val next = engine.step(dt)
                snapshot = next
                soundEngine.setGameplayActive(next.phase == GamePhase.PLAYING)
            }
        }
    }

    // Handle ViewModel toast & SFX events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfileEvent.Toast -> snackbarHostState.showSnackbar(event.message)
                ProfileEvent.CharacterUnlocked -> soundEngine.playUnlock()
                ProfileEvent.CharacterEquipped -> soundEngine.playButton()
            }
        }
    }

    // Back button behavior for sub-tabs & active gameplay
    BackHandler(enabled = currentTab != AppTab.PLAY || snapshot.phase == GamePhase.PLAYING || snapshot.phase == GamePhase.PAUSED) {
        when {
            currentTab != AppTab.PLAY -> currentTab = AppTab.PLAY
            snapshot.phase == GamePhase.PLAYING -> engine.pause()
            snapshot.phase == GamePhase.PAUSED -> engine.resetToReady()
        }
    }

    val showChromeNav = currentTab != AppTab.PLAY || snapshot.phase == GamePhase.READY
    val toggleMusic = {
        val next = !localMusicEnabled
        localMusicEnabled = next
        soundEngine.playButton()
        viewModel.setAudioPreferences(next, localSfxEnabled)
    }
    val toggleSfx = {
        val next = !localSfxEnabled
        localSfxEnabled = next
        if (next) soundEngine.playButton()
        viewModel.setAudioPreferences(localMusicEnabled, next)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showChromeNav && !isExpanded) {
                    NavigationBar(
                        containerColor = CloudWhite.copy(alpha = 0.96f),
                        tonalElevation = 8.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    soundEngine.playButton()
                                    currentTab = tab
                                    if (tab != AppTab.PLAY) engine.pause()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BerryCoral,
                                    selectedTextColor = BerryCoral,
                                    indicatorColor = BerryCoralLight,
                                    unselectedIconColor = PlumMuted,
                                    unselectedTextColor = PlumMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                if (showChromeNav && isExpanded) {
                    NavigationRail(
                        containerColor = CloudWhite.copy(alpha = 0.96f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    soundEngine.playButton()
                                    currentTab = tab
                                    if (tab != AppTab.PLAY) engine.pause()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BerryCoral,
                                    selectedTextColor = BerryCoral,
                                    indicatorColor = BerryCoralLight,
                                    unselectedIconColor = PlumMuted,
                                    unselectedTextColor = PlumMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppTab.PLAY -> {
                            val gameDesc = stringResource(R.string.cd_game_canvas)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .semantics { contentDescription = gameDesc }
                                    .clickable(
                                        enabled = snapshot.phase == GamePhase.PLAYING,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { engine.onTap() }
                                    )
                            ) {
                                val aspect = if (maxHeight > 0.dp) maxWidth / maxHeight else 0.56f
                                engine.worldAspect = aspect

                                GameCanvasRenderer(
                                    snapshot = snapshot,
                                    character = activeCharacter
                                )

                                // Overlay Layer (respects notches/status bar & nav bar)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.safeDrawing),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (snapshot.phase) {
                                        GamePhase.READY -> {
                                            HomeOverlay(
                                                bestScore = profile.bestScore,
                                                totalCoins = profile.totalCoins,
                                                musicEnabled = localMusicEnabled,
                                                sfxEnabled = localSfxEnabled,
                                                onToggleMusic = toggleMusic,
                                                onToggleSfx = toggleSfx,
                                                onPlayClicked = {
                                                    soundEngine.playButton()
                                                    engine.startRun()
                                                },
                                                onEditNameClicked = {
                                                    editNameText = profile.displayName
                                                    showEditNameDialog = true
                                                },
                                                onSignOutClicked = {
                                                    soundEngine.setForeground(false)
                                                    signOutUser(credentialManager, scope)
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        GamePhase.PLAYING -> {
                                            PlayingHud(
                                                score = snapshot.score,
                                                coinsCollected = snapshot.coinsCollected,
                                                comboCount = snapshot.comboCount,
                                                musicEnabled = localMusicEnabled,
                                                sfxEnabled = localSfxEnabled,
                                                onToggleMusic = toggleMusic,
                                                onToggleSfx = toggleSfx,
                                                onPauseClicked = {
                                                    soundEngine.playButton()
                                                    engine.pause()
                                                },
                                                modifier = Modifier.align(Alignment.TopCenter)
                                            )
                                        }
                                        GamePhase.PAUSED -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0xFF1E2440).copy(alpha = 0.35f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                PauseOverlay(
                                                    onResume = {
                                                        soundEngine.playButton()
                                                        engine.resume()
                                                    },
                                                    onRestart = {
                                                        soundEngine.playButton()
                                                        engine.startRun()
                                                    },
                                                    onHome = {
                                                        soundEngine.playButton()
                                                        engine.resetToReady()
                                                    }
                                                )
                                            }
                                        }
                                        GamePhase.GAME_OVER -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0xFF1E2440).copy(alpha = 0.42f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                snapshot.lastSummary?.let { summary ->
                                                    GameOverOverlay(
                                                        summary = summary,
                                                        onRestart = {
                                                            soundEngine.playButton()
                                                            engine.startRun()
                                                        },
                                                        onHome = {
                                                            soundEngine.playButton()
                                                            engine.resetToReady()
                                                        },
                                                        onOpenCharacters = {
                                                            soundEngine.playButton()
                                                            engine.resetToReady()
                                                            currentTab = AppTab.CHARACTERS
                                                        },
                                                        onOpenLeaderboard = {
                                                            soundEngine.playButton()
                                                            engine.resetToReady()
                                                            currentTab = AppTab.LEADERBOARD
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppTab.CHARACTERS -> {
                            CharactersScreen(
                                profile = profile,
                                isBusy = isBusy,
                                onUnlockOrEquip = { id -> viewModel.unlockOrEquipCharacter(id) },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            )
                        }

                        AppTab.LEADERBOARD -> {
                            LeaderboardScreen(
                                profile = profile,
                                leaderboardState = leaderboardState,
                                onRetry = { viewModel.retryLeaderboard() },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = stringResource(R.string.action_edit_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PlumInk
                )
            },
            text = {
                OutlinedTextField(
                    value = editNameText,
                    onValueChange = { if (it.length <= 24) editNameText = it },
                    label = { Text(stringResource(R.string.label_nickname_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateDisplayName(editNameText)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("nickname_save_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
