package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.market.MarketDataService
import com.example.data.repository.NovaRepository
import com.example.ui.NovaViewModel
import com.example.ui.account.AccountScreen
import com.example.ui.admin.AdminScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromFirebase
import com.example.ui.components.TopPerformanceBar
import com.example.ui.leaderboard.LeaderboardScreen
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaGreenContainer
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTradeTheme
import com.example.ui.tournaments.TournamentsScreen
import com.example.ui.trading.TradingScreen
import com.example.ui.wallet.WalletScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaTradeTheme {
                AppContent()
            }
        }
    }
}

private enum class NovaTab(
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
) {
    TRADE(Icons.Rounded.CandlestickChart, Icons.Outlined.CandlestickChart),
    RANKS(Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    ARENA(Icons.Rounded.MilitaryTech, Icons.Outlined.MilitaryTech),
    WALLET(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ACCOUNT(Icons.Rounded.Person, Icons.Outlined.Person),
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preAuthLanguage by remember { mutableStateOf(AppLanguage.EN) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = preAuthLanguage,
            onToggleLanguage = {
                preAuthLanguage = if (preAuthLanguage == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
            },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedNovaApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedNovaApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: NovaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaViewModel(
                    repository = NovaRepository(db),
                    marketService = MarketDataService(),
                    currentUser = user,
                )
            }
        },
    )

    val language by vm.language.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val userAccount by vm.userAccount.collectAsStateWithLifecycle()
    val profile by vm.traderProfile.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val openTrades by vm.openTrades.collectAsStateWithLifecycle()
    val tradeHistory by vm.tradeHistory.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val selectedSymbol by vm.selectedSymbol.collectAsStateWithLifecycle()
    val selectedTimeframe by vm.selectedTimeframe.collectAsStateWithLifecycle()
    val marketFeed by vm.marketFeed.collectAsStateWithLifecycle()
    val marketPrices by vm.marketPricesBySymbol.collectAsStateWithLifecycle()
    val investmentAmount by vm.investmentAmount.collectAsStateWithLifecycle()
    val durationSeconds by vm.durationSeconds.collectAsStateWithLifecycle()
    val isPlacingTrade by vm.isPlacingTrade.collectAsStateWithLifecycle()
    val nowMs by vm.nowMs.collectAsStateWithLifecycle()
    val selectedPeriod by vm.selectedPeriod.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val tournaments by vm.tournaments.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val adminSettings by vm.adminSettings.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminWallets by vm.adminWallets.collectAsStateWithLifecycle()
    val adminTrades by vm.adminTrades.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(NovaTab.TRADE) }
    var showAdminScreen by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showAdminScreen && isAdmin) {
        AdminScreen(
            users = adminUsers,
            wallets = adminWallets,
            trades = adminTrades,
            assets = assets,
            settings = adminSettings,
            auditLogs = auditLogs,
            onBack = { showAdminScreen = false },
            onUpdateAsset = vm::adminUpdateAsset,
            onToggleSuspendUser = vm::adminToggleSuspendUser,
            onSaveSettings = vm::adminSaveSettings,
            onCreateTournament = vm::adminCreateTournament,
        )
        return
    }

    val strings = stringsFor(language)
    val myRankIndex = leaderboard.indexOfFirst { it.userId == user.uid }
    val myRank = if (myRankIndex >= 0) myRankIndex + 1 else null
    val unreadCount = notifications.count { !it.read }

    fun tabLabel(tab: NovaTab): String = when (tab) {
        NovaTab.TRADE -> strings.navTrade
        NovaTab.RANKS -> strings.navLeaderboard
        NovaTab.ARENA -> strings.navTournaments
        NovaTab.WALLET -> strings.navWallet
        NovaTab.ACCOUNT -> strings.navAccount
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(NovaBg)) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = NovaBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = NovaBgDeep,
                        tonalElevation = 0.dp,
                    ) {
                        NovaTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                        contentDescription = tabLabel(tab),
                                    )
                                },
                                label = { Text(tabLabel(tab), fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NovaGreen,
                                    selectedTextColor = NovaGreen,
                                    indicatorColor = NovaGreenContainer,
                                    unselectedIconColor = NovaTextMuted,
                                    unselectedTextColor = NovaTextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = NovaBgDeep,
                    ) {
                        NovaTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                        contentDescription = tabLabel(tab),
                                    )
                                },
                                label = { Text(tabLabel(tab), fontSize = 10.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NovaGreen,
                                    selectedTextColor = NovaGreen,
                                    indicatorColor = NovaGreenContainer,
                                    unselectedIconColor = NovaTextMuted,
                                    unselectedTextColor = NovaTextMuted,
                                ),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    // Sticky Top Performance Bar
                    TopPerformanceBar(
                        language = language,
                        demoBalance = wallet?.demoBalance ?: 10000.0,
                        profile = profile,
                        currentRank = myRank,
                        unreadNotifications = unreadCount,
                        onToggleLanguage = vm::toggleLanguage,
                        onOpenWallet = { currentTab = NovaTab.WALLET },
                        onOpenNotifications = { currentTab = NovaTab.ACCOUNT },
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            NovaTab.TRADE -> TradingScreen(
                                language = language,
                                assets = assets,
                                selectedSymbol = selectedSymbol,
                                selectedTimeframe = selectedTimeframe,
                                marketFeed = marketFeed,
                                marketPrices = marketPrices,
                                investmentAmount = investmentAmount,
                                durationSeconds = durationSeconds,
                                minDurationSeconds = adminSettings?.minDurationSeconds ?: 5L,
                                isPlacingTrade = isPlacingTrade,
                                openTrades = openTrades,
                                tradeHistory = tradeHistory,
                                nowMs = nowMs,
                                onSelectAsset = vm::selectAsset,
                                onSelectTimeframe = vm::selectTimeframe,
                                onSetAmount = vm::setInvestmentAmount,
                                onSetDuration = vm::setDurationSeconds,
                                onPlaceTrade = vm::placeTrade,
                            )

                            NovaTab.RANKS -> LeaderboardScreen(
                                language = language,
                                selectedPeriod = selectedPeriod,
                                entries = leaderboard,
                                currentUserId = user.uid,
                                onSelectPeriod = vm::selectLeaderboardPeriod,
                            )

                            NovaTab.ARENA -> TournamentsScreen(
                                language = language,
                                tournaments = tournaments,
                                onJoinTournament = vm::joinTournament,
                            )

                            NovaTab.WALLET -> WalletScreen(
                                language = language,
                                wallet = wallet,
                                transactions = transactions,
                                onResetDemo = vm::resetDemoBalance,
                                onDepositVirtual = vm::depositVirtualCredits,
                            )

                            NovaTab.ACCOUNT -> AccountScreen(
                                language = language,
                                firebaseUser = user,
                                userAccount = userAccount,
                                isAdmin = isAdmin,
                                notifications = notifications,
                                onToggleLanguage = vm::toggleLanguage,
                                onApplyReferral = vm::applyReferral,
                                onMarkNotificationRead = vm::markNotificationRead,
                                onOpenAdminPanel = { showAdminScreen = true },
                                onSignOut = {
                                    signOutFromFirebase(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                                onCopyFeedback = { /* subtle snackbar handled optionally */ },
                            )
                        }
                    }
                }
            }
        }
    }
}
