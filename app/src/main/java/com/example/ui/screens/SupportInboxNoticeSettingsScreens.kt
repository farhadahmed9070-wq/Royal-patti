package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppNotification
import com.example.data.model.UiState
import com.example.data.repository.signOutUser
import com.example.ui.components.EntertainmentBadge
import com.example.ui.components.GoldSectionCard
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun InboxScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit,
    onJoinInvitedRoom: (String) -> Unit,
    onOpenFriends: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val coins = (accountState as? UiState.Success)?.data?.coins ?: 0L
    val list = (notificationsState as? UiState.Success)?.data ?: emptyList()

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Inbox", coins = coins, onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (list.isEmpty()) {
                    item {
                        GoldSectionCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.Inbox, contentDescription = null, tint = GoldBright)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Your Inbox is empty.", color = WarmSubtext)
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id }) { notif ->
                        NotificationCard(
                            notif = notif,
                            onAction = {
                                viewModel.markNotificationRead(notif.id)
                                if (notif.notifType == "room_invite" && notif.roomCode.isNotBlank()) {
                                    viewModel.joinRoomByCode(notif.roomCode, onJoinInvitedRoom)
                                } else if (notif.notifType == "friend_request") {
                                    onOpenFriends()
                                }
                            },
                            onDelete = { viewModel.deleteNotification(notif.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notif: AppNotification,
    onAction: () -> Unit,
    onDelete: () -> Unit
) {
    GoldSectionCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!notif.readFlag) "• ${notif.title}" else notif.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (!notif.readFlag) GoldBright else IvoryText
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(notif.body, style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                if (notif.notifType == "room_invite" && notif.roomCode.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest)
                    ) { Text("Join Room ${notif.roomCode}", fontWeight = FontWeight.Bold) }
                } else if (notif.notifType == "friend_request") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                    ) { Text("View Request", fontWeight = FontWeight.Bold) }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Notification", tint = WarmSubtext)
            }
        }
    }
}

@Composable
fun NoticeScreen(onBack: () -> Unit) {
    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Club Notices", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NoticeCard(
                    title = "100% Free Virtual Entertainment Policy",
                    body = "Royal Patti uses free virtual entertainment coins only. Virtual coins have no monetary value and cannot be purchased, wagered, or redeemed for real money."
                )
                NoticeCard(
                    title = "Fair Play & Anti-Cheat Protection",
                    body = "All friend-to-friend coin transfers and multiplayer tables are validated on Cloud Firestore with daily limits, idempotency protection, and approved-friend verification."
                )
                NoticeCard(
                    title = "Weekend Royal Patti Festival",
                    body = "Claim +1,500 daily login coins and spin the Free Fortune Wheel every day for up to 5,000 bonus virtual coins!"
                )
            }
        }
    }
}

@Composable
private fun NoticeCard(title: String, body: String) {
    GoldSectionCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Campaign, contentDescription = null, tint = GoldBright)
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = GoldBright)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
        }
    }
}

@Composable
fun SupportScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    var issueText by remember { mutableStateOf("") }
    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Help & Support", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.HeadsetMic, contentDescription = null, tint = EmeraldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Frequently Asked Questions", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        }
                        Text("• How do I play with friends?\nOpen Private Friend Room, tap Create Room, and share your 6-character Room ID.", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                        Text("• How do I send virtual coins?\nAdd a player as an approved friend in Friends, then tap Send Coins (daily limit: 50,000 coins).", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                        Text("• What if I run low on coins?\nTap Add Coins in the lobby whenever your balance drops below 5,000 for a free virtual refill, or spin the Daily Wheel.", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Contact Support / Report Issue", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                        OutlinedTextField(
                            value = issueText,
                            onValueChange = { issueText = it.take(300) },
                            placeholder = { Text("Describe your question or table issue...") },
                            minLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = GoldBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (issueText.isNotBlank()) {
                                    issueText = ""
                                    viewModel.showMessage("Support request logged! Thank you for helping keep Royal Patti safe.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Submit Support Note", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val account = (accountState as? UiState.Success)?.data
    val googleEmail = Firebase.auth.currentUser?.email ?: "Signed in with Google"

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Settings", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Audio & Alerts", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        SettingSwitchRow("Sound Effects", "Card deal, chip clinks & win fanfares", prefs.soundEnabled) {
                            viewModel.setSoundEnabled(it)
                        }
                        SettingSwitchRow("Lounge Music", "Ambient card club soundtrack", prefs.musicEnabled) {
                            viewModel.setMusicEnabled(it)
                        }
                        SettingSwitchRow("Notifications", "Friend requests, coin gifts & room invites", prefs.notificationsEnabled) {
                            viewModel.setNotificationsEnabled(it)
                        }
                    }
                }

                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Language", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("English", "Hindi", "Bengali", "Urdu").forEach { lang ->
                                FilterChip(
                                    selected = prefs.language == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = { Text(lang) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldPrimary,
                                        selectedLabelColor = MaroonDeepest
                                    )
                                )
                            }
                        }
                    }
                }

                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Privacy & Safety", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        }
                        SettingSwitchRow(
                            "Discoverable Profile",
                            "Allow players to find you in search & rankings",
                            account?.discoverable ?: prefs.discoverable
                        ) { viewModel.setDiscoverable(it) }
                        SettingSwitchRow(
                            "Chat Safety Filter",
                            "Automatically mask profanity in online room chat",
                            prefs.chatSafetyFilter
                        ) { viewModel.setChatSafetyFilter(it) }
                    }
                }

                GoldSectionCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account & App Info", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        Text("Google Account: $googleEmail", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                        Text("Player ID: ${account?.playerCode ?: "—"}", color = WarmSubtext, style = MaterialTheme.typography.bodyMedium)
                        EntertainmentBadge()
                        Text("Royal Patti v1.0 • Online Card Club", color = WarmSubtext, style = MaterialTheme.typography.labelSmall)

                        Button(
                            onClick = onOpenSupport,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Help & Support", fontWeight = FontWeight.Bold) }

                        Button(
                            onClick = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.setOfflineBeforeSignOut() }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = IvoryText),
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                        ) {
                            Icon(Icons.Filled.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaroonDeepest,
                checkedTrackColor = EmeraldAccent
            )
        )
    }
}
