package com.example.ui.tournaments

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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.formatBdt
import com.example.core.stringsFor
import com.example.data.model.Tournament
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.bodyFontFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TournamentsScreen(
    language: AppLanguage,
    tournaments: List<Tournament>,
    onJoinTournament: (Tournament) -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)
    val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)

    val previewTrophy = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tournament_trophy_1798265839132)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        // Hero Card with trophy artwork
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = R.drawable.img_tournament_trophy_1798265839132,
                        contentDescription = "Tournament Trophy",
                        placeholder = previewTrophy,
                        error = previewTrophy,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.tournamentsTitle,
                            fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = NovaText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.tournamentsSubtitle,
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = NovaTextSecondary,
                        )
                    }
                }
            }
        }

        // Legal compliance notice
        item {
            Surface(
                color = NovaGoldContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = NovaGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "রিয়েল মানি এন্ট্রি ফি ও নগদ পুরস্কার আইনি অনুমোদনের অপেক্ষায় বন্ধ"
                        else "Real-money entry fees and cash prizes remain disabled pending legal review.",
                        fontFamily = bodyFont,
                        fontSize = 11.sp,
                        color = NovaGold,
                    )
                }
            }
        }

        if (tournaments.isEmpty()) {
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.noTournaments,
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            color = NovaTextSecondary,
                        )
                    }
                }
            }
        } else {
            items(tournaments, key = { it.id }) { tournament ->
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MilitaryTech, null, tint = NovaGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) tournament.titleBn.ifBlank { tournament.title } else tournament.title,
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
                                    text = tournament.period,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NovaGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(strings.prizeCredits, fontFamily = bodyFont, fontSize = 10.sp, color = NovaTextMuted)
                                Text(
                                    text = "${formatBdt(tournament.prizeCredits)} DEMO",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = NovaGold,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(strings.entryCredits, fontFamily = bodyFont, fontSize = 10.sp, color = NovaTextMuted)
                                Text(
                                    text = if (tournament.entryCredits <= 0.0) "FREE DEMO" else formatBdt(tournament.entryCredits),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = NovaGreen,
                                )
                            }
                        }

                        if (tournament.endsAtMs > 0L) {
                            Text(
                                text = "Ends ${dateFmt.format(Date(tournament.endsAtMs))} • Top 10 Winners",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = NovaTextSecondary,
                            )
                        }

                        Button(
                            onClick = { onJoinTournament(tournament) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaGreen,
                                contentColor = NovaBgDeep,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("join_tournament_${tournament.id}"),
                        ) {
                            Text(
                                text = strings.joinTournament,
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
