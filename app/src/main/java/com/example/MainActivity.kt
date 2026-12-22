package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.data.AuthScreen
import com.example.data.CloudRepository
import com.example.data.HoleCatalog
import com.example.data.ProfileRepository
import com.example.data.isFirebaseConfigured
import com.example.data.signOutGoogle
import com.example.ui.EditNameDialogOverlay
import com.example.ui.GameCanvas
import com.example.ui.GameHud
import com.example.ui.GameViewModel
import com.example.ui.LeaderboardOverlay
import com.example.ui.MenuScreen
import com.example.ui.MissionsOverlay
import com.example.ui.PauseDialogOverlay
import com.example.ui.ResultsScreen
import com.example.ui.SettingsOverlay
import com.example.ui.SkinsShopOverlay
import com.example.ui.hasClaimableMission
import com.example.ui.theme.HoleIoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HoleIoTheme {
                HoleIoRoot()
            }
        }
    }
}

@Composable
private fun HoleIoRoot() {
    val context = LocalContext.current
    val application = remember(context) { context.applicationContext as Application }
    val profileRepo = remember(application) { ProfileRepository(application) }

    val firebaseReady = remember(application) { isFirebaseConfigured(application) }

    var currentUser by remember(firebaseReady) {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var isGuestMode by remember(firebaseReady) {
        mutableStateOf(!firebaseReady || profileRepo.isGuestPreferred())
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = if (firebaseReady) currentUser else null
    if (firebaseReady && user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                profileRepo.setGuestPreferred(false)
                isGuestMode = false
                currentUser = Firebase.auth.currentUser
            },
            onPlayAsGuest = {
                profileRepo.setGuestPreferred(true)
                isGuestMode = true
            }
        )
    } else {
        val activeKey = user?.uid ?: "guest"
        val cloudRepo = remember(activeKey, firebaseReady) {
            if (firebaseReady && user != null) CloudRepository(application) else null
        }

        key(activeKey) {
            val vm: GameViewModel = viewModel(
                key = activeKey,
                factory = GameViewModel.Factory(application, user?.uid ?: "", cloudRepo)
            )
            HoleIoApp(
                vm = vm,
                currentUserId = user?.uid ?: "",
                onRequestSignIn = {
                    if (firebaseReady) {
                        profileRepo.setGuestPreferred(false)
                        isGuestMode = false
                    }
                },
                onAfterSignOut = {
                    profileRepo.setGuestPreferred(false)
                    isGuestMode = !firebaseReady
                }
            )
        }
    }
}

@Composable
private fun HoleIoApp(
    vm: GameViewModel,
    currentUserId: String,
    onRequestSignIn: () -> Unit,
    onAfterSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val globalState by vm.globalLeaderboard.collectAsStateWithLifecycle()
    val showSkins by vm.showSkins.collectAsStateWithLifecycle()
    val showLeaderboard by vm.showLeaderboard.collectAsStateWithLifecycle()
    val showSettings by vm.showSettings.collectAsStateWithLifecycle()
    val showMissions by vm.showMissions.collectAsStateWithLifecycle()
    val showNameDialog by vm.showNameDialog.collectAsStateWithLifecycle()
    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()

    // Display-synced 60/120Hz simulation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dt = (nowNanos - lastNanos) / 1_000_000_000f
                    vm.stepFrame(dt)
                }
                lastNanos = nowNanos
            }
        }
    }

    // Auto-clear shop toast feedback
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1800L)
            vm.clearFeedback()
        }
    }

    // Proper Back button handling across overlays and screens
    BackHandler(enabled = showNameDialog || showSettings || showMissions || showSkins || showLeaderboard || hud.screen == AppScreen.PLAYING || hud.screen == AppScreen.PAUSED || hud.screen == AppScreen.RESULTS) {
        when {
            showNameDialog -> vm.setShowNameDialog(false)
            showSettings -> vm.setShowSettings(false)
            showMissions -> vm.setShowMissions(false)
            showSkins -> vm.setShowSkins(false)
            showLeaderboard -> vm.setShowLeaderboard(false)
            hud.screen == AppScreen.PLAYING -> vm.pauseGame()
            hud.screen == AppScreen.PAUSED -> vm.resumeGame()
            hud.screen == AppScreen.RESULTS -> vm.returnToMenu()
        }
    }

    val accountAction: () -> Unit = {
        if (vm.isGuest) {
            onRequestSignIn()
        } else {
            signOutGoogle(credentialManager, scope)
            onAfterSignOut()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val equippedSkin = HoleCatalog.skinById(profile.selectedSkinId)

        // Live animated 3D city runs underneath every screen (zero per-frame recomposition!)
        GameCanvas(
            engine = vm.engine,
            frameTick = { vm.renderTick.longValue },
            graphicsQuality = profile.graphicsQuality,
            inputEnabled = hud.screen == AppScreen.PLAYING && !showSkins && !showLeaderboard && !showSettings && !showMissions && !showNameDialog,
            allowCanvasDrag = !profile.useJoystick,
            onDragVector = vm::onDragInput,
            modifier = Modifier.fillMaxSize()
        )

        when (hud.screen) {
            AppScreen.MENU -> {
                MenuScreen(
                    profile = profile,
                    isGuest = vm.isGuest,
                    hasClaimableMission = hasClaimableMission(profile),
                    canClaimDaily = vm.canClaimDaily(profile),
                    dailyRewardCoins = vm.nextDailyRewardCoins(profile),
                    spinAngleRad = vm.engine.playerHole.spinAngle,
                    onPlay = vm::startMatch,
                    onSelectMode = vm::selectMode,
                    onSelectMap = vm::selectMap,
                    onClaimDaily = vm::claimDailyReward,
                    onOpenSkins = { vm.setShowSkins(true) },
                    onOpenLeaderboard = { vm.setShowLeaderboard(true) },
                    onOpenMissions = { vm.setShowMissions(true) },
                    onOpenSettings = { vm.setShowSettings(true) },
                    onEditName = { vm.setShowNameDialog(true) },
                    onToggleSound = vm::toggleSound,
                    onToggleVibration = vm::toggleVibration,
                    onToggleControlMode = vm::toggleControlMode,
                    onAccountAction = accountAction
                )
            }
            AppScreen.PLAYING -> {
                GameHud(
                    hud = hud,
                    useJoystick = profile.useJoystick,
                    joystickScale = profile.joystickScale,
                    joystickAccent = equippedSkin.outerRim,
                    showFps = profile.showFps,
                    fpsProvider = { vm.currentFps.intValue },
                    showMinimap = profile.showMinimap,
                    engine = vm.engine,
                    frameTick = { vm.renderTick.longValue },
                    onJoystickVector = vm::onDragInput,
                    onBoost = vm::triggerBoost,
                    onPause = vm::pauseGame
                )
            }
            AppScreen.PAUSED -> {
                GameHud(
                    hud = hud,
                    useJoystick = profile.useJoystick,
                    joystickScale = profile.joystickScale,
                    joystickAccent = equippedSkin.outerRim,
                    showFps = profile.showFps,
                    fpsProvider = { vm.currentFps.intValue },
                    showMinimap = profile.showMinimap,
                    engine = vm.engine,
                    frameTick = { vm.renderTick.longValue },
                    onJoystickVector = { _, _ -> },
                    onBoost = {},
                    onPause = vm::resumeGame
                )
                PauseDialogOverlay(
                    onResume = vm::resumeGame,
                    onRestart = vm::startMatch,
                    onMainMenu = vm::returnToMenu
                )
            }
            AppScreen.RESULTS -> {
                ResultsScreen(
                    hud = hud,
                    confetti = vm.engine.confetti,
                    frameTick = { vm.renderTick.longValue },
                    onPlayAgain = vm::startMatch,
                    onMainMenu = vm::returnToMenu,
                    onOpenSkins = { vm.setShowSkins(true) }
                )
            }
        }

        if (showSkins) {
            SkinsShopOverlay(
                profile = profile,
                spinAngleRad = vm.engine.playerHole.spinAngle,
                feedbackMessage = feedback,
                onSelectOrBuy = vm::selectOrBuySkin,
                onClose = { vm.setShowSkins(false) }
            )
        }

        if (showLeaderboard) {
            LeaderboardOverlay(
                profile = profile,
                currentUserId = currentUserId,
                isGuest = vm.isGuest,
                globalState = globalState,
                onRetryGlobal = vm::observeLeaderboard,
                onRequestSignIn = {
                    vm.setShowLeaderboard(false)
                    onRequestSignIn()
                },
                onClose = { vm.setShowLeaderboard(false) }
            )
        }

        if (showMissions) {
            MissionsOverlay(
                profile = profile,
                onClaimMission = vm::claimMission,
                onClose = { vm.setShowMissions(false) }
            )
        }

        if (showSettings) {
            SettingsOverlay(
                profile = profile,
                isGuest = vm.isGuest,
                onSaveNickname = vm::updateNickname,
                onSelectGraphicsQuality = vm::selectGraphicsQuality,
                onToggleControlMode = vm::toggleControlMode,
                onSelectJoystickScale = vm::selectJoystickScale,
                onSelectTrailStyle = vm::selectTrailStyle,
                onToggleSound = vm::toggleSound,
                onToggleVibration = vm::toggleVibration,
                onToggleShowFps = vm::toggleShowFps,
                onToggleShowMinimap = vm::toggleShowMinimap,
                onAccountAction = {
                    vm.setShowSettings(false)
                    accountAction()
                },
                onClose = { vm.setShowSettings(false) }
            )
        }

        if (showNameDialog) {
            EditNameDialogOverlay(
                currentName = profile.nickname,
                onSave = vm::updateNickname,
                onCancel = { vm.setShowNameDialog(false) }
            )
        }
    }
}
