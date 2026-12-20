package com.example.data

import android.content.Context
import com.example.R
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

class MoFatRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeUserCollection(
        collectionName: String
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- User Profile (hashed app login credentials) ---
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getUserProfileOnce(): Result<UserProfile?> = runSafe(OperationType.GET, "users") {
        val uid = requireUserId()
        val snap = userDoc(uid).get().await()
        if (snap.exists()) {
            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
    }

    suspend fun createUserProfile(
        username: String,
        displayName: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        email: String = "",
        phoneNumber: String = ""
    ): Result<Unit> = runSafe(OperationType.CREATE, "users") {
        val uid = requireUserId()
        val cleanUser = username.trim().take(60)
        val cleanName = displayName.trim().ifBlank { cleanUser }.take(80)
        val cleanEmail = email.trim().lowercase().take(160)
        val cleanPhone = phoneNumber.trim().take(32)
        require(cleanUser.length >= 2) { "اسم المستخدم يجب أن لا يقل عن حرفين" }
        require(password.trim().length >= 4) { "كلمة المرور يجب أن لا تقل عن 4 أحرف" }
        if (cleanEmail.isNotEmpty()) {
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "صيغة البريد الإلكتروني غير صحيحة"
            }
        }
        val salt = SecurityUtils.generateSalt(16)
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "username" to cleanUser,
            "displayName" to cleanName,
            "passwordHash" to SecurityUtils.hashSecret(password, salt),
            "passwordSalt" to salt,
            "recoveryQuestion" to recoveryQuestion.trim().ifBlank { "ما أجمل يوم جمعنا؟" }.take(200),
            "recoveryAnswerHash" to SecurityUtils.hashSecret(recoveryAnswer.lowercase(), salt),
            "role" to "user",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (cleanEmail.isNotEmpty()) payload["email"] = cleanEmail
        if (cleanPhone.isNotEmpty()) payload["phoneNumber"] = cleanPhone
        userDoc(uid).set(payload).await()
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> = runSafe(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        require(newPassword.trim().length >= 4) { "كلمة المرور الجديدة قصيرة جداً" }
        val existing = userDoc(uid).get().await()
        val salt = existing.getString("passwordSalt") ?: SecurityUtils.generateSalt(16)
        userDoc(uid).update(
            mapOf(
                "passwordHash" to SecurityUtils.hashSecret(newPassword, salt),
                "passwordSalt" to salt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- App Customization (Admin Panel Editable) ---
    fun observeCustomization(): Flow<AppCustomization> = flow {
        val uid = requireUserId()
        val path = "users/$uid/appSettings/main"
        emitAll(
            userDoc(uid).collection("appSettings").document("main").snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppCustomization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppCustomization(userId = uid)
                    } else {
                        AppCustomization(userId = uid)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCustomization(custom: AppCustomization): Result<Unit> =
        runSafe(OperationType.WRITE, "users/appSettings/main") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("appSettings").document("main")
            val exists = ref.get().await().exists()
            val allowedThemes = setOf("VELVET_ROSE", "MIDNIGHT_GOLD", "SOFT_BLUSH", "ROYAL_WINE")
            val allowedAnims = setOf("ALL", "HEARTS", "PETALS", "STARS")
            val theme = custom.themePreset.takeIf { it in allowedThemes } ?: "VELVET_ROSE"
            val anim = custom.animationMode.takeIf { it in allowedAnims } ?: "ALL"
            val base = mapOf(
                "appTitle" to custom.appTitle.trim().ifBlank { "MoFatForeverapp" }.take(60),
                "welcomeTitle" to custom.welcomeTitle.trim().ifBlank { "كل لحظة معك حكاية حب لاتنتهي" }.take(160),
                "welcomeSubtitle" to custom.welcomeSubtitle.trim().take(300),
                "loveBanner" to custom.loveBanner.trim().take(300),
                "themePreset" to theme,
                "animationMode" to anim,
                "sectionTitles" to custom.sectionTitles.mapValues { it.value.take(60) },
                "hiddenSections" to custom.hiddenSections.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(base).await()
            } else {
                ref.set(base + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    // --- 1. Photo Album ---
    fun observeAlbumPhotos(): Flow<List<AlbumPhoto>> = observeUserCollection("albumPhotos")

    suspend fun addAlbumPhoto(title: String, caption: String, uriString: String, sourceType: String): Result<Unit> =
        runSafe(OperationType.CREATE, "albumPhotos") {
            val uid = requireUserId()
            val validSource = sourceType.takeIf { it in setOf("PICKER", "CAMERA", "EDITOR", "BUNDLED") } ?: "PICKER"
            val doc = userDoc(uid).collection("albumPhotos").document()
            doc.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "صورة مميزة" }.take(150),
                    "caption" to caption.trim().take(600),
                    "uriString" to uriString.take(1000),
                    "sourceType" to validSource,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteAlbumPhoto(id: String): Result<Unit> = deleteUserDoc("albumPhotos", id)

    // --- 2. Notes ---
    fun observeNotes(): Flow<List<NoteItem>> = observeUserCollection("notes")

    suspend fun saveNote(id: String?, title: String, content: String, colorHex: String, pinned: Boolean): Result<Unit> =
        runSafe(if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, "notes") {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "ملاحظة بدون عنوان" }.take(150)
            val cleanContent = content.take(5000)
            if (id.isNullOrBlank()) {
                userDoc(uid).collection("notes").document().set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "colorHex" to colorHex.take(16),
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc(uid).collection("notes").document(id).update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "colorHex" to colorHex.take(16),
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun toggleNotePin(id: String, pinned: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "notes/$id") {
            val uid = requireUserId()
            userDoc(uid).collection("notes").document(id).update(
                mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteNote(id: String): Result<Unit> = deleteUserDoc("notes", id)

    // --- 3. Secret-Code Love Chat ---
    fun observeChatCodes(): Flow<List<ChatCodeEntry>> = observeUserCollection("chatCodes")

    suspend fun joinOrCreateChatRoom(secretCode: String, partnerName: String): Result<String> =
        runSafe(OperationType.WRITE, "chatRooms") {
            val uid = requireUserId()
            val trimmedCode = secretCode.trim()
            require(trimmedCode.length >= 2) { "أدخل رمزاً سرياً مكوناً من حرفين على الأقل" }
            val roomId = SecurityUtils.deriveRoomId(trimmedCode)
            val roomRef = db.collection("chatRooms").document(roomId)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                roomRef.set(
                    mapOf(
                        "roomId" to roomId,
                        "creatorId" to uid,
                        "title" to partnerName.trim().ifBlank { "دردشة خاصة" }.take(100),
                        "memberUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingMembers = (snap.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>() ?: emptyList()
                if (uid !in existingMembers && existingMembers.size < 50) {
                    roomRef.update(
                        mapOf(
                            "memberUids" to (existingMembers + uid).distinct(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            // Save code reference in user's private list
            val codeRef = userDoc(uid).collection("chatCodes").document(roomId)
            val codeSnap = codeRef.get().await()
            if (codeSnap.exists()) {
                codeRef.update(
                    mapOf(
                        "partnerName" to partnerName.trim().ifBlank { "شخص مميز" }.take(80),
                        "codeHint" to SecurityUtils.maskCodeHint(trimmedCode),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                codeRef.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomId,
                        "partnerName" to partnerName.trim().ifBlank { "شخص مميز" }.take(80),
                        "codeHint" to SecurityUtils.maskCodeHint(trimmedCode),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            roomId
        }

    fun observeChatMessages(roomId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        require(roomId.isNotBlank())
        val path = "chatRooms/$roomId/messages"
        emitAll(
            db.collection("chatRooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(roomId: String, senderName: String, text: String, moodEmoji: String): Result<Unit> =
        runSafe(OperationType.CREATE, "chatRooms/$roomId/messages") {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "الرسالة فارغة" }
            db.collection("chatRooms").document(roomId).collection("messages").document().set(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "أنا" }.take(80),
                    "text" to cleanText,
                    "moodEmoji" to moodEmoji.take(16),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteChatMessage(roomId: String, messageId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "chatRooms/$roomId/messages/$messageId") {
            requireUserId()
            db.collection("chatRooms").document(roomId).collection("messages").document(messageId).delete().await()
        }

    suspend fun deleteChatCode(codeId: String): Result<Unit> = deleteUserDoc("chatCodes", codeId)

    // --- 4. Memories ---
    fun observeMemories(): Flow<List<MemoryItem>> = observeUserCollection("memories")

    suspend fun addMemory(title: String, story: String, dateLabel: String, place: String, mood: String, photoUri: String?): Result<Unit> =
        runSafe(OperationType.CREATE, "memories") {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "ذكرى جميلة" }.take(150),
                "story" to story.trim().take(4000),
                "dateLabel" to dateLabel.trim().take(60),
                "place" to place.trim().take(150),
                "mood" to mood.trim().take(60),
                "photoUri" to photoUri?.takeIf { it.isNotBlank() }?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("memories").document().set(payload).await()
        }

    suspend fun deleteMemory(id: String): Result<Unit> = deleteUserDoc("memories", id)

    // --- 5. Important Moments ---
    fun observeMoments(): Flow<List<MomentItem>> = observeUserCollection("moments")

    suspend fun addMoment(title: String, subtitle: String, dateIso: String, category: String, pinned: Boolean): Result<Unit> =
        runSafe(OperationType.CREATE, "moments") {
            val uid = requireUserId()
            userDoc(uid).collection("moments").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "لحظة غالية" }.take(150),
                    "subtitle" to subtitle.trim().take(400),
                    "dateIso" to dateIso.trim().take(32),
                    "category" to category.trim().take(60),
                    "pinned" to pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteMoment(id: String): Result<Unit> = deleteUserDoc("moments", id)

    // --- 6. Calendar Events & Reminders ---
    fun observeEvents(): Flow<List<CalendarEventItem>> = observeUserCollection("events")

    suspend fun addEvent(title: String, details: String, dateIso: String, category: String, reminderEnabled: Boolean): Result<Unit> =
        runSafe(OperationType.CREATE, "events") {
            val uid = requireUserId()
            val validCat = category.takeIf { it in setOf("HOLIDAY", "EID", "ROMANTIC", "REMINDER") } ?: "REMINDER"
            userDoc(uid).collection("events").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "مناسبة" }.take(150),
                    "details" to details.trim().take(800),
                    "dateIso" to dateIso.trim().take(32),
                    "category" to validCat,
                    "reminderEnabled" to reminderEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteEvent(id: String): Result<Unit> = deleteUserDoc("events", id)

    // --- 7. Daily Tasks ---
    fun observeTasks(): Flow<List<DailyTaskItem>> = observeUserCollection("tasks")

    suspend fun addTask(title: String, priority: String, category: String, dueDateIso: String): Result<Unit> =
        runSafe(OperationType.CREATE, "tasks") {
            val uid = requireUserId()
            val validPriority = priority.takeIf { it in setOf("HIGH", "MEDIUM", "LOW") } ?: "MEDIUM"
            userDoc(uid).collection("tasks").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "مهمة يومية" }.take(200),
                    "priority" to validPriority,
                    "category" to category.trim().ifBlank { "يومي" }.take(60),
                    "completed" to false,
                    "dueDateIso" to dueDateIso.trim().take(32),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleTask(id: String, completed: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "tasks/$id") {
            val uid = requireUserId()
            userDoc(uid).collection("tasks").document(id).update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteTask(id: String): Result<Unit> = deleteUserDoc("tasks", id)

    // --- 8. Diary Entries ---
    fun observeDiary(): Flow<List<DiaryEntryItem>> = observeUserCollection("diary")

    suspend fun saveDiary(id: String?, title: String, body: String, dateIso: String, daySlot: String, mood: String): Result<Unit> =
        runSafe(if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, "diary") {
            val uid = requireUserId()
            val validSlot = daySlot.takeIf { it in setOf("TODAY", "YESTERDAY", "ARCHIVE") } ?: "TODAY"
            if (id.isNullOrBlank()) {
                userDoc(uid).collection("diary").document().set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().ifBlank { "يومياتي" }.take(150),
                        "body" to body.trim().take(6000),
                        "dateIso" to dateIso.trim().take(32),
                        "daySlot" to validSlot,
                        "mood" to mood.trim().take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc(uid).collection("diary").document(id).update(
                    mapOf(
                        "title" to title.trim().ifBlank { "يومياتي" }.take(150),
                        "body" to body.trim().take(6000),
                        "dateIso" to dateIso.trim().take(32),
                        "daySlot" to validSlot,
                        "mood" to mood.trim().take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteDiary(id: String): Result<Unit> = deleteUserDoc("diary", id)

    // --- 12. Quran Bookmarks ---
    fun observeQuranBookmarks(): Flow<List<QuranBookmark>> = observeUserCollection("quranBookmarks")

    suspend fun addQuranBookmark(surahNumber: Int, surahName: String, ayahNumber: Int, note: String): Result<Unit> =
        runSafe(OperationType.CREATE, "quranBookmarks") {
            val uid = requireUserId()
            userDoc(uid).collection("quranBookmarks").document().set(
                mapOf(
                    "userId" to uid,
                    "surahNumber" to surahNumber.coerceIn(1, 114),
                    "surahName" to surahName.trim().take(80),
                    "ayahNumber" to ayahNumber.coerceIn(1, 286),
                    "note" to note.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteQuranBookmark(id: String): Result<Unit> = deleteUserDoc("quranBookmarks", id)

    // --- 15. Notifications & Activity Alerts ---
    fun observeNotifications(): Flow<List<AppNotificationItem>> = observeUserCollection("notifications")

    suspend fun addNotification(
        title: String,
        message: String,
        category: String = "ACTIVITY",
        targetSectionId: String = "",
        isRead: Boolean = false
    ): Result<Unit> = runSafe(OperationType.CREATE, "notifications") {
        val uid = requireUserId()
        val validCat = category.takeIf { it in setOf("ACTIVITY", "MESSAGE", "REMINDER", "SYSTEM") } ?: "ACTIVITY"
        userDoc(uid).collection("notifications").document().set(
            mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "إشعار جديد" }.take(160),
                "message" to message.trim().take(600),
                "category" to validCat,
                "targetSectionId" to targetSectionId.trim().take(40),
                "isRead" to isRead,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markNotificationRead(id: String, read: Boolean = true): Result<Unit> =
        runSafe(OperationType.UPDATE, "notifications/$id") {
            val uid = requireUserId()
            require(id.isNotBlank())
            userDoc(uid).collection("notifications").document(id).update(
                mapOf("isRead" to read, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> =
        runSafe(OperationType.UPDATE, "notifications/batch_read") {
            val uid = requireUserId()
            if (unreadIds.isEmpty()) return@runSafe
            val batch = db.batch()
            unreadIds.take(400).forEach { id ->
                batch.update(
                    userDoc(uid).collection("notifications").document(id),
                    mapOf("isRead" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }

    suspend fun deleteNotification(id: String): Result<Unit> = deleteUserDoc("notifications", id)

    suspend fun clearAllNotifications(ids: List<String>): Result<Unit> =
        runSafe(OperationType.DELETE, "notifications/batch_delete") {
            val uid = requireUserId()
            if (ids.isEmpty()) return@runSafe
            val batch = db.batch()
            ids.take(400).forEach { id ->
                batch.delete(userDoc(uid).collection("notifications").document(id))
            }
            batch.commit().await()
        }

    // --- Helpers ---
    private suspend fun deleteUserDoc(collection: String, id: String): Result<Unit> =
        runSafe(OperationType.DELETE, "$collection/$id") {
            val uid = requireUserId()
            require(id.isNotBlank())
            userDoc(uid).collection(collection).document(id).delete().await()
        }

    private suspend fun <T> runSafe(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
