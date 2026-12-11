package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Explorer",
    val email: String = "",
    val avatarId: String = "explorer_1",
    val coins: Long = 100L,
    val promoPoints: Long = 0L,
    val unlockedLevelIds: List<String> = listOf("1_1"),
    val completedLevelIds: List<String> = emptyList(),
    val totalStars: Long = 0L,
    val totalCoinsEarned: Long = 100L,
    val totalAdsWatched: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referralRewardClaimed: Boolean = false,
    val referralCount: Long = 0L,
    val accountStatus: String = "active",
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "level_reward",
    val currency: String = "COINS",
    val amount: Long = 0L,
    val status: String = "verified",
    val adVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionCatalog(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val type: String = "daily", // daily, weekly, achievement
    val metric: String = "levels_completed", // coins_collected, levels_completed, chests_opened, ads_watched, three_stars
    val target: Long = 1L,
    val rewardCoins: Long = 50L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missionId: String = "",
    val progress: Long = 0L,
    val claimed: Boolean = false,
    val periodKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LevelCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val worldId: Long = 1L,
    val levelNumber: Long = 1L,
    val stars: Long = 1L,
    val coinsEarned: Long = 0L,
    val multiplierApplied: Long = 1L,
    val adVerified: Boolean = false,
    val durationSeconds: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val status: String = "pending", // pending, qualified, rewarded
    val rewardCoins: Long = 250L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameSettings(
    @DocumentId val id: String = "gameSettings",
    val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
    val adsEnabled: Boolean = true,
    val adGateAfterLevel: Long = 3L,
    val fallbackUnlockCostCoins: Long = 200L,
    val watchAdBonusCoins: Long = 75L,
    val dailyBaseCoins: Long = 100L,
    val referralBonusCoins: Long = 250L,
    val surveyPartnerEnabled: Boolean = false,
    val surveyPartnerName: String = "Not Configured",
    val doubleMultiplierEnabled: Boolean = true,
    val tripleMultiplierEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldConfig(
    @DocumentId val id: String = "",
    val worldNumber: Long = 1L,
    val name: String = "",
    val subtitle: String = "",
    val baseRewardCoins: Long = 100L,
    val adGateAfterLevel: Long = 3L,
    val enabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
