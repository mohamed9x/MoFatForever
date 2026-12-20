package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette
import java.util.Calendar

private val WydadCrimson = Color(0xFFE63946)
private val SoftRose = Color(0xFFFFB4CE)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorProfileScreen(
    title: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = LocalRomanticPalette.current

    val currentAge = remember { computeAgeYears(1997, Calendar.SEPTEMBER, 11) }
    var showFullPhoto by remember { mutableStateOf(false) }
    val faceAlignment = remember { BiasAlignment(horizontalBias = 0.24f, verticalBias = -0.20f) }

    val shareText = remember {
        """
        تعرف على صاحب ومؤسس تطبيق MoFatForeverapp: محمد الشقوري
        وُلد في 11 شتنبر 1997 بمدينة الدار البيضاء (منطقة الهراويين)، حاصل على الإجازة في القانون من جامعة الحسن الثاني بالدار البيضاء، ويعمل بعمالة إقليم مديونة.
        شخصية شغوفة وصبورة تعشق الإتقان، يتحدى نفسه ليتطور في كل مرحلة، يكتب الشعر، ويعشق كرة القدم ونادي الوداد الرياضي المغربي.
        "لا أسابق غير نفسي كلّما صعب الطريق… بالصبر والإتقان أكتب قصتي."
        """.trimIndent()
    }

    fun shareProfile() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "عن صاحب تطبيق MoFatForeverapp - محمد الشقوري")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "مشاركة السيرة"))
        } catch (_: Exception) {
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "الروح الملهمة خلف MoFatForeverapp",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { shareProfile() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("creator_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "مشاركة النبذة",
                        tint = palette.goldAccent
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Royal Casablanca Twilight Hero Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = palette.glassSurface,
                border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.5f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_creator_banner_1797734929114),
                        contentDescription = "أفق الدار البيضاء عند الغسق",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(258.dp)
                    )
                    // Deep gradient scrim for crisp legibility
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(258.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x33140511),
                                        Color(0xAA1B0617),
                                        Color(0xF21B0617)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                            .align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(WydadCrimson.copy(alpha = 0.55f), palette.goldAccent.copy(alpha = 0.2f))
                                    )
                                )
                                .border(2.5.dp, palette.goldAccent, CircleShape)
                                .clickable { showFullPhoto = true }
                                .testTag("creator_hero_photo"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_creator_photo),
                                contentDescription = "صورة محمد الشقوري",
                                contentScale = ContentScale.Crop,
                                alignment = faceAlignment,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "محمد الشقوري",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFF3E0)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "مؤسس التطبيق",
                                tint = palette.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "صاحب ومؤسس تطبيق MoFatForeverapp",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryGlow,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroPill(Icons.Default.LocationCity, "الدار البيضاء • الهراويين", palette.goldAccent)
                            HeroPill(Icons.Default.Cake, "11 شتنبر 1997 ($currentAge سنة)", SoftRose)
                            HeroPill(Icons.Default.SportsSoccer, "الوداد الرياضي", WydadCrimson)
                        }
                    }
                }
            }

            // 2. Quick Identity Highlights Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatHighlight(
                    icon = Icons.Default.School,
                    label = "التكوين",
                    value = "الإجازة في القانون",
                    accent = palette.goldAccent,
                    modifier = Modifier.weight(1f)
                )
                StatHighlight(
                    icon = Icons.Default.Work,
                    label = "العمل",
                    value = "عمالة إقليم مديونة",
                    accent = Color(0xFF63D4A5),
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Eloquent Inspiring Biography Card
            GlassCard(
                borderColor = palette.goldAccent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "قصة إنسان يصنع أثره بإتقان",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp
                        ),
                        color = palette.goldAccent
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1A0716),
                        border = BorderStroke(1.5.dp, palette.goldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .width(104.dp)
                            .height(132.dp)
                            .clickable { showFullPhoto = true }
                            .testTag("creator_bio_photo")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_creator_photo),
                            contentDescription = "صورة محمد الشقوري بجانب النبذة التعريفية",
                            contentScale = ContentScale.Crop,
                            alignment = faceAlignment,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = "في قلب الدار البيضاء النابضة بالحياة، وتحديداً في ربوع منطقة الهراويين، أبصر محمد الشقوري النور يوم 11 شتنبر 1997؛ حاملاً معه منذ خطواته الأولى روحاً مثابرة، وقلباً يؤمن بأن القيمة الحقيقية للإنسان تُقاس بصدقه وصبره وإتقانه.",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 27.sp,
                            fontSize = 15.sp
                        ),
                        color = Color(0xFFFFF0F5),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = """
                        شقَّ طريقه العلمي بشغفٍ وجدية حتى تُوّج بشهادة الإجازة في القانون من جامعة الحسن الثاني بالدار البيضاء، وهو ما عمّق فيه روح المسؤولية، وحسّ العدالة، والانضباط في التفكير والعمل. واليوم، يواصل عطاءه المهني في عمالة إقليم مديونة بنفس الشغف والوفاء، جاعلاً من الجودة والإتقان عنواناً لكل خطوة يخطوها.

                        لا يخوض محمد تحدياته لإثبات شيءٍ لأحد، بل ليُنافس نفسه فقط؛ ففي كل تحدٍّ يراه فرصةً لينمو، ويتعلّم، ويصبح نسخةً أرقى وأقوى من الأمس. وبين جدية العمل وعُمق الحياة، يظلّ للروح نصيبها الجميل: فقلمه يعانق الشعر ليكتب الكلمة الصادقة التي تلمس القلوب، وقلبه ينبض شغفاً بكرة القدم ووفاءً لفريقه الغالي نادي الوداد الرياضي المغربي، رمز العزيمة والطموح الأحمر والأبيض.

                        ومع استقراره زوجاً محباً ومخلصاً، يبقى حلمه مفتوحاً على آفاقٍ أرحب؛ يطمح دائماً إلى الأفضل والأحسن، ويؤمن بأن الحب والعمل المتقن والأمل الصادق هي المفاتيح التي تصنع عالماً أجمل — ومن هنا وُلدت فكرة هذا التطبيق لتكون مساحة تجمع بين الذكرى الجميلة، والسكينة، والتطور، والإلهام.
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        lineHeight = 29.sp,
                        fontSize = 15.5.sp
                    ),
                    color = Color(0xFFFFF0F5),
                    textAlign = TextAlign.Start
                )
            }

            // 4. Signature Poetic Quote Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, WydadCrimson.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xCC3C0B1B),
                                    Color(0xCC24071E),
                                    Color(0xCC3A1220)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        tint = palette.goldAccent.copy(alpha = 0.25f),
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.TopStart)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "أبيات تُجسّد فلسفة المسيرة",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldAccent
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "لا أُسابقُ غيرَ نفسي كُلَّما\nصَعُبَ الطريقُ وَزادتِ الأعباءُ\n\nبالصَّبرِ والإتقانِ أكتبُ قصّتي\nوالحُلْمُ يكبرُ حينَ تَعلو السَّماءُ",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 34.sp
                            ),
                            color = Color(0xFFFFF7E8),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "— روحٌ تؤمن بأن القمّة تبدأ بخطوة متقنة",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftRose
                        )
                    }
                }
            }

            // 5. Journey Timeline
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = palette.primaryGlow)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "محطات بارزة في المسيرة",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp
                        ),
                        color = palette.goldAccent
                    )
                }
                Spacer(Modifier.height(14.dp))
                TimelineRow(
                    icon = Icons.Default.Cake,
                    accent = SoftRose,
                    title = "11 شتنبر 1997 • البداية والجذور",
                    desc = "وُلد في مدينة الدار البيضاء، منطقة الهراويين، حيث تأسّست قيم الطيبة والاعتماد على النفس والطموح.",
                    showConnector = true
                )
                TimelineRow(
                    icon = Icons.Default.Balance,
                    accent = palette.goldAccent,
                    title = "جامعة الحسن الثاني • الدار البيضاء",
                    desc = "نال شهادة الإجازة في القانون، جامعاً بين الفكر التحليلي، وروح المسؤولية، وحب التعلّم المستمر.",
                    showConnector = true
                )
                TimelineRow(
                    icon = Icons.Default.Work,
                    accent = Color(0xFF63D4A5),
                    title = "عمالة إقليم مديونة • العطاء والإتقان",
                    desc = "يمارس مهامه بجدية والتزام عالٍ، واضعاً نصب عينيه شعار الإتقان والتطور مع كل يوم جديد.",
                    showConnector = false
                )
            }

            // 6. Core Character Values
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = palette.goldAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "قيم يصنع بها الفرق",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp
                        ),
                        color = palette.goldAccent
                    )
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val values = listOf(
                        "الشغف الصادق" to palette.primaryGlow,
                        "الصبر والاتزان" to Color(0xFF72EFDD),
                        "الجدية والانضباط" to palette.goldAccent,
                        "تحمّل المسؤولية" to Color(0xFF63D4A5),
                        "الإتقان في العمل" to Color(0xFFFFB703),
                        "تحدّي الذات للتطور" to WydadCrimson
                    )
                    values.forEach { (label, color) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = color.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 7. Passions & Life Cards (Adaptive 1 or 2 columns)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 560.dp
                val poetryCard: @Composable (Modifier) -> Unit = { mod ->
                    PassionCard(
                        icon = Icons.Default.Create,
                        accent = SoftRose,
                        title = "ريشة الشعر والكلمة",
                        body = "يجد في كتابة الشعر مساحةً صادقة للتعبير عن أعمق المشاعر، وتحويل اللحظات اليومية إلى أبيات خالدة تُلهم الروح.",
                        modifier = mod
                    )
                }
                val wydadCard: @Composable (Modifier) -> Unit = { mod ->
                    PassionCard(
                        icon = Icons.Default.SportsSoccer,
                        accent = WydadCrimson,
                        title = "نادي الوداد الرياضي",
                        body = "شغوف بعالم كرة القدم، ومشجّع مخلص للوداد الرياضي المغربي — عشقُ الألقاب، الروح القتالية، والأحمر والأبيض.",
                        modifier = mod
                    )
                }
                val familyCard: @Composable (Modifier) -> Unit = { mod ->
                    PassionCard(
                        icon = Icons.Default.Favorite,
                        accent = palette.goldAccent,
                        title = "العائلة والطموح",
                        body = "متزوجٌ ويستمدّ من بيته الدفء والطمأنينة، ويواصل التطلّع نحو الأفضل والأحسن بثقةٍ وإيمانٍ بمستقبلٍ مشرق.",
                        modifier = mod
                    )
                }

                if (wide) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            poetryCard(Modifier.weight(1f))
                            wydadCard(Modifier.weight(1f))
                        }
                        familyCard(Modifier.fillMaxWidth())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        poetryCard(Modifier.fillMaxWidth())
                        wydadCard(Modifier.fillMaxWidth())
                        familyCard(Modifier.fillMaxWidth())
                    }
                }
            }

            // 8. Inspiring Message to Users + Share CTA
            GlassCard(
                borderColor = palette.primaryGlow.copy(alpha = 0.45f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "رسالة إلى كل مستخدم لهذا التطبيق ✨",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.goldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "«صنعتُ هذا العالم لك لتتذكر أنك قادر على تحقيق الأفضل دائماً؛ لا تنتظر تصفيق أحد، بل نافس نفسك بشغف وصبر وإتقان… فكل يومٍ تحافظ فيه على أملك وحُبك وعملك الجاد هو خطوة حقيقية نحو القمّة.»",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 25.sp),
                    color = Color(0xFFFFEAF2),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { shareProfile() },
                    colors = ButtonDefaults.buttonColors(containerColor = WydadCrimson),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("creator_share_cta_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مشاركة هذه القصة الملهمة")
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showFullPhoto) {
        Dialog(onDismissRequest = { showFullPhoto = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF140511),
                border = BorderStroke(1.5.dp, palette.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_creator_photo),
                        contentDescription = "صورة محمد الشقوري الكاملة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    IconButton(
                        onClick = { showFullPhoto = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB140511))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق الصورة",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPill(icon: ImageVector, label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatHighlight(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        borderColor = accent.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = LocalRomanticPalette.current.mutedText)
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun TimelineRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    desc: String,
    showConnector: Boolean
) {
    val palette = LocalRomanticPalette.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.2.dp, accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(44.dp)
                        .background(accent.copy(alpha = 0.35f))
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnector) 14.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = palette.mutedText
            )
        }
    }
}

@Composable
private fun PassionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalRomanticPalette.current
    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        borderColor = accent.copy(alpha = 0.42f),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
            color = palette.mutedText
        )
    }
}

private fun computeAgeYears(year: Int, monthCalendarConstant: Int, day: Int): Int {
    val now = Calendar.getInstance()
    var age = now.get(Calendar.YEAR) - year
    val currentMonth = now.get(Calendar.MONTH)
    val currentDay = now.get(Calendar.DAY_OF_MONTH)
    if (currentMonth < monthCalendarConstant || (currentMonth == monthCalendarConstant && currentDay < day)) {
        age--
    }
    return age.coerceAtLeast(1)
}
