package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

@Composable
fun AgencyScreen(vm: VoraViewModel, s: VoraStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val agenciesState by vm.agencies.collectAsStateWithLifecycle()
    val agencies = (agenciesState as? UiState.Success)?.data.orEmpty()
    var name by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Türkiye") }
    var desc by remember { mutableStateOf("") }
    var requestReseller by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.agencyTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ajans Kur & Coin Bayiliği Başvurusu", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ajans Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Bölge") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Açıklama") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Coin Bayisi kriter başvurusu ekle", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = requestReseller, onCheckedChange = { requestReseller = it })
                    }
                    Button(
                        onClick = {
                            vm.applyAgency(name, region, desc, requestReseller)
                            name = ""; desc = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Başvuruyu Gönder") }
                }
            }
        }
        item { Text("Kayıtlı Ajanslar (${agencies.size})", style = MaterialTheme.typography.titleMedium) }
        items(agencies, key = { it.id }) { a ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.name, style = MaterialTheme.typography.titleSmall)
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                            Text(a.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                    Text("${a.region} · Bayilik: ${a.resellerTier} · Üye: ${a.memberCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SupportInvoiceScreen(vm: VoraViewModel, s: VoraStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ticketsState by vm.myTickets.collectAsStateWithLifecycle()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    var category by remember { mutableStateOf("SUPPORT") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var virtualAmountStr by remember { mutableStateOf("1000") }
    val virtualAmount = virtualAmountStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val kdv = (virtualAmount * 20L) / 100L
    val net = (virtualAmount - kdv).coerceAtLeast(0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.supportTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Sanal puan hesaplaması ve %20 KDV özeti.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("KDV & Fatura Hesaplayıcı", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    OutlinedTextField(value = virtualAmountStr, onValueChange = { virtualAmountStr = it.filter(Char::isDigit) }, label = { Text("Sanal Puan / Tutar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Brüt: $virtualAmount", style = MaterialTheme.typography.bodySmall)
                        Text("KDV (%20): $kdv", style = MaterialTheme.typography.bodySmall, color = CoralRose)
                        Text("Net: $net", style = MaterialTheme.typography.titleSmall, color = LiveEmerald)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Yeni Destek / Rapor / KVKK Talebi", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SUPPORT", "INVOICE_DEMO", "REPORT", "KVKK").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.take(7)) })
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Konu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Açıklama") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.submitTicket(category, subject, body, if (category == "INVOICE_DEMO") virtualAmount else 0L)
                            subject = ""; body = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Talebi Gönder") }
                }
            }
        }
        items(tickets, key = { it.id }) { t ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${t.subject} (${t.status})", style = MaterialTheme.typography.titleSmall)
                    Text("${t.category} · ${t.body}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (t.amountVirtual > 0L) {
                        Text("Brüt: ${t.amountVirtual} · KDV: ${t.kdvAmount} · Net: ${t.netAmount}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(vm: VoraViewModel, s: VoraStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val roomsState by vm.liveRooms.collectAsStateWithLifecycle()
    val momentsState by vm.moments.collectAsStateWithLifecycle()
    val ledgerState by vm.giftLedger.collectAsStateWithLifecycle()
    val usersState by vm.activeUsers.collectAsStateWithLifecycle()
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val moments = (momentsState as? UiState.Success)?.data.orEmpty()
    val ledger = (ledgerState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()

    val totalSent = remember(ledger) { ledger.filter { it.coinAmount < 0 }.sumOf { -it.coinAmount } }
    val totalEarned = remember(ledger) { ledger.filter { it.coinAmount > 0 }.sumOf { it.coinAmount } }
    val totalDiamonds = remember(ledger) { ledger.sumOf { it.diamondAmount } }

    // Real 7-day activity counts computed from Firestore timestamps
    val dailyData = remember(rooms, moments, ledger) {
        val nowMs = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val fmt = java.text.SimpleDateFormat("EEE", java.util.Locale("tr"))
        val timestamps = buildList {
            rooms.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
            moments.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
            ledger.mapNotNull { it.createdAt?.toDate()?.time }.forEach { add(it) }
        }
        (6 downTo 0).map { daysAgo ->
            val start = nowMs - (daysAgo + 1) * dayMs
            val end = nowMs - daysAgo * dayMs
            val count = timestamps.count { it in start..end }
            val label = fmt.format(java.util.Date(end))
            label to count
        }
    }
    val maxDaily = remember(dailyData) { (dailyData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.statsTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigStatCard("Canlı Odalar", "${rooms.size}", CoralRose, Modifier.weight(1f))
                BigStatCard("Anlar", "${moments.size}", ElectricViolet, Modifier.weight(1f))
                BigStatCard("Üyeler", "${users.size}", LiveEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigStatCard("Kazanılan", "$totalEarned", ChampagneGold, Modifier.weight(1f))
                BigStatCard("Harcanan", "$totalSent", CoralRose, Modifier.weight(1f))
                BigStatCard("Elmas", "$totalDiamonds", ElectricViolet, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Son 7 Gün Gerçek Etkileşim", style = MaterialTheme.typography.titleMedium)
                    val totalWeek = dailyData.sumOf { it.second }
                    if (totalWeek == 0) {
                        Text(
                            "Son 7 güne ait henüz aktivite kaydı yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val bw = size.width / (dailyData.size * 2f)
                            dailyData.forEachIndexed { idx, (_, count) ->
                                val ratio = (count.toFloat() / maxDaily.toFloat()).coerceIn(0.06f, 1f)
                                val bh = size.height * ratio
                                drawRoundRect(
                                    color = if (idx == dailyData.lastIndex) ChampagneGold else CoralRose,
                                    topLeft = Offset(idx * (bw * 2f) + bw / 2f, size.height - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(12f, 12f),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            dailyData.forEach { (d, cnt) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$cnt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigStatCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineLarge, color = tint, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
