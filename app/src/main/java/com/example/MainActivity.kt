package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.audio.SoundEngine
import com.example.data.TreasureRepository
import com.example.model.LevelCatalog
import com.example.model.UiState
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.IntroAndAuthScreen
import com.example.ui.screens.InviteFriendsScreen
import com.example.ui.screens.RewardsCenterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WorldsScreen
import com.example.ui.screens.attemptAutoSignIn
import com.example.ui.theme.AdventureBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.RoyalSlate
import com.example.ui.theme.RubyAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TreasureQuestTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    WORLDS("Worlds", Icons.Rounded.Explore, Icons.Outlined.Explore),
    REWARDS("Rewards", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    INVITE("Invite", Icons.Rounded.PersonAdd, Icons.Outlined.PersonAdd)
}

sealed interface AppDestination {
    data object Intro : AppDestination
    data class MainTabs(val tab: AppTab = AppTab.HOME) : AppDestination
    data object Playing3D : AppDestination
    data object Settings : AppDestination
    data object Admin : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TreasureQuestTheme {
                TreasureQuestRoot()
            }
        }
    }
}

@Composable
fun TreasureQuestRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Intro) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                destination = AppDestination.Intro
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { /* Stay on Intro with Sign in with Google button */ },
            scope = scope
        )
    }

    val user = currentUser
    if (user == null || destination == AppDestination.Intro) {
        IntroAndAuthScreen(
            isSignedIn = user != null,
            onEnterDashboard = {
                if (Firebase.auth.currentUser != null) {
                    destination = AppDestination.MainTabs(AppTab.HOME)
                }
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedTreasureApp(
                uid = uid,
                displayName = user.displayName,
                email = user.email,
                destination = destination,
                onNavigate = { destination = it },
                onSignOut = { destination = AppDestination.Intro }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedTreasureApp(
    uid: String,
    displayName: String?,
    email: String?,
    destination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    onSignOut: () -> Unit
) {
    val gameViewModel: GameViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = TreasureRepository(db)
                GameViewModel(
                    repository = repo,
                    currentUserId = uid,
                    userDisplayName = displayName,
                    userEmail = email,
                    adManager = RewardedAdManager(app.applicationContext),
                    soundEngine = SoundEngine()
                )
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AdminViewModel(TreasureRepository(db))
            }
        }
    )

    DisposableEffect(gameViewModel) {
        gameViewModel.soundEngine.startMusic()
        onDispose { gameViewModel.soundEngine.stopMusic() }
    }

    val profileState by gameViewModel.profileState.collectAsStateWithLifecycle()
    val transactionsState by gameViewModel.transactionsState.collectAsStateWithLifecycle()
    val settings by gameViewModel.settingsState.collectAsStateWithLifecycle()
    val missions by gameViewModel.missionsCatalog.collectAsStateWithLifecycle()
    val missionProgress by gameViewModel.missionProgressList.collectAsStateWithLifecycle()
    val worldsConfig by gameViewModel.worldsConfig.collectAsStateWithLifecycle()
    val referrals by gameViewModel.referralsState.collectAsStateWithLifecycle()
    val completions by gameViewModel.levelCompletionsState.collectAsStateWithLifecycle()
    val isAdmin by gameViewModel.isAdmin.collectAsStateWithLifecycle()
    val hud by gameViewModel.hudState.collectAsStateWithLifecycle()
    val rewardSummary by gameViewModel.pendingRewardSummary.collectAsStateWithLifecycle()
    val adState by gameViewModel.adState.collectAsStateWithLifecycle()
    val banner by gameViewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3200)
            gameViewModel.clearBanner()
        }
    }

    if (destination is AppDestination.Settings || destination is AppDestination.Admin) {
        BackHandler { onNavigate(AppDestination.MainTabs(AppTab.HOME)) }
    }

    val profile = (profileState as? UiState.Success)?.data

    Box(modifier = Modifier.fillMaxSize()) {
        when (destination) {
            AppDestination.Intro -> Unit
            AppDestination.Playing3D -> {
                GamePlayScreen(
                    engine = gameViewModel.engine,
                    hud = hud,
                    rewardSummary = rewardSummary,
                    totalCoinsBalance = profile?.coins ?: 0L,
                    settings = settings,
                    adState = adState,
                    onClaimReward = { mult, act -> gameViewModel.claimLevelReward(mult, act) },
                    onReplayLevel = { spec -> gameViewModel.startLevel(spec) },
                    onNextLevel = { spec -> gameViewModel.startLevel(spec) },
                    onExitToWorlds = {
                        gameViewModel.exitLevelToMenu()
                        onNavigate(AppDestination.MainTabs(AppTab.WORLDS))
                    }
                )
            }
            AppDestination.Settings, AppDestination.Admin -> {
                AdventureBackground(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = if (destination == AppDestination.Admin) "Admin Console" else "Settings",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = GoldBright
                                    )
                                },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { onNavigate(AppDestination.MainTabs(AppTab.HOME)) },
                                        modifier = Modifier.testTag("subscreen_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = TextPrimary
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy.copy(alpha = 0.85f))
                            )
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                            if (destination == AppDestination.Admin) {
                                AdminScreen(adminViewModel = adminViewModel)
                            } else if (profile != null) {
                                SettingsScreen(
                                    profile = profile,
                                    isAdmin = isAdmin,
                                    onSavePreferences = { name, avatar, sound, music ->
                                        gameViewModel.updateSettings(name, avatar, sound, music)
                                    },
                                    onOpenAdmin = { onNavigate(AppDestination.Admin) },
                                    onSignOutComplete = onSignOut
                                )
                            }
                        }
                    }
                }
            }
            is AppDestination.MainTabs -> {
                val activeTab = destination.tab
                AdventureBackground(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            TreasureBottomNavBar(
                                activeTab = activeTab,
                                onSelectTab = { tab ->
                                    gameViewModel.soundEngine.playClick()
                                    onNavigate(AppDestination.MainTabs(tab))
                                }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .padding(innerPadding)
                                .fillMaxSize()
                        ) {
                            when (val pState = profileState) {
                                UiState.Loading -> {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = GoldBright)
                                        Text("Syncing Treasure Vault...", color = TextPrimary)
                                    }
                                }
                                is UiState.Error -> {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(pState.message, color = RubyAlert, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                is UiState.Success -> {
                                    val userProfile = pState.data
                                    val txList = (transactionsState as? UiState.Success)?.data ?: emptyList()
                                    when (activeTab) {
                                        AppTab.HOME -> DashboardScreen(
                                            profile = userProfile,
                                            isAdmin = isAdmin,
                                            todayKey = gameViewModel.currentDayKey(),
                                            onPlayNextLevel = { levelId ->
                                                gameViewModel.startLevel(LevelCatalog.getLevel(levelId))
                                                onNavigate(AppDestination.Playing3D)
                                            },
                                            onOpenWorlds = { onNavigate(AppDestination.MainTabs(AppTab.WORLDS)) },
                                            onOpenRewards = { onNavigate(AppDestination.MainTabs(AppTab.REWARDS)) },
                                            onOpenWallet = { onNavigate(AppDestination.MainTabs(AppTab.WALLET)) },
                                            onOpenInvite = { onNavigate(AppDestination.MainTabs(AppTab.INVITE)) },
                                            onOpenSettings = { onNavigate(AppDestination.Settings) },
                                            onOpenAdmin = { onNavigate(AppDestination.Admin) },
                                            onClaimDailyChest = { gameViewModel.claimDailyChest() }
                                        )
                                        AppTab.WORLDS -> WorldsScreen(
                                            profile = userProfile,
                                            settings = settings,
                                            worldsConfig = worldsConfig,
                                            completions = completions,
                                            adState = adState,
                                            onPlayLevel = { level ->
                                                gameViewModel.startLevel(level)
                                                onNavigate(AppDestination.Playing3D)
                                            },
                                            onUnlockWithAd = { id, act -> gameViewModel.unlockLevelViaAd(id, act) },
                                            onUnlockWithCoins = { id -> gameViewModel.unlockLevelViaCoins(id) }
                                        )
                                        AppTab.REWARDS -> RewardsCenterScreen(
                                            profile = userProfile,
                                            settings = settings,
                                            missions = missions,
                                            missionProgress = missionProgress,
                                            recentTransactions = txList,
                                            adState = adState,
                                            todayKey = gameViewModel.currentDayKey(),
                                            weekKey = gameViewModel.currentWeekKey(),
                                            onClaimDailyChest = { gameViewModel.claimDailyChest() },
                                            onWatchBonusAd = { act -> gameViewModel.watchBonusAd(act) },
                                            onClaimMission = { mission, docId -> gameViewModel.claimMission(mission, docId) },
                                            onOpenInvite = { onNavigate(AppDestination.MainTabs(AppTab.INVITE)) },
                                            onOpenWallet = { onNavigate(AppDestination.MainTabs(AppTab.WALLET)) }
                                        )
                                        AppTab.WALLET -> WalletScreen(
                                            profile = userProfile,
                                            transactionsState = transactionsState
                                        )
                                        AppTab.INVITE -> InviteFriendsScreen(
                                            profile = userProfile,
                                            settings = settings,
                                            referrals = referrals,
                                            onApplyReferralCode = { code -> gameViewModel.applyReferralCode(code) },
                                            onClaimReferral = { rec -> gameViewModel.claimReferral(rec) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animated Reward & Status Toast Banner
        AnimatedVisibility(
            visible = banner != null,
            enter = fadeIn() + slideInVertically { -40 },
            exit = fadeOut() + slideOutVertically { -40 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CardSurface,
                shadowElevation = 10.dp,
                modifier = Modifier.border(1.5.dp, EmeraldGlow, RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = banner ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TreasureBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = RoyalSlate.copy(alpha = 0.96f),
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoldRich.copy(alpha = 0.35f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.18f else 1f,
                animationSpec = spring(dampingRatio = 0.5f),
                label = "nav_icon_${tab.name}"
            )
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        modifier = Modifier.scale(iconScale)
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DeepNavy,
                    selectedTextColor = GoldBright,
                    indicatorColor = GoldBright,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}
