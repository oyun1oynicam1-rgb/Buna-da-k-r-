package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(vm: VoraViewModel, s: VoraStrings, onBack: () -> Unit, onSignedOut: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val prefs by vm.prefs.collectAsStateWithLifecycle()

    var showKvkk by remember { mutableStateOf(false) }
    var showPasswordFlow by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri") }
                Text(s.settingsTitle, style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Session badge
        item {
            val currentEmail = remember { Firebase.auth.currentUser?.email.orEmpty() }
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (currentEmail.isNotBlank()) {
                        "Hesap: $currentEmail"
                    } else {
                        "Google hesabıyla oturum açık"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Theme Toggle
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.darkMode, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = prefs.darkTheme, onCheckedChange = { vm.setDarkTheme(it) }, modifier = Modifier.testTag("dark_theme_switch"))
                }
            }
        }

        // Multi-language Switcher
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = ElectricViolet)
                        Text(s.languageLabel, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("tr" to "TR", "en" to "EN", "de" to "DE", "ar" to "AR").forEach { (code, lbl) ->
                            FilterChip(selected = prefs.language == code, onClick = { vm.setLanguage(code) }, label = { Text(lbl) })
                        }
                    }
                }
            }
        }

        // Audio Quality
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.audioQualityLabel, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STANDARD" to "Standart", "HIGH" to "HD", "STUDIO" to "Stüdyo").forEach { (code, lbl) ->
                            FilterChip(selected = prefs.audioQuality == code, onClick = { vm.setAudioQuality(code) }, label = { Text(lbl) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Oda Ses Efektleri", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.soundEffectsEnabled, onCheckedChange = { vm.setSoundEffects(it) })
                    }
                }
            }
        }

        // Notifications
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.notificationsLabel, style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mesaj bildirimleri", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.notifyMessages, onCheckedChange = { vm.setNotifications(it, prefs.notifyLikes, prefs.notifyRooms) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Beğeni ve yorum bildirimleri", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.notifyLikes, onCheckedChange = { vm.setNotifications(prefs.notifyMessages, it, prefs.notifyRooms) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Oda davet bildirimleri", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.notifyRooms, onCheckedChange = { vm.setNotifications(prefs.notifyMessages, prefs.notifyLikes, it) })
                    }
                }
            }
        }

        // Security, Password Reset Info, KVKK & Download Share
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showPasswordFlow = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Şifre Değiştirme / Sıfırlama Akışı")
                }
                OutlinedButton(onClick = { showKvkk = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(s.kvkkLabel)
                }
                OutlinedButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Vora'yı keşfet ve canlı ses odalarına katıl: https://ais-pre-i2awmkpluuv5ww6azrgrr6-396577110179.europe-west2.run.app")
                    }
                    context.startActivity(Intent.createChooser(share, "Web & İndirme Bağlantısı"))
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Web Bağlantısını Paylaş")
                }
                Button(
                    onClick = { signOut(credentialManager, scope, onSignedOut) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.signOutLabel)
                }
            }
        }
    }

    if (showPasswordFlow) {
        AlertDialog(
            onDismissRequest = { showPasswordFlow = false },
            title = { Text("Hesap Güvenliği & Şifre") },
            text = {
                Text(
                    "Şifrenizi ve oturum güvenliğinizi Google Hesabınız üzerinden yönetebilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { Button(onClick = { showPasswordFlow = false }) { Text("Anladım") } },
        )
    }

    if (showKvkk) {
        AlertDialog(
            onDismissRequest = { showKvkk = false },
            title = { Text("Kullanıcı Sözleşmesi & KVKK") },
            text = {
                Text(
                    "6698 sayılı KVKK kapsamında profil verileriniz yalnızca topluluk içi sesli/görüntülü iletişim ve güvenlik moderasyonu amacıyla işlenir. E-posta gibi özel verileriniz diğer kullanıcılardan gizlenir. Gerçek para ile kumar veya canlı banka/kripto transferi platformda bulunmamaktadır.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.acceptKvkk()
                    showKvkk = false
                }) { Text("Okudum, Onaylıyorum") }
            },
            dismissButton = { TextButton(onClick = { showKvkk = false }) { Text("Kapat") } },
        )
    }
}
