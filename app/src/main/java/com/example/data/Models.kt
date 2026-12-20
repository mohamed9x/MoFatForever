package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class AppSection(
    val id: String,
    val defaultTitle: String,
    val subtitle: String,
    val accentHex: Long,
    val requiresPermissionHint: String? = null
) {
    ALBUM("album", "ألبوم الصور", "لقطاتنا وذكرياتنا المصورة", 0xFFF46B96, "الكاميرا / الصور"),
    NOTES("notes", "الملاحظات", "خواطرنا وكلماتنا السريعة", 0xFFE9C46A),
    LOVE_CHAT("love_chat", "رسائل الحب", "دردشة سرية بالرمز المشترك", 0xFFFF5D8F),
    MEMORIES("memories", "الذكريات", "حكايات لا تُنسى معاً", 0xFFC77DFF),
    MOMENTS("moments", "أهم اللحظات", "عداد الأيام والمناسبات الغالية", 0xFFFF9F68),
    CALENDAR("calendar", "التقويم والمناسبات", "الأعياد والعطل والتذكيرات", 0xFF64B5F6, "الإشعارات"),
    TASKS("tasks", "المهام اليومية", "تنظيم يومنا بحب وإنجاز", 0xFF63D4A5),
    DIARY("diary", "يومياتي", "ما مررت به خلال اليومين", 0xFFFFB4CE),
    PHOTO_EDITOR("photo_editor", "تعديل الصور 4K/8K", "محو العناصر وتوضيح فائق الدقة", 0xFF72EFDD, "الكاميرا / الصور"),
    FILE_STUDIO("file_studio", "ستوديو الملفات", "تعديل وتحويل وإصلاح PDF وWord وExcel", 0xFFF4A261, "الملفات"),
    QIBLA("qibla", "بوصلة القبلة", "اتجاه قبلة المسجد بدقة عالية", 0xFF2FB886, "GPS"),
    NEAREST_MOSQUE("nearest_mosque", "أقرب مسجد", "ابحث عن المساجد القريبة والاتجاهات", 0xFF38B000, "GPS"),
    QURAN("quran", "القرآن الكريم", "تلاوة وقراءة هادئة بعلامات الحفظ", 0xFFD4AF37),
    MUSIC("music", "الموسيقى", "موسيقى هادئة، مشهورة وملفات الهاتف", 0xFFE07BE0, "الملفات الصوتية"),
    AI_CHAT("ai_chat", "الذكاء الاصطناعي", "دردشة مجانية مع +120 مساعد ذكي", 0xFF00E5FF, "مجاني"),
    NOTIFICATIONS("notifications", "الإشعارات", "سجل خطواتك والرسائل والتذكيرات", 0xFFFFB703, "إشعارات"),
    CREATOR("creator", "عن صاحب التطبيق", "قصة ملهمة • محمد الشقوري", 0xFFE63946, "السيرة"),
    ADMIN("admin", "لوحة التحكم", "تعديل كامل للتطبيق (للمالك فقط)", 0xFFFFD166)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val recoveryQuestion: String = "",
    val recoveryAnswerHash: String = "",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val colorHex: String = "#35162C",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlbumPhoto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val uriString: String = "",
    val sourceType: String = "PICKER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val story: String = "",
    val dateLabel: String = "",
    val place: String = "",
    val mood: String = "سعيد",
    val photoUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MomentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val dateIso: String = "2026-10-29",
    val category: String = "ذكرى حب",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEventItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val details: String = "",
    val dateIso: String = "2026-12-20",
    val category: String = "REMINDER",
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val priority: String = "MEDIUM",
    val category: String = "يومي",
    val completed: Boolean = false,
    val dueDateIso: String = "2026-12-20",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiaryEntryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val dateIso: String = "2026-12-20",
    val daySlot: String = "TODAY",
    val mood: String = "هادئ ومحب",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatCodeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val partnerName: String = "",
    val codeHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val creatorId: String = "",
    val title: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val moodEmoji: String = "❤️",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuranBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val surahName: String = "الفاتحة",
    val ayahNumber: Long = 1L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ACTIVITY", // ACTIVITY, MESSAGE, REMINDER, SYSTEM
    val targetSectionId: String = "",
    @get:PropertyName("isRead") @set:PropertyName("isRead") var isRead: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppCustomization(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appTitle: String = "MoFatForeverapp",
    val welcomeTitle: String = "كل لحظة معك حكاية حب لاتنتهي",
    val welcomeSubtitle: String = "عالمنا المميز للذكريات والحب والسكينة",
    val loveBanner: String = "كل لحظة بقربك تزيد حياتي جمالاً ونوراً",
    val themePreset: String = "VELVET_ROSE",
    val animationMode: String = "ALL",
    val sectionTitles: Map<String, String> = emptyMap(),
    val hiddenSections: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun titleFor(section: AppSection): String =
        sectionTitles[section.id]?.takeIf { it.isNotBlank() } ?: section.defaultTitle
}
