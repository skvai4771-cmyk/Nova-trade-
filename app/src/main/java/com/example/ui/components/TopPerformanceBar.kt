package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.formatBdt
import com.example.core.stringsFor
import com.example.data.model.TraderProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaGreenContainer
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaPanelElevated
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.bodyFontFor
import java.util.Locale

@Composable
fun TopPerformanceBar(
    language: AppLanguage,
    demoBalance: Double,
    profile: TraderProfile?,
    currentRank: Int?,
    unreadNotifications: Int,
    onToggleLanguage: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)

    val income = profile?.totalIncome ?: 0.0
    val loss = profile?.totalLoss ?: 0.0
    val net = profile?.netProfit ?: 0.0
    val trades = profile?.totalTrades ?: 0L
    val winRate = profile?.winRate ?: 0.0

    Surface(
        color = NovaBgDeep,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            // Primary header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Brand
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = NovaGreenContainer,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NovaGreen.copy(alpha = 0.4f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CandlestickChart,
                            contentDescription = "NOVA TRADE",
                            tint = NovaGreen,
                            modifier = Modifier.padding(6.dp).size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "NOVA",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NovaText,
                            letterSpacing = 1.sp,
                            lineHeight = 14.sp,
                        )
                        Text(
                            text = "DEMO",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = NovaGold,
                            letterSpacing = 1.sp,
                            lineHeight = 10.sp,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Demo balance pill
                    Surface(
                        color = NovaPanel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenWallet)
                            .testTag("top_wallet_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "Demo Balance",
                                tint = NovaGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = formatBdt(demoBalance),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = NovaText,
                            )
                        }
                    }

                    // Language chip
                    Surface(
                        color = NovaPanelElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NovaBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleLanguage)
                            .testTag("top_language_toggle"),
                    ) {
                        Text(
                            text = if (isBn) "EN" else "বাং",
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = NovaGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }

                    // Notification bell
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("top_notifications_button"),
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = NovaText,
                                modifier = Modifier.size(20.dp),
                            )
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .background(NovaRed, CircleShape),
                                )
                            }
                        }
                    }
                }
            }

            // Sticky performance metrics strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NovaPanel.copy(alpha = 0.75f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetricItem(strings.totalIncome, formatBdt(income), NovaGreen, isBn)
                MetricDivider()
                MetricItem(strings.totalLoss, formatBdt(loss), NovaRed, isBn)
                MetricDivider()
                MetricItem(
                    strings.netPnl,
                    formatBdt(net, signed = true),
                    when {
                        net > 0 -> NovaGreen
                        net < 0 -> NovaRed
                        else -> NovaText
                    },
                    isBn,
                )
                MetricDivider()
                MetricItem(strings.totalTrades, trades.toString(), NovaText, isBn)
                MetricDivider()
                MetricItem(
                    strings.winRate,
                    String.format(Locale.US, "%.1f%%", winRate),
                    if (winRate >= 50.0) NovaGreen else NovaGold,
                    isBn,
                )
                MetricDivider()
                MetricItem(
                    strings.rank,
                    if (currentRank != null && currentRank > 0) "#$currentRank" else "—",
                    NovaGold,
                    isBn,
                )
            }
            HorizontalDivider(color = NovaBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String, valueColor: Color, isBn: Boolean) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = bodyFontFor(isBn),
            fontSize = 9.sp,
            color = NovaTextMuted,
            letterSpacing = 0.4.sp,
            lineHeight = 11.sp,
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = valueColor,
            lineHeight = 14.sp,
        )
    }
}

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(NovaBorder),
    )
}
