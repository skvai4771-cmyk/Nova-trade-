package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "skvai4771@gmail.com"
const val DEFAULT_DEMO_BALANCE = 10000.0
const val MIN_TRADE_DURATION_SEC = 5

enum class Timeframe(val label: String, val binanceInterval: String, val seconds: Int) {
    M1("1m", "1m", 60),
    M5("5m", "5m", 300),
    M15("15m", "15m", 900),
    M30("30m", "30m", 1800),
    H1("1h", "1h", 3600),
}

enum class LeaderboardPeriod(val key: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    ALL_TIME("ALL_TIME"),
}

data class Candle(
    val timeMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double = 0.0,
)

data class MarketFeedState(
    val symbol: String,
    val price: Double,
    val prevPrice: Double,
    val changePct24h: Double,
    val marketMode: String, // "LIVE_CRYPTO" or "DEMO_FEED"
    val sourceLabel: String,
    val lastUpdatedMs: Long,
    val candles: List<Candle>,
    val isLiveConnected: Boolean,
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val role: String = "trader",
    val status: String = "active",
    val referralCode: String = "",
    val referredBy: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TraderProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val totalTrades: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val winRate: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalLoss: Double = 0.0,
    val netProfit: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val demoBalance: Double = DEFAULT_DEMO_BALANCE,
    val demoDepositedTotal: Double = DEFAULT_DEMO_BALANCE,
    val demoResetCount: Long = 0L,
    val realBalance: Double = 0.0,
    val realTradingEnabled: Boolean = false,
    val currency: String = "BDT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val walletType: String = "DEMO",
    val txType: String = "DEMO_RESET",
    val amount: Double = 0.0,
    val status: String = "COMPLETED",
    val note: String = "",
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Trade(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tradeCode: String = "",
    val assetSymbol: String = "",
    val direction: String = "BUY",
    val amount: Double = 0.0,
    val payoutPct: Long = 85L,
    val entryPrice: Double = 0.0,
    val exitPrice: Double = 0.0,
    val durationSeconds: Long = 15L,
    val openedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val status: String = "OPEN",
    val result: String = "PENDING",
    val profitLoss: Double = 0.0,
    val marketMode: String = "DEMO_FEED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TradeHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tradeCode: String = "",
    val assetSymbol: String = "",
    val direction: String = "BUY",
    val amount: Double = 0.0,
    val payoutPct: Long = 85L,
    val entryPrice: Double = 0.0,
    val exitPrice: Double = 0.0,
    val durationSeconds: Long = 15L,
    val result: String = "WIN",
    val profitLoss: Double = 0.0,
    val marketMode: String = "DEMO_FEED",
    val openedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val period: String = "ALL_TIME",
    val netProfit: Double = 0.0,
    val winRate: Double = 0.0,
    val totalTrades: Long = 0L,
    val wins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleBn: String = "",
    val period: String = "DAILY",
    val prizeCredits: Double = 25000.0,
    val entryCredits: Double = 0.0,
    val status: String = "ACTIVE",
    val realMoneyEnabled: Boolean = false,
    val startsAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TournamentEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val score: Double = 0.0,
    val tradesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val titleBn: String = "",
    val message: String = "",
    val messageBn: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TradingAsset(
    @DocumentId val id: String = "",
    val symbol: String = "",
    val name: String = "",
    val category: String = "FOREX",
    val payoutPct: Long = 85L,
    val enabled: Boolean = true,
    val feedSource: String = "DEMO_FEED",
    val minAmount: Double = 50.0,
    val maxAmount: Double = 50000.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val realTradingEnabled: Boolean = false,
    val minDurationSeconds: Long = 5L,
    val defaultDemoBalance: Double = DEFAULT_DEMO_BALANCE,
    val serviceFeePct: Double = 0.0,
    val subscriptionRevenueBdt: Double = 0.0,
    val adRevenueBdt: Double = 0.0,
    val sponsorshipRevenueBdt: Double = 0.0,
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

val DEFAULT_ASSETS = listOf(
    TradingAsset(
        id = "EURUSD", symbol = "EUR/USD", name = "Euro / US Dollar",
        category = "FOREX", payoutPct = 87L, enabled = true, feedSource = "DEMO_FEED",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
    TradingAsset(
        id = "GBPUSD", symbol = "GBP/USD", name = "British Pound / US Dollar",
        category = "FOREX", payoutPct = 84L, enabled = true, feedSource = "DEMO_FEED",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
    TradingAsset(
        id = "USDJPY", symbol = "USD/JPY", name = "US Dollar / Japanese Yen",
        category = "FOREX", payoutPct = 82L, enabled = true, feedSource = "DEMO_FEED",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
    TradingAsset(
        id = "EURGBP", symbol = "EUR/GBP", name = "Euro / British Pound",
        category = "FOREX", payoutPct = 80L, enabled = true, feedSource = "DEMO_FEED",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
    TradingAsset(
        id = "BTCUSD", symbol = "BTC/USD", name = "Bitcoin / US Dollar",
        category = "CRYPTO", payoutPct = 90L, enabled = true, feedSource = "LIVE_CRYPTO",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
    TradingAsset(
        id = "ETHUSD", symbol = "ETH/USD", name = "Ethereum / US Dollar",
        category = "CRYPTO", payoutPct = 88L, enabled = true, feedSource = "LIVE_CRYPTO",
        minAmount = 50.0, maxAmount = 50000.0,
    ),
)
