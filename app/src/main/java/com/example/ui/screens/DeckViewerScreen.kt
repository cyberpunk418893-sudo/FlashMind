package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioSyncProgress
import com.example.model.DeckAudioPlaybackState
import com.example.model.DeckStatus
import com.example.model.ExportProgressState
import com.example.model.PresentationDeck
import com.example.model.SlideAiPolishMode
import com.example.model.SlideItem
import com.example.model.SlideThemeId
import com.example.model.VoiceOverSource
import com.example.ui.components.DeckReadinessAndVivaDialog
import com.example.ui.components.ExportFormat
import com.example.ui.components.PresenterTeleprompterDialog
import com.example.ui.components.RehearsalTelemetryHud
import com.example.ui.components.SlideCardCanvas
import com.example.ui.components.SlideExportPreviewDialog
import com.example.ui.components.SlideVoiceOverStudioCard
import com.example.ui.components.SmartStagePresenterOverlay
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarAmber
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGraphite
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckViewerScreen(
    deck: PresentationDeck,
    isAdmin: Boolean,
    isRegeneratingPhoto: Boolean,
    isRestylingTheme: Boolean = false,
    refiningSlideIndex: Int? = null,
    isExporting: Boolean,
    exportProgress: ExportProgressState = ExportProgressState(),
    initialSlideIndex: Int = 0,
    isSavingSession: Boolean = false,
    snackbarHostState: SnackbarHostState,
    recordingSlideIndex: Int? = null,
    recordingElapsedSec: Int = 0,
    audioSyncProgress: AudioSyncProgress = AudioSyncProgress(),
    playbackState: DeckAudioPlaybackState = DeckAudioPlaybackState(),
    onBack: () -> Unit,
    onRegeneratePhoto: (Int) -> Unit,
    onAutoRefineSlide: (Int) -> Unit = {},
    onPolishSlideWithAi: (Int, SlideAiPolishMode) -> Unit = { _, _ -> },
    onUpdateSlide: (Int, SlideItem) -> Unit,
    onSwitchTheme: (SlideThemeId) -> Unit,
    onAiRestyleTheme: ((SlideThemeId) -> Unit)? = null,
    onDownloadPptx: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSharePptx: () -> Unit,
    onSharePdf: () -> Unit,
    onActiveSlideChanged: (Int) -> Unit = {},
    onSaveSessionToResume: (Int) -> Unit = {},
    onStartVoiceRecord: (Int) -> Unit = {},
    onStopVoiceRecord: (Int) -> Unit = {},
    onDeleteVoiceOver: (Int) -> Unit = {},
    onGenerateSyncedAudio: () -> Unit = {},
    onPlayDeckSyncedAudio: (Int, VoiceOverSource) -> Unit = { _, _ -> },
    onPlaySingleSlideAudio: (Int, VoiceOverSource) -> Unit = { _, _ -> },
    onToggleAudioPause: (Int) -> Unit = {},
    onSeekAudioTo: (Long) -> Unit = {},
    onSwitchAudioSource: (VoiceOverSource, Int) -> Unit = { _, _ -> },
    onStopAudioPlayback: () -> Unit = {},
    onResumeDraft: (() -> Unit)? = null
) {
    BackHandler {
        onStopAudioPlayback()
        onBack()
    }

    val slides = deck.slides
    val pagerState = rememberPagerState(
        initialPage = initialSlideIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0)),
        pageCount = { slides.size.coerceAtLeast(1) }
    )
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var isPresentingFullscreen by remember { mutableStateOf(false) }
    var editingSlideIndex by remember { mutableStateOf<Int?>(null) }
    var previewExportFormat by remember { mutableStateOf<ExportFormat?>(null) }
    var showTeleprompterHUD by remember { mutableStateOf(false) }
    var showVivaReadinessDialog by remember { mutableStateOf(false) }
    var isSpatialHologramEnabled by rememberSaveable { mutableStateOf(false) }
    var showRehearsalTelemetryHud by rememberSaveable { mutableStateOf(false) }
    var hasSyncedInitialPage by remember(deck.id) { mutableStateOf(false) }
    // 0 = Edit & AI, 1 = Voice & Sync, 2 = Themes, 3 = Export
    var inspectorTab by rememberSaveable { mutableIntStateOf(0) }

    val isLockedByApproval = deck.id.startsWith("share_") ||
        (!isAdmin && (deck.resolvedStatus() == DeckStatus.APPROVED || deck.resolvedStatus() == DeckStatus.FEATURED))

    LaunchedEffect(deck.id, initialSlideIndex) {
        if (slides.isNotEmpty() && initialSlideIndex > 0) {
            val safeTarget = initialSlideIndex.coerceIn(0, slides.lastIndex)
            if (pagerState.currentPage != safeTarget) {
                pagerState.scrollToPage(safeTarget)
            }
        }
    }

    LaunchedEffect(deck.id, pagerState.settledPage) {
        if (slides.isNotEmpty()) {
            if (!hasSyncedInitialPage) {
                hasSyncedInitialPage = true
            } else if (!deck.id.startsWith("share_")) {
                onActiveSlideChanged(pagerState.settledPage)
            }
        }
    }

    LaunchedEffect(playbackState.deckId, playbackState.currentSlideIndex, playbackState.isPlaying) {
        if (playbackState.deckId == deck.id && playbackState.isPlaying && slides.isNotEmpty()) {
            val target = playbackState.currentSlideIndex.coerceIn(0, slides.lastIndex)
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    if (isPresentingFullscreen && slides.isNotEmpty()) {
        SmartStagePresenterOverlay(
            deck = deck,
            slides = slides,
            initialPage = pagerState.currentPage,
            playbackState = playbackState,
            onPlaySyncedDeck = { startIdx, src -> onPlayDeckSyncedAudio(startIdx, src) },
            onStopSyncedDeck = onStopAudioPlayback,
            onExit = { isPresentingFullscreen = false }
        )
        return
    }

    val glassMood = LocalAyzenixGlassMood.current

    AyzenixAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                // Clean, Uncluttered Editorial Deck Header
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = deck.topic,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${deck.studentName} • Roll: ${deck.rollNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                onStopAudioPlayback()
                                onBack()
                            },
                            modifier = Modifier.testTag("viewer_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (!deck.id.startsWith("share_")) {
                            IconButton(
                                onClick = { onSaveSessionToResume(pagerState.currentPage) },
                                enabled = !isSavingSession,
                                modifier = Modifier.testTag("viewer_save_resume_button")
                            ) {
                                if (isSavingSession) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = glassMood.accentPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Save metadata to resume from Home",
                                        tint = EmeraldAccent
                                    )
                                }
                            }
                        }
                        Surface(
                            color = if (slides.isNotEmpty()) glassMood.accentPrimary else StudioSurface,
                            shape = CircleShape,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(CircleShape)
                                .clickable(enabled = slides.isNotEmpty()) { isPresentingFullscreen = true }
                                .testTag("present_slides_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Present fullscreen",
                                    tint = CyberVoid,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Present",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberVoid,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = onSharePptx,
                            enabled = !isExporting,
                            modifier = Modifier.testTag("share_pptx_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share PPTX")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = glassMood.glassChromeTint
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (deck.resolvedStatus() == DeckStatus.DRAFT && onResumeDraft != null) {
                        Card(
                            colors = AyzenixDefaults.cardColors(StudioSurface),
                            border = BorderStroke(1.dp, glassMood.accentPrimary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("viewer_draft_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = glassMood.accentPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Firestore Draft Backup",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glassMood.accentPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "AI generation paused earlier. Resume to finish remaining slide photos.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark
                                    )
                                }
                                Button(
                                    onClick = onResumeDraft,
                                    colors = AyzenixDefaults.primaryCtaColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("viewer_resume_draft_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Resume & Finish", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (slides.isNotEmpty()) {
                        val activeIndex = pagerState.currentPage.coerceIn(slides.indices)
                        val activeSlide = slides[activeIndex]

                        // Swipeable 16:9 Spatial Stage
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) { page ->
                            val activeHighlight = if (
                                playbackState.deckId == deck.id &&
                                playbackState.isPlaying &&
                                page == playbackState.currentSlideIndex
                            ) {
                                playbackState.highlightedBulletIndex
                            } else null
                            SlideCardCanvas(
                                deck = deck,
                                slide = slides[page],
                                totalSlides = slides.size,
                                isPhotoLoading = (isRegeneratingPhoto && page == activeIndex) || (refiningSlideIndex == page),
                                highlightedBulletIndex = activeHighlight,
                                isSpatialHologramEnabled = isSpatialHologramEnabled
                            )
                        }

                        // Compact Stepper + Slide Number Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = StudioSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, StudioHairline)
                            ) {
                                Text(
                                    text = "Slide ${activeIndex + 1} / ${slides.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glassMood.accentPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        if (activeIndex > 0) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pagerState.animateScrollToPage(activeIndex - 1) }
                                        }
                                    },
                                    enabled = activeIndex > 0,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous slide")
                                }
                                IconButton(
                                    onClick = {
                                        if (activeIndex < slides.lastIndex) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pagerState.animateScrollToPage(activeIndex + 1) }
                                        }
                                    },
                                    enabled = activeIndex < slides.lastIndex,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next slide")
                                }
                            }
                        }

                        // 2036 Stage Superpowers Control Ribbon
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StageModePill(
                                icon = Icons.Rounded.ViewInAr,
                                label = if (isSpatialHologramEnabled) "3D Holo On" else "3D Holo",
                                accent = glassMood.accentSecondary,
                                active = isSpatialHologramEnabled,
                                onClick = { isSpatialHologramEnabled = !isSpatialHologramEnabled },
                                modifier = Modifier.testTag("viewer_spatial_holo_button")
                            )
                            StageModePill(
                                icon = Icons.Rounded.Insights,
                                label = "Pitch Sim",
                                accent = StarAmber,
                                active = false,
                                onClick = { showVivaReadinessDialog = true },
                                modifier = Modifier.testTag("viewer_viva_readiness_button")
                            )
                            StageModePill(
                                icon = Icons.Rounded.GraphicEq,
                                label = "Telemetry",
                                accent = NeonCyan,
                                active = false,
                                onClick = { showRehearsalTelemetryHud = true },
                                modifier = Modifier.testTag("viewer_rehearsal_hud_button")
                            )
                            StageModePill(
                                icon = Icons.Rounded.RecordVoiceOver,
                                label = "Teleprompter",
                                accent = HackerMatrixGreen,
                                active = false,
                                onClick = { showTeleprompterHUD = true },
                                modifier = Modifier.testTag("viewer_teleprompter_button")
                            )
                        }

                        // Thumbnail Filmstrip
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            itemsIndexed(slides, key = { idx, s -> "thumb_${idx}_${s.slideNumber}" }) { index, slideItem ->
                                val selected = index == activeIndex
                                Box(
                                    modifier = Modifier
                                        .width(114.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (selected) 2.2.dp else 1.dp,
                                            color = if (selected) glassMood.accentPrimary else StudioHairline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                        .padding(3.dp)
                                ) {
                                    SlideCardCanvas(
                                        deck = deck,
                                        slide = slideItem,
                                        totalSlides = slides.size,
                                        isThumbnail = true
                                    )
                                    if (slideItem.hasAnyVoiceAudio()) {
                                        Surface(
                                            color = if (slideItem.hasAiSyncedAudio()) EmeraldAccent else NeonCyan,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (slideItem.hasAiSyncedAudio()) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                                contentDescription = "Audio attached",
                                                tint = CyberObsidian,
                                                modifier = Modifier
                                                    .padding(3.dp)
                                                    .size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Tab Segmented Deck Studio Inspector (replaces wall of stacked boxes)
                        Surface(
                            color = StudioGraphite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StudioHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val tabs = listOf(
                                    "Slide & AI" to "viewer_tab_edit",
                                    "Voice" to "viewer_tab_voice",
                                    "Themes" to "viewer_tab_theme",
                                    "Export" to "viewer_tab_export"
                                )
                                tabs.forEachIndexed { idx, (label, tag) ->
                                    val selected = inspectorTab == idx
                                    Surface(
                                        color = if (selected) StudioElevated else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (selected) BorderStroke(1.dp, glassMood.accentPrimary.copy(alpha = 0.45f)) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .sizeIn(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { inspectorTab = idx }
                                            .testTag(tag)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else TextSecondaryDark,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = inspectorTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "viewer_inspector_tab",
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) { tab ->
                            when (tab) {
                                // TAB 0: Slide Content + Quick Studio Edit + 1-Tap AI Polish
                                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (!isLockedByApproval) {
                                        val isRefiningCurrent = refiningSlideIndex == activeIndex
                                        Surface(
                                            color = StudioSurface,
                                            shape = RoundedCornerShape(18.dp),
                                            border = BorderStroke(1.dp, StudioHairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { onAutoRefineSlide(activeIndex) },
                                                        enabled = refiningSlideIndex == null && !isRestylingTheme,
                                                        border = BorderStroke(1.dp, glassMood.accentPrimary.copy(alpha = 0.55f)),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1.1f)
                                                            .height(48.dp)
                                                            .testTag("viewer_auto_refine_layout_button")
                                                    ) {
                                                        if (isRefiningCurrent) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(15.dp),
                                                                strokeWidth = 2.dp,
                                                                color = glassMood.accentPrimary
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Refining...", color = glassMood.accentPrimary, maxLines = 1)
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Rounded.AutoFixHigh,
                                                                contentDescription = null,
                                                                tint = glassMood.accentPrimary,
                                                                modifier = Modifier.size(17.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text("AI Refine", color = glassMood.accentPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                                                        }
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onRegeneratePhoto(activeIndex) },
                                                        enabled = !isRegeneratingPhoto,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("regenerate_photo_button")
                                                    ) {
                                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(if (isRegeneratingPhoto) "Shooting..." else "Photo", maxLines = 1)
                                                    }
                                                    Button(
                                                        onClick = { editingSlideIndex = activeIndex },
                                                        colors = AyzenixDefaults.primaryCtaColors(),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text("Edit", fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    SlideAiPolishMode.entries.forEach { mode ->
                                                        FilterChip(
                                                            selected = false,
                                                            enabled = refiningSlideIndex == null && !isRestylingTheme,
                                                            onClick = { onPolishSlideWithAi(activeIndex, mode) },
                                                            label = {
                                                                Text(
                                                                    text = mode.displayName,
                                                                    color = Color.White,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.AutoFixHigh,
                                                                    contentDescription = null,
                                                                    tint = glassMood.accentSecondary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            },
                                                            modifier = Modifier.testTag("viewer_polish_${mode.name.lowercase()}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Active Slide Breakdown & Speaker Notes
                                    Surface(
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, StudioHairline),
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
                                                Text(
                                                    text = "Slide ${activeIndex + 1} • ${activeSlide.resolvedLayout().name.replace('_', ' ')}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = glassMood.accentPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                StatusBadge(status = deck.resolvedStatus())
                                            }

                                            Text(text = activeSlide.title, style = MaterialTheme.typography.titleLarge)
                                            if (activeSlide.subtitle.isNotBlank()) {
                                                Text(
                                                    text = activeSlide.subtitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextSecondaryDark
                                                )
                                            }

                                            activeSlide.bullets.forEach { bullet ->
                                                Text(
                                                    text = "• $bullet",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }

                                            if (activeSlide.speakerNotes.isNotBlank()) {
                                                Surface(
                                                    color = StudioGraphite,
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, StudioHairline),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text("Speaker Notes", style = MaterialTheme.typography.labelLarge, color = glassMood.accentSecondary)
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = activeSlide.speakerNotes,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = TextSecondaryDark
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // TAB 1: Voice-Over & Continuous Audio Studio
                                1 -> SlideVoiceOverStudioCard(
                                    deck = deck,
                                    activeIndex = activeIndex,
                                    activeSlide = activeSlide,
                                    recordingSlideIndex = recordingSlideIndex,
                                    recordingElapsedSec = recordingElapsedSec,
                                    audioSyncProgress = audioSyncProgress,
                                    playbackState = playbackState,
                                    onStartRecord = onStartVoiceRecord,
                                    onStopRecord = onStopVoiceRecord,
                                    onDeleteVoiceOver = onDeleteVoiceOver,
                                    onGenerateSyncedAudio = onGenerateSyncedAudio,
                                    onPlayDeckSynced = onPlayDeckSyncedAudio,
                                    onPlaySingleSlide = onPlaySingleSlideAudio,
                                    onTogglePause = onToggleAudioPause,
                                    onSeekTo = onSeekAudioTo,
                                    onSwitchSource = onSwitchAudioSource,
                                    onStopPlayback = onStopAudioPlayback
                                )

                                // TAB 2: Live Deck Themes & AI Layout Re-Style
                                2 -> {
                                    val activeTheme = deck.resolvedTheme()
                                    Surface(
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, StudioHairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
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
                                                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = glassMood.accentPrimary, modifier = Modifier.size(18.dp))
                                                    Column {
                                                        Text(
                                                            text = activeTheme.displayName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = activeTheme.category.displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondaryDark
                                                        )
                                                    }
                                                }
                                                if (!isLockedByApproval && onAiRestyleTheme != null) {
                                                    TextButton(
                                                        onClick = { onAiRestyleTheme(activeTheme) },
                                                        enabled = !isRestylingTheme,
                                                        modifier = Modifier.testTag("ai_restyle_theme_button")
                                                    ) {
                                                        if (isRestylingTheme) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(14.dp),
                                                                strokeWidth = 2.dp
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Restyling...")
                                                        } else {
                                                            Text("AI Apply Layouts", color = glassMood.accentPrimary, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                            if (!isLockedByApproval) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    SlideThemeId.entries.forEach { themeOption ->
                                                        FilterChip(
                                                            selected = themeOption == activeTheme,
                                                            onClick = { onSwitchTheme(themeOption) },
                                                            label = { Text("${themeOption.category.displayName}: ${themeOption.displayName}") },
                                                            modifier = Modifier.testTag("viewer_theme_chip_${themeOption.name}")
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = "This presentation is locked in Approved/Shared mode; theme editing is read-only.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondaryDark
                                                )
                                            }
                                        }
                                    }
                                }

                                // TAB 3: Export .PPTX / .PDF & Cloud Resume
                                else -> Surface(
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, StudioHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Export & Cloud Backup",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (!deck.id.startsWith("share_")) {
                                                TextButton(
                                                    onClick = { onSaveSessionToResume(activeIndex) },
                                                    enabled = !isSavingSession,
                                                    modifier = Modifier.testTag("viewer_save_session_card_button")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.BookmarkAdd,
                                                        contentDescription = null,
                                                        tint = EmeraldAccent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isSavingSession) "Saving..." else "Save Bookmark",
                                                        color = EmeraldAccent,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                        if (isExporting || exportProgress.isExporting) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("viewer_pptx_export_progress_container")
                                            ) {
                                                if (exportProgress.currentStep > 0 && exportProgress.totalSteps > 0) {
                                                    LinearProgressIndicator(
                                                        progress = { exportProgress.progressFraction.coerceIn(0.05f, 1f) },
                                                        color = glassMood.accentPrimary,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(CircleShape)
                                                            .testTag("viewer_pptx_export_progress_bar")
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        color = glassMood.accentPrimary,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(CircleShape)
                                                            .testTag("viewer_pptx_export_progress_bar")
                                                    )
                                                }
                                                Text(
                                                    text = exportProgress.statusMessage.ifBlank {
                                                        "Generating ${exportProgress.formatLabel} file..."
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glassMood.accentPrimary
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = { previewExportFormat = ExportFormat.PPTX },
                                                enabled = !isExporting,
                                                colors = AyzenixDefaults.primaryCtaColors(),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("download_pptx_button")
                                            ) {
                                                if (isExporting) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Rounded.FileDownload,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("PPTX", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { previewExportFormat = ExportFormat.PDF },
                                                enabled = !isExporting,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("download_pdf_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PictureAsPdf,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TextButton(
                                                onClick = onSharePptx,
                                                enabled = !isExporting,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("export_pptx_button")
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share .PPTX")
                                            }
                                            TextButton(
                                                onClick = onSharePdf,
                                                enabled = !isExporting,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("export_pdf_button")
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share .PDF")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            colors = AyzenixDefaults.cardColors(StudioSurface),
                            border = BorderStroke(1.dp, StarAmber.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("viewer_empty_slides_recovery_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "No slides available",
                                    tint = StarAmber,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Slide Data Needs Recovery",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "This presentation currently has no rendered slides. Resume AI generation or run Auto Bug Fix from your Profile to repair deck metadata.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = onBack,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("viewer_empty_back_button")
                                    ) {
                                        Text("Back")
                                    }
                                    if (onResumeDraft != null) {
                                        Button(
                                            onClick = onResumeDraft,
                                            colors = AyzenixDefaults.primaryCtaColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("viewer_empty_recover_button")
                                        ) {
                                            Text("Recover Slides", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewExportFormat?.let { fmt ->
        SlideExportPreviewDialog(
            deck = deck,
            initialFormat = fmt,
            initialPage = pagerState.currentPage,
            isExporting = isExporting,
            canEditSlide = !isLockedByApproval,
            refiningSlideIndex = refiningSlideIndex,
            onAutoRefineSlide = onAutoRefineSlide,
            onDismiss = { previewExportFormat = null },
            onEditSlide = { idx ->
                previewExportFormat = null
                editingSlideIndex = idx
            },
            onConfirmDownload = { chosen ->
                if (chosen == ExportFormat.PDF) onDownloadPdf() else onDownloadPptx()
            },
            onShareExport = { chosen ->
                if (chosen == ExportFormat.PDF) onSharePdf() else onSharePptx()
            }
        )
    }

    if (showTeleprompterHUD) {
        PresenterTeleprompterDialog(
            deck = deck,
            initialSlideIndex = pagerState.currentPage,
            onDismiss = { showTeleprompterHUD = false }
        )
    }

    if (showVivaReadinessDialog) {
        DeckReadinessAndVivaDialog(
            deck = deck,
            onDismiss = { showVivaReadinessDialog = false }
        )
    }

    if (showRehearsalTelemetryHud) {
        RehearsalTelemetryHud(
            deck = deck,
            currentSlideIndex = pagerState.currentPage,
            onDismiss = { showRehearsalTelemetryHud = false }
        )
    }

    editingSlideIndex?.let { index ->
        if (index in slides.indices) {
            EditSlideDialog(
                slide = slides[index],
                onDismiss = { editingSlideIndex = null },
                onSave = { updated ->
                    onUpdateSlide(index, updated)
                    editingSlideIndex = null
                }
            )
        }
    }
}

@Composable
private fun StageModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.18f) else StudioSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (active) accent else StudioHairline),
        modifier = modifier
            .sizeIn(minHeight = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) accent else Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditSlideDialog(
    slide: SlideItem,
    onDismiss: () -> Unit,
    onSave: (SlideItem) -> Unit
) {
    var title by remember { mutableStateOf(slide.title) }
    var subtitle by remember { mutableStateOf(slide.subtitle) }
    var bulletsText by remember { mutableStateOf(slide.bullets.joinToString("\n")) }
    var notes by remember { mutableStateOf(slide.speakerNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Slide ${slide.slideNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Slide Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bulletsText,
                    onValueChange = { bulletsText = it },
                    label = { Text("Bullet Points (one per line)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Speaker Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedBullets = bulletsText
                        .split("\n")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(6)
                    onSave(
                        slide.copy(
                            title = title.trim().ifBlank { slide.title },
                            subtitle = subtitle.trim(),
                            bullets = parsedBullets,
                            speakerNotes = notes.trim()
                        )
                    )
                }
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
