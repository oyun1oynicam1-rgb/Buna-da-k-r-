package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MomentPost
import com.example.data.UiState
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentsScreen(vm: VoraViewModel, s: VoraStrings) {
    val momentsState by vm.moments.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val comments by vm.momentComments.collectAsStateWithLifecycle()
    val myRole = (profileState as? UiState.Success)?.data?.role ?: "USER"
    val isStaff = myRole in listOf("MODERATOR", "DEVELOPER", "ADMIN")

    var showComposer by remember { mutableStateOf(false) }
    var galleryView by remember { mutableStateOf(false) }
    var selectedMomentId by remember { mutableStateOf<String?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    val selectedMomentForComments = remember(momentsState, selectedMomentId) {
        if (selectedMomentId == null) null
        else (momentsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedMomentId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(s.momentsTitle, style = MaterialTheme.typography.headlineLarge)
                    IconButton(onClick = { galleryView = !galleryView }) {
                        Icon(
                            if (galleryView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = "Görünümü Değiştir",
                        )
                    }
                }
            }

            when (val st = momentsState) {
                UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(st.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val posts = st.data.filter { it.authorId !in prefs.blockedUserIds }
                    if (posts.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(40.dp))
                                    Text("Henüz paylaşım yok", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Galerinden bir fotoğraf veya düşünceni paylaşarak topluluğu başlat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(onClick = { showComposer = true }) {
                                        Text(s.shareMoment)
                                    }
                                }
                            }
                        }
                    } else if (galleryView) {
                        items(posts.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { p ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable {
                                                vm.activeMomentId.value = p.id
                                                selectedMomentId = p.id
                                            },
                                    ) {
                                        VoraImage(
                                            imageKey = p.imageKey,
                                            customUri = p.customImageUri,
                                            contentDescription = p.caption,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            val liked = post.id in prefs.likedMomentIds
                            val isFriend = post.authorId in prefs.friendUserIds
                            val canDelete = post.authorId == vm.currentUserId || isStaff
                            MomentCard(
                                post = post,
                                isMine = post.authorId == vm.currentUserId,
                                canDelete = canDelete,
                                liked = liked,
                                followed = isFriend,
                                onLike = { vm.toggleLikeMoment(post.id) },
                                onFollow = { vm.toggleFriend(post.authorId) },
                                onDelete = { vm.deleteMoment(post.id) },
                                onReport = {
                                    vm.submitTicket(
                                        category = "REPORT",
                                        subject = "An Şikayeti: ${post.authorName}",
                                        body = "Gönderi ID: ${post.id} — İçerik: ${post.caption.take(120)}",
                                    )
                                },
                                onOpenComments = {
                                    vm.activeMomentId.value = post.id
                                    selectedMomentId = post.id
                                },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showComposer = true },
            containerColor = ElectricViolet,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_new_moment"),
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = s.shareMoment)
        }
    }

    if (showComposer) {
        NewMomentDialog(
            onDismiss = { showComposer = false },
            onPublish = { caption, key, uri ->
                showComposer = false
                vm.createMoment(caption, key, uri)
            },
        )
    }

    selectedMomentForComments?.let { post ->
        ModalBottomSheet(onDismissRequest = { selectedMomentId = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Yorumlar (${post.commentsCount})", style = MaterialTheme.typography.titleLarge)
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                "Henüz yorum yok. İlk yorumu sen yaz!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { c ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(c.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (c.authorId == vm.currentUserId || isStaff) {
                                        IconButton(onClick = { vm.deleteComment(post.id, c.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Yorumu Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        placeholder = { Text("Yorum yaz...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        vm.addComment(post.id, commentDraft)
                        commentDraft = ""
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = CoralRose)
                    }
                }
            }
        }
    }
}

@Composable
private fun MomentCard(
    post: MomentPost,
    isMine: Boolean,
    canDelete: Boolean,
    liked: Boolean,
    followed: Boolean,
    onLike: () -> Unit,
    onFollow: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onOpenComments: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FramedAvatar(imageKey = post.authorAvatarKey, size = 38.dp)
                    Column {
                        Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                        VipBadgeChip(post.authorVip)
                    }
                }
                if (!isMine) {
                    TextButton(onClick = onFollow) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (followed) "Takip Ediliyor" else "Takip Et")
                    }
                }
            }
            Text(post.caption, style = MaterialTheme.typography.bodyMedium)
            VoraImage(
                imageKey = post.imageKey,
                customUri = post.customImageUri,
                contentDescription = post.caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onLike) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Beğen",
                            tint = if (liked) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("${post.likesCount}", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = onOpenComments) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Yorumlar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text("${post.commentsCount}", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isMine) {
                        IconButton(onClick = onReport) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Şikayet Et", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Paylaşımı Sil", tint = CoralRose, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewMomentDialog(
    onDismiss: () -> Unit,
    onPublish: (caption: String, imageKey: String, customUri: String) -> Unit,
) {
    var caption by remember { mutableStateOf("") }
    var imageKey by remember { mutableStateOf("cafe") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni An Paylaş") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Ne düşünüyorsun?") },
                    minLines = 2,
                )
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUri != null) "Fotoğraf Seçildi ✓" else "Galeriden Fotoğraf Seç")
                }
                VoraImage(
                    imageKey = imageKey,
                    customUri = pickedUri?.toString().orEmpty(),
                    contentDescription = "Önizleme",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("cafe" to "Boğaz", "music" to "Stüdyo", "hero" to "Sahne", "vip" to "Taç")) { (k, lbl) ->
                        FilterChip(selected = imageKey == k, onClick = { imageKey = k }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(caption.ifBlank { "Harika bir akşam!" }, imageKey, pickedUri?.toString() ?: "") },
                modifier = Modifier.testTag("publish_moment_btn"),
            ) { Text("Paylaş") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}
