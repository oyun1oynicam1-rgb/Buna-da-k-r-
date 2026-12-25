package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numericVoraId: String = "100001",
    val displayName: String = "Vora Kullanıcısı",
    val bio: String = "Sesin buluşma noktası.",
    val avatarKey: String = "hero",
    val customAvatarUri: String = "",
    val frameStyle: String = "AURORA",
    val vipLevel: Long = 0L,
    val aristocracyTier: String = "NONE",
    val coins: Long = 1000L,
    val diamonds: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val role: String = "USER",
    val status: String = "ACTIVE",
    val language: String = "tr",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    val userId: String = "",
    val email: String = "",
    val notifyMessages: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyRooms: Boolean = true,
    val audioQuality: String = "HIGH",
    val darkTheme: Boolean = true,
    val kvkkAccepted: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val topic: String = "",
    val mode: String = "VOICE",
    val coverKey: String = "hero",
    val locked: Boolean = false,
    val roomPasscode: String = "",
    val privacyHidden: Boolean = false,
    val inviteCode: String = "VORA01",
    val onlineCount: Long = 1L,
    val status: String = "LIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderVip: Long = 0L,
    val text: String = "",
    val kind: String = "CHAT",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MomentPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarKey: String = "cafe",
    val authorVip: Long = 0L,
    val caption: String = "",
    val imageKey: String = "cafe",
    val customImageUri: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MomentComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val peerDisplayName: String = "",
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val counterpartyName: String = "",
    val direction: String = "SENT",
    val giftName: String = "",
    val coinAmount: Long = 0L,
    val diamondAmount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Agency(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val region: String = "Türkiye",
    val description: String = "",
    val memberCount: Long = 1L,
    val resellerTier: String = "NONE",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "MODERATOR",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val category: String = "SUPPORT",
    val subject: String = "",
    val body: String = "",
    val amountVirtual: Long = 0L,
    val kdvAmount: Long = 0L,
    val netAmount: Long = 0L,
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

// Static UI Catalogs (Gifts, VIP Tiers, Aristocracy, Coin Bundles, Coupons, Badges)
data class GiftItem(
    val id: String,
    val name: String,
    val emoji: String,
    val coinCost: Long,
    val diamondValue: Long,
    val effectLabel: String,
)

data class CoinPack(
    val id: String,
    val coins: Long,
    val bonusCoins: Long,
    val displayPrice: String,
    val badge: String = "",
)

data class VipTier(
    val level: Int,
    val title: String,
    val requiredCoins: Long,
    val perk: String,
)

data class AristocracyTier(
    val key: String,
    val title: String,
    val costCoins: Long,
    val entryEffect: String,
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val desc: String,
    val unlocked: Boolean,
)

data class EventBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardText: String,
    val endLabel: String,
)

object VoraCatalog {
    val gifts = listOf(
        GiftItem("rose", "Gül", "🌹", 10L, 5L, "Mini Sparkle"),
        GiftItem("coffee", "Türk Kahvesi", "☕", 25L, 12L, "Warm Steam"),
        GiftItem("mic", "Altın Mikrofon", "🎤", 99L, 50L, "Sound Ring"),
        GiftItem("heart", "Kristal Kalp", "💎", 199L, 100L, "Crystal Burst"),
        GiftItem("crown", "Kraliyet Tacı", "👑", 499L, 250L, "Royal Entry"),
        GiftItem("castle", "Yıldız Kalesi", "🏰", 999L, 500L, "Full Stage"),
    )

    val coinPacks: List<CoinPack> = emptyList()

    val vipTiers = listOf(
        VipTier(1, "VIP 1 · Bronz Ses", 200L, "Özel isim rengi + bronz çerçeve"),
        VipTier(2, "VIP 2 · Gümüş Yankı", 500L, "Giriş efekti + ses filtresi"),
        VipTier(3, "VIP 3 · Altın Nota", 1200L, "Öncelikli mikrofon sırası"),
        VipTier(4, "VIP 4 · Elmas Sahne", 2500L, "Animasyonlu profil kartı"),
        VipTier(5, "VIP 5 · Efsane Aura", 5000L, "Tam ekran giriş animasyonu"),
    )

    val aristocracyTiers = listOf(
        AristocracyTier("KNIGHT", "Şövalye", 600L, "Gümüş kalkan girişi"),
        AristocracyTier("DUKE", "Dük", 1500L, "Mor kadife ses halkası"),
        AristocracyTier("KING", "Kral", 3500L, "Altın taç ve sahne ışığı"),
        AristocracyTier("EMPEROR", "İmparator", 7000L, "Efsanevi giriş konfetisi"),
    )

    val events = listOf(
        EventBanner("e1", "Kış Ses Festivali", "Canlı düet odalarında şarkı söyle, özel rozet kazan.", "500 Sanal Jeton + Rozet", "3 gün kaldı"),
        EventBanner("e2", "Haftalık Hediye Yarışı", "En çok destek alan 10 yayıncıya VIP çerçevesi.", "VIP 4 Çerçevesi", "5 gün kaldı"),
        EventBanner("e3", "Ludo Turnuvası", "Ücretsiz sanal jetonlu sosyal masa oyunu etkinliği.", "1.000 Sanal Jeton", "Her akşam 21:00"),
    )

    val coupons = mapOf(
        "VORA2026" to 250L,
        "HOSGELDIN" to 150L,
        "SESLIODA" to 300L,
    )

    val soundEffects = listOf("Alkış 👏", "Kahkaha 😂", "Konfeti 🎉", "Drumroll 🥁", "Tebrik ✨", "DJ Korna 📣")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
