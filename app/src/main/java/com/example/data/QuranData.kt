package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class QuranSurahMeta(
    val number: Int,
    val name: String,
    val revelation: String,
    val ayahCount: Int
)

data class QuranAyah(
    val numberInSurah: Int,
    val text: String
)

object QuranData {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // Accurate offline bundled Surahs for immediate reading even without internet
    val bundledSurahs: Map<Int, List<QuranAyah>> = mapOf(
        1 to listOf(
            QuranAyah(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
            QuranAyah(2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"),
            QuranAyah(3, "الرَّحْمَٰنِ الرَّحِيمِ"),
            QuranAyah(4, "مَالِكِ يَوْمِ الدِّينِ"),
            QuranAyah(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"),
            QuranAyah(6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ"),
            QuranAyah(7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ")
        ),
        94 to listOf(
            QuranAyah(1, "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ"),
            QuranAyah(2, "وَوَضَعْنَا عَنكَ وِزْرَكَ"),
            QuranAyah(3, "الَّذِي أَنقَضَ ظَهْرَكَ"),
            QuranAyah(4, "وَرَفَعْنَا لَكَ ذِكْرَكَ"),
            QuranAyah(5, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا"),
            QuranAyah(6, "إِنَّ مَعَ الْعُسْرِ يُسْرًا"),
            QuranAyah(7, "فَإِذَا فَرَغْتَ فَانصَبْ"),
            QuranAyah(8, "وَإِلَىٰ رَبِّكَ فَارْغَب")
        ),
        97 to listOf(
            QuranAyah(1, "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ"),
            QuranAyah(2, "وَمَا أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ"),
            QuranAyah(3, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ"),
            QuranAyah(4, "تَنَزَّلُ الْمَلَائِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ"),
            QuranAyah(5, "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ")
        ),
        103 to listOf(
            QuranAyah(1, "وَالْعَصْرِ"),
            QuranAyah(2, "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ"),
            QuranAyah(3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ")
        ),
        108 to listOf(
            QuranAyah(1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ"),
            QuranAyah(2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ"),
            QuranAyah(3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ")
        ),
        112 to listOf(
            QuranAyah(1, "قُلْ هُوَ اللَّهُ أَحَدٌ"),
            QuranAyah(2, "اللَّهُ الصَّمَدُ"),
            QuranAyah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ"),
            QuranAyah(4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ")
        ),
        113 to listOf(
            QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ"),
            QuranAyah(2, "مِن شَرِّ مَا خَلَقَ"),
            QuranAyah(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ"),
            QuranAyah(4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ"),
            QuranAyah(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ")
        ),
        114 to listOf(
            QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ"),
            QuranAyah(2, "مَلِكِ النَّاسِ"),
            QuranAyah(3, "إِلَٰهِ النَّاسِ"),
            QuranAyah(4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ"),
            QuranAyah(5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ"),
            QuranAyah(6, "مِنَ الْجِنَّةِ وَالنَّاسِ")
        )
    )

    val ayatAlKursi =
        "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"

    // Full 114 Surah Index (all surah names + ayah counts + Makki/Madani)
    val allSurahs: List<QuranSurahMeta> = listOf(
        QuranSurahMeta(1, "الفاتحة", "مكية", 7),
        QuranSurahMeta(2, "البقرة", "مدنية", 286),
        QuranSurahMeta(3, "آل عمران", "مدنية", 200),
        QuranSurahMeta(4, "النساء", "مدنية", 176),
        QuranSurahMeta(5, "المائدة", "مدنية", 120),
        QuranSurahMeta(6, "الأنعام", "مكية", 165),
        QuranSurahMeta(7, "الأعراف", "مكية", 206),
        QuranSurahMeta(8, "الأنفال", "مدنية", 75),
        QuranSurahMeta(9, "التوبة", "مدنية", 129),
        QuranSurahMeta(10, "يونس", "مكية", 109),
        QuranSurahMeta(11, "هود", "مكية", 123),
        QuranSurahMeta(12, "يوسف", "مكية", 111),
        QuranSurahMeta(13, "الرعد", "مدنية", 43),
        QuranSurahMeta(14, "إبراهيم", "مكية", 52),
        QuranSurahMeta(15, "الحجر", "مكية", 99),
        QuranSurahMeta(16, "النحل", "مكية", 128),
        QuranSurahMeta(17, "الإسراء", "مكية", 111),
        QuranSurahMeta(18, "الكهف", "مكية", 110),
        QuranSurahMeta(19, "مريم", "مكية", 98),
        QuranSurahMeta(20, "طه", "مكية", 135),
        QuranSurahMeta(21, "الأنبياء", "مكية", 112),
        QuranSurahMeta(22, "الحج", "مدنية", 78),
        QuranSurahMeta(23, "المؤمنون", "مكية", 118),
        QuranSurahMeta(24, "النور", "مدنية", 64),
        QuranSurahMeta(25, "الفرقان", "مكية", 77),
        QuranSurahMeta(26, "الشعراء", "مكية", 227),
        QuranSurahMeta(27, "النمل", "مكية", 93),
        QuranSurahMeta(28, "القصص", "مكية", 88),
        QuranSurahMeta(29, "العنكبوت", "مكية", 69),
        QuranSurahMeta(30, "الروم", "مكية", 60),
        QuranSurahMeta(31, "لقمان", "مكية", 34),
        QuranSurahMeta(32, "السجدة", "مكية", 30),
        QuranSurahMeta(33, "الأحزاب", "مدنية", 73),
        QuranSurahMeta(34, "سبأ", "مكية", 54),
        QuranSurahMeta(35, "فاطر", "مكية", 45),
        QuranSurahMeta(36, "يس", "مكية", 83),
        QuranSurahMeta(37, "الصافات", "مكية", 182),
        QuranSurahMeta(38, "ص", "مكية", 88),
        QuranSurahMeta(39, "الزمر", "مكية", 75),
        QuranSurahMeta(40, "غافر", "مكية", 85),
        QuranSurahMeta(41, "فصلت", "مكية", 54),
        QuranSurahMeta(42, "الشورى", "مكية", 53),
        QuranSurahMeta(43, "الزخرف", "مكية", 89),
        QuranSurahMeta(44, "الدخان", "مكية", 59),
        QuranSurahMeta(45, "الجاثية", "مكية", 37),
        QuranSurahMeta(46, "الأحقاف", "مكية", 35),
        QuranSurahMeta(47, "محمد", "مدنية", 38),
        QuranSurahMeta(48, "الفتح", "مدنية", 29),
        QuranSurahMeta(49, "الحجرات", "مدنية", 18),
        QuranSurahMeta(50, "ق", "مكية", 45),
        QuranSurahMeta(51, "الذاريات", "مكية", 60),
        QuranSurahMeta(52, "الطور", "مكية", 49),
        QuranSurahMeta(53, "النجم", "مكية", 62),
        QuranSurahMeta(54, "القمر", "مكية", 55),
        QuranSurahMeta(55, "الرحمن", "مدنية", 78),
        QuranSurahMeta(56, "الواقعة", "مكية", 96),
        QuranSurahMeta(57, "الحديد", "مدنية", 29),
        QuranSurahMeta(58, "المجادلة", "مدنية", 22),
        QuranSurahMeta(59, "الحشر", "مدنية", 24),
        QuranSurahMeta(60, "الممتحنة", "مدنية", 13),
        QuranSurahMeta(61, "الصف", "مدنية", 14),
        QuranSurahMeta(62, "الجمعة", "مدنية", 11),
        QuranSurahMeta(63, "المنافقون", "مدنية", 11),
        QuranSurahMeta(64, "التغابن", "مدنية", 18),
        QuranSurahMeta(65, "الطلاق", "مدنية", 12),
        QuranSurahMeta(66, "التحريم", "مدنية", 12),
        QuranSurahMeta(67, "الملك", "مكية", 30),
        QuranSurahMeta(68, "القلم", "مكية", 52),
        QuranSurahMeta(69, "الحاقة", "مكية", 52),
        QuranSurahMeta(70, "المعارج", "مكية", 44),
        QuranSurahMeta(71, "نوح", "مكية", 28),
        QuranSurahMeta(72, "الجن", "مكية", 28),
        QuranSurahMeta(73, "المزمل", "مكية", 20),
        QuranSurahMeta(74, "المدثر", "مكية", 56),
        QuranSurahMeta(75, "القيامة", "مكية", 40),
        QuranSurahMeta(76, "الإنسان", "مدنية", 31),
        QuranSurahMeta(77, "المرسلات", "مكية", 50),
        QuranSurahMeta(78, "النبأ", "مكية", 40),
        QuranSurahMeta(79, "النازعات", "مكية", 46),
        QuranSurahMeta(80, "عبس", "مكية", 42),
        QuranSurahMeta(81, "التكوير", "مكية", 29),
        QuranSurahMeta(82, "الانفطار", "مكية", 19),
        QuranSurahMeta(83, "المطففين", "مكية", 36),
        QuranSurahMeta(84, "الانشقاق", "مكية", 25),
        QuranSurahMeta(85, "البروج", "مكية", 22),
        QuranSurahMeta(86, "الطارق", "مكية", 17),
        QuranSurahMeta(87, "الأعلى", "مكية", 19),
        QuranSurahMeta(88, "الغاشية", "مكية", 26),
        QuranSurahMeta(89, "الفجر", "مكية", 30),
        QuranSurahMeta(90, "البلد", "مكية", 20),
        QuranSurahMeta(91, "الشمس", "مكية", 15),
        QuranSurahMeta(92, "الليل", "مكية", 21),
        QuranSurahMeta(93, "الضحى", "مكية", 11),
        QuranSurahMeta(94, "الشرح", "مكية", 8),
        QuranSurahMeta(95, "التين", "مكية", 8),
        QuranSurahMeta(96, "العلق", "مكية", 19),
        QuranSurahMeta(97, "القدر", "مكية", 5),
        QuranSurahMeta(98, "البينة", "مدنية", 8),
        QuranSurahMeta(99, "الزلزلة", "مدنية", 8),
        QuranSurahMeta(100, "العاديات", "مكية", 11),
        QuranSurahMeta(101, "القارعة", "مكية", 11),
        QuranSurahMeta(102, "التكاثر", "مكية", 8),
        QuranSurahMeta(103, "العصر", "مكية", 3),
        QuranSurahMeta(104, "الهمزة", "مكية", 9),
        QuranSurahMeta(105, "الفيل", "مكية", 5),
        QuranSurahMeta(106, "قريش", "مكية", 4),
        QuranSurahMeta(107, "الماعون", "مكية", 7),
        QuranSurahMeta(108, "الكوثر", "مكية", 3),
        QuranSurahMeta(109, "الكافرون", "مكية", 6),
        QuranSurahMeta(110, "النصر", "مدنية", 3),
        QuranSurahMeta(111, "المسد", "مكية", 5),
        QuranSurahMeta(112, "الإخلاص", "مكية", 4),
        QuranSurahMeta(113, "الفلق", "مكية", 5),
        QuranSurahMeta(114, "الناس", "مكية", 6)
    )

    suspend fun fetchSurahAyahs(surahNumber: Int): Result<List<QuranAyah>> =
        withContext(Dispatchers.IO) {
            bundledSurahs[surahNumber]?.let { return@withContext Result.success(it) }
            try {
                val request = Request.Builder()
                    .url("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("تعذر الاتصال بخدمة المصحف (${response.code})"))
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val ayahsArray = json.getJSONObject("data").getJSONArray("ayahs")
                    val list = ArrayList<QuranAyah>(ayahsArray.length())
                    for (i in 0 until ayahsArray.length()) {
                        val obj = ayahsArray.getJSONObject(i)
                        list.add(
                            QuranAyah(
                                numberInSurah = obj.getInt("numberInSurah"),
                                text = obj.getString("text")
                            )
                        )
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
