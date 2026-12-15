package com.example.ui.screens.tools

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.LiveTranscriptLine
import com.example.model.LiveVoiceOption
import com.example.model.LiveVoiceUiState
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.util.AiResponseFormatter

@Composable
fun LiveVoicePanel(
    liveState: LiveVoiceUiState,
    selectedVoice: LiveVoiceOption,
    transcripts: List<LiveTranscriptLine>,
    onSelectVoice: (LiveVoiceOption) -> Unit,
    onStartLive: () -> Unit,
    onStopLive: () -> Unit
) {
    val context = LocalContext.current
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                permissionDeniedMsg = null
                onStartLive()
            } else {
                permissionDeniedMsg = "Microphone permission is required for real-time voice conversations."
            }
        }
    )

    LaunchedEffect(transcripts.size, transcripts.lastOrNull()?.text?.length) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    val isActive = liveState == LiveVoiceUiState.Active
    val isConnecting = liveState == LiveVoiceUiState.Connecting

    val pulseTransition = rememberInfiniteTransition(label = "live_orb_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.16f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "AYZENIX Live Voice Conversation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Speak naturally in real time with bidirectional low-latency audio streaming.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveVoiceOption.entries.forEach { voice ->
                        FilterChip(
                            selected = selectedVoice == voice,
                            onClick = { if (!isActive && !isConnecting) onSelectVoice(voice) },
                            enabled = !isActive && !isConnecting,
                            label = { Text(voice.label) }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                if (isActive) {
                                    listOf(NeonCyan.copy(alpha = 0.45f), NeonCrimson.copy(alpha = 0.25f))
                                } else {
                                    listOf(NeonCyan.copy(alpha = 0.18f), Color.Transparent)
                                }
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(NeonCyan, NeonCrimson)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isConnecting -> CircularProgressIndicator(color = NeonCyan)
                        isActive -> Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Live voice active",
                            tint = NeonCyan,
                            modifier = Modifier.size(44.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Start voice conversation",
                            tint = NeonCyan,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isActive || isConnecting) {
                            onStopLive()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                permissionDeniedMsg = null
                                onStartLive()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive || isConnecting) NeonCrimson else NeonCyan,
                        contentColor = if (isActive || isConnecting) Color.White else Color(0xFF05070D)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("live_voice_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isActive || isConnecting) Icons.Rounded.CallEnd else Icons.Rounded.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isConnecting -> "Connecting..."
                            isActive -> "End Live Conversation"
                            else -> "Start Voice Conversation"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                permissionDeniedMsg?.let { msg ->
                    Text(text = msg, color = NeonCrimson, style = MaterialTheme.typography.bodySmall)
                }

                if (liveState is LiveVoiceUiState.Error) {
                    AyzenixQuotaErrorBanner(message = liveState.message)
                }
            }
        }

        // Live conversation transcript feed
        Text(
            text = "Live Transcript",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(transcripts, key = { it.id }) { line ->
                Surface(
                    color = if (line.isUser) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = line.speaker,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (line.isUser) NeonCyan else NeonCrimson
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val cleanTranscript = remember(line.text) {
                            AiResponseFormatter.formatProfessionalPlainText(line.text)
                        }
                        Text(
                            text = cleanTranscript,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
