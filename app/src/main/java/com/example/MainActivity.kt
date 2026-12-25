package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalPrefs
import com.example.data.PreferencesRepository
import com.example.data.VoiceRoom
import com.example.data.VoraRepository
import com.example.ui.AdminPanelScreen
import com.example.ui.AgencyScreen
import com.example.ui.AuthScreen
import com.example.ui.GamesScreen
import com.example.ui.LiveRoomScreen
import com.example.ui.MessagesScreen
import com.example.ui.MomentsScreen
import com.example.ui.ProfileScreen
import com.example.ui.RoomsScreen
import com.example.ui.SettingsScreen
import com.example.ui.StatsScreen
import com.example.ui.SupportInvoiceScreen
import com.example.ui.VipStoreScreen
import com.example.ui.VoraViewModel
import com.example.ui.stringsFor
import com.example.ui.theme.VoraTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.data.UiState
import com.example.ui.theme.CoralRose
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private sealed interface VoraRoute {
    data object Rooms : VoraRoute
    data object Moments : VoraRoute
    data object Games : VoraRoute
    data object Messages : VoraRoute
    data object Profile : VoraRoute
    data class LiveRoom(val room: VoiceRoom, val stealth: Boolean) : VoraRoute
    data object Vip : VoraRoute
    data object Agency : VoraRoute
    data object Admin : VoraRoute
    data object Support : VoraRoute
    data object Stats : VoraRoute
    data object Settings : VoraRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { PreferencesRepository(applicationContext) }
            val prefs by prefsRepo.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalPrefs())
            VoraTheme(darkTheme = prefs.darkTheme) {
                VoraAppRoot(prefsRepo = prefsRepo, lang = prefs.language)
            }
        }
    }
}

@Composable
private fun VoraAppRoot(prefsRepo: PreferencesRepository, lang: String) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(lang = lang, onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val vm: VoraViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        VoraViewModel(VoraRepository(db), prefsRepo, user.uid)
                    }
                },
            )
            VoraAuthenticatedShell(
                vm = vm,
                onSignedOut = { currentUser = null },
            )
        }
    }
}

@Composable
private fun VoraAuthenticatedShell(
    vm: VoraViewModel,
    onSignedOut: () -> Unit,
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val s = stringsFor(prefs.language)
    val snackbarHostState = remember { SnackbarHostState() }
    var route by remember { mutableStateOf<VoraRoute>(VoraRoute.Rooms) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(vm) {
        vm.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (profile?.status == "BANNED") {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(
                        Icons.Rounded.Block,
                        contentDescription = null,
                        tint = CoralRose,
                        modifier = Modifier.size(48.dp),
                    )
                    Text("Hesabınız Askıya Alındı", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        "Topluluk kurallarını ihlal ettiği tespit edilen hesaplar geçici veya kalıcı olarak kısıtlanır.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { signOut(credentialManager, scope, onSignedOut) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("banned_sign_out_button"),
                    ) {
                        Text(s.signOutLabel)
                    }
                }
            }
        }
        return
    }

    val isMainTab = route is VoraRoute.Rooms || route is VoraRoute.Moments || route is VoraRoute.Games || route is VoraRoute.Messages || route is VoraRoute.Profile

    val navItems = listOf(
        Triple(VoraRoute.Rooms, s.navRooms, Icons.Filled.GraphicEq to Icons.Outlined.GraphicEq),
        Triple(VoraRoute.Moments, s.navMoments, Icons.Filled.DynamicFeed to Icons.Outlined.DynamicFeed),
        Triple(VoraRoute.Games, s.navGames, Icons.Filled.Casino to Icons.Outlined.Casino),
        Triple(VoraRoute.Messages, s.navMessages, Icons.Filled.ChatBubble to Icons.Outlined.ChatBubbleOutline),
        Triple(VoraRoute.Profile, s.navProfile, Icons.Filled.Person to Icons.Outlined.PersonOutline),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isMainTab && !useRail) {
                    NavigationBar {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = route == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { route = dest },
                                icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (isMainTab && useRail) {
                    NavigationRail {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = route == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { route = dest },
                                icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val r = route) {
                        VoraRoute.Rooms -> RoomsScreen(
                            vm = vm,
                            s = s,
                            onEnterRoom = { room, stealth -> route = VoraRoute.LiveRoom(room, stealth) },
                            onOpenVip = { route = VoraRoute.Vip },
                        )
                        VoraRoute.Moments -> MomentsScreen(vm = vm, s = s)
                        VoraRoute.Games -> GamesScreen(vm = vm, s = s)
                        VoraRoute.Messages -> MessagesScreen(vm = vm, s = s)
                        VoraRoute.Profile -> ProfileScreen(
                            vm = vm,
                            s = s,
                            onOpenVip = { route = VoraRoute.Vip },
                            onOpenAgency = { route = VoraRoute.Agency },
                            onOpenAdmin = { route = VoraRoute.Admin },
                            onOpenSupport = { route = VoraRoute.Support },
                            onOpenStats = { route = VoraRoute.Stats },
                            onOpenSettings = { route = VoraRoute.Settings },
                        )
                        is VoraRoute.LiveRoom -> LiveRoomScreen(
                            room = r.room,
                            stealth = r.stealth,
                            vm = vm,
                            onBack = { route = VoraRoute.Rooms },
                            onSwitchRoom = { nextRoom -> route = VoraRoute.LiveRoom(nextRoom, r.stealth) },
                        )
                        VoraRoute.Vip -> VipStoreScreen(vm = vm, s = s, onBack = { route = VoraRoute.Profile })
                        VoraRoute.Agency -> AgencyScreen(vm = vm, s = s, onBack = { route = VoraRoute.Profile })
                        VoraRoute.Admin -> AdminPanelScreen(vm = vm, s = s, onBack = { route = VoraRoute.Profile })
                        VoraRoute.Support -> SupportInvoiceScreen(vm = vm, s = s, onBack = { route = VoraRoute.Profile })
                        VoraRoute.Stats -> StatsScreen(vm = vm, s = s, onBack = { route = VoraRoute.Profile })
                        VoraRoute.Settings -> SettingsScreen(
                            vm = vm,
                            s = s,
                            onBack = { route = VoraRoute.Profile },
                            onSignedOut = onSignedOut,
                        )
                    }
                }
            }
        }
    }
}
