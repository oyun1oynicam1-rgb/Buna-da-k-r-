package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Agency
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.GiftItem
import com.example.data.GiftLedgerEntry
import com.example.data.LocalPrefs
import com.example.data.ModLog
import com.example.data.MomentComment
import com.example.data.MomentPost
import com.example.data.PreferencesRepository
import com.example.data.RoomMessage
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.example.data.VoraCatalog
import com.example.data.VoraRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LudoGameState(
    val userPos: Int = 0,
    val botPos: Int = 0,
    val lastDice: Int = 1,
    val winner: String = "",
    val turnMessage: String = "Zar atarak oyuna başla! (20 sanal jeton ödüllü)",
)

@OptIn(ExperimentalCoroutinesApi::class)
class VoraViewModel(
    private val repo: VoraRepository,
    private val prefsRepo: PreferencesRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast = _toast.asSharedFlow()

    val prefs: StateFlow<LocalPrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPrefs())

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(tag, "Stream error", root)
                emit(UiState.Error(root.message ?: "Veri yüklenemedi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myProfile: StateFlow<UiState<UserProfile?>> = repo.observeMyProfile(currentUserId).asUiState("MyProfile")
    val activeUsers: StateFlow<UiState<List<UserProfile>>> = repo.observeActiveUsers(currentUserId).asUiState("ActiveUsers")
    val liveRooms: StateFlow<UiState<List<VoiceRoom>>> = repo.observeLiveRooms(currentUserId).asUiState("Rooms")
    val moments: StateFlow<UiState<List<MomentPost>>> = repo.observeMoments(currentUserId).asUiState("Moments")
    val conversations: StateFlow<UiState<List<Conversation>>> = repo.observeConversations(currentUserId).asUiState("Convs")
    val giftLedger: StateFlow<UiState<List<GiftLedgerEntry>>> = repo.observeMyGiftLedger(currentUserId).asUiState("Gifts")
    val agencies: StateFlow<UiState<List<Agency>>> = repo.observeAgencies(currentUserId).asUiState("Agencies")
    val myTickets: StateFlow<UiState<List<SupportTicket>>> = repo.observeMyTickets(currentUserId).asUiState("Tickets")

    val activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomDoc: StateFlow<VoiceRoom?> = activeRoomId.flatMapLatest { rid ->
        if (rid.isNullOrBlank()) flowOf(null)
        else repo.observeRoom(currentUserId, rid).catch { emit(null) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomMessages: StateFlow<List<RoomMessage>> = activeRoomId.flatMapLatest { rid ->
        if (rid.isNullOrBlank()) flowOf(emptyList())
        else repo.observeRoomMessages(currentUserId, rid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMomentId = MutableStateFlow<String?>(null)
    val momentComments: StateFlow<List<MomentComment>> = activeMomentId.flatMapLatest { mid ->
        if (mid.isNullOrBlank()) flowOf(emptyList())
        else repo.observeMomentComments(currentUserId, mid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeConversationId = MutableStateFlow<String?>(null)
    val directMessages: StateFlow<List<DirectMessage>> = activeConversationId.flatMapLatest { cid ->
        if (cid.isNullOrBlank()) flowOf(emptyList())
        else repo.observeDirectMessages(currentUserId, cid).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val modLogs: StateFlow<List<ModLog>> = myProfile.flatMapLatest { state ->
        val role = (state as? UiState.Success)?.data?.role ?: "USER"
        if (role in listOf("MODERATOR", "DEVELOPER", "ADMIN")) {
            repo.observeModLogsIfStaff(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsersStaff: StateFlow<List<UserProfile>> = myProfile.flatMapLatest { state ->
        val role = (state as? UiState.Success)?.data?.role ?: "USER"
        if (role in listOf("MODERATOR", "DEVELOPER", "ADMIN")) {
            repo.observeAllUsersIfStaff(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allRoomsStaff: StateFlow<List<VoiceRoom>> = myProfile.flatMapLatest { state ->
        val role = (state as? UiState.Success)?.data?.role ?: "USER"
        if (role in listOf("MODERATOR", "DEVELOPER", "ADMIN")) {
            repo.observeAllRoomsIfStaff(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAgenciesStaff: StateFlow<List<Agency>> = myProfile.flatMapLatest { state ->
        val role = (state as? UiState.Success)?.data?.role ?: "USER"
        if (role in listOf("MODERATOR", "DEVELOPER", "ADMIN")) {
            repo.observeAllAgenciesIfStaff(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTicketsStaff: StateFlow<List<SupportTicket>> = myProfile.flatMapLatest { state ->
        val role = (state as? UiState.Success)?.data?.role ?: "USER"
        if (role in listOf("MODERATOR", "DEVELOPER", "ADMIN")) {
            repo.observeAllTicketsIfStaff(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _ludoState = MutableStateFlow(LudoGameState())
    val ludoState = _ludoState.asStateFlow()

    private val _ludoWins = MutableStateFlow(0)
    val ludoWins = _ludoWins.asStateFlow()

    private val _wheelResult = MutableStateFlow<String?>(null)
    val wheelResult = _wheelResult.asStateFlow()

    private val _mutedMic = MutableStateFlow(false)
    val mutedMic = _mutedMic.asStateFlow()
    private val _videoDuetEnabled = MutableStateFlow(false)
    val videoDuetEnabled = _videoDuetEnabled.asStateFlow()

    private val _joinedAnyRoom = MutableStateFlow(false)
    val joinedAnyRoom = _joinedAnyRoom.asStateFlow()

    private var giftInFlight = false
    private var wheelInFlight = false

    private val _rpsSummary = MutableStateFlow("Hamleni seç ve başla!")
    val rpsSummary = _rpsSummary.asStateFlow()
    private val _rpsWins = MutableStateFlow(0)
    val rpsWins = _rpsWins.asStateFlow()

    private fun isMutedUser(): Boolean {
        val status = (myProfile.value as? UiState.Success)?.data?.status ?: "ACTIVE"
        if (status == "MUTED") {
            notify("Hesabınız geçici olarak susturuldu.")
            return true
        }
        if (status == "BANNED") {
            notify("Hesabınız askıya alındı.")
            return true
        }
        return false
    }

    init {
        viewModelScope.launch {
            repo.ensureUserProfile()
        }
    }

    private fun currentName(): String =
        (myProfile.value as? UiState.Success)?.data?.displayName ?: "Vora Üyesi"

    private fun currentVip(): Long =
        (myProfile.value as? UiState.Success)?.data?.vipLevel ?: 0L

    private fun currentRole(): String =
        (myProfile.value as? UiState.Success)?.data?.role ?: "USER"

    private fun notify(msg: String) {
        _toast.tryEmit(msg)
    }

    fun toggleMic() { _mutedMic.value = !_mutedMic.value }
    fun toggleVideoDuet() { _videoDuetEnabled.value = !_videoDuetEnabled.value }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(enabled)
            val p = prefs.value
            repo.updatePrivatePrefs(p.notifyMessages, p.notifyLikes, p.notifyRooms, p.audioQuality, enabled, p.kvkkAccepted)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsRepo.setLanguage(lang)
            val prof = (myProfile.value as? UiState.Success)?.data
            if (prof != null) {
                repo.updateProfile(prof.displayName, prof.bio, prof.frameStyle, language = lang)
            }
            notify("Dil güncellendi: ${lang.uppercase()}")
        }
    }

    fun setAudioQuality(quality: String) {
        viewModelScope.launch {
            prefsRepo.setAudioQuality(quality)
            val p = prefs.value
            repo.updatePrivatePrefs(p.notifyMessages, p.notifyLikes, p.notifyRooms, quality, p.darkTheme, p.kvkkAccepted)
            notify("Ses kalitesi: $quality")
        }
    }

    fun setNotifications(messages: Boolean, likes: Boolean, rooms: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotifications(messages, likes, rooms)
            val p = prefs.value
            repo.updatePrivatePrefs(messages, likes, rooms, p.audioQuality, p.darkTheme, p.kvkkAccepted)
        }
    }

    fun setSoundEffects(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEffects(enabled) }
    }

    fun acceptKvkk() {
        viewModelScope.launch {
            prefsRepo.setKvkkAccepted(true)
            val p = prefs.value
            repo.updatePrivatePrefs(p.notifyMessages, p.notifyLikes, p.notifyRooms, p.audioQuality, p.darkTheme, true)
            notify("KVKK & Kullanıcı Sözleşmesi onaylandı.")
        }
    }

    fun updateProfile(name: String, bio: String, frameStyle: String, customAvatarUri: String? = null) {
        viewModelScope.launch {
            val res = repo.updateProfile(name, bio, frameStyle, customAvatarUri)
            notify(if (res.isSuccess) "Profil güncellendi ✨" else "Hata: ${res.exceptionOrNull()?.message}")
        }
    }

    private fun currentAvatarKey(): String =
        (myProfile.value as? UiState.Success)?.data?.avatarKey ?: "hero"

    fun showMessage(msg: String) = notify(msg)

    fun createRoom(title: String, topic: String, mode: String, coverKey: String, locked: Boolean, passcode: String, privacyHidden: Boolean, onCreated: (VoiceRoom) -> Unit) {
        viewModelScope.launch {
            val res = repo.createRoom(currentName(), title, topic, mode, coverKey, locked, passcode, privacyHidden)
            res.onSuccess { room ->
                notify("Oda açıldı! Davet kodu: #${room.inviteCode}")
                onCreated(room)
            }.onFailure { notify("Oda açılamadı: ${it.message}") }
        }
    }

    fun updateRoom(roomId: String, title: String, topic: String, mode: String, locked: Boolean, passcode: String, coverKey: String, privacyHidden: Boolean) {
        viewModelScope.launch {
            val res = repo.updateRoomSettings(roomId, title, topic, mode, locked, passcode, coverKey, privacyHidden)
            notify(if (res.isSuccess) "Oda ayarları kaydedildi" else "Güncelleme başarısız")
        }
    }

    fun deleteRoom(roomId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.deleteRoom(roomId)
            notify(if (res.isSuccess) "Oda silindi" else "Oda silinemedi")
            if (res.isSuccess) onDone()
        }
    }

    fun enterRoom(roomId: String, stealth: Boolean) {
        activeRoomId.value = roomId
        _joinedAnyRoom.value = true
        viewModelScope.launch {
            repo.adjustRoomOnlineCount(roomId, 1L)
            val text = if (stealth) "Bir VIP misafir gizli giriş yaptı ✨" else "${currentName()} odaya katıldı 👋"
            repo.sendRoomMessage(roomId, currentName(), currentVip(), text, "ENTRY")
        }
    }

    fun leaveRoom(roomId: String) {
        if (activeRoomId.value == roomId) {
            activeRoomId.value = null
        }
        viewModelScope.launch {
            repo.adjustRoomOnlineCount(roomId, -1L)
        }
    }

    fun sendRoomChat(roomId: String, text: String, kind: String = "CHAT") {
        if (text.isBlank()) return
        if (kind == "CHAT" && isMutedUser()) return
        viewModelScope.launch {
            repo.sendRoomMessage(roomId, currentName(), currentVip(), text, kind)
        }
    }

    fun sendGiftInRoom(roomId: String, gift: GiftItem, onSent: () -> Unit) {
        if (giftInFlight) return
        giftInFlight = true
        viewModelScope.launch {
            try {
                val res = repo.adjustCoinsAndLog(
                    coinDelta = -gift.coinCost,
                    diamondDelta = gift.diamondValue,
                    direction = "SENT",
                    giftName = "${gift.emoji} ${gift.name}",
                    counterpartyName = "Oda #$roomId",
                    note = gift.effectLabel,
                )
                if (res.isSuccess) {
                    repo.sendRoomMessage(roomId, currentName(), currentVip(), "${currentName()} ${gift.emoji} ${gift.name} gönderdi!", "GIFT")
                    onSent()
                } else {
                    notify(res.exceptionOrNull()?.message ?: "Yetersiz bakiye")
                }
            } finally {
                giftInFlight = false
            }
        }
    }

    fun claimDailyBonus() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.value.lastDailyClaimDate == today) {
            notify("Bugünkü bonus zaten alındı!")
            return
        }
        viewModelScope.launch {
            val res = repo.adjustCoinsAndLog(200L, 0L, "BONUS", "Günlük Giriş Bonusu", "Vora", "Seri ödülü")
            if (res.isSuccess) {
                prefsRepo.markDailyClaimed(today)
                notify("+200 sanal jeton kazanıldı! 🎉")
            } else notify("Bonus alınamadı")
        }
    }

    fun redeemCoupon(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code in prefs.value.redeemedCoupons) {
            notify("Bu kupon zaten kullanılmış.")
            return
        }
        val reward = VoraCatalog.coupons[code]
        if (reward == null) {
            notify("Geçersiz kupon kodu.")
            return
        }
        viewModelScope.launch {
            val res = repo.adjustCoinsAndLog(reward, 0L, "BONUS", "Kupon: $code", "Vora", "Kampanya kodu")
            if (res.isSuccess) {
                prefsRepo.addRedeemedCoupon(code)
                notify("Kupon onaylandı: +$reward sanal jeton!")
            }
        }
    }

    fun upgradeVip(level: Long, cost: Long) {
        viewModelScope.launch {
            val res = repo.adjustCoinsAndLog(-cost, 0L, "PURCHASE", "VIP $level", "Vora VIP", "Üyelik açılışı", vipLevelOverride = level)
            notify(if (res.isSuccess) "Tebrikler! Artık VIP $level üyesisiniz 👑" else (res.exceptionOrNull()?.message ?: "Yetersiz jeton"))
        }
    }

    fun unlockAristocracy(tierKey: String, cost: Long, title: String) {
        viewModelScope.launch {
            val res = repo.adjustCoinsAndLog(-cost, 0L, "PURCHASE", "Aristokrasi: $title", "Vora Royal", "Özel giriş efekti", aristocracyOverride = tierKey)
            notify(if (res.isSuccess) "$title unvanı açıldı ✨" else (res.exceptionOrNull()?.message ?: "Yetersiz jeton"))
        }
    }

    fun createMoment(caption: String, imageKey: String, customUri: String) {
        if (caption.isBlank() || isMutedUser()) return
        viewModelScope.launch {
            val res = repo.createMoment(currentName(), currentAvatarKey(), currentVip(), caption, imageKey, customUri)
            notify(if (res.isSuccess) "An paylaşıldı!" else "Paylaşım hatası")
        }
    }

    fun deleteMoment(momentId: String) {
        viewModelScope.launch {
            val res = repo.deleteMoment(momentId)
            notify(if (res.isSuccess) "Paylaşım silindi" else "Silinemedi")
        }
    }

    fun toggleLikeMoment(momentId: String) {
        viewModelScope.launch {
            val alreadyLiked = momentId in prefs.value.likedMomentIds
            prefsRepo.toggleLikedMoment(momentId)
            repo.incrementMomentLike(momentId, if (alreadyLiked) -1L else 1L)
        }
    }

    fun addComment(momentId: String, text: String) {
        if (text.isBlank() || isMutedUser()) return
        viewModelScope.launch {
            val res = repo.addMomentComment(momentId, currentName(), text)
            if (res.isSuccess) notify("Yorum eklendi")
        }
    }

    fun deleteComment(momentId: String, commentId: String) {
        viewModelScope.launch {
            val res = repo.deleteMomentComment(momentId, commentId)
            notify(if (res.isSuccess) "Yorum silindi" else "Silinemedi")
        }
    }

    fun openConversationWith(peerUid: String) {
        activeConversationId.value = repo.conversationIdFor(peerUid)
    }

    fun sendDirectMessage(peerUid: String, peerName: String, text: String) {
        if (text.isBlank() || isMutedUser()) return
        viewModelScope.launch {
            val res = repo.startOrSendDirectMessage(peerUid, peerName, text)
            res.onSuccess { convId -> activeConversationId.value = convId }
                .onFailure { notify("Mesaj gönderilemedi") }
        }
    }

    fun toggleBlockUser(userId: String) {
        viewModelScope.launch {
            val wasBlocked = userId in prefs.value.blockedUserIds
            prefsRepo.toggleBlocked(userId)
            notify(if (wasBlocked) "Kullanıcı engeli kaldırıldı." else "Kullanıcı engellendi.")
        }
    }

    fun toggleFriend(userId: String) {
        viewModelScope.launch {
            val wasFriend = userId in prefs.value.friendUserIds
            prefsRepo.toggleFriend(userId)
            repo.updateMyFollowingCount(if (wasFriend) -1L else 1L)
            notify(if (wasFriend) "Takipten çıkıldı." else "Takip edildi!")
        }
    }

    fun rollLudoDice() {
        val cur = _ludoState.value
        if (cur.winner.isNotEmpty()) {
            _ludoState.value = LudoGameState()
            return
        }
        val dice = (1..6).random()
        val nextUser = (cur.userPos + dice).coerceAtMost(24)
        if (nextUser >= 24) {
            _ludoWins.value += 1
            _ludoState.value = cur.copy(userPos = 24, lastDice = dice, winner = "SEN", turnMessage = "Tebrikler! +20 sanal jeton kazandın!")
            viewModelScope.launch {
                repo.adjustCoinsAndLog(20L, 0L, "GAME", "Vora Ludo Zaferi", "Mini Oyun", "Ücretsiz sanal ödül")
            }
            return
        }
        val botDice = (1..5).random()
        val nextBot = (cur.botPos + botDice).coerceAtMost(24)
        val winner = if (nextBot >= 24) "RAKİP" else ""
        val msg = if (winner == "RAKİP") "Oyun bitti! Tekrar denemek için zar at." else "Sen: +$dice ($nextUser/24) · Rakip: +$botDice ($nextBot/24)"
        _ludoState.value = LudoGameState(nextUser, nextBot, dice, winner, msg)
    }

    fun spinBonusWheel(onAllowedSpin: () -> Unit) {
        if (wheelInFlight) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val used = if (prefs.value.wheelSpinDate == today) prefs.value.wheelSpinsToday else 0
        if (used >= 3) {
            notify("Bugünkü 3 çevirme hakkını kullandın. Yarın tekrar gel!")
            return
        }
        wheelInFlight = true
        onAllowedSpin()
        val won = listOf(10L, 25L, 50L, 15L, 100L, 30L).random()
        _wheelResult.value = "+$won Jeton 🎉 (${used + 1}/3)"
        viewModelScope.launch {
            try {
                val res = repo.adjustCoinsAndLog(won, 0L, "GAME", "Bonus Çarkı", "Günlük Oyun", "Günlük çevirme")
                if (res.isSuccess) {
                    prefsRepo.recordWheelSpin(today)
                }
            } finally {
                wheelInFlight = false
            }
        }
    }

    fun playRps(choice: String) {
        val options = listOf("TAŞ", "KAĞIT", "MAKAS")
        val bot = options.random()
        val result = when {
            choice == bot -> "Berabere! İkiniz de $bot seçtiniz."
            (choice == "TAŞ" && bot == "MAKAS") ||
                (choice == "KAĞIT" && bot == "TAŞ") ||
                (choice == "MAKAS" && bot == "KAĞIT") -> {
                _rpsWins.value += 1
                viewModelScope.launch {
                    repo.adjustCoinsAndLog(15L, 0L, "GAME", "Taş-Kağıt-Makas Zaferi", "Mini Oyun", "Ücretsiz ödül")
                }
                "Kazandın! Sen: $choice · Rakip: $bot (+15 Jeton)"
            }
            else -> "Kaybettin. Sen: $choice · Rakip: $bot"
        }
        _rpsSummary.value = result
    }

    fun claimQuizReward(correct: Boolean) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (!correct) {
            notify("Yanlış cevap, tekrar dene!")
            return
        }
        if (prefs.value.lastQuizDate == today) {
            notify("Doğru! Bugünkü bilgi yarışması ödülünü zaten aldın.")
            return
        }
        viewModelScope.launch {
            val res = repo.adjustCoinsAndLog(40L, 0L, "GAME", "Bilgi Yarışması", "Günlük Soru", "Doğru cevap ödülü")
            if (res.isSuccess) {
                prefsRepo.markQuizClaimed(today)
                notify("Harika! Doğru cevap +40 Jeton 🎉")
            }
        }
    }

    fun applyAgency(name: String, region: String, desc: String, requestReseller: Boolean) {
        if (name.length < 2) { notify("Ajans adı en az 2 karakter olmalı."); return }
        viewModelScope.launch {
            val res = repo.createAgencyApplication(name, region, desc, requestReseller)
            notify(if (res.isSuccess) "Ajans başvurusu alındı!" else "Başvuru hatası")
        }
    }

    fun submitTicket(category: String, subject: String, body: String, amountVirtual: Long = 0L) {
        if (subject.length < 2 || body.length < 2) { notify("Lütfen konu ve açıklamayı doldurun."); return }
        viewModelScope.launch {
            val res = repo.submitSupportOrInvoiceTicket(currentName(), category, subject, body, amountVirtual)
            notify(if (res.isSuccess) "Talebiniz kaydedildi." else "Gönderilemedi")
        }
    }

    fun staffSetRoomStatus(roomId: String, status: String) {
        viewModelScope.launch {
            val res = repo.staffBanOrCloseRoom(roomId, status, currentName(), currentRole())
            notify(if (res.isSuccess) "Oda durumu: $status" else "Yetki yetersiz")
        }
    }

    fun staffSetAgencyStatus(agencyId: String, status: String, resellerTier: String) {
        viewModelScope.launch {
            val res = repo.staffUpdateAgencyStatus(agencyId, status, resellerTier, currentName(), currentRole())
            notify(if (res.isSuccess) "Ajans güncellendi: $status" else "Yetki yetersiz")
        }
    }

    fun staffSetUserStatus(targetUserId: String, status: String) {
        viewModelScope.launch {
            val res = repo.staffUpdateUserStatus(targetUserId, status, currentName(), currentRole())
            notify(if (res.isSuccess) "Kullanıcı durumu: $status" else "Yetki yetersiz")
        }
    }

    fun adminSetUserRole(targetUserId: String, role: String) {
        viewModelScope.launch {
            val res = repo.adminUpdateUserRole(targetUserId, role, currentName(), currentRole())
            notify(if (res.isSuccess) "Rol güncellendi: $role" else "Yalnızca Admin rol değiştirebilir")
        }
    }

    fun adminAdjustUserCoins(targetUserId: String, delta: Long) {
        viewModelScope.launch {
            val res = repo.adminAdjustUserCoins(targetUserId, delta, currentName(), currentRole())
            val sign = if (delta >= 0) "+" else ""
            notify(if (res.isSuccess) "Jeton güncellendi: $sign$delta" else "Yalnızca Admin jeton düzenleyebilir")
        }
    }

    fun staffSetTicketStatus(ticketId: String, status: String) {
        viewModelScope.launch {
            val res = repo.staffUpdateTicketStatus(ticketId, status, currentName(), currentRole())
            notify(if (res.isSuccess) "Talep durumu: $status" else "Yetki yetersiz")
        }
    }
}
