package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CoinTransfer
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.FriendsAndCoinsRepository
import com.example.ui.components.EntertainmentBadge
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
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel

@Composable
fun FriendsAndTransferScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit,
    onInviteToRoom: (FriendEntry) -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val friendsState by viewModel.friendsState.collectAsStateWithLifecycle()
    val requestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val lastTransferSuccess by viewModel.lastTransferSuccess.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data
    val friends = (friendsState as? UiState.Success)?.data ?: emptyList()
    val allRequests = (requestsState as? UiState.Success)?.data ?: emptyList()
    val publicProfiles = (leaderboardState as? UiState.Success)?.data ?: emptyList()

    val incomingRequests = allRequests.filter { it.toUid == viewModel.currentUserId && it.status == "pending" }
    val sentRequests = allRequests.filter { it.fromUid == viewModel.currentUserId && it.status == "pending" }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFriendForProfile by remember { mutableStateOf<FriendEntry?>(null) }
    var selectedFriendForSend by remember { mutableStateOf<FriendEntry?>(null) }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(
                title = "Friends & Coin Gift",
                coins = account?.coins ?: 0L,
                onBack = onBack
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaroonDeepest,
                contentColor = GoldBright
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Friends (${friends.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Requests (${incomingRequests.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Find Players") }
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (friends.isEmpty()) {
                            item {
                                GoldSectionCard {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("No friends added yet", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Search players by Player ID or username in the Find Players tab to connect, play together, and send virtual coins!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WarmSubtext,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { selectedTab = 2 },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                                        ) {
                                            Text("Find Players", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(friends, key = { it.friendUid }) { friend ->
                                val liveProfile = publicProfiles.firstOrNull { it.userId == friend.friendUid }
                                val status = liveProfile?.onlineStatus ?: "offline"
                                FriendListCard(
                                    friend = friend,
                                    onlineStatus = status,
                                    onViewProfile = { selectedFriendForProfile = friend },
                                    onInvite = { onInviteToRoom(friend) },
                                    onSendCoins = { selectedFriendForSend = friend }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text("Incoming Friend Requests", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                        }
                        if (incomingRequests.isEmpty()) {
                            item {
                                GoldSectionCard {
                                    Text(
                                        "No pending incoming requests.",
                                        color = WarmSubtext,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(incomingRequests, key = { it.id }) { req ->
                                IncomingRequestCard(
                                    request = req,
                                    onAccept = { viewModel.acceptFriendRequest(req) },
                                    onReject = { viewModel.rejectFriendRequest(req) }
                                )
                            }
                        }

                        if (sentRequests.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Sent Requests", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                            }
                            items(sentRequests, key = { "sent_${it.id}" }) { req ->
                                GoldSectionCard {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PlayerAvatarView(req.toAvatarUrl, req.toUsername, size = 42.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.toUsername, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                            Text("ID: ${req.toPlayerCode} • Pending", style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search Player ID (RP...) or Username") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = GoldBorder,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("friend_search_input")
                            )
                            Button(
                                onClick = { viewModel.searchPlayers(searchQuery) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                modifier = Modifier.height(54.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isSearching) {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = GoldBright)
                            }
                        } else {
                            val listToShow = if (searchResults.isNotEmpty() || searchQuery.isNotBlank()) {
                                searchResults
                            } else {
                                publicProfiles.filter { it.userId != viewModel.currentUserId }
                            }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(listToShow, key = { it.userId }) { profile ->
                                    val isAlreadyFriend = friends.any { it.friendUid == profile.userId }
                                    SearchPlayerCard(
                                        profile = profile,
                                        isFriend = isAlreadyFriend,
                                        onAddFriend = { viewModel.sendFriendRequest(profile) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Friend Profile Modal
    selectedFriendForProfile?.let { friend ->
        val live = publicProfiles.firstOrNull { it.userId == friend.friendUid }
        AlertDialog(
            onDismissRequest = { selectedFriendForProfile = null },
            containerColor = MaroonCard,
            title = { Text(friend.friendUsername, color = GoldBright) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    PlayerAvatarView(
                        avatarUrl = friend.friendAvatarUrl,
                        username = friend.friendUsername,
                        size = 76.dp,
                        onlineStatus = live?.onlineStatus ?: "offline"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Player ID: ${friend.friendCode}", color = IvoryText, style = MaterialTheme.typography.titleMedium)
                    Text("Status: ${(live?.onlineStatus ?: "offline").uppercase()}", color = EmeraldAccent, style = MaterialTheme.typography.bodyMedium)
                    if (live != null) {
                        Text("Level ${live.level} • Wins: ${live.gamesWon}", color = WarmSubtext, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val f = friend
                        selectedFriendForProfile = null
                        selectedFriendForSend = f
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                ) { Text("Send Coins") }
            },
            dismissButton = {
                TextButton(onClick = { selectedFriendForProfile = null }) { Text("Close", color = IvoryText) }
            }
        )
    }

    // Send Virtual Coins Flow (Input -> Confirmation)
    selectedFriendForSend?.let { friend ->
        val today = viewModel.todayKey()
        val sentToday = if (account?.lastTransferDay == today) (account.dailySentCoins) else 0L
        val remainingDaily = (FriendsAndCoinsRepository.DAILY_TRANSFER_LIMIT - sentToday).coerceAtLeast(0L)
        SendCoinsDialogFlow(
            friend = friend,
            availableBalance = account?.coins ?: 0L,
            remainingDailyLimit = remainingDaily,
            onDismiss = { selectedFriendForSend = null },
            onConfirmSend = { amount, note ->
                viewModel.sendCoinsToFriend(friend, amount, note) {
                    selectedFriendForSend = null
                }
            }
        )
    }

    // Animated Transfer Success Modal
    lastTransferSuccess?.let { tx ->
        TransferSuccessDialog(
            transfer = tx,
            onDismiss = { viewModel.clearTransferSuccess() }
        )
    }
}

@Composable
private fun FriendListCard(
    friend: FriendEntry,
    onlineStatus: String,
    onViewProfile: () -> Unit,
    onInvite: () -> Unit,
    onSendCoins: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaroonCard.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.55f)),
        onClick = onViewProfile,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarView(
                avatarUrl = friend.friendAvatarUrl,
                username = friend.friendUsername,
                size = 48.dp,
                onlineStatus = onlineStatus
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(friend.friendUsername, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(
                    text = "ID: ${friend.friendCode} • ${onlineStatus.replace("_", " ").uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onlineStatus == "online") EmeraldAccent else WarmSubtext
                )
            }
            IconButton(onClick = onInvite) {
                Icon(Icons.Filled.SportsEsports, contentDescription = "Invite to Room", tint = EmeraldAccent)
            }
            Button(
                onClick = onSendCoins,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("send_coins_btn_${friend.friendUid}")
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Send", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IncomingRequestCard(
    request: FriendRequest,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    GoldSectionCard {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarView(request.fromAvatarUrl, request.fromUsername, size = 46.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(request.fromUsername, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text("ID: ${request.fromPlayerCode}", style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
            }
            IconButton(onClick = onReject) {
                Icon(Icons.Filled.Close, contentDescription = "Reject Request", tint = CrimsonAlert)
            }
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Accept", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SearchPlayerCard(
    profile: PublicProfile,
    isFriend: Boolean,
    onAddFriend: () -> Unit
) {
    GoldSectionCard {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarView(profile.avatarUrl, profile.username, size = 46.dp, onlineStatus = profile.onlineStatus)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.username, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text("ID: ${profile.playerCode} • LV ${profile.level}", style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
            }
            if (isFriend) {
                Text("Friends", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
            } else {
                Button(
                    onClick = onAddFriend,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SendCoinsDialogFlow(
    friend: FriendEntry,
    availableBalance: Long,
    remainingDailyLimit: Long,
    onDismiss: () -> Unit,
    onConfirmSend: (Long, String) -> Unit
) {
    var amountText by remember { mutableStateOf("500") }
    var noteText by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val isAmountValid = parsedAmount in FriendsAndCoinsRepository.MIN_TRANSFER..FriendsAndCoinsRepository.MAX_TRANSFER &&
        parsedAmount <= availableBalance &&
        parsedAmount <= remainingDailyLimit

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaroonCard,
        title = {
            Text(
                text = if (confirming) "Confirm Coin Transfer" else "Send Virtual Coins",
                color = GoldBright
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerAvatarView(friend.friendAvatarUrl, friend.friendUsername, size = 46.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(friend.friendUsername, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        Text("Player ID: ${friend.friendCode}", style = MaterialTheme.typography.labelSmall, color = WarmSubtext)
                    }
                }
                EntertainmentBadge()

                if (!confirming) {
                    Text(
                        text = "Available: ${formatCoins(availableBalance)} • Daily limit left: ${formatCoins(remainingDailyLimit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(100L, 500L, 1000L, 5000L).forEach { preset ->
                            FilterChip(
                                selected = amountText == preset.toString(),
                                onClick = { amountText = preset.toString() },
                                label = { Text("$preset") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary,
                                    selectedLabelColor = MaroonDeepest
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Coin Amount (10 - 10,000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = GoldBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("send_coin_amount_input")
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(80) },
                        label = { Text("Optional Note") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = GoldBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isAmountValid && amountText.isNotEmpty()) {
                        Text(
                            text = "Enter 10–10,000 coins within your balance and daily limit.",
                            color = CrimsonAlert,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaroonDeepest,
                        border = BorderStroke(1.dp, GoldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Recipient: ${friend.friendUsername} (${friend.friendCode})", color = IvoryText)
                            Text("Amount: ${formatCoins(parsedAmount)} Virtual Coins", color = GoldBright, fontWeight = FontWeight.Bold)
                            Text("New Balance: ${formatCoins(availableBalance - parsedAmount)}", color = EmeraldAccent)
                            if (noteText.isNotBlank()) {
                                Text("Note: $noteText", color = WarmSubtext)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!confirming) {
                Button(
                    onClick = { confirming = true },
                    enabled = isAmountValid,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                ) { Text("Review Transfer", fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = { onConfirmSend(parsedAmount, noteText) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                    modifier = Modifier.testTag("confirm_coin_transfer_button")
                ) { Text("Confirm Send", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (confirming) confirming = false else onDismiss()
                }
            ) { Text(if (confirming) "Back" else "Cancel", color = IvoryText) }
        }
    )
}

@Composable
private fun TransferSuccessDialog(
    transfer: CoinTransfer,
    onDismiss: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "transfer_success_scale"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaroonCard,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().scale(scale)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(56.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Virtual Coins Sent!", color = GoldBright)
            }
        },
        text = {
            Text(
                text = "Successfully sent ${formatCoins(transfer.amount)} virtual coins to ${transfer.recipientUsername} (${transfer.recipientPlayerCode}).",
                color = IvoryText,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    )
}
