package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Topic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import com.example.R
import com.example.model.AdminSettings
import com.example.model.AiEngineModel
import com.example.model.CuratedTemplate
import com.example.model.DesignThemeCategory
import com.example.model.PhotoStyle
import com.example.model.PresentationDeck
import com.example.model.PresentationDraft
import com.example.model.PresentationLayoutTemplate
import com.example.model.PresentationTone
import com.example.model.PresenterProfile
import com.example.model.ResumeSessionMetadata
import com.example.model.SlideThemeId
import com.example.model.UserRole
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.components.AyzenixQuotaPortalDialog
import com.example.ui.components.AyzenixV5TourDialog
import com.example.ui.components.DeveloperIntroCompactCard
import com.example.ui.components.DeveloperIntroDialog
import com.example.ui.components.SlideCardCanvas
import com.example.ui.components.SlidePreviewCarousel
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixAnimatedButton
import com.example.ui.theme.AyzenixAnimatedOutlinedButton
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixGlassMood
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGraphite
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixAnimatedGlassCard
import com.example.ui.theme.ayzenixNeonBorder
import com.example.ui.viewmodel.AutoSaveStatus
import com.example.ui.viewmodel.AutoSaveUiState
import com.example.ui.viewmodel.GenerationUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class PendingDeckDraft(
    val topic: String,
    val studentName: String,
    val rollNumber: String,
    val course: String,
    val institution: String,
    val slideCount: Int,
    val theme: SlideThemeId,
    val photoStyle: PhotoStyle,
    val layoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED,
    val aiEngine: AiEngineModel = AiEngineModel.AUTO_LADDER,
    val presentationTone: PresentationTone = PresentationTone.STUDENT_SEMINAR
)

private data class BuiltInTopicIdea(
    val title: String,
    val category: String,
    val theme: SlideThemeId
)

private val BUILT_IN_IDEAS = listOf(
    BuiltInTopicIdea("Artificial Intelligence in Healthcare", "Medical Tech", SlideThemeId.ROYAL_INDIGO),
    BuiltInTopicIdea("Renewable Solar & Smart Grids", "Clean Energy", SlideThemeId.EMERALD_EDITORIAL),
    BuiltInTopicIdea("Space Exploration & Mars Habitats", "Aerospace", SlideThemeId.OBSIDIAN_GOLD),
    BuiltInTopicIdea("Cybersecurity & Zero Trust Architecture", "Computing", SlideThemeId.NORDIC_MINIMAL),
    BuiltInTopicIdea("ISRO Chandrayaan & Future Lunar Missions", "Space Science", SlideThemeId.HYPERNOVA_PLASMA),
    BuiltInTopicIdea("Quantum Computing & Qubit Supremacy", "Deep Tech", SlideThemeId.SOLARIS_TITANIUM),
    BuiltInTopicIdea("Climate Engineering & Green Hydrogen", "Sustainability", SlideThemeId.EMERALD_EDITORIAL),
    BuiltInTopicIdea("Robotics & Autonomous Drones in India", "Robotics", SlideThemeId.AYZENIX_CYBER)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateDeckScreen(
    adminSettings: AdminSettings,
    presenterProfile: PresenterProfile?,
    curatedTemplates: List<CuratedTemplate>,
    generationState: GenerationUiState,
    defaultDisplayName: String,
    externalSelectedTheme: SlideThemeId?,
    onConsumeExternalTheme: () -> Unit,
    externalSelectedLayout: PresentationLayoutTemplate? = null,
    onConsumeExternalLayout: () -> Unit = {},
    onOpenThemeSelector: (PendingDeckDraft, startGenerationAfterPick: Boolean) -> Unit,
    onGenerateClick: (
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle,
        layoutTemplate: PresentationLayoutTemplate,
        aiEngine: AiEngineModel,
        presentationTone: PresentationTone
    ) -> Unit,
    onDismissError: () -> Unit,
    prefillTopic: String? = null,
    onConsumePrefillTopic: () -> Unit = {},
    presentationDraft: PresentationDraft? = null,
    activeDraftDeck: PresentationDeck? = null,
    autoSaveState: AutoSaveUiState = AutoSaveUiState(),
    onDraftFieldsChanged: (
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSaveDraftNow: (
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onResumeDraftDeck: (PresentationDeck) -> Unit = {},
    onOpenDraftDeck: (PresentationDeck) -> Unit = {},
    onDiscardDraft: (String?) -> Unit = {},
    resumeSession: ResumeSessionMetadata? = null,
    onResumeSessionClick: (ResumeSessionMetadata) -> Unit = {},
    onClearResumeSession: () -> Unit = {},
    onOpenOnlineStudy: () -> Unit = {},
    onOpenSupportDesk: () -> Unit = {},
    onOpenAiStudio: () -> Unit = {},
    onOpenMyDecks: () -> Unit = {},
    onOpenAppEvolution: () -> Unit = {},
    totalDecksCount: Int = 0,
    totalSlidesCount: Int = 0,
    onSelectGlassMood: (AyzenixGlassMood) -> Unit = {},
    userRole: UserRole = UserRole.STUDENT,
    onOpenHackerCommand: (() -> Unit)? = null
) {
    var topic by rememberSaveable { mutableStateOf("") }
    var studentName by rememberSaveable { mutableStateOf("") }
    var rollNumber by rememberSaveable { mutableStateOf("") }
    var course by rememberSaveable { mutableStateOf("") }
    var institution by rememberSaveable { mutableStateOf("") }
    var selectedThemeName by rememberSaveable { mutableStateOf(adminSettings.defaultThemeId) }
    var selectedLayoutName by rememberSaveable { mutableStateOf(PresentationLayoutTemplate.AUTO_BALANCED.name) }
    var selectedPhotoStyleName by rememberSaveable { mutableStateOf(adminSettings.photoRealismStyle) }
    var selectedEngine by rememberSaveable { mutableStateOf(AiEngineModel.AUTO_LADDER) }
    var selectedTone by rememberSaveable { mutableStateOf(PresentationTone.STUDENT_SEMINAR) }
    var slideCountFloat by rememberSaveable { mutableFloatStateOf(adminSettings.defaultSlideCount.toFloat().coerceIn(4f, 10f)) }
    var defaultsApplied by rememberSaveable { mutableStateOf(false) }
    var cloudDraftApplied by rememberSaveable { mutableStateOf(false) }
    var showQuotaPortal by remember { mutableStateOf(false) }
    var showDeveloperIntro by remember { mutableStateOf(false) }
    var showV5TourDialog by remember { mutableStateOf(false) }
    var sparkCursor by rememberSaveable { mutableStateOf(0) }
    // 0 = PPT Builder (front and center), 1 = Explore Hub (categorized AI Studio, Study & Evolution)
    var workspaceTab by rememberSaveable { mutableIntStateOf(0) }
    // Builder Studio Options Tab: 0 = Design & Layout, 1 = Tone & Photo, 2 = Slides & AI Engine
    var studioConfigTab by rememberSaveable { mutableIntStateOf(0) }
    // Presenter ID drawer manual toggle (auto-opens whenever Name or Roll is missing)
    var presenterEditManual by rememberSaveable { mutableStateOf(false) }
    var showMindStreamDialog by remember { mutableStateOf(false) }

    if (showMindStreamDialog) {
        com.example.ui.components.QuantumMindStreamDialog(
            onDismiss = { showMindStreamDialog = false },
            onSynthesized = { streamTopic, streamTheme, streamSlides, streamTone ->
                topic = streamTopic
                selectedThemeName = streamTheme.name
                slideCountFloat = streamSlides.toFloat()
                selectedTone = streamTone
            }
        )
    }

    if (showQuotaPortal) {
        AyzenixQuotaPortalDialog(
            onDismiss = { showQuotaPortal = false },
            onSwitchToFlashLite = { selectedEngine = AiEngineModel.FLASH_LITE_35 },
            onSwitchToAutoLadder = { selectedEngine = AiEngineModel.AUTO_LADDER }
        )
    }

    if (showDeveloperIntro) {
        DeveloperIntroDialog(
            onDismiss = { showDeveloperIntro = false },
            onOpenSupport = onOpenSupportDesk
        )
    }

    if (showV5TourDialog) {
        AyzenixV5TourDialog(
            onDismiss = { showV5TourDialog = false },
            onOpenDeveloperIntro = { showDeveloperIntro = true },
            onOpenAppEvolution = onOpenAppEvolution,
            onOpenBluePulse = onOpenAiStudio
        )
    }

    LaunchedEffect(externalSelectedTheme) {
        if (externalSelectedTheme != null) {
            selectedThemeName = externalSelectedTheme.name
            onConsumeExternalTheme()
        }
    }

    LaunchedEffect(externalSelectedLayout) {
        if (externalSelectedLayout != null) {
            selectedLayoutName = externalSelectedLayout.name
            onConsumeExternalLayout()
        }
    }

    LaunchedEffect(prefillTopic) {
        if (!prefillTopic.isNullOrBlank()) {
            topic = prefillTopic
            onConsumePrefillTopic()
        }
    }

    LaunchedEffect(presentationDraft) {
        if (!cloudDraftApplied && presentationDraft != null && presentationDraft.topic.isNotBlank() && topic.isBlank()) {
            topic = presentationDraft.topic
            if (presentationDraft.studentName.isNotBlank()) studentName = presentationDraft.studentName
            if (presentationDraft.rollNumber.isNotBlank()) rollNumber = presentationDraft.rollNumber
            if (presentationDraft.course.isNotBlank()) course = presentationDraft.course
            if (presentationDraft.institution.isNotBlank()) institution = presentationDraft.institution
            selectedThemeName = presentationDraft.resolvedTheme().name
            selectedLayoutName = presentationDraft.resolvedLayoutTemplate().name
            selectedPhotoStyleName = presentationDraft.resolvedPhotoStyle().name
            slideCountFloat = presentationDraft.slideCount.toFloat().coerceIn(4f, 10f)
            cloudDraftApplied = true
            defaultsApplied = true
        }
    }

    LaunchedEffect(presenterProfile, adminSettings) {
        if (!defaultsApplied) {
            if (studentName.isBlank()) {
                studentName = presenterProfile?.studentName?.takeIf { it.isNotBlank() } ?: defaultDisplayName
            }
            if (rollNumber.isBlank()) {
                rollNumber = presenterProfile?.rollNumber.orEmpty()
            }
            if (course.isBlank()) {
                course = presenterProfile?.course?.takeIf { it.isNotBlank() } ?: adminSettings.defaultDepartment
            }
            if (institution.isBlank()) {
                institution = presenterProfile?.institution?.takeIf { it.isNotBlank() } ?: adminSettings.institutionName
            }
            selectedThemeName = presenterProfile?.preferredThemeId ?: adminSettings.defaultThemeId
            selectedPhotoStyleName = adminSettings.photoRealismStyle
            slideCountFloat = adminSettings.defaultSlideCount.toFloat().coerceIn(4f, 10f)
            if (presenterProfile != null || adminSettings.institutionName.isNotBlank()) {
                defaultsApplied = true
            }
        }
    }

    val selectedTheme = SlideThemeId.fromRaw(selectedThemeName)
    val selectedLayoutTemplate = PresentationLayoutTemplate.fromRaw(selectedLayoutName)
    val selectedPhotoStyle = PhotoStyle.fromRaw(selectedPhotoStyleName)
    val isGenerating = generationState is GenerationUiState.Generating
    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()
    val activeMood = LocalAyzenixGlassMood.current

    LaunchedEffect(
        topic,
        studentName,
        rollNumber,
        course,
        institution,
        slideCountFloat,
        selectedThemeName,
        selectedPhotoStyleName
    ) {
        onDraftFieldsChanged(
            topic,
            studentName,
            rollNumber,
            course,
            institution,
            slideCountFloat.roundToInt(),
            selectedTheme,
            selectedPhotoStyle
        )
    }

    fun buildDraft() = PendingDeckDraft(
        topic = topic,
        studentName = studentName,
        rollNumber = rollNumber,
        course = course,
        institution = institution,
        slideCount = slideCountFloat.roundToInt(),
        theme = selectedTheme,
        photoStyle = selectedPhotoStyle,
        layoutTemplate = selectedLayoutTemplate,
        aiEngine = selectedEngine,
        presentationTone = selectedTone
    )

    AyzenixAmbientBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            V30HomeCommandHeader(
                adminSettings = adminSettings,
                userRole = userRole,
                totalDecksCount = totalDecksCount,
                totalSlidesCount = totalSlidesCount,
                selectedEngine = selectedEngine,
                onOpenHackerCommand = onOpenHackerCommand,
                onOpenTourDialog = { showV5TourDialog = true },
                onOpenQuotaPortal = { showQuotaPortal = true },
                onOpenMyDecks = onOpenMyDecks,
                onSelectGlassMood = onSelectGlassMood
            )

            V30QuickActionDock(
                onOpenAiStudio = onOpenAiStudio,
                onOpenOnlineStudy = onOpenOnlineStudy,
                onOpenMyDecks = onOpenMyDecks,
                onOpenSupportDesk = onOpenSupportDesk
            )

            V30WorkspaceModeBar(
                selectedTab = workspaceTab,
                onSelectTab = { workspaceTab = it }
            )

            if (workspaceTab == 1) {
                V30ExploreHubContent(
                    onOpenAiStudio = onOpenAiStudio,
                    onOpenOnlineStudy = onOpenOnlineStudy,
                    onOpenAppEvolution = onOpenAppEvolution,
                    onOpenMyDecks = onOpenMyDecks,
                    onOpenSupportDesk = onOpenSupportDesk,
                    onOpenDeveloperIntro = { showDeveloperIntro = true },
                    onSwitchToBuilder = { workspaceTab = 0 }
                )
            } else {

            // Firestore Cloud Auto-Save Status Strip
            val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
            val lastSavedMillis = autoSaveState.lastSavedAtMillis
                ?: presentationDraft?.updatedAt?.toDate()?.time
            val formattedSavedTime = remember(lastSavedMillis) {
                lastSavedMillis?.let { timeFormatter.format(Date(it)) }
            }
            Surface(
                color = when (autoSaveState.status) {
                    AutoSaveStatus.SAVED -> EmeraldSoft.copy(alpha = 0.28f)
                    AutoSaveStatus.SAVING -> NeonCyan.copy(alpha = 0.16f)
                    AutoSaveStatus.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f)
                    AutoSaveStatus.IDLE -> Color.White.copy(alpha = 0.04f)
                },
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    when (autoSaveState.status) {
                        AutoSaveStatus.SAVED -> EmeraldAccent.copy(alpha = 0.42f)
                        AutoSaveStatus.SAVING -> NeonCyan.copy(alpha = 0.50f)
                        AutoSaveStatus.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        AutoSaveStatus.IDLE -> Color.White.copy(alpha = 0.12f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autosave_status_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (autoSaveState.status) {
                        AutoSaveStatus.SAVING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = NeonCyan,
                                strokeWidth = 2.dp
                            )
                        }
                        AutoSaveStatus.SAVED -> {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Backed up to Firestore",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AutoSaveStatus.ERROR -> {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = "Auto-save retry needed",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AutoSaveStatus.IDLE -> {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = "Firestore auto-save active",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                autoSaveState.detail.isNotBlank() && formattedSavedTime != null ->
                                    "${autoSaveState.detail} • $formattedSavedTime"
                                autoSaveState.detail.isNotBlank() -> autoSaveState.detail
                                formattedSavedTime != null -> "Firestore Cloud Draft • Saved at $formattedSavedTime"
                                else -> "Firestore Auto-Save Active (backs up every few seconds)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isGenerating && topic.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onSaveDraftNow(
                                    topic,
                                    studentName,
                                    rollNumber,
                                    course,
                                    institution,
                                    slideCountFloat.roundToInt(),
                                    selectedTheme,
                                    selectedPhotoStyle
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("save_draft_now_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeonCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!isGenerating && (presentationDraft?.hasMeaningfulTopic() == true || topic.isNotBlank())) {
                        TextButton(
                            onClick = {
                                topic = ""
                                cloudDraftApplied = false
                                onDiscardDraft(activeDraftDeck?.id)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("clear_draft_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear draft", modifier = Modifier.size(14.dp), tint = TextSecondaryDark)
                        }
                    }
                }
            }

            // Resume Editing Presentation Card (from Firestore /presentation_sessions/{uid})
            if (!isGenerating && resumeSession != null && resumeSession.hasValidTarget()) {
                val sessionTime = remember(resumeSession.updatedAt) {
                    resumeSession.updatedAt?.toDate()?.let { timeFormatter.format(it) }
                }
                val savedSlideNum = (resumeSession.lastSlideIndex + 1L)
                    .coerceIn(1L, resumeSession.slideCount.coerceAtLeast(1L))
                Card(
                    colors = AyzenixDefaults.cardColors(Color(0xFF0A2422).copy(alpha = 0.48f)),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, EmeraldAccent.copy(alpha = 0.68f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_resume_editing_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = EmeraldAccent)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Resume Editing Presentation",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${resumeSession.topic} • Slide $savedSlideNum of ${resumeSession.slideCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(resumeSession.resolvedTheme().displayName)
                                        if (resumeSession.editingNote.isNotBlank()) {
                                            append(" • ")
                                            append(resumeSession.editingNote)
                                        }
                                        if (sessionTime != null) {
                                            append(" • ")
                                            append(sessionTime)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = onClearResumeSession,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("home_clear_resume_session_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear resume bookmark",
                                    tint = TextSecondaryDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AyzenixAnimatedButton(
                            onClick = { onResumeSessionClick(resumeSession) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_resume_editing_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyberVoid, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Resume Slide $savedSlideNum Editing",
                                color = CyberVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Unfinished Draft Deck Recovery Card (from interrupted generation)
            if (!isGenerating && activeDraftDeck != null) {
                val readyPhotosCount = remember(activeDraftDeck) {
                    activeDraftDeck.slides.count { it.imageFileName.isNotBlank() }
                }
                Card(
                    colors = AyzenixDefaults.cardColors(Color(0xFF0E2133).copy(alpha = 0.48f)),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.68f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_draft_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = NeonCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved Draft Found in Firestore",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeDraftDeck.topic} • ${activeDraftDeck.slides.size} slides ($readyPhotosCount photos backed up)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AyzenixAnimatedButton(
                                onClick = { onResumeDraftDeck(activeDraftDeck) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("resume_draft_generation_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyberVoid, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Resume AI", color = CyberVoid, fontWeight = FontWeight.Bold)
                            }
                            AyzenixAnimatedOutlinedButton(
                                onClick = { onOpenDraftDeck(activeDraftDeck) },
                                shape = RoundedCornerShape(14.dp),
                                accentColor = activeMood.accentPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Preview Draft", color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Live Generation Progress Card
            AnimatedVisibility(visible = generationState is GenerationUiState.Generating) {
                if (generationState is GenerationUiState.Generating) {
                    Card(
                        colors = AyzenixDefaults.cardColors(Color(0xFF0A1F33).copy(alpha = 0.52f)),
                        border = AyzenixDefaults.subtleBorder(0.75f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Building Your Presentation",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "${generationState.completedSteps}/${generationState.totalSteps}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    (generationState.completedSteps.toFloat() / generationState.totalSteps.coerceAtLeast(1))
                                        .coerceIn(0.05f, 1f)
                                },
                                color = NeonCyan,
                                trackColor = CyberBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = generationState.stageMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFBAE6FD)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (formattedSavedTime != null) {
                                        "Periodic Firestore Auto-Save: ${autoSaveState.detail.ifBlank { "Backed up" }} ($formattedSavedTime)"
                                    } else {
                                        "Periodic Firestore Auto-Save active every 4s during generation"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent
                                )
                            }
                            generationState.previewDeck?.let { previewDeck ->
                                val liveSlides = previewDeck.slides
                                var selectedLiveSlideIndex by remember(previewDeck.id) { mutableStateOf(0) }
                                var userManualSelect by remember(previewDeck.id) { mutableStateOf(false) }

                                LaunchedEffect(generationState.activeGeneratingSlideIndex) {
                                    val activeIdx = generationState.activeGeneratingSlideIndex
                                    if (!userManualSelect && activeIdx != null && activeIdx in liveSlides.indices) {
                                        selectedLiveSlideIndex = activeIdx
                                    }
                                }

                                val safeSelectedIndex = selectedLiveSlideIndex.coerceIn(
                                    0,
                                    (liveSlides.size - 1).coerceAtLeast(0)
                                )

                                if (liveSlides.isNotEmpty()) {
                                    SlidePreviewCarousel(
                                        slides = liveSlides,
                                        theme = previewDeck.resolvedTheme(),
                                        selectedIndex = safeSelectedIndex,
                                        onSelectSlide = { clickedIdx ->
                                            userManualSelect = true
                                            selectedLiveSlideIndex = clickedIdx
                                        },
                                        onPreviewFullScreen = { clickedIdx ->
                                            userManualSelect = true
                                            selectedLiveSlideIndex = clickedIdx
                                        },
                                        isGenerating = true,
                                        activeGeneratingSlideIndex = generationState.activeGeneratingSlideIndex,
                                        currentSlideStageLabel = generationState.currentSlideStageLabel
                                    )

                                    val inspectedSlide = liveSlides[safeSelectedIndex]
                                    SlideCardCanvas(
                                        deck = previewDeck,
                                        slide = inspectedSlide,
                                        totalSlides = liveSlides.size,
                                        isPhotoLoading = inspectedSlide.imageFileName.isBlank()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Error Card with Branded AYZENIX Website Portal
            AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
                if (generationState is GenerationUiState.Error) {
                    AyzenixQuotaErrorBanner(
                        message = generationState.message,
                        onOpenPortal = { showQuotaPortal = true },
                        onDismiss = onDismissError,
                        onSwitchToFlashLite = { selectedEngine = AiEngineModel.FLASH_LITE_35 },
                        onSwitchToAutoLadder = { selectedEngine = AiEngineModel.AUTO_LADDER }
                    )
                }
            }

            // 1. FlashMind Atelier Prompt Canvas + Immediate Split Generate Actions
            val showPresenterFields = presenterEditManual || studentName.isBlank() || rollNumber.isBlank()
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, StudioHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build a Deck",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Speak or type any subject to synthesize slides",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = activeMood.accentSecondary.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, activeMood.accentSecondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clickable(enabled = !isGenerating) {
                                        showMindStreamDialog = true
                                    }
                                    .testTag("quantum_mind_stream_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Quantum Mind-Stream", tint = activeMood.accentSecondary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Mind-Stream",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = activeMood.accentSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                color = activeMood.accentPrimary.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, activeMood.accentPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clickable(enabled = !isGenerating) {
                                        val pick = BUILT_IN_IDEAS[sparkCursor % BUILT_IN_IDEAS.size]
                                        sparkCursor += 1
                                        topic = pick.title
                                        selectedThemeName = pick.theme.name
                                    }
                                    .testTag("spark_topic_idea_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = activeMood.accentPrimary, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "Spark",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = activeMood.accentPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Presentation topic or thesis") },
                        placeholder = { Text("e.g., Quantum Computing breakthroughs, ISRO Chandrayaan, Clean Energy...") },
                        enabled = !isGenerating,
                        minLines = 2,
                        maxLines = 4,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topic_input")
                    )

                    if (adminSettings.publicTemplatesEnabled) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            itemsIndexed(curatedTemplates, key = { index, item -> "tmpl_${index}_${item.id}" }) { _, tmpl ->
                                Surface(
                                    shape = CircleShape,
                                    color = activeMood.accentPrimary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, activeMood.accentPrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable(enabled = !isGenerating) {
                                        topic = tmpl.title
                                        selectedThemeName = tmpl.recommendedThemeId
                                        slideCountFloat = tmpl.suggestedSlideCount.toFloat().coerceIn(4f, 10f)
                                    }
                                ) {
                                    Text(
                                        text = tmpl.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            itemsIndexed(BUILT_IN_IDEAS, key = { index, item -> "idea_${index}_${item.title}" }) { _, idea ->
                                Surface(
                                    shape = CircleShape,
                                    color = StudioGraphite,
                                    border = BorderStroke(1.dp, StudioHairline),
                                    modifier = Modifier.clickable(enabled = !isGenerating) {
                                        topic = idea.title
                                        selectedThemeName = idea.theme.name
                                    }
                                ) {
                                    Text(
                                        text = "${idea.category}: ${idea.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Presenter Pass Row
                    Surface(
                        color = StudioGraphite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (studentName.isBlank() || rollNumber.isBlank()) NeonCrimson.copy(alpha = 0.65f) else StudioHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isGenerating) {
                                presenterEditManual = !showPresenterFields
                            }
                            .testTag("presenter_edit_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = if (studentName.isBlank() || rollNumber.isBlank()) NeonCrimson else activeMood.accentPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (studentName.isNotBlank() && rollNumber.isNotBlank()) {
                                        "$studentName • Roll: $rollNumber"
                                    } else {
                                        "Add Presenter Name & Roll Number *"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (course.isNotBlank() || institution.isNotBlank()) {
                                    Text(
                                        text = listOf(course, institution).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = if (showPresenterFields) "Hide" else "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeMood.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (showPresenterFields) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showPresenterFields) "Collapse presenter fields" else "Edit presenter fields",
                                tint = activeMood.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showPresenterFields) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = studentName,
                                    onValueChange = { studentName = it },
                                    label = { Text("Your Name *") },
                                    placeholder = { Text("Aarav Sharma") },
                                    singleLine = true,
                                    enabled = !isGenerating,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("student_name_input")
                                )
                                OutlinedTextField(
                                    value = rollNumber,
                                    onValueChange = { rollNumber = it },
                                    label = { Text("Roll Number *") },
                                    placeholder = { Text("CS-2026-42") },
                                    singleLine = true,
                                    enabled = !isGenerating,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("roll_number_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = course,
                                    onValueChange = { course = it },
                                    label = { Text("Course / Class") },
                                    placeholder = { Text("B.Tech CSE") },
                                    singleLine = true,
                                    enabled = !isGenerating,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = institution,
                                    onValueChange = { institution = it },
                                    label = { Text("College / School") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    singleLine = true,
                                    enabled = !isGenerating,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }
                    }

                    // Immediate Primary & 1-Tap Generate Bar right inside the Composer
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AyzenixAnimatedButton(
                            onClick = { onOpenThemeSelector(buildDraft(), true) },
                            enabled = !isGenerating && topic.isNotBlank() && studentName.isNotBlank() && rollNumber.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("generate_ppt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = CyberVoid,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGenerating) "Building Presentation..." else "Generate Deck with FlashMind",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyberVoid,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = CyberVoid,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AyzenixAnimatedOutlinedButton(
                            onClick = {
                                onGenerateClick(
                                    topic,
                                    studentName,
                                    rollNumber,
                                    course,
                                    institution,
                                    slideCountFloat.roundToInt(),
                                    selectedTheme,
                                    selectedPhotoStyle,
                                    selectedLayoutTemplate,
                                    selectedEngine,
                                    selectedTone
                                )
                            },
                            enabled = !isGenerating && topic.isNotBlank() && studentName.isNotBlank() && rollNumber.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            accentColor = activeMood.accentSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quick_generate_ppt_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = activeMood.accentSecondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "1-Tap Build • ${selectedTheme.displayName} (${slideCountFloat.roundToInt()} Slides)",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Clean 3-Tab Studio Configuration Inspector (below primary Composer)
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(22.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(activeMood.accentPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = activeMood.accentPrimary, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text("Deck Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${selectedTheme.displayName} • ${slideCountFloat.roundToInt()} Slides • ${selectedEngine.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = { onOpenThemeSelector(buildDraft(), false) },
                            enabled = !isGenerating,
                            modifier = Modifier.testTag("open_theme_selection_button")
                        ) {
                            Text("Compare 4", color = activeMood.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Crisp 3-Tab Capsule Selector
                    Surface(
                        color = StudioGraphite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StudioHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Style & Layout", "Tone & Photo", "Slides & AI").forEachIndexed { tabIdx, label ->
                                val active = studioConfigTab == tabIdx
                                Surface(
                                    color = if (active) StudioElevated else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (active) BorderStroke(1.dp, activeMood.accentPrimary.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { studioConfigTab = tabIdx }
                                        .testTag("studio_option_tab_$tabIdx")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) Color.White else TextSecondaryDark,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = studioConfigTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "studio_config_tab"
                    ) { tab ->
                        when (tab) {
                            0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DesignThemeCategory.entries.chunked(2).forEach { rowCategories ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowCategories.forEach { category ->
                                                val isCatSelected = selectedTheme.category == category
                                                val catDefaultTheme = category.defaultTheme
                                                Surface(
                                                    color = if (isCatSelected) activeMood.accentPrimary.copy(alpha = 0.14f) else StudioGraphite,
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(
                                                        width = if (isCatSelected) 1.4.dp else 1.dp,
                                                        color = if (isCatSelected) activeMood.accentPrimary else StudioHairline
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable(enabled = !isGenerating) {
                                                            if (selectedTheme.category != category) {
                                                                selectedThemeName = category.defaultTheme.name
                                                            }
                                                        }
                                                        .testTag("quick_category_${category.name}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = category.displayName,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (isCatSelected) activeMood.accentPrimary else Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1
                                                            )
                                                            if (isCatSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.CheckCircle,
                                                                    contentDescription = null,
                                                                    tint = activeMood.accentPrimary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(11.dp)
                                                                    .clip(CircleShape)
                                                                    .background(catDefaultTheme.accentColor)
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(11.dp)
                                                                    .clip(CircleShape)
                                                                    .background(catDefaultTheme.secondaryAccent)
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(11.dp)
                                                                    .clip(CircleShape)
                                                                    .background(catDefaultTheme.backgroundColor)
                                                            )
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text(
                                                                text = if (isCatSelected) selectedTheme.displayName else catDefaultTheme.displayName,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = TextSecondaryDark,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedTheme.category.themes().forEach { variant ->
                                        FilterChip(
                                            selected = variant == selectedTheme,
                                            onClick = { if (!isGenerating) selectedThemeName = variant.name },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(variant.accentColor)
                                                )
                                            },
                                            label = { Text(variant.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = activeMood.accentPrimary.copy(alpha = 0.2f),
                                                selectedLabelColor = activeMood.accentPrimary
                                            ),
                                            modifier = Modifier.testTag("quick_theme_variant_${variant.name}")
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = activeMood.accentPrimary, modifier = Modifier.size(16.dp))
                                        Text("Slide Layout Blueprint", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PresentationLayoutTemplate.entries.forEach { layoutTemplate ->
                                            FilterChip(
                                                selected = layoutTemplate == selectedLayoutTemplate,
                                                onClick = { if (!isGenerating) selectedLayoutName = layoutTemplate.name },
                                                label = { Text(layoutTemplate.displayName) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = activeMood.accentPrimary.copy(alpha = 0.2f),
                                                    selectedLabelColor = activeMood.accentPrimary
                                                ),
                                                modifier = Modifier.testTag("quick_layout_template_${layoutTemplate.name}")
                                            )
                                        }
                                    }
                                }
                            }

                            1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                                        Text("Audience & Slide Tone", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PresentationTone.entries.forEach { tone ->
                                            FilterChip(
                                                selected = tone == selectedTone,
                                                onClick = { if (!isGenerating) selectedTone = tone },
                                                label = { Text(tone.displayName) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = EmeraldAccent.copy(alpha = 0.22f),
                                                    selectedLabelColor = EmeraldAccent
                                                ),
                                                modifier = Modifier.testTag("tone_chip_${tone.name}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${selectedTone.displayName}: ${selectedTone.tagline}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                }

                                HorizontalDivider(color = StudioHairline)

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(18.dp))
                                        Text("Realistic Photo Look", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PhotoStyle.entries.forEach { style ->
                                            FilterChip(
                                                selected = style == selectedPhotoStyle,
                                                onClick = { if (!isGenerating) selectedPhotoStyleName = style.name },
                                                label = { Text(style.displayName) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = activeMood.accentPrimary.copy(alpha = 0.18f),
                                                    selectedLabelColor = activeMood.accentPrimary
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            else -> Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("ai_engine_selector_card")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Number of Slides", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = "${slideCountFloat.roundToInt()} Slides",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = activeMood.accentPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(4, 6, 8, 10).forEach { preset ->
                                            val isPresetSelected = slideCountFloat.roundToInt() == preset
                                            Surface(
                                                color = if (isPresetSelected) activeMood.accentPrimary.copy(alpha = 0.18f) else StudioGraphite,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isPresetSelected) activeMood.accentPrimary else StudioHairline
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable(enabled = !isGenerating) {
                                                        slideCountFloat = preset.toFloat()
                                                    }
                                                    .testTag("slide_preset_$preset")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$preset",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isPresetSelected) activeMood.accentPrimary else Color.White,
                                                        fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Slider(
                                        value = slideCountFloat,
                                        onValueChange = { slideCountFloat = it },
                                        valueRange = 4f..10f,
                                        steps = 5,
                                        enabled = !isGenerating,
                                        colors = SliderDefaults.colors(
                                            thumbColor = activeMood.accentPrimary,
                                            activeTrackColor = activeMood.accentPrimary,
                                            inactiveTrackColor = CyberBorder
                                        )
                                    )
                                }

                                HorizontalDivider(color = StudioHairline)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = "AI Failover Engine", tint = activeMood.accentPrimary, modifier = Modifier.size(18.dp))
                                        Text("4-Tier AI Engine", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    Surface(
                                        color = if (selectedEngine == AiEngineModel.AUTO_LADDER) activeMood.accentSecondary.copy(alpha = 0.18f) else StudioGraphite,
                                        shape = CircleShape,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedEngine == AiEngineModel.AUTO_LADDER) activeMood.accentSecondary else StudioHairline
                                        ),
                                        modifier = Modifier
                                            .clickable { showQuotaPortal = true }
                                            .testTag("engine_quota_portal_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selectedEngine == AiEngineModel.AUTO_LADDER) Icons.Rounded.Shield else Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = if (selectedEngine == AiEngineModel.AUTO_LADDER) activeMood.accentSecondary else Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (selectedEngine == AiEngineModel.AUTO_LADDER) "Shield Active" else "Manual",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedEngine == AiEngineModel.AUTO_LADDER) activeMood.accentSecondary else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AiEngineModel.entries.forEach { engine ->
                                        val isSelected = engine == selectedEngine
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { if (!isGenerating) selectedEngine = engine },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = when (engine) {
                                                        AiEngineModel.AUTO_LADDER -> Icons.Rounded.Shield
                                                        AiEngineModel.HYDROGEN_4 -> Icons.Rounded.WorkspacePremium
                                                        AiEngineModel.FLASH_LITE_35 -> Icons.Rounded.Speed
                                                        AiEngineModel.FLASH_38 -> Icons.Rounded.Bolt
                                                        AiEngineModel.ARGON_4 -> Icons.Rounded.AutoAwesome
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isSelected) activeMood.accentPrimary else TextSecondaryDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = engine.displayName,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = activeMood.accentPrimary.copy(alpha = 0.22f),
                                                selectedLabelColor = activeMood.accentPrimary
                                            ),
                                            modifier = Modifier.testTag("engine_chip_${engine.name}")
                                        )
                                    }
                                }
                                Text(
                                    text = "${selectedEngine.displayName} • ${selectedEngine.subtitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { workspaceTab = 1 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Studio Hub -> AI Super-Chat, Live Class & Evolution",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = activeMood.accentSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DeveloperIntroCompactCard(
                onClick = { showDeveloperIntro = true }
            )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
