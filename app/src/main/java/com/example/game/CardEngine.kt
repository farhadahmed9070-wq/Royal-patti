package com.example.game

import kotlin.math.abs
import kotlin.random.Random

enum class Suit(val symbol: String, val code: String, val isRed: Boolean, val order: Int) {
    SPADES("♠", "S", false, 4),
    HEARTS("♥", "H", true, 3),
    DIAMONDS("♦", "D", true, 2),
    CLUBS("♣", "C", false, 1)
}

enum class Rank(val label: String, val code: String, val value: Int) {
    TWO("2", "2", 2),
    THREE("3", "3", 3),
    FOUR("4", "4", 4),
    FIVE("5", "5", 5),
    SIX("6", "6", 6),
    SEVEN("7", "7", 7),
    EIGHT("8", "8", 8),
    NINE("9", "9", 9),
    TEN("10", "T", 10),
    JACK("J", "J", 11),
    QUEEN("Q", "Q", 12),
    KING("K", "K", 13),
    ACE("A", "A", 14)
}

data class PlayingCard(val rank: Rank, val suit: Suit) {
    val code: String get() = "${rank.code}${suit.code}"
    val display: String get() = "${rank.label}${suit.symbol}"
}

data class TeenPattiEvaluation(
    val category: Int, // 6=Trail, 5=PureSeq, 4=Seq, 3=Color, 2=Pair, 1=HighCard
    val rankName: String,
    val score: Long
)

data class Poker5Evaluation(
    val rankName: String,
    val multiplier: Int,
    val score: Long
)

data class CardPuzzleChallenge(
    val cards: List<PlayingCard>,
    val target: Int,
    val hint: String
)

object CardEngine {
    fun shuffledDeck(): List<PlayingCard> {
        val deck = mutableListOf<PlayingCard>()
        for (s in Suit.entries) {
            for (r in Rank.entries) {
                deck.add(PlayingCard(r, s))
            }
        }
        deck.shuffle()
        return deck
    }

    fun parseCode(code: String): PlayingCard? {
        if (code.length < 2) return null
        val rCode = code.substring(0, code.length - 1)
        val sCode = code.takeLast(1)
        val rank = Rank.entries.firstOrNull { it.code == rCode } ?: return null
        val suit = Suit.entries.firstOrNull { it.code == sCode } ?: return null
        return PlayingCard(rank, suit)
    }

    fun evaluateTeenPattiHand(cards: List<PlayingCard>): TeenPattiEvaluation {
        if (cards.size < 3) return TeenPattiEvaluation(0, "Incomplete", 0L)
        val sorted = cards.take(3).sortedByDescending { it.rank.value }
        val r1 = sorted[0].rank.value
        val r2 = sorted[1].rank.value
        val r3 = sorted[2].rank.value
        val sameSuit = sorted[0].suit == sorted[1].suit && sorted[1].suit == sorted[2].suit

        // Sequence check (A-K-Q highest, A-2-3 second highest, standard descending)
        val isAceLowSeq = r1 == 14 && r2 == 3 && r3 == 2
        val isNormalSeq = (r1 - 1 == r2 && r2 - 1 == r3)
        val isSeq = isAceLowSeq || isNormalSeq
        val seqHigh = when {
            r1 == 14 && r2 == 13 && r3 == 12 -> 14
            isAceLowSeq -> 13
            else -> r1
        }

        val kickerScore = (r1.toLong() * 256L) + (r2.toLong() * 16L) + r3.toLong()

        return when {
            r1 == r2 && r2 == r3 -> TeenPattiEvaluation(
                category = 6,
                rankName = "Trail (Trio)",
                score = 6_000_000L + r1 * 10_000L
            )
            isSeq && sameSuit -> TeenPattiEvaluation(
                category = 5,
                rankName = "Pure Sequence",
                score = 5_000_000L + seqHigh * 10_000L
            )
            isSeq -> TeenPattiEvaluation(
                category = 4,
                rankName = "Sequence",
                score = 4_000_000L + seqHigh * 10_000L
            )
            sameSuit -> TeenPattiEvaluation(
                category = 3,
                rankName = "Color (Flush)",
                score = 3_000_000L + kickerScore
            )
            r1 == r2 || r2 == r3 || r1 == r3 -> {
                val pairRank = if (r1 == r2 || r1 == r3) r1 else r2
                val kicker = if (r1 == r2) r3 else if (r2 == r3) r1 else r2
                TeenPattiEvaluation(
                    category = 2,
                    rankName = "Pair",
                    score = 2_000_000L + pairRank * 100L + kicker
                )
            }
            else -> TeenPattiEvaluation(
                category = 1,
                rankName = "High Card (${sorted[0].rank.label})",
                score = 1_000_000L + kickerScore
            )
        }
    }

    fun evaluateVideoPoker5(cards: List<PlayingCard>): Poker5Evaluation {
        if (cards.size < 5) return Poker5Evaluation("High Card", 0, 0L)
        val ranks = cards.map { it.rank.value }.sorted()
        val counts = cards.groupingBy { it.rank.value }.eachCount()
        val freq = counts.values.sortedDescending()
        val isFlush = cards.all { it.suit == cards.first().suit }
        val isWheel = ranks == listOf(2, 3, 4, 5, 14)
        val isStraight = isWheel || (0..3).all { ranks[it] + 1 == ranks[it + 1] }
        val isRoyal = isFlush && ranks == listOf(10, 11, 12, 13, 14)
        val hasJacksOrBetter = counts.any { (rank, cnt) -> cnt == 2 && rank >= 11 }

        return when {
            isRoyal -> Poker5Evaluation("Royal Flush", 250, 1000L)
            isFlush && isStraight -> Poker5Evaluation("Straight Flush", 50, 900L)
            freq == listOf(4, 1) -> Poker5Evaluation("Four of a Kind", 25, 800L)
            freq == listOf(3, 2) -> Poker5Evaluation("Full House", 9, 700L)
            isFlush -> Poker5Evaluation("Flush", 6, 600L)
            isStraight -> Poker5Evaluation("Straight", 4, 500L)
            freq == listOf(3, 1, 1) -> Poker5Evaluation("Three of a Kind", 3, 400L)
            freq == listOf(2, 2, 1) -> Poker5Evaluation("Two Pair", 2, 300L)
            hasJacksOrBetter -> Poker5Evaluation("Jacks or Better", 1, 200L)
            else -> Poker5Evaluation("No Payout", 0, ranks.last().toLong())
        }
    }

    fun generatePuzzle24(): CardPuzzleChallenge {
        val presets = listOf(
            listOf(3, 8, 3, 8) to "Try combining 8 and 3 with division or multiplication",
            listOf(4, 6, 2, 2) to "6 × 4 = 24, use the remaining 2s to make 1!",
            listOf(1, 5, 5, 5) to "(5 - 1 ÷ 5) × 5 = 24",
            listOf(2, 3, 4, 6) to "4 × 6 = 24, or (6 - 3 + 2)... try 3 × 8!",
            listOf(3, 4, 5, 6) to "(5 + 3 - 4) × 6 = 24",
            listOf(1, 2, 3, 4) to "1 × 2 × 3 × 4 = 24",
            listOf(2, 4, 6, 8) to "(6 ÷ 2) × 8 = 24... use 4 too!",
            listOf(5, 6, 7, 8) to "(7 - 5) × (8 + 4)... try (8 - 7 + 5) × 4"
        )
        val (nums, hint) = presets[Random.nextInt(presets.size)]
        val suits = Suit.entries.shuffled()
        val cards = nums.mapIndexed { idx, v ->
            val rank = Rank.entries.first { it.value == v }
            PlayingCard(rank, suits[idx % 4])
        }
        return CardPuzzleChallenge(cards = cards, target = 24, hint = hint)
    }

    fun evaluateSimpleExpression(expr: String): Double? {
        return try {
            val clean = expr.replace("×", "*").replace("÷", "/").replace(" ", "")
            ExpressionParser(clean).parse()
        } catch (_: Exception) {
            null
        }
    }

    fun isCloseTo24(value: Double?): Boolean {
        return value != null && abs(value - 24.0) < 0.0001
    }

    private val blockedWords = setOf(
        "fuck", "shit", "bitch", "asshole", "bastard", "dick", "cunt", "whore", "slut", "scam", "cheat"
    )

    fun moderateChatMessage(raw: String): String {
        var result = raw.trim()
        for (word in blockedWords) {
            val regex = Regex("\\b$word\\b", RegexOption.IGNORE_CASE)
            result = result.replace(regex) { match -> "*".repeat(match.value.length) }
        }
        return result
    }
}

private class ExpressionParser(private val s: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < s.length) s[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < s.length) throw IllegalArgumentException("Unexpected char")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> {
                    val d = parseFactor()
                    if (abs(d) < 1e-9) throw ArithmeticException("Divide by zero")
                    x /= d
                }
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        val startPos = pos
        val x: Double
        if (eat('('.code)) {
            x = parseExpression()
            if (!eat(')'.code)) throw IllegalArgumentException("Missing )")
        } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            x = s.substring(startPos, pos).toDouble()
        } else {
            throw IllegalArgumentException("Invalid syntax")
        }
        return x
    }
}
