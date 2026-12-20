package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.data.AppSection
import com.example.ui.components.AppWindowSize
import com.example.ui.components.GlassCard
import com.example.ui.components.iconForSection
import com.example.ui.components.resolveWindowSize
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    customization: AppCustomization,
    isAdminUnlocked: Boolean,
    notesCount: Int,
    memoriesCount: Int,
    tasksDoneCount: Int,
    tasksTotalCount: Int,
    albumCount: Int,
    unreadNotificationsCount: Int = 0,
    onSelectSection: (AppSection) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRomanticPalette.current
    val visibleSections = AppSection.entries.filter { section ->
        section == AppSection.ADMIN || section.id !in customization.hiddenSections
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val windowSize = resolveWindowSize(maxWidth)
        val gridMinSize = when (windowSize) {
            AppWindowSize.COMPACT -> 148.dp
            AppWindowSize.MEDIUM -> 172.dp
            AppWindowSize.EXPANDED -> 192.dp
        }
        val tileHeight = when (windowSize) {
            AppWindowSize.COMPACT -> 166.dp
            AppWindowSize.MEDIUM -> 174.dp
            AppWindowSize.EXPANDED -> 182.dp
        }
        val horizontalPad = when (windowSize) {
            AppWindowSize.COMPACT -> 16.dp
            AppWindowSize.MEDIUM -> 22.dp
            AppWindowSize.EXPANDED -> 28.dp
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = gridMinSize),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1240.dp),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Header row
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hubbi_icon_1797730787140),
                    contentDescription = "شعار حبي",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, palette.goldAccent.copy(alpha = 0.7f), CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = customization.appTitle.ifBlank { "MoFatForeverapp" },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp
                            ),
                            color = palette.goldAccent
                        )
                    }
                    val contentSectionCount = visibleSections.count { it != AppSection.ADMIN }
                    Text(
                        text = if (isAdminUnlocked) "وضع المالك مفعّل 👑 • $contentSectionCount قسماً" else "عالمنا المميز • $contentSectionCount قسماً",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.glassSurface)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "تسجيل الخروج",
                        tint = palette.mutedText
                    )
                }
            }
        }

        // Romantic Hero Love Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = palette.primaryGlow.copy(alpha = 0.45f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = palette.primaryGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "رسالة اليوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldAccent
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = customization.loveBanner.ifBlank { "كل لحظة معك حكاية حب لاتنتهي" },
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 21.sp,
                                lineHeight = 30.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatChip("صور: $albumCount", palette.primaryGlow)
                            StatChip("ذكريات: $memoriesCount", palette.goldAccent)
                            StatChip("مهام: $tasksDoneCount/$tasksTotalCount", Color(0xFF63D4A5))
                            if (unreadNotificationsCount > 0) {
                                StatChip("إشعارات: $unreadNotificationsCount", Color(0xFFFFB703))
                            } else if (notesCount > 0) {
                                StatChip("ملاحظات: $notesCount", Color(0xFFFFB4CE))
                            }
                        }
                    }
                }
            }
        }

        // All 16 Sections + Admin Control Panel
        items(visibleSections, key = { it.id }) { section ->
            SectionTile(
                section = section,
                title = customization.titleFor(section),
                isAdminUnlocked = isAdminUnlocked,
                unreadCount = if (section == AppSection.NOTIFICATIONS) unreadNotificationsCount else 0,
                tileHeight = tileHeight,
                onClick = { onSelectSection(section) }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(18.dp))
        }
        }
    }
}

@Composable
private fun StatChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SectionTile(
    section: AppSection,
    title: String,
    isAdminUnlocked: Boolean,
    unreadCount: Int = 0,
    tileHeight: androidx.compose.ui.unit.Dp = 148.dp,
    onClick: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    val accent = Color(section.accentHex)
    val icon = iconForSection(section)
    val isAdmin = section == AppSection.ADMIN

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(tileHeight)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("section_tile_${section.id}"),
        shape = RoundedCornerShape(24.dp),
        color = palette.glassSurface,
        border = BorderStroke(
            width = if (isAdmin && isAdminUnlocked) 1.5.dp else 1.dp,
            color = accent.copy(alpha = if (isAdmin) 0.55f else 0.30f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Dedicated top badge row so badges never overlap the circular icon
            val badgeText = when {
                isAdmin && !isAdminUnlocked -> "محمي"
                isAdmin && isAdminUnlocked -> "مفتوح"
                unreadCount > 0 -> "$unreadCount جديد"
                else -> section.requiresPermissionHint
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (badgeText != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isAdmin && !isAdminUnlocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.20f))
                        .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
