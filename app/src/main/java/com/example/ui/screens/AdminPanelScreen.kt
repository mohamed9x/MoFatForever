package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization
import com.example.data.AppSection
import com.example.ui.components.GlassCard
import com.example.ui.components.RomanticPrimaryButton
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette

@Composable
fun AdminPanelScreen(
    isUnlocked: Boolean,
    customization: AppCustomization,
    onUnlock: (username: String, password: String) -> Boolean,
    onLock: () -> Unit,
    onSaveCustomization: (AppCustomization) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalRomanticPalette.current

    if (!isUnlocked) {
        var userInput by remember { mutableStateOf("") }
        var passInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        Column(modifier = Modifier.fillMaxSize()) {
            SectionTopBar(
                title = "لوحة تحكم المالك",
                subtitle = "محمية بكلمة سر خاصة لتعديل كل شيء في التطبيق",
                onBack = onBack
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(borderColor = palette.goldAccent.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = palette.goldAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("التحقق من هوية المالك", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "أدخل اسم المستخدم وكلمة المرور الخاصة بك لفتح صلاحية التعديل الكامل على جميع الأقسام والألوان والرسائل.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = { userInput = it; errorMsg = null },
                        label = { Text("User") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = palette.goldAccent) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_user_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = passInput,
                        onValueChange = { passInput = it; errorMsg = null },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = palette.goldAccent) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_pass_input")
                    )
                    if (errorMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(16.dp))
                    RomanticPrimaryButton(
                        text = "فتح لوحة التحكم الكاملة",
                        icon = Icons.Default.LockOpen,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "admin_unlock_button",
                        onClick = {
                            if (!onUnlock(userInput, passInput)) {
                                errorMsg = "بيانات المالك غير صحيحة"
                            }
                        }
                    )
                }
            }
        }
        return
    }

    // Unlocked Admin Editor
    var appTitle by remember(customization.appTitle) { mutableStateOf(customization.appTitle) }
    var welcomeTitle by remember(customization.welcomeTitle) { mutableStateOf(customization.welcomeTitle) }
    var welcomeSubtitle by remember(customization.welcomeSubtitle) { mutableStateOf(customization.welcomeSubtitle) }
    var loveBanner by remember(customization.loveBanner) { mutableStateOf(customization.loveBanner) }
    var themePreset by remember(customization.themePreset) { mutableStateOf(customization.themePreset) }
    var animationMode by remember(customization.animationMode) { mutableStateOf(customization.animationMode) }
    val sectionTitles = remember(customization.sectionTitles) {
        mutableStateMapOf<String, String>().apply { putAll(customization.sectionTitles) }
    }
    var hiddenSections by remember(customization.hiddenSections) { mutableStateOf(customization.hiddenSections.toSet()) }

    val editableSections = AppSection.entries.filter { it != AppSection.ADMIN }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = "لوحة التحكم الكاملة",
            subtitle = "عدّل أي نص أو لون أو حركة أو قسم في التطبيق",
            onBack = onBack,
            trailing = {
                OutlinedButton(onClick = onLock) { Text("قفل", color = palette.goldAccent) }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(borderColor = palette.goldAccent.copy(alpha = 0.55f)) {
                    Text("النصوص الرئيسية والواجهة", style = MaterialTheme.typography.titleLarge, color = palette.goldAccent)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = appTitle, onValueChange = { appTitle = it }, label = { Text("اسم التطبيق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = welcomeTitle, onValueChange = { welcomeTitle = it }, label = { Text("عنوان رسالة الترحيب") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = welcomeSubtitle, onValueChange = { welcomeSubtitle = it }, label = { Text("الوصف الترحيبي") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = loveBanner, onValueChange = { loveBanner = it }, label = { Text("رسالة الحب في الصفحة الرئيسية") }, modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                GlassCard {
                    Text("الثيم الرومانسي", style = MaterialTheme.typography.titleLarge, color = palette.goldAccent)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VELVET_ROSE" to "مخملي", "MIDNIGHT_GOLD" to "ذهبي", "SOFT_BLUSH" to "وردي", "ROYAL_WINE" to "عنابي").forEach { (id, lbl) ->
                            FilterChip(selected = themePreset == id, onClick = { themePreset = id }, label = { Text(lbl) })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("حركة الخلفية الرومانسية", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "الكل", "HEARTS" to "قلوب", "PETALS" to "بتلات", "STARS" to "نجوم").forEach { (id, lbl) ->
                            FilterChip(selected = animationMode == id, onClick = { animationMode = id }, label = { Text(lbl) })
                        }
                    }
                }
            }

            item {
                Text("تعديل أسماء وإظهار الأقسام الـ 16", style = MaterialTheme.typography.titleLarge, color = palette.goldAccent)
            }

            items(editableSections, key = { it.id }) { sec ->
                val isVisible = sec.id !in hiddenSections
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = sectionTitles[sec.id] ?: sec.defaultTitle,
                            onValueChange = { sectionTitles[sec.id] = it },
                            label = { Text(sec.defaultTitle) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (isVisible) "ظاهر" else "مخفي", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                            Switch(
                                checked = isVisible,
                                onCheckedChange = { checked ->
                                    hiddenSections = if (checked) hiddenSections - sec.id else hiddenSections + sec.id
                                }
                            )
                        }
                    }
                }
            }

            item {
                RomanticPrimaryButton(
                    text = "حفظ وتطبيق جميع التعديلات فوراً",
                    icon = Icons.Default.Save,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_save_button",
                    onClick = {
                        onSaveCustomization(
                            customization.copy(
                                appTitle = appTitle,
                                welcomeTitle = welcomeTitle,
                                welcomeSubtitle = welcomeSubtitle,
                                loveBanner = loveBanner,
                                themePreset = themePreset,
                                animationMode = animationMode,
                                sectionTitles = sectionTitles.toMap(),
                                hiddenSections = hiddenSections.toList()
                            )
                        )
                    }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
