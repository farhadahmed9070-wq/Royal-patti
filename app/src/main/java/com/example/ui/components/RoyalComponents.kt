package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.PlayingCard
import com.example.ui.theme.CardFaceCream
import com.example.ui.theme.CardSuitBlack
import com.example.ui.theme.CardSuitRed
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MaroonCard
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.MaroonSurface
import com.example.ui.theme.WarmSubtext
import java.text.NumberFormat
import java.util.Locale

fun formatCoins(amount: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(amount)
}

@Composable
fun RoyalMaroonBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaroonSurface,
                        MaroonDark,
                        MaroonDeepest
                    )
                )
            )
    ) {
        content()
    }
}

@Composable
fun RoyalTopBar(
    title: String,
    coins: Long? = null,
    onBack: (() -> Unit)? = null,
    onAddCoins: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = MaroonCard,
                border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.65f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_button")
                    .clickable(onClick = onBack)
            ) {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = GoldBright
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (coins != null) {
            CoinBalancePill(coins = coins, onAddClick = onAddCoins)
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun CoinBalancePill(
    coins: Long,
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaroonDeepest.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, GoldPrimary),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = if (onAddClick != null) 4.dp else 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Virtual Coins",
                tint = GoldBright,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatCoins(coins),
                style = MaterialTheme.typography.labelLarge,
                color = IvoryText,
                maxLines = 1
            )
            if (onAddClick != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = EmeraldAccent,
                    modifier = Modifier
                        .size(26.dp)
                        .testTag("add_coins_button")
                        .clickable(onClick = onAddClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Free Virtual Coins",
                            tint = MaroonDeepest,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerAvatarView(
    avatarUrl: String,
    username: String,
    size: Dp = 48.dp,
    onlineStatus: String? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size)) {
        val shape = CircleShape
        val borderMod = Modifier
            .fillMaxSize()
            .clip(shape)
            .border(2.dp, GoldPrimary, shape)
            .background(MaroonElevated)

        if (avatarUrl.startsWith("http")) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "$username avatar",
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.img_royal_avatar_default_1795702306156),
                error = painterResource(R.drawable.img_royal_avatar_default_1795702306156),
                modifier = borderMod
            )
        } else {
            val drawableId = when (avatarUrl) {
                "preset:wheel" -> R.drawable.img_lucky_spin_art_1795702304244
                "preset:cards" -> R.drawable.img_poker_table_art_1795702304790
                else -> R.drawable.img_royal_avatar_default_1795702306156
            }
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "$username avatar",
                contentScale = ContentScale.Crop,
                modifier = borderMod
            )
        }

        if (onlineStatus != null) {
            val dotColor = when (onlineStatus) {
                "online" -> EmeraldAccent
                "in_game" -> GoldBright
                else -> Color(0xFF7D6B6D)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).dp.coerceAtLeast(10.dp))
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.5.dp, MaroonDeepest, CircleShape)
            )
        }
    }
}

@Composable
fun PlayingCardView(
    card: PlayingCard?,
    faceUp: Boolean,
    selected: Boolean = false,
    width: Dp = 56.dp,
    height: Dp = 80.dp,
    onClick: (() -> Unit)? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(),
        label = "card_scale"
    )
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (faceUp) CardFaceCream else MaroonElevated
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = if (selected) GoldBright else if (faceUp) GoldRich else GoldBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 8.dp else 4.dp),
        modifier = Modifier
            .size(width = width, height = height)
            .scale(scale)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (faceUp && card != null) {
            val suitColor = if (card.suit.isRed) CardSuitRed else CardSuitBlack
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.TopStart)) {
                    Text(
                        text = card.rank.label,
                        color = suitColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (width.value * 0.25f).sp,
                        lineHeight = (width.value * 0.26f).sp
                    )
                    Text(
                        text = card.suit.symbol,
                        color = suitColor,
                        fontSize = (width.value * 0.22f).sp,
                        lineHeight = (width.value * 0.23f).sp
                    )
                }
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = (width.value * 0.42f).sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                Text(
                    text = card.rank.label,
                    color = suitColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = (width.value * 0.19f).sp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        } else {
            // Ornate Royal Back
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    .background(
                        Brush.linearGradient(listOf(MaroonCard, MaroonDeepest)),
                        RoundedCornerShape(5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♠",
                    color = GoldBright.copy(alpha = 0.85f),
                    fontSize = (width.value * 0.36f).sp
                )
            }
        }
    }
}

@Composable
fun GoldSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaroonCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.55f)),
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
fun EntertainmentBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaroonElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Text(
            text = "Virtual Coins Only • Free Entertainment",
            style = MaterialTheme.typography.labelSmall,
            color = WarmSubtext,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
