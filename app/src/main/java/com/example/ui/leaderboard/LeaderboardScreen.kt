package com.example.ui.leaderboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.formatBdt
import com.example.core.stringsFor
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaPanelElevated
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.bodyFontFor
import java.util.Locale

@Composable
fun LeaderboardScreen(
    language: AppLanguage,
    selectedPeriod: LeaderboardPeriod,
    entries: List<LeaderboardEntry>,
    currentUserId: String,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)

    val myRankIndex = entries.indexOfFirst { it.userId == currentUserId }
    val myRank = if (myRankIndex >= 0) myRankIndex + 1 else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = NovaGold, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.leaderboardTitle,
                        fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = NovaText,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.leaderboardSubtitle,
                    fontFamily = bodyFont,
                    fontSize = 12.sp,
                    color = NovaTextSecondary,
                )
            }
        }

        // Period Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val tabs = listOf(
                    LeaderboardPeriod.DAILY to strings.periodDaily,
                    LeaderboardPeriod.WEEKLY to strings.periodWeekly,
                    LeaderboardPeriod.MONTHLY to strings.periodMonthly,
                    LeaderboardPeriod.ALL_TIME to strings.periodAllTime,
                )
                tabs.forEach { (period, label) ->
                    val selected = period == selectedPeriod
                    Surface(
                        color = if (selected) NovaGoldContainer else NovaPanel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) NovaGold else NovaBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPeriod(period) }
                            .testTag("lb_period_${period.key}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontFamily = bodyFont,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                color = if (selected) NovaGold else NovaTextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Current User Rank Banner
        item {
            Surface(
                color = NovaPanelElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NovaGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.yourRank,
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = NovaText,
                    )
                    Text(
                        text = if (myRank != null) "#$myRank / ${entries.size}" else "Unranked",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = NovaGold,
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = NovaTextMuted,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.noLeaderboardYet,
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            color = NovaTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(entries, key = { _, e -> e.id.ifBlank { "${e.period}_${e.userId}" } }) { idx, entry ->
                val rank = idx + 1
                val isMe = entry.userId == currentUserId
                val medalColor = when (rank) {
                    1 -> NovaGold
                    2 -> Color(0xFFC5D2E6)
                    3 -> Color(0xFFD69A64)
                    else -> NovaTextMuted
                }

                Surface(
                    color = if (isMe) NovaPanelElevated else NovaPanel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (isMe || rank == 1) 1.4.dp else 1.dp,
                        when {
                            isMe -> NovaGreen
                            rank == 1 -> NovaGold.copy(alpha = 0.7f)
                            else -> NovaBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Rank badge
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(medalColor.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "#$rank",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = medalColor,
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        // Profile avatar
                        if (entry.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = entry.photoUrl,
                                contentDescription = entry.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(NovaPanelElevated, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = NovaTextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = NovaText,
                            )
                            Text(
                                text = "${entry.totalTrades} trades • ${String.format(Locale.US, "%.1f%%", entry.winRate)} WR",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = NovaTextSecondary,
                            )
                        }

                        Text(
                            text = formatBdt(entry.netProfit, signed = true),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (entry.netProfit >= 0) NovaGreen else NovaRed,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
