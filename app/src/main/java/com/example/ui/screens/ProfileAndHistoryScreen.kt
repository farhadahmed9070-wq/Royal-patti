package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CoinHistoryEntry
import com.example.data.model.UiState
import com.example.ui.components.GoldSectionCard
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
import com.example.ui.components.formatCoins
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenCoinHistory: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val friendsState by viewModel.friendsState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    val account = (accountState as? UiState.Success)?.data
    val friendCount = (friendsState as? UiState.Success)?.data?.size ?: 0
    var showEditDialog by remember { mutableStateOf(false) }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(
                title = "Player Profile",
                coins = account?.coins ?: 0L,
                onBack = onBack
            )

            if (account != null) {
                val xpInLevel = (account.xp % 500L)
                val winRate = if (account.gamesPlayed > 0) ((account.gamesWon * 100) / account.gamesPlayed) else 0L

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GoldSectionCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PlayerAvatarView(
                                avatarUrl = account.avatarUrl,
                                username = account.username,
                                size = 86.dp,
                                onlineStatus = "online"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(account.username, style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                                IconButton(
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier.testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = GoldBright)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaroonDeepest,
                                border = BorderStroke(1.dp, GoldBorder),
                                onClick = {
                                    clipboard.setText(AnnotatedString(account.playerCode))
                                    viewModel.showMessage("Player ID ${account.playerCode} copied!")
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Player ID: ${account.playerCode}", color = IvoryText, style = MaterialTheme.typography.labelLarge)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ID", tint = GoldBright, modifier = Modifier.size(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Level ${account.level}", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                                Text("$xpInLevel / 500 XP", style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (xpInLevel.toFloat() / 500f).coerceIn(0.05f, 1f) },
                                color = EmeraldAccent,
                                trackColor = MaroonDeepest,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }

                    // Statistics Grid
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("Balance", formatCoins(account.coins), Modifier.weight(1f))
                        StatTile("Games", account.gamesPlayed.toString(), Modifier.weight(1f))
                        StatTile("Win Rate", "$winRate%", Modifier.weight(1f))
                    }

                    // Navigation Links
                    GoldSectionCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenFriends,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.Group, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Friends ($friendCount)", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onOpenCoinHistory,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_coin_history_button")
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Coin History", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && account != null) {
        var newName by remember { mutableStateOf(account.username) }
        var selectedAvatar by remember { mutableStateOf(account.avatarUrl) }
        val googlePhoto = Firebase.auth.currentUser?.photoUrl?.toString()
        val avatarOptions = buildList {
            if (!googlePhoto.isNullOrBlank()) add("Google Photo" to googlePhoto)
            add("Royal Crown" to "preset:crown")
            add("Royal Cards" to "preset:cards")
            add("Fortune Wheel" to "preset:wheel")
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = MaroonCard,
            title = { Text("Edit Profile", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(24) },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = GoldBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Choose Avatar:", style = MaterialTheme.typography.labelLarge, color = WarmSubtext)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(avatarOptions) { (label, url) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { selectedAvatar = url }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (selectedAvatar == url) 2.dp else 1.dp,
                                        color = if (selectedAvatar == url) GoldBright else GoldBorder.copy(alpha = 0.4f)
                                    ),
                                    color = MaroonDeepest
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        PlayerAvatarView(url, label, size = 46.dp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = IvoryText)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(newName, selectedAvatar, prefs.discoverable)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = IvoryText) }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    GoldSectionCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = GoldBright)
            Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSubtext)
        }
    }
}

@Composable
fun CoinHistoryScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val historyState by viewModel.coinHistoryState.collectAsStateWithLifecycle()
    val coins = (accountState as? UiState.Success)?.data?.coins ?: 0L
    val entries = (historyState as? UiState.Success)?.data ?: emptyList()

    var filter by remember { mutableStateOf("all") }
    val filtered = entries.filter { entry ->
        when (filter) {
            "sent" -> entry.entryType == "sent"
            "received" -> entry.entryType == "received"
            "rewards" -> entry.entryType in setOf("daily_reward", "free_spin", "mission")
            "games" -> entry.entryType in setOf("game_win", "game_entry")
            else -> true
        }
    }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Coin History", coins = coins, onBack = onBack)

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "all" to "All",
                    "sent" to "Sent",
                    "received" to "Received",
                    "rewards" to "Daily Rewards",
                    "games" to "Game Coins"
                )
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = MaroonDeepest
                        )
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        GoldSectionCard {
                            Text(
                                "No virtual coin transactions in this category yet.",
                                color = WarmSubtext,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        CoinHistoryCard(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoinHistoryCard(entry: CoinHistoryEntry) {
    val isOutgoing = entry.entryType == "sent" || entry.entryType == "game_entry"
    val dateStr = remember(entry.createdAt) {
        val date = entry.createdAt?.toDate() ?: Date()
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(date)
    }
    val icon = when (entry.entryType) {
        "sent" -> Icons.Filled.ArrowUpward
        "received" -> Icons.Filled.ArrowDownward
        "game_win", "game_entry" -> Icons.Filled.Casino
        else -> Icons.Filled.CardGiftcard
    }

    GoldSectionCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isOutgoing) CrimsonAlert else EmeraldAccent,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${entry.counterpartyName} (${entry.counterpartyCode})",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(entry.details, style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = GoldBright)
            }
            Text(
                text = "${if (isOutgoing) "-" else "+"}${formatCoins(entry.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isOutgoing) CrimsonAlert else EmeraldAccent
            )
        }
    }
}
