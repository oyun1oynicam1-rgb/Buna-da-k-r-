package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class VoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google hesabıyla giriş yapılması gerekiyor.")

    private fun shortNumericId(uid: String): String {
        val h = abs(uid.hashCode() % 900000) + 100000
        return h.toString()
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- BOOTSTRAP REAL FIREBASE PROFILE & ADMIN RBAC ---
    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Giriş gerekli"))
            val uid = user.uid
            val isOwnerAdmin = user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName ?: "Vora Üyesi").trim().take(36).ifBlank { "Vora Üyesi" }
                val payload = mapOf(
                    "userId" to uid,
                    "numericVoraId" to shortNumericId(uid),
                    "displayName" to safeName,
                    "bio" to "",
                    "avatarKey" to "hero",
                    "frameStyle" to if (isOwnerAdmin) "ROYAL" else "AURORA",
                    "vipLevel" to 0L,
                    "aristocracyTier" to "NONE",
                    "coins" to 0L,
                    "diamonds" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "role" to if (isOwnerAdmin) "ADMIN" else "USER",
                    "status" to "ACTIVE",
                    "language" to "tr",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else if (isOwnerAdmin && snap.getString("role") != "ADMIN") {
                ref.update(
                    mapOf(
                        "role" to "ADMIN",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (isOwnerAdmin) {
                val adminRef = db.collection("admins").document(uid)
                if (!adminRef.get().await().exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to (user.email ?: ADMIN_EMAIL),
                            "role" to "ADMIN",
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            val privRef = ref.collection("private").document("account")
            if (!privRef.get().await().exists()) {
                val privPayload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: ""),
                    "notifyMessages" to true,
                    "notifyLikes" to true,
                    "notifyRooms" to true,
                    "audioQuality" to "HIGH",
                    "darkTheme" to true,
                    "kvkkAccepted" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                privRef.set(privPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private companion object {
        const val ADMIN_EMAIL = "oyuncucocukxs@gmail.com"
    }

    // --- REALTIME STREAMS ---
    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    fun observeActiveUsers(userId: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.diamonds }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeLiveRooms(userId: String): Flow<List<VoiceRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.onlineCount }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeRoom(userId: String, roomId: String): Flow<VoiceRoom?> = flow {
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    fun observeRoomMessages(userId: String, roomId: String): Flow<List<RoomMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeMoments(userId: String): Flow<List<MomentPost>> = flow {
        val path = "moments"
        emitAll(
            db.collection("moments")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MomentPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeMomentComments(userId: String, momentId: String): Flow<List<MomentComment>> = flow {
        val path = "moments/$momentId/comments"
        emitAll(
            db.collection("moments").document(momentId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MomentComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeDirectMessages(userId: String, convId: String): Flow<List<DirectMessage>> = flow {
        val path = "conversations/$convId/messages"
        emitAll(
            db.collection("conversations").document(convId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeMyGiftLedger(userId: String): Flow<List<GiftLedgerEntry>> = flow {
        val path = "users/$userId/gifts"
        emitAll(
            db.collection("users").document(userId).collection("gifts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAgencies(userId: String): Flow<List<Agency>> = flow {
        val path = "agencies"
        emitAll(
            db.collection("agencies")
                .whereIn("status", listOf("ACTIVE", "PENDING"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeModLogsIfStaff(userId: String): Flow<List<ModLog>> = flow {
        val path = "modLogs"
        emitAll(
            db.collection("modLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllUsersIfStaff(userId: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.diamonds }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllRoomsIfStaff(userId: String): Flow<List<VoiceRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllAgenciesIfStaff(userId: String): Flow<List<Agency>> = flow {
        val path = "agencies"
        emitAll(
            db.collection("agencies")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeAllTicketsIfStaff(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    // --- MUTATIONS ---
    suspend fun updateProfile(
        displayName: String,
        bio: String,
        frameStyle: String,
        customAvatarUri: String? = null,
        language: String? = null,
    ): Result<Unit> {
        var path = "users/me"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val safeName = displayName.trim().take(40).ifBlank { "Vora Üyesi" }
            val updates = mutableMapOf<String, Any?>(
                "displayName" to safeName,
                "bio" to bio.trim().take(240),
                "frameStyle" to frameStyle.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (customAvatarUri != null) updates["customAvatarUri"] = customAvatarUri.take(500)
            if (language != null && language in listOf("tr", "en", "de", "ar")) updates["language"] = language
            ref.update(updates.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivatePrefs(
        notifyMessages: Boolean,
        notifyLikes: Boolean,
        notifyRooms: Boolean,
        audioQuality: String,
        darkTheme: Boolean,
        kvkkAccepted: Boolean,
    ): Result<Unit> {
        var path = "users/me/private/account"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("account")
            path = ref.path
            ref.update(
                mapOf(
                    "notifyMessages" to notifyMessages,
                    "notifyLikes" to notifyLikes,
                    "notifyRooms" to notifyRooms,
                    "audioQuality" to if (audioQuality in listOf("STANDARD", "HIGH", "STUDIO")) audioQuality else "HIGH",
                    "darkTheme" to darkTheme,
                    "kvkkAccepted" to kvkkAccepted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustCoinsAndLog(
        coinDelta: Long,
        diamondDelta: Long,
        direction: String,
        giftName: String,
        counterpartyName: String,
        note: String = "",
        vipLevelOverride: Long? = null,
        aristocracyOverride: String? = null,
    ): Result<Unit> {
        var path = "users/me"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val giftRef = userRef.collection("gifts").document()
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coins") ?: 0L
                val currentDiamonds = snap.getLong("diamonds") ?: 0L
                if (coinDelta < 0 && currentCoins + coinDelta < 0) {
                    throw IllegalStateException("Yetersiz bakiye.")
                }
                val nextCoins = (currentCoins + coinDelta).coerceIn(0L, 10_000_000L)
                val nextDiamonds = (currentDiamonds + diamondDelta).coerceIn(0L, 10_000_000L)
                val updates = mutableMapOf<String, Any>(
                    "coins" to nextCoins,
                    "diamonds" to nextDiamonds,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (vipLevelOverride != null) updates["vipLevel"] = vipLevelOverride.coerceIn(0L, 10L)
                if (aristocracyOverride != null) updates["aristocracyTier"] = aristocracyOverride
                tx.update(userRef, updates)
                tx.set(
                    giftRef,
                    mapOf(
                        "userId" to uid,
                        "counterpartyName" to counterpartyName.take(60),
                        "direction" to direction,
                        "giftName" to giftName.take(60),
                        "coinAmount" to coinDelta,
                        "diamondAmount" to diamondDelta,
                        "note" to note.take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        ownerName: String,
        title: String,
        topic: String,
        mode: String,
        coverKey: String,
        locked: Boolean,
        roomPasscode: String,
        privacyHidden: Boolean,
    ): Result<VoiceRoom> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document()
            path = ref.path
            val safeOwner = ownerName.trim().take(40).ifBlank { "Sunucu" }
            val safeTitle = title.trim().take(60).ifBlank { "Yeni Sesli Oda" }
            val safeTopic = topic.trim().take(120)
            val safeMode = if (mode in listOf("VOICE", "VIDEO", "DUET", "KARAOKE", "GAMES")) mode else "VOICE"
            val safeCover = coverKey.take(40)
            val safePass = roomPasscode.take(20)
            val invite = "VORA${(1000..9999).random()}"
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "ownerName" to safeOwner,
                "title" to safeTitle,
                "topic" to safeTopic,
                "mode" to safeMode,
                "coverKey" to safeCover,
                "locked" to locked,
                "privacyHidden" to privacyHidden,
                "inviteCode" to invite,
                "onlineCount" to 1L,
                "status" to "LIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safePass.isNotBlank()) payload["roomPasscode"] = safePass
            ref.set(payload.filterValues { it != null }).await()
            Result.success(
                VoiceRoom(
                    id = ref.id,
                    ownerId = uid,
                    ownerName = safeOwner,
                    title = safeTitle,
                    topic = safeTopic,
                    mode = safeMode,
                    coverKey = safeCover,
                    locked = locked,
                    roomPasscode = safePass,
                    privacyHidden = privacyHidden,
                    inviteCode = invite,
                    onlineCount = 1L,
                    status = "LIVE",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomId: String,
        title: String,
        topic: String,
        mode: String,
        locked: Boolean,
        passcode: String,
        coverKey: String,
        privacyHidden: Boolean,
    ): Result<Unit> {
        var path = "rooms/$roomId"
        return try {
            requireUserId()
            val ref = db.collection("rooms").document(roomId)
            path = ref.path
            val updates = mutableMapOf<String, Any?>(
                "title" to title.trim().take(60).ifBlank { "Sesli Oda" },
                "topic" to topic.trim().take(120),
                "mode" to if (mode in listOf("VOICE", "VIDEO", "DUET", "KARAOKE", "GAMES")) mode else "VOICE",
                "locked" to locked,
                "roomPasscode" to passcode.take(20),
                "coverKey" to coverKey.take(40),
                "privacyHidden" to privacyHidden,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(updates.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustRoomOnlineCount(roomId: String, delta: Long) {
        try {
            requireUserId()
            val ref = db.collection("rooms").document(roomId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists() || snap.getString("status") != "LIVE") return@runTransaction
                val current = snap.getLong("onlineCount") ?: 0L
                val next = (current + delta).coerceIn(0L, 100_000L)
                tx.update(
                    ref,
                    mapOf(
                        "onlineCount" to next,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("VoraRepo", "onlineCount adjust skipped: ${e.message}")
        }
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> {
        var path = "rooms/$roomId"
        return try {
            requireUserId()
            val ref = db.collection("rooms").document(roomId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(roomId: String, senderName: String, senderVip: Long, text: String, kind: String = "CHAT"): Result<Unit> {
        var path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomId).collection("messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(40).ifBlank { "Üye" },
                    "senderVip" to senderVip.coerceIn(0L, 10L),
                    "text" to text.trim().take(300),
                    "kind" to kind,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMoment(authorName: String, authorAvatarKey: String, authorVip: Long, caption: String, imageKey: String, customImageUri: String): Result<Unit> {
        var path = "moments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("moments").document()
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to authorName.take(40).ifBlank { "Üye" },
                "authorAvatarKey" to authorAvatarKey.take(40).ifBlank { "hero" },
                "authorVip" to authorVip.coerceIn(0L, 10L),
                "caption" to caption.trim().take(500),
                "imageKey" to imageKey.take(40),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (customImageUri.isNotBlank()) payload["customImageUri"] = customImageUri.take(500)
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMoment(momentId: String): Result<Unit> {
        var path = "moments/$momentId"
        return try {
            requireUserId()
            val ref = db.collection("moments").document(momentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementMomentLike(momentId: String, delta: Long): Result<Unit> {
        var path = "moments/$momentId"
        return try {
            requireUserId()
            val ref = db.collection("moments").document(momentId)
            path = ref.path
            db.runTransaction { tx ->
                val current = tx.get(ref).getLong("likesCount") ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "likesCount" to (current + delta).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyFollowingCount(delta: Long) {
        try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val cur = tx.get(ref).getLong("followingCount") ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "followingCount" to (cur + delta).coerceIn(0L, 10_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("VoraRepo", "followingCount update skipped: ${e.message}")
        }
    }

    suspend fun addMomentComment(momentId: String, authorName: String, text: String): Result<Unit> {
        var path = "moments/$momentId/comments"
        return try {
            val uid = requireUserId()
            val momentRef = db.collection("moments").document(momentId)
            val commentRef = momentRef.collection("comments").document()
            path = commentRef.path
            db.runTransaction { tx ->
                val count = tx.get(momentRef).getLong("commentsCount") ?: 0L
                tx.set(
                    commentRef,
                    mapOf(
                        "authorId" to uid,
                        "authorName" to authorName.take(40).ifBlank { "Üye" },
                        "text" to text.trim().take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    momentRef,
                    mapOf(
                        "commentsCount" to count + 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMomentComment(momentId: String, commentId: String): Result<Unit> {
        var path = "moments/$momentId/comments/$commentId"
        return try {
            requireUserId()
            val momentRef = db.collection("moments").document(momentId)
            val commentRef = momentRef.collection("comments").document(commentId)
            path = commentRef.path
            db.runTransaction { tx ->
                val count = tx.get(momentRef).getLong("commentsCount") ?: 0L
                tx.delete(commentRef)
                tx.update(
                    momentRef,
                    mapOf(
                        "commentsCount" to (count - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun startOrSendDirectMessage(peerUid: String, peerName: String, text: String): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val members = listOf(uid, peerUid).sorted()
            val convId = "dm_${members[0].take(12)}_${members[1].take(12)}".replace(Regex("[^a-zA-Z0-9_-]"), "")
            val convRef = db.collection("conversations").document(convId)
            path = convRef.path
            val trimmed = text.trim().take(500).ifBlank { "Merhaba!" }
            if (!convRef.get().await().exists()) {
                convRef.set(
                    mapOf(
                        "memberUids" to members,
                        "peerDisplayName" to peerName.take(40).ifBlank { "Vora Üyesi" },
                        "lastMessage" to trimmed.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                convRef.update(
                    mapOf(
                        "lastMessage" to trimmed.take(300),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            convRef.collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "memberUids" to members,
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createAgencyApplication(name: String, region: String, description: String, requestReseller: Boolean): Result<Unit> {
        var path = "agencies"
        return try {
            val uid = requireUserId()
            val ref = db.collection("agencies").document()
            path = ref.path
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to name.trim().take(50),
                    "region" to region.trim().take(40).ifBlank { "Türkiye" },
                    "description" to description.trim().take(240),
                    "memberCount" to 1L,
                    "resellerTier" to if (requestReseller) "PENDING" else "NONE",
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportOrInvoiceTicket(
        userName: String,
        category: String,
        subject: String,
        body: String,
        amountVirtual: Long = 0L,
    ): Result<Unit> {
        var path = "supportTickets"
        return try {
            val uid = requireUserId()
            val ref = db.collection("supportTickets").document()
            path = ref.path
            val kdv = (amountVirtual * 20L) / 100L
            val net = (amountVirtual - kdv).coerceAtLeast(0L)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.take(40).ifBlank { "Üye" },
                    "category" to category,
                    "subject" to subject.trim().take(80),
                    "body" to body.trim().take(500),
                    "amountVirtual" to amountVirtual.coerceAtLeast(0L),
                    "kdvAmount" to kdv,
                    "netAmount" to net,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- STAFF / MODERATOR / DEVELOPER / ADMIN ACTIONS ---
    suspend fun staffBanOrCloseRoom(roomId: String, newStatus: String, actorName: String, actorRole: String): Result<Unit> {
        var path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomId)
            path = ref.path
            ref.update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeModLog(uid, actorName, actorRole, "ROOM_$newStatus", "ROOM", roomId, "Oda durumu güncellendi: $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdateAgencyStatus(agencyId: String, status: String, resellerTier: String, actorName: String, actorRole: String): Result<Unit> {
        var path = "agencies/$agencyId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("agencies").document(agencyId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status,
                    "resellerTier" to resellerTier,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            writeModLog(uid, actorName, actorRole, "AGENCY_$status", "AGENCY", agencyId, "Bayilik: $resellerTier")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdateUserStatus(targetUserId: String, newStatus: String, actorName: String, actorRole: String): Result<Unit> {
        var path = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            if (newStatus !in listOf("ACTIVE", "MUTED", "BANNED")) {
                return Result.failure(IllegalArgumentException("Geçersiz durum"))
            }
            val ref = db.collection("users").document(targetUserId)
            path = ref.path
            ref.update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeModLog(uid, actorName, actorRole, "USER_$newStatus", "USER", targetUserId, "Kullanıcı durumu: $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserRole(targetUserId: String, newRole: String, actorName: String, actorRole: String): Result<Unit> {
        var path = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            if (newRole !in listOf("USER", "MODERATOR", "DEVELOPER", "ADMIN")) {
                return Result.failure(IllegalArgumentException("Geçersiz rol"))
            }
            val ref = db.collection("users").document(targetUserId)
            path = ref.path
            ref.update(mapOf("role" to newRole, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeModLog(uid, actorName, actorRole, "ROLE_$newRole", "USER", targetUserId, "Yetki rolü güncellendi: $newRole")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserCoins(targetUserId: String, coinDelta: Long, actorName: String, actorRole: String): Result<Unit> {
        var path = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(targetUserId)
            path = ref.path
            val nextBalance = db.runTransaction { tx ->
                val current = tx.get(ref).getLong("coins") ?: 0L
                val next = (current + coinDelta).coerceIn(0L, 10_000_000L)
                tx.update(ref, mapOf("coins" to next, "updatedAt" to FieldValue.serverTimestamp()))
                next
            }.await()
            val sign = if (coinDelta >= 0) "+" else ""
            writeModLog(uid, actorName, actorRole, "COINS_ADJUST", "USER", targetUserId, "Jeton: $sign$coinDelta (Yeni: $nextBalance)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdateTicketStatus(ticketId: String, newStatus: String, actorName: String, actorRole: String): Result<Unit> {
        var path = "supportTickets/$ticketId"
        return try {
            val uid = requireUserId()
            if (newStatus !in listOf("OPEN", "IN_REVIEW", "RESOLVED")) {
                return Result.failure(IllegalArgumentException("Geçersiz talep durumu"))
            }
            val ref = db.collection("supportTickets").document(ticketId)
            path = ref.path
            ref.update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            writeModLog(uid, actorName, actorRole, "TICKET_$newStatus", "TICKET", ticketId, "Talep durumu: $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun conversationIdFor(peerUid: String): String {
        val uid = auth.currentUser?.uid ?: return ""
        val members = listOf(uid, peerUid).sorted()
        return "dm_${members[0].take(12)}_${members[1].take(12)}".replace(Regex("[^a-zA-Z0-9_-]"), "")
    }

    private suspend fun writeModLog(actorId: String, actorName: String, actorRole: String, action: String, targetType: String, targetId: String, details: String) {
        try {
            val roleSafe = if (actorRole in listOf("MODERATOR", "DEVELOPER", "ADMIN")) actorRole else "MODERATOR"
            db.collection("modLogs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.take(40),
                    "actorRole" to roleSafe,
                    "action" to action.take(60),
                    "targetType" to targetType.take(30),
                    "targetId" to targetId.take(128),
                    "details" to details.take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: Exception) {
            Log.w("VoraRepo", "Mod log write skipped: ${e.message}")
        }
    }
}
