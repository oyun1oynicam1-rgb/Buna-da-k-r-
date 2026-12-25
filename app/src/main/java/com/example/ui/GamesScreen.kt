package com.example.ui

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DailyTrivia(val question: String, val options: List<String>, val correctIndex: Int)

private val triviaPool = listOf(
    DailyTrivia("Türkiye'nin en yüksek dağı hangisidir?", listOf("Erciyes", "Ağrı Dağı", "Kaçkar"), 1),
    DailyTrivia("Güneş sistemindeki en büyük gezegen hangisidir?", listOf("Satürn", "Jüpiter", "Neptün"), 1),
    DailyTrivia("İlk ses dalgası yayını hangi ortamda en hızlı ilerler?", listOf("Hava", "Su", "Çelik"), 2),
    DailyTrivia("İstanbul Boğazı hangi iki denizi birbirine bağlar?", listOf("Ege-Akdeniz", "Marmara-Karadeniz", "Ege-Karadeniz"), 1),
)

@Composable
fun GamesScreen(vm: VoraViewModel, s: VoraStrings) {
    val context = LocalContext.current
    val ludo by vm.ludoState.collectAsStateWithLifecycle()
    val ludoWins by vm.ludoWins.collectAsStateWithLifecycle()
    val wheelResult by vm.wheelResult.collectAsStateWithLifecycle()
    val rpsSummary by vm.rpsSummary.collectAsStateWithLifecycle()
    val rpsWins by vm.rpsWins.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val myVoraId = (profileState as? UiState.Success)?.data?.numericVoraId.orEmpty().ifBlank { "VORA" }

    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val spinsUsed = if (prefs.wheelSpinDate == today) prefs.wheelSpinsToday else 0
    val spinsLeft = (3 - spinsUsed).coerceAtLeast(0)
    val quizDone = prefs.lastQuizDate == today
    val todayTrivia = remember {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        triviaPool[dayOfYear % triviaPool.size]
    }

    var wheelAngle by remember { mutableFloatStateOf(0f) }
    val animAngle by animateFloatAsState(wheelAngle, tween(1100), label = "wheel")
    var couponCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.gamesTitle, style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Arkadaşlarınla oyna, günlük puanları topla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Vora Ludo
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, tint = CoralRose)
                            Text(s.ludoTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        Surface(color = ChampagneGold.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                            Text("Zafer: $ludoWins", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(CoralRose, CircleShape))
                            Text("Sen (${ludo.userPos}/24)", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(ElectricViolet, CircleShape))
                            Text("Rakip (${ludo.botPos}/24)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            (1..12).forEach { i ->
                                val color = when {
                                    i == ludo.userPos -> CoralRose
                                    i == ludo.botPos -> ElectricViolet
                                    i == 12 -> ChampagneGold.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                                Box(
                                    modifier = Modifier.weight(1f).height(22.dp).background(color, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$i", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            (13..24).forEach { i ->
                                val color = when {
                                    i == ludo.userPos -> CoralRose
                                    i == ludo.botPos -> ElectricViolet
                                    i == 24 -> ChampagneGold
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                                Box(
                                    modifier = Modifier.weight(1f).height(22.dp).background(color, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$i", style = MaterialTheme.typography.labelSmall, color = if (i == 24) Color.Black else Color.White)
                                }
                            }
                        }
                    }
                    Text(ludo.turnMessage, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Son Zar: 🎲 ${ludo.lastDice}", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Button(
                            onClick = { vm.rollLudoDice() },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                            modifier = Modifier.testTag("ludo_roll_btn"),
                        ) {
                            Text(if (ludo.winner.isEmpty()) "Zar At" else "Yeni Oyun")
                        }
                    }
                }
            }
        }

        // Daily Bonus Wheel (3 spins/day)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Stars, contentDescription = null, tint = ChampagneGold)
                            Text(s.wheelTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        Surface(color = if (spinsLeft > 0) LiveEmerald.copy(alpha = 0.2f) else CoralRose.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                            Text(
                                "Hak: $spinsLeft/3",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (spinsLeft > 0) LiveEmerald else CoralRose,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                        Canvas(modifier = Modifier.size(136.dp).rotate(animAngle)) {
                            val colors = listOf(CoralRose, ChampagneGold, ElectricViolet, LiveEmerald, CoralRose, ElectricViolet)
                            val sweep = 360f / colors.size
                            colors.forEachIndexed { idx, c ->
                                drawArc(c, startAngle = idx * sweep, sweepAngle = sweep, useCenter = true)
                            }
                        }
                        Canvas(modifier = Modifier.size(18.dp).align(Alignment.TopCenter)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width / 2f, size.height)
                                close()
                            }
                            drawPath(path, color = Color.White)
                        }
                        Surface(color = Color(0xFF0E0B1A), shape = CircleShape, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("V", style = MaterialTheme.typography.titleLarge, color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (wheelResult != null) {
                        Text(wheelResult!!, style = MaterialTheme.typography.titleMedium, color = LiveEmerald)
                    }
                    Button(
                        enabled = spinsLeft > 0,
                        onClick = {
                            vm.spinBonusWheel {
                                wheelAngle += (720..1080).random().toFloat()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("spin_wheel_btn"),
                    ) { Text(if (spinsLeft > 0) "Çarkı Çevir" else "Yarın Tekrar Gel") }
                }
            }
        }

        // Rock-Paper-Scissors Arena
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = ElectricViolet)
                            Text("Taş · Kağıt · Makas", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("Galibiyet: $rpsWins", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                    Text(rpsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TAŞ" to "🪨 Taş", "KAĞIT" to "📄 Kağıt", "MAKAS" to "✂ Makas").forEach { (key, label) ->
                            OutlinedButton(
                                onClick = { vm.playRps(key) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) { Text(label, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }

        // Daily Trivia Quiz
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = ChampagneGold)
                            Text("Günün Sorusu", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            if (quizDone) "Tamamlandı ✓" else "+40 Jeton",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (quizDone) LiveEmerald else ChampagneGold,
                        )
                    }
                    Text(todayTrivia.question, style = MaterialTheme.typography.bodyMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        todayTrivia.options.forEachIndexed { idx, option ->
                            OutlinedButton(
                                enabled = !quizDone,
                                onClick = { vm.claimQuizReward(idx == todayTrivia.correctIndex) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            ) { Text(option) }
                        }
                    }
                }
            }
        }

        // Coupons
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = ElectricViolet)
                        Text(s.couponsLabel, style = MaterialTheme.typography.titleMedium)
                    }
                    if (prefs.redeemedCoupons.isNotEmpty()) {
                        Text(
                            "Kullanılanlar: ${prefs.redeemedCoupons.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = couponCode, onValueChange = { couponCode = it }, placeholder = { Text("Kupon kodu") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { vm.redeemCoupon(couponCode); couponCode = "" }) { Text("Kullan") }
                    }
                }
            }
        }

        // Invite & Earn
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), shape = RoundedCornerShape(22.dp)) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = ChampagneGold)
                            Text(s.inviteEarn, style = MaterialTheme.typography.titleMedium)
                        }
                        Text("Davet kodun: $myVoraId", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Vora'ya katıl! Davet kodum: $myVoraId")
                        }
                        context.startActivity(Intent.createChooser(share, "Davet Paylaş"))
                    }) { Text("Paylaş") }
                }
            }
        }
    }
}
