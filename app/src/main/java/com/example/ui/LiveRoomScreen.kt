package com.example.ui

import android.Manifest
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GiftItem
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.data.VoraCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRoomScreen(
    room: VoiceRoom,
    stealth: Boolean,
    vm: VoraViewModel,
    onBack: () -> Unit,
    onSwitchRoom: (VoiceRoom) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activeRoomDoc by vm.activeRoomDoc.collectAsStateWithLifecycle()
    val roomsState by vm.liveRooms.collectAsStateWithLifecycle()
    val allLiveRooms = remember(roomsState) {
        (roomsState as? UiState.Success)?.data.orEmpty()
    }
    val activeRoom = remember(activeRoomDoc, room) {
        if (activeRoomDoc?.id == room.id) activeRoomDoc!! else room
    }

    val messages by vm.roomMessages.collectAsStateWithLifecycle()
    val muted by vm.mutedMic.collectAsStateWithLifecycle()
    val videoDuet by vm.videoDuetEnabled.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val isOwnerOrStaff = activeRoom.ownerId == vm.currentUserId || profile?.role in listOf("MODERATOR", "DEVELOPER", "ADMIN")

    var chatText by remember { mutableStateOf("") }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showSfxSheet by remember { mutableStateOf(false) }
    var showEditRoom by remember { mutableStateOf(false) }
    var showSeatSheet by remember { mutableStateOf(false) }
    var showRoomSwitcher by remember { mutableStateOf(false) }
    var showEntryBanner by remember { mutableStateOf(true) }
    var activeGiftBurst by remember { mutableStateOf<GiftItem?>(null) }
    var mySeatIndex by remember(room.id) { mutableIntStateOf(if (room.ownerId == vm.currentUserId) 0 else -1) }
    val chatListState = rememberLazyListState()

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleMic()
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleVideoDuet()
    }

    LaunchedEffect(room.id) {
        vm.enterRoom(room.id, stealth)
        delay(3000L)
        showEntryBanner = false
    }

    // Real-time auto-exit if room gets banned or closed while user is inside
    LaunchedEffect(activeRoomDoc?.id, activeRoomDoc?.status) {
        val doc = activeRoomDoc
        if (doc != null && doc.id == room.id && doc.status != "LIVE") {
            vm.showMessage(if (doc.status == "BANNED") "Bu oda moderatör tarafından kapatıldı." else "Oda yayını sonlandırıldı.")
            onBack()
        }
    }

    DisposableEffect(room.id) {
        onDispose { vm.leaveRoom(room.id) }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(activeGiftBurst) {
        if (activeGiftBurst != null) {
            delay(2200L)
            activeGiftBurst = null
        }
    }

    val moveToSeat: (Int) -> Unit = { targetIdx ->
        val safeIdx = targetIdx.coerceIn(0, 7)
        val ownerHoldsSeat0 = activeRoom.ownerId != vm.currentUserId && safeIdx == 0
        if (!ownerHoldsSeat0 && safeIdx != mySeatIndex) {
            val oldIdx = mySeatIndex
            mySeatIndex = safeIdx
            val actor = profile?.displayName ?: "Üye"
            val msg = if (oldIdx >= 0) {
                "$actor ${oldIdx + 1}. mikrofondan ${safeIdx + 1}. mikrofona geçti"
            } else {
                "$actor ${safeIdx + 1}. mikrofona geçti"
            }
            vm.sendRoomChat(activeRoom.id, msg, "SYSTEM")
        }
    }

    val stepDownMic: () -> Unit = {
        if (mySeatIndex >= 0) {
            val oldIdx = mySeatIndex
            mySeatIndex = -1
            val actor = profile?.displayName ?: "Üye"
            vm.sendRoomChat(activeRoom.id, "$actor ${oldIdx + 1}. mikrofondan indi", "SYSTEM")
            vm.showMessage("Mikrofondan indin")
        }
    }

    val stepSeatRelative: (Int) -> Unit = { dir ->
        val startIdx = if (mySeatIndex < 0) 0 else mySeatIndex
        val candidates = (1..8).map { (startIdx + dir * it + 80) % 8 }
        val next = candidates.firstOrNull { idx ->
            !(activeRoom.ownerId != vm.currentUserId && idx == 0) && idx != mySeatIndex
        }
        if (next != null) moveToSeat(next)
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        VoraImage(
            imageKey = activeRoom.coverKey,
            contentDescription = activeRoom.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianBg.copy(alpha = 0.72f),
                        0.5f to ObsidianBg.copy(alpha = 0.88f),
                        1f to ObsidianBg.copy(alpha = 0.97f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp),
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("room_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                    Column {
                        Text(activeRoom.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LiveEqualizerBars(color = LiveEmerald)
                            Text("${activeRoom.mode} · #${activeRoom.inviteCode}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD5CDE8))
                            Icon(Icons.Rounded.People, contentDescription = null, tint = Color(0xFFD5CDE8), modifier = Modifier.size(12.dp))
                            Text("${activeRoom.onlineCount}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD5CDE8))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showRoomSwitcher = true }, modifier = Modifier.testTag("room_switcher_btn")) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Oda Değiştir", tint = Color.White)
                    }
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Vora canlı odasına katıl: ${activeRoom.title} (#${activeRoom.inviteCode})")
                        }
                        context.startActivity(Intent.createChooser(share, "Davet Paylaş"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Paylaş", tint = Color.White)
                    }
                    if (isOwnerOrStaff) {
                        IconButton(onClick = { showEditRoom = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Oda Ayarları", tint = ChampagneGold)
                        }
                    }
                }
            }

            // Video Duet Split Banner
            if (videoDuet) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(104.dp).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(color = Color(0xFF1F1938), shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = CoralRose, modifier = Modifier.size(26.dp))
                                Text("Sen", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                    Surface(color = Color(0xFF231942), shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
                                Text(activeRoom.ownerName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Stage Mic Controls Bar (Switch seats / Step down)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { stepSeatRelative(-1) }, modifier = Modifier.testTag("prev_mic_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Önceki Mikrofon", tint = Color(0xFFD5CDE8), modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = if (mySeatIndex >= 0) "Mikrofon #${mySeatIndex + 1}" else "Dinleyici",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mySeatIndex >= 0) LiveEmerald else Color(0xFFD5CDE8),
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { stepSeatRelative(1) }, modifier = Modifier.testTag("next_mic_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Sonraki Mikrofon", tint = Color(0xFFD5CDE8), modifier = Modifier.size(18.dp))
                    }
                }
                if (mySeatIndex >= 0) {
                    Surface(
                        color = CoralRose.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = stepDownMic)
                            .testTag("step_down_mic_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.VoiceOverOff, contentDescription = "Mikrofondan İn", tint = Color(0xFFFFB4C2), modifier = Modifier.size(15.dp))
                            Text("Mikrofondan İn", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB4C2), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Surface(
                        color = LiveEmerald.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { stepSeatRelative(1) }
                            .testTag("take_mic_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Mikrofona Çık", tint = LiveEmerald, modifier = Modifier.size(15.dp))
                            Text("Mikrofona Çık", style = MaterialTheme.typography.labelSmall, color = LiveEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 8-Seat Voice Stage Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().height(176.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items((0 until 8).toList()) { idx ->
                    val isMine = idx == mySeatIndex
                    val isOwnerSeat = idx == 0 && activeRoom.ownerId != vm.currentUserId
                    val occupied = isMine || isOwnerSeat
                    val label = when {
                        isMine -> profile?.displayName ?: "Sen"
                        isOwnerSeat -> activeRoom.ownerName
                        else -> "${idx + 1}. Boş"
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!occupied) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable { moveToSeat(idx) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "${idx + 1}. mikrofona geç", tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (isMine) showSeatSheet = true
                                    },
                            ) {
                                FramedAvatar(
                                    imageKey = if (isMine) profile?.avatarKey ?: "hero" else "cafe",
                                    customUri = if (isMine) profile?.customAvatarUri.orEmpty() else "",
                                    frameStyle = if (idx == 0) "GOLD" else "AURORA",
                                    size = 50.dp,
                                    speaking = if (isMine) !muted else true,
                                    contentDescription = label,
                                )
                            }
                        }
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (isMine) ChampagneGold else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Staff Quick Moderation Bar
            if (isOwnerOrStaff) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = CoralRose.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.minimumInteractiveComponentSize().clickable {
                            vm.sendRoomChat(activeRoom.id, "Uyarı: Saygılı iletişim kurallarını koruyalım.", "SYSTEM")
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text("Uyarı Yayınla", style = MaterialTheme.typography.labelSmall, color = CoralRose)
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.minimumInteractiveComponentSize().clickable {
                            vm.staffSetRoomStatus(activeRoom.id, "CLOSED")
                            onBack()
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = Color(0xFFFF8AA0), modifier = Modifier.size(14.dp))
                            Text("Odayı Kapat", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF8AA0))
                        }
                    }
                }
            }

            // Live Room Chat Feed
            LazyColumn(
                state = chatListState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(messages, key = { it.id }) { m ->
                    val bg = when (m.kind) {
                        "GIFT" -> ChampagneGold.copy(alpha = 0.24f)
                        "ENTRY" -> ElectricViolet.copy(alpha = 0.24f)
                        "SYSTEM" -> CoralRose.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    Surface(color = bg, shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (m.senderVip > 0L) {
                                Text("V${m.senderVip}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (m.kind == "CHAT") "${m.senderName}: ${m.text}" else m.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = chatText,
                    onValueChange = { chatText = it },
                    placeholder = { Text("Mesaj yaz...", color = Color(0xFFB8AED4)) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).testTag("room_chat_input"),
                )
                IconButton(
                    onClick = {
                        vm.sendRoomChat(activeRoom.id, chatText)
                        chatText = ""
                    },
                    modifier = Modifier.background(CoralRose, CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = Color.White)
                }
                IconButton(
                    onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    modifier = Modifier.background(if (muted || mySeatIndex < 0) Color.White.copy(alpha = 0.12f) else LiveEmerald.copy(alpha = 0.25f), CircleShape),
                ) {
                    Icon(if (muted || mySeatIndex < 0) Icons.Rounded.MicOff else Icons.Rounded.Mic, contentDescription = "Mikrofon", tint = if (muted || mySeatIndex < 0) Color.White else LiveEmerald)
                }
                IconButton(
                    onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.background(if (videoDuet) ElectricViolet else Color.White.copy(alpha = 0.12f), CircleShape),
                ) {
                    Icon(if (videoDuet) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, contentDescription = "Düet Kamera", tint = Color.White)
                }
                IconButton(
                    onClick = { showSfxSheet = true },
                    modifier = Modifier.background(Color.White.copy(alpha = 0.12f), CircleShape),
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = "Ses Efekti", tint = ChampagneGold)
                }
                IconButton(
                    onClick = { showGiftSheet = true },
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(ChampagneGold, CoralRose)), CircleShape)
                        .testTag("open_gift_sheet_btn"),
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = "Hediye Gönder", tint = Color.White)
                }
            }
        }

        AnimatedEntryBanner(
            visible = showEntryBanner,
            text = if (stealth) "Gizli Giriş" else "${profile?.displayName ?: "Vora"} odaya katıldı",
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 90.dp),
        )

        GiftBurstOverlay(
            visible = activeGiftBurst != null,
            emoji = activeGiftBurst?.emoji ?: "",
            title = "${activeGiftBurst?.name ?: ""} gönderildi",
            modifier = Modifier.align(Alignment.Center),
        )
    }

    // Seat Options Bottom Sheet
    if (showSeatSheet) {
        ModalBottomSheet(onDismissRequest = { showSeatSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Mikrofon #${mySeatIndex + 1}", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = {
                        showSeatSheet = false
                        vm.toggleMic()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(if (muted) Icons.Rounded.Mic else Icons.Rounded.MicOff, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (muted) "Mikrofonu Aç" else "Mikrofonu Kapat")
                }
                OutlinedButton(
                    onClick = {
                        showSeatSheet = false
                        stepSeatRelative(1)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sonraki Mikrofona Geç")
                }
                Button(
                    onClick = {
                        showSeatSheet = false
                        stepDownMic()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.VoiceOverOff, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Mikrofondan İn")
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Quick Room Switcher Bottom Sheet
    if (showRoomSwitcher) {
        val otherRooms = allLiveRooms.filter { it.id != activeRoom.id && (!it.privacyHidden || it.ownerId == vm.currentUserId) }
        ModalBottomSheet(onDismissRequest = { showRoomSwitcher = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Aktif Odalara Geç", style = MaterialTheme.typography.titleLarge)
                if (otherRooms.isEmpty()) {
                    Text("Şu an başka aktif oda bulunmuyor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(otherRooms, key = { it.id }) { target ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    showRoomSwitcher = false
                                    if (target.locked && target.ownerId != vm.currentUserId) {
                                        vm.showMessage("Bu oda şifreli. Ana listeden şifreyle katılabilirsin.")
                                    } else {
                                        onSwitchRoom(target)
                                    }
                                },
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = LiveEmerald)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(target.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${target.ownerName} · ${target.mode} · ${target.onlineCount} kişi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showGiftSheet) {
        ModalBottomSheet(onDismissRequest = { showGiftSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Hediye Gönder", style = MaterialTheme.typography.titleLarge)
                    Text("🪙 ${profile?.coins ?: 0L}", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(220.dp),
                ) {
                    items(VoraCatalog.gifts) { gift ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.clickable {
                                vm.sendGiftInRoom(activeRoom.id, gift) {
                                    showGiftSheet = false
                                    activeGiftBurst = gift
                                }
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(gift.emoji, style = MaterialTheme.typography.headlineLarge)
                                Text(gift.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("🪙 ${gift.coinCost}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSfxSheet) {
        ModalBottomSheet(onDismissRequest = { showSfxSheet = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ses Efektleri", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VoraCatalog.soundEffects) { fx ->
                        Button(onClick = {
                            vm.sendRoomChat(activeRoom.id, "Ses efekti: $fx", "SYSTEM")
                            showSfxSheet = false
                        }) { Text(fx) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showEditRoom) {
        var editTitle by remember { mutableStateOf(activeRoom.title) }
        var editTopic by remember { mutableStateOf(activeRoom.topic) }
        var editMode by remember { mutableStateOf(activeRoom.mode) }
        var editCover by remember { mutableStateOf(activeRoom.coverKey) }
        var editLocked by remember { mutableStateOf(activeRoom.locked) }
        var editHidden by remember { mutableStateOf(activeRoom.privacyHidden) }
        var editPass by remember { mutableStateOf(activeRoom.roomPasscode) }
        AlertDialog(
            onDismissRequest = { showEditRoom = false },
            title = { Text("Oda Ayarları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Oda Adı") }, singleLine = true)
                    OutlinedTextField(value = editTopic, onValueChange = { editTopic = it }, label = { Text("Konu") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("VOICE", "VIDEO", "DUET", "KARAOKE", "GAMES")) { m ->
                            FilterChip(selected = editMode == m, onClick = { editMode = m }, label = { Text(m) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("hero" to "Stüdyo", "cafe" to "Boğaz", "music" to "Mikrofon", "vip" to "Altın")) { (k, lbl) ->
                            FilterChip(selected = editCover == k, onClick = { editCover = k }, label = { Text(lbl) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Odayı Kilitle")
                        Switch(checked = editLocked, onCheckedChange = { editLocked = it })
                    }
                    if (editLocked) {
                        OutlinedTextField(value = editPass, onValueChange = { editPass = it }, label = { Text("Şifre") }, singleLine = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Gizli Oda")
                        Switch(checked = editHidden, onCheckedChange = { editHidden = it })
                    }
                    TextButton(onClick = {
                        showEditRoom = false
                        vm.deleteRoom(activeRoom.id) { onBack() }
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralRose)
                        Spacer(Modifier.width(6.dp))
                        Text("Odayı Sil", color = CoralRose)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateRoom(activeRoom.id, editTitle, editTopic, editMode, editLocked, editPass, editCover, editHidden)
                    showEditRoom = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showEditRoom = false }) { Text("Kapat") } },
        )
    }
}
