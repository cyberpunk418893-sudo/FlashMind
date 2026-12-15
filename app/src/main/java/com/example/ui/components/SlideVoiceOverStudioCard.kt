package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SlideVoiceOverManager
import com.example.model.AudioSyncProgress
import com.example.model.DeckAudioPlaybackState
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.VoiceOverSource
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.TextSecondaryDark
import java.util.Locale

@Composable
fun SlideVoiceOverStudioCard(
    deck: PresentationDeck,
    activeIndex: Int,
    activeSlide: SlideItem,
    recordingSlideIndex: Int?,
    recordingElapsedSec: Int,
    audioSyncProgress: AudioSyncProgress,
    playbackState: DeckAudioPlaybackState,
    onStartRecord: (Int) -> Unit,
    onStopRecord: (Int) -> Unit,
    onDeleteVoiceOver: (Int) -> Unit,
    onGenerateSyncedAudio: () -> Unit,
    onPlayDeckSynced: (Int, VoiceOverSource) -> Unit,
    onPlaySingleSlide: (Int, VoiceOverSource) -> Unit,
    onTogglePause: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onSwitchSource: (VoiceOverSource, Int) -> Unit,
    onStopPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var micPermissionDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) {
            onStartRecord(activeIndex)
        }
    }

    val isRecordingThisSlide = recordingSlideIndex == activeIndex
    val isRecordingAny = recordingSlideIndex != null
    val recordedCount = deck.slides.count { it.hasUserVoiceOver() }
    val syncedCount = deck.slides.count { it.hasAiSyncedAudio() }
    val anyAudioAvailable = deck.slides.any { it.hasAnyVoiceAudio() }
    val isPlayingThisDeck = playbackState.deckId == deck.id && playbackState.isPlaying
    val isDeckPlayerLoaded = playbackState.deckId == deck.id && playbackState.durationMs > 0L

    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val recAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "rec_alpha"
    )

    Card(
        colors = AyzenixDefaults.cardColors(),
        border = AyzenixDefaults.subtleBorder(if (isRecordingThisSlide) 0.9f else 0.65f),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .testTag("voiceover_studio_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Studio Header & Coverage Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Voice-Over & Synced Audio Studio",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Slide ${activeIndex + 1} • $recordedCount/${deck.slides.size} recorded • $syncedCount/${deck.slides.size} AI synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            }

            if (micPermissionDenied) {
                Surface(
                    color = NeonCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Microphone permission is required to record per-slide voice-overs. Tap Record again to allow access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Per-Slide Recorder Panel
            Surface(
                color = CyberVoid.copy(alpha = 0.72f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isRecordingThisSlide) NeonCrimson else CyberBorder
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slide ${activeIndex + 1} Voice-Over",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            val subStatus = when {
                                isRecordingThisSlide -> {
                                    val m = recordingElapsedSec / 60
                                    val s = recordingElapsedSec % 60
                                    "Recording live... ${String.format(Locale.US, "%02d:%02d", m, s)}"
                                }
                                activeSlide.hasUserVoiceOver() -> {
                                    "Recorded clip ready (${SlideVoiceOverManager.formatDurationMs(activeSlide.voiceOverDurationMs)})"
                                }
                                else -> "Tap Record to narrate Slide ${activeIndex + 1} in your own voice"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isRecordingThisSlide) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .alpha(recAlpha)
                                            .clip(CircleShape)
                                            .background(NeonCrimson)
                                    )
                                }
                                Text(
                                    text = subStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isRecordingThisSlide) NeonCrimson else TextSecondaryDark
                                )
                            }
                        }

                        if (activeSlide.hasUserVoiceOver() && !isRecordingAny) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        onPlaySingleSlide(activeIndex, VoiceOverSource.USER_RECORDING)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("preview_slide_voiceover_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview slide voice-over",
                                        tint = NeonCyan
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteVoiceOver(activeIndex) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_slide_voiceover_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete slide voice-over",
                                        tint = NeonCrimson
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRecordingThisSlide) {
                                    onStopRecord(activeIndex)
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        micPermissionDenied = false
                                        onStartRecord(activeIndex)
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            enabled = (!isRecordingAny || isRecordingThisSlide) && !audioSyncProgress.isProcessing,
                            colors = if (isRecordingThisSlide) {
                                ButtonDefaults.buttonColors(containerColor = NeonCrimson, contentColor = Color.White)
                            } else {
                                AyzenixDefaults.primaryCtaColors()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("record_slide_voiceover_button")
                        ) {
                            Icon(
                                imageVector = if (isRecordingThisSlide) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isRecordingThisSlide -> "Stop & Save"
                                    activeSlide.hasUserVoiceOver() -> "Re-Record"
                                    else -> "Record Voice-Over"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onGenerateSyncedAudio,
                            enabled = !isRecordingAny && !audioSyncProgress.isProcessing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = CyberVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generate_synced_audio_button")
                        ) {
                            if (audioSyncProgress.isProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CyberVoid
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sync ${audioSyncProgress.currentSlide}/${audioSyncProgress.totalSlides}",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (syncedCount > 0) "Re-Sync AI Audio" else "AI Sync Audio",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = audioSyncProgress.isProcessing) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val total = audioSyncProgress.totalSlides.coerceAtLeast(1)
                            val frac = (audioSyncProgress.currentSlide.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { frac },
                                color = EmeraldAccent,
                                trackColor = CyberBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = audioSyncProgress.statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent
                            )
                        }
                    }
                }
            }

            // Synchronized Presentation Playback Bar
            if (anyAudioAvailable) {
                Surface(
                    color = CyberVoid.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("synced_playback_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Synchronized Deck Playback",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VoiceOverSource.entries.forEach { src ->
                                    val selected = playbackState.source == src
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSwitchSource(src, activeIndex) },
                                        label = { Text(src.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                            selectedLabelColor = NeonCyan
                                        ),
                                        modifier = Modifier.testTag("audio_source_chip_${src.name}")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isDeckPlayerLoaded) {
                                        onTogglePause(activeIndex)
                                    } else {
                                        onPlayDeckSynced(activeIndex, playbackState.source)
                                    }
                                },
                                colors = AyzenixDefaults.primaryCtaColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("play_synced_presentation_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThisDeck) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isPlayingThisDeck -> "Pause Synced Show"
                                        isDeckPlayerLoaded -> "Resume Synced Show"
                                        else -> "Play Synced Show"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isDeckPlayerLoaded) {
                                OutlinedButton(
                                    onClick = onStopPlayback,
                                    border = BorderStroke(1.dp, CyberBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("stop_synced_playback_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop playback", tint = NeonCrimson)
                                }
                            }
                        }

                        if (isDeckPlayerLoaded) {
                            val dur = playbackState.durationMs.coerceAtLeast(1L)
                            val pos = playbackState.positionMs.coerceIn(0L, dur)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Slider(
                                    value = pos.toFloat(),
                                    onValueChange = { onSeekTo(it.toLong()) },
                                    valueRange = 0f..dur.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = NeonCyan,
                                        activeTrackColor = NeonCyan,
                                        inactiveTrackColor = CyberBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("synced_audio_seek_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Slide ${playbackState.currentSlideIndex + 1} • ${SlideVoiceOverManager.formatDurationMs(pos)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                    Text(
                                        text = SlideVoiceOverManager.formatDurationMs(dur),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                }
                            }

                            if (playbackState.activeCaption.isNotBlank()) {
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("synced_live_caption_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Subtitles,
                                            contentDescription = null,
                                            tint = StudioAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = playbackState.activeCaption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        } else if (activeSlide.syncedTranscript.isNotBlank()) {
                            Text(
                                text = "AI Synced Script: ${activeSlide.syncedTranscript}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
