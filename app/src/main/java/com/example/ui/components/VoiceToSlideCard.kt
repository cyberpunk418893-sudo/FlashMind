package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AudioRecorderHelper
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import java.io.File

private const val MAX_VOICE_SECONDS = 30

@Composable
fun VoiceToSlideCard(
    isBusy: Boolean,
    onVoiceCaptured: (File) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember(context) { AudioRecorderHelper(context) }

    var isRecording by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var recordedFile by remember { mutableStateOf<File?>(null) }

    DisposableEffect(Unit) {
        onDispose { recorder.stopSilently() }
    }

    fun startCapture() {
        runCatching {
            recordedFile?.let { runCatching { it.delete() } }
            recordedFile = null
            recorder.startRecording()
            elapsedSeconds = 0
            isRecording = true
        }.onFailure { err ->
            isRecording = false
            onError(err.localizedMessage ?: "Microphone unavailable on this device.")
        }
    }

    fun stopCaptureAndSubmit(autoBuild: Boolean) {
        if (!isRecording) return
        val file = recorder.stopRecording()
        isRecording = false
        if (file == null) {
            onError("Recording was too short. Hold and speak for at least 2 seconds.")
            return
        }
        recordedFile = file
        if (autoBuild) {
            onVoiceCaptured(file)
            recordedFile = null
        }
    }

    // Hard 30-second countdown cap that auto-converts when finished
    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            elapsedSeconds++
            if (elapsedSeconds >= MAX_VOICE_SECONDS) {
                stopCaptureAndSubmit(autoBuild = true)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCapture()
        } else {
            onError("Microphone permission is needed for Voice-to-Slide Instant Builder.")
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (isRecording) NeonCrimson else NeonCyan.copy(alpha = 0.55f),
        label = "voice_border_color"
    )

    Card(
        colors = AyzenixDefaults.cardColors(),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, borderColor),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_to_slide_card")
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (isRecording) listOf(NeonCrimson, NeonCrimson.copy(alpha = 0.7f))
                                    else listOf(NeonCyan.copy(alpha = 0.25f), NeonCrimson.copy(alpha = 0.25f))
                                )
                            )
                            .border(1.dp, borderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Voice to Slide microphone",
                            tint = if (isRecording) Color.White else NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Voice-to-Slide Instant Builder",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isRecording) {
                                "Listening... speak your topic in Hindi, Hinglish, or English"
                            } else {
                                "Explain your topic in up to 30s & build a complete slide deck"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }

                if (isRecording) {
                    Surface(
                        color = NeonCrimson.copy(alpha = 0.2f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = NeonCrimson,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${MAX_VOICE_SECONDS - elapsedSeconds}s",
                                color = NeonCrimson,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isRecording) {
                LinearProgressIndicator(
                    progress = { (elapsedSeconds.toFloat() / MAX_VOICE_SECONDS).coerceIn(0.03f, 1f) },
                    color = NeonCrimson,
                    trackColor = CyberBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            Button(
                onClick = {
                    if (isRecording) {
                        stopCaptureAndSubmit(autoBuild = true)
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            startCapture()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                enabled = !isBusy,
                colors = if (isRecording) AyzenixDefaults.crimsonCtaColors() else AyzenixDefaults.primaryCtaColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("voice_record_button")
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.AutoAwesome else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRecording) {
                        "Stop & Auto-Build Slides Now (${elapsedSeconds}s)"
                    } else {
                        "Record 30s Voice Pitch -> Full Deck"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
