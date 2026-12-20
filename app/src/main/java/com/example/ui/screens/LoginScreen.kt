package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.data.LoginPreferences
import com.example.data.UserProfile
import com.example.ui.components.AppWindowSize
import com.example.ui.components.GlassCard
import com.example.ui.components.GoogleSignInPillButton
import com.example.ui.components.RomanticPrimaryButton
import com.example.ui.components.resolveWindowSize
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette
import kotlinx.coroutines.launch

private enum class AuthTab { LOGIN, REGISTER, RECOVER }

@Composable
fun LoginScreen(
    isGoogleSignedIn: Boolean,
    customization: AppCustomization,
    existingProfile: UserProfile?,
    onGoogleSignInSuccess: () -> Unit,
    onLoginSubmit: (
        identifier: String,
        password: String,
        rememberLogin: Boolean,
        onError: (String) -> Unit
    ) -> Unit,
    onRegisterSubmit: (
        username: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        rememberLogin: Boolean,
        onError: (String) -> Unit
    ) -> Unit,
    onRecoverSubmit: (answer: String, newPassword: String, onResult: (Boolean, String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalRomanticPalette.current
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }

    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberLogin by remember { mutableStateOf(false) }
    var hasSavedLogin by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var recoveryQuestion by remember { mutableStateOf("ما أجمل مكان جمعنا معاً؟") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val saved = LoginPreferences.load(context)
        if (saved.rememberMe && saved.identifier.isNotBlank()) {
            username = saved.identifier
            if (saved.password.isNotEmpty()) {
                password = saved.password
            }
            rememberLogin = true
            hasSavedLogin = true
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primaryGlow,
        unfocusedBorderColor = palette.glassBorder,
        focusedLabelColor = palette.goldAccent,
        unfocusedLabelColor = palette.mutedText,
        cursorColor = palette.primaryGlow,
        focusedTextColor = MaterialTheme.colorScheme.onBackground,
        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
        focusedContainerColor = Color(0x3312040E),
        unfocusedContainerColor = Color(0x2212040E)
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = resolveWindowSize(maxWidth) == AppWindowSize.EXPANDED

        val brandSection: @Composable (Modifier) -> Unit = { brandModifier ->
            Column(
                modifier = brandModifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glowing Brand Emblem
                Box(
                    modifier = Modifier
                        .size(if (isWide) 118.dp else 92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(palette.primaryGlow.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                        .border(2.dp, palette.goldAccent.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hubbi_icon_1797730787140),
                        contentDescription = "شعار حبي - MoFatForeverapp",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (isWide) 108.dp else 84.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // App Name (LTR so Latin looks crisp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = customization.appTitle.ifBlank { "MoFatForeverapp" },
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isWide) 40.sp else 32.sp,
                            brush = Brush.horizontalGradient(
                                listOf(palette.goldAccent, Color(0xFFFFD6E5), palette.primaryGlow)
                            )
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Romantic Welcome Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = palette.primaryGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = customization.welcomeTitle.ifBlank { "كل لحظة معك حكاية حب لاتنتهي" },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = if (isWide) 26.sp else 22.sp
                        ),
                        color = Color(0xFFFFEAF2),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = palette.primaryGlow,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = customization.welcomeSubtitle.ifBlank { "عالمنا المميز للذكريات والحب والسكينة" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )

                if (isWide) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "متوافق مع الهواتف والأجهزة اللوحية والحاسوب • مزامنة سحابية آمنة",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldAccent.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        val formCardSection: @Composable (Modifier) -> Unit = { cardModifier ->
            Column(
                modifier = cardModifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                // Mode Tabs (تسجيل الدخول / إنشاء حساب / استعادة)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x4410040C))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthModePill(
                        label = "الدخول",
                        selected = activeTab == AuthTab.LOGIN,
                        onClick = {
                            activeTab = AuthTab.LOGIN
                            statusMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AuthModePill(
                        label = "إنشاء حساب",
                        selected = activeTab == AuthTab.REGISTER,
                        onClick = {
                            activeTab = AuthTab.REGISTER
                            statusMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AuthModePill(
                        label = "استعادة",
                        selected = activeTab == AuthTab.RECOVER,
                        onClick = {
                            activeTab = AuthTab.RECOVER
                            statusMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_tab"
                ) { tab ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        when (tab) {
                            AuthTab.LOGIN -> {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it; statusMessage = null },
                                    label = { Text("اسم المستخدم / البريد / رقم الهاتف") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = palette.goldAccent) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("username_input")
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; statusMessage = null },
                                    label = { Text("كلمة المرور (الباسورد)") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = palette.goldAccent) },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "إظهار كلمة المرور",
                                                tint = palette.mutedText
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("password_input")
                                )

                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { rememberLogin = !rememberLogin }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = rememberLogin,
                                        onCheckedChange = { rememberLogin = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = palette.goldAccent,
                                            checkmarkColor = Color(0xFF231104)
                                        ),
                                        modifier = Modifier.testTag("remember_login_checkbox")
                                    )
                                    Text(
                                        text = "حفظ معلومات الدخول على هذا الجهاز",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFF3E2E9),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasSavedLogin) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    LoginPreferences.clear(context)
                                                    username = ""
                                                    password = ""
                                                    rememberLogin = false
                                                    hasSavedLogin = false
                                                    statusMessage = "تم مسح معلومات الدخول المحفوظة"
                                                    isErrorStatus = false
                                                }
                                            },
                                            modifier = Modifier.size(48.dp).testTag("clear_saved_login_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "مسح البيانات المحفوظة",
                                                tint = palette.mutedText
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { activeTab = AuthTab.RECOVER; statusMessage = null },
                                        modifier = Modifier.testTag("forgot_password_button")
                                    ) {
                                        Text("نسيت كلمة المرور؟", color = palette.goldAccent, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    TextButton(
                                        onClick = { activeTab = AuthTab.REGISTER; statusMessage = null },
                                        modifier = Modifier.testTag("switch_register_button")
                                    ) {
                                        Text("حساب جديد", color = palette.primaryGlow, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            AuthTab.REGISTER -> {
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it; statusMessage = null },
                                    label = { Text("الاسم الذي يظهر في عالمنا") },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.goldAccent) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it; statusMessage = null },
                                    label = { Text("اسم المستخدم الجديد") },
                                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = palette.goldAccent) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it; statusMessage = null },
                                    label = { Text("البريد الإلكتروني (اختياري للدخول به)") },
                                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = palette.goldAccent) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth().testTag("register_email_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it; statusMessage = null },
                                    label = { Text("رقم الهاتف (اختياري للدخول به)") },
                                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = palette.goldAccent) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth().testTag("register_phone_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; statusMessage = null },
                                    label = { Text("كلمة المرور") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = palette.goldAccent) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = recoveryQuestion,
                                    onValueChange = { recoveryQuestion = it },
                                    label = { Text("سؤال استعادة كلمة المرور") },
                                    leadingIcon = { Icon(Icons.Default.HelpOutline, contentDescription = null, tint = palette.goldAccent) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = recoveryAnswer,
                                    onValueChange = { recoveryAnswer = it },
                                    label = { Text("إجابة سؤال الأمان") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { rememberLogin = !rememberLogin },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = rememberLogin,
                                        onCheckedChange = { rememberLogin = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = palette.goldAccent,
                                            checkmarkColor = Color(0xFF231104)
                                        )
                                    )
                                    Text(
                                        text = "حفظ معلومات الدخول لتسهيل المرة القادمة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFF3E2E9)
                                    )
                                }
                            }

                            AuthTab.RECOVER -> {
                                Text(
                                    text = existingProfile?.recoveryQuestion
                                        ?: "أجب على سؤال الأمان لاستعادة كلمة المرور",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.goldAccent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = recoveryAnswer,
                                    onValueChange = { recoveryAnswer = it; statusMessage = null },
                                    label = { Text("إجابة سؤال الأمان") },
                                    leadingIcon = { Icon(Icons.Default.HelpOutline, contentDescription = null, tint = palette.goldAccent) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = newPassword,
                                    onValueChange = { newPassword = it; statusMessage = null },
                                    label = { Text("كلمة المرور الجديدة") },
                                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null, tint = palette.goldAccent) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage.orEmpty(),
                        color = if (isErrorStatus) MaterialTheme.colorScheme.error else Color(0xFF63D4A5),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Special Prominent Button requested by User
                val buttonText = when (activeTab) {
                    AuthTab.LOGIN -> "هيا لنفتح عالمنا المميز"
                    AuthTab.REGISTER -> "إنشاء حساب وفتح عالمنا المميز"
                    AuthTab.RECOVER -> "تأكيد استعادة كلمة المرور"
                }

                RomanticPrimaryButton(
                    text = buttonText,
                    icon = if (activeTab == AuthTab.RECOVER) Icons.Default.LockReset else Icons.Default.Favorite,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_world_button",
                    onClick = {
                        if (!isGoogleSignedIn) {
                            isErrorStatus = true
                            statusMessage = "للمزامنة وحماية رسائل الحب وبياناتك، اضغط أولاً على زر المتابعة بحساب Google بالأسفل ✨"
                            return@RomanticPrimaryButton
                        }
                        when (activeTab) {
                            AuthTab.LOGIN -> onLoginSubmit(username, password, rememberLogin) { err ->
                                isErrorStatus = true
                                statusMessage = err
                            }
                            AuthTab.REGISTER -> onRegisterSubmit(
                                username,
                                displayName,
                                emailInput,
                                phoneInput,
                                password,
                                recoveryQuestion,
                                recoveryAnswer,
                                rememberLogin
                            ) { err ->
                                isErrorStatus = true
                                statusMessage = err
                            }
                            AuthTab.RECOVER -> onRecoverSubmit(recoveryAnswer, newPassword) { ok, msg ->
                                isErrorStatus = !ok
                                statusMessage = msg
                                if (ok) {
                                    activeTab = AuthTab.LOGIN
                                    password = newPassword
                                }
                            }
                        }
                    }
                )

                Spacer(Modifier.height(14.dp))

                if (!isGoogleSignedIn) {
                    GoogleSignInPillButton(
                        onAuthSuccess = {
                            statusMessage = "تم ربط حساب Google بنجاح! يمكنك الآن الدخول إلى عالمنا المميز ✨"
                            isErrorStatus = false
                            onGoogleSignInSuccess()
                        },
                        onAuthError = { err ->
                            isErrorStatus = true
                            statusMessage = err
                        },
                        label = "المتابعة بحساب Google (مطلوب للحفظ)"
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x2863D4A5),
                        border = BorderStroke(1.dp, Color(0x6663D4A5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ حساب Google متصل ومؤمّن لحفظ كل أقسامك ودردشاتك",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBDF7DF),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "الأذونات (الكاميرا، GPS، الملفات، الإشعارات) اختيارية بالكامل وتُطلب عند دخولك كل قسم",
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(40.dp)
            ) {
                brandSection(Modifier.weight(1f))
                formCardSection(Modifier.widthIn(max = 460.dp).weight(1f))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                brandSection(Modifier.fillMaxWidth())
                Spacer(Modifier.height(22.dp))
                formCardSection(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AuthModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRomanticPalette.current
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(palette.primaryGlow.copy(alpha = 0.85f), palette.goldAccent.copy(alpha = 0.65f)))
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else palette.mutedText,
            maxLines = 1
        )
    }
}
