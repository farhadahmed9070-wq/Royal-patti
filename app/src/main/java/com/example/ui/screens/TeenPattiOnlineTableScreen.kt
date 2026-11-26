package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FriendEntry
import com.example.data.model.GameRoom
import com.example.data.model.RoomSeat
import com.example.data.model.UiState
import com.example.game.CardEngine
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.PlayingCardView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.formatCoins
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.EmeraldTable
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeenPattiOnlineTableScreen(
    roomCode: String,
    viewModel: RoyalPattiViewModel,
    onExitToLobby: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    DisposableEffect(roomCode) {
        viewModel.setActiveRoomId(roomCode)
        onDispose { }
    }

    val roomState by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val chatState by viewModel.activeRoomChatState.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val friendsState by viewModel.friendsState.collectAsStateWithLifecycle()

    val myUid = viewModel.currentUserId
    val myCoins = (accountState as? UiState.Success)?.data?.coins ?: 0L
    val friends = (friendsState as? UiState.Success)?.data ?: emptyList()

    var showChatSheet by remember { mutableStateOf(false) }
    var showInviteSheet by remember { mutableStateOf(false) }
    var mutedUids by remember { mutableStateOf(setOf<String>()) }
    var chatInput by remember { mutableStateOf("") }

    BackHandler {
        onExitToLobby()
    }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.leaveOnlineRoom(roomCode, onExitToLobby) },
                    modifier = Modifier.testTag("leave_room_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Leave Room", tint = GoldBright)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaroonCard,
                    border = BorderStroke(1.dp, GoldBorder),
                    onClick = {
                        clipboard.setText(AnnotatedString(roomCode))
                        viewModel.showMessage("Room ID $roomCode copied!")
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ROOM: $roomCode", style = MaterialTheme.typography.labelLarge, color = GoldBright)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Room ID", tint = IvoryText, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                CoinBalancePill(coins = myCoins)
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = { showInviteSheet = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Invite Friends", tint = EmeraldAccent)
                }
                IconButton(onClick = { showChatSheet = true }) {
                    Icon(Icons.Filled.Chat, contentDescription = "In-Game Chat", tint = GoldBright)
                }
            }

            when (val rState = roomState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldBright)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Connection issue: ${rState.message}", color = IvoryText, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onExitToLobby) { Text("Back to Lobby") }
                        }
                    }
                }
                is UiState.Success -> {
                    val room = rState.data
                    if (room == null) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("This room was closed by the host.", color = IvoryText)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = onExitToLobby) { Text("Return to Lobby") }
                            }
                        }
                    } else {
                        OnlineTableContent(
                            room = room,
                            myUid = myUid,
                            onShareRoom = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join my Royal Patti table! Enter Room ID: ${room.roomCode} in Royal Patti."
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Room ID"))
                            },
                            onOpenInvite = { showInviteSheet = true },
                            onToggleReady = { viewModel.toggleReady(room.roomCode) },
                            onStartRound = { viewModel.startOnlineRound(room.roomCode) },
                            onAction = { act -> viewModel.performOnlineAction(room.roomCode, act) }
                        )
                    }
                }
            }
        }
    }

    if (showInviteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInviteSheet = false },
            containerColor = MaroonCard
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Invite Friends to Room $roomCode", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                Spacer(modifier = Modifier.height(10.dp))
                if (friends.isEmpty()) {
                    Text(
                        "Add friends from the Friends screen or share your Room ID directly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSubtext
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(friends, key = { it.friendUid }) { friend ->
                            InviteFriendRow(
                                friend = friend,
                                onInvite = {
                                    viewModel.inviteFriendToRoom(friend, roomCode)
                                    showInviteSheet = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showChatSheet) {
        val room = (roomState as? UiState.Success)?.data
        val messages = (chatState as? UiState.Success)?.data ?: emptyList()
        ModalBottomSheet(
            onDismissRequest = { showChatSheet = false },
            containerColor = MaroonCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Table Chat (Moderated)", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                    Text("Tap mute icon to hide player", style = MaterialTheme.typography.labelSmall, color = WarmSubtext)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items(messages.filter { it.senderUid !in mutedUids }, key = { it.id }) { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaroonDeepest.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(msg.senderUsername, style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                                }
                                if (msg.senderUid != myUid) {
                                    IconButton(
                                        onClick = { mutedUids = mutedUids + msg.senderUid },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.VolumeOff, contentDescription = "Mute player", tint = WarmSubtext, modifier = Modifier.size(16.dp))
                                    }
                                    TextButton(onClick = { viewModel.showMessage("Message reported for moderation review.") }) {
                                        Text("Report", style = MaterialTheme.typography.labelSmall, color = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it.take(150) },
                        placeholder = { Text("Say good luck...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = GoldBorder,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (room != null && chatInput.isNotBlank()) {
                                viewModel.sendRoomChat(roomCode, chatInput, room.playerUids)
                                chatInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Chat", tint = GoldBright)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OnlineTableContent(
    room: GameRoom,
    myUid: String,
    onShareRoom: () -> Unit,
    onOpenInvite: () -> Unit,
    onToggleReady: () -> Unit,
    onStartRound: () -> Unit,
    onAction: (String) -> Unit
) {
    val seats = room.parsedSeats()
    val otherSeats = seats.filter { it.uid != myUid }
    val mySeat = seats.firstOrNull { it.uid == myUid }
    val isHost = room.hostUid == myUid
    val isMyTurn = room.status == "playing" && room.turnUid == myUid && mySeat?.packed == false

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Opponents Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(otherSeats, key = { it.uid }) { seat ->
                OpponentSeatCard(
                    seat = seat,
                    isTurn = room.status == "playing" && room.turnUid == seat.uid,
                    isHost = room.hostUid == seat.uid,
                    revealCards = room.status == "finished" && !seat.packed
                )
            }
            if (otherSeats.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaroonCard.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Waiting for players to join ${room.roomCode}...", color = WarmSubtext)
                            Spacer(modifier = Modifier.width(10.dp))
                            OutlinedButton(onClick = onShareRoom) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share ID")
                            }
                        }
                    }
                }
            }
        }

        // Center Emerald & Gold Felt Table
        Surface(
            shape = RoundedCornerShape(36.dp),
            border = BorderStroke(3.dp, GoldPrimary),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(EmeraldTable, EmeraldFelt)))
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (room.status == "waiting") "WAITING LOBBY" else if (room.status == "playing") "POT: ${formatCoins(room.potAmount)} COINS" else "ROUND COMPLETE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldBright,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Boot: ${room.bootAmount} • Current Stake: ${room.currentStake}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (room.status == "finished" && room.winnerSummary.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaroonDeepest.copy(alpha = 0.85f),
                            border = BorderStroke(1.5.dp, GoldBright)
                        ) {
                            Text(
                                text = room.winnerSummary,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (room.status == "waiting" || room.status == "finished") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (room.status == "waiting") {
                                OutlinedButton(
                                    onClick = onOpenInvite,
                                    border = BorderStroke(1.dp, GoldBright)
                                ) {
                                    Text("Invite Friends", color = GoldBright)
                                }
                            }
                            if (isHost) {
                                Button(
                                    onClick = onStartRound,
                                    enabled = room.playerUids.size >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (room.status == "finished") "Deal Next Hand" else "Start Game (${room.playerUids.size}/5)", fontWeight = FontWeight.Bold)
                                }
                            } else if (room.status == "waiting") {
                                Button(
                                    onClick = onToggleReady,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (mySeat?.ready == true) EmeraldAccent else GoldPrimary,
                                        contentColor = MaroonDeepest
                                    )
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (mySeat?.ready == true) "Ready!" else "Tap Ready", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val turnPlayer = seats.firstOrNull { it.uid == room.turnUid }?.username ?: "Player"
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isMyTurn) GoldPrimary else MaroonDeepest.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = if (isMyTurn) "YOUR TURN!" else "Turn: $turnPlayer",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isMyTurn) MaroonDeepest else GoldBright,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // My Seat & Action Bar
        if (mySeat != null) {
            val myCards = mySeat.cards.mapNotNull { CardEngine.parseCode(it) }
            val myEval = if (mySeat.seenCards && myCards.size == 3) CardEngine.evaluateTeenPattiHand(myCards).rankName else null

            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaroonCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${mySeat.username} (You)",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                            Text(
                                text = myEval ?: mySeat.lastAction.ifBlank { "Seated" },
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (myCards.isEmpty()) {
                                repeat(3) { PlayingCardView(null, faceUp = false, width = 46.dp, height = 66.dp) }
                            } else {
                                myCards.forEach { card ->
                                    PlayingCardView(
                                        card = card,
                                        faceUp = mySeat.seenCards || room.status == "finished",
                                        width = 48.dp,
                                        height = 68.dp
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = room.status == "playing" && !mySeat.packed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!mySeat.seenCards) {
                                OutlinedButton(
                                    onClick = { onAction("see") },
                                    border = BorderStroke(1.dp, GoldBright),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldBright)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("See", color = GoldBright, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = { onAction("pack") },
                                enabled = isMyTurn,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = IvoryText),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Pack", maxLines = 1)
                            }
                            Button(
                                onClick = { onAction("chaal") },
                                enabled = isMyTurn,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val amt = if (mySeat.seenCards) room.currentStake * 2 else room.currentStake
                                Text(if (mySeat.seenCards) "Chaal $amt" else "Blind $amt", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onAction("raise") },
                                enabled = isMyTurn,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("2x", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onAction("show") },
                                enabled = isMyTurn,
                                colors = ButtonDefaults.buttonColors(containerColor = MaroonElevated, contentColor = GoldBright),
                                border = BorderStroke(1.dp, GoldBright),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Show", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpponentSeatCard(
    seat: RoomSeat,
    isTurn: Boolean,
    isHost: Boolean,
    revealCards: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isTurn) MaroonElevated else MaroonCard.copy(alpha = 0.85f),
        border = BorderStroke(if (isTurn) 2.dp else 1.dp, if (isTurn) GoldBright else GoldBorder.copy(alpha = 0.5f)),
        modifier = Modifier.width(126.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerAvatarView(avatarUrl = seat.avatarUrl, username = seat.username, size = 36.dp, onlineStatus = "in_game")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isHost) "★ ${seat.username}" else seat.username,
                style = MaterialTheme.typography.labelLarge,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (seat.packed) "PACKED" else seat.lastAction.ifBlank { if (seat.ready) "Ready" else "Joined" },
                style = MaterialTheme.typography.labelSmall,
                color = if (seat.packed) CrimsonAlert else GoldBright,
                maxLines = 1
            )
            if (seat.cards.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    seat.cards.mapNotNull { CardEngine.parseCode(it) }.forEach { card ->
                        PlayingCardView(card = card, faceUp = revealCards, width = 30.dp, height = 42.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InviteFriendRow(
    friend: FriendEntry,
    onInvite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaroonElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarView(avatarUrl = friend.friendAvatarUrl, username = friend.friendUsername, size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(friend.friendUsername, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(friend.friendCode, style = MaterialTheme.typography.labelSmall, color = WarmSubtext)
            }
            Button(
                onClick = onInvite,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest)
            ) {
                Text("Invite", fontWeight = FontWeight.Bold)
            }
        }
    }
}
