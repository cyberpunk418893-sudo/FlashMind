package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AdminSettings
import com.example.model.StudyDoubt
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.StudyTrack
import com.example.model.SupportCategory
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.ui.components.AyzenixVoiceOrbDialog
import com.example.ui.screens.tools.AiAppWebBuilderPanel
import com.example.ui.screens.tools.AiChatWorkspaceMode
import com.example.ui.screens.tools.AiCreatorToolkitPanel
import com.example.ui.screens.tools.AudioPodcastPanel
import com.example.ui.screens.tools.BluePulseVoicePanel
import com.example.ui.screens.tools.CyberGamePanel
import com.example.ui.screens.tools.DocumentToDeckPanel
import com.example.ui.screens.tools.FactCheckerPanel
import com.example.ui.screens.tools.FeedbackSupportPanel
import com.example.ui.screens.tools.FlashcardQuizPanel
import com.example.ui.screens.tools.GeminiChatPanel
import com.example.ui.screens.tools.ImageStudioPanel
import com.example.ui.screens.tools.InfographicsChartPanel
import com.example.ui.screens.tools.LiveVoicePanel
import com.example.ui.screens.tools.MindMapPanel
import com.example.ui.screens.tools.MultilingualTranslatorPanel
import com.example.ui.screens.tools.OnlineStudyPanel
import com.example.ui.screens.tools.RehearsalCoachPanel
import com.example.ui.screens.tools.TranscribeAudioPanel
import com.example.ui.screens.tools.WhatsAppAiPanel
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixAnimatedGlassCard
import com.example.ui.theme.ayzenixNeonBorder
import com.example.ui.viewmodel.AiToolsViewModel

enum class AiToolCategory(
    val displayName: String,
    val accentColor: Color
) {
    ASSISTANTS("AI Chat & Voice", NeonCyan),
    CREATORS_BUILDERS("App, Art & Creator Kit", PlasmaViolet),
    STUDY_CREATIVE("Study, Docs & Classroom", EmeraldAccent),
    HELP_SUPPORT("Language, Coach & Desk", NeonCrimson)
}

enum class AiToolSection(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val category: AiToolCategory,
    val badgeLabel: String,
    val shortSummary: String
) {
    CHAT(
        label = "AI Super-Chat",
        icon = Icons.Rounded.Forum,
        tag = "tool_tab_chat",
        category = AiToolCategory.ASSISTANTS,
        badgeLabel = "ALL-IN-ONE",
        shortSummary = "Chat, Photo/PDF (+) upload, Glowing Voice Orb, Search & Maps"
    ),
    VOICE_ORB_STUDIO(
        label = "Blue Pulse & Voice",
        icon = Icons.Rounded.GraphicEq,
        tag = "tool_tab_voice_orb",
        category = AiToolCategory.ASSISTANTS,
        badgeLabel = "ORB AI",
        shortSummary = "Glowing Voice Orb, Hands-Free Blue Pulse & Audio Transcribe"
    ),
    CREATOR_TOOLKIT(
        label = "Creator & Career Kit",
        icon = Icons.Rounded.Workspaces,
        tag = "tool_tab_creator_kit",
        category = AiToolCategory.CREATORS_BUILDERS,
        badgeLabel = "NEW",
        shortSummary = "Resume/CV Builder, Code Debugger, Reels Script & Pro Emails"
    ),
    APP_WEB_STUDIO(
        label = "AI Web & App Builder",
        icon = Icons.Rounded.Code,
        tag = "tool_tab_app_builder",
        category = AiToolCategory.CREATORS_BUILDERS,
        badgeLabel = "BUILD",
        shortSummary = "Generate full website & mobile app blueprints + runnable code"
    ),
    IMAGE_ART_STUDIO(
        label = "Image & Art Studio",
        icon = Icons.Rounded.Image,
        tag = "tool_tab_image_studio",
        category = AiToolCategory.CREATORS_BUILDERS,
        badgeLabel = "1K ART",
        shortSummary = "Create 1K visuals, slide art & AI photo edits with Nano Banana"
    ),
    STUDY_BRAIN_LAB(
        label = "Mind Map, Charts & Quiz",
        icon = Icons.Rounded.AccountTree,
        tag = "tool_tab_study_brain",
        category = AiToolCategory.STUDY_CREATIVE,
        badgeLabel = "4-IN-1",
        shortSummary = "Mind Maps, Infographics Charts, Flashcards & Doc -> PPT"
    ),
    ONLINE_STUDY(
        label = "Online Study",
        icon = Icons.Rounded.School,
        tag = "tool_tab_online_study",
        category = AiToolCategory.STUDY_CREATIVE,
        badgeLabel = "LIVE",
        shortSummary = "Live PPT, Cybersecurity & Coding interactive classrooms"
    ),
    TRANSLATOR_COACH(
        label = "Translate, Podcast & Coach",
        icon = Icons.Rounded.Translate,
        tag = "tool_tab_translate_coach",
        category = AiToolCategory.HELP_SUPPORT,
        badgeLabel = "PRO",
        shortSummary = "Translator, Audio Podcast, Fact-Check, Pitch & Cyber Game"
    ),
    SUPPORT_FEEDBACK(
        label = "Support & Help",
        icon = Icons.Rounded.SupportAgent,
        tag = "tool_tab_support",
        category = AiToolCategory.HELP_SUPPORT,
        badgeLabel = "DESK",
        shortSummary = "Official Instagram/WhatsApp + AI Support Desk"
    )
}

private enum class StudioStudyTab(val label: String, val icon: ImageVector) {
    MIND_MAP("Mind Map", Icons.Rounded.AccountTree),
    CHARTS("Data Charts", Icons.Rounded.BarChart),
    FLASHCARDS("Flashcards", Icons.Rounded.Quiz),
    DOC_TO_DECK("Doc -> PPT", Icons.Rounded.Description)
}

private enum class StudioVoiceTab(val label: String, val icon: ImageVector) {
    BLUE_PULSE("Blue Pulse", Icons.Rounded.GraphicEq),
    LIVE_VOICE("Live Voice", Icons.Rounded.RecordVoiceOver),
    TRANSCRIBE("Transcribe", Icons.Rounded.Mic)
}

private enum class StudioCoachTab(val label: String, val icon: ImageVector) {
    TRANSLATOR("Translate", Icons.Rounded.Translate),
    PODCAST("Podcast", Icons.Rounded.Headphones),
    FACT_CHECK("Fact Check", Icons.Rounded.FactCheck),
    REHEARSAL("Pitch Coach", Icons.Rounded.Psychology),
    WHATSAPP("WhatsApp AI", Icons.Rounded.Chat),
    CYBER_GAME("Cyber Game", Icons.Rounded.SportsEsports)
}

@Composable
fun AiStudioScreen(
    aiToolsViewModel: AiToolsViewModel,
    onSendTopicToPpt: (String) -> Unit,
    requestedSection: AiToolSection? = null,
    onConsumeRequestedSection: () -> Unit = {},
    requestedChatMode: AiChatWorkspaceMode? = null,
    openVoiceOrbTrigger: Int = 0,
    onConsumeChatModeRequest: () -> Unit = {},
    currentUserId: String = "",
    isOwner: Boolean = false,
    studySessions: List<StudySession> = emptyList(),
    activeStudySession: StudySession? = null,
    studyDoubts: List<StudyDoubt> = emptyList(),
    studyParticipants: List<com.example.model.StudyParticipant> = emptyList(),
    activeInAppStudyRoomId: String? = null,
    myDecks: List<com.example.model.PresentationDeck> = emptyList(),
    isPublishingStudySession: Boolean = false,
    onSelectStudySession: (String) -> Unit = {},
    onStartLiveStudyClass: (
        title: String,
        track: StudyTrack,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String,
        liveStatus: StudySessionStatus
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateLiveStudyClass: (
        sessionId: String,
        title: String,
        track: StudyTrack,
        liveStatus: StudySessionStatus,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onEndLiveStudyClass: (StudySession) -> Unit = {},
    onDeleteLiveStudyClass: (String) -> Unit = {},
    onOpenInAppStudyRoom: (StudySession) -> Unit = {},
    onCloseInAppStudyRoom: (StudySession?) -> Unit = {},
    onUpdateStudyStage: (
        sessionId: String,
        cameraLive: Boolean?,
        micLive: Boolean?,
        liveStageMode: com.example.model.LiveStageMode?,
        liveTranscriptLine: String?,
        whiteboardJson: String?,
        liveSlidePayloadJson: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onPushStudyDeckSlide: (sessionId: String, deck: com.example.model.PresentationDeck, slideIndex: Int) -> Unit = { _, _, _ -> },
    onToggleStudyRaiseHand: (sessionId: String, raised: Boolean) -> Unit = { _, _ -> },
    onLowerStudentHand: (sessionId: String, participantUid: String) -> Unit = { _, _ -> },
    onPostStudyDoubt: (StudySession, String) -> Unit = { _, _ -> },
    onAnswerStudyDoubt: (sessionId: String, doubtId: String, replyText: String) -> Unit = { _, _, _ -> },
    generatingRecapSessionId: String? = null,
    onOpenClassRecapPpt: (StudySession) -> Unit = {},
    onGenerateClassRecapPpt: (StudySession) -> Unit = {},
    canManageSupport: Boolean = false,
    adminSettings: AdminSettings = AdminSettings(),
    mySupportTickets: List<SupportTicket> = emptyList(),
    allSupportTickets: List<SupportTicket> = emptyList(),
    isSubmittingSupport: Boolean = false,
    onSubmitSupportTicket: (
        category: SupportCategory,
        priority: SupportPriority,
        rating: Int,
        subject: String,
        message: String,
        includeDeviceContext: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onReplyToSupportTicket: (ticketId: String, status: SupportTicketStatus, replyText: String) -> Unit = { _, _, _ -> },
    onDeleteSupportTicket: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onOpenAppEvolution: () -> Unit = {}
) {
    var selectedSection by rememberSaveable { mutableStateOf(AiToolSection.CHAT) }
    var isDirectoryView by rememberSaveable { mutableStateOf(true) }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf<AiToolCategory?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showHubVoiceOrb by remember { mutableStateOf(false) }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            selectedSection = requestedSection
            isDirectoryView = false
            onConsumeRequestedSection()
        }
    }

    LaunchedEffect(requestedChatMode, openVoiceOrbTrigger) {
        if (requestedChatMode != null || openVoiceOrbTrigger > 0) {
            selectedSection = AiToolSection.CHAT
            isDirectoryView = false
        }
    }

    BackHandler(enabled = !isDirectoryView) {
        isDirectoryView = true
    }

    val chatMessages by aiToolsViewModel.chatMessages.collectAsStateWithLifecycle()
    val selectedChatModel by aiToolsViewModel.selectedChatModel.collectAsStateWithLifecycle()
    val selectedChatRole by aiToolsViewModel.selectedChatRole.collectAsStateWithLifecycle()
    val searchEnabled by aiToolsViewModel.searchGroundingEnabled.collectAsStateWithLifecycle()
    val mapsEnabled by aiToolsViewModel.mapsGroundingEnabled.collectAsStateWithLifecycle()
    val isChatSending by aiToolsViewModel.isChatSending.collectAsStateWithLifecycle()
    val pendingChatAttachment by aiToolsViewModel.pendingChatAttachment.collectAsStateWithLifecycle()
    val isAttachmentLoading by aiToolsViewModel.isAttachmentLoading.collectAsStateWithLifecycle()

    val imageStudioState by aiToolsViewModel.imageStudioState.collectAsStateWithLifecycle()
    val pickedEditBitmap by aiToolsViewModel.pickedEditBitmap.collectAsStateWithLifecycle()

    val liveVoiceState by aiToolsViewModel.liveVoiceState.collectAsStateWithLifecycle()
    val selectedLiveVoice by aiToolsViewModel.selectedLiveVoice.collectAsStateWithLifecycle()
    val liveTranscripts by aiToolsViewModel.liveTranscripts.collectAsStateWithLifecycle()

    val transcribeState by aiToolsViewModel.transcribeState.collectAsStateWithLifecycle()
    val studyMentorState by aiToolsViewModel.studyMentorState.collectAsStateWithLifecycle()
    val supportAiState by aiToolsViewModel.supportAiState.collectAsStateWithLifecycle()
    val bluePulseState by aiToolsViewModel.bluePulseState.collectAsStateWithLifecycle()
    val mindMapState by aiToolsViewModel.mindMapState.collectAsStateWithLifecycle()

    val mood = LocalAyzenixGlassMood.current

    if (showHubVoiceOrb) {
        AyzenixVoiceOrbDialog(
            onDismiss = { showHubVoiceOrb = false },
            onSendMessage = { query ->
                showHubVoiceOrb = false
                selectedSection = AiToolSection.CHAT
                isDirectoryView = false
                aiToolsViewModel.sendChatMessage(query)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            AnimatedContent(
                targetState = isDirectoryView,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 28 })
                        .togetherWith(fadeOut(tween(160)))
                },
                label = "studio_directory_vs_tool"
            ) { showDirectory ->
                if (showDirectory) {
                    StudioDirectoryHub(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedCategory = selectedCategoryFilter,
                        onSelectCategory = { selectedCategoryFilter = it },
                        onOpenTool = { section ->
                            selectedSection = section
                            isDirectoryView = false
                        },
                        onOpenVoiceOrb = { showHubVoiceOrb = true },
                        onRunQuickPrompt = { prompt ->
                            selectedSection = AiToolSection.CHAT
                            isDirectoryView = false
                            aiToolsViewModel.sendChatMessage(prompt)
                        },
                        onOpenAppEvolution = onOpenAppEvolution
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = mood.glassChromeTint,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(
                                            onClick = { isDirectoryView = true },
                                            modifier = Modifier.testTag("studio_back_to_directory_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "All Studio Workspaces",
                                                tint = mood.accentPrimary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(selectedSection.category.accentColor.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = selectedSection.icon,
                                                contentDescription = null,
                                                tint = selectedSection.category.accentColor,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedSection.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = selectedSection.category.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = selectedSection.category.accentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { isDirectoryView = true },
                                        modifier = Modifier.testTag("studio_all_tools_chip")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GridView,
                                            contentDescription = null,
                                            tint = mood.accentPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("All Hubs", color = mood.accentPrimary)
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AiToolSection.entries.forEach { section ->
                                        val selected = selectedSection == section
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedSection = section },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = section.icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(section.label, maxLines = 1) },
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = Color.White.copy(alpha = 0.16f),
                                                selectedBorderColor = section.category.accentColor
                                            ),
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = Color.White.copy(alpha = 0.05f),
                                                labelColor = Color.White.copy(alpha = 0.88f),
                                                iconColor = section.category.accentColor,
                                                selectedContainerColor = section.category.accentColor,
                                                selectedLabelColor = CyberVoid,
                                                selectedLeadingIconColor = CyberVoid
                                            ),
                                            modifier = Modifier.testTag(section.tag)
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = selectedSection,
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 24 })
                                        .togetherWith(fadeOut(tween(140)))
                                },
                                label = "ai_tool_section_transition"
                            ) { activeSection ->
                                when (activeSection) {
                                    AiToolSection.CHAT -> GeminiChatPanel(
                                        messages = chatMessages,
                                        selectedModel = selectedChatModel,
                                        selectedRole = selectedChatRole,
                                        searchEnabled = searchEnabled,
                                        mapsEnabled = mapsEnabled,
                                        isSending = isChatSending,
                                        onSelectModel = aiToolsViewModel::setChatModel,
                                        onSelectRole = aiToolsViewModel::setChatRole,
                                        onToggleSearch = aiToolsViewModel::toggleSearchGrounding,
                                        onToggleMaps = aiToolsViewModel::toggleMapsGrounding,
                                        onSendMessage = aiToolsViewModel::sendChatMessage,
                                        onClearChat = aiToolsViewModel::clearChat,
                                        onUseTextForPpt = onSendTopicToPpt,
                                        imageStudioState = imageStudioState,
                                        pickedEditBitmap = pickedEditBitmap,
                                        onPhotoPickedForEdit = aiToolsViewModel::onPhotoPickedForEdit,
                                        onClearPickedPhoto = aiToolsViewModel::clearPickedPhoto,
                                        onGenerateOrEditImage = aiToolsViewModel::generateOrEditImage,
                                        onShareGeneratedImage = aiToolsViewModel::shareGeneratedImage,
                                        bluePulseState = bluePulseState,
                                        onSelectBluePulseLanguage = aiToolsViewModel::setBluePulseLanguage,
                                        onToggleBluePulseHandsFree = aiToolsViewModel::setBluePulseHandsFree,
                                        onToggleBluePulseAutoSpeak = aiToolsViewModel::setBluePulseAutoSpeak,
                                        onBluePulseStageChange = aiToolsViewModel::updateBluePulseStage,
                                        onBluePulsePartialSpeech = aiToolsViewModel::updateBluePulsePartialSpeech,
                                        onBluePulseError = aiToolsViewModel::showBluePulseError,
                                        onSubmitBluePulseQuery = aiToolsViewModel::submitBluePulseQuery,
                                        onStartBluePulseAudioFallback = aiToolsViewModel::startBluePulseAudioFallbackRecording,
                                        onStopBluePulseAudioFallbackAndAsk = aiToolsViewModel::stopAndAskBluePulseAudioFallback,
                                        onClearBluePulseConversation = aiToolsViewModel::clearBluePulseConversation,
                                        liveVoiceState = liveVoiceState,
                                        selectedLiveVoice = selectedLiveVoice,
                                        liveTranscripts = liveTranscripts,
                                        onSelectLiveVoice = aiToolsViewModel::setLiveVoiceOption,
                                        onStartLiveVoice = aiToolsViewModel::startLiveVoiceConversation,
                                        onStopLiveVoice = aiToolsViewModel::stopLiveVoiceConversation,
                                        transcribeState = transcribeState,
                                        onStartTranscribeRecording = aiToolsViewModel::startAudioRecording,
                                        onStopAndTranscribe = aiToolsViewModel::stopAndTranscribeRecording,
                                        mindMapState = mindMapState,
                                        onGenerateMindMap = aiToolsViewModel::generateMindMap,
                                        onClearMindMap = aiToolsViewModel::clearMindMap,
                                        pendingAttachment = pendingChatAttachment,
                                        isAttachmentLoading = isAttachmentLoading,
                                        onAttachPhotoUri = aiToolsViewModel::attachPhotoToChat,
                                        onAttachCameraBitmap = aiToolsViewModel::attachCameraBitmapToChat,
                                        onAttachDocumentUri = aiToolsViewModel::attachDocumentToChat,
                                        onClearAttachment = aiToolsViewModel::clearPendingChatAttachment,
                                        requestedWorkspaceMode = requestedChatMode,
                                        openVoiceOrbTrigger = openVoiceOrbTrigger,
                                        onConsumeWorkspaceModeRequest = onConsumeChatModeRequest
                                    )

                                    AiToolSection.VOICE_ORB_STUDIO -> {
                                        var voiceTab by rememberSaveable { mutableStateOf(StudioVoiceTab.BLUE_PULSE) }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(bottom = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { showHubVoiceOrb = true },
                                                    leadingIcon = {
                                                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    },
                                                    label = { Text("Open Glowing Orb") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        containerColor = PlasmaViolet.copy(alpha = 0.25f),
                                                        labelColor = Color.White,
                                                        iconColor = NeonCyan
                                                    ),
                                                    modifier = Modifier.testTag("studio_open_voice_orb_chip")
                                                )
                                                StudioVoiceTab.entries.forEach { tab ->
                                                    val selected = voiceTab == tab
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { voiceTab = tab },
                                                        leadingIcon = {
                                                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        },
                                                        label = { Text(tab.label) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = NeonCyan,
                                                            selectedLabelColor = CyberVoid,
                                                            selectedLeadingIconColor = CyberVoid
                                                        )
                                                    )
                                                }
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                when (voiceTab) {
                                                    StudioVoiceTab.BLUE_PULSE -> BluePulseVoicePanel(
                                                        state = bluePulseState,
                                                        onSelectLanguage = aiToolsViewModel::setBluePulseLanguage,
                                                        onToggleHandsFree = aiToolsViewModel::setBluePulseHandsFree,
                                                        onToggleAutoSpeak = aiToolsViewModel::setBluePulseAutoSpeak,
                                                        onStageChange = aiToolsViewModel::updateBluePulseStage,
                                                        onPartialSpeech = aiToolsViewModel::updateBluePulsePartialSpeech,
                                                        onShowError = aiToolsViewModel::showBluePulseError,
                                                        onSubmitQuery = aiToolsViewModel::submitBluePulseQuery,
                                                        onStartAudioFallback = aiToolsViewModel::startBluePulseAudioFallbackRecording,
                                                        onStopAudioFallbackAndAsk = aiToolsViewModel::stopAndAskBluePulseAudioFallback,
                                                        onClearConversation = aiToolsViewModel::clearBluePulseConversation,
                                                        onUseTopicForPpt = onSendTopicToPpt
                                                    )
                                                    StudioVoiceTab.LIVE_VOICE -> LiveVoicePanel(
                                                        liveState = liveVoiceState,
                                                        selectedVoice = selectedLiveVoice,
                                                        transcripts = liveTranscripts,
                                                        onSelectVoice = aiToolsViewModel::setLiveVoiceOption,
                                                        onStartLive = aiToolsViewModel::startLiveVoiceConversation,
                                                        onStopLive = aiToolsViewModel::stopLiveVoiceConversation
                                                    )
                                                    StudioVoiceTab.TRANSCRIBE -> TranscribeAudioPanel(
                                                        transcribeState = transcribeState,
                                                        onStartRecording = aiToolsViewModel::startAudioRecording,
                                                        onStopAndTranscribe = aiToolsViewModel::stopAndTranscribeRecording,
                                                        onUseTopicForPpt = onSendTopicToPpt
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AiToolSection.CREATOR_TOOLKIT -> AiCreatorToolkitPanel(
                                        onSendToPpt = onSendTopicToPpt
                                    )

                                    AiToolSection.APP_WEB_STUDIO -> AiAppWebBuilderPanel()

                                    AiToolSection.IMAGE_ART_STUDIO -> ImageStudioPanel(
                                        studioState = imageStudioState,
                                        pickedPhoto = pickedEditBitmap,
                                        onPhotoPicked = aiToolsViewModel::onPhotoPickedForEdit,
                                        onClearPickedPhoto = aiToolsViewModel::clearPickedPhoto,
                                        onGenerateOrEdit = aiToolsViewModel::generateOrEditImage,
                                        onShareImage = aiToolsViewModel::shareGeneratedImage
                                    )

                                    AiToolSection.STUDY_BRAIN_LAB -> {
                                        var studyTab by rememberSaveable { mutableStateOf(StudioStudyTab.MIND_MAP) }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(bottom = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                StudioStudyTab.entries.forEach { tab ->
                                                    val selected = studyTab == tab
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { studyTab = tab },
                                                        leadingIcon = {
                                                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        },
                                                        label = { Text(tab.label) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = EmeraldAccent,
                                                            selectedLabelColor = CyberVoid,
                                                            selectedLeadingIconColor = CyberVoid
                                                        )
                                                    )
                                                }
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                when (studyTab) {
                                                    StudioStudyTab.MIND_MAP -> MindMapPanel(
                                                        mindMapState = mindMapState,
                                                        onGenerateMindMap = aiToolsViewModel::generateMindMap,
                                                        onClearMindMap = aiToolsViewModel::clearMindMap,
                                                        onSendTopicToPpt = onSendTopicToPpt
                                                    )
                                                    StudioStudyTab.CHARTS -> InfographicsChartPanel(onSendTopicToPpt = onSendTopicToPpt)
                                                    StudioStudyTab.FLASHCARDS -> FlashcardQuizPanel()
                                                    StudioStudyTab.DOC_TO_DECK -> DocumentToDeckPanel(onSendTopicToPpt = onSendTopicToPpt)
                                                }
                                            }
                                        }
                                    }

                                    AiToolSection.ONLINE_STUDY -> OnlineStudyPanel(
                                        currentUserId = currentUserId,
                                        isOwner = isOwner,
                                        studySessions = studySessions,
                                        activeSession = activeStudySession,
                                        doubts = studyDoubts,
                                        participants = studyParticipants,
                                        activeInAppStudyRoomId = activeInAppStudyRoomId,
                                        myDecks = myDecks,
                                        isPublishingClass = isPublishingStudySession,
                                        mentorState = studyMentorState,
                                        onSelectSession = onSelectStudySession,
                                        onStartLiveClass = onStartLiveStudyClass,
                                        onUpdateLiveClass = onUpdateLiveStudyClass,
                                        onEndLiveClass = onEndLiveStudyClass,
                                        onDeleteLiveClass = onDeleteLiveStudyClass,
                                        onOpenInAppRoom = onOpenInAppStudyRoom,
                                        onCloseInAppRoom = onCloseInAppStudyRoom,
                                        onUpdateStage = onUpdateStudyStage,
                                        onPushDeckSlide = onPushStudyDeckSlide,
                                        onToggleRaiseHand = onToggleStudyRaiseHand,
                                        onLowerStudentHand = onLowerStudentHand,
                                        onPostDoubt = onPostStudyDoubt,
                                        onAnswerDoubt = onAnswerStudyDoubt,
                                        generatingRecapSessionId = generatingRecapSessionId,
                                        onOpenClassRecapPpt = onOpenClassRecapPpt,
                                        onGenerateClassRecapPpt = onGenerateClassRecapPpt,
                                        onAskAiMentor = aiToolsViewModel::askStudyMentor,
                                        onSendTopicToPpt = onSendTopicToPpt,
                                        onShowMessage = onShowMessage
                                    )

                                    AiToolSection.TRANSLATOR_COACH -> {
                                        var coachTab by rememberSaveable { mutableStateOf(StudioCoachTab.TRANSLATOR) }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(bottom = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                StudioCoachTab.entries.forEach { tab ->
                                                    val selected = coachTab == tab
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { coachTab = tab },
                                                        leadingIcon = {
                                                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        },
                                                        label = { Text(tab.label) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = PlasmaViolet,
                                                            selectedLabelColor = Color.White,
                                                            selectedLeadingIconColor = Color.White
                                                        )
                                                    )
                                                }
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                when (coachTab) {
                                                    StudioCoachTab.TRANSLATOR -> MultilingualTranslatorPanel()
                                                    StudioCoachTab.PODCAST -> AudioPodcastPanel()
                                                    StudioCoachTab.FACT_CHECK -> FactCheckerPanel()
                                                    StudioCoachTab.REHEARSAL -> RehearsalCoachPanel()
                                                    StudioCoachTab.WHATSAPP -> WhatsAppAiPanel()
                                                    StudioCoachTab.CYBER_GAME -> CyberGamePanel()
                                                }
                                            }
                                        }
                                    }

                                    AiToolSection.SUPPORT_FEEDBACK -> FeedbackSupportPanel(
                                        currentUserId = currentUserId,
                                        canManageSupport = canManageSupport,
                                        adminSettings = adminSettings,
                                        supportAiState = supportAiState,
                                        myTickets = mySupportTickets,
                                        allTickets = allSupportTickets,
                                        isSubmitting = isSubmittingSupport,
                                        onAskAiSupport = { q -> aiToolsViewModel.askCustomerSupport(q, adminSettings) },
                                        onClearAiSupport = aiToolsViewModel::clearSupportAi,
                                        onSubmitTicket = onSubmitSupportTicket,
                                        onReplyToTicket = onReplyToSupportTicket,
                                        onDeleteTicket = onDeleteSupportTicket,
                                        onOpenAiHelp = { selectedSection = AiToolSection.CHAT },
                                        onShowMessage = onShowMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioDirectoryHub(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: AiToolCategory?,
    onSelectCategory: (AiToolCategory?) -> Unit,
    onOpenTool: (AiToolSection) -> Unit,
    onOpenVoiceOrb: () -> Unit,
    onRunQuickPrompt: (String) -> Unit,
    onOpenAppEvolution: () -> Unit
) {
    val mood = LocalAyzenixGlassMood.current
    val filteredTools = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        AiToolSection.entries.filter { tool ->
            val catMatch = selectedCategory == null || tool.category == selectedCategory
            val queryMatch = q.isBlank() ||
                tool.label.lowercase().contains(q) ||
                tool.shortSummary.lowercase().contains(q) ||
                tool.badgeLabel.lowercase().contains(q) ||
                tool.category.displayName.lowercase().contains(q)
            catMatch && queryMatch
        }
    }
    val grouped = remember(filteredTools) {
        AiToolCategory.entries.mapNotNull { cat ->
            val tools = filteredTools.filter { it.category == cat }
            if (tools.isEmpty()) null else cat to tools
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hero Banner + Quick Launch Action Row
        item {
            Surface(
                color = com.example.ui.theme.StudioSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, com.example.ui.theme.StudioHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.AyzenixAnimatedLogo(
                            size = 48.dp,
                            coreAccentOverride = mood.accentPrimary,
                            secondaryAccentOverride = mood.accentSecondary,
                            contentDescription = "FlashMind AI Studio crest"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FlashMind AI Studio",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${AiToolSection.entries.size} Workspaces • App Builder, Creator Kit, Voice Orb & Lab",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioQuickLaunchPill(
                            icon = Icons.Rounded.Forum,
                            label = "AI Chat +",
                            accent = mood.accentPrimary,
                            onClick = { onOpenTool(AiToolSection.CHAT) },
                            modifier = Modifier.testTag("studio_quick_chat")
                        )
                        StudioQuickLaunchPill(
                            icon = Icons.Rounded.Mic,
                            label = "Voice Orb",
                            accent = PlasmaViolet,
                            onClick = onOpenVoiceOrb,
                            modifier = Modifier.testTag("studio_quick_orb")
                        )
                        StudioQuickLaunchPill(
                            icon = Icons.Rounded.RocketLaunch,
                            label = "App Builder",
                            accent = EmeraldAccent,
                            onClick = { onOpenTool(AiToolSection.APP_WEB_STUDIO) },
                            modifier = Modifier.testTag("studio_quick_builder")
                        )
                        StudioQuickLaunchPill(
                            icon = Icons.Rounded.Workspaces,
                            label = "Creator Kit",
                            accent = StarAmber,
                            onClick = { onOpenTool(AiToolSection.CREATOR_TOOLKIT) },
                            modifier = Modifier.testTag("studio_quick_creator")
                        )
                    }
                }
            }
        }

        // 2. 1-Tap Prompt Launchpad
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "1-Tap FlashMind Launchpad",
                    style = MaterialTheme.typography.labelLarge,
                    color = mood.accentPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val starterPrompts = listOf(
                        "Build Quiz App Code" to "Write clean runnable HTML/CSS/JS code for a modern interactive quiz web app with score counter and dark neon UI.",
                        "Exam Revision Notes" to "Create crisp executive revision notes with top 5 exam questions and clear answers for Operating Systems & DBMS.",
                        "Startup Pitch Script" to "Write a sharp 60-second startup elevator pitch script covering problem, solution, market size, and traction.",
                        "Debug My Code" to "I want to debug a piece of code step-by-step. Tell me how to share it cleanly and check common pitfalls."
                    )
                    starterPrompts.forEach { (chipTitle, chipPrompt) ->
                        Surface(
                            color = com.example.ui.theme.StudioSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, com.example.ui.theme.StudioHairline),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onRunQuickPrompt(chipPrompt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = mood.accentPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = chipTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. App Evolution Timeline Banner
        item {
            Surface(
                color = com.example.ui.theme.StudioSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, com.example.ui.theme.StudioHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenAppEvolution)
                    .testTag("studio_app_evolution_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = "FlashMind Evolution Journey",
                        tint = mood.accentSecondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FlashMind Evolution Timeline",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Beyond Limits. Built in a Flash. • See how it evolved from v1",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                    Text(
                        text = "VIEW",
                        style = MaterialTheme.typography.labelMedium,
                        color = mood.accentSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 4. Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search Resume, App Builder, 1K Art, Voice, Quiz...") },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_search_input")
            )
        }

        // 5. Category Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${AiToolSection.entries.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.06f),
                        labelColor = Color.White,
                        selectedContainerColor = mood.accentPrimary,
                        selectedLabelColor = CyberVoid
                    )
                )
                AiToolCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(if (selected) null else cat) },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.06f),
                            labelColor = Color.White,
                            selectedContainerColor = cat.accentColor,
                            selectedLabelColor = CyberVoid
                        )
                    )
                }
            }
        }

        // 6. Categorized 2-Column Bento Cards
        grouped.forEach { (category, tools) ->
            item(key = "header_${category.name}") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(category.accentColor)
                    )
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${tools.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = category.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(category.accentColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            items(tools.chunked(2), key = { row -> row.joinToString("_") { it.name } }) { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTools.forEach { tool ->
                        StudioBentoToolCard(
                            tool = tool,
                            onClick = { onOpenTool(tool) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowTools.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun StudioQuickLaunchPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.15f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudioBentoToolCard(
    tool: AiToolSection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = LocalAyzenixGlassMood.current
    val accent = tool.category.accentColor
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "studio_card_scale"
    )

    Surface(
        color = mood.glassTint,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .ayzenixNeonBorder(width = 1.dp, shape = RoundedCornerShape(18.dp), alpha = 0.44f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(tool.tag)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = tool.label,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                val badgeColor = when (tool.badgeLabel) {
                    "NEW" -> StarAmber
                    "ALL-IN-ONE", "ORB AI" -> NeonCyan
                    "BUILD", "1K ART" -> PlasmaViolet
                    else -> accent
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.18f),
                    shape = CircleShape
                ) {
                    Text(
                        text = tool.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = tool.label,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tool.shortSummary,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
