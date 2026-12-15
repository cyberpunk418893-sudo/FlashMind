package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.LocalReduceMotionBackdrop
import kotlin.math.cos
import kotlin.math.sin

/**
 * FlashMind animated crest: faceted translucent indigo-obsidian prism enclosing a glowing
 * electric-gold & hyper-sky lightning bolt with kinetic orbital arcs.
 * Replaces the legacy AYZENIX circular raster logo across splash, auth, top bar, and studio.
 */
@Composable
fun AyzenixAnimatedLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showHudBrackets: Boolean = false,
    coreAccentOverride: Color? = null,
    secondaryAccentOverride: Color? = null,
    contentDescription: String = "FlashMind animated emblem"
) {
    val mood = LocalAyzenixGlassMood.current
    val reduceMotion = LocalReduceMotionBackdrop.current
    val primaryAccent = coreAccentOverride ?: mood.accentPrimary
    val secondaryAccent = secondaryAccentOverride ?: mood.accentSecondary
    val prismViolet = mood.orbSecondary

    val infiniteTransition = rememberInfiniteTransition(label = "flashmind_crest_anim")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flashmind_orbit_angle"
    )
    val boltPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flashmind_bolt_pulse"
    )

    val effectiveOrbit = if (reduceMotion) 32f else orbitAngle
    val effectivePulse = if (reduceMotion) 1f else boltPulse

    Box(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val minDim = this.size.minDimension
            if (w <= 2f || h <= 2f || minDim <= 2f) return@Canvas
            val center = Offset(w / 2f, h / 2f)

            // 1. Ambient kinetic halo
            val haloRadius = ((minDim * 0.54f) * effectivePulse).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = 0.30f),
                        secondaryAccent.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )

            // 2. Kinetic outer orbital arc + spark nodes
            val strokeW = (minDim * 0.036f).coerceIn(1.5f, 3.8f)
            val arcMargin = strokeW * 1.45f
            val arcSize = Size(
                width = (w - arcMargin * 2f).coerceAtLeast(1f),
                height = (h - arcMargin * 2f).coerceAtLeast(1f)
            )
            val arcBrush = Brush.sweepGradient(
                colors = listOf(
                    primaryAccent.copy(alpha = 0.92f),
                    secondaryAccent.copy(alpha = 0.85f),
                    prismViolet.copy(alpha = 0.40f),
                    Color.Transparent,
                    primaryAccent.copy(alpha = 0.92f)
                ),
                center = center
            )
            drawArc(
                brush = arcBrush,
                startAngle = effectiveOrbit,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(arcMargin, arcMargin),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                brush = arcBrush,
                startAngle = effectiveOrbit + 195f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(arcMargin, arcMargin),
                size = arcSize,
                style = Stroke(width = strokeW * 0.82f, cap = StrokeCap.Round)
            )

            // Orbiting dual spark nodes
            val orbitRadius = ((minDim / 2f) - arcMargin).coerceAtLeast(1f)
            val radPrimary = Math.toRadians(effectiveOrbit.toDouble())
            drawCircle(
                color = primaryAccent,
                radius = (strokeW * 1.25f).coerceIn(2.0f, 4.4f),
                center = Offset(
                    center.x + (cos(radPrimary) * orbitRadius).toFloat(),
                    center.y + (sin(radPrimary) * orbitRadius).toFloat()
                )
            )
            val radSecondary = Math.toRadians((effectiveOrbit + 195f).toDouble())
            drawCircle(
                color = secondaryAccent,
                radius = (strokeW * 1.05f).coerceIn(1.7f, 3.8f),
                center = Offset(
                    center.x + (cos(radSecondary) * orbitRadius).toFloat(),
                    center.y + (sin(radSecondary) * orbitRadius).toFloat()
                )
            )

            // 3. Obsidian Indigo Squircle Core matching the FlashMind brand
            val coreRatio = if (showHudBrackets) 0.72f else 0.78f
            val coreSide = (minDim * coreRatio).coerceAtLeast(2f)
            val coreCorner = coreSide * 0.28f
            val coreTopLeft = Offset((w - coreSide) / 2f, (h - coreSide) / 2f)

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A0F24),
                        Color(0xFF070816),
                        Color(0xFF141132)
                    ),
                    start = coreTopLeft,
                    end = Offset(coreTopLeft.x + coreSide, coreTopLeft.y + coreSide)
                ),
                topLeft = coreTopLeft,
                size = Size(coreSide, coreSide),
                cornerRadius = CornerRadius(coreCorner, coreCorner)
            )

            // Faceted glass prism diamond inside the squircle
            val diamondHalf = coreSide * 0.40f
            val diamondPath = Path().apply {
                moveTo(center.x, center.y - diamondHalf)
                lineTo(center.x + diamondHalf, center.y)
                lineTo(center.x, center.y + diamondHalf)
                lineTo(center.x - diamondHalf, center.y)
                close()
            }
            drawPath(
                path = diamondPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        prismViolet.copy(alpha = 0.26f),
                        secondaryAccent.copy(alpha = 0.14f),
                        primaryAccent.copy(alpha = 0.10f)
                    ),
                    start = Offset(center.x - diamondHalf, center.y - diamondHalf),
                    end = Offset(center.x + diamondHalf, center.y + diamondHalf)
                )
            )
            drawPath(
                path = diamondPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        secondaryAccent.copy(alpha = 0.72f),
                        prismViolet.copy(alpha = 0.70f)
                    )
                ),
                style = Stroke(width = (minDim * 0.024f).coerceIn(1.0f, 2.5f), join = StrokeJoin.Round)
            )

            // Squircle luminous outer rim
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryAccent,
                        Color.White.copy(alpha = 0.75f),
                        secondaryAccent
                    ),
                    start = coreTopLeft,
                    end = Offset(coreTopLeft.x + coreSide, coreTopLeft.y + coreSide)
                ),
                topLeft = coreTopLeft,
                size = Size(coreSide, coreSide),
                cornerRadius = CornerRadius(coreCorner, coreCorner),
                style = Stroke(width = (minDim * 0.032f).coerceIn(1.2f, 2.8f))
            )

            // 4. Dual-Tone FlashMind Lightning Bolt
            val bw = coreSide * 0.34f * (if (showHudBrackets) 0.96f + (effectivePulse - 1f) * 0.35f else 1f)
            val bh = coreSide * 0.56f * (if (showHudBrackets) 0.96f + (effectivePulse - 1f) * 0.35f else 1f)
            val boltPath = Path().apply {
                moveTo(center.x + bw * 0.26f, center.y - bh * 0.50f)
                lineTo(center.x - bw * 0.54f, center.y + bh * 0.05f)
                lineTo(center.x - bw * 0.04f, center.y + bh * 0.05f)
                lineTo(center.x - bw * 0.28f, center.y + bh * 0.50f)
                lineTo(center.x + bw * 0.54f, center.y - bh * 0.06f)
                lineTo(center.x + bw * 0.06f, center.y - bh * 0.06f)
                close()
            }
            drawPath(
                path = boltPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF4B8),
                        primaryAccent,
                        secondaryAccent
                    ),
                    start = Offset(center.x - bw * 0.5f, center.y - bh * 0.5f),
                    end = Offset(center.x + bw * 0.5f, center.y + bh * 0.5f)
                )
            )
            drawPath(
                path = boltPath,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = (minDim * 0.018f).coerceIn(0.8f, 1.8f), join = StrokeJoin.Round)
            )

            // 5. Optional corner prism accents for hero displays
            if (showHudBrackets) {
                rotate(degrees = 0f, pivot = center) {
                    val bracketLen = minDim * 0.12f
                    val bStroke = (minDim * 0.022f).coerceIn(1.4f, 2.8f)
                    val pad = 3f
                    val cTop = primaryAccent.copy(alpha = 0.72f)
                    val cBot = secondaryAccent.copy(alpha = 0.72f)
                    drawLine(cTop, Offset(pad, pad), Offset(pad + bracketLen, pad), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cTop, Offset(pad, pad), Offset(pad, pad + bracketLen), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cTop, Offset(w - pad, pad), Offset(w - pad - bracketLen, pad), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cTop, Offset(w - pad, pad), Offset(w - pad, pad + bracketLen), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cBot, Offset(pad, h - pad), Offset(pad + bracketLen, h - pad), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cBot, Offset(pad, h - pad), Offset(pad, h - pad - bracketLen), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cBot, Offset(w - pad, h - pad), Offset(w - pad - bracketLen, h - pad), strokeWidth = bStroke, cap = StrokeCap.Round)
                    drawLine(cBot, Offset(w - pad, h - pad), Offset(w - pad, h - pad - bracketLen), strokeWidth = bStroke, cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun FuturisticTelemetryPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    pulsing: Boolean = true
) {
    val reduceMotion = LocalReduceMotionBackdrop.current
    val inf = rememberInfiniteTransition(label = "telemetry_pill")
    val dotAlpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "telemetry_dot"
    )
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = CircleShape,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (!pulsing || reduceMotion) 1f else dotAlpha))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
