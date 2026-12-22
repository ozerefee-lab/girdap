package com.example.ui

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.AppScreen
import com.example.data.CloudLeaderboardEntry
import com.example.data.CloudRepository
import com.example.data.GameMode
import com.example.data.GraphicsQuality
import com.example.data.HoleCatalog
import com.example.data.HudSnapshot
import com.example.data.MapId
import com.example.data.MatchRecord
import com.example.data.PlayerProfile
import com.example.data.ProfileRepository
import com.example.data.TrailStyle
import com.example.game.GameEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GlobalLeaderboardUiState {
    data object Loading : GlobalLeaderboardUiState
    data class Success(val entries: List<CloudLeaderboardEntry>) : GlobalLeaderboardUiState
    data class Error(val message: String) : GlobalLeaderboardUiState
}

class GameViewModel(
    application: Application,
    val userId: String,
    private val cloudRepository: CloudRepository?
) : ViewModel() {

    val isGuest: Boolean get() = cloudRepository == null

    private val repository = ProfileRepository(application)
    val soundManager = SoundManager(application)
    val engine = GameEngine(soundManager)

    private val _profile = MutableStateFlow(repository.load())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    val renderTick = mutableLongStateOf(0L)
    val currentFps = mutableIntStateOf(60)
    private var fpsFrames = 0
    private var fpsAccumSec = 0f
    private var hudSyncAccumSec = 0f
    private var lastHudScreen = AppScreen.MENU
    private var lastHudScore = -1
    private var lastHudLevel = -1
    private var lastHudBoost = false

    private val _globalLeaderboard = MutableStateFlow<GlobalLeaderboardUiState>(GlobalLeaderboardUiState.Loading)
    val globalLeaderboard: StateFlow<GlobalLeaderboardUiState> = _globalLeaderboard.asStateFlow()

    private val _showSkins = MutableStateFlow(false)
    val showSkins: StateFlow<Boolean> = _showSkins.asStateFlow()

    private val _showLeaderboard = MutableStateFlow(false)
    val showLeaderboard: StateFlow<Boolean> = _showLeaderboard.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showMissions = MutableStateFlow(false)
    val showMissions: StateFlow<Boolean> = _showMissions.asStateFlow()

    private val _showNameDialog = MutableStateFlow(false)
    val showNameDialog: StateFlow<Boolean> = _showNameDialog.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        val loaded = _profile.value
        soundManager.soundEnabled = loaded.soundEnabled
        soundManager.vibrationEnabled = loaded.vibrationEnabled
        engine.maxSparksLimit = loaded.graphicsQuality.maxSparks

        engine.onMatchFinished = { rank, score, swallowed, rivalsEaten ->
            handleMatchCompleted(rank, score, swallowed, rivalsEaten)
        }
        engine.initMenuAttract(
            mapId = loaded.selectedMapId,
            playerSkin = HoleCatalog.skinById(loaded.selectedSkinId),
            nickname = loaded.nickname
        )
        _hud.value = engine.snapshot()

        // Sync cloud profile & live global leaderboard only for signed-in Google accounts
        if (cloudRepository != null) {
            syncCloudProfile()
            observeLeaderboard()
        }
    }

    private fun syncCloudProfile() {
        val repo = cloudRepository ?: return
        viewModelScope.launch {
            repo.loadUserProfile()
                .onSuccess { remote ->
                    if (remote != null) {
                        val merged = updateProfile { local ->
                            PlayerProfile(
                                nickname = remote.nickname.ifBlank { local.nickname },
                                coins = maxOf(local.coins, remote.coins),
                                unlockedSkinIds = local.unlockedSkinIds + remote.unlockedSkinIds + "classic",
                                selectedSkinId = remote.selectedSkinId.ifBlank { local.selectedSkinId },
                                selectedMapId = remote.selectedMapId,
                                selectedMode = remote.selectedMode,
                                bestScore = maxOf(local.bestScore, remote.bestScore),
                                wins = maxOf(local.wins, remote.wins),
                                totalMatches = maxOf(local.totalMatches, remote.totalMatches),
                                totalSwallowed = maxOf(local.totalSwallowed, remote.totalSwallowed),
                                totalRivalsEaten = local.totalRivalsEaten,
                                totalScoreAccum = local.totalScoreAccum,
                                claimedMissionIds = local.claimedMissionIds,
                                soundEnabled = remote.soundEnabled,
                                vibrationEnabled = remote.vibrationEnabled,
                                useJoystick = remote.useJoystick,
                                joystickScale = local.joystickScale,
                                graphicsQuality = local.graphicsQuality,
                                trailStyle = local.trailStyle,
                                showFps = local.showFps,
                                showMinimap = local.showMinimap,
                                lastDailyClaimDay = local.lastDailyClaimDay,
                                dailyStreak = local.dailyStreak,
                                currentStage = local.currentStage,
                                highestStage = local.highestStage,
                                recentMatches = local.recentMatches
                            )
                        }
                        soundManager.soundEnabled = merged.soundEnabled
                        soundManager.vibrationEnabled = merged.vibrationEnabled
                        if (engine.screen == AppScreen.MENU) {
                            engine.initMenuAttract(
                                mapId = merged.selectedMapId,
                                playerSkin = HoleCatalog.skinById(merged.selectedSkinId),
                                nickname = merged.nickname
                            )
                            _hud.value = engine.snapshot()
                        }
                        repo.upsertLeaderboardEntry(merged)
                    } else {
                        val cur = _profile.value
                        repo.saveUserProfile(cur)
                        repo.upsertLeaderboardEntry(cur)
                    }
                }
        }
    }

    fun observeLeaderboard() {
        val repo = cloudRepository ?: return
        _globalLeaderboard.value = GlobalLeaderboardUiState.Loading
        viewModelScope.launch {
            repo.observeGlobalLeaderboard()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _globalLeaderboard.value = GlobalLeaderboardUiState.Error(
                        firestoreError?.localizedMessage ?: error.localizedMessage ?: "Bağlantı hatası"
                    )
                }
                .collect { entries ->
                    _globalLeaderboard.value = GlobalLeaderboardUiState.Success(entries)
                }
        }
    }

    fun stepFrame(dtSec: Float) {
        engine.update(dtSec)
        renderTick.longValue = renderTick.longValue + 1L

        fpsFrames++
        fpsAccumSec += dtSec
        if (fpsAccumSec >= 0.5f) {
            currentFps.intValue = (fpsFrames / fpsAccumSec).toInt().coerceIn(1, 240)
            fpsFrames = 0
            fpsAccumSec = 0f
        }

        hudSyncAccumSec += dtSec
        val p = engine.playerHole
        val curScreen = engine.screen
        val boostNow = engine.boostActiveTimer > 0f
        val stateChanged = (curScreen != lastHudScreen) ||
            (p.score != lastHudScore) ||
            (p.level != lastHudLevel) ||
            (boostNow != lastHudBoost)

        if (stateChanged || hudSyncAccumSec >= 0.11f) {
            hudSyncAccumSec = 0f
            lastHudScreen = curScreen
            lastHudScore = p.score
            lastHudLevel = p.level
            lastHudBoost = boostNow
            _hud.value = engine.snapshot()
        }
    }

    fun startMatch() {
        soundManager.playClick()
        _showSkins.value = false
        _showLeaderboard.value = false
        _showSettings.value = false
        _showMissions.value = false
        _showNameDialog.value = false
        engine.startMatch(_profile.value)
        _hud.value = engine.snapshot()
    }

    fun pauseGame() {
        soundManager.playClick()
        engine.setPaused(true)
        _hud.value = engine.snapshot()
    }

    fun resumeGame() {
        soundManager.playClick()
        engine.setPaused(false)
        _hud.value = engine.snapshot()
    }

    fun returnToMenu() {
        soundManager.playClick()
        val p = _profile.value
        engine.initMenuAttract(
            mapId = p.selectedMapId,
            playerSkin = HoleCatalog.skinById(p.selectedSkinId),
            nickname = p.nickname
        )
        _hud.value = engine.snapshot()
    }

    fun onDragInput(dx: Float, dy: Float) {
        engine.setDragInput(dx, dy)
    }

    fun triggerBoost() {
        engine.triggerBoost()
    }

    fun toggleControlMode() {
        soundManager.playClick()
        val updated = updateProfile { it.copy(useJoystick = !it.useJoystick) }
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun selectGraphicsQuality(quality: GraphicsQuality) {
        soundManager.playClick()
        engine.maxSparksLimit = quality.maxSparks
        updateProfile { it.copy(graphicsQuality = quality) }
    }

    fun toggleShowFps() {
        soundManager.playClick()
        updateProfile { it.copy(showFps = !it.showFps) }
    }

    fun toggleShowMinimap() {
        soundManager.playClick()
        updateProfile { it.copy(showMinimap = !it.showMinimap) }
    }

    fun canClaimDaily(profile: PlayerProfile): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return today > profile.lastDailyClaimDay
    }

    fun nextDailyRewardCoins(profile: PlayerProfile): Int {
        val today = System.currentTimeMillis() / 86_400_000L
        val streakIdx = if (today == profile.lastDailyClaimDay + 1L) profile.dailyStreak else 0
        val amounts = HoleCatalog.dailyRewardAmounts
        return amounts[streakIdx % amounts.size]
    }

    fun claimDailyReward() {
        val cur = _profile.value
        val today = System.currentTimeMillis() / 86_400_000L
        if (today <= cur.lastDailyClaimDay) return
        val nextStreak = if (today == cur.lastDailyClaimDay + 1L) cur.dailyStreak + 1 else 1
        val amounts = HoleCatalog.dailyRewardAmounts
        val reward = amounts[(nextStreak - 1) % amounts.size]
        soundManager.playVictory()
        val updated = updateProfile {
            it.copy(
                coins = it.coins + reward,
                lastDailyClaimDay = today,
                dailyStreak = nextStreak
            )
        }
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun selectJoystickScale(scale: Float) {
        soundManager.playClick()
        updateProfile { it.copy(joystickScale = scale.coerceIn(0.8f, 1.25f)) }
    }

    fun selectTrailStyle(style: TrailStyle) {
        soundManager.playClick()
        updateProfile { it.copy(trailStyle = style) }
        engine.playerTrailStyle = style
    }

    fun claimMission(missionId: String) {
        val mission = HoleCatalog.missions.firstOrNull { it.id == missionId } ?: return
        val cur = _profile.value
        if (cur.claimedMissionIds.contains(missionId)) return
        if (missionProgressFor(mission, cur) < mission.target) return
        soundManager.playLevelUp()
        val updated = updateProfile {
            it.copy(
                coins = it.coins + mission.rewardCoins,
                claimedMissionIds = it.claimedMissionIds + missionId
            )
        }
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun selectMode(mode: GameMode) {
        soundManager.playClick()
        val updated = updateProfile { it.copy(selectedMode = mode) }
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun selectMap(mapId: MapId) {
        soundManager.playClick()
        val updated = updateProfile { it.copy(selectedMapId = mapId) }
        if (engine.screen == AppScreen.MENU) {
            engine.initMenuAttract(
                mapId = mapId,
                playerSkin = HoleCatalog.skinById(updated.selectedSkinId),
                nickname = updated.nickname
            )
            _hud.value = engine.snapshot()
        }
        cloudRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveUserProfile(updated)
                repo.upsertLeaderboardEntry(updated)
            }
        }
    }

    fun selectOrBuySkin(skinId: String): Boolean {
        val skin = HoleCatalog.skinById(skinId)
        val cur = _profile.value
        if (cur.unlockedSkinIds.contains(skinId)) {
            soundManager.playClick()
            val updated = updateProfile { it.copy(selectedSkinId = skinId) }
            if (engine.screen == AppScreen.MENU) {
                engine.playerHole.skin = HoleCatalog.skinById(updated.selectedSkinId)
            }
            cloudRepository?.let { repo ->
                viewModelScope.launch {
                    repo.saveUserProfile(updated)
                    repo.upsertLeaderboardEntry(updated)
                }
            }
            return true
        }
        if (cur.coins >= skin.cost) {
            soundManager.playLevelUp()
            val updated = updateProfile {
                it.copy(
                    coins = it.coins - skin.cost,
                    unlockedSkinIds = it.unlockedSkinIds + skinId,
                    selectedSkinId = skinId
                )
            }
            if (engine.screen == AppScreen.MENU) {
                engine.playerHole.skin = HoleCatalog.skinById(updated.selectedSkinId)
            }
            cloudRepository?.let { repo ->
                viewModelScope.launch {
                    repo.saveUserProfile(updated)
                    repo.upsertLeaderboardEntry(updated)
                }
            }
            return true
        }
        _feedbackMessage.value = "Yetersiz altın!"
        return false
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun toggleSound() {
        val next = !_profile.value.soundEnabled
        soundManager.soundEnabled = next
        val updated = updateProfile { it.copy(soundEnabled = next) }
        if (next) soundManager.playClick()
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun toggleVibration() {
        val next = !_profile.value.vibrationEnabled
        soundManager.vibrationEnabled = next
        val updated = updateProfile { it.copy(vibrationEnabled = next) }
        if (next) soundManager.playClick()
        cloudRepository?.let { repo -> viewModelScope.launch { repo.saveUserProfile(updated) } }
    }

    fun updateNickname(name: String) {
        val cleaned = name.trim().take(14).ifBlank { "Misafir" }
        soundManager.playClick()
        val updated = updateProfile { it.copy(nickname = cleaned) }
        if (engine.screen == AppScreen.MENU) {
            engine.playerHole.name = cleaned
        }
        _showNameDialog.value = false
        cloudRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveUserProfile(updated)
                repo.upsertLeaderboardEntry(updated)
            }
        }
    }

    fun setShowSkins(show: Boolean) {
        soundManager.playClick()
        _showSkins.value = show
    }

    fun setShowLeaderboard(show: Boolean) {
        soundManager.playClick()
        _showLeaderboard.value = show
    }

    fun setShowSettings(show: Boolean) {
        soundManager.playClick()
        _showSettings.value = show
    }

    fun setShowMissions(show: Boolean) {
        soundManager.playClick()
        _showMissions.value = show
    }

    fun setShowNameDialog(show: Boolean) {
        soundManager.playClick()
        _showNameDialog.value = show
    }

    private fun handleMatchCompleted(rank: Int, score: Int, swallowed: Int, rivalsEaten: Int) {
        val cur = _profile.value
        val earned = engine.coinsEarnedLastMatch
        val newRecord = score > cur.bestScore
        engine.isNewRecord = newRecord

        val record = MatchRecord(
            timestampMs = System.currentTimeMillis(),
            mode = engine.currentMode,
            mapId = engine.currentMap,
            rank = rank,
            score = score,
            swallowed = swallowed,
            rivalsEaten = rivalsEaten,
            coinsEarned = earned
        )

        val stageCleared = (engine.currentMode != GameMode.SOLO && rank <= 3) ||
            (engine.currentMode == GameMode.SOLO && swallowed >= 40)

        val updated = updateProfile {
            val nextStage = if (stageCleared) {
                (it.currentStage + 1).coerceAtMost(Int.MAX_VALUE - 1)
            } else {
                it.currentStage
            }
            it.copy(
                coins = it.coins + earned,
                bestScore = maxOf(it.bestScore, score),
                wins = if (rank == 1 && engine.currentMode != GameMode.SOLO) it.wins + 1 else it.wins,
                totalMatches = it.totalMatches + 1,
                totalSwallowed = it.totalSwallowed + swallowed,
                totalRivalsEaten = it.totalRivalsEaten + rivalsEaten,
                totalScoreAccum = it.totalScoreAccum + score,
                currentStage = nextStage,
                highestStage = maxOf(it.highestStage, nextStage),
                recentMatches = listOf(record) + it.recentMatches.take(39)
            )
        }
        _hud.value = engine.snapshot()

        cloudRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveUserProfile(updated)
                repo.recordMatch(record)
                repo.upsertLeaderboardEntry(updated)
            }
        }
    }

    private fun updateProfile(transform: (PlayerProfile) -> PlayerProfile): PlayerProfile {
        var result = _profile.value
        _profile.update { old ->
            transform(old).also {
                result = it
                repository.save(it)
            }
        }
        return result
    }

    override fun onCleared() {
        soundManager.release()
        super.onCleared()
    }

    class Factory(
        private val application: Application,
        private val userId: String,
        private val cloudRepository: CloudRepository?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(application, userId, cloudRepository) as T
        }
    }
}
