package com.example.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.formatBdt
import com.example.core.stringsFor
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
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
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.bodyFontFor
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WalletScreen(
    language: AppLanguage,
    wallet: Wallet?,
    transactions: List<WalletTransaction>,
    onResetDemo: () -> Unit,
    onDepositVirtual: (Double) -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        // Demo Wallet Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NovaGreen.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(NovaGreenContainer, NovaPanel)
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = NovaGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.demoWallet,
                                fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = NovaText,
                            )
                        }
                        Surface(
                            color = NovaGreen.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "VIRTUAL BDT",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = NovaGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = formatBdt(wallet?.demoBalance ?: 10000.0),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = NovaText,
                    )

                    Text(
                        text = "Total virtual credits issued: ${formatBdt(wallet?.demoDepositedTotal ?: 10000.0)} • Resets: ${wallet?.demoResetCount ?: 0}",
                        fontFamily = bodyFont,
                        fontSize = 11.sp,
                        color = NovaTextSecondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onDepositVirtual(5000.0) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaGreen,
                                contentColor = NovaBgDeep,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_deposit_5k"),
                        ) {
                            Icon(Icons.Rounded.AddCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+৳5,000", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onResetDemo,
                            border = BorderStroke(1.dp, NovaGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_reset_demo"),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = NovaGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.resetDemoBalance,
                                color = NovaGold,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        // Gated Real Wallet Card (STRICTLY DISABLED)
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = NovaGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.realWallet,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = NovaText,
                            )
                        }
                        Surface(
                            color = NovaGoldContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "LOCKED",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = NovaGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = formatBdt(0.0),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = NovaTextMuted,
                    )

                    Text(
                        text = strings.realTradingLocked,
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = NovaGold,
                    )
                    Text(
                        text = strings.realTradingLockedBody,
                        fontFamily = bodyFont,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = NovaTextSecondary,
                    )
                }
            }
        }

        // Ledger Header
        item {
            Text(
                text = strings.transactions,
                fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = NovaText,
            )
        }

        if (transactions.isEmpty()) {
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(22.dp), contentAlignment = Alignment.Center) {
                        Text(strings.noTransactions, fontFamily = bodyFont, fontSize = 12.sp, color = NovaTextSecondary)
                    }
                }
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(12.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.txType.replace("_", " "),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = NovaText,
                            )
                            Text(
                                text = tx.note,
                                fontFamily = bodyFont,
                                fontSize = 11.sp,
                                color = NovaTextSecondary,
                            )
                            val ts = tx.createdAt?.toDate()
                            if (ts != null) {
                                Text(
                                    text = dateFmt.format(ts),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NovaTextMuted,
                                )
                            }
                        }
                        Text(
                            text = formatBdt(tx.amount, signed = true),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (tx.amount >= 0) NovaGreen else NovaRed,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
