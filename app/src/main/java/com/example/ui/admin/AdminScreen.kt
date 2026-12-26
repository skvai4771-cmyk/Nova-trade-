package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatBdt
import com.example.data.model.AdminSettings
import com.example.data.model.AuditLog
import com.example.data.model.Trade
import com.example.data.model.TradingAsset
import com.example.data.model.UserAccount
import com.example.data.model.Wallet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AdminScreen(
    users: List<UserAccount>,
    wallets: List<Wallet>,
    trades: List<Trade>,
    assets: List<TradingAsset>,
    settings: AdminSettings?,
    auditLogs: List<AuditLog>,
    onBack: () -> Unit,
    onUpdateAsset: (String, Long, Boolean) -> Unit,
    onToggleSuspendUser: (String, Boolean) -> Unit,
    onSaveSettings: (Long, Double, Double, Double, Double) -> Unit,
    onCreateTournament: (String, String, String, Double) -> Unit,
) {
    BackHandler { onBack() }

    var minDurText by remember(settings) { mutableStateOf((settings?.minDurationSeconds ?: 5L).toString()) }
    var feeText by remember(settings) { mutableStateOf((settings?.serviceFeePct ?: 0.0).toString()) }
    var subRevText by remember(settings) { mutableStateOf((settings?.subscriptionRevenueBdt ?: 0.0).toString()) }
    var adRevText by remember(settings) { mutableStateOf((settings?.adRevenueBdt ?: 0.0).toString()) }
    var sponsorRevText by remember(settings) { mutableStateOf((settings?.sponsorshipRevenueBdt ?: 0.0).toString()) }

    var newTourTitle by remember { mutableStateOf("") }
    var newTourTitleBn by remember { mutableStateOf("") }
    var newTourPrize by remember { mutableStateOf("50000") }

    val activeUsers = users.count { it.status == "active" }
    val totalVolume = trades.sumOf { it.amount }
    val totalDeclaredRevenue = (settings?.subscriptionRevenueBdt ?: 0.0) +
        (settings?.adRevenueBdt ?: 0.0) +
        (settings?.sponsorshipRevenueBdt ?: 0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Surface(color = NovaBgDeep, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = NovaText)
                }
                Icon(Icons.Rounded.AdminPanelSettings, null, tint = NovaGold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Admin Control Panel",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NovaText,
                    )
                    Text(
                        text = "Role-verified • Read-only trade outcomes • Full audit trail",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = NovaGold,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminKpiCard("Registered Users", users.size.toString(), NovaText, Modifier.weight(1f))
                        AdminKpiCard("Active Users", activeUsers.toString(), NovaGreen, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminKpiCard("Total Demo Trades", trades.size.toString(), NovaGold, Modifier.weight(1f))
                        AdminKpiCard("Demo Volume", formatBdt(totalVolume), NovaText, Modifier.weight(1f))
                    }
                }
            }

            // Safeguard Banner
            item {
                Surface(
                    color = NovaGoldContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Integrity Safeguard: Admins cannot modify individual user balances or settled trade outcomes. Real-money trading remains disabled.",
                        color = NovaGold,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Transparent Revenue Model & Settings
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Transparent Revenue & Settings",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NovaText,
                        )
                        Text(
                            text = "Total disclosed revenue: ${formatBdt(totalDeclaredRevenue)} (No hidden spreads or user-loss manipulation)",
                            fontSize = 11.sp,
                            color = NovaGreen,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minDurText,
                                onValueChange = { minDurText = it.filter(Char::isDigit) },
                                label = { Text("Min Duration (s)", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = feeText,
                                onValueChange = { feeText = it },
                                label = { Text("Service Fee %", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = subRevText,
                                onValueChange = { subRevText = it },
                                label = { Text("Subscriptions (৳)", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = adRevText,
                                onValueChange = { adRevText = it },
                                label = { Text("Ad Revenue (৳)", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        OutlinedTextField(
                            value = sponsorRevText,
                            onValueChange = { sponsorRevText = it },
                            label = { Text("Sponsorships (৳)", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Button(
                            onClick = {
                                onSaveSettings(
                                    minDurText.toLongOrNull() ?: 5L,
                                    feeText.toDoubleOrNull() ?: 0.0,
                                    subRevText.toDoubleOrNull() ?: 0.0,
                                    adRevText.toDoubleOrNull() ?: 0.0,
                                    sponsorRevText.toDoubleOrNull() ?: 0.0,
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NovaGreen, contentColor = NovaBgDeep),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Save Platform Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Asset Payout Management
            item {
                Text("Asset Management", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NovaText)
            }
            items(assets, key = { it.id }) { asset ->
                var payoutSlider by remember(asset.payoutPct) { mutableStateOf(asset.payoutPct.toFloat()) }
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(asset.symbol, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NovaText)
                                Text("${asset.category} • ${asset.feedSource}", fontSize = 10.sp, color = NovaTextMuted)
                            }
                            Switch(
                                checked = asset.enabled,
                                onCheckedChange = { enabled -> onUpdateAsset(asset.id, payoutSlider.toLong(), enabled) },
                            )
                        }
                        Text("Payout: ${payoutSlider.toInt()}%", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = NovaGreen)
                        Slider(
                            value = payoutSlider,
                            onValueChange = { payoutSlider = it },
                            valueRange = 50f..95f,
                            onValueChangeFinished = {
                                onUpdateAsset(asset.id, payoutSlider.toLong(), asset.enabled)
                            },
                            colors = SliderDefaults.colors(thumbColor = NovaGold, activeTrackColor = NovaGold),
                        )
                    }
                }
            }

            // Create Demo Tournament
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Launch Demo Tournament", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NovaText)
                        OutlinedTextField(
                            value = newTourTitle,
                            onValueChange = { newTourTitle = it },
                            label = { Text("Title (English)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newTourTitleBn,
                            onValueChange = { newTourTitleBn = it },
                            label = { Text("Title (Bangla)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newTourPrize,
                            onValueChange = { newTourPrize = it.filter(Char::isDigit) },
                            label = { Text("Demo Prize Credits (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                if (newTourTitle.isNotBlank()) {
                                    onCreateTournament(
                                        newTourTitle,
                                        newTourTitleBn,
                                        "WEEKLY",
                                        newTourPrize.toDoubleOrNull() ?: 50000.0,
                                    )
                                    newTourTitle = ""
                                    newTourTitleBn = ""
                                }
                            },
                            enabled = newTourTitle.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NovaGold, contentColor = NovaBgDeep),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publish Demo Tournament", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // User Management
            item {
                Text("Users (${users.size})", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NovaText)
            }
            items(users, key = { it.userId.ifBlank { it.id } }) { u ->
                val isSuspended = u.status == "suspended"
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = NovaText)
                            Text(u.email.ifBlank { u.userId.take(12) }, fontSize = 10.sp, color = NovaTextMuted)
                            val w = wallets.find { it.userId == u.userId }
                            Text(
                                text = "Demo: ${formatBdt(w?.demoBalance ?: 0.0)} • ${u.status.uppercase()}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (isSuspended) NovaRed else NovaGreen,
                            )
                        }
                        OutlinedButton(
                            onClick = { onToggleSuspendUser(u.userId, !isSuspended) },
                            border = BorderStroke(1.dp, if (isSuspended) NovaGreen else NovaRed),
                        ) {
                            Icon(
                                if (isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                null,
                                tint = if (isSuspended) NovaGreen else NovaRed,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isSuspended) "Restore" else "Suspend",
                                color = if (isSuspended) NovaGreen else NovaRed,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            // Audit Logs
            item {
                Text("Audit Logs (${auditLogs.size})", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NovaText)
            }
            items(auditLogs.take(20), key = { it.id }) { log ->
                Surface(
                    color = NovaBgDeep,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${log.action} • ${log.targetType}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = NovaGold)
                        Text(log.summary, fontSize = 11.sp, color = NovaTextSecondary)
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = NovaPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NovaBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontSize = 10.sp, color = NovaTextMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = valueColor)
        }
    }
}
