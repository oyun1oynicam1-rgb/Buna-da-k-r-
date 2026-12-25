package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AchievementBadge
import com.example.data.UiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

@Composable
fun ProfileScreen(
    vm: VoraViewModel,
    s: VoraStrings,
    onOpenVip: () -> Unit,
    onOpenAgency: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val momentsState by vm.moments.collectAsStateWithLifecycle()
    val ledgerState by vm.giftLedger.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val joinedAnyRoom by vm.joinedAnyRoom.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val myMoments = (momentsState as? UiState.Success)?.data.orEmpty().filter { it.authorId == vm.currentUserId }
    val ledgerCount = (ledgerState as? UiState.Success)?.data.orEmpty().size
    var showEditDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null && profile != null) {
            vm.updateProfile(profile.displayName, profile.bio, profile.frameStyle, customAvatarUri = uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FramedAvatar(
                                imageKey = profile?.avatarKey ?: "hero",
                                customUri = profile?.customAvatarUri ?: "",
                                frameStyle = profile?.frameStyle ?: "AURORA",
                                size = 68.dp,
                                speaking = true,
                            )
                            TextButton(
                                onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.testTag("upload_avatar_btn"),
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Avatar", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(profile?.displayName ?: "Vora Üyesi", style = MaterialTheme.typography.headlineMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable {
                                    val id = profile?.numericVoraId.orEmpty()
                                    if (id.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Vora ID", id))
                                        vm.showMessage("Vora ID kopyalandı: $id")
                                    }
                                },
                            ) {
                                Text("ID: ${profile?.numericVoraId ?: "------"} · ${profile?.role ?: "USER"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "ID Kopyala", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                            }
                            if (profile != null) {
                                VipBadgeChip(profile.vipLevel, profile.aristocracyTier)
                            }
                            if (!profile?.bio.isNullOrBlank()) {
                                Text(profile?.bio.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_btn")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Profili Düzenle", tint = ChampagneGold)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatMini("Takipçi", "${profile?.followersCount ?: 0L}")
                        StatMini("Takip", "${profile?.followingCount ?: 0L}")
                        StatMini(s.coinsLabel, "${profile?.coins ?: 0L}", ChampagneGold)
                        StatMini(s.diamondsLabel, "${profile?.diamonds ?: 0L}", ElectricViolet)
                    }
                }
            }
        }

        // Achievement Badges (Real State)
        item {
            val badges = listOf(
                AchievementBadge("b1", "İlk Adım", "Vora hesabı açıldı", profile != null),
                AchievementBadge("b2", "Sahne Yıldızı", "Canlı odaya katıl", joinedAnyRoom),
                AchievementBadge("b3", "VIP Kulüp", "VIP 1+ seviyesine ulaş", (profile?.vipLevel ?: 0L) > 0L),
                AchievementBadge("b4", "Koleksiyoner", "İlk anını paylaş", myMoments.isNotEmpty()),
                AchievementBadge("b5", "Sosyal Kelebek", "İlk arkadaşı takip et", prefs.friendUserIds.isNotEmpty()),
                AchievementBadge("b6", "Güvenli Üye", "KVKK onayı tamamlandı", prefs.kvkkAccepted),
                AchievementBadge("b7", "Cömert Destekçi", "İlk hediye/işlem kaydı", ledgerCount > 0),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Başarı Rozetleri", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(badges) { b ->
                        Surface(
                            color = if (b.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = if (b.unlocked) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(b.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(b.desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Menu Action Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileMenuRow(Icons.Rounded.WorkspacePremium, s.vipTitle, "VIP 1-5, Aristokrasi & Jeton Mağazası", ChampagneGold, onOpenVip)
                ProfileMenuRow(Icons.Rounded.BusinessCenter, s.agencyTitle, "Ajans kurma & Coin Bayisi başvurusu", ElectricViolet, onOpenAgency)
                ProfileMenuRow(Icons.Rounded.Analytics, s.statsTitle, "Oda, hediye ve takipçi analizleri", LiveEmerald, onOpenStats)
                ProfileMenuRow(Icons.Rounded.SupportAgent, s.supportTitle, "Canlı destek, KVKK & KDV/fatura hesaplayıcı", CoralRose, onOpenSupport)
                ProfileMenuRow(Icons.Rounded.AdminPanelSettings, s.adminTitle, "Oda banlama, ajans onaylama & sistem logları", ChampagneGold, onOpenAdmin)
                ProfileMenuRow(Icons.Rounded.Settings, s.settingsTitle, "Tema, dil, ses kalitesi, bildirim & şifre", MaterialTheme.colorScheme.primary, onOpenSettings)
            }
        }

        // User's Past Moments
        if (myMoments.isNotEmpty()) {
            item { Text("Geçmiş Paylaşımlarım (${myMoments.size})", style = MaterialTheme.typography.titleMedium) }
            items(myMoments, key = { it.id }) { m ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(16.dp)) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        VoraImage(imageKey = m.imageKey, customUri = m.customImageUri, contentDescription = m.caption, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.caption, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            Text("❤ ${m.likesCount} · 💬 ${m.commentsCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        var name by remember { mutableStateOf(profile.displayName) }
        var bio by remember { mutableStateOf(profile.bio) }
        var frame by remember { mutableStateOf(profile.frameStyle) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Profili Özelleştir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Görünen Ad") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biyografi") }, minLines = 2)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("AURORA", "GOLD", "ROYAL", "EMERALD")) { f ->
                            FilterChip(selected = frame == f, onClick = { frame = f }, label = { Text(f) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateProfile(name, bio, frame)
                    showEditDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("İptal") } },
        )
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileMenuRow(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
