package com.example.ui.components

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeckAudioPlaybackState
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.VoiceOverSource
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class LaserPointerBeam(val label: String, val color: Color) {
    CYAN("Cyan", NeonCyan),
    CRIMSON("Crimson", NeonCrimson),
    GOLD("Gold", StudioAmber)
}

/**
 * Interactive Stage Presenter HUD featuring:
 * - Touch-tracked Neon Laser Pointer on any slide
 * - Built-in Android TextToSpeech Voice Auto-Presenter with auto-advance
 * - Scrollable Speaker Teleprompter Drawer + Live Stage Pace Timer
 */
@Composable
fun SmartStagePresenterOverlay(
    deck: PresentationDeck,
    slides: List<SlideItem>,
    initialPage: Int,
    playbackState: DeckAudioPlaybackState = DeckAudioPlaybackState(),
    onPlaySyncedDeck: ((Int, VoiceOverSource) -> Unit)? = null,
    onStopSyncedDeck: (() -> Unit)? = null,
    onExit: () -> Unit
) {
    val hasSyncedTracks = remember(slides) { slides.any { it.hasAnyVoiceAudio() } } && onPlaySyncedDeck != null
    BackHandler {
        onStopSyncedDeck?.invoke()
        onExit()
    }

    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, (slides.size - 1).coerceAtLeast(0)), pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    var laserEnabled by remember { mutableStateOf(true) }
    var laserBeam by remember { mutableStateOf(LaserPointerBeam.CYAN) }
    var laserPoint by remember { mutableStateOf<Offset?>(null) }

    var showTeleprompter by remember { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    var isVoiceNarrationOn by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    // Live stage stopwatch
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    // Initialize TextToSpeech cleanly with lifecycle disposal
    DisposableEffect(context) {
        lateinit var instance: TextToSpeech
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance.language = Locale.US
                ttsReady = true
            }
        }
        instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                val pageIdx = utteranceId?.removePrefix("slide_")?.toIntOrNull() ?: return
                scope.launch {
                    if (isVoiceNarrationOn && pageIdx == pagerState.currentPage && pageIdx < slides.lastIndex) {
                        pagerState.animateScrollToPage(pageIdx + 1)
                    } else if (pageIdx >= slides.lastIndex) {
                        isVoiceNarrationOn = false
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        ttsEngine = instance
        onDispose {
            runCatching {
                instance.stop()
                instance.shutdown()
            }
        }
    }

    val isSyncedAudioActive = hasSyncedTracks && playbackState.deckId == deck.id && playbackState.isPlaying

    // Auto-advance fullscreen stage page in lockstep with synchronized voice-over playback
    LaunchedEffect(playbackState.deckId, playbackState.currentSlideIndex, playbackState.isPlaying) {
        if (hasSyncedTracks && playbackState.deckId == deck.id && playbackState.isPlaying) {
            val target = playbackState.currentSlideIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    // Trigger TTS fallback narration only when synced tracks are not in use
    LaunchedEffect(isVoiceNarrationOn, pagerState.currentPage, ttsReady, hasSyncedTracks) {
        val engine = ttsEngine ?: return@LaunchedEffect
        if (hasSyncedTracks || !isVoiceNarrationOn || !ttsReady) {
            engine.stop()
            return@LaunchedEffect
        }
        val currentSlide = slides.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        val speechScript = buildString {
            append(currentSlide.title)
            append(". ")
            if (currentSlide.speakerNotes.isNotBlank()) {
                append(currentSlide.speakerNotes)
            } else {
                if (currentSlide.subtitle.isNotBlank()) {
                    append(currentSlide.subtitle).append(". ")
                }
                currentSlide.bullets.take(4).forEach { bullet ->
                    append(bullet).append(". ")
                }
            }
        }
        engine.speak(speechScript, TextToSpeech.QUEUE_FLUSH, null, "slide_${pagerState.currentPage}")
    }

    val activeSlide = slides.getOrNull(pagerState.currentPage)
    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val formattedTimer = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightInk)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("smart_stage_presenter_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Stage HUD Bar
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
                        color = CyberCard,
                        border = BorderStroke(1.dp, CyberBorder),
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = formattedTimer,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(color = Color.White.copy(alpha = 0.14f), shape = CircleShape) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${slides.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        isVoiceNarrationOn = false
                        onStopSyncedDeck?.invoke()
                        onExit()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("exit_stage_presenter_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit presenter mode", tint = Color.White)
                }
            }

            // Stage Quick Tools (Laser Beam + AI Voice Presenter + Teleprompter)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = laserEnabled,
                    onClick = {
                        laserEnabled = !laserEnabled
                        if (!laserEnabled) laserPoint = null
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            tint = laserBeam.color,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text("Laser", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = laserBeam.color.copy(alpha = 0.2f),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("stage_laser_toggle")
                )
                if (laserEnabled) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val all = LaserPointerBeam.entries
                            laserBeam = all[(laserBeam.ordinal + 1) % all.size]
                        },
                        label = { Text(laserBeam.label, maxLines = 1) }
                    )
                }
                val voiceToggleActive = if (hasSyncedTracks) isSyncedAudioActive else isVoiceNarrationOn
                FilterChip(
                    selected = voiceToggleActive,
                    onClick = {
                        if (hasSyncedTracks) {
                            if (isSyncedAudioActive) {
                                onStopSyncedDeck?.invoke()
                            } else {
                                onPlaySyncedDeck?.invoke(pagerState.currentPage, playbackState.source)
                            }
                        } else if (ttsReady) {
                            isVoiceNarrationOn = !isVoiceNarrationOn
                        }
                    },
                    enabled = hasSyncedTracks || ttsReady,
                    leadingIcon = {
                        Icon(
                            if (voiceToggleActive) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = when {
                                voiceToggleActive -> "Stop Audio"
                                hasSyncedTracks -> "Synced Audio"
                                else -> "Voice Present"
                            },
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAccent.copy(alpha = 0.22f),
                        selectedLabelColor = EmeraldAccent
                    ),
                    modifier = Modifier.testTag("stage_voice_toggle")
                )
                FilterChip(
                    selected = showTeleprompter,
                    onClick = { showTeleprompter = !showTeleprompter },
                    leadingIcon = {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text("Notes", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan
                    ),
                    modifier = Modifier.testTag("stage_teleprompter_toggle")
                )
            }

            // Center Interactive Slide Stage + Live Touch Laser Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(laserEnabled) {
                        if (!laserEnabled) return@pointerInput
                        detectDragGestures(
                            onDragStart = { pos -> laserPoint = pos },
                            onDrag = { change, _ ->
                                change.consume()
                                laserPoint = change.position
                            },
                            onDragEnd = { },
                            onDragCancel = { laserPoint = null }
                        )
                    }
                    .pointerInput(laserEnabled) {
                        if (!laserEnabled) return@pointerInput
                        detectTapGestures { pos ->
                            laserPoint = pos
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val activeHighlight = if (isSyncedAudioActive && page == playbackState.currentSlideIndex) {
                        playbackState.highlightedBulletIndex
                    } else null
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SlideCardCanvas(
                            deck = deck,
                            slide = slides[page],
                            totalSlides = slides.size,
                            highlightedBulletIndex = activeHighlight
                        )
                    }
                }

                // Glowing Laser Pointer Beam overlay
                val beamPos = laserPoint
                if (laserEnabled && beamPos != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (size.minDimension <= 1f) return@Canvas
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    laserBeam.color.copy(alpha = 0.85f),
                                    laserBeam.color.copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                center = beamPos,
                                radius = 56f
                            ),
                            radius = 56f,
                            center = beamPos
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 10f,
                            center = beamPos
                        )
                        drawCircle(
                            color = laserBeam.color,
                            radius = 16f,
                            center = beamPos,
                            alpha = 0.75f
                        )
                    }
                }
            }

            // Teleprompter HUD Drawer
            AnimatedVisibility(visible = showTeleprompter && activeSlide != null) {
                if (activeSlide != null) {
                    Surface(
                        color = CyberVoid.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("stage_teleprompter_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .height(108.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Teleprompter Cue • Slide ${activeSlide.slideNumber}" +
                                        if (laserEnabled) " (Touch slide for Laser)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (isSyncedAudioActive && playbackState.activeCaption.isNotBlank()) {
                                    playbackState.activeCaption
                                } else {
                                    activeSlide.syncedTranscript.ifBlank {
                                        activeSlide.speakerNotes.ifBlank {
                                            activeSlide.bullets.joinToString(" • ").ifBlank { activeSlide.title }
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bottom Stage Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
            ) {
                OutlinedButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous slide", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Prev", color = Color.White)
                }
                Button(
                    onClick = {
                        if (pagerState.currentPage < slides.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < slides.lastIndex,
                    colors = AyzenixDefaults.primaryCtaColors(),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next slide")
                }
            }
        }
    }
}
