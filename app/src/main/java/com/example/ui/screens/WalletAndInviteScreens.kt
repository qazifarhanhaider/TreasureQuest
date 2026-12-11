package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameSettings
import com.example.model.ReferralRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBorderGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.RubyAlert
import com.example.ui.theme.SapphireGlow
import com.example.ui.theme.SectionHeader
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WalletScreen(
    profile: UserProfile,
    transactionsState: UiState<List<WalletTransaction>>
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Treasure Wallet",
                subtitle = "Separate virtual game coins & promotional reward tracking"
            )
        }

        // Virtual Game Coins Card
        item {
            TreasureCard(borderColor = GoldBright) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Game Coins",
                                tint = GoldBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Game Coins (Virtual)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Non-transferable in-game currency",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text(
                            text = "%,d".format(profile.coins),
                            style = MaterialTheme.typography.displayMedium,
                            color = GoldBright
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Lifetime Earned: %,d Coins • Verified Ads: %d".format(
                            profile.totalCoinsEarned,
                            profile.totalAdsWatched
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Separate Promotional Rewards Card
        item {
            TreasureCard(borderColor = AmethystGlow.copy(alpha = 0.65f)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Promotional Rewards",
                                tint = AmethystGlow,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Promotional Rewards",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Externally funded campaigns only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text(
                            text = "${profile.promoPoints} pts",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmethystGlow
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SapphireGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Eligibility: Game Coins are strictly for in-game progression and unlocks and have no cash value. Promotional Rewards are credited only when an active, funded campaign is verified by an administrator.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Transaction History",
                subtitle = "Server-timestamped & verified ledger"
            )
        }

        when (transactionsState) {
            UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldBright)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(transactionsState.message, color = RubyAlert, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        TreasureCard(borderColor = GoldBorderGlow) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = TextMuted)
                                Spacer(Modifier.width(10.dp))
                                Text("Complete a level or claim a daily chest to see verified transactions.", color = TextSecondary)
                            }
                        }
                    }
                } else {
                    items(transactionsState.data, key = { it.id }) { tx ->
                        val isPositive = tx.amount >= 0
                        val timeText = tx.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Syncing..."
                        TreasureCard(borderColor = GoldBorderGlow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = tx.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        if (tx.adVerified) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Verified,
                                                contentDescription = "Ad Verified",
                                                tint = SapphireGlow,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "$timeText • ${tx.status.uppercase()} • ${tx.currency}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = (if (isPositive) "+" else "") + tx.amount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tx.currency == "PROMO") AmethystGlow else if (isPositive) EmeraldGlow else RubyAlert
                                )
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
fun InviteFriendsScreen(
    profile: UserProfile,
    settings: GameSettings,
    referrals: List<ReferralRecord>,
    onApplyReferralCode: (String) -> Unit,
    onClaimReferral: (ReferralRecord) -> Unit
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    val inviteLink = "https://treasurequest.app/invite/${profile.referralCode}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Invite Friends",
                subtitle = "Earn +${settings.referralBonusCoins} Coins after a genuine friend clears Stage 1-1"
            )
        }

        // My Unique Referral Code Card
        item {
            TreasureCard(borderColor = GoldBright) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Your Unique Invite Code",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardSurface)
                            .border(1.dp, GoldRich.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.referralCode,
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldBright
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Referral Code", profile.referralCode))
                                copiedNotice = true
                            },
                            modifier = Modifier.testTag("copy_referral_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Code", tint = GoldBright)
                        }
                    }
                    if (copiedNotice) {
                        Spacer(Modifier.height(4.dp))
                        Text("Copied code to clipboard!", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Invite Link: $inviteLink",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    BeveledGameButton(
                        text = "SHARE INVITE LINK",
                        icon = Icons.Rounded.Share,
                        isGold = true,
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join me in Treasure Quest 3D! Use my invite code ${profile.referralCode} or link $inviteLink and clear Stage 1-1!"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Invite Explorer"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "share_invite_btn"
                    )
                }
            }
        }

        // Apply Friend's Referral Code (Anti-Abuse: Once per new account, no self-referral)
        item {
            TreasureCard(borderColor = EmeraldGlow.copy(alpha = 0.6f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Have a Friend's Invite Code?",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    if (profile.referredByCode.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Linked to code ${profile.referredByCode} (${if (profile.referralRewardClaimed) "Qualified" else "Complete Stage 1-1 to qualify"})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldGlow
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase(Locale.US).take(16) },
                            label = { Text("Enter Referral Code") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldGlow,
                                unfocusedBorderColor = TextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_referral_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        BeveledGameButton(
                            text = "APPLY CODE",
                            isGold = false,
                            enabled = codeInput.length >= 4,
                            onClick = { onApplyReferralCode(codeInput) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "apply_referral_btn"
                        )
                    }
                }
            }
        }

        // Referral Tracking List
        item {
            SectionHeader(
                title = "Your Referrals (${referrals.size})",
                subtitle = "Rewards unlock once a friend completes Stage 1-1"
            )
        }

        if (referrals.isEmpty()) {
            item {
                TreasureCard(borderColor = GoldBorderGlow) {
                    Text(
                        text = "No referrals yet. Share your code above to invite friends!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(referrals, key = { it.id }) { ref ->
                TreasureCard(borderColor = if (ref.status == "qualified") EmeraldGlow else GoldBorderGlow) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ref.referredName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Status: ${ref.status.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ref.status == "rewarded") EmeraldGlow else GoldBright
                            )
                        }
                        when (ref.status) {
                            "qualified" -> {
                                BeveledGameButton(
                                    text = "CLAIM +${ref.rewardCoins}",
                                    isGold = true,
                                    onClick = { onClaimReferral(ref) },
                                    testTag = "claim_ref_${ref.id}"
                                )
                            }
                            "rewarded" -> {
                                Text("Rewarded +${ref.rewardCoins}", color = EmeraldGlow, style = MaterialTheme.typography.labelLarge)
                            }
                            else -> {
                                Text("Pending Stage 1-1", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
