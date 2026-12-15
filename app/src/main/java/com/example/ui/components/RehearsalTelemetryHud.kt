package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PresentationDeck
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun RehearsalTelemetryHud(
    deck: PresentationDeck,
    currentSlideIndex: Int,
    onDismiss: () -> Unit
) {
    val mood = LocalAyzenixGlassMood.current
    var isLivePracticing by rememberSaveable { mutableStateOf(false) }
    var elapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var liveWpm by rememberSaveable { mutableIntStateOf(138) }
    var fillerCount by rememberSaveable { mutableIntStateOf(2) }
    var confidenceScore by rememberSaveable { mutableIntStateOf(92) }
    var simulatedEnergy by rememberSaveable { mutableIntStateOf(86) }

    LaunchedEffect(isLivePracticing) {
        if (isLivePracticing) {
            while (true) {
                delay(1000L)
                elapsedSec += 1
                if (elapsedSec % 4 == 0) {
                    liveWpm = (130 + Random.nextInt(-12, 16)).coerceIn(95, 175)
                    confidenceScore = (confidenceScore + Random.nextInt(-2, 3)).coerceIn(75, 99)
                    simulatedEnergy = (simulatedEnergy + Random.nextInt(-3, 4)).coerceIn(70, 98)
                }
                if (elapsedSec % 9 == 0 && Random.nextBoolean()) {
                    fillerCount += 1
                }
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "hud_audio")
    val waveScale by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_wave"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF040916).copy(alpha = 0.98f),
            modifier = Modifier
                .fillMaxSize()
                .testTag("rehearsal_hud_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // HUD Top Status Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xFF091426),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.70f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "2036 BIOMETRIC & SPEECH TELEMETRY HUD",
                                fontFamily = SpaceGroteskFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonCyan
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("rehearsal_hud_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close HUD", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Live Session Card
                    Surface(
                        color = Color(0xFF070E20),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (isLivePracticing) NeonCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isLivePracticing) "Rehearsal Active 🔴" else "Rehearsal Standby",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isLivePracticing) NeonCyan else Color.White
                                    )
                                    Text(
                                        text = "${deck.topic} • Slide ${currentSlideIndex + 1} of ${deck.slides.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark
                                    )
                                }
                                Surface(
                                    color = if (isLivePracticing) EmeraldAccent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, if (isLivePracticing) EmeraldAccent else Color.White.copy(alpha = 0.2f))
                                ) {
                                    val mm = elapsedSec / 60
                                    val ss = elapsedSec % 60
                                    Text(
                                        text = String.format("%02d:%02d", mm, ss),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isLivePracticing) EmeraldAccent else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Dynamic Live Audio Waveform Spectrogram
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(0.4f, 0.7f, 0.9f, 0.5f, 0.8f, 1.0f, 0.6f, 0.85f, 0.7f, 0.45f, 0.9f, 0.65f, 0.35f, 0.75f, 0.95f, 0.5f, 0.8f).forEachIndexed { i, baseH ->
                                        val barHeight = if (isLivePracticing) {
                                            (baseH * waveScale * 38f).coerceIn(4f, 40f)
                                        } else 6f
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(barHeight.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (isLivePracticing) NeonCyan else Color.White.copy(alpha = 0.15f))
                                        )
                                    }
                                }
                            }

                            // Live Practice Action Button
                            Button(
                                onClick = {
                                    if (isLivePracticing) {
                                        isLivePracticing = false
                                    } else {
                                        elapsedSec = 0
                                        isLivePracticing = true
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLivePracticing) NeonCrimson else mood.accentPrimary,
                                    contentColor = CyberVoid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (isLivePracticing) "rehearsal_stop_practice_button" else "rehearsal_start_practice_button")
                            ) {
                                Icon(
                                    imageVector = if (isLivePracticing) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isLivePracticing) "Stop Practice & Finalize Telemetry" else "Start Live Speech Telemetry",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = PlusJakartaSansFontFamily
                                )
                            }
                        }
                    }

                    // 4-Telemetry Gauge Matrix
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HudMetricPill(
                            title = "Pacing Rate",
                            value = "$liveWpm WPM",
                            status = when {
                                liveWpm in 125..155 -> "Optimal Pace"
                                liveWpm > 155 -> "Slightly Fast"
                                else -> "Slightly Slow"
                            },
                            accent = if (liveWpm in 120..160) EmeraldAccent else StarAmber,
                            modifier = Modifier.weight(1f)
                        )
                        HudMetricPill(
                            title = "Filler Words",
                            value = "$fillerCount Caught",
                            status = if (fillerCount < 4) "Excellent Flow" else "Watch Pauses",
                            accent = if (fillerCount < 4) NeonCyan else NeonCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HudMetricPill(
                            title = "Pitch Confidence",
                            value = "$confidenceScore%",
                            status = "Neural Voice Mod",
                            accent = HackerMatrixGreen,
                            modifier = Modifier.weight(1f)
                        )
                        HudMetricPill(
                            title = "Vocal Energy",
                            value = "$simulatedEnergy%",
                            status = "Dynamic Projection",
                            accent = mood.accentSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 2036 Neural Audience Attention Predictor Card
                    Surface(
                        color = Color(0xFF09162A),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.40f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Audience Attention Model",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "94% Peak Projected",
                                    fontFamily = SpaceGroteskFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { 0.94f },
                                color = EmeraldAccent,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "Your pacing and slide clarity on '${deck.slides.getOrNull(currentSlideIndex)?.title ?: "current slide"}' aligns with high retention patterns. Maintain strong voice modulation during key conclusions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMetricPill(
    title: String,
    value: String,
    status: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF081224),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
