package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.CoralRose
import com.example.ui.theme.LiveEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(vm: VoraViewModel, s: VoraStrings) {
    val convsState by vm.conversations.collectAsStateWithLifecycle()
    val usersState by vm.activeUsers.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val dmMessages by vm.directMessages.collectAsStateWithLifecycle()

    var chatTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var draft by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") } // ALL, FRIENDS, BLOCKED
    val dmListState = rememberLazyListState()

    val allUsers = remember(usersState) {
        (usersState as? UiState.Success)?.data.orEmpty().filter { it.userId != vm.currentUserId }
    }
    val userMap = remember(allUsers) { allUsers.associateBy { it.userId } }
    val filteredUsers = remember(allUsers, searchQuery, filterTab, prefs) {
        allUsers.filter { u ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() || u.displayName.contains(q, true) || u.numericVoraId.contains(q, true)
            val matchesTab = when (filterTab) {
                "FRIENDS" -> u.userId in prefs.friendUserIds
                "BLOCKED" -> u.userId in prefs.blockedUserIds
                else -> u.userId !in prefs.blockedUserIds
            }
            matchesQuery && matchesTab
        }
    }
    val convs = remember(convsState, prefs, filterTab) {
        (convsState as? UiState.Success)?.data.orEmpty().filter { c ->
            val peerUid = c.memberUids.firstOrNull { it != vm.currentUserId }.orEmpty()
            if (filterTab == "BLOCKED") peerUid in prefs.blockedUserIds else peerUid !in prefs.blockedUserIds
        }
    }

    LaunchedEffect(dmMessages.size) {
        if (dmMessages.isNotEmpty()) {
            dmListState.animateScrollToItem(dmMessages.lastIndex)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(s.messagesTitle, style = MaterialTheme.typography.headlineLarge)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("İsim veya Vora ID ile ara") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterTab == "ALL", onClick = { filterTab = "ALL" }, label = { Text("Tümü") })
                    FilterChip(selected = filterTab == "FRIENDS", onClick = { filterTab = "FRIENDS" }, label = { Text("Arkadaşlar (${prefs.friendUserIds.size})") })
                    FilterChip(selected = filterTab == "BLOCKED", onClick = { filterTab = "BLOCKED" }, label = { Text("Engelli (${prefs.blockedUserIds.size})") })
                }
            }
        }

        // Active Community Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when (filterTab) {
                        "FRIENDS" -> "Arkadaşlarım"
                        "BLOCKED" -> "Engellenen Kullanıcılar"
                        else -> "Çevrimiçi Topluluk"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (filteredUsers.isEmpty()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (filterTab == "BLOCKED") "Engellenen kullanıcı yok."
                            else if (filterTab == "FRIENDS") "Henüz takip ettiğin arkadaş yok."
                            else "Yeni kullanıcılar katıldıkça burada görünecek. Arkadaşlarınla sohbet başlatmak için davet kodunu paylaşabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredUsers, key = { it.userId }) { u ->
                            val blocked = u.userId in prefs.blockedUserIds
                            val friend = u.userId in prefs.friendUserIds
                            UserMiniCard(
                                user = u,
                                blocked = blocked,
                                friend = friend,
                                onChat = {
                                    if (!blocked) {
                                        vm.openConversationWith(u.userId)
                                        chatTarget = u.userId to u.displayName
                                    } else {
                                        vm.showMessage("Mesajlaşmak için önce engeli kaldırın.")
                                    }
                                },
                                onToggleFriend = { vm.toggleFriend(u.userId) },
                                onToggleBlock = { vm.toggleBlockUser(u.userId) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Sohbetler", style = MaterialTheme.typography.titleMedium)
        }

        if (convs.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = CoralRose, modifier = Modifier.size(32.dp))
                        Text("Henüz mesaj yok", style = MaterialTheme.typography.titleMedium)
                        Text("Bir kullanıcıya dokunarak gerçek zamanlı özel sohbet başlatabilirsin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(convs, key = { it.id }) { c ->
                val peerUid = c.memberUids.firstOrNull { it != vm.currentUserId }.orEmpty()
                val peerProfile = userMap[peerUid]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.activeConversationId.value = c.id
                        chatTarget = peerUid to (peerProfile?.displayName ?: c.peerDisplayName)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FramedAvatar(
                            imageKey = peerProfile?.avatarKey ?: "hero",
                            customUri = peerProfile?.customAvatarUri.orEmpty(),
                            frameStyle = peerProfile?.frameStyle ?: "AURORA",
                            size = 44.dp,
                            speaking = peerProfile != null,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peerProfile?.displayName ?: c.peerDisplayName, style = MaterialTheme.typography.titleSmall)
                            Text(c.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    chatTarget?.let { (peerUid, peerName) ->
        val peerBlocked = peerUid in prefs.blockedUserIds
        ModalBottomSheet(onDismissRequest = { chatTarget = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(peerName, style = MaterialTheme.typography.titleLarge)
                    Row {
                        IconButton(onClick = {
                            vm.submitTicket("REPORT", "DM Şikayeti: $peerName", "Kullanıcı ID: $peerUid hakkında uygunsuz mesaj bildirimi.")
                        }) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Şikayet Et", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            vm.toggleBlockUser(peerUid)
                            chatTarget = null
                        }) {
                            Icon(Icons.Rounded.Block, contentDescription = "Engelle", tint = if (peerBlocked) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                LazyColumn(state = dmListState, modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dmMessages.isEmpty()) {
                        item {
                            Text(
                                "Henüz mesaj yok. İlk mesajı sen gönder!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(dmMessages, key = { it.id }) { m ->
                            val mine = m.senderId == vm.currentUserId
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                Surface(
                                    color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text(
                                        m.text,
                                        color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = draft, onValueChange = { draft = it }, placeholder = { Text("Mesaj yaz...") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (draft.isNotBlank()) {
                            vm.sendDirectMessage(peerUid, peerName, draft)
                            draft = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = CoralRose)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMiniCard(
    user: UserProfile,
    blocked: Boolean,
    friend: Boolean,
    onChat: () -> Unit,
    onToggleFriend: () -> Unit,
    onToggleBlock: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.width(148.dp).clickable(onClick = onChat),
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FramedAvatar(imageKey = user.avatarKey, customUri = user.customAvatarUri, frameStyle = user.frameStyle, size = 48.dp, speaking = !blocked)
            Text(user.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("ID: ${user.numericVoraId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onToggleFriend) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Arkadaş Ekle", tint = if (friend) LiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onToggleBlock) {
                    Icon(Icons.Rounded.Block, contentDescription = "Engelle", tint = if (blocked) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
