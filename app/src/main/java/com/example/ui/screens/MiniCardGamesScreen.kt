package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.game.CardEngine
import com.example.game.PlayingCard
import com.example.game.SoundEffectsManager
import com.example.ui.components.GoldSectionCard
import com.example.ui.components.PlayingCardView
import com.example.ui.components.RoyalMaroonBackground
import com.example.ui.components.RoyalTopBar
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
import com.example.ui.theme.WarmSubtext
import com.example.ui.viewmodel.RoyalPattiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MiniCardGameScreen(
    gameMode: String,
    viewModel: RoyalPattiViewModel,
    onBack: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val coins = (accountState as? UiState.Success)?.data?.coins ?: 10000L

    val title = when (gameMode) {
        "poker_practice" -> "Poker Practice"
        "andar_bahar" -> "Andar Bahar Practice"
        "ace_war" -> "Ace War"
        "video_poker" -> "Video Poker Practice"
        "card_puzzle" -> "Card Puzzle"
        "daily_challenge" -> "Daily Challenge"
        else -> "Card Table"
    }

    RoyalMaroonBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RoyalTopBar(title = title, coins = coins, onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (gameMode) {
                    "poker_practice" -> PokerPracticeBoard(viewModel)
                    "andar_bahar" -> AndarBaharBoard(viewModel)
                    "ace_war" -> AceWarBoard(viewModel)
                    "video_poker" -> VideoPokerBoard(viewModel)
                    "card_puzzle" -> CardPuzzleBoard(viewModel)
                    "daily_challenge" -> DailyChallengeBoard(viewModel)
                    else -> PokerPracticeBoard(viewModel)
                }
            }
        }
    }
}

@Composable
private fun FeltArena(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(2.dp, GoldPrimary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.radialGradient(listOf(EmeraldTable, EmeraldFelt)))
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun PokerPracticeBoard(viewModel: RoyalPattiViewModel) {
    var playerCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var dealerCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var stage by remember { mutableStateOf("idle") } // idle, decision, done
    var message by remember { mutableStateOf("Place 200 virtual coin Ante to deal 3-Card Royal Poker.") }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DEALER HAND", style = MaterialTheme.typography.labelLarge, color = GoldBright)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dealerCards.isEmpty()) {
                    repeat(3) { PlayingCardView(null, faceUp = false) }
                } else {
                    dealerCards.forEach { PlayingCardView(it, faceUp = stage == "done") }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, style = MaterialTheme.typography.titleMedium, color = IvoryText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            Text("YOUR HAND", style = MaterialTheme.typography.labelLarge, color = GoldBright)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (playerCards.isEmpty()) {
                    repeat(3) { PlayingCardView(null, faceUp = false) }
                } else {
                    playerCards.forEach { PlayingCardView(it, faceUp = true) }
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        if (stage != "decision") {
            Button(
                onClick = {
                    val deck = CardEngine.shuffledDeck()
                    playerCards = deck.subList(0, 3)
                    dealerCards = deck.subList(3, 6)
                    stage = "decision"
                    SoundEffectsManager.playCardDeal()
                    val eval = CardEngine.evaluateTeenPattiHand(playerCards)
                    message = "You hold ${eval.rankName}. Play (+200) or Fold?"
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Deal Ante (200)", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = {
                    stage = "done"
                    message = "Folded hand (-200 virtual coins)."
                    viewModel.settlePracticeOrSoloGame("Poker Practice", -200L, won = false)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = IvoryText),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Fold")
            }
            Button(
                onClick = {
                    stage = "done"
                    val pEval = CardEngine.evaluateTeenPattiHand(playerCards)
                    val dEval = CardEngine.evaluateTeenPattiHand(dealerCards)
                    val won = pEval.score >= dEval.score
                    if (won) {
                        SoundEffectsManager.playWinFanfare()
                        message = "You Win +400! ${pEval.rankName} beats ${dEval.rankName}"
                        viewModel.settlePracticeOrSoloGame("Poker Practice", 400L, won = true)
                    } else {
                        message = "Dealer Wins (-400). ${dEval.rankName} beats ${pEval.rankName}"
                        viewModel.settlePracticeOrSoloGame("Poker Practice", -400L, won = false)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("Play (+200)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AndarBaharBoard(viewModel: RoyalPattiViewModel) {
    val scope = rememberCoroutineScope()
    var joker by remember { mutableStateOf<PlayingCard?>(null) }
    var andarCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var baharCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var isDealing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Pick Andar or Bahar to start! Stake: 250 coins.") }

    fun playAndarBahar(pick: String) {
        if (isDealing) return
        scope.launch {
            isDealing = true
            val deck = CardEngine.shuffledDeck().toMutableList()
            val j = deck.removeAt(0)
            joker = j
            andarCards = emptyList()
            baharCards = emptyList()
            statusText = "Joker is ${j.display}! Dealing..."
            SoundEffectsManager.playCardDeal()
            delay(350)

            var winnerSide = ""
            var turnAndar = true
            while (deck.isNotEmpty()) {
                val card = deck.removeAt(0)
                SoundEffectsManager.playCardDeal()
                if (turnAndar) {
                    andarCards = (andarCards + card).takeLast(4)
                    if (card.rank == j.rank) { winnerSide = "Andar"; break }
                } else {
                    baharCards = (baharCards + card).takeLast(4)
                    if (card.rank == j.rank) { winnerSide = "Bahar"; break }
                }
                turnAndar = !turnAndar
                delay(220)
            }

            val won = winnerSide == pick
            if (won) {
                SoundEffectsManager.playWinFanfare()
                statusText = "$winnerSide matched ${j.rank.label}! You won +250 coins!"
                viewModel.settlePracticeOrSoloGame("Andar Bahar Practice", 250L, won = true)
            } else {
                statusText = "$winnerSide matched ${j.rank.label}. Better luck next deal (-250)."
                viewModel.settlePracticeOrSoloGame("Andar Bahar Practice", -250L, won = false)
            }
            isDealing = false
        }
    }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("JOKER CARD", style = MaterialTheme.typography.labelLarge, color = GoldBright)
            Spacer(modifier = Modifier.height(6.dp))
            PlayingCardView(joker, faceUp = joker != null)
            Spacer(modifier = Modifier.height(14.dp))
            Text(statusText, style = MaterialTheme.typography.titleMedium, color = IvoryText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ANDAR", style = MaterialTheme.typography.labelLarge, color = GoldBright)
                    Spacer(modifier = Modifier.height(4.dp))
                    PlayingCardView(andarCards.lastOrNull(), faceUp = andarCards.isNotEmpty(), width = 50.dp, height = 72.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("BAHAR", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
                    Spacer(modifier = Modifier.height(4.dp))
                    PlayingCardView(baharCards.lastOrNull(), faceUp = baharCards.isNotEmpty(), width = 50.dp, height = 72.dp)
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = { playAndarBahar("Andar") },
            enabled = !isDealing,
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
            modifier = Modifier.weight(1f).height(52.dp)
        ) { Text("Bet Andar (250)", fontWeight = FontWeight.Bold) }
        Button(
            onClick = { playAndarBahar("Bahar") },
            enabled = !isDealing,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
            modifier = Modifier.weight(1f).height(52.dp)
        ) { Text("Bet Bahar (250)", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun AceWarBoard(viewModel: RoyalPattiViewModel) {
    var playerCard by remember { mutableStateOf<PlayingCard?>(null) }
    var houseCard by remember { mutableStateOf<PlayingCard?>(null) }
    var status by remember { mutableStateOf("Highest card wins! Stake 300 virtual coins.") }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYER", style = MaterialTheme.typography.labelLarge, color = GoldBright)
                    Spacer(modifier = Modifier.height(6.dp))
                    PlayingCardView(playerCard, faceUp = playerCard != null, width = 70.dp, height = 100.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("HOUSE", style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    PlayingCardView(houseCard, faceUp = houseCard != null, width = 70.dp, height = 100.dp)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(status, style = MaterialTheme.typography.titleMedium, color = IvoryText, textAlign = TextAlign.Center)
        }
    }

    Button(
        onClick = {
            val deck = CardEngine.shuffledDeck()
            val p = deck[0]
            val h = deck[1]
            playerCard = p
            houseCard = h
            SoundEffectsManager.playCardDeal()
            when {
                p.rank.value > h.rank.value -> {
                    SoundEffectsManager.playWinFanfare()
                    status = "${p.display} beats ${h.display}! You win +300 coins!"
                    viewModel.settlePracticeOrSoloGame("Ace War", 300L, won = true)
                }
                p.rank.value == h.rank.value -> {
                    SoundEffectsManager.playWinFanfare()
                    status = "WAR TIE! Both drew ${p.rank.label} — Royal War Bonus +600 coins!"
                    viewModel.settlePracticeOrSoloGame("Ace War", 600L, won = true)
                }
                else -> {
                    status = "${h.display} beats ${p.display}. House wins (-300 coins)."
                    viewModel.settlePracticeOrSoloGame("Ace War", -300L, won = false)
                }
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Text("Draw for Ace War (300)", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VideoPokerBoard(viewModel: RoyalPattiViewModel) {
    var deck by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var hand by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var held by remember { mutableStateOf(setOf<Int>()) }
    var stage by remember { mutableStateOf("idle") } // idle, hold, done
    var status by remember { mutableStateOf("Jacks or Better • Stake 100 coins") }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(status, style = MaterialTheme.typography.titleMedium, color = GoldBright, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hand.isEmpty()) {
                    repeat(5) { PlayingCardView(null, faceUp = false, width = 52.dp, height = 74.dp) }
                } else {
                    hand.forEachIndexed { idx, card ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PlayingCardView(
                                card = card,
                                faceUp = true,
                                selected = idx in held,
                                width = 52.dp,
                                height = 74.dp,
                                onClick = {
                                    if (stage == "hold") {
                                        held = if (idx in held) held - idx else held + idx
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (idx in held) "HOLD" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent
                            )
                        }
                    }
                }
            }
        }
    }

    if (stage != "hold") {
        Button(
            onClick = {
                val fresh = CardEngine.shuffledDeck()
                hand = fresh.take(5)
                deck = fresh.drop(5)
                held = emptySet()
                stage = "hold"
                SoundEffectsManager.playCardDeal()
                status = "Tap cards to HOLD, then press Draw!"
            },
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Deal 5 Cards (100)", fontWeight = FontWeight.Bold) }
    } else {
        Button(
            onClick = {
                var ptr = 0
                val drawn = hand.mapIndexed { idx, card ->
                    if (idx in held) card else deck[ptr++]
                }
                hand = drawn
                stage = "done"
                SoundEffectsManager.playCardDeal()
                val eval = CardEngine.evaluateVideoPoker5(drawn)
                if (eval.multiplier > 0) {
                    val net = (eval.multiplier * 100L)
                    SoundEffectsManager.playWinFanfare()
                    status = "${eval.rankName}! Won +$net virtual coins!"
                    viewModel.settlePracticeOrSoloGame("Video Poker Practice", net, won = true)
                } else {
                    status = "No payout this hand (-100 coins)."
                    viewModel.settlePracticeOrSoloGame("Video Poker Practice", -100L, won = false)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Draw Replacement Cards", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun CardPuzzleBoard(viewModel: RoyalPattiViewModel) {
    var puzzle by remember { mutableStateOf(CardEngine.generatePuzzle24()) }
    var expr by remember { mutableStateOf("") }
    var usedIndices by remember { mutableStateOf(setOf<Int>()) }
    var feedback by remember { mutableStateOf("Combine all 4 cards using +, -, ×, ÷ to equal 24!") }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TARGET: 24", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                puzzle.cards.forEachIndexed { idx, c ->
                    PlayingCardView(
                        card = c,
                        faceUp = true,
                        selected = idx in usedIndices,
                        width = 56.dp,
                        height = 80.dp,
                        onClick = {
                            if (idx !in usedIndices) {
                                usedIndices = usedIndices + idx
                                expr += c.rank.value.toString()
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaroonDeepest,
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = expr.ifBlank { "Tap cards & operators..." },
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(feedback, style = MaterialTheme.typography.bodyMedium, color = IvoryText, textAlign = TextAlign.Center)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("+", "-", "×", "÷", "(", ")").forEach { op ->
            OutlinedButton(
                onClick = { expr += op },
                contentPadding = PaddingValues(0.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.weight(1f).height(44.dp)
            ) { Text(op, color = GoldBright, fontWeight = FontWeight.Bold) }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expr = ""; usedIndices = emptySet() },
            modifier = Modifier.weight(1f)
        ) { Text("Clear", color = IvoryText) }
        OutlinedButton(
            onClick = { feedback = "Hint: ${puzzle.hint}" },
            modifier = Modifier.weight(1f)
        ) { Text("Hint", color = GoldBright) }
        Button(
            onClick = {
                val res = CardEngine.evaluateSimpleExpression(expr)
                if (usedIndices.size == 4 && CardEngine.isCloseTo24(res)) {
                    SoundEffectsManager.playWinFanfare()
                    feedback = "Solved! +400 virtual coins awarded!"
                    viewModel.settlePracticeOrSoloGame("Card Puzzle", 400L, won = true)
                    puzzle = CardEngine.generatePuzzle24()
                    expr = ""
                    usedIndices = emptySet()
                } else if (usedIndices.size < 4) {
                    feedback = "Use all 4 cards! (Currently ${usedIndices.size}/4)"
                } else {
                    feedback = "Result was ${res ?: "invalid"}, not 24. Try again!"
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MaroonDeepest),
            modifier = Modifier.weight(1.2f)
        ) { Text("Check 24", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun DailyChallengeBoard(viewModel: RoyalPattiViewModel) {
    var round by remember { mutableIntStateOf(1) }
    var wins by remember { mutableIntStateOf(0) }
    var playerHand by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var rivalHand by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
    var message by remember { mutableStateOf("Win 2 of 3 Royal Rounds to unlock the 1,000 Coin Challenge Chest!") }

    FeltArena {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DAILY CHALLENGE • ROUND $round / 3", style = MaterialTheme.typography.titleMedium, color = GoldBright)
            Text("Wins: $wins", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
            Spacer(modifier = Modifier.height(10.dp))
            if (playerHand.isNotEmpty()) {
                Text("YOUR HAND", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    playerHand.forEach { PlayingCardView(it, faceUp = true, width = 50.dp, height = 72.dp) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("CHALLENGER", style = MaterialTheme.typography.labelSmall, color = WarmSubtext)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rivalHand.forEach { PlayingCardView(it, faceUp = true, width = 50.dp, height = 72.dp) }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            Text(message, style = MaterialTheme.typography.bodyMedium, color = IvoryText, textAlign = TextAlign.Center)
        }
    }

    Button(
        onClick = {
            val deck = CardEngine.shuffledDeck()
            val p = deck.subList(0, 3)
            val r = deck.subList(3, 6)
            playerHand = p
            rivalHand = r
            SoundEffectsManager.playCardDeal()
            val pEval = CardEngine.evaluateTeenPattiHand(p)
            val rEval = CardEngine.evaluateTeenPattiHand(r)
            val wonRound = pEval.score >= rEval.score
            val nextWins = wins + if (wonRound) 1 else 0

            if (round >= 3) {
                if (nextWins >= 2) {
                    SoundEffectsManager.playWinFanfare()
                    message = "Challenge Complete ($nextWins/3 wins)! +1,000 bonus coins claimed!"
                    viewModel.settlePracticeOrSoloGame("Daily Challenge", 1000L, won = true)
                } else {
                    message = "Challenge Finished ($nextWins/3 wins). +150 participation coins!"
                    viewModel.settlePracticeOrSoloGame("Daily Challenge", 150L, won = false)
                }
                round = 1
                wins = 0
            } else {
                wins = nextWins
                round += 1
                message = if (wonRound) {
                    "Round won (${pEval.rankName} vs ${rEval.rankName})! Ready for next round."
                } else {
                    "Challenger took that round (${rEval.rankName}). Tap to continue!"
                }
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Text("Play Challenge Round", fontWeight = FontWeight.Bold)
    }
}
