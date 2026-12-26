package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AdminSettings
import com.example.data.model.AuditLog
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DEFAULT_ASSETS
import com.example.data.model.DEFAULT_DEMO_BALANCE
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.NotificationItem
import com.example.data.model.Tournament
import com.example.data.model.TournamentEntry
import com.example.data.model.Trade
import com.example.data.model.TradeHistory
import com.example.data.model.TraderProfile
import com.example.data.model.TradingAsset
import com.example.data.model.UserAccount
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

class NovaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isVerifiedAdmin(user: FirebaseUser?): Boolean =
        user != null && user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Boolean> {
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val profileRef = db.collection("profiles").document(uid)
            val walletRef = db.collection("wallets").document(uid)

            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Nova Trader").take(60)
            val photoUrl = user.photoUrl?.toString()?.take(500) ?: ""
            val email = user.email?.take(254) ?: ""
            val referralCode = ("NOVA" + uid.take(6).uppercase(Locale.US)).take(16)

            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "role" to "trader",
                    "status" to "active",
                    "referralCode" to referralCode,
                    "preferredLanguage" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != "" || it is String }
                userRef.set(payload).await()
            }

            if (!profileRef.get().await().exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "totalTrades" to 0L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "winRate" to 0.0,
                    "totalIncome" to 0.0,
                    "totalLoss" to 0.0,
                    "netProfit" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            }

            if (!walletRef.get().await().exists()) {
                val walletPayload = mapOf(
                    "userId" to uid,
                    "demoBalance" to DEFAULT_DEMO_BALANCE,
                    "demoDepositedTotal" to DEFAULT_DEMO_BALANCE,
                    "demoResetCount" to 0L,
                    "realBalance" to 0.0,
                    "realTradingEnabled" to false,
                    "currency" to "BDT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                walletRef.set(walletPayload).await()

                writeWelcomeNotification(uid)
            }

            val adminFlag = isVerifiedAdmin(user) || try {
                db.collection("admins").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }

            if (adminFlag) {
                seedAdminDefaultsIfEmpty(uid)
            }

            Result.success(adminFlag)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun writeWelcomeNotification(uid: String) {
        val docRef = db.collection("notifications").document()
        val payload = mapOf(
            "userId" to uid,
            "title" to "Welcome to NOVA TRADE",
            "titleBn" to "নোভা ট্রেড-এ স্বাগতম",
            "message" to "Your ৳10,000 demo wallet is ready. Real-money trading remains disabled pending regulatory review.",
            "messageBn" to "আপনার ৳১০,০০০ ডেমো ওয়ালেট প্রস্তুত। আইনি অনুমোদন না হওয়া পর্যন্ত রিয়েল ট্রেডিং বন্ধ আছে।",
            "category" to "SYSTEM",
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
    }

    private suspend fun seedAdminDefaultsIfEmpty(adminUid: String) {
        try {
            val settingsRef = db.collection("admin_settings").document("global")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "realTradingEnabled" to false,
                        "minDurationSeconds" to 5L,
                        "defaultDemoBalance" to DEFAULT_DEMO_BALANCE,
                        "serviceFeePct" to 0.0,
                        "subscriptionRevenueBdt" to 0.0,
                        "adRevenueBdt" to 0.0,
                        "sponsorshipRevenueBdt" to 0.0,
                        "maintenanceMode" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val assetsSnap = db.collection("assets").limit(1).get().await()
            if (assetsSnap.isEmpty) {
                DEFAULT_ASSETS.forEach { asset ->
                    db.collection("assets").document(asset.id).set(
                        mapOf(
                            "symbol" to asset.symbol,
                            "name" to asset.name,
                            "category" to asset.category,
                            "payoutPct" to asset.payoutPct,
                            "enabled" to asset.enabled,
                            "feedSource" to asset.feedSource,
                            "minAmount" to asset.minAmount,
                            "maxAmount" to asset.maxAmount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            val tournamentsSnap = db.collection("tournaments").limit(1).get().await()
            if (tournamentsSnap.isEmpty) {
                val now = System.currentTimeMillis()
                val dayMs = 24 * 60 * 60 * 1000L
                val seeds = listOf(
                    Triple("daily_sprint", "Daily Sprint Cup" to "দৈনিক স্প্রিন্ট কাপ", "DAILY" to 25000.0),
                    Triple("weekly_masters", "Weekly Masters Arena" to "সাপ্তাহিক মাস্টার্স এরিনা", "WEEKLY" to 100000.0),
                    Triple("monthly_championship", "Monthly Nova Championship" to "মাসিক নোভা চ্যাম্পিয়নশিপ", "MONTHLY" to 250000.0),
                )
                seeds.forEachIndexed { idx, (id, titles, meta) ->
                    val duration = when (meta.first) {
                        "DAILY" -> dayMs
                        "WEEKLY" -> 7 * dayMs
                        else -> 30 * dayMs
                    }
                    db.collection("tournaments").document(id).set(
                        mapOf(
                            "title" to titles.first,
                            "titleBn" to titles.second,
                            "period" to meta.first,
                            "prizeCredits" to meta.second,
                            "entryCredits" to (idx * 0.0),
                            "status" to "ACTIVE",
                            "realMoneyEnabled" to false,
                            "startsAtMs" to now,
                            "endsAtMs" to (now + duration),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                appendAuditLog(adminUid, "SEED_DEFAULTS", "SYSTEM", "global", "Initialized assets, settings, and demo tournaments.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/global")
        }
    }

    // --- REALTIME STREAMS ---

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid).snapshots()
            .map { it.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeProfile(uid: String): Flow<TraderProfile?> =
        db.collection("profiles").document(uid).snapshots()
            .map { it.toObject(TraderProfile::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeWallet(uid: String): Flow<Wallet?> =
        db.collection("wallets").document(uid).snapshots()
            .map { it.toObject(Wallet::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeTransactions(uid: String): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeOpenTrades(uid: String): Flow<List<Trade>> =
        db.collection("trades")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Trade::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "OPEN" }
                    .sortedBy { it.expiresAtMs }
            }

    fun observeTradeHistory(uid: String): Flow<List<TradeHistory>> =
        db.collection("trade_history")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TradeHistory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.openedAtMs }
            }

    fun observeLeaderboard(period: LeaderboardPeriod): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("period", period.key)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.netProfit }
                    .take(10)
            }

    fun observeAssets(): Flow<List<TradingAsset>> =
        db.collection("assets").snapshots()
            .map { snap ->
                val list = snap.toObjects(TradingAsset::class.java, ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) DEFAULT_ASSETS else list.sortedBy { it.category + it.symbol }
            }

    fun observeTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments").snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.period }
            }

    fun observeTournamentEntries(tournamentId: String): Flow<List<TournamentEntry>> =
        db.collection("tournaments").document(tournamentId).collection("entries").snapshots()
            .map { snap ->
                snap.toObjects(TournamentEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.score }
                    .take(10)
            }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAdminSettings(): Flow<AdminSettings?> =
        db.collection("admin_settings").document("global").snapshots()
            .map { it.toObject(AdminSettings::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeAllUsersForAdmin(): Flow<List<UserAccount>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeAllWalletsForAdmin(): Flow<List<Wallet>> =
        db.collection("wallets").snapshots()
            .map { it.toObjects(Wallet::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeAllTradesForAdmin(): Flow<List<Trade>> =
        db.collection("trades").snapshots()
            .map { it.toObjects(Trade::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { it.toObjects(AuditLog::class.java, ServerTimestampBehavior.ESTIMATE) }

    // --- TRADING ENGINE MUTATIONS ---

    suspend fun placeDemoTrade(
        asset: TradingAsset,
        direction: String,
        amount: Double,
        durationSeconds: Long,
        entryPrice: Double,
        marketMode: String,
    ): Result<Trade> {
        val safeUid = auth.currentUser?.uid ?: "unauthenticated"
        val tradeRef = db.collection("trades").document()
        return try {
            val uid = requireUserId()
            require(direction == "BUY" || direction == "SELL") { "Invalid direction" }
            require(amount in 10.0..50000.0) { "Stake must be between ৳10 and ৳50,000" }
            require(durationSeconds in 5L..3600L) { "Minimum trade duration is 5 seconds" }
            require(entryPrice > 0.0) { "Invalid entry price" }

            val nowMs = System.currentTimeMillis()
            val expiresAtMs = nowMs + durationSeconds * 1000L
            val tradeCode = "NV-" + tradeRef.id.take(6).uppercase(Locale.US)
            val walletRef = db.collection("wallets").document(uid)
            val txRef = db.collection("transactions").document()

            db.runTransaction { txn ->
                val walletSnap = txn.get(walletRef)
                val currentBalance = walletSnap.getDouble("demoBalance") ?: 0.0
                check(currentBalance >= amount) { "INSUFFICIENT_BALANCE" }
                val newBalance = (currentBalance - amount).round2()
                txn.update(
                    walletRef,
                    mapOf(
                        "demoBalance" to newBalance,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                txn.set(
                    tradeRef,
                    mapOf(
                        "userId" to uid,
                        "tradeCode" to tradeCode,
                        "assetSymbol" to asset.symbol,
                        "direction" to direction,
                        "amount" to amount,
                        "payoutPct" to asset.payoutPct,
                        "entryPrice" to entryPrice,
                        "exitPrice" to 0.0,
                        "durationSeconds" to durationSeconds,
                        "openedAtMs" to nowMs,
                        "expiresAtMs" to expiresAtMs,
                        "status" to "OPEN",
                        "result" to "PENDING",
                        "profitLoss" to 0.0,
                        "marketMode" to marketMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "walletType" to "DEMO",
                        "txType" to "TRADE_STAKE",
                        "amount" to -amount,
                        "status" to "COMPLETED",
                        "note" to "$direction ${asset.symbol} ($tradeCode)",
                        "idempotencyKey" to "stake_${tradeRef.id}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()

            Result.success(
                Trade(
                    id = tradeRef.id,
                    userId = uid,
                    tradeCode = tradeCode,
                    assetSymbol = asset.symbol,
                    direction = direction,
                    amount = amount,
                    payoutPct = asset.payoutPct,
                    entryPrice = entryPrice,
                    exitPrice = 0.0,
                    durationSeconds = durationSeconds,
                    openedAtMs = nowMs,
                    expiresAtMs = expiresAtMs,
                    status = "OPEN",
                    result = "PENDING",
                    profitLoss = 0.0,
                    marketMode = marketMode,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "trades/${tradeRef.id} ($safeUid)")
            Result.failure(e)
        }
    }

    suspend fun settleDemoTrade(
        trade: Trade,
        exitPrice: Double,
        displayName: String,
        photoUrl: String,
    ): Result<Pair<String, Double>> {
        val tradeId = trade.id
        return try {
            val uid = requireUserId()
            require(tradeId.isNotBlank()) { "Trade ID required" }
            require(exitPrice > 0.0) { "Exit price must be positive" }

            val isWin = when (trade.direction) {
                "BUY" -> exitPrice > trade.entryPrice
                "SELL" -> exitPrice < trade.entryPrice
                else -> false
            }
            val isTie = exitPrice == trade.entryPrice
            val result = when {
                isTie -> "TIE"
                isWin -> "WIN"
                else -> "LOSS"
            }
            val profit = when (result) {
                "WIN" -> (trade.amount * (trade.payoutPct / 100.0)).round2()
                "TIE" -> 0.0
                else -> -trade.amount.round2()
            }
            val creditBack = when (result) {
                "WIN" -> (trade.amount + profit).round2()
                "TIE" -> trade.amount.round2()
                else -> 0.0
            }

            val tradeRef = db.collection("trades").document(tradeId)
            val historyRef = db.collection("trade_history").document(tradeId)
            val walletRef = db.collection("wallets").document(uid)
            val profileRef = db.collection("profiles").document(uid)
            val txRef = db.collection("transactions").document()
            val notifRef = db.collection("notifications").document()

            var updatedProfileTotals: Triple<Double, Double, Pair<Long, Long>>? = null

            val didSettle = db.runTransaction { txn ->
                val tradeSnap = txn.get(tradeRef)
                if (tradeSnap.getString("status") != "OPEN") {
                    return@runTransaction false
                }
                val walletSnap = txn.get(walletRef)
                val profileSnap = txn.get(profileRef)

                val currentBalance = walletSnap.getDouble("demoBalance") ?: 0.0
                val newBalance = (currentBalance + creditBack).round2()

                val prevTotal = profileSnap.getLong("totalTrades") ?: 0L
                val prevWins = profileSnap.getLong("wins") ?: 0L
                val prevLosses = profileSnap.getLong("losses") ?: 0L
                val prevIncome = profileSnap.getDouble("totalIncome") ?: 0.0
                val prevLoss = profileSnap.getDouble("totalLoss") ?: 0.0

                val nextTotal = prevTotal + 1L
                val nextWins = prevWins + if (result == "WIN") 1L else 0L
                val nextLosses = prevLosses + if (result == "LOSS") 1L else 0L
                val nextIncome = (prevIncome + if (profit > 0) profit else 0.0).round2()
                val nextLoss = (prevLoss + if (profit < 0) -profit else 0.0).round2()
                val nextNet = (nextIncome - nextLoss).round2()
                val nextWinRate = if (nextTotal > 0L) ((nextWins.toDouble() / nextTotal) * 100.0).round2() else 0.0

                updatedProfileTotals = Triple(nextNet, nextWinRate, nextTotal to nextWins)

                txn.update(
                    tradeRef,
                    mapOf(
                        "exitPrice" to exitPrice,
                        "status" to "SETTLED",
                        "result" to result,
                        "profitLoss" to profit,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                txn.set(
                    historyRef,
                    mapOf(
                        "userId" to uid,
                        "tradeCode" to trade.tradeCode,
                        "assetSymbol" to trade.assetSymbol,
                        "direction" to trade.direction,
                        "amount" to trade.amount,
                        "payoutPct" to trade.payoutPct,
                        "entryPrice" to trade.entryPrice,
                        "exitPrice" to exitPrice,
                        "durationSeconds" to trade.durationSeconds,
                        "result" to result,
                        "profitLoss" to profit,
                        "marketMode" to trade.marketMode,
                        "openedAtMs" to trade.openedAtMs,
                        "expiresAtMs" to trade.expiresAtMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )

                if (creditBack > 0.0) {
                    txn.update(
                        walletRef,
                        mapOf(
                            "demoBalance" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "walletType" to "DEMO",
                            "txType" to "TRADE_PAYOUT",
                            "amount" to creditBack,
                            "status" to "COMPLETED",
                            "note" to "$result ${trade.assetSymbol} (${trade.tradeCode})",
                            "idempotencyKey" to "payout_$tradeId",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                txn.update(
                    profileRef,
                    mapOf(
                        "displayName" to displayName.take(60),
                        "photoUrl" to photoUrl.take(500),
                        "totalTrades" to nextTotal,
                        "wins" to nextWins,
                        "losses" to nextLosses,
                        "winRate" to nextWinRate,
                        "totalIncome" to nextIncome,
                        "totalLoss" to nextLoss,
                        "netProfit" to nextNet,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "${trade.assetSymbol} ${result}",
                        "titleBn" to "${trade.assetSymbol} ${if (result == "WIN") "জয়" else if (result == "LOSS") "ক্ষতি" else "ড্র"}",
                        "message" to "Trade ${trade.tradeCode} settled: ${if (profit >= 0) "+" else ""}৳$profit",
                        "messageBn" to "ট্রেড ${trade.tradeCode} সম্পন্ন: ${if (profit >= 0) "+" else ""}৳$profit",
                        "category" to "TRADE",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                true
            }.await()

            val totals = updatedProfileTotals
            if (didSettle && totals != null) {
                syncLeaderboardEntries(
                    uid = uid,
                    displayName = displayName.take(60),
                    photoUrl = photoUrl.take(500),
                    netProfit = totals.first,
                    winRate = totals.second,
                    totalTrades = totals.third.first,
                    wins = totals.third.second,
                )
            }

            Result.success(result to profit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "trades/$tradeId")
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntries(
        uid: String,
        displayName: String,
        photoUrl: String,
        netProfit: Double,
        winRate: Double,
        totalTrades: Long,
        wins: Long,
    ) {
        LeaderboardPeriod.entries.forEach { period ->
            try {
                val docId = "${period.key}_$uid"
                val ref = db.collection("leaderboard").document(docId)
                if (ref.get().await().exists()) {
                    ref.update(
                        mapOf(
                            "displayName" to displayName,
                            "photoUrl" to photoUrl,
                            "netProfit" to netProfit,
                            "winRate" to winRate,
                            "totalTrades" to totalTrades,
                            "wins" to wins,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to displayName,
                            "photoUrl" to photoUrl,
                            "period" to period.key,
                            "netProfit" to netProfit,
                            "winRate" to winRate,
                            "totalTrades" to totalTrades,
                            "wins" to wins,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "leaderboard/${period.key}_$uid")
            }
        }
    }

    // --- WALLET MUTATIONS ---

    suspend fun resetDemoWallet(): Result<Unit> = try {
        val uid = requireUserId()
        val walletRef = db.collection("wallets").document(uid)
        val txRef = db.collection("transactions").document()
        db.runTransaction { txn ->
            val snap = txn.get(walletRef)
            val prevResets = snap.getLong("demoResetCount") ?: 0L
            txn.update(
                walletRef,
                mapOf(
                    "demoBalance" to DEFAULT_DEMO_BALANCE,
                    "demoResetCount" to (prevResets + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            txn.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "walletType" to "DEMO",
                    "txType" to "DEMO_RESET",
                    "amount" to DEFAULT_DEMO_BALANCE,
                    "status" to "COMPLETED",
                    "note" to "Demo balance reset to ৳10,000",
                    "idempotencyKey" to "reset_${UUID.randomUUID()}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "wallets")
        Result.failure(e)
    }

    suspend fun depositVirtualDemoCredits(amount: Double): Result<Unit> = try {
        val uid = requireUserId()
        require(amount in 500.0..50000.0) { "Virtual deposit must be between ৳500 and ৳50,000" }
        val walletRef = db.collection("wallets").document(uid)
        val txRef = db.collection("transactions").document()
        db.runTransaction { txn ->
            val snap = txn.get(walletRef)
            val bal = snap.getDouble("demoBalance") ?: DEFAULT_DEMO_BALANCE
            val tot = snap.getDouble("demoDepositedTotal") ?: DEFAULT_DEMO_BALANCE
            txn.update(
                walletRef,
                mapOf(
                    "demoBalance" to (bal + amount).round2(),
                    "demoDepositedTotal" to (tot + amount).round2(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            txn.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "walletType" to "DEMO",
                    "txType" to "DEMO_DEPOSIT",
                    "amount" to amount,
                    "status" to "COMPLETED",
                    "note" to "Virtual demo credit top-up",
                    "idempotencyKey" to "dep_${UUID.randomUUID()}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "wallets")
        Result.failure(e)
    }

    // --- ACCOUNT, TOURNAMENTS, NOTIFICATIONS ---

    suspend fun updateLanguage(languageCode: String): Result<Unit> = try {
        val uid = requireUserId()
        require(languageCode == "en" || languageCode == "bn")
        db.collection("users").document(uid).update(
            mapOf(
                "preferredLanguage" to languageCode,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users")
        Result.failure(e)
    }

    suspend fun applyReferralCode(code: String): Result<Unit> = try {
        val uid = requireUserId()
        val clean = code.trim().uppercase(Locale.US).take(24)
        require(clean.length >= 4) { "Enter a valid referral code" }
        db.collection("users").document(uid).update(
            mapOf(
                "referredBy" to clean,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/referredBy")
        Result.failure(e)
    }

    suspend fun joinTournament(
        tournament: Tournament,
        displayName: String,
        photoUrl: String,
        currentScore: Double,
        totalTrades: Long,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val entryRef = db.collection("tournaments").document(tournament.id).collection("entries").document(uid)
        entryRef.set(
            mapOf(
                "userId" to uid,
                "displayName" to displayName.take(60),
                "photoUrl" to photoUrl.take(500),
                "score" to currentScore,
                "tradesCount" to totalTrades,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "tournaments/${tournament.id}/entries")
        Result.failure(e)
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(notifId).update(
            mapOf(
                "read" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
        Result.failure(e)
    }

    // --- ADMIN OPERATIONS (Guarded by Firestore rules & verified role) ---

    suspend fun updateAssetPayout(assetId: String, payoutPct: Long, enabled: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val safePayout = payoutPct.coerceIn(50L, 95L)
        db.collection("assets").document(assetId).update(
            mapOf(
                "payoutPct" to safePayout,
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        appendAuditLog(uid, "UPDATE_ASSET", "ASSET", assetId, "Set payout=$safePayout%, enabled=$enabled")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "assets/$assetId")
        Result.failure(e)
    }

    suspend fun setUserSuspended(targetUid: String, suspend: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val status = if (suspend) "suspended" else "active"
        db.collection("users").document(targetUid).update(
            mapOf(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        appendAuditLog(uid, "SET_USER_STATUS", "USER", targetUid, "Updated account status to $status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun updateAdminSettings(
        minDurationSeconds: Long,
        serviceFeePct: Double,
        subscriptionRevenueBdt: Double,
        adRevenueBdt: Double,
        sponsorshipRevenueBdt: Double,
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("admin_settings").document("global").update(
            mapOf(
                "minDurationSeconds" to minDurationSeconds.coerceIn(5L, 300L),
                "serviceFeePct" to serviceFeePct.coerceIn(0.0, 25.0),
                "subscriptionRevenueBdt" to subscriptionRevenueBdt.coerceAtLeast(0.0),
                "adRevenueBdt" to adRevenueBdt.coerceAtLeast(0.0),
                "sponsorshipRevenueBdt" to sponsorshipRevenueBdt.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        appendAuditLog(uid, "UPDATE_SETTINGS", "ADMIN_SETTINGS", "global", "Updated transparent revenue & min duration=$minDurationSeconds")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "admin_settings/global")
        Result.failure(e)
    }

    suspend fun createDemoTournament(
        title: String,
        titleBn: String,
        period: String,
        prizeCredits: Double,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("tournaments").document()
        val now = System.currentTimeMillis()
        val dayMs = 24 * 60 * 60 * 1000L
        val span = when (period) {
            "DAILY" -> dayMs
            "WEEKLY" -> 7 * dayMs
            else -> 30 * dayMs
        }
        ref.set(
            mapOf(
                "title" to title.trim().take(80),
                "titleBn" to titleBn.trim().ifBlank { title.trim() }.take(120),
                "period" to period,
                "prizeCredits" to prizeCredits.coerceAtLeast(0.0),
                "entryCredits" to 0.0,
                "status" to "ACTIVE",
                "realMoneyEnabled" to false,
                "startsAtMs" to now,
                "endsAtMs" to (now + span),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        appendAuditLog(uid, "CREATE_TOURNAMENT", "TOURNAMENT", ref.id, "Created $period tournament: $title")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "tournaments")
        Result.failure(e)
    }

    private suspend fun appendAuditLog(
        actorUid: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String,
    ) {
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to actorUid,
                "action" to action,
                "targetType" to targetType,
                "targetId" to targetId,
                "summary" to summary.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }
}

private fun Double.round2(): Double = (this * 100.0).roundToLong() / 100.0
