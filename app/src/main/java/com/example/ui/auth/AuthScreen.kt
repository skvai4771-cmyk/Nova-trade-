package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.ui.theme.NovaBg
import com.example.ui.theme.NovaBgDeep
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaGoldContainer
import com.example.ui.theme.NovaGreen
import com.example.ui.theme.NovaGreenContainer
import com.example.ui.theme.NovaPanel
import com.example.ui.theme.NovaRed
import com.example.ui.theme.NovaRedContainer
import com.example.ui.theme.NovaText
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.bodyFontFor

@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero_1798265840060)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NovaBgDeep, NovaBg, NovaPanel)
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Brand Bar + Language Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = NovaGreenContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NovaGreen.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CandlestickChart,
                            contentDescription = "NOVA TRADE Logo",
                            tint = NovaGreen,
                            modifier = Modifier.padding(8.dp).size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "NOVA TRADE",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = NovaText,
                        letterSpacing = 1.sp,
                    )
                }

                OutlinedButton(
                    onClick = onToggleLanguage,
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.testTag("auth_language_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Switch Language",
                        tint = NovaGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "EN" else "বাংলা",
                        color = NovaText,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Hero Artwork Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NovaPanel),
            ) {
                AsyncImage(
                    model = R.drawable.img_auth_hero_1798265840060,
                    contentDescription = "NOVA TRADE live candlestick trading hero illustration",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, NovaBgDeep.copy(alpha = 0.85f))
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                ) {
                    Surface(
                        color = NovaGoldContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = if (isBn) "৳১০,০০০ ডেমো ব্যালেন্স" else "৳10,000 DEMO BALANCE",
                            color = NovaGold,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.brandTagline,
                        fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = NovaText,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Value Highlights
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureRow(
                    icon = Icons.Rounded.Speed,
                    tint = NovaGreen,
                    title = if (isBn) "৫ সেকেন্ড ন্যূনতম এক্সপিরেশন" else "5-Second Minimum Expiration",
                    subtitle = if (isBn) "রিয়েল-টাইম ক্যান্ডেলস্টিক চার্ট ও প্রতি সেকেন্ডের লাইভ কাউন্টডাউন"
                    else "Real-time candlestick charts with live MM:SS trade countdowns",
                    isBn = isBn,
                )
                FeatureRow(
                    icon = Icons.Rounded.CandlestickChart,
                    tint = NovaGold,
                    title = if (isBn) "যাচাইকৃত ক্রিপ্টো ডেটা ও ডেমো এফএক্স" else "Verified Crypto Feed & Demo FX",
                    subtitle = if (isBn) "BTC/ETH Binance পাবলিক এপিআই এবং ৬টি জনপ্রিয় পেয়ার"
                    else "Live Binance public quotes for BTC/ETH across 6 major pairs",
                    isBn = isBn,
                )
                FeatureRow(
                    icon = Icons.Rounded.Shield,
                    tint = NovaGreen,
                    title = if (isBn) "নিরাপদ ক্লাউড ফায়ারস্টোর ও লিডারবোর্ড" else "Secured Cloud Firestore & Rankings",
                    subtitle = if (isBn) "রোল-ভিত্তিক নিরাপত্তা, অডিট লগ এবং রিয়েল ট্রেডার র‍্যাংকিং"
                    else "Role-based access control, audit logs, and real trader leaderboard",
                    isBn = isBn,
                )
            }

            Spacer(Modifier.height(22.dp))

            // Compliance Gate Banner
            Surface(
                color = NovaGoldContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Regulatory Notice",
                        tint = NovaGold,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.demoOnlyBanner,
                        color = NovaGold,
                        fontFamily = bodyFont,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            if (errorMsg != null) {
                Surface(
                    color = NovaRedContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaRed.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(bottom = 12.dp),
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = NovaRed,
                        fontFamily = bodyFont,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Button(
                onClick = {
                    errorMsg = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMsg = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        },
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NovaGreen,
                    contentColor = NovaBgDeep,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = NovaBgDeep,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = strings.signInWithGoogle,
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (isBn) "শুধুমাত্র Google Sign-In অনুমোদিত • Firebase Cloud Auth"
                else "Protected by Google Sign-In • Cloud Firestore Enterprise",
                color = NovaTextSecondary,
                fontFamily = bodyFont,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    isBn: Boolean,
) {
    Surface(
        color = NovaPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NovaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = tint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.padding(8.dp).size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = NovaText,
                    fontFamily = bodyFontFor(isBn),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Text(
                    text = subtitle,
                    color = NovaTextSecondary,
                    fontFamily = bodyFontFor(isBn),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}
