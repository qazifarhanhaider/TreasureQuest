package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ads.AdLoadState
import com.example.model.GameSettings
import com.example.model.LevelCatalog
import com.example.model.LevelCompletion
import com.example.model.LevelSpec
import com.example.model.UserProfile
import com.example.model.WorldConfig
import com.example.model.WorldTheme
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CoinBadge
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SectionHeader
import com.example.ui.theme.StarRow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard
import com.example.ui.theme.WorldDesertColor
import com.example.ui.theme.WorldGreenColor
import com.example.ui.theme.WorldJungleColor
import com.example.ui.theme.WorldSnowColor
import com.example.ui.theme.WorldSpaceColor

@Composable
fun WorldsScreen(
    profile: UserProfile,
    settings: GameSettings,
    worldsConfig: List<WorldConfig>,
    completions: List<LevelCompletion>,
    adState: AdLoadState,
    onPlayLevel: (LevelSpec) -> Unit,
    onUnlockWithAd: (String, Activity?) -> Unit,
    onUnlockWithCoins: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedWorldNumber by remember { mutableIntStateOf(1) }
    var unlockPromptLevel by remember { mutableStateOf<LevelSpec?>(null) }

    val selectedWorld = WorldTheme.byNumber(selectedWorldNumber)
    val worldCfg = worldsConfig.firstOrNull { it.worldNumber.toInt() == selectedWorldNumber }
    val worldEnabled = worldCfg?.enabled ?: true
    val adGateAfter = (worldCfg?.adGateAfterLevel ?: settings.adGateAfterLevel).toInt()
    val levels = remember(selectedWorldNumber) { LevelCatalog.getLevelsForWorld(selectedWorldNumber) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Adventure Worlds",
                subtitle = "Complete 3 stages, then unlock more via Rewarded Ad or Coins",
                trailing = { CoinBadge(amount = profile.coins) }
            )
        }

        // World Selector Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorldTheme.entries) { world ->
                    val accent = worldAccent(world)
                    val selected = world.worldNumber == selectedWorldNumber
                    FilterChip(
                        selected = selected,
                        onClick = { selectedWorldNumber = world.worldNumber },
                        label = { Text("W${world.worldNumber}: ${world.title}") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent
                        ),
                        modifier = Modifier.testTag("world_chip_${world.worldNumber}")
                    )
                }
            }
        }

        // World Overview Card
        item {
            val accent = worldAccent(selectedWorld)
            TreasureCard(borderColor = accent.copy(alpha = 0.7f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "WORLD ${selectedWorld.worldNumber}: ${selectedWorld.title.uppercase()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = selectedWorld.subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = selectedWorld.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!worldEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "This world is currently paused by the administrator.",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldBright
                        )
                    }
                }
            }
        }

        // Level Cards
        items(levels, key = { it.id }) { level ->
            val isUnlocked = profile.unlockedLevelIds.contains(level.id)
            val isCompleted = profile.completedLevelIds.contains(level.id)
            val prevLevelId = if (level.levelNumber > 1) "${level.world.worldNumber}_${level.levelNumber - 1}"
            else if (level.world.worldNumber > 1) "${level.world.worldNumber - 1}_5"
            else null
            val prevCompleted = prevLevelId == null || profile.completedLevelIds.contains(prevLevelId)
            val isAdGatedUnlock = !isUnlocked && prevCompleted && level.levelNumber > adGateAfter
            val bestStars = completions
                .filter { it.worldId.toInt() == level.world.worldNumber && it.levelNumber.toInt() == level.levelNumber }
                .maxOfOrNull { it.stars.toInt() } ?: 0

            val accent = worldAccent(level.world)
            TreasureCard(
                borderColor = when {
                    isUnlocked -> accent.copy(alpha = 0.65f)
                    isAdGatedUnlock -> GoldBright.copy(alpha = 0.85f)
                    else -> TextMuted.copy(alpha = 0.25f)
                },
                onClick = {
                    if (!worldEnabled) return@TreasureCard
                    if (isUnlocked) onPlayLevel(level)
                    else if (isAdGatedUnlock) unlockPromptLevel = level
                },
                testTag = "level_card_${level.id}"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCompleted -> EmeraldGlow.copy(alpha = 0.22f)
                                    isUnlocked -> accent.copy(alpha = 0.2f)
                                    isAdGatedUnlock -> GoldRich.copy(alpha = 0.22f)
                                    else -> CardSurface
                                }
                            )
                            .border(
                                1.5.dp,
                                when {
                                    isCompleted -> EmeraldGlow
                                    isUnlocked -> accent
                                    isAdGatedUnlock -> GoldBright
                                    else -> TextMuted.copy(alpha = 0.35f)
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${level.levelNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isUnlocked || isAdGatedUnlock) TextPrimary else TextMuted
                        )
                    }

                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = level.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isUnlocked || isAdGatedUnlock) TextPrimary else TextMuted
                            )
                            if (isCompleted) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StarRow(stars = bestStars, starSize = 15.dp)
                            Text(
                                text = "+${level.baseRewardCoins} Base Coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                    }

                    when {
                        isUnlocked && worldEnabled -> {
                            BeveledGameButton(
                                text = if (isCompleted) "REPLAY" else "PLAY",
                                icon = Icons.Rounded.PlayArrow,
                                isGold = !isCompleted,
                                onClick = { onPlayLevel(level) },
                                testTag = "play_level_${level.id}"
                            )
                        }
                        isAdGatedUnlock && worldEnabled -> {
                            BeveledGameButton(
                                text = "UNLOCK",
                                icon = Icons.Rounded.PlayCircle,
                                isGold = true,
                                onClick = { unlockPromptLevel = level },
                                testTag = "unlock_level_${level.id}"
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = TextMuted,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Ad-Gate Unlock Dialog (Rewarded Ad + Non-Blocking Coin Alternative!)
    unlockPromptLevel?.let { target ->
        val adReady = adState is AdLoadState.Ready
        AlertDialog(
            onDismissRequest = { unlockPromptLevel = null },
            containerColor = CardSurface,
            title = {
                Text(
                    text = "Unlock ${target.world.title} - Stage ${target.levelNumber}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "You cleared the first $adGateAfter stages! Watch a short Rewarded Ad to unlock Stage ${target.levelNumber} immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (!adReady || !settings.adsEnabled) {
                        Text(
                            text = "If a rewarded ad is unavailable right now, you can unlock this stage directly using ${settings.fallbackUnlockCostCoins} in-game coins instead — never blocked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldGlow
                        )
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (settings.adsEnabled) {
                        BeveledGameButton(
                            text = if (adReady) "WATCH REWARDED AD TO UNLOCK" else "TRY REWARDED AD",
                            icon = Icons.Rounded.PlayCircle,
                            isGold = true,
                            onClick = {
                                val id = target.id
                                unlockPromptLevel = null
                                onUnlockWithAd(id, activity)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "confirm_ad_unlock_btn"
                        )
                    }
                    BeveledGameButton(
                        text = "USE ${settings.fallbackUnlockCostCoins} IN-GAME COINS",
                        icon = Icons.Rounded.MonetizationOn,
                        isGold = false,
                        enabled = profile.coins >= settings.fallbackUnlockCostCoins,
                        onClick = {
                            val id = target.id
                            unlockPromptLevel = null
                            onUnlockWithCoins(id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "fallback_coin_unlock_btn"
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { unlockPromptLevel = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

fun worldAccent(world: WorldTheme): Color = when (world) {
    WorldTheme.GREEN_ISLAND -> WorldGreenColor
    WorldTheme.DESERT_ADVENTURE -> WorldDesertColor
    WorldTheme.SNOW_MOUNTAINS -> WorldSnowColor
    WorldTheme.JUNGLE_ADVENTURE -> WorldJungleColor
    WorldTheme.SPACE_ADVENTURE -> WorldSpaceColor
}
