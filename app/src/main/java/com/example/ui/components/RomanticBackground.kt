package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.LocalRomanticPalette
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class FloatingHeart(
    val xFraction: Float,
    val startPhase: Float,
    val speed: Float,
    val sizeDp: Float,
    val swayAmp: Float,
    val alpha: Float,
    val isGold: Boolean
)

private data class FallingPetal(
    val xFraction: Float,
    val startPhase: Float,
    val speed: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val alpha: Float
)

private data class BokehStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phase: Float,
    val alpha: Float,
    val isRose: Boolean
)

@Composable
fun RomanticAnimatedBackground(
    animationMode: String = "ALL",
    showImageBackdrop: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalRomanticPalette.current
    val transition = rememberInfiniteTransition(label = "romantic_bg")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_clock"
    )
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_breath"
    )

    val hearts = remember {
        val rng = Random(291026)
        List(16) {
            FloatingHeart(
                xFraction = rng.nextFloat(),
                startPhase = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.9f,
                sizeDp = 12f + rng.nextFloat() * 18f,
                swayAmp = 18f + rng.nextFloat() * 34f,
                alpha = 0.14f + rng.nextFloat() * 0.24f,
                isGold = rng.nextInt(4) == 0
            )
        }
    }

    val petals = remember {
        val rng = Random(1029)
        List(18) {
            FallingPetal(
                xFraction = rng.nextFloat(),
                startPhase = rng.nextFloat(),
                speed = 0.5f + rng.nextFloat() * 0.8f,
                sizeDp = 9f + rng.nextFloat() * 11f,
                rotationSpeed = (if (rng.nextBoolean()) 1f else -1f) * (180f + rng.nextFloat() * 240f),
                alpha = 0.18f + rng.nextFloat() * 0.26f
            )
        }
    }

    val stars = remember {
        val rng = Random(777)
        List(34) {
            BokehStar(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 1.5f + rng.nextFloat() * 4.5f,
                phase = rng.nextFloat() * 2f * PI.toFloat(),
                alpha = 0.18f + rng.nextFloat() * 0.42f,
                isRose = rng.nextInt(3) == 0
            )
        }
    }

    val showHearts = animationMode == "ALL" || animationMode == "HEARTS"
    val showPetals = animationMode == "ALL" || animationMode == "PETALS"
    val showStars = animationMode == "ALL" || animationMode == "STARS"

    Box(modifier = modifier.fillMaxSize()) {
        // Base velvet gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom, palette.bgTop)
                    )
                )
        )

        if (showImageBackdrop) {
            Image(
                painter = painterResource(id = R.drawable.img_romantic_bg_1797730369953),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.36f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Animated romantic particle canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Breathing rose-gold atmospheric glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryGlow.copy(alpha = 0.20f + breath * 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.22f + breath * 0.08f), h * 0.20f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.22f + breath * 0.08f), h * 0.20f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.goldAccent.copy(alpha = 0.14f + (1f - breath) * 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.82f - breath * 0.06f), h * 0.78f),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * (0.82f - breath * 0.06f), h * 0.78f)
            )

            // Twinkling bokeh stars
            if (showStars) {
                stars.forEach { star ->
                    val twinkle = (sin(time * 2f * PI.toFloat() * 3f + star.phase) + 1f) * 0.5f
                    val a = star.alpha * (0.35f + 0.65f * twinkle)
                    val color = if (star.isRose) palette.primaryGlow else palette.goldAccent
                    val cx = star.xFraction * w
                    val cy = star.yFraction * h
                    val r = star.radiusDp * density * (0.75f + 0.35f * twinkle)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = a), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r * 2.4f
                        ),
                        radius = r * 2.4f,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Softly falling rose petals
            if (showPetals) {
                petals.forEach { petal ->
                    val progress = (petal.startPhase + time * petal.speed) % 1f
                    val y = -40f + progress * (h + 120f)
                    val sway = sin(progress * 2f * PI.toFloat() * 2f + petal.startPhase * 8f) * 32f
                    val x = (petal.xFraction * w + sway).coerceIn(-30f, w + 30f)
                    val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                    val angle = petal.startPhase * 360f + time * petal.rotationSpeed
                    val sz = petal.sizeDp * density
                    drawPetal(
                        center = Offset(x, y),
                        size = sz,
                        angle = angle,
                        color = palette.primaryGlow.copy(alpha = petal.alpha * fade)
                    )
                }
            }

            // Glowing hearts rising upward
            if (showHearts) {
                hearts.forEach { heart ->
                    val progress = (heart.startPhase + time * heart.speed) % 1f
                    val y = h + 60f - progress * (h + 140f)
                    val sway = sin(progress * 2f * PI.toFloat() * 1.5f + heart.startPhase * 10f) * heart.swayAmp
                    val x = heart.xFraction * w + sway
                    val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                    val c = if (heart.isGold) palette.goldAccent else palette.primaryGlow
                    drawHeart(
                        center = Offset(x, y),
                        size = heart.sizeDp * density,
                        color = c.copy(alpha = heart.alpha * fade)
                    )
                }
            }
        }

        // Subtle scrim for crisp readability across all screens
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x5512050E),
                            Color(0x33160711),
                            Color(0x6612050E)
                        )
                    )
                )
        )

        content()
    }
}

private fun DrawScope.drawHeart(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        val half = size * 0.5f
        moveTo(center.x, center.y + half * 0.85f)
        cubicTo(
            center.x - size * 0.9f, center.y + half * 0.1f,
            center.x - size * 0.75f, center.y - half * 0.9f,
            center.x, center.y - half * 0.25f
        )
        cubicTo(
            center.x + size * 0.75f, center.y - half * 0.9f,
            center.x + size * 0.9f, center.y + half * 0.1f,
            center.x, center.y + half * 0.85f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawPetal(center: Offset, size: Float, angle: Float, color: Color) {
    rotate(degrees = angle, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - size * 0.65f)
            cubicTo(
                center.x + size * 0.75f, center.y - size * 0.2f,
                center.x + size * 0.6f, center.y + size * 0.75f,
                center.x, center.y + size * 0.65f
            )
            cubicTo(
                center.x - size * 0.6f, center.y + size * 0.75f,
                center.x - size * 0.75f, center.y - size * 0.2f,
                center.x, center.y - size * 0.65f
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}
