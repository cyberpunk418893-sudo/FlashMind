package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAyzenixGlassMood
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QuantumNeuralHologramOverlay(
    modifier: Modifier = Modifier,
    statusText: String = "AI NEURAL SYNC // 2056 QUANTUM MATRIX ACTIVE"
) {
    val mood = LocalAyzenixGlassMood.current
    val inf = rememberInfiniteTransition(label = "quantum_hologram")
    val sweepAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hologram_sweep"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopEnd
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f || size.minDimension <= 2f) return@Canvas
            val center = Offset(w * 0.5f, h * 0.42f)
            val radius = (minOf(w, h) * 0.36f).coerceAtLeast(1f)

            // Concentric radar grid rings
            val ringColor = mood.accentPrimary.copy(alpha = 0.12f)
            drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(width = 1f))
            drawCircle(color = ringColor, radius = radius * 0.66f, center = center, style = Stroke(width = 1f))
            drawCircle(color = ringColor, radius = radius * 0.33f, center = center, style = Stroke(width = 1f))

            // Rotating sweep radar line
            val rad = Math.toRadians(sweepAngle.toDouble())
            val endX = center.x + (cos(rad) * radius).toFloat()
            val endY = center.y + (sin(rad) * radius).toFloat()
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(mood.accentPrimary.copy(alpha = 0.55f), Color.Transparent),
                    start = center,
                    end = Offset(endX, endY)
                ),
                start = center,
                end = Offset(endX, endY),
                strokeWidth = 2.dp.toPx()
            )
        }

        Surface(
            color = mood.backdropBaseStart.copy(alpha = 0.82f),
            shape = MaterialTheme.shapes.small,
            border = androidx.compose.foundation.BorderStroke(1.dp, mood.accentPrimary.copy(alpha = 0.4f)),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                ),
                color = mood.accentPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
