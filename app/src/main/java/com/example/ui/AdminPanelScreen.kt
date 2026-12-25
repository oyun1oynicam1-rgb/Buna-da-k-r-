package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

@Composable
fun AdminPanelScreen(vm: VoraViewModel, s: VoraStrings, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val allRooms by vm.allRoomsStaff.collectAsStateWithLifecycle()
    val allUsers by vm.allUsersStaff.collectAsStateWithLifecycle()
    val allAgencies by vm.allAgenciesStaff.collectAsStateWithLifecycle()
    val allTickets by vm.allTicketsStaff.collectAsStateWithLifecycle()
    val logs by vm.modLogs.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val role = profile?.role ?: "USER"
    val isStaff = role in listOf("MODERATOR", "DEVELOPER", "ADMIN")
    val isAdmin = role == "ADMIN"
    val isDevOrAdmin = role in listOf("DEVELOPER", "ADMIN")

    var selectedTab by remember { mutableStateOf("ROOMS") }
    var coinAdjustTarget by remember { mutableStateOf<UserProfile?>(null) }
    var coinDeltaStr by remember { mutableStateOf("500") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.adminTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Aktif Yetki: $role", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Surface(color = if (isStaff) LiveEmerald.copy(alpha = 0.2f) else CoralRose.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                            Text(
                                if (isStaff) "YETKİLİ" else "SALT OKUNUR",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStaff) LiveEmerald else CoralRose,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        "• Moderatör: Oda banlama/açma, kullanıcı susturma/yasaklama, talep inceleme.\n" +
                            "• Geliştirici: Moderatör yetkileri + sistem metrikleri ve denetim logları.\n" +
                            "• Admin: Tüm yetkiler + rol atama, ajans/bayilik onay ve sanal jeton yönetimi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!isStaff) {
            item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Bu panel yalnızca yetkili moderatör, geliştirici ve yönetici hesaplarına açıktır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            // Live KPI Strip
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Kullanıcı", "${allUsers.size}", ElectricViolet, Modifier.weight(1f))
                    AdminKpiCard("Oda", "${allRooms.size}", CoralRose, Modifier.weight(1f))
                    AdminKpiCard("Ajans", "${allAgencies.size}", ChampagneGold, Modifier.weight(1f))
                    AdminKpiCard("Talep", "${allTickets.count { it.status == "OPEN" }}", LiveEmerald, Modifier.weight(1f))
                }
            }

            // Section Tabs
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val tabs = buildList {
                        add("ROOMS" to "Odalar (${allRooms.size})")
                        add("USERS" to "Kullanıcılar (${allUsers.size})")
                        add("AGENCIES" to "Ajanslar (${allAgencies.size})")
                        add("TICKETS" to "Talepler (${allTickets.size})")
                        if (isDevOrAdmin) add("LOGS" to "Loglar (${logs.size})")
                    }
                    items(tabs) { (key, label) ->
                        FilterChip(selected = selectedTab == key, onClick = { selectedTab = key }, label = { Text(label) })
                    }
                }
            }

            when (selectedTab) {
                "ROOMS" -> {
                    if (allRooms.isEmpty()) {
                        item { Text("Kayıtlı oda bulunmuyor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(allRooms, key = { it.id }) { r ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${r.ownerName} · #${r.inviteCode} · ${r.mode} · ${r.onlineCount} kişi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(r.status)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (r.status != "LIVE") {
                                            Button(onClick = { vm.staffSetRoomStatus(r.id, "LIVE") }) { Text("Aç") }
                                        }
                                        if (r.status != "BANNED") {
                                            OutlinedButton(onClick = { vm.staffSetRoomStatus(r.id, "BANNED") }) { Text("Banla") }
                                        }
                                        OutlinedButton(onClick = { vm.staffSetRoomStatus(r.id, "CLOSED") }) { Text("Kapat") }
                                        TextButton(onClick = { vm.deleteRoom(r.id) }) { Text("Sil", color = CoralRose) }
                                    }
                                }
                            }
                        }
                    }
                }

                "USERS" -> {
                    items(allUsers, key = { it.userId }) { u ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("ID: ${u.numericVoraId} · ${u.role} · 🪙 ${u.coins} · 💎 ${u.diamonds}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(u.status)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (u.status != "ACTIVE") {
                                        Button(onClick = { vm.staffSetUserStatus(u.userId, "ACTIVE") }) { Text("Aktifleştir") }
                                    }
                                    if (u.status != "MUTED") {
                                        OutlinedButton(onClick = { vm.staffSetUserStatus(u.userId, "MUTED") }) { Text("Sustur") }
                                    }
                                    if (u.status != "BANNED" && u.userId != vm.currentUserId) {
                                        OutlinedButton(onClick = { vm.staffSetUserStatus(u.userId, "BANNED") }) { Text("Yasakla") }
                                    }
                                }
                                if (isAdmin) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        items(listOf("USER", "MODERATOR", "DEVELOPER", "ADMIN")) { targetRole ->
                                            FilterChip(
                                                selected = u.role == targetRole,
                                                onClick = { if (u.role != targetRole) vm.adminSetUserRole(u.userId, targetRole) },
                                                label = { Text(targetRole.take(3)) },
                                            )
                                        }
                                        item {
                                            OutlinedButton(onClick = {
                                                coinDeltaStr = "500"
                                                coinAdjustTarget = u
                                            }) { Text("🪙 Düzenle") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "AGENCIES" -> {
                    if (allAgencies.isEmpty()) {
                        item { Text("Kayıtlı ajans başvurusu yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(allAgencies, key = { it.id }) { a ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(a.name, style = MaterialTheme.typography.titleSmall)
                                            Text("${a.region} · Bayilik: ${a.resellerTier} · Üye: ${a.memberCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(a.status)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = { vm.staffSetAgencyStatus(a.id, "ACTIVE", "APPROVED") }) { Text("Onayla") }
                                        OutlinedButton(onClick = { vm.staffSetAgencyStatus(a.id, "ACTIVE", "NONE") }) { Text("Sadece Ajans") }
                                        OutlinedButton(onClick = { vm.staffSetAgencyStatus(a.id, "CLOSED", "NONE") }) { Text("Kapat") }
                                    }
                                }
                            }
                        }
                    }
                }

                "TICKETS" -> {
                    if (allTickets.isEmpty()) {
                        item { Text("Bekleyen destek / şikayet / KVKK talebi yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(allTickets, key = { it.id }) { t ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${t.category} · ${t.subject}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(t.status)
                                    }
                                    Text("${t.userName}: ${t.body}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (t.amountVirtual > 0L) {
                                        Text("Brüt: ${t.amountVirtual} · KDV: ${t.kdvAmount} · Net: ${t.netAmount}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (t.status == "OPEN") {
                                            OutlinedButton(onClick = { vm.staffSetTicketStatus(t.id, "IN_REVIEW") }) { Text("İncele") }
                                        }
                                        if (t.status != "RESOLVED") {
                                            Button(onClick = { vm.staffSetTicketStatus(t.id, "RESOLVED") }) { Text("Çözüldü") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "LOGS" -> {
                    if (logs.isEmpty()) {
                        item { Text("Henüz işlem kaydı yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(logs.take(40), key = { it.id }) { log ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${log.action} · ${log.actorRole}", style = MaterialTheme.typography.labelLarge, color = ElectricViolet)
                                    Text("${log.actorName} -> ${log.targetType}/${log.targetId}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    if (log.details.isNotBlank()) {
                                        Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    coinAdjustTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { coinAdjustTarget = null },
            title = { Text("Jeton Düzenle · ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mevcut bakiye: 🪙 ${target.coins}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = coinDeltaStr,
                        onValueChange = { coinDeltaStr = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text("Miktar (ör. 500 veya -200)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val delta = coinDeltaStr.toLongOrNull() ?: 0L
                        if (delta != 0L) vm.adminAdjustUserCoins(target.userId, delta)
                        coinAdjustTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = Color.Black),
                ) { Text("Uygula") }
            },
            dismissButton = { TextButton(onClick = { coinAdjustTarget = null }) { Text("İptal") } },
        )
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = tint, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val bg = when (status) {
        "LIVE", "ACTIVE", "RESOLVED", "APPROVED" -> LiveEmerald.copy(alpha = 0.2f)
        "BANNED", "CLOSED" -> CoralRose.copy(alpha = 0.2f)
        else -> ChampagneGold.copy(alpha = 0.2f)
    }
    val fg = when (status) {
        "LIVE", "ACTIVE", "RESOLVED", "APPROVED" -> LiveEmerald
        "BANNED", "CLOSED" -> CoralRose
        else -> ChampagneGold
    }
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(status, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
