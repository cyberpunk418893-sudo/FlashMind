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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PresentationTone
import com.example.model.SlideThemeId
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuantumMindStreamDialog(
    onDismiss: () -> Unit,
    onSynthesized: (
        topic: String,
        theme: SlideThemeId,
        slideCount: Int,
        tone: PresentationTone
    ) -> Unit
) {
    val mood = LocalAyzenixGlassMood.current
    var spokenThoughts by rememberSaveable { mutableStateOf("") }
    var isListening by rememberSaveable { mutableStateOf(false) }
    var streamStep by rememberSaveable { mutableIntStateOf(0) }

    val promptPresets = listOf(
        "Quantum computing error correction with neutral atoms",
        "AI in cardiology: early arrhythmia detection using ECG",
        "Mars habitat architecture & closed-loop life support",
        "Zero Trust cloud cybersecurity architecture for banks"
    )

    LaunchedEffect(isListening) {
        if (isListening) {
            val sampleFragments = listOf(
                "Analyzing neural thought stream...",
                "Synthesizing structured presentation outline...",
                "Autonomous Martian Drone Exploration & Lunar Habitats",
                "ISRO Chandrayaan Next-Gen Deep Space Architecture"
            )
            while (isListening) {
                delay(1200L)
                streamStep = (streamStep + 1) % sampleFragments.size
                if (spokenThoughts.isBlank() || spokenThoughts == sampleFragments.getOrNull(streamStep - 1)) {
                    spokenThoughts = sampleFragments[streamStep]
                }
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "mind_stream_pulse")
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF040815).copy(alpha = 0.98f),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(listOf(NeonCyan, StarAmber, NeonCyan))
            ),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
                .testTag("quantum_mind_stream_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.20f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.70f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Quantum Mind-Stream",
                                fontFamily = SpaceGroteskFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "2036 Continuous Speech-to-Deck AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("mind_stream_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Audio Wave Visualizer Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF061022))
                        .border(
                            1.dp,
                            if (isListening) NeonCyan.copy(alpha = pulseGlow) else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { isListening = !isListening }
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(10, 18, 28, 14, 32, 22, 36, 26, 16, 30, 20, 12).forEach { baseH ->
                                val h = if (isListening) (baseH * pulseGlow).coerceIn(6f, 36f) else 6f
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(h.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isListening) NeonCyan else Color.White.copy(alpha = 0.25f))
                                )
                            }
                        }
                        Text(
                            text = if (isListening) "Listening to your thoughts... Tap to pause" else "Tap Mic to stream voice thoughts",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isListening) NeonCyan else TextSecondaryDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Text Input / Dictated output
                OutlinedTextField(
                    value = spokenThoughts,
                    onValueChange = { spokenThoughts = it },
                    label = { Text("Spoken or Typed Stream of Ideas") },
                    placeholder = { Text("e.g., I want an engineering presentation on Quantum Computing qubits vs classical bits with focus on neutral atoms...") },
                    minLines = 3,
                    maxLines = 4,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mind_stream_input")
                )

                // Quick presets
                Text(
                    text = "Quick 1-Tap Neural Prompts:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    promptPresets.forEach { preset ->
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.clickable { spokenThoughts = preset }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Primary Synthesize Button
                Button(
                    onClick = {
                        val topicClean = spokenThoughts.ifBlank { "Next-Gen Quantum AI Architecture" }
                        onSynthesized(
                            topicClean,
                            SlideThemeId.ROYAL_INDIGO,
                            6,
                            PresentationTone.STUDENT_SEMINAR
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("mind_stream_synthesize_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Synthesize Presentation in a Flash ⚡",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSansFontFamily
                    )
                }
            }
        }
    }
}
