package com.example.ui.screens.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.QuotaErrorSanitizer
import com.example.model.AiChatModelOption
import com.example.model.BluePulseLanguage
import com.example.model.BluePulseStage
import com.example.model.BluePulseUiState
import com.example.model.ChatAttachment
import com.example.model.ChatMessageItem
import com.example.model.ChatSystemRole
import com.example.model.ImageStudioUiState
import com.example.model.LiveTranscriptLine
import com.example.model.LiveVoiceOption
import com.example.model.LiveVoiceUiState
import com.example.model.MindMapUiState
import com.example.model.StudioAspectRatio
import com.example.model.TranscribeUiState
import com.example.security.SecurityUrlSanitizer
import com.example.ui.components.AyzenixQuotaPortalDialog
import com.example.ui.components.AyzenixVoiceOrbDialog
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.util.AiResponseFormatter

enum class AiChatWorkspaceMode(val label: String, val icon: ImageVector) {
    CHAT("AI Chat", Icons.Rounded.Forum),
    VOICE_HUB("Voice & Blue Pulse", Icons.Rounded.GraphicEq),
    IMAGE_GEN("Image Studio", Icons.Rounded.Image),
    STUDY_LAB("Study & Docs", Icons.Rounded.Quiz),
    MORE_AI("More AI Tools", Icons.Rounded.AutoFixHigh)
}

private enum class VoiceSubTool(val label: String, val icon: ImageVector) {
    BLUE_PULSE("Blue Pulse", Icons.Rounded.GraphicEq),
    LIVE_VOICE("Live Voice", Icons.Rounded.RecordVoiceOver),
    TRANSCRIBE("Transcribe", Icons.Rounded.Mic)
}

private enum class StudySubTool(val label: String, val icon: ImageVector) {
    FLASHCARDS("Flashcards", Icons.Rounded.Quiz),
    MIND_MAP("Mind Map", Icons.Rounded.AccountTree),
    DOC_TO_DECK("Doc -> PPT", Icons.Rounded.Description),
    CHARTS("Charts", Icons.Rounded.BarChart),
    FACT_CHECK("Fact Check", Icons.Rounded.FactCheck),
    REHEARSAL("Coach", Icons.Rounded.Psychology)
}

private enum class MoreSubTool(val label: String, val icon: ImageVector) {
    TRANSLATOR("Translate", Icons.Rounded.Translate),
    PODCAST("Podcast", Icons.Rounded.Headphones),
    WEB_BUILDER("App Builder", Icons.Rounded.Code),
    POLLS("Polls & Q&A", Icons.Rounded.Poll),
    WHATSAPP("WhatsApp AI", Icons.Rounded.Chat),
    CYBER_GAME("Cyber Game", Icons.Rounded.SportsEsports)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiChatPanel(
    messages: List<ChatMessageItem>,
    selectedModel: AiChatModelOption,
    selectedRole: ChatSystemRole,
    searchEnabled: Boolean,
    mapsEnabled: Boolean,
    isSending: Boolean,
    onSelectModel: (AiChatModelOption) -> Unit,
    onSelectRole: (ChatSystemRole) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onToggleMaps: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onUseTextForPpt: (String) -> Unit,
    // Merged Image Studio state & callbacks
    imageStudioState: ImageStudioUiState = ImageStudioUiState.Idle,
    pickedEditBitmap: Bitmap? = null,
    onPhotoPickedForEdit: (Uri) -> Unit = {},
    onClearPickedPhoto: () -> Unit = {},
    onGenerateOrEditImage: (String, StudioAspectRatio) -> Unit = { _, _ -> },
    onShareGeneratedImage: (Bitmap) -> Unit = {},
    // Merged Voice & Blue Pulse callbacks
    bluePulseState: BluePulseUiState = BluePulseUiState(),
    onSelectBluePulseLanguage: (BluePulseLanguage) -> Unit = {},
    onToggleBluePulseHandsFree: (Boolean) -> Unit = {},
    onToggleBluePulseAutoSpeak: (Boolean) -> Unit = {},
    onBluePulseStageChange: (BluePulseStage, String?) -> Unit = { _, _ -> },
    onBluePulsePartialSpeech: (String) -> Unit = {},
    onBluePulseError: (String) -> Unit = {},
    onSubmitBluePulseQuery: (String, (String) -> Unit) -> Unit = { _, _ -> },
    onStartBluePulseAudioFallback: () -> Unit = {},
    onStopBluePulseAudioFallbackAndAsk: ((String) -> Unit) -> Unit = {},
    onClearBluePulseConversation: () -> Unit = {},
    liveVoiceState: LiveVoiceUiState = LiveVoiceUiState.Idle,
    selectedLiveVoice: LiveVoiceOption = LiveVoiceOption.FENRIR,
    liveTranscripts: List<LiveTranscriptLine> = emptyList(),
    onSelectLiveVoice: (LiveVoiceOption) -> Unit = {},
    onStartLiveVoice: () -> Unit = {},
    onStopLiveVoice: () -> Unit = {},
    transcribeState: TranscribeUiState = TranscribeUiState.Idle,
    onStartTranscribeRecording: () -> Unit = {},
    onStopAndTranscribe: () -> Unit = {},
    // Merged Mind Map state & callbacks
    mindMapState: MindMapUiState = MindMapUiState.Idle,
    onGenerateMindMap: (String) -> Unit = {},
    onClearMindMap: () -> Unit = {},
    // Photo & File upload attachments in Chat
    pendingAttachment: ChatAttachment? = null,
    isAttachmentLoading: Boolean = false,
    onAttachPhotoUri: (Uri) -> Unit = {},
    onAttachCameraBitmap: (Bitmap) -> Unit = {},
    onAttachDocumentUri: (Uri) -> Unit = {},
    onClearAttachment: () -> Unit = {},
    // Optional direct mode or voice orb trigger
    requestedWorkspaceMode: AiChatWorkspaceMode? = null,
    openVoiceOrbTrigger: Int = 0,
    onConsumeWorkspaceModeRequest: () -> Unit = {}
) {
    val context = LocalContext.current
    val mood = LocalAyzenixGlassMood.current
    val listState = rememberLazyListState()
    var draft by rememberSaveable { mutableStateOf("") }
    var showVoiceOrb by rememberSaveable { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var attachmentPermissionMsg by remember { mutableStateOf<String?>(null) }
    var activeMode by rememberSaveable { mutableStateOf(AiChatWorkspaceMode.CHAT) }
    var voiceSubTool by rememberSaveable { mutableStateOf(VoiceSubTool.BLUE_PULSE) }
    var studySubTool by rememberSaveable { mutableStateOf(StudySubTool.FLASHCARDS) }
    var moreSubTool by rememberSaveable { mutableStateOf(MoreSubTool.TRANSLATOR) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachmentPermissionMsg = null
            onAttachPhotoUri(uri)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachmentPermissionMsg = null
            onAttachDocumentUri(uri)
        }
    }

    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            attachmentPermissionMsg = null
            onAttachCameraBitmap(bitmap)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            attachmentPermissionMsg = null
            cameraSnapLauncher.launch(null)
        } else {
            attachmentPermissionMsg = "Camera permission is needed to take a photo directly."
        }
    }

    if (showAttachmentSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF0B1224),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add to FlashMind Chat",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Upload any photo, camera snap, PDF or study file to summarize, explain, or generate slides.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChatPlusActionTile(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Photo",
                        subtitle = "Gallery image",
                        accent = NeonCyan,
                        onClick = {
                            showAttachmentSheet = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_plus_photo_option")
                    )
                    ChatPlusActionTile(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera",
                        subtitle = "Snap notes",
                        accent = EmeraldAccent,
                        onClick = {
                            showAttachmentSheet = false
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                cameraSnapLauncher.launch(null)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_plus_camera_option")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChatPlusActionTile(
                        icon = Icons.Rounded.UploadFile,
                        title = "Upload File",
                        subtitle = "PDF, TXT, CSV, Docs",
                        accent = Color(0xFF38BDF8),
                        onClick = {
                            showAttachmentSheet = false
                            documentPickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/*",
                                    "application/json",
                                    "image/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_plus_file_option")
                    )
                    ChatPlusActionTile(
                        icon = Icons.Rounded.Image,
                        title = "Create Art",
                        subtitle = "Image Studio 1K",
                        accent = Color(0xFFD8B4FE),
                        onClick = {
                            showAttachmentSheet = false
                            activeMode = AiChatWorkspaceMode.IMAGE_GEN
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_plus_image_gen_option")
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    LaunchedEffect(requestedWorkspaceMode) {
        if (requestedWorkspaceMode != null) {
            activeMode = requestedWorkspaceMode
            onConsumeWorkspaceModeRequest()
        }
    }

    LaunchedEffect(openVoiceOrbTrigger) {
        if (openVoiceOrbTrigger > 0) {
            activeMode = AiChatWorkspaceMode.CHAT
            showVoiceOrb = true
        }
    }

    if (showVoiceOrb) {
        AyzenixVoiceOrbDialog(
            onDismiss = { showVoiceOrb = false },
            onSendMessage = { query ->
                showVoiceOrb = false
                activeMode = AiChatWorkspaceMode.CHAT
                onSendMessage(query)
            }
        )
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty() && activeMode == AiChatWorkspaceMode.CHAT) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // Unified All-in-One AI Chat Mode Strip
        Surface(
            color = Color(0xFF070E1F).copy(alpha = 0.78f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mood.accentPrimary.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AiChatWorkspaceMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { activeMode = mode },
                        leadingIcon = {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = mode.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = Color.White.copy(alpha = 0.85f),
                            iconColor = mood.accentPrimary,
                            selectedContainerColor = mood.accentPrimary,
                            selectedLabelColor = CyberVoid,
                            selectedLeadingIconColor = CyberVoid
                        ),
                        modifier = Modifier.testTag("chat_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeMode,
            transitionSpec = {
                fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
            },
            label = "unified_ai_chat_mode",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                AiChatWorkspaceMode.CHAT -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Model, Role, and Search/Maps Grounding Controls
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AiChatModelOption.entries.forEach { model ->
                                    FilterChip(
                                        selected = selectedModel == model,
                                        onClick = { onSelectModel(model) },
                                        label = { Text(model.label, maxLines = 1) }
                                    )
                                }
                                IconButton(
                                    onClick = onClearChat,
                                    modifier = Modifier.testTag("chat_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Clear conversation",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = searchEnabled,
                                    onClick = { onToggleSearch(!searchEnabled) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Google Search") },
                                    modifier = Modifier.testTag("toggle_search_grounding")
                                )
                                FilterChip(
                                    selected = mapsEnabled,
                                    onClick = { onToggleMaps(!mapsEnabled) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Google Maps") },
                                    modifier = Modifier.testTag("toggle_maps_grounding")
                                )
                                ChatSystemRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = selectedRole == role,
                                        onClick = { onSelectRole(role) },
                                        label = { Text(role.label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubbleItem(
                                    message = msg,
                                    onOpenUri = { uri ->
                                        val safeUri = SecurityUrlSanitizer.sanitizeExternalWebUrl(uri)
                                        if (safeUri.isNotBlank()) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUri)))
                                            }
                                        }
                                    },
                                    onUseForPpt = {
                                        val topicSnippet = msg.text.lineSequence().firstOrNull { it.isNotBlank() }
                                            ?.take(80)?.trim().orEmpty()
                                        if (topicSnippet.isNotBlank()) onUseTextForPpt(topicSnippet)
                                    }
                                )
                            }
                        }

                        // Staged Photo / File Attachment Preview Strip + Smart 1-Tap Actions
                        if (attachmentPermissionMsg != null) {
                            Text(
                                text = attachmentPermissionMsg.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCrimson,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        if (isAttachmentLoading) {
                            Surface(
                                color = Color(0xFF0A1429),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonCyan)
                                    Text(
                                        text = "Loading attachment for FlashMind AI...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        } else if (pendingAttachment != null) {
                            val sizeLabel = remember(pendingAttachment.sizeBytes) {
                                val kb = (pendingAttachment.sizeBytes / 1024L).coerceAtLeast(1L)
                                if (kb >= 1024L) "${"%.1f".format(kb / 1024f)} MB" else "$kb KB"
                            }
                            Surface(
                                color = Color(0xFF0A1429).copy(alpha = 0.92f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, mood.accentPrimary.copy(alpha = 0.52f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("chat_attachment_preview_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (pendingAttachment.previewBitmap != null) {
                                            Image(
                                                bitmap = pendingAttachment.previewBitmap.asImageBitmap(),
                                                contentDescription = pendingAttachment.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF38BDF8).copy(alpha = 0.18f))
                                                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (pendingAttachment.mimeType.contains("pdf")) {
                                                        Icons.Rounded.PictureAsPdf
                                                    } else {
                                                        Icons.Rounded.Description
                                                    },
                                                    contentDescription = pendingAttachment.displayName,
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pendingAttachment.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${if (pendingAttachment.isImage) "Photo" else "File"} • $sizeLabel • Ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan
                                            )
                                        }
                                        IconButton(
                                            onClick = onClearAttachment,
                                            modifier = Modifier.testTag("chat_clear_attachment_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove attachment",
                                                tint = NeonCrimson
                                            )
                                        }
                                    }

                                    // 1-Tap Quick Actions for uploaded photo/file
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val quickPrompts = listOf(
                                            "Summarize" to "Summarize this cleanly in executive bullet points with key takeaways.",
                                            "Explain Simply" to "Explain everything inside this step-by-step in clear simple English/Hinglish.",
                                            "PPT Outline" to "Extract a clean 6-slide PPT presentation outline with titles and bullet points from this.",
                                            "Study Q&A" to "Create 5 important study questions and concise answers based on this."
                                        )
                                        quickPrompts.forEach { (chipLabel, chipPrompt) ->
                                            Surface(
                                                color = NeonCyan.copy(alpha = 0.14f),
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable(enabled = !isSending) {
                                                        draft = ""
                                                        onSendMessage(chipPrompt)
                                                    }
                                            ) {
                                                Text(
                                                    text = chipLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Unified Composer with Gemini/ChatGPT-style (+) Upload Button + Glowing Microphone Orb Button
                        val micInfinite = rememberInfiniteTransition(label = "mic_pulse")
                        val micPulseScale by micInfinite.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.09f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "mic_btn_scale"
                        )
                        val canSend = (draft.isNotBlank() || pendingAttachment != null) && !isSending && !isAttachmentLoading

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Gemini / ChatGPT style (+) Upload Photo / File / Camera / Art Button
                            Surface(
                                color = mood.accentPrimary.copy(alpha = 0.16f),
                                shape = CircleShape,
                                border = BorderStroke(1.2.dp, mood.accentPrimary.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isSending) { showAttachmentSheet = true }
                                    .testTag("chat_plus_attachment_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Upload photo, file or camera snap",
                                        tint = mood.accentPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = {
                                    Text(
                                        when {
                                            pendingAttachment != null -> "Ask anything or tap Summarize..."
                                            mapsEnabled -> "Ask places on Maps..."
                                            searchEnabled -> "Ask with Google Search..."
                                            else -> "Message ${selectedModel.label}..."
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                maxLines = 3,
                                colors = AyzenixDefaults.cyberTextFieldColors(),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_prompt_input")
                            )

                            // Blue Pulse Glowing Microphone Orb Button right beside typing box
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(micPulseScale)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                mood.accentPrimary.copy(alpha = 0.35f),
                                                PlasmaViolet.copy(alpha = 0.24f),
                                                CyberVoid
                                            )
                                        )
                                    )
                                    .border(1.5.dp, mood.accentPrimary.copy(alpha = 0.85f), CircleShape)
                                    .clickable { showVoiceOrb = true }
                                    .testTag("chat_open_blue_pulse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Open Blue Pulse Voice Orb",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Surface(
                                color = if (canSend) NeonCyan else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canSend) {
                                        val toSend = draft
                                        draft = ""
                                        onSendMessage(toSend)
                                    }
                                    .testTag("chat_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isSending) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send message",
                                            tint = if (canSend) CyberVoid else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AiChatWorkspaceMode.VOICE_HUB -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceSubTool.entries.forEach { sub ->
                                val selected = voiceSubTool == sub
                                FilterChip(
                                    selected = selected,
                                    onClick = { voiceSubTool = sub },
                                    leadingIcon = {
                                        Icon(sub.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(sub.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan,
                                        selectedLabelColor = CyberVoid,
                                        selectedLeadingIconColor = CyberVoid
                                    )
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showVoiceOrb = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Glowing Orb") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = PlasmaViolet.copy(alpha = 0.22f),
                                    labelColor = Color.White,
                                    iconColor = NeonCyan
                                )
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            when (voiceSubTool) {
                                VoiceSubTool.BLUE_PULSE -> BluePulseVoicePanel(
                                    state = bluePulseState,
                                    onSelectLanguage = onSelectBluePulseLanguage,
                                    onToggleHandsFree = onToggleBluePulseHandsFree,
                                    onToggleAutoSpeak = onToggleBluePulseAutoSpeak,
                                    onStageChange = onBluePulseStageChange,
                                    onPartialSpeech = onBluePulsePartialSpeech,
                                    onShowError = onBluePulseError,
                                    onSubmitQuery = onSubmitBluePulseQuery,
                                    onStartAudioFallback = onStartBluePulseAudioFallback,
                                    onStopAudioFallbackAndAsk = onStopBluePulseAudioFallbackAndAsk,
                                    onClearConversation = onClearBluePulseConversation,
                                    onUseTopicForPpt = onUseTextForPpt
                                )
                                VoiceSubTool.LIVE_VOICE -> LiveVoicePanel(
                                    liveState = liveVoiceState,
                                    selectedVoice = selectedLiveVoice,
                                    transcripts = liveTranscripts,
                                    onSelectVoice = onSelectLiveVoice,
                                    onStartLive = onStartLiveVoice,
                                    onStopLive = onStopLiveVoice
                                )
                                VoiceSubTool.TRANSCRIBE -> TranscribeAudioPanel(
                                    transcribeState = transcribeState,
                                    onStartRecording = onStartTranscribeRecording,
                                    onStopAndTranscribe = onStopAndTranscribe,
                                    onUseTopicForPpt = onUseTextForPpt
                                )
                            }
                        }
                    }
                }

                AiChatWorkspaceMode.IMAGE_GEN -> {
                    ImageStudioPanel(
                        studioState = imageStudioState,
                        pickedPhoto = pickedEditBitmap,
                        onPhotoPicked = onPhotoPickedForEdit,
                        onClearPickedPhoto = onClearPickedPhoto,
                        onGenerateOrEdit = onGenerateOrEditImage,
                        onShareImage = onShareGeneratedImage
                    )
                }

                AiChatWorkspaceMode.STUDY_LAB -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudySubTool.entries.forEach { sub ->
                                val selected = studySubTool == sub
                                FilterChip(
                                    selected = selected,
                                    onClick = { studySubTool = sub },
                                    leadingIcon = {
                                        Icon(sub.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(sub.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldAccent,
                                        selectedLabelColor = CyberVoid,
                                        selectedLeadingIconColor = CyberVoid
                                    )
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            when (studySubTool) {
                                StudySubTool.FLASHCARDS -> FlashcardQuizPanel()
                                StudySubTool.MIND_MAP -> MindMapPanel(
                                    mindMapState = mindMapState,
                                    onGenerateMindMap = onGenerateMindMap,
                                    onClearMindMap = onClearMindMap,
                                    onSendTopicToPpt = onUseTextForPpt
                                )
                                StudySubTool.DOC_TO_DECK -> DocumentToDeckPanel(onSendTopicToPpt = onUseTextForPpt)
                                StudySubTool.CHARTS -> InfographicsChartPanel(onSendTopicToPpt = onUseTextForPpt)
                                StudySubTool.FACT_CHECK -> FactCheckerPanel()
                                StudySubTool.REHEARSAL -> RehearsalCoachPanel()
                            }
                        }
                    }
                }

                AiChatWorkspaceMode.MORE_AI -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoreSubTool.entries.forEach { sub ->
                                val selected = moreSubTool == sub
                                FilterChip(
                                    selected = selected,
                                    onClick = { moreSubTool = sub },
                                    leadingIcon = {
                                        Icon(sub.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(sub.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlasmaViolet,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    )
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            when (moreSubTool) {
                                MoreSubTool.TRANSLATOR -> MultilingualTranslatorPanel()
                                MoreSubTool.PODCAST -> AudioPodcastPanel()
                                MoreSubTool.WEB_BUILDER -> AiAppWebBuilderPanel()
                                MoreSubTool.POLLS -> LivePollsQnAPanel()
                                MoreSubTool.WHATSAPP -> WhatsAppAiPanel()
                                MoreSubTool.CYBER_GAME -> CyberGamePanel()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageItem,
    onOpenUri: (String) -> Unit,
    onUseForPpt: () -> Unit
) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .border(
                    width = 1.dp,
                    color = if (message.isUser) NeonCyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isUser) 18.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 18.dp
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (message.attachmentLabel != null) {
                    Surface(
                        color = CyberVoid.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.38f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (message.attachmentPreview != null) {
                                Image(
                                    bitmap = message.attachmentPreview.asImageBitmap(),
                                    contentDescription = message.attachmentLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = if (message.attachmentIsImage) Icons.Rounded.Image else Icons.Rounded.Description,
                                    contentDescription = message.attachmentLabel,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = message.attachmentLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (message.text.isBlank() && message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Thinking...", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    var showPortal by remember { mutableStateOf(false) }
                    if (showPortal) {
                        AyzenixQuotaPortalDialog(onDismiss = { showPortal = false })
                    }
                    val cleanText = remember(message.text) {
                        QuotaErrorSanitizer.sanitizeRawMessage(message.text) ?: message.text
                    }
                    val formattedDisplay = remember(cleanText, message.isUser) {
                        if (message.isUser) {
                            AnnotatedString(cleanText)
                        } else {
                            AiResponseFormatter.formatProfessionalAnnotatedReply(
                                raw = cleanText,
                                headingColor = NeonCyan,
                                bulletColor = NeonCyan,
                                boldColor = Color.White,
                                codeTextColor = Color(0xFFA5F3FC),
                                codeBgColor = NeonCyan.copy(alpha = 0.14f)
                            )
                        }
                    }
                    val hasPortalHint = remember(cleanText) {
                        !message.isUser && QuotaErrorSanitizer.containsPortalOrQuotaHint(cleanText)
                    }
                    Text(
                        text = formattedDisplay,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (hasPortalHint) {
                        TextButton(
                            onClick = { showPortal = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("chat_open_ayzenix_portal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Open AYZENIX Quota Website",
                                color = NeonCyan,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (message.webSources.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sources",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            message.webSources.take(5).forEach { src ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenUri(src.uri) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = src.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 160.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (message.mapsPlaces.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Google Maps",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            fontStyle = FontStyle.Normal,
                            color = Color.White,
                            maxLines = 1
                        )
                        message.mapsPlaces.take(5).forEach { place ->
                            val targetUri = place.uri.ifBlank {
                                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(place.title)}"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenUri(targetUri) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = NeonCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = place.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "Open in Google Maps",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!message.isUser && !message.isStreaming && message.text.length > 15 && message.id != "welcome") {
                    val clipboard = LocalClipboardManager.current
                    var copiedReply by remember(message.id) { mutableStateOf(false) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onUseForPpt,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use as PPT Topic", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(
                            onClick = {
                                val plain = AiResponseFormatter.formatProfessionalPlainText(message.text)
                                clipboard.setText(AnnotatedString(plain))
                                copiedReply = true
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("chat_copy_reply_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy clean reply",
                                tint = if (copiedReply) EmeraldAccent else NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (copiedReply) "Copied" else "Copy",
                                color = if (copiedReply) EmeraldAccent else NeonCyan,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatPlusActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

