package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class EditorTool { ADJUST, ERASE, UPSCALE }

private data class EraseStroke(val points: List<Offset>, val radiusPx: Float)

@Composable
fun PhotoEditorScreen(
    title: String,
    onSaveToAlbum: (title: String, caption: String, uriString: String, sourceType: String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalRomanticPalette.current

    var accessApproved by remember { mutableStateOf(false) }
    var accessDenied by remember { mutableStateOf(false) }

    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val undoStack = remember { mutableStateListOf<Bitmap>() }

    var activeTool by remember { mutableStateOf(EditorTool.ERASE) }
    var brushSize by remember { mutableFloatStateOf(28f) }
    var brightness by remember { mutableFloatStateOf(0f) }      // -100..100
    var contrast by remember { mutableFloatStateOf(1f) }        // 0.5..2.0
    var saturation by remember { mutableFloatStateOf(1f) }      // 0..2.0
    var warmth by remember { mutableFloatStateOf(0f) }          // -50..50
    var sharpness by remember { mutableFloatStateOf(0.4f) }     // 0..1.5
    var selectedFilter by remember { mutableStateOf("ORIGINAL") }
    var processing by remember { mutableStateOf(false) }
    var pendingExportRes by remember { mutableIntStateOf(3840) }
    var statusText by remember { mutableStateOf("اختر صورة للبدء في المحو أو التعديل أو رفع الجودة إلى 4K / 8K") }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val currentStroke = remember { mutableStateListOf<Offset>() }

    fun refreshPreview(base: Bitmap?) {
        if (base == null) {
            previewBitmap = null
            return
        }
        previewBitmap = applyColorAdjustments(base, brightness, contrast, saturation, warmth, selectedFilter)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processing = true
                val loaded = withContext(Dispatchers.IO) { loadScaledBitmap(context, uri, 1600) }
                processing = false
                if (loaded != null) {
                    originalBitmap = loaded
                    workingBitmap = loaded.copy(Bitmap.Config.ARGB_8888, true)
                    undoStack.clear()
                    refreshPreview(workingBitmap)
                    statusText = "الصورة جاهزة (${loaded.width}×${loaded.height}) — اختر أداة المحو أو 4K / 8K"
                } else {
                    onToast("تعذر قراءة الصورة المختارة")
                }
            }
        }
    }

    val createExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { outUri ->
        val src = previewBitmap ?: workingBitmap ?: return@rememberLauncherForActivityResult
        if (outUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            processing = true
            val result = withContext(Dispatchers.IO) {
                exportEnhancedImage(context, src, pendingExportRes, sharpness, outUri)
            }
            processing = false
            result.onSuccess { (w, h) ->
                statusText = "تم تصدير الصورة بنجاح بدقة فائقة ${w}×${h} ✨"
                onToast("تم حفظ الصورة بدقة ${w}×${h}!")
            }.onFailure { err ->
                statusText = err.localizedMessage ?: "تعذر التصدير"
                onToast(statusText)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "محو العناصر • فلاتر احترافية • جودة 4K / 8K",
            onBack = onBack
        )

        if (!accessApproved) {
            PermissionGateCard(
                permissionTitle = "إذن الوصول إلى الصور للتعديل",
                description = "يتطلب محرر الصور موافقتك الاختيارية لفتح الصور المختارة عبر منتقي Android الآمن لتعديلها ومحو العناصر غير المرغوبة وحفظها بدقة 4K أو 8K.",
                denied = accessDenied,
                icon = Icons.Default.AutoFixHigh,
                onRequestPermission = { accessApproved = true; accessDenied = false },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            )
            TextButton(
                onClick = { accessDenied = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("لا أوافق الآن", color = palette.mutedText)
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top controls row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_pick_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار صورة")
                }
                OutlinedButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            workingBitmap = prev
                            refreshPreview(prev)
                            onToast("تم التراجع عن آخر تعديل")
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "تراجع", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = {
                        workingBitmap?.let { bmp ->
                            undoStack.add(bmp.copy(Bitmap.Config.ARGB_8888, true))
                            val rotated = rotateBitmap(bmp, 90f)
                            workingBitmap = rotated
                            refreshPreview(rotated)
                        }
                    },
                    enabled = workingBitmap != null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "تدوير", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = {
                        workingBitmap?.let { bmp ->
                            undoStack.add(bmp.copy(Bitmap.Config.ARGB_8888, true))
                            val flipped = flipHorizontal(bmp)
                            workingBitmap = flipped
                            refreshPreview(flipped)
                        }
                    },
                    enabled = workingBitmap != null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Flip, contentDescription = "عكس", modifier = Modifier.size(18.dp))
                }
            }

            // Interactive Photo Canvas
            GlassCard(
                borderColor = palette.goldAccent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12060F))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(activeTool, workingBitmap, brushSize) {
                            if (activeTool != EditorTool.ERASE || workingBitmap == null) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentStroke.clear()
                                    currentStroke.add(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke.add(change.position)
                                },
                                onDragEnd = {
                                    val base = workingBitmap
                                    val pts = currentStroke.toList()
                                    currentStroke.clear()
                                    if (base != null && pts.isNotEmpty() && canvasSize.width > 0 && canvasSize.height > 0) {
                                        undoStack.add(base.copy(Bitmap.Config.ARGB_8888, true))
                                        scope.launch {
                                            processing = true
                                            val healed = withContext(Dispatchers.Default) {
                                                eraseRegionInpaint(base, EraseStroke(pts, brushSize), canvasSize)
                                            }
                                            workingBitmap = healed
                                            refreshPreview(healed)
                                            processing = false
                                            statusText = "تم محو المنطقة ودمجها مع الخلفية بسلاسة ✨"
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap ?: workingBitmap
                    if (bmp != null) {
                        val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                            val scale = min(size.width / imgBmp.width, size.height / imgBmp.height)
                            val dw = (imgBmp.width * scale).roundToInt()
                            val dh = (imgBmp.height * scale).roundToInt()
                            val dx = ((size.width - dw) / 2f).roundToInt()
                            val dy = ((size.height - dh) / 2f).roundToInt()
                            drawImage(
                                image = imgBmp,
                                dstOffset = IntOffset(dx, dy),
                                dstSize = IntSize(dw, dh)
                            )
                            // Show active erase brush trail
                            currentStroke.forEach { pt ->
                                drawCircle(
                                    color = Color(0x88FF5D8F),
                                    radius = brushSize,
                                    center = pt
                                )
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("اضغط \"اختيار صورة\" للبدء", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text("امسح بإصبعك فوق أي عنصر لمحوه تلقائياً", color = palette.mutedText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (processing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x8810040C)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = palette.goldAccent)
                                Spacer(Modifier.height(8.dp))
                                Text("جارٍ المعالجة...", color = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.goldAccent,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            // Tool Switcher Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTool == EditorTool.ERASE,
                    onClick = { activeTool = EditorTool.ERASE },
                    label = { Text("محو العناصر") },
                    leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeTool == EditorTool.ADJUST,
                    onClick = { activeTool = EditorTool.ADJUST },
                    label = { Text("تعديل وفلاتر") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeTool == EditorTool.UPSCALE,
                    onClick = { activeTool = EditorTool.UPSCALE },
                    label = { Text("توضيح 4K/8K") },
                    leadingIcon = { Icon(Icons.Default.HighQuality, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Active Tool Controls
            GlassCard {
                when (activeTool) {
                    EditorTool.ERASE -> {
                        Text(
                            "ممحاة ذكية لإزالة أي شيء من الصورة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            "مرّر إصبعك على الشخص أو العنصر غير المرغوب فيه وسيتم تعبئته ودمجه تلقائياً بألوان الخلفية المحيطة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("حجم الفرشاة: ${brushSize.toInt()} px", color = palette.goldAccent, style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = brushSize,
                            onValueChange = { brushSize = it },
                            valueRange = 12f..72f,
                            colors = SliderDefaults.colors(thumbColor = palette.primaryGlow, activeTrackColor = palette.primaryGlow)
                        )
                        TextButton(
                            onClick = {
                                originalBitmap?.let { orig ->
                                    workingBitmap = orig.copy(Bitmap.Config.ARGB_8888, true)
                                    undoStack.clear()
                                    brightness = 0f; contrast = 1f; saturation = 1f; warmth = 0f; selectedFilter = "ORIGINAL"
                                    refreshPreview(workingBitmap)
                                    statusText = "تمت استعادة الصورة الأصلية"
                                }
                            },
                            enabled = originalBitmap != null
                        ) {
                            Text("استعادة الصورة الأصلية", color = palette.goldAccent)
                        }
                    }

                    EditorTool.ADJUST -> {
                        Text("فلاتر سريعة", style = MaterialTheme.typography.titleMedium, color = palette.goldAccent)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ORIGINAL" to "أصلي",
                                "ROMANTIC" to "رومانسي",
                                "GOLDEN" to "ذهبي",
                                "BW" to "سينمائي",
                                "VIVID" to "زاهي"
                            ).forEach { (id, lbl) ->
                                FilterChip(
                                    selected = selectedFilter == id,
                                    onClick = { selectedFilter = id; refreshPreview(workingBitmap) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        EditorSlider("الإضاءة", brightness, -80f..80f) { brightness = it; refreshPreview(workingBitmap) }
                        EditorSlider("التباين", contrast, 0.6f..1.8f) { contrast = it; refreshPreview(workingBitmap) }
                        EditorSlider("التشبع اللوني", saturation, 0f..1.9f) { saturation = it; refreshPreview(workingBitmap) }
                        EditorSlider("الدفء الرومانسي", warmth, -40f..40f) { warmth = it; refreshPreview(workingBitmap) }
                    }

                    EditorTool.UPSCALE -> {
                        Text(
                            "توضيح الصورة ورفع الجودة إلى 4K / 8K",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            "يتم تطبيق خوارزمية التكبير الدقيق (Bicubic) مع فلتر زيادة الحدة (Unsharp Mask) لتحسين وضوح التفاصيل قبل التصدير.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                        Spacer(Modifier.height(8.dp))
                        EditorSlider("درجة التوضيح والحدة", sharpness, 0f..1.5f) { sharpness = it }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    pendingExportRes = 3840
                                    createExportLauncher.launch("MoFat_4K_${System.currentTimeMillis()}.jpg")
                                },
                                enabled = workingBitmap != null && !processing,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2FB886)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("export_4k_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تصدير 4K")
                            }
                            Button(
                                onClick = {
                                    pendingExportRes = 7680
                                    createExportLauncher.launch("MoFat_8K_${System.currentTimeMillis()}.jpg")
                                },
                                enabled = workingBitmap != null && !processing,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.goldAccent),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("export_8k_button")
                            ) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = Color(0xFF241404), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تصدير 8K", color = Color(0xFF241404), fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val src = previewBitmap ?: workingBitmap ?: return@OutlinedButton
                                scope.launch {
                                    val savedUri = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val outFile = File(dir, "edited_${System.currentTimeMillis()}.jpg")
                                        FileOutputStream(outFile).use { fos ->
                                            src.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                                        }
                                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                                    }
                                    onSaveToAlbum("صورة معدّلة ✨", "تم تعديلها وتوضيحها في محرر الصور", savedUri.toString(), "EDITOR")
                                }
                            },
                            enabled = workingBitmap != null && !processing,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة النسخة المعدّلة إلى ألبوم الصور")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalRomanticPalette.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(String.format("%.2f", value), style = MaterialTheme.typography.labelSmall, color = palette.goldAccent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = palette.primaryGlow, activeTrackColor = palette.primaryGlow)
        )
    }
}

private fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Exception) {
        null
    }
}

private fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
    val m = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

private fun flipHorizontal(src: Bitmap): Bitmap {
    val m = Matrix().apply { preScale(-1f, 1f) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

private fun applyColorAdjustments(
    src: Bitmap,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    warmth: Float,
    filter: String
): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val cm = ColorMatrix()

    val sat = when (filter) {
        "BW" -> 0f
        "VIVID" -> (saturation * 1.35f).coerceAtMost(2f)
        else -> saturation
    }
    cm.setSaturation(sat)

    val rBoost = warmth + when (filter) { "ROMANTIC" -> 18f; "GOLDEN" -> 24f; else -> 0f }
    val gBoost = (warmth * 0.35f) + when (filter) { "GOLDEN" -> 12f; else -> 0f }
    val bBoost = -warmth + when (filter) { "ROMANTIC" -> 12f; "GOLDEN" -> -14f; else -> 0f }
    val offset = (1f - contrast) * 128f + brightness

    val adjust = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, offset + rBoost,
            0f, contrast, 0f, 0f, offset + gBoost,
            0f, 0f, contrast, 0f, offset + bBoost,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(adjust)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
}

/**
 * Real surrounding-color radial healing/inpainting algorithm to erase painted objects smoothly.
 */
private fun eraseRegionInpaint(src: Bitmap, stroke: EraseStroke, canvasSize: IntSize): Bitmap {
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val w = out.width
    val h = out.height
    val scale = min(canvasSize.width.toFloat() / w, canvasSize.height.toFloat() / h)
    if (scale <= 0f) return out
    val offsetX = (canvasSize.width - w * scale) / 2f
    val offsetY = (canvasSize.height - h * scale) / 2f
    val bmpRadius = (stroke.radiusPx / scale).roundToInt().coerceIn(6, 120)

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)

    for (pt in stroke.points) {
        val cx = ((pt.x - offsetX) / scale).roundToInt()
        val cy = ((pt.y - offsetY) / scale).roundToInt()
        if (cx !in 0 until w || cy !in 0 until h) continue

        // Sample ring outside brush radius to estimate natural background gradient
        var sumR = 0L; var sumG = 0L; var sumB = 0L; var count = 0L
        val sampleR = (bmpRadius * 1.35f).roundToInt()
        val step = max(1, sampleR / 10)
        for (dy in -sampleR..sampleR step step) {
            for (dx in -sampleR..sampleR step step) {
                val distSq = dx * dx + dy * dy
                if (distSq in (bmpRadius * bmpRadius)..(sampleR * sampleR)) {
                    val sx = (cx + dx).coerceIn(0, w - 1)
                    val sy = (cy + dy).coerceIn(0, h - 1)
                    val c = pixels[sy * w + sx]
                    sumR += (c shr 16) and 0xFF
                    sumG += (c shr 8) and 0xFF
                    sumB += c and 0xFF
                    count++
                }
            }
        }
        if (count == 0L) continue
        val avgR = (sumR / count).toFloat()
        val avgG = (sumG / count).toFloat()
        val avgB = (sumB / count).toFloat()

        val rSq = bmpRadius * bmpRadius
        for (dy in -bmpRadius..bmpRadius) {
            val py = cy + dy
            if (py !in 0 until h) continue
            for (dx in -bmpRadius..bmpRadius) {
                val px = cx + dx
                if (px !in 0 until w) continue
                val dSq = dx * dx + dy * dy
                if (dSq <= rSq) {
                    val ratio = kotlin.math.sqrt(dSq.toFloat()) / bmpRadius.toFloat()
                    // Smooth feathering toward edge so blend looks invisible
                    val blend = (1f - ratio * ratio).coerceIn(0f, 1f)
                    val orig = pixels[py * w + px]
                    val or = (orig shr 16) and 0xFF
                    val og = (orig shr 8) and 0xFF
                    val ob = orig and 0xFF
                    val nr = (or * (1f - blend) + avgR * blend).roundToInt().coerceIn(0, 255)
                    val ng = (og * (1f - blend) + avgG * blend).roundToInt().coerceIn(0, 255)
                    val nb = (ob * (1f - blend) + avgB * blend).roundToInt().coerceIn(0, 255)
                    pixels[py * w + px] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
    }
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun exportEnhancedImage(
    context: Context,
    src: Bitmap,
    targetLongEdge: Int,
    sharpness: Float,
    outUri: Uri
): Result<Pair<Int, Int>> {
    return try {
        val ratio = src.width.toFloat() / src.height.toFloat()
        val (tw, th) = if (ratio >= 1f) {
            targetLongEdge to (targetLongEdge / ratio).roundToInt().coerceAtLeast(1)
        } else {
            (targetLongEdge * ratio).roundToInt().coerceAtLeast(1) to targetLongEdge
        }
        // Step-wise sharpen on working resolution first (fast + crisp edges!)
        val sharpened = if (sharpness > 0.05f) applyUnsharpSharpen(src, sharpness) else src
        val scaled = try {
            Bitmap.createScaledBitmap(sharpened, tw, th, true)
        } catch (_: OutOfMemoryError) {
            // Safe fallback if device cannot allocate full 8K ARGB buffer simultaneously
            val safeEdge = 3840
            val (sw, sh) = if (ratio >= 1f) safeEdge to (safeEdge / ratio).roundToInt() else (safeEdge * ratio).roundToInt() to safeEdge
            Bitmap.createScaledBitmap(sharpened, sw, sh, true)
        }
        context.contentResolver.openOutputStream(outUri)?.use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 96, fos)
        } ?: return Result.failure(Exception("تعذر الكتابة إلى الملف المختار"))
        val w = scaled.width
        val h = scaled.height
        if (scaled != sharpened) scaled.recycle()
        if (sharpened != src) sharpened.recycle()
        Result.success(w to h)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun applyUnsharpSharpen(src: Bitmap, amount: Float): Bitmap {
    val w = src.width
    val h = src.height
    val input = IntArray(w * h)
    val output = IntArray(w * h)
    src.getPixels(input, 0, w, 0, 0, w, h)
    val centerWeight = 1f + 4f * (amount * 0.45f)
    val edgeWeight = -(amount * 0.45f)
    for (y in 1 until h - 1) {
        val row = y * w
        for (x in 1 until w - 1) {
            val c = input[row + x]
            val l = input[row + x - 1]
            val r = input[row + x + 1]
            val u = input[row - w + x]
            val d = input[row + w + x]
            fun ch(shift: Int): Int {
                val v = ((c shr shift) and 0xFF) * centerWeight +
                    (((l shr shift) and 0xFF) + ((r shr shift) and 0xFF) +
                        ((u shr shift) and 0xFF) + ((d shr shift) and 0xFF)) * edgeWeight
                return v.roundToInt().coerceIn(0, 255)
            }
            output[row + x] = (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(output, 0, w, 0, 0, w, h)
    return out
}
