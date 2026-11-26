package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.GameRoom
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.EntertainmentBadge
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel

data class GameModeTile(
    val id: String,
    val title: String,
    val badge: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val drawableRes: Int? = null
)

@Composable
fun LobbyScreen(
    viewModel: RoyalPattiViewModel,
    onOpenGameMode: (String) -> Unit,
    onOpenAddCoins: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenFreeSpin: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenAccountModal: () -> Unit,
    onOpenNotice: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onReconnectRoom: (String) -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()

    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.readFlag } ?: 0
    val activeReconnectRoom: GameRoom? = (myRoomsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == "waiting" || it.status == "playing" }

    val gameModes = listOf(
        GameModeTile(
            id = "teen_patti_classic",
            title = "Teen Patti Classic",
            badge = "LIVE ONLINE",
            subtitle = "Real-time 3-card tables",
            icon = Icons.Filled.Casino,
            gradientStart = Color(0xFFB31B36),
            gradientEnd = Color(0xFF4F0918),
            drawableRes = R.drawable.img_teen_patti_banner_1795702304171
        ),
        GameModeTile(
            id = "private_room",
            title = "Private Friend Room",
            badge = "ONLINE",
            subtitle = "Create or join Room ID",
            icon = Icons.Filled.Lock,
            gradientStart = Color(0xFF157A4C),
            gradientEnd = Color(0xFF0A3A24),
            drawableRes = R.drawable.img_poker_table_art_1795702304790
        ),
        GameModeTile(
            id = "teen_patti_practice",
            title = "Teen Patti Practice",
            badge = "SOLO AI",
            subtitle = "Sharpen skills vs bots",
            icon = Icons.Filled.Style,
            gradientStart = Color(0xFF9C540B),
            gradientEnd = Color(0xFF4B2404)
        ),
        GameModeTile(
            id = "poker_practice",
            title = "Poker Practice",
            badge = "SOLO AI",
            subtitle = "3-Card Royal Poker",
            icon = Icons.Filled.WorkspacePremium,
            gradientStart = Color(0xFF1F4E8C),
            gradientEnd = Color(0xFF0D2345)
        ),
        GameModeTile(
            id = "andar_bahar",
            title = "Andar Bahar Practice",
            badge = "FAST",
            subtitle = "Classic Joker card deal",
            icon = Icons.Filled.Celebration,
            gradientStart = Color(0xFF8C1B66),
            gradientEnd = Color(0xFF3E092C)
        ),
        GameModeTile(
            id = "ace_war",
            title = "Ace War",
            badge = "DUEL",
            subtitle = "High-card war & tie-break",
            icon = Icons.Filled.Stars,
            gradientStart = Color(0xFFA82020),
            gradientEnd = Color(0xFF470B0B)
        ),
        GameModeTile(
            id = "video_poker",
            title = "Video Poker Practice",
            badge = "5-CARD",
            subtitle = "Jacks or Better Draw",
            icon = Icons.Filled.VideogameAsset,
            gradientStart = Color(0xFF126E78),
            gradientEnd = Color(0xFF07343A)
        ),
        GameModeTile(
            id = "card_puzzle",
            title = "Card Puzzle",
            badge = "BRAIN",
            subtitle = "Make 24 with 4 cards",
            icon = Icons.Filled.Extension,
            gradientStart = Color(0xFF5D3494),
            gradientEnd = Color(0xFF281345)
        ),
        GameModeTile(
            id = "daily_challenge",
            title = "Daily Challenge",
            badge = "BONUS",
            subtitle = "3-round streak reward",
            icon = Icons.Filled.EmojiEvents,
            gradientStart = Color(0xFF9E700B),
            gradientEnd = Color(0xFF473003),
            drawableRes = R.drawable.img_lucky_spin_art_1795702304244
        )
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            LobbyBottomBar(
                unreadInbox = unreadCount,
                onSupport = onOpenSupport,
                onInbox = onOpenInbox,
                onSignInAccount = onOpenAccountModal,
                onNotice = onOpenNotice,
                onSettings = onOpenSettings,
                onProfile = onOpenProfile
            )
        }
    ) { innerPadding ->
        RoyalMaroonBackground(
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Header Profile & Wallet Bar
                when (val state = accountState) {
                    is UiState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = GoldBright, modifier = Modifier.size(28.dp))
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = state.message,
                            color = IvoryText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        val account = state.data
                        if (account != null) {
                            LobbyHeaderBar(
                                account = account,
                                onProfileClick = onOpenProfile,
                                onAddCoinsClick = onOpenAddCoins
                            )
                        }
                    }
                }

                // Quick Actions Strip (Invite, Free Spin, Ranking, Friends)
                QuickActionStrip(
                    onInvite = onOpenInvite,
                    onFreeSpin = onOpenFreeSpin,
                    onRanking = onOpenRanking,
                    onFriends = onOpenFriends
                )

                // Main Game Cards Grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (activeReconnectRoom != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ReconnectBanner(
                                room = activeReconnectRoom,
                                onReconnect = { onReconnectRoom(activeReconnectRoom.roomCode) }
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CARD CLUB TABLES",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright
                            )
                            EntertainmentBadge()
                        }
                    }

                    items(gameModes, key = { it.id }) { tile ->
                        GameModeCard(
                            tile = tile,
                            onClick = { onOpenGameMode(tile.id) }
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyHeaderBar(
    account: UserAccount,
    onProfileClick: () -> Unit,
    onAddCoinsClick: () -> Unit
) {
    val xpInLevel = (account.xp % 500L).toFloat() / 500f
    Surface(
        color = MaroonDeepest.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .testTag("lobby_profile_button")
                    .clickable(onClick = onProfileClick)
            ) {
                PlayerAvatarView(
                    avatarUrl = account.avatarUrl,
                    username = account.username,
                    size = 48.dp,
                    onlineStatus = "online"
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.username,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldPrimary
                        ) {
                            Text(
                                text = "LV ${account.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaroonDeepest,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { xpInLevel.coerceIn(0.05f, 1f) },
                        color = EmeraldAccent,
                        trackColor = MaroonCard,
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "ID: ${account.playerCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSubtext
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            CoinBalancePill(
                coins = account.coins,
                onAddClick = onAddCoinsClick
            )
        }
    }
}

@Composable
private fun QuickActionStrip(
    onInvite: () -> Unit,
    onFreeSpin: () -> Unit,
    onRanking: () -> Unit,
    onFriends: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionButton(
            label = "Invite",
            icon = Icons.Filled.Share,
            accentColor = Color(0xFF42A5F5),
            testTag = "quick_invite",
            onClick = onInvite,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Free Spin",
            icon = Icons.Filled.Stars,
            accentColor = GoldBright,
            testTag = "quick_free_spin",
            onClick = onFreeSpin,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Ranking",
            icon = Icons.Filled.EmojiEvents,
            accentColor = Color(0xFFFF8A65),
            testTag = "quick_ranking",
            onClick = onRanking,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            label = "Friends",
            icon = Icons.Filled.Group,
            accentColor = EmeraldAccent,
            testTag = "quick_friends",
            onClick = onFriends,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaroonCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.6f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReconnectBanner(
    room: GameRoom,
    onReconnect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldFelt,
        border = BorderStroke(1.5.dp, GoldBright),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReconnect)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Active Online Table: ${room.roomCode}",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(
                    text = "Tap to reconnect (${room.playerUids.size}/5 players)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSubtext
                )
            }
            Button(
                onClick = onReconnect,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Rejoin", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GameModeCard(
    tile: GameModeTile,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "pulse_${tile.id}")
    val badgeScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (tile.badge == "LIVE ONLINE") 1.06f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "badge_scale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.8f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .testTag("game_tile_${tile.id}")
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(tile.gradientStart, tile.gradientEnd)))
        ) {
            if (tile.drawableRes != null) {
                Image(
                    painter = painterResource(id = tile.drawableRes),
                    contentDescription = tile.title,
                    contentScale = ContentScale.Crop,
                    alpha = 0.38f,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MaroonDeepest.copy(alpha = 0.78f))
                        )
                    )
            )

            // Top badge
            Surface(
                shape = RoundedCornerShape(bottomEnd = 10.dp),
                color = if (tile.badge == "LIVE ONLINE") EmeraldAccent else GoldPrimary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .scale(badgeScale)
            ) {
                Text(
                    text = tile.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaroonDeepest,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            // Decorative Icon
            Icon(
                imageVector = tile.icon,
                contentDescription = null,
                tint = GoldBright.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
            )

            // Title & Subtitle
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LobbyBottomBar(
    unreadInbox: Int,
    onSupport: () -> Unit,
    onInbox: () -> Unit,
    onSignInAccount: () -> Unit,
    onNotice: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    Surface(
        color = MaroonDeepest,
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavButton("Support", Icons.Filled.HeadsetMic, "nav_support", 0, onSupport, Modifier.weight(1f))
            BottomNavButton("Inbox", Icons.Filled.Inbox, "nav_inbox", unreadInbox, onInbox, Modifier.weight(1f))
            BottomNavButton("Sign In", Icons.Filled.AccountCircle, "nav_signin", 0, onSignInAccount, Modifier.weight(1f))
            BottomNavButton("Notice", Icons.Filled.Campaign, "nav_notice", 0, onNotice, Modifier.weight(1f))
            BottomNavButton("Settings", Icons.Filled.Settings, "nav_settings", 0, onSettings, Modifier.weight(1f))
            BottomNavButton("Profile", Icons.Filled.Person, "nav_profile", 0, onProfile, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BottomNavButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(containerColor = RubyAccent, contentColor = IvoryText) {
                        Text(badgeCount.coerceAtMost(99).toString(), fontSize = 9.sp)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = GoldBright,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = WarmSubtext,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
