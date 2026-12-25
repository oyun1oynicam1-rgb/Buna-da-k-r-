package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.example.data.VoraCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomsScreen(
    vm: VoraViewModel,
    s: VoraStrings,
    onEnterRoom: (room: VoiceRoom, stealth: Boolean) -> Unit,
    onOpenVip: () -> Unit,
) {
    val roomsState by vm.liveRooms.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val usersState by vm.activeUsers.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val users = remember(usersState) {
        (usersState as? UiState.Success)?.data.orEmpty().sortedByDescending { it.diamonds }
    }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val bonusClaimed = prefs.lastDailyClaimDate == today

    var selectedMode by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var stealthEntry by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showLeaderboardSheet by remember { mutableStateOf(false) }
    var passcodeTarget by remember { mutableStateOf<VoiceRoom?>(null) }
    var passcodeInput by remember { mutableStateOf("") }
    var passcodeError by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Vora Live",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = s.liveRoomsTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    WalletPillRow(
                        coins = profile?.coins ?: 0L,
                        diamonds = profile?.diamonds ?: 0L,
                        coinsLabel = s.coinsLabel,
                        diamondsLabel = s.diamondsLabel,
                        modifier = Modifier.clickable(onClick = onOpenVip),
                    )
                }
            }

            // Editorial Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { showCreateDialog = true }
                        .testTag("hero_rooms_banner"),
                ) {
                    VoraImage(
                        imageKey = "hero",
                        contentDescription = "Canlı sesli sahne banner",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to Color(0xE60E0B1A),
                                    0.6f to Color(0x880E0B1A),
                                    1f to Color.Transparent,
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(color = CoralRose, shape = RoundedCornerShape(50)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    LiveEqualizerBars(color = Color.White)
                                    Text("CANLI", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            if (profile != null) {
                                VipBadgeChip(profile.vipLevel, profile.aristocracyTier)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sesinle Sahneye Çık",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("hero_create_room_btn"),
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.createRoom, style = MaterialTheme.typography.labelLarge)
                                }
                                Surface(
                                    color = if (bonusClaimed) LiveEmerald.copy(alpha = 0.25f) else ChampagneGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clickable { vm.claimDailyBonus() }
                                        .testTag("daily_bonus_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = if (bonusClaimed) LiveEmerald else ChampagneGold, modifier = Modifier.size(16.dp))
                                        Text(
                                            if (bonusClaimed) "Alındı ✓" else s.dailyBonus,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (bonusClaimed) LiveEmerald else ChampagneGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search / Invite Code + Stealth Toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Oda adı veya davet kodu (ör. VORA26)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_search_input"),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                                Text(s.privacyEntry, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Switch(
                                checked = stealthEntry,
                                onCheckedChange = { stealthEntry = it },
                                modifier = Modifier.testTag("stealth_entry_switch"),
                            )
                        }
                    }
                }
            }

            // Room Modes Filter Bar
            item {
                val modes = listOf(
                    "ALL" to "Tümü",
                    "VOICE" to "Sesli",
                    "VIDEO" to "Görüntülü",
                    "DUET" to "Düet",
                    "KARAOKE" to "Karaoke",
                    "GAMES" to "Oyun",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(modes) { (key, label) ->
                        FilterChip(
                            selected = selectedMode == key,
                            onClick = { selectedMode = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }

            // Events Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.eventsTitle, style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(VoraCatalog.events) { ev ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.width(252.dp),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(ev.title, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                                        Text(ev.endLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                                        Text(
                                            ev.rewardText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Leaderboard Spotlight
            if (users.isNotEmpty()) {
                item {
                    LeaderboardCard(
                        title = s.leaderboardTitle,
                        users = users.take(3),
                        onClick = { showLeaderboardSheet = true },
                    )
                }
            }

            // Live Rooms List
            item {
                Text(s.liveRoomsTitle, style = MaterialTheme.typography.titleLarge)
            }

            when (val st = roomsState) {
                UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(st.message, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                is UiState.Success -> {
                    val filtered = st.data.filter { r ->
                        val matchesMode = selectedMode == "ALL" || r.mode == selectedMode
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() || r.title.contains(q, true) || r.inviteCode.equals(q, true) || r.ownerName.contains(q, true)
                        matchesMode && matchesQuery && (!r.privacyHidden || r.ownerId == vm.currentUserId)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CoralRose, modifier = Modifier.size(36.dp))
                                    Text("Henüz bu filtrede oda yok", style = MaterialTheme.typography.titleMedium)
                                    Text("İlk sesli odayı sen aç ve arkadaşlarını davet et.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.createRoom)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { room ->
                            RoomCard(
                                room = room,
                                lockedLabel = s.lockedRoom,
                                onClick = {
                                    if (room.locked && room.ownerId != vm.currentUserId && room.roomPasscode.isNotBlank()) {
                                        passcodeInput = ""
                                        passcodeError = false
                                        passcodeTarget = room
                                    } else {
                                        onEnterRoom(room, stealthEntry)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = CoralRose,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_create_room"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = s.createRoom)
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, topic, mode, coverKey, locked, pass, hidden ->
                showCreateDialog = false
                vm.createRoom(title, topic, mode, coverKey, locked, pass, hidden) { createdRoom ->
                    onEnterRoom(createdRoom, stealthEntry)
                }
            },
        )
    }

    if (showLeaderboardSheet) {
        var sortBy by remember { mutableStateOf("DIAMONDS") }
        val ranked = remember(users, sortBy) {
            when (sortBy) {
                "VIP" -> users.sortedWith(compareByDescending<UserProfile> { it.vipLevel }.thenByDescending { it.diamonds })
                "FOLLOWERS" -> users.sortedByDescending { it.followersCount }
                else -> users.sortedByDescending { it.diamonds }
            }.take(20)
        }
        ModalBottomSheet(onDismissRequest = { showLeaderboardSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(s.leaderboardTitle, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = sortBy == "DIAMONDS", onClick = { sortBy = "DIAMONDS" }, label = { Text("Elmas") })
                    FilterChip(selected = sortBy == "VIP", onClick = { sortBy = "VIP" }, label = { Text("VIP") })
                    FilterChip(selected = sortBy == "FOLLOWERS", onClick = { sortBy = "FOLLOWERS" }, label = { Text("Takipçi") })
                }
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ranked.indices.toList(), key = { ranked[it].userId }) { idx ->
                        val u = ranked[idx]
                        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (idx == 0) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                                FramedAvatar(imageKey = u.avatarKey, customUri = u.customAvatarUri, frameStyle = u.frameStyle, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("ID: ${u.numericVoraId} · VIP ${u.vipLevel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    when (sortBy) {
                                        "VIP" -> "VIP ${u.vipLevel}"
                                        "FOLLOWERS" -> "${u.followersCount}"
                                        else -> "💎 ${u.diamonds}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    passcodeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { passcodeTarget = null },
            title = { Text("Şifreli Oda · ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bu odaya girmek için oda şifresini girin.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = { passcodeInput = it; passcodeError = false },
                        label = { Text("Şifre") },
                        singleLine = true,
                    )
                    AnimatedVisibility(visible = passcodeError) {
                        Text("Hatalı şifre!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (passcodeInput == target.roomPasscode) {
                        passcodeTarget = null
                        onEnterRoom(target, stealthEntry)
                    } else {
                        passcodeError = true
                    }
                }) { Text("Gir") }
            },
            dismissButton = {
                TextButton(onClick = { passcodeTarget = null }) { Text("İptal") }
            },
        )
    }
}

@Composable
private fun RoomCard(room: VoiceRoom, lockedLabel: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("room_card_${room.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                VoraImage(
                    imageKey = room.coverKey,
                    contentDescription = room.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            if (room.mode == "VIDEO" || room.mode == "DUET") Icons.Rounded.Videocam else Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = LiveEmerald,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(room.mode, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (room.locked) {
                        Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = lockedLabel, tint = CoralRose, modifier = Modifier.size(12.dp))
                                Text(lockedLabel, style = MaterialTheme.typography.labelSmall, color = CoralRose)
                            }
                        }
                    }
                }
                Text(
                    text = room.topic.ifBlank { "Sunucu: ${room.ownerName}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        LiveEqualizerBars(color = LiveEmerald)
                        Icon(Icons.Rounded.People, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text("${room.onlineCount}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            "#${room.inviteCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardCard(title: String, users: List<UserProfile>, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Text("Tümü →", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                users.forEachIndexed { idx, u ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            FramedAvatar(
                                imageKey = u.avatarKey,
                                customUri = u.customAvatarUri,
                                frameStyle = if (idx == 0) "GOLD" else u.frameStyle,
                                size = 48.dp,
                            )
                            Surface(color = if (idx == 0) ChampagneGold else ElectricViolet, shape = CircleShape) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(u.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("💎 ${u.diamonds}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, topic: String, mode: String, coverKey: String, locked: Boolean, pass: String, hidden: Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("VOICE") }
    var coverKey by remember { mutableStateOf("hero") }
    var locked by remember { mutableStateOf(false) }
    var passcode by remember { mutableStateOf("") }
    var hidden by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Oda Aç") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Oda Başlığı") }, singleLine = true)
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Konu") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("VOICE", "VIDEO", "DUET", "KARAOKE", "GAMES")) { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("hero" to "Stüdyo", "cafe" to "Boğaz", "music" to "Mikrofon", "vip" to "Altın")) { (k, label) ->
                        FilterChip(selected = coverKey == k, onClick = { coverKey = k }, label = { Text(label) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Şifreli Oda", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
                AnimatedVisibility(visible = locked) {
                    OutlinedTextField(value = passcode, onValueChange = { passcode = it }, label = { Text("Oda Şifresi") }, singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gizli Oda", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hidden, onCheckedChange = { hidden = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title.ifBlank { "Vora Sohbet" }, topic, mode, coverKey, locked, passcode, hidden) },
                modifier = Modifier.testTag("confirm_create_room_btn"),
            ) { Text("Odayı Başlat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}
