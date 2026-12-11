package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ads.AdLoadState
import com.example.model.GameSettings
import com.example.model.MissionCatalog
import com.example.model.MissionProgress
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CoinBadge
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireGlow
import com.example.ui.theme.SectionHeader
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard

@Composable
fun RewardsCenterScreen(
    profile: UserProfile,
    settings: GameSettings,
    missions: List<MissionCatalog>,
    missionProgress: List<MissionProgress>,
    recentTransactions: List<WalletTransaction>,
    adState: AdLoadState,
    todayKey: String,
    weekKey: String,
    onClaimDailyChest: () -> Unit,
    onWatchBonusAd: (Activity?) -> Unit,
    onClaimMission: (MissionCatalog, String) -> Unit,
    onOpenInvite: () -> Unit,
    onOpenWallet: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedMissionFilter by remember { mutableStateOf("daily") }

    val dailyClaimedToday = profile.lastDailyClaimDay == todayKey
    val currentStreakDay = ((profile.dailyStreak % 7L) + (if (dailyClaimedToday) 0L else 1L)).coerceIn(1L, 7L)
    val chestScale by animateFloatAsState(
        targetValue = if (dailyClaimedToday) 1f else 1.06f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "chest_scale"
    )

    val filteredMissions = remember(missions, selectedMissionFilter) {
        missions.filter { it.active && it.type == selectedMissionFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Rewards Center",
                subtitle = "Daily chests, missions, verified ads & reward history",
                trailing = { CoinBadge(amount = profile.coins) }
            )
        }

        // 7-Day Streak Treasure Chests
        item {
            TreasureCard(borderColor = if (!dailyClaimedToday) EmeraldGlow else GoldBorderGlow) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "7-Day Treasure Streak",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Streak: ${profile.dailyStreak}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldGlow
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..7).toList()) { day ->
                            val reward = settings.dailyBaseCoins + (day - 1) * 25L
                            val claimed = day <= profile.dailyStreak.toInt() && (day < currentStreakDay.toInt() || dailyClaimedToday)
                            val isToday = day == currentStreakDay.toInt() && !dailyClaimedToday
                            Box(
                                modifier = Modifier
                                    .width(74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isToday -> GoldRich.copy(alpha = 0.24f)
                                            claimed -> EmeraldGlow.copy(alpha = 0.16f)
                                            else -> CardSurface
                                        }
                                    )
                                    .border(
                                        1.2.dp,
                                        when {
                                            isToday -> GoldBright
                                            claimed -> EmeraldGlow
                                            else -> TextMuted.copy(alpha = 0.25f)
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Day $day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday) GoldBright else TextSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Icon(
                                        imageVector = if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                        contentDescription = "Day $day Chest",
                                        tint = if (claimed) EmeraldGlow else if (isToday) GoldBright else TextMuted,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .scale(if (isToday) chestScale else 1f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "+$reward",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    BeveledGameButton(
                        text = if (dailyClaimedToday) "TODAY'S CHEST CLAIMED" else "OPEN DAILY TREASURE CHEST",
                        icon = Icons.Rounded.CardGiftcard,
                        enabled = !dailyClaimedToday,
                        isGold = true,
                        glowPulse = !dailyClaimedToday,
                        onClick = onClaimDailyChest,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "claim_daily_chest_btn"
                    )
                }
            }
        }

        // Watch Rewarded Ads Section
        item {
            val adReady = adState is AdLoadState.Ready
            TreasureCard(borderColor = SapphireGlow.copy(alpha = 0.65f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Watch Rewarded Ad",
                            tint = SapphireGlow,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Watch Rewarded Ads",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Earn +${settings.watchAdBonusCoins} non-transferable in-game coins upon verified ad completion.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val statusText = when (adState) {
                        is AdLoadState.Ready -> "Rewarded Ad ready (Google Mobile Ads SDK)"
                        is AdLoadState.Loading -> "Loading rewarded ad from ad network..."
                        is AdLoadState.Showing -> "Ad playing..."
                        is AdLoadState.Unavailable -> adState.reason
                        AdLoadState.Idle -> "Tap to request rewarded ad"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (adReady) EmeraldGlow else TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    BeveledGameButton(
                        text = if (adReady) "WATCH AD (+${settings.watchAdBonusCoins} COINS)" else "CHECK AD AVAILABILITY",
                        icon = Icons.Rounded.PlayCircle,
                        enabled = settings.adsEnabled,
                        isGold = false,
                        onClick = { onWatchBonusAd(activity) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "watch_bonus_ad_btn"
                    )
                }
            }
        }

        // Daily Tasks, Weekly Challenges & Achievements
        item {
            SectionHeader(
                title = "Missions & Challenges",
                subtitle = "Progress syncs automatically as you explore 3D worlds"
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("daily" to "Daily", "weekly" to "Weekly", "achievement" to "Achievements").forEach { (key, label) ->
                    FilterChip(
                        selected = selectedMissionFilter == key,
                        onClick = { selectedMissionFilter = key },
                        label = { Text(label) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldRich.copy(alpha = 0.22f),
                            selectedLabelColor = GoldBright,
                            selectedLeadingIconColor = GoldBright
                        ),
                        modifier = Modifier.testTag("mission_tab_$key")
                    )
                }
            }
        }

        items(filteredMissions, key = { it.id }) { mission ->
            val periodKey = when (mission.type) {
                "daily" -> todayKey
                "weekly" -> weekKey
                else -> "all"
            }
            val expectedDocId = "${mission.id}_$periodKey".replace("-", "_")
            val prog = missionProgress.firstOrNull { it.missionId == mission.id && it.periodKey == periodKey }
            val currentVal = prog?.progress ?: 0L
            val claimed = prog?.claimed ?: false
            val completed = currentVal >= mission.target
            val frac = (currentVal.toFloat() / mission.target.coerceAtLeast(1L)).coerceIn(0f, 1f)

            TreasureCard(borderColor = if (completed && !claimed) EmeraldGlow else GoldBorderGlow) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = mission.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "+${mission.rewardCoins}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (completed) EmeraldGlow else GoldBright,
                        trackColor = CardSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$currentVal / ${mission.target}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        if (claimed) {
                            Text(
                                text = "CLAIMED",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldGlow
                            )
                        } else if (completed) {
                            BeveledGameButton(
                                text = "CLAIM +${mission.rewardCoins}",
                                isGold = true,
                                onClick = { onClaimMission(mission, prog?.id ?: expectedDocId) },
                                testTag = "claim_mission_${mission.id}"
                            )
                        } else {
                            Text(
                                text = "In Progress",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Survey Center (Strictly Compliant Partner Status)
        item {
            TreasureCard(borderColor = AmethystGlow.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Poll,
                            contentDescription = "Survey Center",
                            tint = AmethystGlow,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Survey Center",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (settings.surveyPartnerEnabled) {
                            "Partner Connected: ${settings.surveyPartnerName}. Promotional rewards are tracked separately from game coins."
                        } else {
                            "No external survey partner is currently active in server settings. Admins can configure an authorized survey partner in the Admin Console."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Invite Friends Shortcut & Reward History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TreasureCard(
                    modifier = Modifier.weight(1f),
                    borderColor = EmeraldGlow.copy(alpha = 0.55f),
                    onClick = onOpenInvite,
                    testTag = "rewards_invite_btn"
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Invite Friends", tint = EmeraldGlow)
                        Spacer(Modifier.height(6.dp))
                        Text("Invite Friends", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("+${settings.referralBonusCoins} Coins per qualified friend", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                TreasureCard(
                    modifier = Modifier.weight(1f),
                    borderColor = GoldBright.copy(alpha = 0.55f),
                    onClick = onOpenWallet,
                    testTag = "rewards_history_btn"
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = "Reward History", tint = GoldBright)
                        Spacer(Modifier.height(6.dp))
                        Text("Reward History", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${recentTransactions.size} verified records", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
