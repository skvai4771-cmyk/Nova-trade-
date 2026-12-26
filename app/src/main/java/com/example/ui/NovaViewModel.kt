package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.formatBdt
import com.example.data.market.MarketDataService
import com.example.data.model.AdminSettings
import com.example.data.model.AuditLog
import com.example.data.model.DEFAULT_ASSETS
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.MarketFeedState
import com.example.data.model.NotificationItem
import com.example.data.model.Timeframe
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.Trade
import com.example.data.model.TradeHistory
import com.example.data.model.TraderProfile
import com.example.data.model.TradingAsset
import com.example.data.model.UserAccount
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.repository.NovaRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NovaViewModel(
    private val repository: NovaRepository,
    private val marketService: MarketDataService,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    val userId: String = currentUser.uid

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _isAdmin = MutableStateFlow(repository.isVerifiedAdmin(currentUser))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _selectedSymbol = MutableStateFlow("BTC/USD")
    val selectedSymbol: StateFlow<String> = _selectedSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(Timeframe.M1)
    val selectedTimeframe: StateFlow<Timeframe> = _selectedTimeframe.asStateFlow()

    private val _investmentAmount = MutableStateFlow(500.0)
    val investmentAmount: StateFlow<Double> = _investmentAmount.asStateFlow()

    private val _durationSeconds = MutableStateFlow(15L)
    val durationSeconds: StateFlow<Long> = _durationSeconds.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(LeaderboardPeriod.DAILY)
    val selectedPeriod: StateFlow<LeaderboardPeriod> = _selectedPeriod.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _marketFeed = MutableStateFlow<MarketFeedState?>(null)
    val marketFeed: StateFlow<MarketFeedState?> = _marketFeed.asStateFlow()

    private val _marketPricesBySymbol = MutableStateFlow<Map<String, Double>>(emptyMap())
    val marketPricesBySymbol: StateFlow<Map<String, Double>> = _marketPricesBySymbol.asStateFlow()

    private val _isPlacingTrade = MutableStateFlow(false)
    val isPlacingTrade: StateFlow<Boolean> = _isPlacingTrade.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _firestoreError = MutableStateFlow<String?>(null)
    val firestoreError: StateFlow<String?> = _firestoreError.asStateFlow()

    private val settlingIds = mutableSetOf<String>()
    private var marketJob: Job? = null

    val userAccount: StateFlow<UserAccount?> = repository.observeUserAccount(userId)
        .safeCatch("userAccount")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val traderProfile: StateFlow<TraderProfile?> = repository.observeProfile(userId)
        .safeCatch("profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val wallet: StateFlow<Wallet?> = repository.observeWallet(userId)
        .safeCatch("wallet")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val transactions: StateFlow<List<WalletTransaction>> = repository.observeTransactions(userId)
        .safeCatch("transactions")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val openTrades: StateFlow<List<Trade>> = repository.observeOpenTrades(userId)
        .safeCatch("openTrades")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tradeHistory: StateFlow<List<TradeHistory>> = repository.observeTradeHistory(userId)
        .safeCatch("tradeHistory")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val assets: StateFlow<List<TradingAsset>> = repository.observeAssets()
        .safeCatch("assets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_ASSETS)

    val leaderboard: StateFlow<List<LeaderboardEntry>> = _selectedPeriod
        .flatMapLatest { period ->
            repository.observeLeaderboard(period).safeCatch("leaderboard_${period.key}")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tournaments: StateFlow<List<Tournament>> = repository.observeTournaments()
        .safeCatch("tournaments")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = repository.observeNotifications(userId)
        .safeCatch("notifications")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminSettings: StateFlow<AdminSettings?> = repository.observeAdminSettings()
        .safeCatch("adminSettings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Admin-only streams gated behind verified admin flag
    private val _adminUsers = MutableStateFlow<List<UserAccount>>(emptyList())
    val adminUsers: StateFlow<List<UserAccount>> = _adminUsers.asStateFlow()

    private val _adminWallets = MutableStateFlow<List<Wallet>>(emptyList())
    val adminWallets: StateFlow<List<Wallet>> = _adminWallets.asStateFlow()

    private val _adminTrades = MutableStateFlow<List<Trade>>(emptyList())
    val adminTrades: StateFlow<List<Trade>> = _adminTrades.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = _auditLogs.asStateFlow()

    init {
        viewModelScope.launch {
            val initResult = repository.ensureUserInitialized(currentUser)
            initResult.onSuccess { adminFlag ->
                _isAdmin.value = adminFlag
                if (adminFlag) {
                    startAdminStreams()
                }
            }.onFailure { err ->
                _firestoreError.value = err.localizedMessage ?: "Account initialization failed"
            }
        }
        viewModelScope.launch {
            userAccount.collect { acct ->
                if (acct?.preferredLanguage == "bn") {
                    _language.value = AppLanguage.BN
                } else if (acct?.preferredLanguage == "en") {
                    _language.value = AppLanguage.EN
                }
            }
        }
        startMarketFeedLoop()
        startClockAndSettlementLoop()
    }

    private fun startAdminStreams() {
        viewModelScope.launch {
            repository.observeAllUsersForAdmin().safeCatch("adminUsers").collect { _adminUsers.value = it }
        }
        viewModelScope.launch {
            repository.observeAllWalletsForAdmin().safeCatch("adminWallets").collect { _adminWallets.value = it }
        }
        viewModelScope.launch {
            repository.observeAllTradesForAdmin().safeCatch("adminTrades").collect { _adminTrades.value = it }
        }
        viewModelScope.launch {
            repository.observeAuditLogs().safeCatch("auditLogs").collect { _auditLogs.value = it }
        }
    }

    private fun startMarketFeedLoop() {
        marketJob?.cancel()
        marketJob = viewModelScope.launch {
            val symbol = _selectedSymbol.value
            val tf = _selectedTimeframe.value
            val initial = marketService.loadInitialFeed(symbol, tf)
            _marketFeed.value = initial
            updatePriceMap(symbol, initial.price)

            var tickCount = 0
            while (isActive) {
                delay(1000L)
                tickCount++
                val current = _marketFeed.value ?: continue
                if (current.symbol == "BTC/USD" || current.symbol == "ETH/USD") {
                    // Poll live Binance ticker every 3 seconds; smooth subtle visual tick in between
                    val livePrice = if (tickCount % 3 == 0 || !current.isLiveConnected) {
                        marketService.fetchLiveTickerPrice(current.symbol)
                    } else null
                    val next = if (livePrice != null) {
                        marketService.applyPriceTick(current, livePrice, _selectedTimeframe.value, isLive = true)
                    } else {
                        marketService.stepDemoTick(current, _selectedTimeframe.value)
                    }
                    _marketFeed.value = next
                    updatePriceMap(next.symbol, next.price)
                } else {
                    val next = marketService.stepDemoTick(current, _selectedTimeframe.value)
                    _marketFeed.value = next
                    updatePriceMap(next.symbol, next.price)
                }
            }
        }
    }

    private fun updatePriceMap(symbol: String, price: Double) {
        val currentMap = _marketPricesBySymbol.value.toMutableMap()
        currentMap[symbol] = price
        _marketPricesBySymbol.value = currentMap
    }

    private fun startClockAndSettlementLoop() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                val expired = openTrades.value.filter { it.status == "OPEN" && now >= it.expiresAtMs }
                expired.forEach { trade ->
                    if (settlingIds.add(trade.id)) {
                        launch {
                            try {
                                val exitPrice = resolveSettlementPrice(trade)
                                val profileName = traderProfile.value?.displayName?.ifBlank { null }
                                    ?: currentUser.displayName?.ifBlank { null }
                                    ?: "Nova Trader"
                                val photo = currentUser.photoUrl?.toString().orEmpty()
                                val res = repository.settleDemoTrade(trade, exitPrice, profileName, photo)
                                res.onSuccess { (outcome, pnl) ->
                                    val msg = when (outcome) {
                                        "WIN" -> if (_language.value == AppLanguage.BN) {
                                            "${trade.assetSymbol} জয়! +${formatBdt(pnl)}"
                                        } else {
                                            "${trade.assetSymbol} WIN! ${formatBdt(pnl, signed = true)}"
                                        }
                                        "TIE" -> "${trade.assetSymbol} TIE • Stake returned"
                                        else -> if (_language.value == AppLanguage.BN) {
                                            "${trade.assetSymbol} ক্ষতি • ${formatBdt(pnl)}"
                                        } else {
                                            "${trade.assetSymbol} LOSS • ${formatBdt(pnl, signed = true)}"
                                        }
                                    }
                                    _toastMessage.tryEmit(msg)
                                }.onFailure { err ->
                                    _toastMessage.tryEmit(err.localizedMessage ?: "Trade settlement delayed")
                                }
                            } finally {
                                settlingIds.remove(trade.id)
                            }
                        }
                    }
                }
                delay(1000L)
            }
        }
    }

    private suspend fun resolveSettlementPrice(trade: Trade): Double {
        if (trade.assetSymbol == "BTC/USD" || trade.assetSymbol == "ETH/USD") {
            marketService.fetchLiveTickerPrice(trade.assetSymbol)?.let { return it }
        }
        return _marketPricesBySymbol.value[trade.assetSymbol] ?: trade.entryPrice
    }

    fun selectAsset(symbol: String) {
        if (_selectedSymbol.value == symbol) return
        _selectedSymbol.value = symbol
        startMarketFeedLoop()
    }

    fun selectTimeframe(timeframe: Timeframe) {
        if (_selectedTimeframe.value == timeframe) return
        _selectedTimeframe.value = timeframe
        startMarketFeedLoop()
    }

    fun setInvestmentAmount(amount: Double) {
        _investmentAmount.value = amount.coerceIn(10.0, 50000.0)
    }

    fun setDurationSeconds(seconds: Long) {
        val minDur = adminSettings.value?.minDurationSeconds?.coerceAtLeast(5L) ?: 5L
        _durationSeconds.value = seconds.coerceIn(minDur, 3600L)
    }

    fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
        _selectedPeriod.value = period
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        _language.value = next
        viewModelScope.launch {
            repository.updateLanguage(next.code)
        }
    }

    fun placeTrade(direction: String) {
        if (_isPlacingTrade.value) return
        val account = userAccount.value
        if (account?.status == "suspended") {
            _toastMessage.tryEmit(
                if (_language.value == AppLanguage.BN) "আপনার অ্যাকাউন্ট স্থগিত করা হয়েছে"
                else "Account is suspended by admin"
            )
            return
        }
        val feed = _marketFeed.value ?: return
        val asset = assets.value.find { it.symbol == _selectedSymbol.value && it.enabled }
            ?: DEFAULT_ASSETS.find { it.symbol == _selectedSymbol.value }
            ?: return
        val stake = _investmentAmount.value
        val dur = _durationSeconds.value
        val bal = wallet.value?.demoBalance ?: 0.0
        if (stake > bal) {
            _toastMessage.tryEmit(
                if (_language.value == AppLanguage.BN) "পর্যাপ্ত ডেমো ব্যালেন্স নেই"
                else "Insufficient demo balance"
            )
            return
        }
        _isPlacingTrade.value = true
        viewModelScope.launch {
            val res = repository.placeDemoTrade(
                asset = asset,
                direction = direction,
                amount = stake,
                durationSeconds = dur,
                entryPrice = feed.price,
                marketMode = feed.marketMode,
            )
            _isPlacingTrade.value = false
            res.onSuccess { trade ->
                _toastMessage.tryEmit(
                    if (_language.value == AppLanguage.BN) "${trade.assetSymbol} ${trade.direction} খোলা হয়েছে (${trade.tradeCode})"
                    else "${trade.direction} ${trade.assetSymbol} opened (${trade.tradeCode})"
                )
            }.onFailure { err ->
                _toastMessage.tryEmit(
                    if (err.message?.contains("INSUFFICIENT_BALANCE") == true) "Insufficient demo balance"
                    else err.localizedMessage ?: "Failed to place trade"
                )
            }
        }
    }

    fun resetDemoBalance() {
        viewModelScope.launch {
            repository.resetDemoWallet()
                .onSuccess { _toastMessage.tryEmit(if (_language.value == AppLanguage.BN) "ডেমো ব্যালেন্স ৳১০,০০০ এ রিসেট হয়েছে" else "Demo balance reset to ৳10,000") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Reset failed") }
        }
    }

    fun depositVirtualCredits(amount: Double) {
        viewModelScope.launch {
            repository.depositVirtualDemoCredits(amount)
                .onSuccess { _toastMessage.tryEmit("+${formatBdt(amount)} virtual demo credits added") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Deposit failed") }
        }
    }

    fun applyReferral(code: String) {
        viewModelScope.launch {
            repository.applyReferralCode(code)
                .onSuccess { _toastMessage.tryEmit("Referral code saved") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Invalid referral code") }
        }
    }

    fun joinTournament(tournament: Tournament) {
        val profile = traderProfile.value
        viewModelScope.launch {
            repository.joinTournament(
                tournament = tournament,
                displayName = profile?.displayName ?: currentUser.displayName ?: "Nova Trader",
                photoUrl = currentUser.photoUrl?.toString().orEmpty(),
                currentScore = profile?.netProfit ?: 0.0,
                totalTrades = profile?.totalTrades ?: 0L,
            ).onSuccess {
                _toastMessage.tryEmit(if (_language.value == AppLanguage.BN) "টুর্নামেন্টে নিবন্ধন সফল" else "Joined ${tournament.title}")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "Failed to join tournament")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    // Admin actions
    fun adminUpdateAsset(assetId: String, payoutPct: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAssetPayout(assetId, payoutPct, enabled)
                .onSuccess { _toastMessage.tryEmit("Asset updated ($payoutPct%)") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Admin permission required") }
        }
    }

    fun adminToggleSuspendUser(targetUid: String, suspend: Boolean) {
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspend)
                .onSuccess { _toastMessage.tryEmit(if (suspend) "Account suspended" else "Account reactivated") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun adminSaveSettings(
        minDurationSeconds: Long,
        serviceFeePct: Double,
        subscriptionRevenueBdt: Double,
        adRevenueBdt: Double,
        sponsorshipRevenueBdt: Double,
    ) {
        viewModelScope.launch {
            repository.updateAdminSettings(
                minDurationSeconds = minDurationSeconds,
                serviceFeePct = serviceFeePct,
                subscriptionRevenueBdt = subscriptionRevenueBdt,
                adRevenueBdt = adRevenueBdt,
                sponsorshipRevenueBdt = sponsorshipRevenueBdt,
            ).onSuccess {
                _toastMessage.tryEmit("Settings & transparent revenue saved")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "Failed to save settings")
            }
        }
    }

    fun adminCreateTournament(title: String, titleBn: String, period: String, prizeCredits: Double) {
        viewModelScope.launch {
            repository.createDemoTournament(title, titleBn, period, prizeCredits)
                .onSuccess { _toastMessage.tryEmit("Demo tournament published") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Failed to create tournament") }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.safeCatch(tag: String): kotlinx.coroutines.flow.Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w("NovaVM:$tag", "Stream error: ${root.message}")
            _firestoreError.value = root.localizedMessage
        }

    fun dismissError() {
        _firestoreError.value = null
    }
}
