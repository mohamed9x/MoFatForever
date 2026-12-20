package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AlbumPhoto
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import java.io.File

@Composable
fun PhotoAlbumScreen(
    title: String,
    photosState: UiState<List<AlbumPhoto>>,
    onAddPhoto: (title: String, caption: String, uriString: String, sourceType: String) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = LocalRomanticPalette.current

    var mediaAccessApproved by remember { mutableStateOf(false) }
    var mediaAccessDenied by remember { mutableStateOf(false) }
    var cameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingSource by remember { mutableStateOf("PICKER") }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newCaption by remember { mutableStateOf("") }
    var selectedPhoto by remember { mutableStateOf<AlbumPhoto?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempCameraUri
        if (success && uri != null) {
            pendingUri = uri
            pendingSource = "CAMERA"
            showAddDialog = true
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted = granted
        cameraPermissionDenied = !granted
        if (granted) {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            pendingUri = uri
            pendingSource = "PICKER"
            showAddDialog = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "لقطاتنا الرومانسية الخاصة",
            onBack = onBack
        )

        if (!mediaAccessApproved && !cameraPermissionGranted) {
            // Optional permission gate (user requested explicit grant/deny control)
            PermissionGateCard(
                permissionTitle = "أذونات ألبوم الصور والكاميرا",
                description = "يتطلب هذا القسم موافقتك الاختيارية لفتح معرض الصور أو الكاميرا لإضافة صورك إلى الألبوم. إذا رفضت فلن يتم فتح ملفاتك أو كاميرتك.",
                denied = mediaAccessDenied || cameraPermissionDenied,
                icon = Icons.Default.PhotoLibrary,
                onRequestPermission = {
                    mediaAccessApproved = true
                    mediaAccessDenied = false
                },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            )
            TextButton(
                onClick = { mediaAccessDenied = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("deny_album_permission_button")
            ) {
                Text("لا أوافق الآن", color = palette.mutedText)
            }
            return@Column
        }

        // Action Buttons Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pick_photo_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("من المعرض", maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    if (cameraPermissionGranted) {
                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                        val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        tempCameraUri = uri
                        takePictureLauncher.launch(uri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("capture_photo_button")
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("بالكاميرا", color = palette.goldAccent, maxLines = 1)
            }
        }

        if (cameraPermissionDenied) {
            Text(
                text = "تم رفض إذن الكاميرا — يمكنك استخدام اختيار الصور من المعرض أو تفعيل الكاميرا من الإعدادات.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
        }

        when (photosState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = palette.primaryGlow)
            }
            is UiState.Error -> EmptyStateView(
                icon = Icons.Default.PhotoLibrary,
                title = "تعذر تحميل الصور",
                subtitle = photosState.message
            )
            is UiState.Success -> {
                val photos = photosState.data
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Featured romantic keepsake card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.92f)
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_album_sample_1797730370619),
                                    contentDescription = "ورود وشموع رومانسية",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC160611))))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text("غلاف ألبومنا", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text("كل لحظة معك ذكرى جميلة", style = MaterialTheme.typography.labelSmall, color = palette.goldAccent)
                                    }
                                }
                            }
                        }
                    }

                    items(photos, key = { it.id }) { photo ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.92f)
                                .clickable { selectedPhoto = photo }
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = photo.uriString,
                                    contentDescription = photo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { onDeletePhoto(photo.id) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99160611)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف الصورة", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC160611))))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = photo.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (photo.caption.isNotBlank()) {
                                            Text(
                                                text = photo.caption,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.mutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && pendingUri != null) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF280E20),
            title = { Text("حفظ الصورة في الألبوم", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = pendingUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("عنوان الصورة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newCaption,
                        onValueChange = { newCaption = it },
                        label = { Text("كلمة رومانسية أو وصف") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddPhoto(
                            newTitle.ifBlank { "لقطة مميزة" },
                            newCaption,
                            pendingUri.toString(),
                            pendingSource
                        )
                        newTitle = ""
                        newCaption = ""
                        pendingUri = null
                        showAddDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }

    selectedPhoto?.let { photo ->
        Dialog(onDismissRequest = { selectedPhoto = null }) {
            GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(14.dp)) {
                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(photo.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                if (photo.caption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(photo.caption, style = MaterialTheme.typography.bodyLarge, color = palette.mutedText)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { selectedPhoto = null }, modifier = Modifier.align(Alignment.End)) {
                    Text("إغلاق", color = palette.goldAccent)
                }
            }
        }
    }
}
