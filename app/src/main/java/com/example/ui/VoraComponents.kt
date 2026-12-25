package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

fun drawableForKey(key: String): Int = when (key) {
    "cafe" -> R.drawable.img_moment_cafe
    "music" -> R.drawable.img_moment_music
    "vip" -> R.drawable.img_vip_crown
    "logo" -> R.drawable.ic_vora_logo
    else -> R.drawable.img_hero_rooms
}

@Composable
fun VoraImage(
    imageKey: String,
    customUri: String = "",
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val fallbackRes = drawableForKey(imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    val model: Any = if (customUri.isNotBlank()) customUri else fallbackRes
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun LiveEqualizerBars(
    color: Color = LiveEmerald,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val p1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val p2 by transition.animateFloat(0.95f, 0.3f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val p3 by transition.animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Canvas(modifier = modifier.size(width = 16.dp, height = 14.dp)) {
        val bars = if (active) listOf(p1, p2, p3) else listOf(0.2f, 0.2f, 0.2f)
        val bw = size.width / 5f
        bars.forEachIndexed { idx, frac ->
            val bh = size.height * frac
            val x = idx * (bw * 1.7f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f),
            )
        }
    }
}

@Composable
fun VipBadgeChip(vipLevel: Long, aristocracyTier: String = "NONE", modifier: Modifier = Modifier) {
    if (vipLevel <= 0L && aristocracyTier == "NONE") return
    val bg = when {
        aristocracyTier == "EMPEROR" || vipLevel >= 5 -> Brush.horizontalGradient(listOf(ChampagneGold, CoralRose))
        aristocracyTier == "KING" || vipLevel >= 3 -> Brush.horizontalGradient(listOf(ChampagneGold, ElectricViolet))
        else -> Brush.horizontalGradient(listOf(ElectricViolet, CoralRose))
    }
    val label = buildString {
        if (vipLevel > 0) append("VIP $vipLevel")
        if (aristocracyTier != "NONE") {
            if (isNotEmpty()) append(" · ")
            append(
                when (aristocracyTier) {
                    "KNIGHT" -> "Şövalye"
                    "DUKE" -> "Dük"
                    "KING" -> "Kral"
                    "EMPEROR" -> "İmparator"
                    else -> aristocracyTier
                }
            )
        }
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun FramedAvatar(
    imageKey: String,
    customUri: String = "",
    frameStyle: String = "AURORA",
    size: Dp = 56.dp,
    speaking: Boolean = false,
    contentDescription: String = "Avatar",
) {
    val ringBrush = when (frameStyle) {
        "GOLD" -> Brush.linearGradient(listOf(ChampagneGold, Color(0xFFFFE59A), ChampagneGold))
        "ROYAL" -> Brush.linearGradient(listOf(ChampagneGold, CoralRose, ElectricViolet))
        "EMERALD" -> Brush.linearGradient(listOf(LiveEmerald, ElectricViolet))
        else -> Brush.linearGradient(listOf(CoralRose, ElectricViolet))
    }
    val pulse = if (speaking) {
        val t = rememberInfiniteTransition(label = "ring")
        val a by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "a")
        a
    } else 1f

    Box(
        modifier = Modifier
            .size(size + 6.dp)
            .clip(CircleShape)
            .border(width = if (speaking) 3.dp else 2.dp, brush = ringBrush, shape = CircleShape)
            .padding(3.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        VoraImage(
            imageKey = imageKey,
            customUri = customUri,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        )
        if (speaking) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(LiveEmerald.copy(alpha = pulse))
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

@Composable
fun WalletPillRow(coins: Long, diamonds: Long, coinsLabel: String, diamondsLabel: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(50),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = coinsLabel, tint = ChampagneGold, modifier = Modifier.size(15.dp))
                Text("$coins", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(50),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = diamondsLabel, tint = ElectricViolet, modifier = Modifier.size(15.dp))
                Text("$diamonds", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
}

@Composable
fun AnimatedEntryBanner(visible: Boolean, text: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(CoralRose, ElectricViolet, ChampagneGold)))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GiftBurstOverlay(visible: Boolean, emoji: String, title: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.5f) + fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .border(2.dp, Brush.linearGradient(listOf(ChampagneGold, CoralRose)), RoundedCornerShape(28.dp)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(emoji, style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
        }
    }
}
