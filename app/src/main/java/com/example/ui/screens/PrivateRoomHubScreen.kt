package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.GameRoom
import com.example.data.model.UiState
import com.example.ui.components.GoldSectionCard
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel

@Composable
fun PrivateRoomHubScreen(
    viewModel: RoyalPattiViewModel,
    initialMode: String = "private_room",
    onBack: () -> Unit,
    onEnterRoom: (String) -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()

    val coins = (accountState as? UiState.Success)?.data?.coins ?: 0L
    var joinCode by remember { mutableStateOf("") }
    var selectedBoot by remember { mutableLongStateOf(100L) }
    var isPrivate by remember { mutableStateOf(initialMode == "private_room") }

    val publicRooms = (publicRoomsState as? UiState.Success)?.data ?: emptyList()
    val myRooms = (myRoomsState as? UiState.Success)?.data ?: emptyList()

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(
                title = if (initialMode == "teen_patti_classic") "Online Tables" else "Private & Online Rooms",
                coins = coins,
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Quick Matchmaking Card
                item {
                    GoldSectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Public, contentDescription = null, tint = EmeraldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Quick Online Matchmaking", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Instantly join an open Teen Patti table with live players or open a new public seat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSubtext
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.quickMatchClassic(selectedBoot, onEnterRoom) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("quick_match_button")
                            ) {
                                Text("Play Teen Patti Classic Online", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Create Room Card
                item {
                    GoldSectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = GoldBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Multiplayer Room", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = isPrivate,
                                    onClick = { isPrivate = true },
                                    label = { Text("Private Friend Room") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldPrimary,
                                        selectedLabelColor = MaroonDeepest
                                    )
                                )
                                FilterChip(
                                    selected = !isPrivate,
                                    onClick = { isPrivate = false },
                                    label = { Text("Public Table") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldAccent,
                                        selectedLabelColor = MaroonDeepest
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Boot Stake (Virtual Coins):", style = MaterialTheme.typography.labelLarge, color = WarmSubtext)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(100L, 250L, 500L, 1000L).forEach { boot ->
                                    FilterChip(
                                        selected = selectedBoot == boot,
                                        onClick = { selectedBoot = boot },
                                        label = { Text("$boot") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GoldPrimary,
                                            selectedLabelColor = MaroonDeepest
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val mode = if (isPrivate) "private_room" else "teen_patti_classic"
                                    viewModel.createOnlineRoom(mode, isPrivate, selectedBoot, onEnterRoom)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("create_room_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Room & Get Room ID", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Join by Room ID
                item {
                    GoldSectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Join Room with Room ID", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = joinCode,
                                    onValueChange = { joinCode = it.uppercase().take(10) },
                                    placeholder = { Text("e.g. RP4829") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = GoldBorder,
                                        focusedTextColor = IvoryText,
                                        unfocusedTextColor = IvoryText
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_room_code_input")
                                )
                                Button(
                                    onClick = { viewModel.joinRoomByCode(joinCode, onEnterRoom) },
                                    enabled = joinCode.trim().length >= 4,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("join_room_button")
                                ) {
                                    Icon(Icons.Filled.Login, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Join", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (myRooms.isNotEmpty()) {
                    item {
                        Text("Your Active Rooms", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    }
                    items(myRooms, key = { "my_${it.roomCode}" }) { room ->
                        RoomListRow(room = room, onJoin = { onEnterRoom(room.roomCode) })
                    }
                }

                item {
                    Text("Open Public Tables", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                }

                if (publicRooms.isEmpty()) {
                    item {
                        GoldSectionCard {
                            Text(
                                text = "No open tables right now. Tap Quick Matchmaking or Create Room to open a new live table!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSubtext,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(publicRooms, key = { "pub_${it.roomCode}" }) { room ->
                        RoomListRow(
                            room = room,
                            onJoin = { viewModel.joinRoomByCode(room.roomCode, onEnterRoom) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomListRow(
    room: GameRoom,
    onJoin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaroonElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (room.privateRoom) Icons.Filled.Lock else Icons.Filled.Group,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Room ${room.roomCode} • ${if (room.privateRoom) "Private" else "Public"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(
                    text = "Boot: ${room.bootAmount} • Players: ${room.playerUids.size}/5 • ${room.status.uppercase()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSubtext
                )
            }
            Button(
                onClick = onJoin,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) {
                Text("Enter", fontWeight = FontWeight.Bold)
            }
        }
    }
}
