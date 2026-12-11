package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LevelCatalog
import com.example.model.UserProfile
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoinBadge
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.SapphireGlow
import com.example.ui.theme.SectionHeader
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard

@Composable
fun DashboardScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    todayKey: String,
    onPlayNextLevel: (String) -> Unit,
    onOpenWorlds: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClaimDailyChest: () -> Unit
) {
    val nextLevelId = profile.unlockedLevelIds.lastOrNull() ?: "1_1"
    val nextLevel = LevelCatalog.getLevel(nextLevelId)
    val completedCount = profile.completedLevelIds.size
    val totalLevels = LevelCatalog.allLevels.size
    val progress = (completedCount.toFloat() / totalLevels).coerceIn(0f, 1f)
    val dailyClaimedToday = profile.lastDailyClaimDay == todayKey

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Explorer Profile Bar
        item {
            TreasureCard(borderColor = GoldRich.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_explorer_avatar),
                        contentDescription = "Explorer avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(2.dp, GoldBright, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${profile.totalStars} Stars",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = EmeraldGlow,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${profile.dailyStreak}d Streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGlow
                            )
                        }
                    }
                    CoinBadge(amount = profile.coins)
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Hero 3D Adventure Play Banner
        item {
            TreasureCard(
                borderColor = GoldBright,
                onClick = { onPlayNextLevel(nextLevel.id) },
                testTag = "hero_play_card"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_island),
                        contentDescription = "Treasure Island 3D World",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DeepNavy.copy(alpha = 0.25f),
                                        DeepNavy.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(DeepNavy.copy(alpha = 0.78f))
                                    .border(1.dp, EmeraldGlow, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "WORLD ${nextLevel.world.worldNumber} • STAGE ${nextLevel.levelNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGlow
                                )
                            }
                            Text(
                                text = "$completedCount / $totalLevels Cleared",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }

                        Column {
                            Text(
                                text = "${nextLevel.world.title}: ${nextLevel.name}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = EmeraldGlow,
                                trackColor = CardSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            BeveledGameButton(
                                text = "PLAY 3D LEVEL",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onPlayNextLevel(nextLevel.id) },
                                glowPulse = true,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "dashboard_play_button"
                            )
                        }
                    }
                }
            }
        }

        // Daily Treasure Chest Strip
        item {
            TreasureCard(
                borderColor = if (!dailyClaimedToday) EmeraldGlow else GoldBorderGlow,
                onClick = { if (!dailyClaimedToday) onClaimDailyChest() else onOpenRewards() },
                testTag = "daily_chest_card"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    if (!dailyClaimedToday) listOf(GoldBright, GoldRich)
                                    else listOf(CardSurfaceElevated, CardSurface)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Daily Treasure Chest",
                            tint = if (!dailyClaimedToday) DeepNavy else TextSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!dailyClaimedToday) "Daily Treasure Chest Ready!" else "Daily Streak: Day ${profile.dailyStreak}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (!dailyClaimedToday) GoldBright else TextPrimary
                        )
                        Text(
                            text = if (!dailyClaimedToday) "Tap to open today's streak chest for bonus coins"
                            else "Come back tomorrow to grow your streak bonus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Quick Hub Grid
        item {
            SectionHeader(
                title = "Adventure Hub",
                subtitle = "Worlds, missions, wallet, and invites"
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubTile(
                        title = "Adventure Worlds",
                        subtitle = "5 Worlds • 25 Levels",
                        icon = Icons.Rounded.Explore,
                        accent = EmeraldGlow,
                        onClick = onOpenWorlds,
                        modifier = Modifier.weight(1f),
                        testTag = "hub_worlds_tile"
                    )
                    HubTile(
                        title = "Daily Missions",
                        subtitle = "Tasks & Streak",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = GoldBright,
                        onClick = onOpenRewards,
                        modifier = Modifier.weight(1f),
                        testTag = "hub_missions_tile"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubTile(
                        title = "Coin Wallet",
                        subtitle = "${profile.coins} Coins",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = SapphireGlow,
                        onClick = onOpenWallet,
                        modifier = Modifier.weight(1f),
                        testTag = "hub_wallet_tile"
                    )
                    HubTile(
                        title = "Invite Friends",
                        subtitle = "Code: ${profile.referralCode}",
                        icon = Icons.Rounded.PersonAdd,
                        accent = AmethystGlow,
                        onClick = onOpenInvite,
                        modifier = Modifier.weight(1f),
                        testTag = "hub_invite_tile"
                    )
                }
            }
        }

        // Admin Panel Entry (visible when authorized admin)
        if (isAdmin) {
            item {
                TreasureCard(
                    borderColor = AmethystGlow.copy(alpha = 0.75f),
                    onClick = onOpenAdmin,
                    testTag = "hub_admin_tile"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Admin Panel",
                            tint = AmethystGlow,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Owner Admin Console",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Manage worlds, missions, ad placements, users & analytics",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    TreasureCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.45f),
        onClick = onClick,
        testTag = testTag
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
