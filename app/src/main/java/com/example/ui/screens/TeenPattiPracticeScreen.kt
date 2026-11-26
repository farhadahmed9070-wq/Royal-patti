package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.game.CardEngine
import com.example.game.PlayingCard
import com.example.game.SoundEffectsManager
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.PlayingCardView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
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
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class BotPlayer(
    val name: String,
    val avatar: String,
    val cards: List<PlayingCard>,
    val packed: Boolean = false,
    val lastAction: String = "Boot 100"
)

@Composable
fun TeenPattiPracticeScreen(
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val account = (accountState as? UiState.Success)?.data
    val myCoins = account?.coins ?: 10000L

    val boot = 100L
    var phase by remember { mutableStateOf("ready") } // ready, dealing, player_turn, ai_turn, finished
    var pot by remember { mutableLongStateOf(0L) }
    var currentStake by remember { mutableLongStateOf(boot) }
    var myContribution by remember { mutableLongStateOf(0L) }
    var myCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var seenCards by remember { mutableStateOf(false) }
    var dealtCount by remember { mutableIntStateOf(0) }
    var bots by remember { mutableStateOf<List<BotPlayer>>(emptyList()) }
    var resultText by remember { mutableStateOf("") }
    var roundWon by remember { mutableStateOf(false) }

    fun startNewHand() {
        val deck = CardEngine.shuffledDeck()
        myCards = deck.subList(0, 3)
        bots = listOf(
            BotPlayer("Raja", "preset:crown", deck.subList(3, 6)),
            BotPlayer("Priya", "preset:cards", deck.subList(6, 9)),
            BotPlayer("Vikram", "preset:wheel", deck.subList(9, 12))
        )
        seenCards = false
        currentStake = boot
        myContribution = boot
        pot = boot * 4L
        dealtCount = 0
        resultText = ""
        roundWon = false
        phase = "dealing"
    }

    LaunchedEffect(phase) {
        if (phase == "dealing") {
            for (i in 1..3) {
                SoundEffectsManager.playCardDeal()
                dealtCount = i
                delay(180)
            }
            phase = "player_turn"
        } else if (phase == "ai_turn") {
            delay(650)
            val updatedBots = bots.map { bot ->
                if (bot.packed) bot
                else {
                    val eval = CardEngine.evaluateTeenPattiHand(bot.cards)
                    val shouldPack = eval.category == 1 && Random.nextFloat() < 0.35f && bots.count { !it.packed } > 1
                    if (shouldPack) {
                        bot.copy(packed = true, lastAction = "Packed")
                    } else {
                        pot += currentStake
                        SoundEffectsManager.playChipClink()
                        bot.copy(lastAction = "Chaal $currentStake")
                    }
                }
            }
            bots = updatedBots
            if (updatedBots.all { it.packed }) {
                roundWon = true
                val net = pot - myContribution
                resultText = "All AI players packed! You win ${formatCoins(pot)} virtual coins!"
                phase = "finished"
                SoundEffectsManager.playWinFanfare()
                viewModel.settlePracticeOrSoloGame("Teen Patti Practice", net, won = true, isTeenPatti = true)
            } else {
                phase = "player_turn"
            }
        }
    }

    fun resolveShowdown() {
        val myEval = CardEngine.evaluateTeenPattiHand(myCards)
        val activeBots = bots.filter { !it.packed }
        val bestBot = activeBots.maxByOrNull { CardEngine.evaluateTeenPattiHand(it.cards).score }
        val bestBotEval = bestBot?.let { CardEngine.evaluateTeenPattiHand(it.cards) }

        if (bestBotEval == null || myEval.score >= bestBotEval.score) {
            roundWon = true
            val net = pot - myContribution
            resultText = "You Won ${formatCoins(pot)} coins with ${myEval.rankName}!"
            SoundEffectsManager.playWinFanfare()
            viewModel.settlePracticeOrSoloGame("Teen Patti Practice", net, won = true, isTeenPatti = true)
        } else {
            roundWon = false
            val net = -myContribution
            resultText = "${bestBot.name} won with ${bestBotEval.rankName} vs your ${myEval.rankName}."
            viewModel.settlePracticeOrSoloGame("Teen Patti Practice", net, won = false, isTeenPatti = true)
        }
        seenCards = true
        phase = "finished"
    }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(
                title = "Teen Patti Practice",
                coins = myCoins,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // AI Opponents
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val displayBots = if (bots.isEmpty()) {
                        listOf(
                            BotPlayer("Raja", "preset:crown", emptyList(), lastAction = "Ready"),
                            BotPlayer("Priya", "preset:cards", emptyList(), lastAction = "Ready"),
                            BotPlayer("Vikram", "preset:wheel", emptyList(), lastAction = "Ready")
                        )
                    } else bots

                    displayBots.forEach { bot ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaroonCard.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                PlayerAvatarView(bot.avatar, bot.name, size = 38.dp, onlineStatus = "online")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(bot.name, style = MaterialTheme.typography.labelLarge, color = IvoryText)
                                Text(
                                    text = bot.lastAction,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bot.packed) CrimsonAlert else GoldBright
                                )
                                if (bot.cards.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        bot.cards.take(dealtCount).forEach { c ->
                                            PlayingCardView(
                                                card = c,
                                                faceUp = phase == "finished" && !bot.packed,
                                                width = 28.dp,
                                                height = 40.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Emerald Felt Table Center
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    border = BorderStroke(3.dp, GoldPrimary),
                    shadowElevation = 10.dp,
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
                            if (phase == "ready") {
                                Icon(Icons.Filled.Casino, contentDescription = null, tint = GoldBright, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "PRACTICE TABLE • BOOT 100",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = GoldBright,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Practice 3-card Teen Patti against AI bots and earn bonus XP & virtual coins!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { startNewHand() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("deal_practice_button")
                                ) {
                                    Text("Deal Cards", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = "POT: ${formatCoins(pot)} COINS",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = GoldBright
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (phase) {
                                        "dealing" -> "Dealing cards..."
                                        "ai_turn" -> "Opponents are thinking..."
                                        "player_turn" -> "Your Turn • Stake: $currentStake"
                                        else -> "Showdown Complete"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText
                                )
                                if (resultText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaroonDeepest.copy(alpha = 0.88f),
                                        border = BorderStroke(1.5.dp, if (roundWon) EmeraldAccent else GoldBright)
                                    ) {
                                        Text(
                                            text = resultText,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (roundWon) EmeraldAccent else GoldBright,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { startNewHand() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
                                    ) {
                                        Text("Play Next Hand", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Player Hand & Action Controls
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
                                Text(account?.username ?: "You", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                val handLabel = if (seenCards && myCards.size == 3) {
                                    CardEngine.evaluateTeenPattiHand(myCards).rankName
                                } else "Blind"
                                Text(handLabel, style = MaterialTheme.typography.labelLarge, color = GoldBright)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val visibleCards = myCards.take(dealtCount)
                                if (visibleCards.isEmpty()) {
                                    repeat(3) { PlayingCardView(null, faceUp = false, width = 50.dp, height = 72.dp) }
                                } else {
                                    visibleCards.forEach { card ->
                                        PlayingCardView(card = card, faceUp = seenCards, width = 52.dp, height = 74.dp)
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = phase == "player_turn") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!seenCards) {
                                    OutlinedButton(
                                        onClick = { seenCards = true },
                                        border = BorderStroke(1.dp, GoldBright),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldBright)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("See", color = GoldBright, maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = {
                                        roundWon = false
                                        resultText = "You packed this hand (-$myContribution coins)."
                                        phase = "finished"
                                        viewModel.settlePracticeOrSoloGame("Teen Patti Practice", -myContribution, won = false, isTeenPatti = true)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = IvoryText),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Pack", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        val bet = if (seenCards) currentStake * 2L else currentStake
                                        myContribution += bet
                                        pot += bet
                                        SoundEffectsManager.playChipClink()
                                        phase = "ai_turn"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val bet = if (seenCards) currentStake * 2L else currentStake
                                    Text(if (seenCards) "Chaal $bet" else "Blind $bet", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        currentStake = (currentStake * 2L).coerceAtMost(boot * 8L)
                                        val bet = if (seenCards) currentStake * 2L else currentStake
                                        myContribution += bet
                                        pot += bet
                                        SoundEffectsManager.playChipClink()
                                        phase = "ai_turn"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("2x", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val bet = if (seenCards) currentStake * 2L else currentStake
                                        myContribution += bet
                                        pot += bet
                                        SoundEffectsManager.playChipClink()
                                        resolveShowdown()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaroonElevated, contentColor = GoldBright),
                                    border = BorderStroke(1.dp, GoldBright),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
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
}
