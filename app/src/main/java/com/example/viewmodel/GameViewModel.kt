package com.example.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdLoadState
import com.example.ads.RewardedAdManager
import com.example.audio.SoundEngine
import com.example.data.TreasureRepository
import com.example.data.unwrapFirestoreError
import com.example.game3d.Game3DEngine
import com.example.game3d.GameHudSnapshot
import com.example.model.GameSettings
import com.example.model.LevelCatalog
import com.example.model.LevelCompletion
import com.example.model.LevelSpec
import com.example.model.MissionCatalog
import com.example.model.MissionProgress
import com.example.model.ReferralRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.model.WorldConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PostLevelRewardSummary(
    val level: LevelSpec,
    val stars: Int,
    val baseCoins: Long,
    val durationSeconds: Int,
    val coinsCollectedInLevel: Int,
    val chestsOpenedInLevel: Int,
    val appliedMultiplier: Int = 1,
    val adVerified: Boolean = false,
    val settled: Boolean = false
)

class GameViewModel(
    private val repository: TreasureRepository,
    val currentUserId: String,
    val userDisplayName: String?,
    val userEmail: String?,
    val adManager: RewardedAdManager,
    val soundEngine: SoundEngine
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _hudState = MutableStateFlow(GameHudSnapshot())
    val hudState: StateFlow<GameHudSnapshot> = _hudState.asStateFlow()

    private val _pendingRewardSummary = MutableStateFlow<PostLevelRewardSummary?>(null)
    val pendingRewardSummary: StateFlow<PostLevelRewardSummary?> = _pendingRewardSummary.asStateFlow()

    val adState: StateFlow<AdLoadState> = adManager.adState

    val engine: Game3DEngine = Game3DEngine(
        onCoinSound = { soundEngine.playCoin() },
        onJumpSound = { soundEngine.playJump() },
        onChestSound = { soundEngine.playChest() },
        onHitSound = { soundEngine.playHit() },
        onWinSound = { soundEngine.playVictory() },
        onHudUpdate = { snapshot ->
            _hudState.value = snapshot
            if (snapshot.isVictory && _pendingRewardSummary.value == null) {
                prepareVictoryReward()
            }
        }
    )

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile == null) UiState.Loading else {
                soundEngine.soundEnabled = profile.soundEnabled
                soundEngine.musicEnabled = profile.musicEnabled
                UiState.Success(profile)
            }
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(root.message ?: "Unable to sync player profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> = repository.observeTransactions(currentUserId)
        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(root.message ?: "Unable to load transactions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val settingsState: StateFlow<GameSettings> = repository.observeGameSettings()
        .catch { emit(GameSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val missionsCatalog: StateFlow<List<MissionCatalog>> = repository.observeMissionsCatalog()
        .catch { emit(LevelCatalog.defaultMissions) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LevelCatalog.defaultMissions)

    val missionProgressList: StateFlow<List<MissionProgress>> = repository.observeMissionProgress(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val worldsConfig: StateFlow<List<WorldConfig>> = repository.observeWorldsConfig()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val referralsState: StateFlow<List<ReferralRecord>> = repository.observeReferralsByReferrer(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val levelCompletionsState: StateFlow<List<LevelCompletion>> = repository.observeMyLevelCompletions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfileInitialized(currentUserId, userDisplayName, userEmail)
            _isAdmin.value = repository.checkIsAdmin(currentUserId, userEmail)
        }
        viewModelScope.launch {
            settingsState.collect { cfg ->
                if (cfg.adsEnabled) {
                    adManager.initialize(cfg.rewardedAdUnitId)
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun startLevel(levelSpec: LevelSpec) {
        _pendingRewardSummary.value = null
        engine.loadLevel(levelSpec)
        _hudState.value = GameHudSnapshot(totalCoinsInLevel = engine.coins.sumOf { it.value }, totalChestsInLevel = engine.chests.size)
    }

    fun exitLevelToMenu() {
        engine.isIntroMode = true
        engine.isPaused = false
        _pendingRewardSummary.value = null
    }

    private fun prepareVictoryReward() {
        val (stars, totalCoins, duration) = engine.computeEarnedSummary()
        val snap = _hudState.value
        _pendingRewardSummary.value = PostLevelRewardSummary(
            level = engine.currentLevel,
            stars = stars,
            baseCoins = totalCoins,
            durationSeconds = duration,
            coinsCollectedInLevel = snap.coinsCollected,
            chestsOpenedInLevel = snap.chestsOpened
        )
    }

    fun claimLevelReward(multiplier: Int, activity: Activity?) {
        val summary = _pendingRewardSummary.value ?: return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val settings = settingsState.value

        if (multiplier > 1) {
            if (!settings.adsEnabled) {
                _statusBanner.value = "Rewarded multipliers are currently disabled by admin."
                return
            }
            adManager.showRewardedAd(
                activity = activity,
                onRewardVerified = { _, _ ->
                    settleLevelCompletion(profile, summary, multiplier = multiplier, adVerified = true, settings = settings)
                },
                onAdDismissedWithoutReward = {
                    _statusBanner.value = "Ad closed before completion — multiplier not awarded."
                },
                onAdUnavailable = { reason ->
                    _statusBanner.value = "$reason You can still claim your 1x reward."
                }
            )
        } else {
            settleLevelCompletion(profile, summary, multiplier = 1, adVerified = false, settings = settings)
        }
    }

    private fun settleLevelCompletion(
        profile: UserProfile,
        summary: PostLevelRewardSummary,
        multiplier: Int,
        adVerified: Boolean,
        settings: GameSettings
    ) {
        if (summary.settled) return
        val totalAward = (summary.baseCoins * multiplier).coerceAtMost(1500L)
        viewModelScope.launch {
            val res = repository.recordLevelCompletion(
                profile = profile,
                worldId = summary.level.world.worldNumber,
                levelNumber = summary.level.levelNumber,
                stars = summary.stars,
                coinsToAward = totalAward,
                multiplier = multiplier,
                adVerified = adVerified,
                durationSeconds = summary.durationSeconds,
                adGateAfterLevel = settings.adGateAfterLevel.toInt(),
                coinsCollectedInLevel = summary.coinsCollectedInLevel,
                chestsOpenedInLevel = summary.chestsOpenedInLevel
            )
            res.onSuccess {
                _pendingRewardSummary.value = summary.copy(
                    appliedMultiplier = multiplier,
                    adVerified = adVerified,
                    settled = true
                )
                soundEngine.playChest()
                _statusBanner.value = "+$totalAward in-game coins added!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save level reward."
            }
        }
    }

    fun unlockLevelViaAd(targetLevelId: String, activity: Activity?) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        adManager.showRewardedAd(
            activity = activity,
            onRewardVerified = { _, _ ->
                viewModelScope.launch {
                    repository.unlockLevelWithAd(profile, targetLevelId)
                        .onSuccess {
                            soundEngine.playChest()
                            _statusBanner.value = "Stage unlocked via verified rewarded ad!"
                        }
                        .onFailure { _statusBanner.value = it.localizedMessage }
                }
            },
            onAdDismissedWithoutReward = {
                _statusBanner.value = "Watch the full ad to unlock the stage, or use Coins."
            },
            onAdUnavailable = { reason ->
                _statusBanner.value = "$reason Use Coins instead so you aren't blocked."
            }
        )
    }

    fun unlockLevelViaCoins(targetLevelId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val cost = settingsState.value.fallbackUnlockCostCoins
        viewModelScope.launch {
            repository.unlockLevelWithCoins(profile, targetLevelId, cost)
                .onSuccess {
                    soundEngine.playChest()
                    _statusBanner.value = "Stage unlocked using $cost coins!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun watchBonusAd(activity: Activity?) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val bonus = settingsState.value.watchAdBonusCoins
        adManager.showRewardedAd(
            activity = activity,
            onRewardVerified = { _, _ ->
                viewModelScope.launch {
                    repository.claimWatchAdBonus(profile, bonus)
                        .onSuccess { awarded ->
                            soundEngine.playCoin()
                            _statusBanner.value = "+$awarded non-transferable coins credited!"
                        }
                        .onFailure { _statusBanner.value = it.localizedMessage }
                }
            },
            onAdDismissedWithoutReward = {
                _statusBanner.value = "Ad cancelled before completion. No coins awarded."
            },
            onAdUnavailable = { reason ->
                _statusBanner.value = reason
            }
        )
    }

    fun claimDailyChest() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val base = settingsState.value.dailyBaseCoins
        viewModelScope.launch {
            repository.claimDailyLoginReward(profile, base)
                .onSuccess { (streak, reward) ->
                    soundEngine.playChest()
                    _statusBanner.value = "Day $streak Chest opened: +$reward Coins!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun claimMission(mission: MissionCatalog, progressDocId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.claimMissionReward(profile, mission, progressDocId)
                .onSuccess { reward ->
                    soundEngine.playChest()
                    _statusBanner.value = "Mission claimed: +$reward Coins!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun applyReferralCode(code: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val bonus = settingsState.value.referralBonusCoins
        viewModelScope.launch {
            repository.applyReferralCode(profile, code, bonus)
                .onSuccess { msg ->
                    soundEngine.playCoin()
                    _statusBanner.value = msg
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun claimReferral(record: ReferralRecord) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.claimQualifiedReferral(profile, record)
                .onSuccess { reward ->
                    soundEngine.playChest()
                    _statusBanner.value = "Referral reward claimed: +$reward Coins!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateSettings(displayName: String, avatarId: String, sound: Boolean, music: Boolean) {
        soundEngine.soundEnabled = sound
        soundEngine.musicEnabled = music
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, displayName, avatarId, sound, music)
                .onSuccess { _statusBanner.value = "Explorer settings saved." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun currentDayKey(): String = repository.currentDayKey()
    fun currentWeekKey(): String = repository.currentWeekKey()
}
