package com.example.data

import com.example.model.GameSettings
import com.example.model.LevelCatalog
import com.example.model.LevelCompletion
import com.example.model.MissionCatalog
import com.example.model.MissionProgress
import com.example.model.ReferralRecord
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.model.WorldConfig
import com.example.model.WorldTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class TreasureRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun currentWeekKey(): String {
        val sdf = SimpleDateFormat("yyyy-'W'ww", Locale.US)
        return sdf.format(Date())
    }

    private fun generateReferralCode(uid: String): String {
        val cleaned = uid.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
        val suffix = cleaned.take(6).padEnd(6, '7')
        return "TQ$suffix"
    }

    suspend fun ensureUserProfileInitialized(
        uid: String,
        displayName: String?,
        email: String?
    ): Result<UserProfile> {
        val docRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user profile init." }
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                ensureReferralCodeMapping(uid, profile.referralCode.ifBlank { generateReferralCode(uid) }, profile.displayName)
                Result.success(profile)
            } else {
                val safeName = (displayName?.trim()?.take(48)).orEmpty().ifBlank { "Explorer" }
                val safeEmail = (email?.trim()?.take(118)).orEmpty()
                val refCode = generateReferralCode(uid)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "avatarId" to "explorer_1",
                    "coins" to 100L,
                    "promoPoints" to 0L,
                    "unlockedLevelIds" to listOf("1_1"),
                    "completedLevelIds" to emptyList<String>(),
                    "totalStars" to 0L,
                    "totalCoinsEarned" to 100L,
                    "totalAdsWatched" to 0L,
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "referralCode" to refCode,
                    "referredByCode" to "",
                    "referralRewardClaimed" to false,
                    "referralCount" to 0L,
                    "accountStatus" to "active",
                    "soundEnabled" to true,
                    "musicEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                ensureReferralCodeMapping(uid, refCode, safeName)
                recordTransaction(
                    uid = uid,
                    title = "Welcome Explorer Bonus",
                    category = "daily_login",
                    amount = 100L,
                    adVerified = false
                )
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid, displayName = safeName, email = safeEmail, referralCode = refCode)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun ensureReferralCodeMapping(uid: String, code: String, ownerName: String) {
        val codeRef = db.collection("referralCodes").document(code)
        try {
            val snap = codeRef.get().await()
            if (!snap.exists()) {
                codeRef.set(
                    mapOf(
                        "code" to code,
                        "ownerUid" to uid,
                        "ownerName" to ownerName.take(48).ifBlank { "Explorer" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, codeRef.path)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        requireUserId()
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGameSettings(): Flow<GameSettings> = flow {
        requireUserId()
        val path = "config/gameSettings"
        emitAll(
            db.collection("config").document("gameSettings")
                .snapshots()
                .map { snap ->
                    snap.toObject(GameSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: GameSettings()
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    handleFirestoreError(root, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMissionsCatalog(): Flow<List<MissionCatalog>> = flow {
        requireUserId()
        val path = "missions"
        emitAll(
            db.collection("missions")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(MissionCatalog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) LevelCatalog.defaultMissions else remote
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMissionProgress(uid: String): Flow<List<MissionProgress>> = flow {
        requireUserId()
        val path = "users/$uid/missions"
        emitAll(
            db.collection("users").document(uid).collection("missions")
                .snapshots()
                .map { snap -> snap.toObjects(MissionProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeWorldsConfig(): Flow<List<WorldConfig>> = flow {
        requireUserId()
        val path = "worlds"
        emitAll(
            db.collection("worlds")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(WorldConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) {
                        WorldTheme.entries.map {
                            WorldConfig(
                                id = "world_${it.worldNumber}",
                                worldNumber = it.worldNumber.toLong(),
                                name = it.title,
                                subtitle = it.subtitle,
                                baseRewardCoins = it.baseRewardCoins,
                                adGateAfterLevel = 3L,
                                enabled = true
                            )
                        }
                    } else {
                        list.sortedBy { it.worldNumber }
                    }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeReferralsByReferrer(uid: String): Flow<List<ReferralRecord>> = flow {
        requireUserId()
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyLevelCompletions(uid: String): Flow<List<LevelCompletion>> = flow {
        requireUserId()
        val path = "levelCompletions"
        emitAll(
            db.collection("levelCompletions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(LevelCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun recordLevelCompletion(
        profile: UserProfile,
        worldId: Int,
        levelNumber: Int,
        stars: Int,
        coinsToAward: Long,
        multiplier: Int,
        adVerified: Boolean,
        durationSeconds: Int,
        adGateAfterLevel: Int,
        coinsCollectedInLevel: Int,
        chestsOpenedInLevel: Int
    ): Result<Unit> {
        val uid = profile.userId
        val levelId = "${worldId}_$levelNumber"
        val userRef = db.collection("users").document(uid)
        val completionId = "comp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val completionRef = db.collection("levelCompletions").document(completionId)
        return try {
            check(requireUserId() == uid)
            val safeCoins = coinsToAward.coerceIn(0L, 1500L)
            val newCompleted = (profile.completedLevelIds + levelId).distinct().take(30)
            val newUnlocked = profile.unlockedLevelIds.toMutableSet()

            // Determine if next level unlocks automatically or requires Ad-Gate
            val nextId = LevelCatalog.nextLevelId(levelId)
            val isAdGatedBoundary = levelNumber >= adGateAfterLevel && levelNumber < 5
            if (nextId != null && !isAdGatedBoundary) {
                newUnlocked.add(nextId)
            }
            // Completing level 5 of a world unlocks level 1 of next world
            if (levelNumber == 5 && worldId < 5) {
                newUnlocked.add("${worldId + 1}_1")
            }

            val updates = mutableMapOf<String, Any>(
                "coins" to (profile.coins + safeCoins),
                "totalCoinsEarned" to (profile.totalCoinsEarned + safeCoins),
                "completedLevelIds" to newCompleted,
                "unlockedLevelIds" to newUnlocked.toList().take(30),
                "totalStars" to (profile.totalStars + stars).coerceAtMost(150L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adVerified && multiplier > 1) {
                updates["totalAdsWatched"] = profile.totalAdsWatched + 1L
            }

            userRef.update(updates).await()

            completionRef.set(
                mapOf(
                    "userId" to uid,
                    "worldId" to worldId.toLong(),
                    "levelNumber" to levelNumber.toLong(),
                    "stars" to stars.toLong(),
                    "coinsEarned" to safeCoins,
                    "multiplierApplied" to multiplier.toLong(),
                    "adVerified" to adVerified,
                    "durationSeconds" to durationSeconds.coerceIn(1, 3600).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransaction(
                uid = uid,
                title = "World $worldId-$levelNumber (${multiplier}x)",
                category = if (multiplier > 1) "ad_multiplier" else "level_reward",
                amount = safeCoins,
                adVerified = adVerified
            )

            // Update mission progress counters
            incrementMissionMetric(uid, "levels_completed", 1L)
            incrementMissionMetric(uid, "coins_collected", coinsCollectedInLevel.toLong().coerceAtLeast(1L))
            if (chestsOpenedInLevel > 0) {
                incrementMissionMetric(uid, "chests_opened", chestsOpenedInLevel.toLong())
            }
            if (stars == 3) {
                incrementMissionMetric(uid, "three_stars", 1L)
            }
            if (adVerified && multiplier > 1) {
                incrementMissionMetric(uid, "ads_watched", 1L)
            }

            // Qualify pending referral when referred player finishes their first level
            if (profile.referredByCode.isNotBlank() && !profile.referralRewardClaimed) {
                qualifyReferralOnFirstLevel(uid)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    private suspend fun qualifyReferralOnFirstLevel(uid: String) {
        val refDoc = db.collection("referrals").document(uid)
        try {
            val snap = refDoc.get().await()
            if (snap.exists() && snap.getString("status") == "pending") {
                refDoc.update(
                    mapOf(
                        "status" to "qualified",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(uid).update(
                    mapOf(
                        "referralRewardClaimed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
        }
    }

    suspend fun unlockLevelWithAd(profile: UserProfile, targetLevelId: String): Result<Unit> {
        val uid = profile.userId
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            val newUnlocked = (profile.unlockedLevelIds + targetLevelId).distinct().take(30)
            userRef.update(
                mapOf(
                    "unlockedLevelIds" to newUnlocked,
                    "totalAdsWatched" to (profile.totalAdsWatched + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            incrementMissionMetric(uid, "ads_watched", 1L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun unlockLevelWithCoins(profile: UserProfile, targetLevelId: String, costCoins: Long): Result<Unit> {
        val uid = profile.userId
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            if (profile.coins < costCoins) {
                return Result.failure(IllegalStateException("Not enough coins ($costCoins required)."))
            }
            val newUnlocked = (profile.unlockedLevelIds + targetLevelId).distinct().take(30)
            userRef.update(
                mapOf(
                    "coins" to (profile.coins - costCoins),
                    "unlockedLevelIds" to newUnlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                uid = uid,
                title = "Unlocked Stage $targetLevelId",
                category = "level_unlock",
                amount = -costCoins,
                adVerified = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimWatchAdBonus(profile: UserProfile, bonusCoins: Long): Result<Long> {
        val uid = profile.userId
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            val safeBonus = bonusCoins.coerceIn(1L, 1000L)
            userRef.update(
                mapOf(
                    "coins" to (profile.coins + safeBonus),
                    "totalCoinsEarned" to (profile.totalCoinsEarned + safeBonus),
                    "totalAdsWatched" to (profile.totalAdsWatched + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                uid = uid,
                title = "Verified Rewarded Ad Bonus",
                category = "ad_watch",
                amount = safeBonus,
                adVerified = true
            )
            incrementMissionMetric(uid, "ads_watched", 1L)
            Result.success(safeBonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginReward(profile: UserProfile, baseCoins: Long): Result<Pair<Long, Long>> {
        val uid = profile.userId
        val today = currentDayKey()
        if (profile.lastDailyClaimDay == today) {
            return Result.failure(IllegalStateException("Today's daily chest is already claimed."))
        }
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            val nextStreak = ((profile.dailyStreak % 7L) + 1L)
            val reward = (baseCoins + (nextStreak - 1L) * 25L).coerceIn(10L, 1000L)
            userRef.update(
                mapOf(
                    "coins" to (profile.coins + reward),
                    "totalCoinsEarned" to (profile.totalCoinsEarned + reward),
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                uid = uid,
                title = "Daily Chest Day $nextStreak",
                category = "daily_login",
                amount = reward,
                adVerified = false
            )
            Result.success(nextStreak to reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimMissionReward(
        profile: UserProfile,
        mission: MissionCatalog,
        progressDocId: String
    ): Result<Long> {
        val uid = profile.userId
        val userRef = db.collection("users").document(uid)
        val progRef = userRef.collection("missions").document(progressDocId)
        return try {
            check(requireUserId() == uid)
            val snap = progRef.get().await()
            val curProgress = snap.getLong("progress") ?: 0L
            val alreadyClaimed = snap.getBoolean("claimed") ?: false
            if (alreadyClaimed) return Result.failure(IllegalStateException("Mission reward already claimed."))
            if (curProgress < mission.target) return Result.failure(IllegalStateException("Mission goal not reached yet."))

            val reward = mission.rewardCoins.coerceIn(1L, 1500L)
            progRef.update(
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.update(
                mapOf(
                    "coins" to (profile.coins + reward),
                    "totalCoinsEarned" to (profile.totalCoinsEarned + reward),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                uid = uid,
                title = "Mission: ${mission.title}",
                category = "mission",
                amount = reward,
                adVerified = false
            )
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, progRef.path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(profile: UserProfile, rawCode: String, bonusCoins: Long): Result<String> {
        val uid = profile.userId
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 16 || !code.all { it.isLetterOrDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code."))
        }
        if (profile.referredByCode.isNotBlank()) {
            return Result.failure(IllegalStateException("You have already applied a referral code."))
        }
        if (code == profile.referralCode) {
            return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
        }

        val codeRef = db.collection("referralCodes").document(code)
        val refRecordRef = db.collection("referrals").document(uid)
        return try {
            check(requireUserId() == uid)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val referrerUid = codeSnap.getString("ownerUid") ?: ""
            val ownerName = codeSnap.getString("ownerName") ?: "Explorer"
            if (referrerUid.isBlank() || referrerUid == uid) {
                return Result.failure(IllegalArgumentException("Invalid referral owner."))
            }

            refRecordRef.set(
                mapOf(
                    "referredUid" to uid,
                    "referredName" to profile.displayName.take(48),
                    "referrerUid" to referrerUid,
                    "referrerCode" to code,
                    "status" to "pending",
                    "rewardCoins" to bonusCoins.coerceIn(10L, 500L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "referredByCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success("Linked to $ownerName! Complete 1 adventure level to qualify the referral.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, refRecordRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimQualifiedReferral(profile: UserProfile, referral: ReferralRecord): Result<Long> {
        val uid = profile.userId
        val refDoc = db.collection("referrals").document(referral.id)
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            if (referral.status != "qualified") {
                return Result.failure(IllegalStateException("Referral is not qualified yet."))
            }
            val reward = referral.rewardCoins.coerceIn(10L, 500L)
            refDoc.update(
                mapOf(
                    "status" to "rewarded",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userRef.update(
                mapOf(
                    "coins" to (profile.coins + reward),
                    "totalCoinsEarned" to (profile.totalCoinsEarned + reward),
                    "referralCount" to (profile.referralCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                uid = uid,
                title = "Referral Bonus (${referral.referredName})",
                category = "referral",
                amount = reward,
                adVerified = false
            )
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        uid: String,
        displayName: String,
        avatarId: String,
        soundEnabled: Boolean,
        musicEnabled: Boolean
    ): Result<Unit> {
        val userRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid)
            val safeName = displayName.trim().take(48).ifBlank { "Explorer" }
            userRef.update(
                mapOf(
                    "displayName" to safeName,
                    "avatarId" to avatarId.take(36),
                    "soundEnabled" to soundEnabled,
                    "musicEnabled" to musicEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    private suspend fun incrementMissionMetric(uid: String, metric: String, delta: Long) {
        if (delta <= 0L) return
        val catalog = try {
            val snap = db.collection("missions").get().await()
            val remote = snap.toObjects(MissionCatalog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (remote.isEmpty()) LevelCatalog.defaultMissions else remote
        } catch (_: Exception) {
            LevelCatalog.defaultMissions
        }

        val matching = catalog.filter { it.active && it.metric == metric }
        for (mission in matching) {
            val periodKey = when (mission.type) {
                "daily" -> currentDayKey()
                "weekly" -> currentWeekKey()
                else -> "all"
            }
            val docId = "${mission.id}_$periodKey".replace("-", "_")
            val docRef = db.collection("users").document(uid).collection("missions").document(docId)
            try {
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "missionId" to mission.id,
                            "progress" to delta.coerceAtMost(mission.target),
                            "claimed" to false,
                            "periodKey" to periodKey,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val cur = snap.getLong("progress") ?: 0L
                    val next = (cur + delta).coerceAtMost(mission.target)
                    docRef.update(
                        mapOf(
                            "progress" to next,
                            "periodKey" to periodKey,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }
        }
    }

    private suspend fun recordTransaction(
        uid: String,
        title: String,
        category: String,
        amount: Long,
        adVerified: Boolean
    ) {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val txRef = db.collection("users").document(uid).collection("transactions").document(txId)
        try {
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(78),
                    "category" to category,
                    "currency" to "COINS",
                    "amount" to amount,
                    "status" to "verified",
                    "adVerified" to adVerified,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, txRef.path)
        }
    }

    // --- ADMIN CAPABILITIES (Protected by isAdmin() in firestore.rules) ---

    suspend fun checkIsAdmin(uid: String, email: String?): Boolean {
        if (email.equals("fa5703563@gmail.com", ignoreCase = true)) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun adminFetchDashboardSnapshot(): Result<AdminSnapshot> {
        return try {
            requireUserId()
            val users = db.collection("users").limit(50).get().await()
                .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val completions = db.collection("levelCompletions").limit(100).get().await()
                .toObjects(LevelCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val referrals = db.collection("referrals").limit(50).get().await()
                .toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val worlds = db.collection("worlds").get().await()
                .toObjects(WorldConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val missions = db.collection("missions").get().await()
                .toObjects(MissionCatalog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val settings = db.collection("config").document("gameSettings").get().await()
                .toObject(GameSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: GameSettings()

            Result.success(
                AdminSnapshot(
                    users = users,
                    completions = completions.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    referrals = referrals,
                    worlds = worlds.sortedBy { it.worldNumber },
                    missions = missions,
                    settings = settings
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "admin_dashboard")
            Result.failure(e)
        }
    }

    suspend fun adminSaveGameSettings(settings: GameSettings): Result<Unit> {
        val docRef = db.collection("config").document("gameSettings")
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "rewardedAdUnitId" to settings.rewardedAdUnitId.trim().ifBlank { "ca-app-pub-3940256099942544/5224354917" },
                    "adsEnabled" to settings.adsEnabled,
                    "adGateAfterLevel" to settings.adGateAfterLevel.coerceIn(1L, 5L),
                    "fallbackUnlockCostCoins" to settings.fallbackUnlockCostCoins.coerceIn(0L, 5000L),
                    "watchAdBonusCoins" to settings.watchAdBonusCoins.coerceIn(0L, 1000L),
                    "dailyBaseCoins" to settings.dailyBaseCoins.coerceIn(0L, 1000L),
                    "referralBonusCoins" to settings.referralBonusCoins.coerceIn(0L, 1000L),
                    "surveyPartnerEnabled" to settings.surveyPartnerEnabled,
                    "surveyPartnerName" to settings.surveyPartnerName.take(58),
                    "doubleMultiplierEnabled" to settings.doubleMultiplierEnabled,
                    "tripleMultiplierEnabled" to settings.tripleMultiplierEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveWorldConfig(world: WorldConfig): Result<Unit> {
        val docId = world.id.ifBlank { "world_${world.worldNumber}" }
        val docRef = db.collection("worlds").document(docId)
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "worldNumber" to world.worldNumber.coerceIn(1L, 5L),
                    "name" to world.name.take(48),
                    "subtitle" to world.subtitle.take(96),
                    "baseRewardCoins" to world.baseRewardCoins.coerceIn(10L, 1000L),
                    "adGateAfterLevel" to world.adGateAfterLevel.coerceIn(1L, 5L),
                    "enabled" to world.enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateMission(
        title: String,
        description: String,
        type: String,
        metric: String,
        target: Long,
        rewardCoins: Long
    ): Result<Unit> {
        val id = "m_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docRef = db.collection("missions").document(id)
        return try {
            requireUserId()
            docRef.set(
                mapOf(
                    "title" to title.trim().take(58),
                    "description" to description.trim().take(156),
                    "type" to type,
                    "metric" to metric,
                    "target" to target.coerceIn(1L, 100000L),
                    "rewardCoins" to rewardCoins.coerceIn(1L, 1500L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserStatusAndBonus(
        targetUser: UserProfile,
        newStatus: String,
        coinBonusDelta: Long,
        promoPointsDelta: Long
    ): Result<Unit> {
        val docRef = db.collection("users").document(targetUser.userId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "accountStatus" to newStatus,
                    "coins" to (targetUser.coins + coinBonusDelta).coerceAtLeast(0L),
                    "promoPoints" to (targetUser.promoPoints + promoPointsDelta).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (coinBonusDelta != 0L) {
                recordTransaction(
                    uid = targetUser.userId,
                    title = "Admin Coin Adjustment",
                    category = "admin_adjustment",
                    amount = coinBonusDelta,
                    adVerified = false
                )
            }
            if (promoPointsDelta != 0L) {
                val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                db.collection("users").document(targetUser.userId)
                    .collection("transactions").document(txId)
                    .set(
                        mapOf(
                            "userId" to targetUser.userId,
                            "title" to "Admin Promotional Reward",
                            "category" to "admin_adjustment",
                            "currency" to "PROMO",
                            "amount" to promoPointsDelta,
                            "status" to "verified",
                            "adVerified" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}

data class AdminSnapshot(
    val users: List<UserProfile> = emptyList(),
    val completions: List<LevelCompletion> = emptyList(),
    val referrals: List<ReferralRecord> = emptyList(),
    val worlds: List<WorldConfig> = emptyList(),
    val missions: List<MissionCatalog> = emptyList(),
    val settings: GameSettings = GameSettings()
)
