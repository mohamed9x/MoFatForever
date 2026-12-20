package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Xml
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

private enum class FileTab { PDF, WORD_TEXT, EXCEL_CSV, INSPECT_CONVERT }

@Composable
fun FileStudioScreen(
    title: String,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalRomanticPalette.current

    var filesApproved by remember { mutableStateOf(false) }
    var filesDenied by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(FileTab.PDF) }
    var busy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("اختر نوع الملف لتعديله أو تحويله أو إصلاحه مباشرة على هاتفك") }

    // PDF State
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfPreview by remember { mutableStateOf<Bitmap?>(null) }
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var pdfWatermark by remember { mutableStateOf("MoFatForeverapp") }
    var pendingPdfExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    // Word / Text State
    var textDocName by remember { mutableStateOf("document.txt") }
    var textContent by remember { mutableStateOf("") }
    var pendingTextExport by remember { mutableStateOf("") }

    // Excel / CSV State
    val tableRows = remember { mutableStateListOf<List<String>>() }
    var pendingCsvExport by remember { mutableStateOf("") }

    // Inspector & Image Converter State
    var inspectedReport by remember { mutableStateOf("") }
    var loadedImage by remember { mutableStateOf<Bitmap?>(null) }
    var targetImgFormat by remember { mutableStateOf("PNG") }

    // SAF Launchers
    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { outUri ->
        val bytes = pendingPdfExportBytes ?: return@rememberLauncherForActivityResult
        if (outUri != null) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(outUri)?.use { it.write(bytes) }
                withContext(Dispatchers.Main) {
                    statusBanner = "تم حفظ ملف PDF بنجاح ✨"
                    onToast("تم حفظ PDF!")
                }
            }
        }
    }

    val saveTextLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { outUri ->
        if (outUri != null) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(outUri)?.use {
                    it.write(pendingTextExport.toByteArray(Charsets.UTF_8))
                }
                withContext(Dispatchers.Main) {
                    statusBanner = "تم حفظ الملف المحوّل بنجاح ✨"
                    onToast("تم حفظ الملف!")
                }
            }
        }
    }

    val saveImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { outUri ->
        val bmp = loadedImage ?: return@rememberLauncherForActivityResult
        if (outUri != null) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(outUri)?.use { os ->
                    val fmt = when (targetImgFormat) {
                        "JPG" -> Bitmap.CompressFormat.JPEG
                        "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        else -> Bitmap.CompressFormat.PNG
                    }
                    bmp.compress(fmt, 94, os)
                }
                withContext(Dispatchers.Main) {
                    statusBanner = "تم تحويل الصورة إلى $targetImgFormat بنجاح ✨"
                    onToast("تم تحويل الصورة!")
                }
            }
        }
    }

    val pickSinglePdf = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pdfUri = uri
            scope.launch {
                busy = true
                val (count, bmp) = withContext(Dispatchers.IO) { renderFirstPdfPage(context, uri) }
                busy = false
                pdfPageCount = count
                pdfPreview = bmp
                statusBanner = if (count > 0) "تم فتح PDF بنجاح ($count صفحات)" else "الملف يحتاج إصلاح أو غير صالح"
            }
        }
    }

    val pickMultiplePdfs = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size >= 2) {
            scope.launch {
                busy = true
                val merged = withContext(Dispatchers.IO) { mergePdfs(context, uris) }
                busy = false
                if (merged != null) {
                    pendingPdfExportBytes = merged
                    savePdfLauncher.launch("Merged_MoFat_${System.currentTimeMillis()}.pdf")
                    statusBanner = "تم دمج ${uris.size} ملفات PDF بنجاح!"
                } else {
                    onToast("تعذر دمج ملفات PDF")
                }
            }
        } else if (uris.isNotEmpty()) {
            onToast("اختر ملفي PDF أو أكثر للدمج")
        }
    }

    val pickImagesForPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                busy = true
                val pdfBytes = withContext(Dispatchers.IO) { imagesToPdf(context, uris) }
                busy = false
                if (pdfBytes != null) {
                    pendingPdfExportBytes = pdfBytes
                    savePdfLauncher.launch("Images_MoFat_${System.currentTimeMillis()}.pdf")
                    statusBanner = "تم تحويل ${uris.size} صور إلى ملف PDF!"
                }
            }
        }
    }

    val pickWordOrText = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val name = queryFileName(context, uri)
                textDocName = name
                val extracted = withContext(Dispatchers.IO) { readWordOrTextContent(context, uri, name) }
                busy = false
                textContent = extracted
                statusBanner = "تم فتح $name (${extracted.length} حرف) جاهز للتعديل والإصلاح والتحويل"
            }
        }
    }

    val pickExcelOrCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val name = queryFileName(context, uri)
                val rows = withContext(Dispatchers.IO) { readExcelOrCsvRows(context, uri, name) }
                busy = false
                tableRows.clear()
                tableRows.addAll(rows)
                statusBanner = "تم فتح $name (${rows.size} صفوف) جاهز للتعديل والإصلاح والتحويل"
            }
        }
    }

    val pickAnyInspect = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val (report, bmp) = withContext(Dispatchers.IO) { inspectFileHealth(context, uri) }
                busy = false
                inspectedReport = report
                if (bmp != null) loadedImage = bmp
                statusBanner = "تم فحص بنية الملف وتوقيعه الرقمي بنجاح"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "تعديل • تحويل • دمج • إصلاح جميع الملفات",
            onBack = onBack
        )

        if (!filesApproved) {
            PermissionGateCard(
                permissionTitle = "إذن الوصول إلى الملفات (اختياري)",
                description = "يستخدم ستوديو الملفات منتقي Android الآمن لتعديل وتحويل وإصلاح ملفات PDF وWord وExcel والصور بدون أي صلاحيات تخزين شاملة. هل توافق على فتح هذا القسم؟",
                denied = filesDenied,
                icon = Icons.Default.Description,
                onRequestPermission = { filesApproved = true; filesDenied = false },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            )
            TextButton(
                onClick = { filesDenied = true },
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
            // Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == FileTab.PDF,
                    onClick = { activeTab = FileTab.PDF },
                    label = { Text("PDF") },
                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = activeTab == FileTab.WORD_TEXT,
                    onClick = { activeTab = FileTab.WORD_TEXT },
                    label = { Text("Word / نص") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = activeTab == FileTab.EXCEL_CSV,
                    onClick = { activeTab = FileTab.EXCEL_CSV },
                    label = { Text("Excel / CSV") },
                    leadingIcon = { Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = activeTab == FileTab.INSPECT_CONVERT,
                    onClick = { activeTab = FileTab.INSPECT_CONVERT },
                    label = { Text("فحص وتحويل صور") },
                    leadingIcon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            // Status Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.glassSurface,
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.goldAccent, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(statusBanner, style = MaterialTheme.typography.bodyMedium, color = palette.goldAccent)
                }
            }

            when (activeTab) {
                FileTab.PDF -> {
                    GlassCard {
                        Text("أدوات ملفات PDF الاحترافية", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { pickSinglePdf.launch(arrayOf("application/pdf")) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("open_pdf_button")
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فتح PDF")
                            }
                            OutlinedButton(
                                onClick = { pickMultiplePdfs.launch(arrayOf("application/pdf")) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("دمج ملفات")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { pickImagesForPdf.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحويل صور متعددة إلى PDF")
                        }
                        if (pdfPreview != null) {
                            Spacer(Modifier.height(12.dp))
                            Image(
                                bitmap = pdfPreview!!.asImageBitmap(),
                                contentDescription = "معاينة PDF",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("عدد الصفحات: $pdfPageCount", color = palette.mutedText)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pdfWatermark,
                                onValueChange = { pdfWatermark = it },
                                label = { Text("نص العلامة المائية أو التعديل") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val uri = pdfUri ?: return@Button
                                    scope.launch {
                                        busy = true
                                        val repaired = withContext(Dispatchers.IO) {
                                            repairAndWatermarkPdf(context, uri, pdfWatermark)
                                        }
                                        busy = false
                                        if (repaired != null) {
                                            pendingPdfExportBytes = repaired
                                            savePdfLauncher.launch("Repaired_MoFat_${System.currentTimeMillis()}.pdf")
                                        } else {
                                            onToast("تعذر إصلاح هذا الملف")
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2FB886)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إصلاح PDF وإضافة العلامة المائية وحفظه")
                            }
                        }
                    }
                }

                FileTab.WORD_TEXT -> {
                    GlassCard {
                        Text("محرر ومحوّل Word / DOCX / TXT / HTML", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    pickWordOrText.launch(arrayOf("text/*", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/json", "application/xml"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فتح ملف")
                            }
                            OutlinedButton(
                                onClick = {
                                    // Auto-repair encoding, BOM, null bytes, and broken line endings
                                    textContent = repairTextContent(textContent)
                                    onToast("تم إصلاح الترميز والفواصل والمسافات بنجاح ✨")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إصلاح النص")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it },
                            label = { Text("محتوى الملف ($textDocName)") },
                            minLines = 7,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    pendingTextExport = textContent
                                    saveTextLauncher.launch("Edited_${System.currentTimeMillis()}.txt")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("حفظ TXT") }
                            Button(
                                onClick = {
                                    pendingTextExport = "<!DOCTYPE html><html dir=\"rtl\"><meta charset=\"utf-8\"><body><pre>${textContent.replace("<", "&lt;")}</pre></body></html>"
                                    saveTextLauncher.launch("Converted_${System.currentTimeMillis()}.html")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF4A261)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("تحويل HTML", color = Color(0xFF231104)) }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val bytes = withContext(Dispatchers.IO) { textToPdf(textDocName, textContent) }
                                        pendingPdfExportBytes = bytes
                                        savePdfLauncher.launch("Doc_MoFat_${System.currentTimeMillis()}.pdf")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2FB886)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("إلى PDF") }
                        }
                    }
                }

                FileTab.EXCEL_CSV -> {
                    GlassCard {
                        Text("محرر ومصلح جداول Excel / XLSX / CSV", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    pickExcelOrCsv.launch(arrayOf("text/csv", "text/tab-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "text/*"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("فتح جدول")
                            }
                            OutlinedButton(
                                onClick = {
                                    // Repair: strip empty rows, trim cells, deduplicate
                                    val cleaned = tableRows
                                        .map { row -> row.map { it.trim() } }
                                        .filter { row -> row.any { it.isNotBlank() } }
                                        .distinct()
                                    tableRows.clear()
                                    tableRows.addAll(cleaned)
                                    onToast("تم تنظيف وإصلاح الصفوف وإزالة المكرر ✨")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("إصلاح الجدول")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (tableRows.isEmpty()) {
                            Text("افتح ملف XLSX أو CSV أو أضف صفاً تجريبياً للبدء.", color = palette.mutedText)
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = {
                                tableRows.add(listOf("الاسم", "القيمة", "الملاحظة"))
                                tableRows.add(listOf("موعدنا القادم", "29-10-2026", "ذكرى خاصة"))
                            }) { Text("إضافة صف جديد") }
                        } else {
                            tableRows.take(25).forEachIndexed { idx, row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (idx == 0) Color(0x33E9C46A) else Color(0x22FFFFFF))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.take(4).forEach { cell ->
                                        Text(
                                            text = cell,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        pendingCsvExport = tableRows.joinToString("\n") { r -> r.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" } }
                                        pendingTextExport = pendingCsvExport
                                        saveTextLauncher.launch("Table_MoFat_${System.currentTimeMillis()}.csv")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("تصدير CSV") }
                                Button(
                                    onClick = {
                                        val txt = tableRows.joinToString("\n") { it.joinToString("  |  ") }
                                        scope.launch {
                                            val bytes = withContext(Dispatchers.IO) { textToPdf("جدول Excel / CSV", txt) }
                                            pendingPdfExportBytes = bytes
                                            savePdfLauncher.launch("Table_MoFat_${System.currentTimeMillis()}.pdf")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2FB886)),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("تحويل PDF") }
                            }
                        }
                    }
                }

                FileTab.INSPECT_CONVERT -> {
                    GlassCard {
                        Text("فاحص وإصلاح الملفات ومحوّل صيغ الصور", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { pickAnyInspect.launch(arrayOf("*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فحص أي ملف (PDF / Word / Excel / صورة)")
                        }
                        if (inspectedReport.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x3312040E),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = inspectedReport,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFF3E2E9),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        if (loadedImage != null) {
                            Spacer(Modifier.height(12.dp))
                            Text("تحويل صيغة الصورة المختارة:", color = palette.goldAccent, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("PNG", "JPG", "WEBP").forEach { fmt ->
                                    FilterChip(selected = targetImgFormat == fmt, onClick = { targetImgFormat = fmt }, label = { Text(fmt) })
                                }
                            }
                            Button(
                                onClick = {
                                    val ext = targetImgFormat.lowercase()
                                    saveImageLauncher.launch("Converted_MoFat_${System.currentTimeMillis()}.$ext")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2FB886)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ كـ $targetImgFormat")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

// --- Real File Helpers ---
private fun queryFileName(context: Context, uri: Uri): String {
    var name = "file"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
            name = cursor.getString(idx) ?: name
        }
    }
    return name
}

private fun renderFirstPdfPage(context: Context, uri: Uri): Pair<Int, Bitmap?> {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount == 0) return 0 to null
                renderer.openPage(0).use { page ->
                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    renderer.pageCount to bmp
                }
            }
        } ?: (0 to null)
    } catch (_: Exception) {
        0 to null
    }
}

private fun mergePdfs(context: Context, uris: List<Uri>): ByteArray? {
    return try {
        val outDoc = PdfDocument()
        var outPageNum = 1
        for (uri in uris) {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val info = PdfDocument.PageInfo.Builder(page.width, page.height, outPageNum++).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                            outDoc.finishPage(outPage)
                            bmp.recycle()
                        }
                    }
                }
            }
        }
        ByteArrayOutputStream().also { baos ->
            outDoc.writeTo(baos)
            outDoc.close()
        }.toByteArray()
    } catch (_: Exception) {
        null
    }
}

private fun repairAndWatermarkPdf(context: Context, uri: Uri, watermark: String): ByteArray? {
    return try {
        val outDoc = PdfDocument()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val info = PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create()
                        val outPage = outDoc.startPage(info)
                        outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                        if (watermark.isNotBlank()) {
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = AndroidColor.argb(65, 220, 60, 120)
                                textSize = (page.width * 0.06f).coerceAtLeast(18f)
                                textAlign = Paint.Align.CENTER
                            }
                            outPage.canvas.save()
                            outPage.canvas.rotate(-30f, page.width / 2f, page.height / 2f)
                            outPage.canvas.drawText(watermark, page.width / 2f, page.height / 2f, paint)
                            outPage.canvas.restore()
                        }
                        outDoc.finishPage(outPage)
                        bmp.recycle()
                    }
                }
            }
        }
        ByteArrayOutputStream().also { baos ->
            outDoc.writeTo(baos)
            outDoc.close()
        }.toByteArray()
    } catch (_: Exception) {
        null
    }
}

private fun imagesToPdf(context: Context, uris: List<Uri>): ByteArray? {
    return try {
        val outDoc = PdfDocument()
        var num = 1
        for (uri in uris) {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: continue
            val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, num++).create()
            val page = outDoc.startPage(info)
            page.canvas.drawBitmap(bmp, 0f, 0f, null)
            outDoc.finishPage(page)
            bmp.recycle()
        }
        ByteArrayOutputStream().also { baos ->
            outDoc.writeTo(baos)
            outDoc.close()
        }.toByteArray()
    } catch (_: Exception) {
        null
    }
}

private fun textToPdf(title: String, body: String): ByteArray {
    val doc = PdfDocument()
    val info = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(info)
    val canvas: Canvas = page.canvas
    canvas.drawColor(AndroidColor.WHITE)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(160, 40, 90)
        textSize = 18f
        isFakeBoldText = true
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(30, 20, 25)
        textSize = 12f
    }
    canvas.drawText(title, 36f, 48f, titlePaint)
    var y = 80f
    for (line in body.split("\n")) {
        if (y > 805f) break
        canvas.drawText(line.take(88), 36f, y, textPaint)
        y += 18f
    }
    doc.finishPage(page)
    return ByteArrayOutputStream().also {
        doc.writeTo(it)
        doc.close()
    }.toByteArray()
}

private fun readWordOrTextContent(context: Context, uri: Uri, name: String): String {
    return try {
        if (name.endsWith(".docx", ignoreCase = true)) {
            val sb = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name == "word/document.xml") {
                            val parser = Xml.newPullParser()
                            parser.setInput(zis, "UTF-8")
                            var evt = parser.eventType
                            while (evt != XmlPullParser.END_DOCUMENT) {
                                if (evt == XmlPullParser.TEXT) sb.append(parser.text)
                                else if (evt == XmlPullParser.END_TAG && parser.name == "p") sb.append("\n")
                                evt = parser.next()
                            }
                            break
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            sb.toString().ifBlank { "لم يتم العثور على نص داخل ملف DOCX" }
        } else {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        }
    } catch (e: Exception) {
        "تعذر قراءة الملف: ${e.localizedMessage}"
    }
}

private fun repairTextContent(raw: String): String =
    raw.replace("\uFEFF", "")
        .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), "")
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .lines()
        .joinToString("\n") { it.trimEnd() }
        .trim()

private fun readExcelOrCsvRows(context: Context, uri: Uri, name: String): List<List<String>> {
    return try {
        if (name.endsWith(".xlsx", ignoreCase = true)) {
            val sharedStrings = mutableListOf<String>()
            val rows = mutableListOf<List<String>>()
            var sheetXml: ByteArray? = null
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        when (entry.name) {
                            "xl/sharedStrings.xml" -> {
                                val bytes = zis.readBytes()
                                val parser = Xml.newPullParser()
                                parser.setInput(bytes.inputStream(), "UTF-8")
                                var evt = parser.eventType
                                val cur = StringBuilder()
                                while (evt != XmlPullParser.END_DOCUMENT) {
                                    when (evt) {
                                        XmlPullParser.START_TAG -> if (parser.name == "si") cur.clear()
                                        XmlPullParser.TEXT -> cur.append(parser.text)
                                        XmlPullParser.END_TAG -> if (parser.name == "si") sharedStrings.add(cur.toString())
                                    }
                                    evt = parser.next()
                                }
                            }
                            "xl/worksheets/sheet1.xml" -> sheetXml = zis.readBytes()
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            sheetXml?.let { bytes ->
                val parser = Xml.newPullParser()
                parser.setInput(bytes.inputStream(), "UTF-8")
                var evt = parser.eventType
                var curRow = mutableListOf<String>()
                var cellType = ""
                val cellVal = StringBuilder()
                while (evt != XmlPullParser.END_DOCUMENT) {
                    when (evt) {
                        XmlPullParser.START_TAG -> {
                            if (parser.name == "row") curRow = mutableListOf()
                            if (parser.name == "c") {
                                cellType = parser.getAttributeValue(null, "t").orEmpty()
                                cellVal.clear()
                            }
                        }
                        XmlPullParser.TEXT -> cellVal.append(parser.text)
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "v") {
                                val raw = cellVal.toString().trim()
                                val resolved = if (cellType == "s") {
                                    raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                                } else raw
                                curRow.add(resolved)
                            } else if (parser.name == "row" && curRow.isNotEmpty()) {
                                rows.add(curRow)
                            }
                        }
                    }
                    evt = parser.next()
                }
            }
            rows
        } else {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val sep = if (content.contains("\t") && !content.contains(",")) '\t' else ','
            content.lines().filter { it.isNotBlank() }.map { line -> line.split(sep).map { it.trim(' ', '"') } }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun inspectFileHealth(context: Context, uri: Uri): Pair<String, Bitmap?> {
    val name = queryFileName(context, uri)
    val bytes = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(16)
            val n = stream.read(buf)
            if (n > 0) buf.copyOf(n) else ByteArray(0)
        } ?: ByteArray(0)
    } catch (_: Exception) {
        ByteArray(0)
    }

    val magic = when {
        bytes.size >= 4 && bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte() -> "PDF"
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() -> "ZIP/DOCX/XLSX"
        bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() -> "PNG"
        bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "JPG"
        bytes.size >= 4 && bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte() -> "WEBP/WAV"
        else -> "نص / غير معروف"
    }

    val bmp = if (magic == "PNG" || magic == "JPG" || magic == "WEBP/WAV") {
        try { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }
        catch (_: Exception) { null }
    } else null

    val mime = context.contentResolver.getType(uri) ?: "غير محدد"
    val report = buildString {
        appendLine("اسم الملف: $name")
        appendLine("النوع المسجّل: $mime")
        appendLine("التوقيع الحقيقي (Magic Bytes): $magic")
        if (bmp != null) appendLine("أبعاد الصورة: ${bmp.width} × ${bmp.height} بكسل")
        val mismatch = (name.endsWith(".jpg", true) && magic == "PNG") || (name.endsWith(".png", true) && magic == "JPG")
        if (mismatch) appendLine("⚠️ تنبيه: امتداد الملف لا يطابق نوعه الحقيقي — يمكنك تحويله وإصلاحه بالأسفل!")
        else appendLine("✅ بنية الملف الأولية تبدو سليمة.")
    }
    return report to bmp
}
