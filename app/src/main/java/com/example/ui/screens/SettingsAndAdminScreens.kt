package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.model.GameSettings
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorldConfig
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.RubyAlert
import com.example.ui.theme.SectionHeader
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard
import com.example.viewmodel.AdminViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    onSavePreferences: (displayName: String, avatarId: String, sound: Boolean, music: Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var avatarId by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }
    var sound by remember(profile.soundEnabled) { mutableStateOf(profile.soundEnabled) }
    var music by remember(profile.musicEnabled) { mutableStateOf(profile.musicEnabled) }

    val avatars = listOf("explorer_1" to "Sapphire", "explorer_2" to "Golden", "explorer_3" to "Emerald")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings & Profile",
                subtitle = "Customize explorer audio, avatar & account"
            )
        }

        item {
            TreasureCard(borderColor = GoldRich.copy(alpha = 0.65f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_explorer_avatar),
                            contentDescription = "Explorer Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .border(2.dp, GoldBright, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(profile.email.ifBlank { "Google Account" }, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("Account Status: ${profile.accountStatus.uppercase()}", style = MaterialTheme.typography.labelLarge, color = EmeraldGlow)
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(45) },
                        label = { Text("Explorer Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        avatars.forEach { (id, label) ->
                            FilterChip(
                                selected = avatarId == id,
                                onClick = { avatarId = id },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = GoldBright)
                            Spacer(Modifier.width(8.dp))
                            Text("Sound Effects", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Switch(
                            checked = sound,
                            onCheckedChange = { sound = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldGlow)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = EmeraldGlow)
                            Spacer(Modifier.width(8.dp))
                            Text("Background Music", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Switch(
                            checked = music,
                            onCheckedChange = { music = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldGlow)
                        )
                    }

                    BeveledGameButton(
                        text = "SAVE SETTINGS",
                        icon = Icons.Rounded.Save,
                        isGold = true,
                        onClick = { onSavePreferences(name, avatarId, sound, music) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_settings_btn"
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                TreasureCard(
                    borderColor = AmethystGlow,
                    onClick = onOpenAdmin,
                    testTag = "settings_admin_btn"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = AmethystGlow, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Open Admin Console", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Server config, worlds, missions, users & analytics", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        item {
            BeveledGameButton(
                text = "SIGN OUT",
                icon = Icons.AutoMirrored.Rounded.Logout,
                isGold = false,
                onClick = { signOutUser(credentialManager, scope, onSignOutComplete) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "sign_out_btn"
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun AdminScreen(
    adminViewModel: AdminViewModel
) {
    val state by adminViewModel.snapshotState.collectAsStateWithLifecycle()
    val message by adminViewModel.adminMessage.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) } // 0=Analytics, 1=Config&Ads, 2=Worlds&Missions, 3=Users

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Admin Console",
                subtitle = "Server-controlled rewards, ads, missions & analytics",
                trailing = {
                    IconButton(onClick = { adminViewModel.refresh() }, modifier = Modifier.testTag("admin_refresh_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Admin Data", tint = GoldBright)
                    }
                }
            )
        }

        if (message != null) {
            item {
                TreasureCard(borderColor = EmeraldGlow, onClick = { adminViewModel.clearMessage() }) {
                    Text(message ?: "", color = EmeraldGlow, modifier = Modifier.padding(12.dp))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Analytics", "Ads & Rates", "Worlds & Missions", "Users").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmethystGlow.copy(alpha = 0.24f),
                            selectedLabelColor = AmethystGlow
                        )
                    )
                }
            }
        }

        when (val s = state) {
            UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AmethystGlow)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    TreasureCard(borderColor = RubyAlert) {
                        Text(s.message, color = RubyAlert, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            is UiState.Success -> {
                val snap = s.data
                when (tab) {
                    0 -> {
                        val totalAdViews = snap.users.sumOf { it.totalAdsWatched }
                        val totalCoinsCirculating = snap.users.sumOf { it.coins }
                        val adVerifiedCompletions = snap.completions.count { it.adVerified }
                        item {
                            TreasureCard(borderColor = GoldBright) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Live Platform Analytics", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                                    Text("Registered Players: ${snap.users.size}", color = TextPrimary)
                                    Text("Total Level Completions: ${snap.completions.size}", color = TextPrimary)
                                    Text("Verified Rewarded Ad Views: $totalAdViews (Multipliers: $adVerifiedCompletions)", color = EmeraldGlow)
                                    Text("Active Referrals Tracked: ${snap.referrals.size}", color = TextPrimary)
                                    Text("Total In-Game Coins Held: %,d".format(totalCoinsCirculating), color = GoldBright)
                                }
                            }
                        }
                        item { Text("Recent Level Completions", style = MaterialTheme.typography.titleMedium, color = GoldBright) }
                        items(snap.completions.take(15), key = { it.id }) { comp ->
                            TreasureCard(borderColor = GoldBorderGlow) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("W${comp.worldId}-${comp.levelNumber} • ${comp.stars}★ (${comp.multiplierApplied}x)", color = TextPrimary)
                                    Text("+${comp.coinsEarned} Coins", color = EmeraldGlow)
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            AdminConfigEditor(
                                initial = snap.settings,
                                onSave = { adminViewModel.saveSettings(it) }
                            )
                        }
                    }
                    2 -> {
                        item {
                            AdminMissionCreator(
                                onCreate = { title, desc, type, metric, target, reward ->
                                    adminViewModel.createMission(title, desc, type, metric, target, reward)
                                }
                            )
                        }
                        item { Text("World Configurations", style = MaterialTheme.typography.titleMedium, color = GoldBright) }
                        val worlds = snap.worlds.ifEmpty {
                            (1L..5L).map { n ->
                                WorldConfig(id = "world_$n", worldNumber = n, name = "World $n", subtitle = "Configured", baseRewardCoins = 80L + n * 25L, adGateAfterLevel = 3L, enabled = true)
                            }
                        }
                        items(worlds, key = { it.id }) { world ->
                            TreasureCard(borderColor = GoldBorderGlow) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("World ${world.worldNumber}: ${world.name}", color = TextPrimary)
                                        Text("Base: ${world.baseRewardCoins} Coins • Ad Gate: >Lvl ${world.adGateAfterLevel}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    Switch(
                                        checked = world.enabled,
                                        onCheckedChange = { enabled ->
                                            adminViewModel.saveWorld(world.copy(enabled = enabled))
                                        }
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        items(snap.users, key = { it.userId }) { u ->
                            TreasureCard(borderColor = if (u.accountStatus == "active") GoldBorderGlow else RubyAlert) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(u.accountStatus.uppercase(), color = if (u.accountStatus == "active") EmeraldGlow else RubyAlert)
                                    }
                                    Text("${u.email} • Coins: ${u.coins} • Promo: ${u.promoPoints} pts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        BeveledGameButton(
                                            text = "+100 COINS",
                                            isGold = true,
                                            onClick = { adminViewModel.updateUserAccount(u, u.accountStatus, 100L, 0L) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        BeveledGameButton(
                                            text = if (u.accountStatus == "active") "SUSPEND" else "ACTIVATE",
                                            isGold = false,
                                            onClick = {
                                                val next = if (u.accountStatus == "active") "suspended" else "active"
                                                adminViewModel.updateUserAccount(u, next, 0L, 0L)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminConfigEditor(
    initial: GameSettings,
    onSave: (GameSettings) -> Unit
) {
    var adUnit by remember(initial) { mutableStateOf(initial.rewardedAdUnitId) }
    var adsEnabled by remember(initial) { mutableStateOf(initial.adsEnabled) }
    var fallbackCost by remember(initial) { mutableStateOf(initial.fallbackUnlockCostCoins.toString()) }
    var watchBonus by remember(initial) { mutableStateOf(initial.watchAdBonusCoins.toString()) }
    var dailyBase by remember(initial) { mutableStateOf(initial.dailyBaseCoins.toString()) }
    var referralBonus by remember(initial) { mutableStateOf(initial.referralBonusCoins.toString()) }
    var surveyEnabled by remember(initial) { mutableStateOf(initial.surveyPartnerEnabled) }
    var surveyName by remember(initial) { mutableStateOf(initial.surveyPartnerName) }

    TreasureCard(borderColor = AmethystGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Server Reward & Ad Configuration", style = MaterialTheme.typography.titleLarge, color = AmethystGlow)
            OutlinedTextField(value = adUnit, onValueChange = { adUnit = it }, label = { Text("Rewarded Ad Unit ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fallbackCost, onValueChange = { fallbackCost = it.filter(Char::isDigit) }, label = { Text("Fallback Unlock Cost (Coins)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = watchBonus, onValueChange = { watchBonus = it.filter(Char::isDigit) }, label = { Text("Watch Ad Bonus (Coins)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = dailyBase, onValueChange = { dailyBase = it.filter(Char::isDigit) }, label = { Text("Daily Chest Base Coins") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = referralBonus, onValueChange = { referralBonus = it.filter(Char::isDigit) }, label = { Text("Referral Bonus Coins") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = surveyName, onValueChange = { surveyName = it }, label = { Text("Survey Partner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Rewarded Ads", color = TextPrimary)
                Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Survey Partner", color = TextPrimary)
                Switch(checked = surveyEnabled, onCheckedChange = { surveyEnabled = it })
            }

            BeveledGameButton(
                text = "PUBLISH SERVER SETTINGS",
                icon = Icons.Rounded.Save,
                isGold = true,
                onClick = {
                    onSave(
                        initial.copy(
                            rewardedAdUnitId = adUnit,
                            adsEnabled = adsEnabled,
                            fallbackUnlockCostCoins = fallbackCost.toLongOrNull() ?: 200L,
                            watchAdBonusCoins = watchBonus.toLongOrNull() ?: 75L,
                            dailyBaseCoins = dailyBase.toLongOrNull() ?: 100L,
                            referralBonusCoins = referralBonus.toLongOrNull() ?: 250L,
                            surveyPartnerEnabled = surveyEnabled,
                            surveyPartnerName = surveyName
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_save_settings_btn"
            )
        }
    }
}

@Composable
private fun AdminMissionCreator(
    onCreate: (title: String, desc: String, type: String, metric: String, target: Long, reward: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("daily") }
    var metric by remember { mutableStateOf("levels_completed") }
    var target by remember { mutableStateOf("3") }
    var reward by remember { mutableStateOf("100") }

    TreasureCard(borderColor = EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Publish New Game Mission", style = MaterialTheme.typography.titleMedium, color = EmeraldGlow)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Mission Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("daily", "weekly", "achievement").forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("Target") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = reward, onValueChange = { reward = it.filter(Char::isDigit) }, label = { Text("Reward Coins") }, modifier = Modifier.weight(1f))
            }
            BeveledGameButton(
                text = "CREATE MISSION",
                icon = Icons.Rounded.Add,
                isGold = false,
                onClick = {
                    onCreate(title, desc, type, metric, target.toLongOrNull() ?: 1L, reward.toLongOrNull() ?: 50L)
                    title = ""; desc = ""
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_create_mission_btn"
            )
        }
    }
}
