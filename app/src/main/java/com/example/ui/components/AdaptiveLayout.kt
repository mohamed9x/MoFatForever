package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.data.AppSection
import com.example.ui.theme.LocalRomanticPalette

enum class AppWindowSize {
    COMPACT,   // Phones (< 600.dp)
    MEDIUM,    // Foldables & portrait tablets (600.dp .. 839.dp)
    EXPANDED   // Large tablets, laptops & desktop windows (>= 840.dp)
}

fun resolveWindowSize(maxWidth: Dp): AppWindowSize = when {
    maxWidth < 600.dp -> AppWindowSize.COMPACT
    maxWidth < 840.dp -> AppWindowSize.MEDIUM
    else -> AppWindowSize.EXPANDED
}

fun iconForSection(section: AppSection): ImageVector = when (section) {
    AppSection.ALBUM -> Icons.Default.PhotoLibrary
    AppSection.NOTES -> Icons.Default.EditNote
    AppSection.LOVE_CHAT -> Icons.Default.Forum
    AppSection.MEMORIES -> Icons.Default.AutoAwesome
    AppSection.MOMENTS -> Icons.Default.Stars
    AppSection.CALENDAR -> Icons.Default.CalendarMonth
    AppSection.TASKS -> Icons.Default.CheckCircle
    AppSection.DIARY -> Icons.Default.Book
    AppSection.PHOTO_EDITOR -> Icons.Default.AutoFixHigh
    AppSection.FILE_STUDIO -> Icons.Default.Description
    AppSection.QIBLA -> Icons.Default.Explore
    AppSection.NEAREST_MOSQUE -> Icons.Default.Mosque
    AppSection.QURAN -> Icons.AutoMirrored.Filled.MenuBook
    AppSection.MUSIC -> Icons.Default.MusicNote
    AppSection.AI_CHAT -> Icons.Default.SmartToy
    AppSection.NOTIFICATIONS -> Icons.Default.Notifications
    AppSection.CREATOR -> Icons.Default.AutoStories
    AppSection.ADMIN -> Icons.Default.AdminPanelSettings
}

/**
 * Centers content comfortably on tablets, foldables, and desktop monitors
 * while keeping mobile screens full-bleed.
 */
@Composable
fun AdaptiveContentFrame(
    windowSize: AppWindowSize,
    maxContentWidth: Dp = 960.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val innerModifier = when (windowSize) {
            AppWindowSize.COMPACT -> Modifier.fillMaxSize()
            AppWindowSize.MEDIUM -> Modifier
                .fillMaxSize()
                .widthIn(max = minOf(maxContentWidth, 820.dp))
                .padding(horizontal = 12.dp)
            AppWindowSize.EXPANDED -> Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .padding(horizontal = 20.dp)
        }
        Box(modifier = innerModifier) {
            content()
        }
    }
}

private val QuickRailSections = listOf(
    AppSection.LOVE_CHAT,
    AppSection.AI_CHAT,
    AppSection.NOTIFICATIONS,
    AppSection.QURAN,
    AppSection.FILE_STUDIO,
    AppSection.CREATOR,
    AppSection.ADMIN
)

/**
 * Romantic translucent navigation rail shown on wide screens (large tablets,
 * laptops, ChromeOS and desktop windows >= 840.dp).
 */
@Composable
fun AdaptiveNavigationRail(
    customization: AppCustomization,
    activeSection: AppSection?,
    unreadNotificationsCount: Int,
    onSelectHome: () -> Unit,
    onSelectSection: (AppSection) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRomanticPalette.current
    val visibleRailSections = QuickRailSections.filter { section ->
        section == AppSection.ADMIN || section.id !in customization.hiddenSections
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp)
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(26.dp))
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand emblem
        Image(
            painter = painterResource(id = R.drawable.ic_hubbi_icon_1797730787140),
            contentDescription = "شعار حبي",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(1.5.dp, palette.goldAccent.copy(alpha = 0.7f), CircleShape)
                .clickable(onClick = onSelectHome)
        )

        Spacer(Modifier.height(10.dp))

        // Scrollable nav items so short landscape/desktop windows never clip
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RailItemButton(
                label = "الرئيسية",
                icon = Icons.Default.Home,
                accent = palette.goldAccent,
                selected = activeSection == null,
                badgeCount = 0,
                testTag = "rail_home",
                onClick = onSelectHome
            )

            visibleRailSections.forEach { section ->
                val shortLabel = when (section) {
                    AppSection.LOVE_CHAT -> "الدردشة"
                    AppSection.AI_CHAT -> "الذكاء"
                    AppSection.NOTIFICATIONS -> "الإشعارات"
                    AppSection.QURAN -> "القرآن"
                    AppSection.FILE_STUDIO -> "الملفات"
                    AppSection.CREATOR -> "المؤسس"
                    AppSection.ADMIN -> "المالك"
                    else -> section.defaultTitle
                }
                RailItemButton(
                    label = shortLabel,
                    icon = iconForSection(section),
                    accent = Color(section.accentHex),
                    selected = activeSection == section,
                    badgeCount = if (section == AppSection.NOTIFICATIONS) unreadNotificationsCount else 0,
                    testTag = "rail_${section.id}",
                    onClick = { onSelectSection(section) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        IconButton(
            onClick = onSignOut,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, palette.glassBorder, CircleShape)
                .testTag("rail_sign_out_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "تسجيل الخروج",
                tint = palette.mutedText
            )
        }
    }
}

@Composable
private fun RailItemButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = Color(0xFFFFB703),
                        contentColor = Color(0xFF231104)
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else palette.mutedText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (selected) Color.White else palette.mutedText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
