package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ads.AdLoadState
import com.example.game3d.Game3DEngine
import com.example.game3d.GameGLSurface
import com.example.game3d.GameHudSnapshot
import com.example.model.GameSettings
import com.example.model.LevelCatalog
import com.example.model.LevelSpec
import com.example.ui.theme.BeveledGameButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.RubyAlert
import com.example.ui.theme.StarRow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TreasureCard
import com.example.viewmodel.PostLevelRewardSummary
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun GamePlayScreen(
    engine: Game3DEngine,
    hud: GameHudSnapshot,
    rewardSummary: PostLevelRewardSummary?,
    totalCoinsBalance: Long,
    settings: GameSettings,
    adState: AdLoadState,
    onClaimReward: (multiplier: Int, Activity?) -> Unit,
    onReplayLevel: (LevelSpec) -> Unit,
    onNextLevel: (LevelSpec) -> Unit,
    onExitToWorlds: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showPauseMenu by remember { mutableStateOf(false) }

    BackHandler {
        if (rewardSummary != null || hud.isDefeat) {
            onExitToWorlds()
        } else {
            showPauseMenu = !showPauseMenu
            engine.isPaused = showPauseMenu
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real-time 3D OpenGL ES Viewport
        GameGLSurface(
            engine = engine,
            modifier = Modifier.fillMaxSize()
        )

        // Top Gameplay HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepNavy.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, GoldRich.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 1..3) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Health",
                                    tint = if (i <= hud.health) RubyAlert else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Collected Coins",
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "+${hud.coinsCollected}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = "Chests",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${hud.chestsOpened}/${hud.totalChestsInLevel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldGlow
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { engine.rotateCamera(-0.25f) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DeepNavy.copy(alpha = 0.75f))
                            .testTag("cam_left_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Camera Left", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = { engine.rotateCamera(0.25f) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DeepNavy.copy(alpha = 0.75f))
                            .testTag("cam_right_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Camera Right", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = {
                            showPauseMenu = true
                            engine.isPaused = true
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DeepNavy.copy(alpha = 0.78f))
                            .testTag("pause_game_btn")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = GoldBright)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { hud.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = GoldBright,
                trackColor = DeepNavy.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "W${engine.currentLevel.world.worldNumber}-${engine.currentLevel.levelNumber}: ${engine.currentLevel.name}",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary.copy(alpha = 0.9f)
            )
        }

        // Bottom Touch Controls (Virtual Joystick + Double-Jump Button)
        if (!hud.isVictory && !hud.isDefeat && !showPauseMenu) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    onMove = { x, z ->
                        engine.inputX = x
                        engine.inputZ = z
                    }
                )

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(EmeraldGlow, Color(0xFF06734B))))
                        .border(2.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        .testTag("jump_button")
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.any { it.pressed && !it.previousPressed }) {
                                        engine.queueJump()
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Jump",
                            tint = DeepNavy,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "JUMP",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Defeat Overlay
        if (hud.isDefeat) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepNavy.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                TreasureCard(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .padding(16.dp),
                    borderColor = RubyAlert
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Out of Hearts!",
                            style = MaterialTheme.typography.displayMedium,
                            color = RubyAlert
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Watch out for obstacles and gaps. Ready for another run?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        BeveledGameButton(
                            text = "RETRY LEVEL",
                            icon = Icons.Rounded.Refresh,
                            isGold = true,
                            onClick = { onReplayLevel(engine.currentLevel) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "retry_level_btn"
                        )
                        Spacer(Modifier.height(10.dp))
                        BeveledGameButton(
                            text = "BACK TO WORLDS",
                            isGold = false,
                            onClick = onExitToWorlds,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "defeat_exit_btn"
                        )
                    }
                }
            }
        }

        // Pause Overlay
        if (showPauseMenu && !hud.isVictory && !hud.isDefeat) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepNavy.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                TreasureCard(
                    modifier = Modifier.fillMaxWidth(0.84f),
                    borderColor = GoldRich
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Adventure Paused",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldBright
                        )
                        BeveledGameButton(
                            text = "RESUME",
                            icon = Icons.Rounded.PlayArrow,
                            isGold = true,
                            onClick = {
                                showPauseMenu = false
                                engine.isPaused = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "resume_game_btn"
                        )
                        BeveledGameButton(
                            text = "RESTART STAGE",
                            icon = Icons.Rounded.Refresh,
                            isGold = false,
                            onClick = {
                                showPauseMenu = false
                                onReplayLevel(engine.currentLevel)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "restart_game_btn"
                        )
                        BeveledGameButton(
                            text = "EXIT TO WORLDS",
                            isGold = false,
                            onClick = {
                                showPauseMenu = false
                                onExitToWorlds()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "exit_game_btn"
                        )
                    }
                }
            }
        }

        // Animated Post-Level Reward & Multiplier Screen
        AnimatedVisibility(
            visible = rewardSummary != null,
            enter = fadeIn() + scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        ) {
            rewardSummary?.let { summary ->
                val adReady = adState is AdLoadState.Ready
                val nextId = LevelCatalog.nextLevelId(summary.level.id)
                val nextLevelSpec = nextId?.let { LevelCatalog.getLevel(it) }
                val finalCoins = summary.baseCoins * summary.appliedMultiplier

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepNavy.copy(alpha = 0.84f)),
                    contentAlignment = Alignment.Center
                ) {
                    TreasureCard(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(12.dp),
                        borderColor = GoldBright
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "LEVEL COMPLETE!",
                                style = MaterialTheme.typography.displayMedium,
                                color = GoldBright
                            )
                            Spacer(Modifier.height(6.dp))
                            StarRow(stars = summary.stars, starSize = 34.dp)
                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = if (summary.settled) "+$finalCoins Coins Credited!" else "+${summary.baseCoins} In-Game Coins",
                                style = MaterialTheme.typography.headlineMedium,
                                color = EmeraldGlow
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Total Balance: %,d Coins • Time: %ds".format(totalCoinsBalance, summary.durationSeconds),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Spacer(Modifier.height(16.dp))

                            if (!summary.settled) {
                                // 1x Claim
                                BeveledGameButton(
                                    text = "CLAIM ${summary.baseCoins} COINS (1x)",
                                    icon = Icons.Rounded.CheckCircle,
                                    isGold = false,
                                    onClick = { onClaimReward(1, activity) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "claim_1x_btn"
                                )

                                if (settings.adsEnabled && settings.doubleMultiplierEnabled) {
                                    Spacer(Modifier.height(10.dp))
                                    BeveledGameButton(
                                        text = if (adReady) "DOUBLE COINS (${summary.baseCoins * 2}) • WATCH AD" else "2x COINS (REWARDED AD)",
                                        icon = Icons.Rounded.PlayCircle,
                                        isGold = true,
                                        glowPulse = adReady,
                                        onClick = { onClaimReward(2, activity) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "claim_2x_ad_btn"
                                    )
                                }

                                if (settings.adsEnabled && settings.tripleMultiplierEnabled) {
                                    Spacer(Modifier.height(10.dp))
                                    BeveledGameButton(
                                        text = if (adReady) "TRIPLE COINS (${summary.baseCoins * 3}) • WATCH AD" else "3x COINS (REWARDED AD)",
                                        icon = Icons.Rounded.PlayCircle,
                                        isGold = true,
                                        onClick = { onClaimReward(3, activity) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "claim_3x_ad_btn"
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Multipliers require full rewarded ad verification. Non-transferable in-game coins only.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                if (nextLevelSpec != null) {
                                    BeveledGameButton(
                                        text = "CONTINUE TO STAGE ${nextLevelSpec.levelNumber}",
                                        icon = Icons.Rounded.PlayArrow,
                                        isGold = true,
                                        glowPulse = true,
                                        onClick = {
                                            // If ad-gated, return to Worlds map where unlock dialog guides them cleanly
                                            if (summary.level.levelNumber >= settings.adGateAfterLevel.toInt() && summary.level.levelNumber < 5) {
                                                onExitToWorlds()
                                            } else {
                                                onNextLevel(nextLevelSpec)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "next_level_btn"
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                                BeveledGameButton(
                                    text = "BACK TO WORLDS",
                                    isGold = false,
                                    onClick = onExitToWorlds,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "victory_exit_btn"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (x: Float, z: Float) -> Unit
) {
    val maxRadiusPx = 95f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(126.dp)
            .clip(CircleShape)
            .background(DeepNavy.copy(alpha = 0.55f))
            .border(2.dp, GoldBright.copy(alpha = 0.55f), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = sqrt(raw.x * raw.x + raw.y * raw.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else raw
                        knobOffset = clamped
                        // Screen Y up (-y) maps to 3D forward (-z)
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(GoldBright, GoldRich)))
                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
    }
}
