package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.PlasmaViolet
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AyzenixVoiceOrbDialog(
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val mood = LocalAyzenixGlassMood.current
    var spokenDraft by rememberSaveable { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tap the glowing orb to speak") }
    var rmsDb by remember { mutableFloatStateOf(0f) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    fun startSpeechCapture() {
        if (recognizer == null) {
            isListening = false
            statusText = "Voice recognition unavailable — type or pick a quick prompt"
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching {
            recognizer.startListening(intent)
            isListening = true
            statusText = "Listening... Speak clearly"
        }.onFailure {
            isListening = false
            statusText = "Tap orb to retry or type below"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechCapture()
        } else {
            isListening = false
            statusText = "Mic permission denied — use quick prompts or type below"
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusText = "Listening... Speak now"
                }

                override fun onBeginningOfSpeech() {
                    statusText = "Hearing your voice..."
                }

                override fun onRmsChanged(rmsdB: Float) {
                    rmsDb = rmsdB.coerceIn(0f, 12f)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    isListening = false
                    statusText = "Processing voice..."
                }

                override fun onError(error: Int) {
                    isListening = false
                    rmsDb = 0f
                    statusText = "Tap orb to speak again, or type below"
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    rmsDb = 0f
                    val match = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!match.isNullOrBlank()) {
                        spokenDraft = match
                        onSendMessage(match)
                        onDismiss()
                    } else {
                        statusText = "Didn't catch that — tap orb to try again"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        spokenDraft = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    LaunchedEffect(Unit) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startSpeechCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val infinite = rememberInfiniteTransition(label = "voice_orb_infinite")
    val pulseAnim by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val rotationAnim by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberVoid.copy(alpha = 0.94f))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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
                        Surface(
                            color = mood.accentPrimary.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = mood.accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "Blue Pulse Voice Orb",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_voice_orb_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Voice Orb",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Interactive Glowing Voice Orb
                val voiceBoost = 1f + (rmsDb / 40f)
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isListening) {
                                runCatching { recognizer?.stopListening() }
                                isListening = false
                                statusText = "Tap orb to speak again"
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startSpeechCapture()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("voice_orb_interactive_sphere"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (size.width <= 2f || size.height <= 2f || size.minDimension <= 2f) return@Canvas
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val baseRadius = ((size.minDimension / 2.2f) * pulseAnim * voiceBoost).coerceAtLeast(2f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    mood.accentPrimary.copy(alpha = if (isListening) 0.44f else 0.24f),
                                    PlasmaViolet.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = baseRadius * 1.15f
                            ),
                            radius = baseRadius * 1.15f,
                            center = center
                        )

                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    mood.accentPrimary,
                                    PlasmaViolet,
                                    NeonCrimson,
                                    mood.accentSecondary,
                                    mood.accentPrimary
                                ),
                                center = center
                            ),
                            radius = baseRadius * 0.84f,
                            center = center,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    mood.accentPrimary,
                                    PlasmaViolet,
                                    CyberVoid
                                ),
                                center = center,
                                radius = baseRadius * 0.58f
                            ),
                            radius = baseRadius * 0.58f,
                            center = center
                        )
                    }

                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = if (isListening) "Listening" else "Tap to listen",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Live audio waveform bars
                Row(
                    modifier = Modifier.height(34.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bars = 16
                    for (i in 0 until bars) {
                        val phaseOffset = i * 0.45f
                        val activeWave = if (isListening) {
                            (0.28f + 0.72f * abs(sin((rotationAnim * 0.06f) + phaseOffset))).coerceIn(0.22f, 1f)
                        } else {
                            0.22f
                        }
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(30.dp * activeWave)
                                .background(
                                    brush = Brush.verticalGradient(
                                        listOf(mood.accentPrimary, PlasmaViolet)
                                    ),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val suggestions = listOf(
                        "Explain Quantum Computing",
                        "Generate a Cyberpunk Slide Topic",
                        "Create Study Flashcards",
                        "Summarize Key Concepts"
                    )
                    suggestions.forEach { suggestion ->
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSendMessage(suggestion)
                                    onDismiss()
                                }
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = spokenDraft,
                        onValueChange = { spokenDraft = it },
                        placeholder = { Text("Voice transcript or type here...") },
                        maxLines = 2,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_orb_text_input")
                    )
                    Surface(
                        color = if (spokenDraft.isNotBlank()) mood.accentPrimary else Color.White.copy(alpha = 0.15f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = spokenDraft.isNotBlank()) {
                                val text = spokenDraft.trim()
                                spokenDraft = ""
                                onSendMessage(text)
                                onDismiss()
                            }
                            .testTag("voice_orb_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send voice message",
                                tint = if (spokenDraft.isNotBlank()) CyberVoid else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
