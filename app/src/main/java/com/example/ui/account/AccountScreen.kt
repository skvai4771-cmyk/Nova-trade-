package com.example.ui.account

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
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
import com.google.firebase.auth.FirebaseUser

@Composable
fun AccountScreen(
    language: AppLanguage,
    firebaseUser: FirebaseUser,
    userAccount: UserAccount?,
    isAdmin: Boolean,
    notifications: List<NotificationItem>,
    onToggleLanguage: () -> Unit,
    onApplyReferral: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val strings = stringsFor(language)
    val isBn = language == AppLanguage.BN
    val bodyFont = bodyFontFor(isBn)
    val clipboard = LocalClipboardManager.current
    var referralInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(6.dp)) }

        // User Profile Card
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NovaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val photo = firebaseUser.photoUrl?.toString()
                        if (!photo.isNullOrBlank()) {
                            AsyncImage(
                                model = photo,
                                contentDescription = "User avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(NovaPanelElevated, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = NovaGold, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userAccount?.displayName?.ifBlank { null }
                                    ?: firebaseUser.displayName?.ifBlank { null }
                                    ?: "Nova Trader",
                                fontFamily = if (isBn) bodyFont else SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = NovaText,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = firebaseUser.email.orEmpty(),
                                    fontFamily = bodyFont,
                                    fontSize = 12.sp,
                                    color = NovaTextSecondary,
                                )
                                if (firebaseUser.isEmailVerified) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Rounded.Verified, "Verified email", tint = NovaGreen, modifier = Modifier.size(14.dp))
                                }
                            }
                            if (isAdmin) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = NovaGoldContainer,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "VERIFIED ADMIN",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = NovaGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Unique User ID Row
                    Surface(
                        color = NovaBgDeep,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NovaBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("UNIQUE USER ID", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = NovaTextMuted)
                                Text(
                                    text = firebaseUser.uid.take(18) + "…",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = NovaText,
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(firebaseUser.uid))
                                    onCopyFeedback(strings.copySuccess)
                                },
                                modifier = Modifier.testTag("copy_uid_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, "Copy User ID", tint = NovaGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Admin Panel Entry (only visible to verified admin!)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NovaGold,
                        contentColor = NovaBgDeep,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_admin_panel_button"),
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.adminPanel,
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        // Language Toggle Card
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NovaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleLanguage)
                    .testTag("account_language_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = NovaGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(strings.languageSetting, fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = NovaText)
                    }
                    Surface(
                        color = NovaGreenContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (isBn) "বাংলা ✓" else "English ✓",
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NovaGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Referral Dashboard Card
        item {
            Surface(
                color = NovaPanel,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NovaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(strings.referralTitle, fontFamily = bodyFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NovaText)
                    val myCode = userAccount?.referralCode?.ifBlank { null } ?: "NOVA${firebaseUser.uid.take(6).uppercase()}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(strings.referralCodeLabel, fontFamily = bodyFont, fontSize = 11.sp, color = NovaTextMuted)
                            Text(myCode, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NovaGold)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(myCode))
                                onCopyFeedback(strings.copySuccess)
                            },
                            border = BorderStroke(1.dp, NovaGold),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = NovaGold, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", color = NovaGold, fontSize = 12.sp)
                        }
                    }

                    if (userAccount?.referredBy.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { referralInput = it.uppercase() },
                                placeholder = { Text("Enter referral code", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    onApplyReferral(referralInput)
                                    referralInput = ""
                                },
                                enabled = referralInput.trim().length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = NovaGreen, contentColor = NovaBgDeep),
                                modifier = Modifier.height(50.dp),
                            ) {
                                Text(strings.applyReferral, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            text = "Referred by: ${userAccount?.referredBy}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = NovaGreen,
                        )
                    }
                }
            }
        }

        // Notification Center
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Notifications, null, tint = NovaGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${strings.notificationsTitle} (${notifications.count { !it.read }})",
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = NovaText,
                )
            }
        }

        if (notifications.isEmpty()) {
            item {
                Surface(
                    color = NovaPanel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isBn) "কোনো নোটিফিকেশন নেই।" else "You're all caught up.",
                        fontFamily = bodyFont,
                        fontSize = 12.sp,
                        color = NovaTextSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(notifications.take(15), key = { it.id }) { notif ->
                Surface(
                    color = if (notif.read) NovaPanel else NovaPanelElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (notif.read) NovaBorder else NovaGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!notif.read) onMarkNotificationRead(notif.id) },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isBn) notif.titleBn else notif.title,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (notif.read) NovaTextSecondary else NovaGold,
                        )
                        Text(
                            text = if (isBn) notif.messageBn else notif.message,
                            fontFamily = bodyFont,
                            fontSize = 11.sp,
                            color = NovaText,
                        )
                    }
                }
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, NovaRed.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = NovaRed, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = NovaRed, fontFamily = bodyFont, fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
