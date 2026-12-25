package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voraDataStore by preferencesDataStore(name = "vora_prefs")

data class LocalPrefs(
    val darkTheme: Boolean = true,
    val language: String = "tr",
    val audioQuality: String = "HIGH",
    val notifyMessages: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyRooms: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val lastDailyClaimDate: String = "",
    val redeemedCoupons: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet(),
    val friendUserIds: Set<String> = emptySet(),
    val likedMomentIds: Set<String> = emptySet(),
    val kvkkAccepted: Boolean = false,
    val wheelSpinDate: String = "",
    val wheelSpinsToday: Int = 0,
    val lastQuizDate: String = "",
)

class PreferencesRepository(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyLanguage = stringPreferencesKey("language")
    private val keyAudioQuality = stringPreferencesKey("audio_quality")
    private val keyNotifyMessages = booleanPreferencesKey("notify_messages")
    private val keyNotifyLikes = booleanPreferencesKey("notify_likes")
    private val keyNotifyRooms = booleanPreferencesKey("notify_rooms")
    private val keySoundFx = booleanPreferencesKey("sound_fx")
    private val keyDailyClaim = stringPreferencesKey("last_daily_claim")
    private val keyCoupons = stringSetPreferencesKey("redeemed_coupons")
    private val keyBlocked = stringSetPreferencesKey("blocked_users")
    private val keyFriends = stringSetPreferencesKey("friend_users")
    private val keyLiked = stringSetPreferencesKey("liked_moments")
    private val keyKvkk = booleanPreferencesKey("kvkk_accepted")
    private val keyWheelDate = stringPreferencesKey("wheel_spin_date")
    private val keyWheelCount = intPreferencesKey("wheel_spin_count")
    private val keyQuizDate = stringPreferencesKey("last_quiz_date")

    val prefsFlow: Flow<LocalPrefs> = context.voraDataStore.data.map { p ->
        LocalPrefs(
            darkTheme = p[keyDarkTheme] ?: true,
            language = p[keyLanguage] ?: "tr",
            audioQuality = p[keyAudioQuality] ?: "HIGH",
            notifyMessages = p[keyNotifyMessages] ?: true,
            notifyLikes = p[keyNotifyLikes] ?: true,
            notifyRooms = p[keyNotifyRooms] ?: true,
            soundEffectsEnabled = p[keySoundFx] ?: true,
            lastDailyClaimDate = p[keyDailyClaim] ?: "",
            redeemedCoupons = p[keyCoupons] ?: emptySet(),
            blockedUserIds = p[keyBlocked] ?: emptySet(),
            friendUserIds = p[keyFriends] ?: emptySet(),
            likedMomentIds = p[keyLiked] ?: emptySet(),
            kvkkAccepted = p[keyKvkk] ?: false,
            wheelSpinDate = p[keyWheelDate] ?: "",
            wheelSpinsToday = p[keyWheelCount] ?: 0,
            lastQuizDate = p[keyQuizDate] ?: "",
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.voraDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        context.voraDataStore.edit { it[keyLanguage] = lang }
    }

    suspend fun setAudioQuality(quality: String) {
        context.voraDataStore.edit { it[keyAudioQuality] = quality }
    }

    suspend fun setNotifications(messages: Boolean, likes: Boolean, rooms: Boolean) {
        context.voraDataStore.edit {
            it[keyNotifyMessages] = messages
            it[keyNotifyLikes] = likes
            it[keyNotifyRooms] = rooms
        }
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.voraDataStore.edit { it[keySoundFx] = enabled }
    }

    suspend fun markDailyClaimed(dateKey: String) {
        context.voraDataStore.edit { it[keyDailyClaim] = dateKey }
    }

    suspend fun addRedeemedCoupon(code: String) {
        context.voraDataStore.edit {
            val current = it[keyCoupons] ?: emptySet()
            it[keyCoupons] = current + code.uppercase()
        }
    }

    suspend fun toggleBlocked(userId: String) {
        context.voraDataStore.edit {
            val current = it[keyBlocked] ?: emptySet()
            it[keyBlocked] = if (userId in current) current - userId else current + userId
        }
    }

    suspend fun toggleFriend(userId: String) {
        context.voraDataStore.edit {
            val current = it[keyFriends] ?: emptySet()
            it[keyFriends] = if (userId in current) current - userId else current + userId
        }
    }

    suspend fun toggleLikedMoment(momentId: String) {
        context.voraDataStore.edit {
            val current = it[keyLiked] ?: emptySet()
            it[keyLiked] = if (momentId in current) current - momentId else current + momentId
        }
    }

    suspend fun setKvkkAccepted(accepted: Boolean) {
        context.voraDataStore.edit { it[keyKvkk] = accepted }
    }

    suspend fun recordWheelSpin(dateKey: String) {
        context.voraDataStore.edit { p ->
            val currentDate = p[keyWheelDate] ?: ""
            val currentCount = if (currentDate == dateKey) (p[keyWheelCount] ?: 0) else 0
            p[keyWheelDate] = dateKey
            p[keyWheelCount] = currentCount + 1
        }
    }

    suspend fun markQuizClaimed(dateKey: String) {
        context.voraDataStore.edit { it[keyQuizDate] = dateKey }
    }
}
