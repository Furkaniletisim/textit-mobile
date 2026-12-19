package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AvatarConfig
import com.example.model.AvatarMood
import com.example.model.AvatarPresets
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.DoodleStroke
import com.example.model.Friendship
import com.example.model.MessageType
import com.example.model.PlacedSticker
import com.example.model.SnapPayload
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.example.model.friendshipDocId
import com.example.model.safeEnum
import com.example.model.safeEnumOrNull
import com.example.model.sanitizeUsername
import com.example.model.shortId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TextitRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- Real-time Observers ---

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> if (snap.exists()) parseUserProfile(snap) else null }
                .catch { error -> handleStreamError(error, uid, OperationType.GET, path) }
        )
    }

    fun observeDiscoverableUsers(uid: String): Flow<List<UserProfile>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection(path)
                .whereEqualTo("isDiscoverable", true)
                .snapshots()
                .map { snapshot -> snapshot.documents.mapNotNull(::parseUserProfile) }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeFriendships(uid: String): Flow<List<Friendship>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "friendships"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snapshot -> snapshot.documents.mapNotNull(::parseFriendship) }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeThreads(uid: String): Flow<List<ChatThread>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "threads"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull(::parseThread)
                        .sortedByDescending { it.lastMessageTime }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeMessages(uid: String, threadId: String): Flow<List<ChatMessage>> = flow {
        if (uid.isBlank() || threadId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "threads/$threadId/messages"
        emitAll(
            db.collection("threads").document(threadId).collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull(::parseMessage)
                        .sortedBy { it.timestamp }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeStories(uid: String): Flow<List<StoryItem>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "stories"
        emitAll(
            db.collection(path)
                .whereArrayContains("audienceIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull(::parseStory)
                        .sortedBy { it.timestamp }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Profile & Onboarding ---

    suspend fun createProfile(
        displayNameRaw: String,
        usernameRaw: String,
        email: String,
        initialAvatar: AvatarConfig = AvatarPresets.randomConfig()
    ): Result<UserProfile> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val name = displayNameRaw.trim().take(40)
            require(name.length >= 2) { "Name must be at least 2 characters." }
            val usernameLower = sanitizeUsername(usernameRaw)
            require(usernameLower.length >= 3) { "Username must be at least 3 characters." }

            // Check uniqueness
            val claimRef = db.collection("usernames").document(usernameLower)
            val claimSnap = try {
                claimRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (claimSnap != null && claimSnap.exists() && claimSnap.getString("userId") != uid) {
                return Result.failure(IllegalArgumentException("@$usernameLower is already taken."))
            }

            val formattedHandle = "@$usernameLower"
            val nowMs = System.currentTimeMillis()
            val profileRef = db.collection("users").document(uid)
            val privateRef = profileRef.collection("private").document("info")
            path = profileRef.path

            val batch = db.batch()
            batch.set(
                profileRef,
                mapOf(
                    "id" to uid,
                    "name" to name,
                    "username" to formattedHandle,
                    "usernameLower" to usernameLower,
                    "bio" to "Hey there! I'm on Textit.",
                    "avatar" to initialAvatar.toFirestoreMap(),
                    "streakCount" to 0L,
                    "streakExpiringSoon" to false,
                    "isOnline" to true,
                    "isDiscoverable" to true,
                    "snapScore" to 0L,
                    "lastActiveLabel" to "now",
                    "joinedAt" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                privateRef,
                mapOf(
                    "uid" to uid,
                    "email" to email.take(254),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (claimSnap == null || !claimSnap.exists()) {
                batch.set(
                    claimRef,
                    mapOf(
                        "usernameLower" to usernameLower,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(
                UserProfile(
                    id = uid,
                    name = name,
                    username = formattedHandle,
                    usernameLower = usernameLower,
                    bio = "Hey there! I'm on Textit.",
                    avatar = initialAvatar,
                    online = true,
                    discoverable = true,
                    lastActiveLabel = "now",
                    joinedAt = nowMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(nameRaw: String, bioRaw: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val name = nameRaw.trim().take(40)
            require(name.length >= 2) { "Name must be at least 2 characters." }
            val bio = bioRaw.trim().take(140)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "name" to name,
                    "bio" to bio,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun saveAvatar(avatar: AvatarConfig): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "avatar" to avatar.toFirestoreMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteAccount(usernameLower: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()
            batch.delete(userRef.collection("private").document("info"))
            batch.delete(userRef)
            if (usernameLower.isNotBlank()) {
                batch.delete(db.collection("usernames").document(usernameLower))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Friendships ---

    suspend fun sendFriendRequest(targetUserId: String): Result<Unit> {
        var path = "friendships"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid user." }
            val (userA, userB) = if (uid < targetUserId) uid to targetUserId else targetUserId to uid
            val fId = friendshipDocId(uid, targetUserId)
            val docRef = db.collection("friendships").document(fId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "id" to fId,
                    "userA" to userA,
                    "userB" to userB,
                    "memberIds" to listOf(userA, userB),
                    "status" to "pending",
                    "requestedBy" to uid,
                    "streakCount" to 0L,
                    "streakExpiringSoon" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun sendFriendRequestByUsername(raw: String): Result<String> {
        var path = "usernames"
        return try {
            val uid = requireUserId()
            val handle = sanitizeUsername(raw)
            require(handle.length >= 3) { "Enter a valid @username." }
            path = "usernames/$handle"
            val snap = db.collection("usernames").document(handle).get().await()
            val targetUid = snap.getString("userId")
                ?: return Result.failure(IllegalArgumentException("No user found for @$handle."))
            if (targetUid == uid) {
                return Result.failure(IllegalArgumentException("You can't add yourself."))
            }
            sendFriendRequest(targetUid).getOrThrow()
            Result.success("@$handle")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(otherUserId: String): Result<Unit> {
        var path = "friendships"
        return try {
            val uid = requireUserId()
            val fId = friendshipDocId(uid, otherUserId)
            val docRef = db.collection("friendships").document(fId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun removeFriend(otherUserId: String): Result<Unit> {
        var path = "friendships"
        return try {
            val uid = requireUserId()
            val fId = friendshipDocId(uid, otherUserId)
            val docRef = db.collection("friendships").document(fId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Threads & Groups ---

    suspend fun ensureDirectThread(otherUser: UserProfile, existingThreads: List<ChatThread>): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val existing = existingThreads.firstOrNull {
            !it.group && it.memberIds.size == 2 && it.memberIds.contains(uid) && it.memberIds.contains(otherUser.id)
        }
        if (existing != null) return Result.success(existing.id)

        val threadId = "dm_${friendshipDocId(uid, otherUser.id)}"
        var path = "threads/$threadId"
        return try {
            val docRef = db.collection("threads").document(threadId)
            path = docRef.path
            val snap = try { docRef.get().await() } catch (_: Exception) { null }
            if (snap != null && snap.exists()) return Result.success(threadId)

            docRef.set(
                mapOf(
                    "id" to threadId,
                    "isGroup" to false,
                    "title" to otherUser.name.take(64),
                    "memberIds" to listOf(uid, otherUser.id),
                    "adminId" to null,
                    "groupEmoji" to "\uD83D\uDCAC",
                    "lastMessagePreview" to "Say hi!",
                    "lastMessageTime" to System.currentTimeMillis(),
                    "unreadByUser" to mapOf(uid to 0L, otherUser.id to 0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveGroup(
        existingThread: ChatThread?,
        titleRaw: String,
        emoji: String,
        memberIds: List<String>
    ): Result<String> {
        var path = "threads"
        return try {
            val uid = requireUserId()
            val title = titleRaw.trim().take(64)
            require(title.isNotBlank()) { "Group name is required." }
            val safeMembers = (memberIds + uid).distinct().take(50)
            if (existingThread == null) {
                val threadId = shortId("grp", 10)
                val docRef = db.collection("threads").document(threadId)
                path = docRef.path
                docRef.set(
                    mapOf(
                        "id" to threadId,
                        "isGroup" to true,
                        "title" to title,
                        "memberIds" to safeMembers,
                        "adminId" to uid,
                        "groupEmoji" to emoji.take(12).ifBlank { "\uD83D\uDC4B" },
                        "lastMessagePreview" to "Group created",
                        "lastMessageTime" to System.currentTimeMillis(),
                        "unreadByUser" to safeMembers.associateWith { 0L },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(threadId)
            } else {
                val docRef = db.collection("threads").document(existingThread.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to title,
                        "groupEmoji" to emoji.take(12).ifBlank { "\uD83D\uDC4B" },
                        "memberIds" to safeMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingThread.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearUnread(thread: ChatThread): Result<Unit> {
        var path = "threads/${thread.id}"
        return try {
            val uid = requireUserId()
            if ((thread.unreadByUser[uid] ?: 0L) == 0L) return Result.success(Unit)
            val updated = thread.unreadByUser.toMutableMap().apply { put(uid, 0L) }
            db.collection("threads").document(thread.id).update(
                mapOf(
                    "unreadByUser" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- Messages, Stickers, Reactions & Snaps ---

    suspend fun sendTextMessage(
        thread: ChatThread,
        sender: UserProfile,
        textRaw: String,
        replyTo: ChatMessage? = null
    ): Result<Unit> {
        var path = "threads/${thread.id}/messages"
        return try {
            val uid = requireUserId()
            val text = textRaw.trim().take(1000)
            require(text.isNotEmpty()) { "Message cannot be empty." }
            val msgId = shortId("msg", 12)
            val nowMs = System.currentTimeMillis()
            val msgRef = db.collection("threads").document(thread.id).collection("messages").document(msgId)
            val threadRef = db.collection("threads").document(thread.id)
            path = msgRef.path

            val unread = thread.unreadByUser.toMutableMap()
            thread.memberIds.forEach { member ->
                unread[member] = if (member == uid) 0L else (unread[member] ?: 0L) + 1L
            }

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "id" to msgId,
                    "threadId" to thread.id,
                    "senderId" to uid,
                    "senderName" to sender.name.take(40).ifBlank { "User" },
                    "type" to MessageType.TEXT.name,
                    "text" to text,
                    "timestamp" to nowMs,
                    "isSaved" to false,
                    "replyToId" to replyTo?.id,
                    "replyPreview" to replyTo?.text?.ifBlank { "Snap" }?.take(180),
                    "replySenderName" to replyTo?.senderName?.take(40),
                    "reactions" to emptyMap<String, Long>(),
                    "snap" to null,
                    "stickerMood" to null,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                threadRef,
                mapOf(
                    "lastMessagePreview" to text.take(180),
                    "lastMessageTime" to nowMs,
                    "unreadByUser" to unread,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSticker(
        thread: ChatThread,
        sender: UserProfile,
        mood: AvatarMood
    ): Result<Unit> {
        var path = "threads/${thread.id}/messages"
        return try {
            val uid = requireUserId()
            val msgId = shortId("stk", 12)
            val nowMs = System.currentTimeMillis()
            val preview = "${mood.emoji} ${mood.badgeText}"
            val msgRef = db.collection("threads").document(thread.id).collection("messages").document(msgId)
            val threadRef = db.collection("threads").document(thread.id)
            path = msgRef.path

            val unread = thread.unreadByUser.toMutableMap()
            thread.memberIds.forEach { member ->
                unread[member] = if (member == uid) 0L else (unread[member] ?: 0L) + 1L
            }

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "id" to msgId,
                    "threadId" to thread.id,
                    "senderId" to uid,
                    "senderName" to sender.name.take(40).ifBlank { "User" },
                    "type" to MessageType.STICKER.name,
                    "text" to preview,
                    "timestamp" to nowMs,
                    "isSaved" to false,
                    "replyToId" to null,
                    "replyPreview" to null,
                    "replySenderName" to null,
                    "reactions" to emptyMap<String, Long>(),
                    "snap" to null,
                    "stickerMood" to mood.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                threadRef,
                mapOf(
                    "lastMessagePreview" to preview,
                    "lastMessageTime" to nowMs,
                    "unreadByUser" to unread,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveMessage(threadId: String, message: ChatMessage): Result<Unit> {
        val path = "threads/$threadId/messages/${message.id}"
        return try {
            requireUserId()
            db.collection("threads").document(threadId)
                .collection("messages").document(message.id)
                .update("isSaved", !message.saved)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(threadId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "threads/$threadId/messages/${message.id}"
        return try {
            requireUserId()
            val updated = message.reactions.toMutableMap()
            val next = (updated[emoji] ?: 0L) + 1L
            if (updated.size >= 20 && !updated.containsKey(emoji)) return Result.success(Unit)
            updated[emoji] = next
            db.collection("threads").document(threadId)
                .collection("messages").document(message.id)
                .update("reactions", updated)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSnap(
        sender: UserProfile,
        payload: SnapPayload,
        targetThreads: List<ChatThread>,
        postToStory: Boolean,
        acceptedFriendIds: List<String>
    ): Result<Unit> {
        var path = "threads"
        return try {
            val uid = requireUserId()
            val nowMs = System.currentTimeMillis()
            val batch = db.batch()
            var scoreGain = 0L

            targetThreads.forEach { thread ->
                val msgId = shortId("snp", 12)
                val msgRef = db.collection("threads").document(thread.id).collection("messages").document(msgId)
                path = msgRef.path
                val snapWithId = payload.copy(id = shortId("p", 10), openedByIds = listOf(uid))
                val unread = thread.unreadByUser.toMutableMap()
                thread.memberIds.forEach { member ->
                    unread[member] = if (member == uid) 0L else (unread[member] ?: 0L) + 1L
                }
                batch.set(
                    msgRef,
                    mapOf(
                        "id" to msgId,
                        "threadId" to thread.id,
                        "senderId" to uid,
                        "senderName" to sender.name.take(40).ifBlank { "User" },
                        "type" to MessageType.SNAP.name,
                        "text" to payload.caption.take(180).ifBlank { "Snap" },
                        "timestamp" to nowMs,
                        "isSaved" to false,
                        "replyToId" to null,
                        "replyPreview" to null,
                        "replySenderName" to null,
                        "reactions" to emptyMap<String, Long>(),
                        "snap" to snapWithId.toFirestoreMap(),
                        "stickerMood" to null,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("threads").document(thread.id),
                    mapOf(
                        "lastMessagePreview" to "New Snap",
                        "lastMessageTime" to nowMs,
                        "unreadByUser" to unread,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                scoreGain += 1L
            }

            if (postToStory) {
                val storyId = shortId("sty", 12)
                val storyRef = db.collection("stories").document(storyId)
                path = storyRef.path
                val audience = (acceptedFriendIds + uid).distinct().take(100)
                batch.set(
                    storyRef,
                    mapOf(
                        "id" to storyId,
                        "userId" to uid,
                        "authorName" to sender.name.take(40).ifBlank { "User" },
                        "audienceIds" to audience,
                        "timestamp" to nowMs,
                        "caption" to payload.caption.take(200),
                        "sourceResKey" to payload.sourceResKey,
                        "sourceUri" to payload.sourceUri,
                        "filter" to payload.filter.name,
                        "doodles" to payload.doodles.take(30).map { it.toFirestoreMap() },
                        "stickers" to payload.stickers.take(20).map { it.toFirestoreMap() },
                        "viewedByIds" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                scoreGain += 2L
            }

            if (scoreGain > 0L) {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "snapScore" to FieldValue.increment(scoreGain),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markSnapViewed(message: ChatMessage, isReplay: Boolean): Result<Unit> {
        val snap = message.snap ?: return Result.success(Unit)
        val path = "threads/${message.threadId}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val opened = (snap.openedByIds + uid).distinct().take(60)
            val replayed = if (isReplay) (snap.replayedByIds + uid).distinct().take(60) else snap.replayedByIds
            val updated = snap.copy(openedByIds = opened, replayedByIds = replayed)
            db.collection("threads").document(message.threadId)
                .collection("messages").document(message.id)
                .update("snap", updated.toFirestoreMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: StoryItem): Result<Unit> {
        val path = "stories/${story.id}"
        return try {
            val uid = requireUserId()
            if (story.viewedByIds.contains(uid)) return Result.success(Unit)
            val updated = (story.viewedByIds + uid).distinct().take(120)
            db.collection("stories").document(story.id)
                .update("viewedByIds", updated)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Safe Manual Parsers ---

    private fun parseUserProfile(doc: DocumentSnapshot): UserProfile? {
        val data = doc.data ?: return null
        return UserProfile(
            id = (data["id"] as? String).orEmpty().ifBlank { doc.id },
            name = (data["name"] as? String).orEmpty(),
            username = (data["username"] as? String).orEmpty(),
            usernameLower = (data["usernameLower"] as? String).orEmpty(),
            bio = (data["bio"] as? String).orEmpty(),
            avatar = AvatarConfig.fromMap(data["avatar"] as? Map<*, *>),
            streakCount = (data["streakCount"] as? Number)?.toLong() ?: 0L,
            streakExpiringSoon = data["streakExpiringSoon"] as? Boolean ?: false,
            online = data["isOnline"] as? Boolean ?: false,
            discoverable = data["isDiscoverable"] as? Boolean ?: true,
            snapScore = (data["snapScore"] as? Number)?.toLong() ?: 0L,
            lastActiveLabel = (data["lastActiveLabel"] as? String).orEmpty().ifBlank { "recently" },
            joinedAt = (data["joinedAt"] as? Number)?.toLong() ?: 0L
        )
    }

    private fun parseFriendship(doc: DocumentSnapshot): Friendship? {
        val data = doc.data ?: return null
        return Friendship(
            id = (data["id"] as? String).orEmpty().ifBlank { doc.id },
            userA = (data["userA"] as? String).orEmpty(),
            userB = (data["userB"] as? String).orEmpty(),
            memberIds = (data["memberIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            status = (data["status"] as? String).orEmpty().ifBlank { "pending" },
            requestedBy = (data["requestedBy"] as? String).orEmpty(),
            streakCount = (data["streakCount"] as? Number)?.toLong() ?: 0L,
            streakExpiringSoon = data["streakExpiringSoon"] as? Boolean ?: false
        )
    }

    private fun parseThread(doc: DocumentSnapshot): ChatThread? {
        val data = doc.data ?: return null
        val unreadRaw = (data["unreadByUser"] as? Map<*, *>) ?: emptyMap<Any, Any>()
        val unread = unreadRaw.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            key to ((v as? Number)?.toLong() ?: 0L)
        }.toMap()
        return ChatThread(
            id = (data["id"] as? String).orEmpty().ifBlank { doc.id },
            group = data["isGroup"] as? Boolean ?: false,
            title = (data["title"] as? String).orEmpty().ifBlank { "Chat" },
            memberIds = (data["memberIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            adminId = data["adminId"] as? String,
            groupEmoji = (data["groupEmoji"] as? String).orEmpty().ifBlank { "\uD83D\uDCAC" },
            lastMessagePreview = (data["lastMessagePreview"] as? String).orEmpty(),
            lastMessageTime = (data["lastMessageTime"] as? Number)?.toLong() ?: 0L,
            unreadByUser = unread
        )
    }

    private fun parseMessage(doc: DocumentSnapshot): ChatMessage? {
        val data = doc.data ?: return null
        val reactionsRaw = (data["reactions"] as? Map<*, *>) ?: emptyMap<Any, Any>()
        val reactions = reactionsRaw.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            key to ((v as? Number)?.toLong() ?: 0L)
        }.toMap()
        return ChatMessage(
            id = (data["id"] as? String).orEmpty().ifBlank { doc.id },
            threadId = (data["threadId"] as? String).orEmpty(),
            senderId = (data["senderId"] as? String).orEmpty(),
            senderName = (data["senderName"] as? String).orEmpty(),
            type = safeEnum(data["type"] as? String, MessageType.TEXT),
            text = (data["text"] as? String).orEmpty(),
            timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
            saved = data["isSaved"] as? Boolean ?: false,
            replyToId = data["replyToId"] as? String,
            replyPreview = data["replyPreview"] as? String,
            replySenderName = data["replySenderName"] as? String,
            reactions = reactions,
            snap = SnapPayload.fromMap(data["snap"] as? Map<*, *>),
            stickerMood = (data["stickerMood"] as? String)?.let { safeEnumOrNull<AvatarMood>(it) }
        )
    }

    private fun parseStory(doc: DocumentSnapshot): StoryItem? {
        val data = doc.data ?: return null
        val rawDoodles = (data["doodles"] as? List<*>) ?: emptyList<Any>()
        val rawStickers = (data["stickers"] as? List<*>) ?: emptyList<Any>()
        return StoryItem(
            id = (data["id"] as? String).orEmpty().ifBlank { doc.id },
            userId = (data["userId"] as? String).orEmpty(),
            authorName = (data["authorName"] as? String).orEmpty(),
            audienceIds = (data["audienceIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
            caption = (data["caption"] as? String).orEmpty(),
            sourceResKey = data["sourceResKey"] as? String,
            sourceUri = data["sourceUri"] as? String,
            filter = safeEnum(data["filter"] as? String, com.example.model.SnapFilter.NONE),
            doodles = rawDoodles.mapNotNull { (it as? Map<*, *>)?.let(DoodleStroke::fromMap) },
            stickers = rawStickers.mapNotNull { (it as? Map<*, *>)?.let(PlacedSticker::fromMap) },
            viewedByIds = (data["viewedByIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )
    }
}
