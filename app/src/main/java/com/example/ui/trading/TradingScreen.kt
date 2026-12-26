package com.example.ui.trading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.formatAssetPrice
import com.example.core.formatBdt
import com.example.core.formatCountdownMmSs
import com.example.core.stringsFor
import com.example.data.model.MarketFeedState
import com.example.data.model.Timeframe
import com.example.data.model.Trade
import com.example.data.model.TradeHistory
import com.example.data.model.TradingAsset
import com.example.ui.components.CandlestickChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaGreenContainer
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaPanelElevated
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaRedContainer
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.bodyFontFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TradingScreen(
    language: AppLanguage,
    assets: List<TradingAsset>,
    selectedSymbol: String,
    selectedTimeframe: Timeframe,
    marketFeed: MarketFeedState?,
    marketPrices: Map<String, Double>,
    investmentAmount: Double,
    durationSeconds: Long,
    minDurationSeconds: Long,
    isPlacingTrade: Boolean,
    openTrades: List<Trade>,
    tradeHistory: List<TradeHistory>,
    nowMs: Long,
    onSelectAsset: (String) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onSetAmount: (Double) -> Unit,
    onSetDuration: (Long) -> Unit,
    onPlaceTrade: (String) -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)

    val enabledAssets = remember(assets) { assets.filter { it.enabled }.ifEmpty { assets } }
    val activeAsset = remember(enabledAssets, selectedSymbol) {
        enabledAssets.find { it.symbol == selectedSymbol } ?: enabledAssets.first()
    }

    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var showCustomAmountDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) } // 0 = Active, 1 = History

    val currentPrice = marketFeed?.price ?: 0.0
    val deltaPct = marketFeed?.changePct24h ?: 0.0
    val isLive = marketFeed?.isLiveConnected == true
    val estReturn = investmentAmount * (1.0 + activeAsset.payoutPct / 100.0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Asset Selector Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                enabledAssets.forEach { asset ->
                    val selected = asset.symbol == selectedSymbol
                    Surface(
                        color = if (selected) NovaPanelElevated else NovaPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) NovaGold else NovaBorder,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectAsset(asset.symbol) }
                            .testTag("asset_chip_${asset.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        if (asset.feedSource == "LIVE_CRYPTO") NovaGreen else NovaGold,
                                        CircleShape,
                                    ),
                            )
                            Spacer(Modifier.width(7.dp))
                            Column {
                                Text(
                                    text = asset.symbol,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (selected) NovaText else NovaTextSecondary,
                                )
                                Text(
                                    text = "${asset.payoutPct}% ${strings.payout}",
                                    fontFamily = bodyFont,
                                    fontSize = 10.sp,
                                    color = NovaGreen,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Price Header + Market Status + Timeframes
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NovaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeAsset.symbol,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = NovaText,
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (isLive) NovaGreenContainer else NovaGoldContainer,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isLive) NovaGreen.copy(alpha = 0.5f) else NovaGold.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Text(
                                        text = if (isLive) strings.liveCryptoFeed else strings.demoFeed,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = if (isLive) NovaGreen else NovaGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = if (currentPrice > 0) formatAssetPrice(currentPrice, activeAsset.symbol) else "—",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = NovaText,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = String.format(Locale.US, "%+.2f%%", deltaPct),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (deltaPct >= 0) NovaGreen else NovaRed,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                        }

                        // Payout badge
                        Surface(
                            color = NovaGreenContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NovaGreen.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "${activeAsset.payoutPct}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = NovaGreen,
                                )
                                Text(
                                    text = strings.payout.uppercase(Locale.US),
                                    fontFamily = bodyFont,
                                    fontSize = 9.sp,
                                    color = NovaGreen,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Timeframe selector + Market Open status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Timeframe.entries.forEach { tf ->
                                val active = tf == selectedTimeframe
                                Surface(
                                    color = if (active) NovaGoldContainer else NovaBgDeep,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) NovaGold else NovaBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSelectTimeframe(tf) }
                                        .testTag("tf_${tf.label}"),
                                ) {
                                    Text(
                                        text = tf.label,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (active) NovaGold else NovaTextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(NovaGreen, CircleShape),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.marketOpen,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NovaTextMuted,
                            )
                        }
                    }
                }
            }
        }

        // Interactive Candlestick Chart
        item {
            CandlestickChart(
                symbol = activeAsset.symbol,
                candles = marketFeed?.candles.orEmpty(),
                currentPrice = currentPrice,
                activeTrades = openTrades,
                isLiveConnected = isLive,
                sourceLabel = marketFeed?.sourceLabel ?: "Connecting…",
                modifier = Modifier.height(270.dp),
            )
        }

        // Trade Execution Control Deck
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NovaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Investment Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Amount selector box
                        Surface(
                            color = NovaBgDeep,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NovaBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = strings.investment.uppercase(Locale.US),
                                    fontFamily = bodyFont,
                                    fontSize = 10.sp,
                                    color = NovaTextMuted,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { onSetAmount(investmentAmount - 100.0) },
                                        modifier = Modifier.testTag("amount_minus"),
                                    ) {
                                        Icon(Icons.Rounded.Remove, "Decrease stake", tint = NovaText, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = formatBdt(investmentAmount).removeSuffix(".00"),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = NovaText,
                                        modifier = Modifier.clickable { showCustomAmountDialog = true },
                                    )
                                    IconButton(
                                        onClick = { onSetAmount(investmentAmount + 100.0) },
                                        modifier = Modifier.testTag("amount_plus"),
                                    ) {
                                        Icon(Icons.Rounded.Add, "Increase stake", tint = NovaText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Duration selector box
                        Surface(
                            color = NovaBgDeep,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NovaBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showCustomDurationDialog = true }
                                .testTag("duration_box"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, null, tint = NovaGold, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.expiration.uppercase(Locale.US),
                                        fontFamily = bodyFont,
                                        fontSize = 10.sp,
                                        color = NovaTextMuted,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (durationSeconds >= 60 && durationSeconds % 60 == 0L) {
                                        "${durationSeconds / 60}m (${formatCountdownMmSs(durationSeconds)})"
                                    } else {
                                        "${durationSeconds}s (${formatCountdownMmSs(durationSeconds)})"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = NovaGold,
                                )
                            }
                        }
                    }

                    // Quick amount chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(100.0, 250.0, 500.0, 1000.0, 2500.0, 5000.0).forEach { preset ->
                            val selected = investmentAmount == preset
                            Surface(
                                color = if (selected) NovaPanelHighlightOrElevated() else NovaBgDeep,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) NovaGreen else NovaBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSetAmount(preset) },
                            ) {
                                Text(
                                    text = "৳${preset.toInt()}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = if (selected) NovaGreen else NovaTextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Quick duration chips (min 5 seconds!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(5L to "5s", 15L to "15s", 30L to "30s", 60L to "1m", 300L to "5m").forEach { (sec, label) ->
                            val selected = durationSeconds == sec
                            Surface(
                                color = if (selected) NovaGoldContainer else NovaBgDeep,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) NovaGold else NovaBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSetDuration(sec) }
                                    .testTag("dur_$label"),
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selected) NovaGold else NovaTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Surface(
                            color = NovaBgDeep,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NovaBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showCustomDurationDialog = true }
                                .testTag("dur_custom"),
                        ) {
                            Text(
                                text = strings.customDuration,
                                fontFamily = bodyFont,
                                fontSize = 11.sp,
                                color = NovaTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Estimated Return row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.potentialReturn,
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            color = NovaTextSecondary,
                        )
                        Text(
                            text = "${formatBdt(estReturn)} (+${activeAsset.payoutPct}%)",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = NovaGreen,
                        )
                    }

                    // BUY / SELL Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onPlaceTrade("BUY") },
                            enabled = !isPlacingTrade && currentPrice > 0.0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaGreen,
                                contentColor = NovaBgDeep,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("buy_trade_button"),
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.buyUp,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                        Button(
                            onClick = { onPlaceTrade("SELL") },
                            enabled = !isPlacingTrade && currentPrice > 0.0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaRed,
                                contentColor = NovaText,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("sell_trade_button"),
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.sellDown,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                    }

                    // Demo transparency note
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = NovaTextMuted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.demoModeNote,
                            fontFamily = bodyFont,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = NovaTextMuted,
                        )
                    }
                }
            }
        }

        // Active Trades vs History Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TabChip(
                    label = "${strings.pendingTrades} (${openTrades.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f).testTag("tab_active_trades"),
                )
                TabChip(
                    label = "${strings.tradeHistory} (${tradeHistory.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f).testTag("tab_trade_history"),
                )
            }
        }

        if (selectedTab == 0) {
            if (openTrades.isEmpty()) {
                item {
                    EmptyTradeBox(strings.noPendingTrades, isBn)
                }
            } else {
                items(openTrades, key = { it.id }) { trade ->
                    val livePx = marketPrices[trade.assetSymbol] ?: trade.entryPrice
                    ActiveTradeCard(
                        trade = trade,
                        currentPrice = livePx,
                        nowMs = nowMs,
                        isBn = isBn,
                    )
                }
            }
        } else {
            if (tradeHistory.isEmpty()) {
                item {
                    EmptyTradeBox(strings.noTradeHistory, isBn)
                }
            } else {
                items(tradeHistory, key = { it.id }) { history ->
                    TradeHistoryCard(history, isBn)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCustomDurationDialog) {
        CustomDurationDialog(
            currentSeconds = durationSeconds,
            minSeconds = minDurationSeconds,
            isBn = isBn,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { secs ->
                onSetDuration(secs)
                showCustomDurationDialog = false
            },
        )
    }

    if (showCustomAmountDialog) {
        CustomAmountDialog(
            currentAmount = investmentAmount,
            isBn = isBn,
            onDismiss = { showCustomAmountDialog = false },
            onConfirm = { amt ->
                onSetAmount(amt)
                showCustomAmountDialog = false
            },
        )
    }
}

@Composable
private fun NovaPanelHighlightOrElevated(): Color = NovaPanelElevated

@Composable
private fun TabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) NovaPanelElevated else NovaPanel,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) NovaGold else NovaBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (selected) NovaGold else NovaTextSecondary,
            )
        }
    }
}

@Composable
private fun ActiveTradeCard(
    trade: Trade,
    currentPrice: Double,
    nowMs: Long,
    isBn: Boolean,
) {
    val bodyFont = bodyFontFor(isBn)
    val remainingSec = ((trade.expiresAtMs - nowMs) / 1000L).coerceAtLeast(0L)
    val isBuy = trade.direction == "BUY"
    val currentlyWinning = if (isBuy) currentPrice > trade.entryPrice else currentPrice < trade.entryPrice
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Surface(
        color = NovaPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (currentlyWinning) NovaGreen.copy(alpha = 0.55f) else NovaRed.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isBuy) NovaGreenContainer else NovaRedContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = if (isBuy) "▲ BUY" else "▼ SELL",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isBuy) NovaGreen else NovaRed,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = trade.assetSymbol,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = NovaText,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = trade.tradeCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = NovaTextMuted,
                    )
                }

                // Live countdown MM:SS badge
                Surface(
                    color = NovaGoldContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = NovaGold, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCountdownMmSs(remainingSec),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NovaGold,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Stake: ${formatBdt(trade.amount)} • ${trade.payoutPct}%",
                    fontFamily = bodyFont,
                    fontSize = 11.sp,
                    color = NovaTextSecondary,
                )
                Text(
                    text = "Entry ${formatAssetPrice(trade.entryPrice, trade.assetSymbol)} → ${formatAssetPrice(currentPrice, trade.assetSymbol)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (currentlyWinning) NovaGreen else NovaRed,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Opened ${timeFmt.format(Date(trade.openedAtMs))} • Exp ${timeFmt.format(Date(trade.expiresAtMs))}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = NovaTextMuted,
                )
                Text(
                    text = if (currentlyWinning) "ITM (+${formatBdt(trade.amount * trade.payoutPct / 100.0)})" else "OTM",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (currentlyWinning) NovaGreen else NovaRed,
                )
            }
        }
    }
}

@Composable
private fun TradeHistoryCard(history: TradeHistory, isBn: Boolean) {
    val bodyFont = bodyFontFor(isBn)
    val isWin = history.result == "WIN"
    val isTie = history.result == "TIE"
    val badgeColor = when {
        isWin -> NovaGreen
        isTie -> NovaGold
        else -> NovaRed
    }
    val timeFmt = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.US) }

    Surface(
        color = NovaPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NovaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${history.assetSymbol} • ${history.direction}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = NovaText,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = history.tradeCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = NovaTextMuted,
                    )
                }
                Text(
                    text = "${formatAssetPrice(history.entryPrice, history.assetSymbol)} → ${formatAssetPrice(history.exitPrice, history.assetSymbol)} (${history.durationSeconds}s)",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = NovaTextSecondary,
                )
                Text(
                    text = "${timeFmt.format(Date(history.openedAtMs))} • ${if (history.marketMode == "LIVE_CRYPTO") "LIVE" else "DEMO"}",
                    fontFamily = bodyFont,
                    fontSize = 9.sp,
                    color = NovaTextMuted,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = history.result,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatBdt(history.profitLoss, signed = true),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = badgeColor,
                )
            }
        }
    }
}

@Composable
private fun EmptyTradeBox(message: String, isBn: Boolean) {
    Surface(
        color = NovaPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NovaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.History, null, tint = NovaTextMuted, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                fontFamily = bodyFontFor(isBn),
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
    }
}

@Composable
private fun CustomDurationDialog(
    currentSeconds: Long,
    minSeconds: Long,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var text by remember { mutableStateOf(currentSeconds.toString()) }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaPanel,
        title = {
            Text(
                text = if (isBn) "কাস্টম সময়সীমা (সেকেন্ড)" else "Custom Expiration (seconds)",
                color = NovaText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit); err = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Min ${minSeconds}s – Max 3600s") },
                    singleLine = true,
                )
                if (err != null) {
                    Text(err.orEmpty(), color = NovaRed, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = text.toLongOrNull()
                if (value == null || value < minSeconds || value > 3600L) {
                    err = "Enter between $minSeconds and 3600 seconds"
                } else {
                    onConfirm(value)
                }
            }) {
                Text("Confirm", color = NovaGreen)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel", color = NovaTextSecondary) }
        },
    )
}

@Composable
private fun CustomAmountDialog(
    currentAmount: Double,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var text by remember { mutableStateOf(currentAmount.toInt().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaPanel,
        title = {
            Text(
                text = if (isBn) "বিনিয়োগের পরিমাণ (৳)" else "Stake Amount (৳)",
                color = NovaText,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("৳10 – ৳50,000") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val value = text.toDoubleOrNull() ?: 100.0
                onConfirm(value.coerceIn(10.0, 50000.0))
            }) {
                Text("Confirm", color = NovaGreen)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel", color = NovaTextSecondary) }
        },
    )
}
