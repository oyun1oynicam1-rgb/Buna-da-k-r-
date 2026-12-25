package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.data.VoraCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

@Composable
fun VipStoreScreen(
    vm: VoraViewModel,
    s: VoraStrings,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val ledgerState by vm.giftLedger.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val ledger = (ledgerState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.vipTitle, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                WalletPillRow(profile?.coins ?: 0L, profile?.diamonds ?: 0L, s.coinsLabel, s.diamondsLabel)
            }
        }

        // Luxury VIP Hero Banner
        item {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp))) {
                VoraImage(imageKey = "vip", contentDescription = "VIP taç görseli", modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(listOf(Color(0xE60E0B1A), Color(0x660E0B1A), Color.Transparent))
                    )
                )
                Column(modifier = Modifier.padding(18.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ChampagneGold)
                    Column {
                        Text("Mevcut Statü: VIP ${profile?.vipLevel ?: 0L}", style = MaterialTheme.typography.headlineMedium, color = ChampagneGold)
                        Text("Aristokrasi: ${profile?.aristocracyTier ?: "NONE"}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
        }

        item { Text(s.storeTitle, style = MaterialTheme.typography.titleLarge) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Jeton Paketleri", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text(
                        "Yeni paketler yakında burada aktif olacak. Günlük bonus, mini oyunlar ve kuponlarla ücretsiz jeton kazanmaya devam edebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Text("VIP Seviyeleri", style = MaterialTheme.typography.titleLarge) }
        items(VoraCatalog.vipTiers) { tier ->
            val owned = (profile?.vipLevel ?: 0L) >= tier.level
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tier.title, style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        Text(tier.perk, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        enabled = !owned,
                        onClick = { vm.upgradeVip(tier.level.toLong(), tier.requiredCoins) },
                    ) { Text(if (owned) "Aktif" else "🪙 ${tier.requiredCoins}") }
                }
            }
        }

        item { Text("Aristokrasi Unvanları", style = MaterialTheme.typography.titleLarge) }
        items(VoraCatalog.aristocracyTiers) { a ->
            val owned = profile?.aristocracyTier == a.key
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall, color = ElectricViolet)
                        Text(a.entryEffect, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(enabled = !owned, onClick = { vm.unlockAristocracy(a.key, a.costCoins, a.title) }) {
                        Text(if (owned) "Açık" else "🪙 ${a.costCoins}")
                    }
                }
            }
        }

        item { Text("Şeffaf Hediye & Jeton Geçmişi", style = MaterialTheme.typography.titleLarge) }
        if (ledger.isEmpty()) {
            item { Text("Henüz işlem kaydı yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(ledger.take(15), key = { it.id }) { e ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.giftName, style = MaterialTheme.typography.titleSmall)
                            Text("${e.direction} · ${e.counterpartyName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = (if (e.coinAmount >= 0) "+" else "") + "${e.coinAmount} 🪙",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (e.coinAmount >= 0) LiveEmerald else CoralRose,
                        )
                    }
                }
            }
        }
    }
}
