package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlbumPhoto
import com.example.data.AppCustomization
import com.example.data.AppNotificationItem
import com.example.data.CalendarEventItem
import com.example.data.ChatCodeEntry
import com.example.data.ChatMessage
import com.example.data.NotificationHelper
import com.example.data.DailyTaskItem
import com.example.data.DiaryEntryItem
import com.example.data.MemoryItem
import com.example.data.MoFatRepository
import com.example.data.MomentItem
import com.example.data.NoteItem
import com.example.data.QuranBookmark
import com.example.data.SecurityUtils
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class MoFatViewModel(
    private val repository: MoFatRepository,
    val currentUserId: String,
    private val appContext: Context? = null
) : ViewModel() {

    constructor(context: Context, userId: String) : this(
        repository = MoFatRepository(context),
        currentUserId = userId,
        appContext = context.applicationContext
    )

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _isWorldOpened = MutableStateFlow(false)
    val isWorldOpened: StateFlow<Boolean> = _isWorldOpened.asStateFlow()

    private val _activeChatRoomId = MutableStateFlow<String?>(null)
    val activeChatRoomId: StateFlow<String?> = _activeChatRoomId.asStateFlow()

    private val _activeChatTitle = MutableStateFlow("رسائل الحب")
    val activeChatTitle: StateFlow<String> = _activeChatTitle.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile()
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val customization: StateFlow<AppCustomization> = repository.observeCustomization()
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(AppCustomization(userId = currentUserId))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            AppCustomization(userId = currentUserId)
        )

    val albumPhotos: StateFlow<UiState<List<AlbumPhoto>>> =
        repository.observeAlbumPhotos().asUiState("تعذر تحميل ألبوم الصور")

    val notes: StateFlow<UiState<List<NoteItem>>> =
        repository.observeNotes().asUiState("تعذر تحميل الملاحظات")

    val memories: StateFlow<UiState<List<MemoryItem>>> =
        repository.observeMemories().asUiState("تعذر تحميل الذكريات")

    val moments: StateFlow<UiState<List<MomentItem>>> =
        repository.observeMoments().asUiState("تعذر تحميل أهم اللحظات")

    val events: StateFlow<UiState<List<CalendarEventItem>>> =
        repository.observeEvents().asUiState("تعذر تحميل التقويم")

    val tasks: StateFlow<UiState<List<DailyTaskItem>>> =
        repository.observeTasks().asUiState("تعذر تحميل المهام")

    val diary: StateFlow<UiState<List<DiaryEntryItem>>> =
        repository.observeDiary().asUiState("تعذر تحميل اليوميات")

    val chatCodes: StateFlow<UiState<List<ChatCodeEntry>>> =
        repository.observeChatCodes().asUiState("تعذر تحميل رموز الدردشة")

    val quranBookmarks: StateFlow<UiState<List<QuranBookmark>>> =
        repository.observeQuranBookmarks().asUiState("تعذر تحميل علامات القرآن")

    val notifications: StateFlow<UiState<List<AppNotificationItem>>> =
        repository.observeNotifications()
            .map { list ->
                list.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
            .asUiState("تعذر تحميل الإشعارات")

    private val seenIncomingMessageIds = mutableSetOf<String>()
    private var initialChatBatchRoomId: String? = null

    val chatMessages: StateFlow<UiState<List<ChatMessage>>> = _activeChatRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeChatMessages(roomId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { msgs ->
                        // Alert on real newly arrived messages from other participants
                        if (initialChatBatchRoomId != roomId) {
                            initialChatBatchRoomId = roomId
                            msgs.forEach { seenIncomingMessageIds.add(it.id) }
                        } else {
                            msgs.filter { it.id.isNotBlank() && it.senderId != currentUserId && seenIncomingMessageIds.add(it.id) }
                                .forEach { incoming ->
                                    val alertTitle = "رسالة جديدة من ${incoming.senderName}"
                                    val alertBody = incoming.text.take(120)
                                    logActivity(alertTitle, alertBody, "MESSAGE", "love_chat", isRead = false, pushSystem = true)
                                }
                        }
                        UiState.Success(msgs)
                    }
                    .catch { e ->
                        val fsError = unwrapFirestore(e)
                        if (fsError == null && e is CancellationException) throw e
                        emit(UiState.Error((fsError ?: e).message ?: "تعذر تحميل رسائل الحب"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    // --- App Gate Login / Register / Reset ---
    fun loginWithAppCredentials(
        identifier: String,
        password: String,
        rememberLogin: Boolean = false,
        onError: (String) -> Unit
    ) {
        val rawId = identifier.trim()
        val p = password.trim()
        if (rawId.isBlank() || p.isBlank()) {
            onError("يرجى إدخال اسم المستخدم أو البريد أو رقم الهاتف وكلمة المرور")
            return
        }
        // Admin credential check (constant-time salted SHA-256 verification)
        if (SecurityUtils.verifyAdminCredentials(rawId, p)) {
            _isAdminUnlocked.value = true
            _isWorldOpened.value = true
            emitToast("أهلاً بك يا مالك عالم MoFatForeverapp ✨")
            return
        }
        viewModelScope.launch {
            val profile = repository.getUserProfileOnce().getOrNull()
            if (profile == null) {
                onError("لا يوجد حساب مسجل بعد، اختر \"إنشاء حساب\" أولاً أو استخدم بياناتك")
            } else {
                val inputPhone = normalizePhone(rawId)
                val profilePhone = normalizePhone(profile.phoneNumber)
                val identifierMatches =
                    profile.username.equals(rawId, ignoreCase = true) ||
                        (profile.email.isNotBlank() && profile.email.equals(rawId, ignoreCase = true)) ||
                        (inputPhone.length >= 6 && profilePhone.isNotBlank() &&
                            (profilePhone == inputPhone ||
                                profilePhone.endsWith(inputPhone) ||
                                inputPhone.endsWith(profilePhone)))

                if (identifierMatches &&
                    SecurityUtils.verifySecret(p, profile.passwordSalt, profile.passwordHash)
                ) {
                    appContext?.let {
                        com.example.data.LoginPreferences.save(it, rawId, p, rememberLogin)
                    }
                    _isWorldOpened.value = true
                    emitToast("مرحباً بعودتك إلى عالمنا المميز ❤️")
                } else {
                    onError("بيانات الدخول (الاسم/البريد/الهاتف أو كلمة المرور) غير صحيحة")
                }
            }
        }
    }

    fun registerAppAccount(
        username: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        rememberLogin: Boolean = false,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.createUserProfile(
                username = username,
                displayName = displayName,
                password = password,
                recoveryQuestion = recoveryQuestion,
                recoveryAnswer = recoveryAnswer,
                email = email,
                phoneNumber = phoneNumber
            )
            res.onSuccess {
                val savedId = username.trim().ifBlank { email.trim().ifBlank { phoneNumber.trim() } }
                appContext?.let {
                    com.example.data.LoginPreferences.save(it, savedId, password.trim(), rememberLogin)
                }
                _isWorldOpened.value = true
                emitToast("تم إنشاء حسابك بنجاح، أهلاً بك في عالمنا المميز 💕")
            }.onFailure {
                onError(it.localizedMessage ?: "تعذر إنشاء الحساب")
            }
        }
    }

    private fun normalizePhone(raw: String): String =
        raw.filter { it.isDigit() }

    fun recoverPassword(
        recoveryAnswer: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val profile = repository.getUserProfileOnce().getOrNull()
            if (profile == null) {
                onResult(false, "لا يوجد حساب مسجل لاستعادة كلمة المرور")
                return@launch
            }
            val matches = SecurityUtils.verifySecret(
                recoveryAnswer.trim().lowercase(),
                profile.passwordSalt,
                profile.recoveryAnswerHash
            )
            if (!matches) {
                onResult(false, "إجابة سؤال الأمان غير مطابقة")
                return@launch
            }
            repository.updatePassword(newPassword)
                .onSuccess { onResult(true, "تم تحديث كلمة المرور بنجاح ✨") }
                .onFailure { onResult(false, it.localizedMessage ?: "تعذر تحديث كلمة المرور") }
        }
    }

    fun enterWorldDirectly() {
        _isWorldOpened.value = true
    }

    fun unlockAdmin(username: String, password: String): Boolean {
        val ok = SecurityUtils.verifyAdminCredentials(username, password)
        if (ok) {
            _isAdminUnlocked.value = true
            emitToast("تم فتح لوحة التحكم الكاملة بنجاح 👑")
        }
        return ok
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    // --- Customization (Admin Panel) ---
    fun saveCustomization(custom: AppCustomization) = launchAction("تم حفظ تعديلات التطبيق بنجاح ✨") {
        repository.saveCustomization(custom).also { res ->
            if (res.isSuccess) logActivity("تحديث إعدادات التطبيق", "تم حفظ التخصيصات الجديدة من لوحة التحكم.", "SYSTEM", "admin")
        }
    }

    // --- Album ---
    fun addAlbumPhoto(title: String, caption: String, uriString: String, sourceType: String) =
        launchAction("تمت إضافة الصورة إلى الألبوم 📸") {
            repository.addAlbumPhoto(title, caption, uriString, sourceType).also { res ->
                if (res.isSuccess) logActivity("إضافة صورة جديدة", "أضفت صورة \"$title\" إلى ألبوم الصور.", "ACTIVITY", "album")
            }
        }

    fun deleteAlbumPhoto(id: String) = launchAction("تم حذف الصورة") {
        repository.deleteAlbumPhoto(id).also { res ->
            if (res.isSuccess) logActivity("حذف صورة", "تمت إزالة صورة من ألبوم الصور.", "ACTIVITY", "album")
        }
    }

    // --- Notes ---
    fun saveNote(id: String?, title: String, content: String, colorHex: String, pinned: Boolean) =
        launchAction(if (id == null) "تمت إضافة الملاحظة" else "تم تحديث الملاحظة") {
            repository.saveNote(id, title, content, colorHex, pinned).also { res ->
                if (res.isSuccess) {
                    val act = if (id == null) "ملاحظة جديدة" else "تحديث ملاحظة"
                    logActivity(act, title.ifBlank { "تم حفظ الملاحظة" }, "ACTIVITY", "notes")
                }
            }
        }

    fun toggleNotePin(id: String, pinned: Boolean) = launchAction(null) {
        repository.toggleNotePin(id, pinned)
    }

    fun deleteNote(id: String) = launchAction("تم حذف الملاحظة") {
        repository.deleteNote(id).also { res ->
            if (res.isSuccess) logActivity("حذف ملاحظة", "تم حذف إحدى الملاحظات.", "ACTIVITY", "notes")
        }
    }

    // --- Love Chat ---
    fun joinChatByCode(secretCode: String, partnerName: String) {
        viewModelScope.launch {
            repository.joinOrCreateChatRoom(secretCode, partnerName)
                .onSuccess { roomId ->
                    initialChatBatchRoomId = null
                    _activeChatRoomId.value = roomId
                    _activeChatTitle.value = partnerName.trim().ifBlank { "دردشة خاصة" }
                    logActivity("دخول غرفة دردشة", "انضممت إلى غرفة \"${_activeChatTitle.value}\" بالرمز السري.", "MESSAGE", "love_chat")
                    emitToast("تم فتح غرفة الدردشة بالرمز المشترك 💌")
                }
                .onFailure { emitToast(it.localizedMessage ?: "تعذر فتح غرفة الدردشة") }
        }
    }

    fun openSavedChatRoom(entry: ChatCodeEntry) {
        initialChatBatchRoomId = null
        _activeChatRoomId.value = entry.roomId
        _activeChatTitle.value = entry.partnerName
    }

    fun closeChatRoom() {
        _activeChatRoomId.value = null
        initialChatBatchRoomId = null
    }

    fun sendChatMessage(text: String, moodEmoji: String) {
        val roomId = _activeChatRoomId.value ?: return
        val sender = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: userProfile.value?.username?.takeIf { it.isNotBlank() }
            ?: "حبيب"
        viewModelScope.launch {
            repository.sendChatMessage(roomId, sender, text, moodEmoji)
                .onSuccess {
                    logActivity("رسالة مرسلة", "أرسلت رسالة في غرفة \"${_activeChatTitle.value}\": ${text.take(60)}", "MESSAGE", "love_chat")
                }
                .onFailure { emitToast(it.localizedMessage ?: "تعذر إرسال الرسالة") }
        }
    }

    fun deleteChatMessage(messageId: String) {
        val roomId = _activeChatRoomId.value ?: return
        launchAction("تم حذف الرسالة") {
            repository.deleteChatMessage(roomId, messageId)
        }
    }

    fun deleteSavedChatCode(codeId: String) = launchAction("تم حذف الرمز من القائمة") {
        repository.deleteChatCode(codeId)
    }

    // --- Memories ---
    fun addMemory(title: String, story: String, dateLabel: String, place: String, mood: String, photoUri: String?) =
        launchAction("تم حفظ الذكرى في قلب التطبيق 💫") {
            repository.addMemory(title, story, dateLabel, place, mood, photoUri).also { res ->
                if (res.isSuccess) logActivity("حفظ ذكرى جديدة", "أضفت ذكرى \"$title\" إلى الذكريات.", "ACTIVITY", "memories")
            }
        }

    fun deleteMemory(id: String) = launchAction("تم حذف الذكرى") {
        repository.deleteMemory(id)
    }

    // --- Important Moments ---
    fun addMoment(title: String, subtitle: String, dateIso: String, category: String, pinned: Boolean) =
        launchAction("تمت إضافة اللحظة المميزة ✨") {
            repository.addMoment(title, subtitle, dateIso, category, pinned).also { res ->
                if (res.isSuccess) logActivity("لحظة مميزة جديدة", "أضفت \"$title\" بتاريخ $dateIso.", "REMINDER", "moments")
            }
        }

    fun deleteMoment(id: String) = launchAction("تم حذف اللحظة") {
        repository.deleteMoment(id)
    }

    // --- Calendar Events ---
    fun addEvent(title: String, details: String, dateIso: String, category: String, reminderEnabled: Boolean) =
        launchAction("تمت إضافة المناسبة إلى التقويم 📅") {
            repository.addEvent(title, details, dateIso, category, reminderEnabled).also { res ->
                if (res.isSuccess) {
                    logActivity(
                        title = "تذكير مناسبة: $title",
                        message = "موعدها في $dateIso${if (reminderEnabled) " • التذكير مفعّل" else ""}",
                        category = "REMINDER",
                        targetSectionId = "calendar",
                        pushSystem = reminderEnabled
                    )
                }
            }
        }

    fun deleteEvent(id: String) = launchAction("تم حذف المناسبة") {
        repository.deleteEvent(id)
    }

    // --- Daily Tasks ---
    fun addTask(title: String, priority: String, category: String, dueDateIso: String) =
        launchAction("تمت إضافة المهمة اليومية") {
            repository.addTask(title, priority, category, dueDateIso).also { res ->
                if (res.isSuccess) logActivity("مهمة يومية جديدة", "أضفت مهمة: $title", "REMINDER", "tasks")
            }
        }

    fun toggleTask(id: String, completed: Boolean) = launchAction(null) {
        repository.toggleTask(id, completed).also { res ->
            if (res.isSuccess && completed) {
                logActivity("إنجاز مهمة ✅", "أتممت إحدى مهامك اليومية بنجاح!", "ACTIVITY", "tasks")
            }
        }
    }

    fun deleteTask(id: String) = launchAction("تم حذف المهمة") {
        repository.deleteTask(id)
    }

    // --- Diary ---
    fun saveDiary(id: String?, title: String, body: String, dateIso: String, daySlot: String, mood: String) =
        launchAction("تم حفظ يومياتك ✨") {
            repository.saveDiary(id, title, body, dateIso, daySlot, mood).also { res ->
                if (res.isSuccess) logActivity("تدوينة في يومياتي", "حفظت تدوينة \"$title\" ($dateIso).", "ACTIVITY", "diary")
            }
        }

    fun deleteDiary(id: String) = launchAction("تم حذف التدوينة") {
        repository.deleteDiary(id)
    }

    // --- Quran Bookmarks ---
    fun addQuranBookmark(surahNumber: Int, surahName: String, ayahNumber: Int, note: String) =
        launchAction("تم حفظ علامة التلاوة 📖") {
            repository.addQuranBookmark(surahNumber, surahName, ayahNumber, note).also { res ->
                if (res.isSuccess) logActivity("علامة قرآن كريم", "حفظت علامة عند سورة $surahName آية $ayahNumber.", "ACTIVITY", "quran")
            }
        }

    fun deleteQuranBookmark(id: String) = launchAction("تم حذف العلامة") {
        repository.deleteQuranBookmark(id)
    }

    // --- Notifications Actions ---
    fun addCustomReminder(title: String, message: String, pushSystem: Boolean) =
        launchAction("تمت إضافة التذكير في الإشعارات 🔔") {
            repository.addNotification(title, message, "REMINDER", "notifications", isRead = false).also { res ->
                if (res.isSuccess && pushSystem) {
                    appContext?.let { NotificationHelper.showLocalNotification(it, title, message) }
                }
            }
        }

    fun markNotificationRead(id: String) = launchAction(null) {
        repository.markNotificationRead(id, true)
    }

    fun markAllNotificationsRead(items: List<AppNotificationItem>) = launchAction("تم تحديد الكل كمقروء ✅") {
        repository.markAllNotificationsRead(items.filter { !it.isRead }.map { it.id })
    }

    fun deleteNotification(id: String) = launchAction("تم حذف الإشعار") {
        repository.deleteNotification(id)
    }

    fun clearAllNotifications(items: List<AppNotificationItem>) = launchAction("تم مسح سجل الإشعارات") {
        repository.clearAllNotifications(items.map { it.id })
    }

    fun logActivity(
        title: String,
        message: String,
        category: String = "ACTIVITY",
        targetSectionId: String = "",
        isRead: Boolean = false,
        pushSystem: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addNotification(title, message, category, targetSectionId, isRead)
            if (pushSystem) {
                appContext?.let { NotificationHelper.showLocalNotification(it, title, message) }
            }
        }
    }

    fun emitToast(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    private fun launchAction(successMsg: String?, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block()
                .onSuccess { if (successMsg != null) emitToast(successMsg) }
                .onFailure { emitToast(it.localizedMessage ?: "حدث خطأ غير متوقع") }
        }
    }

    private fun <T> Flow<List<T>>.asUiState(fallbackMsg: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestore(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: fallbackMsg))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapFirestore(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun isPureCancellation(error: Throwable): Boolean =
        unwrapFirestore(error) == null && error is CancellationException
}
