package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DailyMission
import com.example.data.model.UiState
import com.example.game.SoundEffectsManager
import com.example.ui.components.GoldSectionCard
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
import com.example.ui.components.formatCoins
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun DailyRewardsAndSpinScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val missionsState by viewModel.missionsState.collectAsStateWithLifecycle()
    val historyState by viewModel.coinHistoryState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val account = (accountState as? UiState.Success)?.data
    val missions = (missionsState as? UiState.Success)?.data ?: emptyList()
    val rewardHistory = ((historyState as? UiState.Success)?.data ?: emptyList())
        .filter { it.entryType in setOf("daily_reward", "free_spin", "mission") }
        .take(8)

    val today = viewModel.todayKey()
    val dailyClaimed = account?.lastDailyClaimDay == today
    val spinUsedToday = account?.lastSpinDay == today

    val wheelPrizes = listOf(500L, 1000L, 250L, 2500L, 750L, 5000L, 300L, 1500L)
    val sliceColors = listOf(
        Color(0xFFB71C1C), GoldPrimary, EmeraldAccent, Color(0xFF6A1B9A),
        RubyAccent, Color(0xFF00838F), Color(0xFFD84315), Color(0xFF1565C0)
    )

    var targetRotation by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
        label = "wheel_spin"
    )

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(
                title = "Daily Rewards & Spin",
                coins = account?.coins ?: 0L,
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Free Spin Wheel
                item {
                    GoldSectionCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Stars, contentDescription = null, tint = GoldBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Daily Free Fortune Spin", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier.size(210.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(196.dp)
                                        .align(Alignment.Center)
                                        .rotate(animatedRotation)
                                ) {
                                    val sweep = 360f / wheelPrizes.size
                                    wheelPrizes.forEachIndexed { idx, _ ->
                                        drawArc(
                                            color = sliceColors[idx % sliceColors.size],
                                            startAngle = idx * sweep - 90f,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            size = Size(size.width, size.height)
                                        )
                                    }
                                    drawCircle(
                                        color = GoldBright,
                                        radius = size.minDimension * 0.14f,
                                        center = Offset(size.width / 2f, size.height / 2f)
                                    )
                                }
                                // Top Pointer Triangle
                                Canvas(modifier = Modifier.size(24.dp)) {
                                    val path = Path().apply {
                                        moveTo(size.width / 2f, size.height)
                                        lineTo(0f, 0f)
                                        lineTo(size.width, 0f)
                                        close()
                                    }
                                    drawPath(path, color = GoldBright)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Prizes: 250 to 5,000 free virtual coins!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSubtext
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (isSpinning || spinUsedToday) return@Button
                                    isSpinning = true
                                    val prizeIndex = Random.nextInt(wheelPrizes.size)
                                    val prize = wheelPrizes[prizeIndex]
                                    val sweep = 360f / wheelPrizes.size
                                    val extra = 1440f + (360f - (prizeIndex * sweep + sweep / 2f))
                                    targetRotation += extra
                                    scope.launch {
                                        repeat(10) {
                                            SoundEffectsManager.playWheelTick()
                                            delay(240)
                                        }
                                        delay(450)
                                        viewModel.claimFreeSpin(prize)
                                        isSpinning = false
                                    }
                                },
                                enabled = !isSpinning && !spinUsedToday,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("spin_wheel_button")
                            ) {
                                Text(
                                    text = if (spinUsedToday) "Free Spin Claimed Today" else if (isSpinning) "Spinning..." else "Spin Free Wheel!",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Daily Login + Emergency Free Refill
                item {
                    GoldSectionCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = EmeraldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Daily Login & Free Refill", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                            }
                            Button(
                                onClick = { viewModel.claimDailyLogin() },
                                enabled = !dailyClaimed,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_daily_login_button")
                            ) {
                                Text(
                                    text = if (dailyClaimed) "Daily +1,500 Coins Claimed" else "Claim +1,500 Daily Login Coins",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if ((account?.coins ?: 10000L) < 5000L) {
                                Button(
                                    onClick = { viewModel.claimFreeCoinRefill() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Low Balance Boost: Claim +2,000 Free Coins", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Daily Missions
                item {
                    Text("Daily Missions", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                }
                items(missions, key = { it.id }) { mission ->
                    MissionCard(mission = mission, onClaim = { viewModel.claimMission(mission) })
                }

                if (rewardHistory.isNotEmpty()) {
                    item {
                        Text("Recent Reward History", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    }
                    items(rewardHistory, key = { it.id }) { entry ->
                        GoldSectionCard {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(entry.counterpartyName, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                    Text(entry.details, style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                                }
                                Text("+${formatCoins(entry.amount)}", style = MaterialTheme.typography.titleMedium, color = EmeraldAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: DailyMission,
    onClaim: () -> Unit
) {
    val pct = (mission.progress.toFloat() / mission.target.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val canClaim = !mission.claimedFlag && mission.progress >= mission.target

    GoldSectionCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(mission.title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = WarmSubtext)
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    color = EmeraldAccent,
                    trackColor = MaroonDeepest,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text("${mission.progress}/${mission.target} • Reward: ${mission.rewardCoins} coins", style = MaterialTheme.typography.labelSmall, color = GoldBright)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onClaim,
                enabled = canClaim,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) {
                Text(if (mission.claimedFlag) "Claimed" else "Claim", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RankingScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val coins = (accountState as? UiState.Success)?.data?.coins ?: 0L
    val players = (leaderboardState as? UiState.Success)?.data ?: emptyList()

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = "Club Ranking", coins = coins, onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(players, key = { _, p -> p.userId }) { idx, player ->
                    val isMe = player.userId == viewModel.currentUserId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMe) MaroonElevated else MaroonCard.copy(alpha = 0.9f),
                        border = BorderStroke(if (isMe) 1.5.dp else 1.dp, if (idx < 3 || isMe) GoldBright else GoldBorder.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (idx < 3) GoldBright else WarmSubtext,
                                modifier = Modifier.width(42.dp)
                            )
                            PlayerAvatarView(player.avatarUrl, player.username, size = 44.dp, onlineStatus = player.onlineStatus)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "${player.username} (You)" else player.username,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = "LV ${player.level} • Wins: ${player.gamesWon} • ${player.playerCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSubtext
                                )
                            }
                            Text(
                                text = formatCoins(player.coins),
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
