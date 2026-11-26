package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UiState
import com.example.data.repository.FriendsAndCoinsRepository
import com.example.data.repository.MultiplayerRoomRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.authStateFlow
import com.example.data.repository.ensureFirebaseInitialized
import com.example.data.repository.signOutUser
import com.example.game.SoundEffectsManager
import com.example.ui.components.EntertainmentBadge
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoinHistoryScreen
import com.example.ui.screens.DailyRewardsAndSpinScreen
import com.example.ui.screens.FriendsAndTransferScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MiniCardGameScreen
import com.example.ui.screens.NoticeScreen
import com.example.ui.screens.PrivateRoomHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TeenPattiOnlineTableScreen
import com.example.ui.screens.TeenPattiPracticeScreen
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.RoyalPattiTheme
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_LOBBY = "lobby"
private const val ROUTE_ROOM_HUB = "room_hub/{mode}"
private const val ROUTE_ONLINE_TABLE = "online_table/{roomCode}"
private const val ROUTE_PRACTICE_TEEN_PATTI = "practice_teen_patti"
private const val ROUTE_MINI_GAME = "mini_game/{mode}"
private const val ROUTE_FRIENDS = "friends"
private const val ROUTE_REWARDS = "rewards"
private const val ROUTE_RANKING = "ranking"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_COIN_HISTORY = "coin_history"
private const val ROUTE_INBOX = "inbox"
private const val ROUTE_NOTICE = "notice"
private const val ROUTE_SUPPORT = "support"
private const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoyalPattiTheme {
                RoyalPattiAppRoot()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        SoundEffectsManager.updateMusicState(false)
    }
}

@Composable
private fun RoyalPattiAppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { ensureFirebaseInitialized(context) }

    if (!firebaseReady) {
        AuthScreen(
            firebaseConfigured = false,
            onAuthSuccess = {}
        )
        return
    }

    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            firebaseConfigured = true,
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            AuthenticatedRoyalPattiApp(uid = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedRoyalPattiApp(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RoyalPattiViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RoyalPattiViewModel(
                    currentUserId = uid,
                    playerRepo = PlayerRepository(db),
                    friendsRepo = FriendsAndCoinsRepository(db),
                    roomRepo = MultiplayerRoomRepository(db),
                    prefsRepo = PreferencesRepository(app)
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val account = (accountState as? UiState.Success)?.data

    var showAccountModal by remember { mutableStateOf(false) }
    var showInviteModal by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_LOBBY
        ) {
            composable(ROUTE_LOBBY) {
                LobbyScreen(
                    viewModel = viewModel,
                    onOpenGameMode = { mode ->
                        when (mode) {
                            "teen_patti_classic" -> navController.navigate("room_hub/teen_patti_classic")
                            "private_room" -> navController.navigate("room_hub/private_room")
                            "teen_patti_practice" -> navController.navigate(ROUTE_PRACTICE_TEEN_PATTI)
                            else -> navController.navigate("mini_game/$mode")
                        }
                    },
                    onOpenAddCoins = { navController.navigate(ROUTE_REWARDS) },
                    onOpenInvite = { showInviteModal = true },
                    onOpenFreeSpin = { navController.navigate(ROUTE_REWARDS) },
                    onOpenRanking = { navController.navigate(ROUTE_RANKING) },
                    onOpenFriends = { navController.navigate(ROUTE_FRIENDS) },
                    onOpenSupport = { navController.navigate(ROUTE_SUPPORT) },
                    onOpenInbox = { navController.navigate(ROUTE_INBOX) },
                    onOpenAccountModal = { showAccountModal = true },
                    onOpenNotice = { navController.navigate(ROUTE_NOTICE) },
                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                    onOpenProfile = { navController.navigate(ROUTE_PROFILE) },
                    onReconnectRoom = { roomCode -> navController.navigate("online_table/$roomCode") }
                )
            }

            composable(
                route = ROUTE_ROOM_HUB,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode") ?: "private_room"
                PrivateRoomHubScreen(
                    viewModel = viewModel,
                    initialMode = mode,
                    onBack = { navController.popBackStack() },
                    onEnterRoom = { roomCode -> navController.navigate("online_table/$roomCode") }
                )
            }

            composable(
                route = ROUTE_ONLINE_TABLE,
                arguments = listOf(navArgument("roomCode") { type = NavType.StringType })
            ) { backStackEntry ->
                val roomCode = backStackEntry.arguments?.getString("roomCode") ?: ""
                TeenPattiOnlineTableScreen(
                    roomCode = roomCode,
                    viewModel = viewModel,
                    onExitToLobby = {
                        navController.popBackStack(ROUTE_LOBBY, inclusive = false)
                    }
                )
            }

            composable(ROUTE_PRACTICE_TEEN_PATTI) {
                TeenPattiPracticeScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = ROUTE_MINI_GAME,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode") ?: "poker_practice"
                MiniCardGameScreen(
                    gameMode = mode,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_FRIENDS) {
                FriendsAndTransferScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onInviteToRoom = { friend ->
                        val activeCode = viewModel.activeRoomId.value
                        if (!activeCode.isNullOrBlank()) {
                            viewModel.inviteFriendToRoom(friend, activeCode)
                            navController.navigate("online_table/$activeCode")
                        } else {
                            viewModel.createOnlineRoom(
                                gameMode = "private_room",
                                privateRoom = true,
                                bootAmount = 100L
                            ) { newCode ->
                                viewModel.inviteFriendToRoom(friend, newCode)
                                navController.navigate("online_table/$newCode")
                            }
                        }
                    }
                )
            }

            composable(ROUTE_REWARDS) {
                DailyRewardsAndSpinScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_RANKING) {
                RankingScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_PROFILE) {
                ProfileScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenFriends = { navController.navigate(ROUTE_FRIENDS) },
                    onOpenCoinHistory = { navController.navigate(ROUTE_COIN_HISTORY) }
                )
            }

            composable(ROUTE_COIN_HISTORY) {
                CoinHistoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_INBOX) {
                InboxScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onJoinInvitedRoom = { roomCode -> navController.navigate("online_table/$roomCode") },
                    onOpenFriends = { navController.navigate(ROUTE_FRIENDS) }
                )
            }

            composable(ROUTE_NOTICE) {
                NoticeScreen(onBack = { navController.popBackStack() })
            }

            composable(ROUTE_SUPPORT) {
                SupportScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSupport = { navController.navigate(ROUTE_SUPPORT) }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 72.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaroonCard,
                contentColor = IvoryText,
                actionColor = GoldBright,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }

    if (showAccountModal) {
        val email = runCatching { Firebase.auth.currentUser?.email }.getOrNull() ?: "Signed in with Google"
        AlertDialog(
            onDismissRequest = { showAccountModal = false },
            containerColor = MaroonCard,
            title = {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("Google Account", color = GoldBright)
                    Spacer(modifier = Modifier.height(4.dp))
                    EntertainmentBadge()
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = account?.username ?: "Royal Patti Player",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSubtext
                    )
                    Text(
                        text = "Player ID: ${account?.playerCode ?: "Syncing..."}",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                    Text(
                        text = "Your profile, virtual coins, friends, and online room progress are securely synced with Google Sign-In.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSubtext
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccountModal = false
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = { viewModel.setOfflineBeforeSignOut() }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = IvoryText)
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Switch Account", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountModal = false }) {
                    Text("Close", color = GoldBright)
                }
            }
        )
    }

    if (showInviteModal) {
        val playerCode = account?.playerCode ?: "ROYAL"
        AlertDialog(
            onDismissRequest = { showInviteModal = false },
            containerColor = MaroonCard,
            title = { Text("Invite Friends to Play", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Share your Player ID ($playerCode) so friends can add you, send virtual coins, and join your private Teen Patti tables.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                    Button(
                        onClick = {
                            showInviteModal = false
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Play Royal Patti with me! Search my Player ID $playerCode in Friends to connect and join my table."
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Invite to Royal Patti"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Player ID ($playerCode)", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showInviteModal = false
                            navController.navigate("room_hub/private_room")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Private Friend Room", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showInviteModal = false
                            navController.navigate(ROUTE_FRIENDS)
                        },
                        border = BorderStroke(1.dp, GoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = null, tint = GoldBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Friends List", color = GoldBright)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteModal = false }) {
                    Text("Close", color = IvoryText)
                }
            }
        )
    }
}
