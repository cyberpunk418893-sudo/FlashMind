package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiToolsRepository
import com.example.data.AudioRecorderHelper
import com.example.data.QuotaErrorSanitizer
import com.example.data.isTransientToolsAiFailure
import com.example.model.AiChatModelOption
import com.example.model.BluePulseLanguage
import com.example.model.BluePulseStage
import com.example.model.BluePulseTurn
import com.example.model.BluePulseUiState
import com.example.model.ChatAttachment
import com.example.model.ChatMessageItem
import com.example.model.ChatSystemRole
import com.example.model.ImageStudioUiState
import com.example.model.LiveTranscriptLine
import com.example.model.LiveVoiceOption
import com.example.model.LiveVoiceUiState
import com.example.model.MapsPlaceLink
import com.example.model.MindMapUiState
import com.example.model.AdminSettings
import com.example.model.StudioAspectRatio
import com.example.model.StudyMentorUiState
import com.example.model.StudyTrack
import com.example.model.SupportAiAssistantState
import com.example.model.TranscribeUiState
import com.example.model.WebSourceLink
import com.google.firebase.ai.Chat
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.UUID

import com.example.model.BluePulseCopilotAction
import com.example.model.BluePulseCopilotResponse
import com.example.security.ConductDisciplineGuard

private const val TAG = "AiToolsViewModel"

sealed interface AiToolsEvent {
    data class ShowMessage(val message: String) : AiToolsEvent
    data class ShareImageUri(val uri: Uri, val fileName: String) : AiToolsEvent
    data class ExecuteCopilotCommand(val decision: BluePulseCopilotResponse) : AiToolsEvent
    data class ConductViolationDetected(val offendingText: String, val sourceFeature: String) : AiToolsEvent
}

@OptIn(PublicPreviewAPI::class)
class AiToolsViewModel(
    private val repository: AiToolsRepository,
    private val audioRecorder: AudioRecorderHelper,
    private val appContext: Context
) : ViewModel() {

    // --- 1. Gemini Chatbot + Search & Maps Grounding ---
    private val _selectedChatModel = MutableStateFlow(AiChatModelOption.HYDROGEN_4)
    val selectedChatModel: StateFlow<AiChatModelOption> = _selectedChatModel.asStateFlow()

    private val _selectedChatRole = MutableStateFlow(ChatSystemRole.PRESENTATION_COACH)
    val selectedChatRole: StateFlow<ChatSystemRole> = _selectedChatRole.asStateFlow()

    private val _searchGroundingEnabled = MutableStateFlow(false)
    val searchGroundingEnabled: StateFlow<Boolean> = _searchGroundingEnabled.asStateFlow()

    private val _mapsGroundingEnabled = MutableStateFlow(false)
    val mapsGroundingEnabled: StateFlow<Boolean> = _mapsGroundingEnabled.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessageItem(
                id = "welcome",
                isUser = false,
                text = "Welcome to AYZENIX AI (Ayush's AI Model). Ask anything, brainstorm slide research with live search, or explore places on Maps."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessageItem>> = _chatMessages.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private var stagedAttachmentPayload: AiToolsRepository.LoadedChatAttachment? = null
    private val _pendingChatAttachment = MutableStateFlow<ChatAttachment?>(null)
    val pendingChatAttachment: StateFlow<ChatAttachment?> = _pendingChatAttachment.asStateFlow()

    private val _isAttachmentLoading = MutableStateFlow(false)
    val isAttachmentLoading: StateFlow<Boolean> = _isAttachmentLoading.asStateFlow()

    private var activeChat: Chat? = null
    private var chatJob: Job? = null

    // --- 2. Image Studio (Create & Edit with gemini-nano-banana-2.1) ---
    private val _imageStudioState = MutableStateFlow<ImageStudioUiState>(ImageStudioUiState.Idle)
    val imageStudioState: StateFlow<ImageStudioUiState> = _imageStudioState.asStateFlow()

    private val _pickedEditBitmap = MutableStateFlow<Bitmap?>(null)
    val pickedEditBitmap: StateFlow<Bitmap?> = _pickedEditBitmap.asStateFlow()

    // --- 3. Gemini Live Voice Conversation ---
    private val _liveVoiceState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceUiState> = _liveVoiceState.asStateFlow()

    private val _selectedLiveVoice = MutableStateFlow(LiveVoiceOption.FENRIR)
    val selectedLiveVoice: StateFlow<LiveVoiceOption> = _selectedLiveVoice.asStateFlow()

    private val _liveTranscripts = MutableStateFlow<List<LiveTranscriptLine>>(emptyList())
    val liveTranscripts: StateFlow<List<LiveTranscriptLine>> = _liveTranscripts.asStateFlow()

    private var liveSession: LiveSession? = null
    private var liveConnectJob: Job? = null

    // --- 4. Audio Transcription ---
    private val _transcribeState = MutableStateFlow<TranscribeUiState>(TranscribeUiState.Idle)
    val transcribeState: StateFlow<TranscribeUiState> = _transcribeState.asStateFlow()

    // --- 5. Online Study AI Mentor ---
    private val _studyMentorState = MutableStateFlow<StudyMentorUiState>(StudyMentorUiState.Idle)
    val studyMentorState: StateFlow<StudyMentorUiState> = _studyMentorState.asStateFlow()

    // --- 6. AI Customer Support Assistant ---
    private val _supportAiState = MutableStateFlow<SupportAiAssistantState>(SupportAiAssistantState.Idle)
    val supportAiState: StateFlow<SupportAiAssistantState> = _supportAiState.asStateFlow()

    // --- 7. Blue Pulse Voice-to-Voice AI Assistant ---
    private val _bluePulseState = MutableStateFlow(BluePulseUiState())
    val bluePulseState: StateFlow<BluePulseUiState> = _bluePulseState.asStateFlow()

    // --- 8. V25 AI Mind Map Studio ---
    private val _mindMapState = MutableStateFlow<MindMapUiState>(MindMapUiState.Idle)
    val mindMapState: StateFlow<MindMapUiState> = _mindMapState.asStateFlow()

    private var bluePulseQueryJob: Job? = null
    private var recordingTimerJob: Job? = null

    private val _events = MutableSharedFlow<AiToolsEvent>()
    val events: SharedFlow<AiToolsEvent> = _events.asSharedFlow()

    // --- Chat Actions ---
    fun setChatModel(model: AiChatModelOption) {
        if (_selectedChatModel.value != model) {
            _selectedChatModel.value = model
            activeChat = null
        }
    }

    fun setChatRole(role: ChatSystemRole) {
        if (_selectedChatRole.value != role) {
            _selectedChatRole.value = role
            activeChat = null
        }
    }

    fun toggleSearchGrounding(enabled: Boolean) {
        _searchGroundingEnabled.value = enabled
        activeChat = null
    }

    fun toggleMapsGrounding(enabled: Boolean) {
        _mapsGroundingEnabled.value = enabled
        activeChat = null
    }

    fun attachPhotoToChat(uri: Uri) {
        viewModelScope.launch {
            _isAttachmentLoading.value = true
            try {
                val loaded = repository.loadChatAttachmentFromUri(uri, forceImageMode = true)
                stagedAttachmentPayload = loaded
                _pendingChatAttachment.value = ChatAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = loaded.displayName,
                    mimeType = loaded.mimeType,
                    isImage = loaded.isImage,
                    previewBitmap = loaded.bitmap,
                    sizeBytes = loaded.sizeBytes
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Attach photo failed", e)
                _events.emit(AiToolsEvent.ShowMessage(e.localizedMessage ?: "Failed to attach photo."))
            } finally {
                _isAttachmentLoading.value = false
            }
        }
    }

    fun attachCameraBitmapToChat(bitmap: Bitmap) {
        val loaded = repository.prepareCameraChatAttachment(bitmap)
        stagedAttachmentPayload = loaded
        _pendingChatAttachment.value = ChatAttachment(
            id = UUID.randomUUID().toString(),
            displayName = loaded.displayName,
            mimeType = loaded.mimeType,
            isImage = true,
            previewBitmap = loaded.bitmap,
            sizeBytes = loaded.sizeBytes
        )
    }

    fun attachDocumentToChat(uri: Uri) {
        viewModelScope.launch {
            _isAttachmentLoading.value = true
            try {
                val loaded = repository.loadChatAttachmentFromUri(uri, forceImageMode = false)
                stagedAttachmentPayload = loaded
                _pendingChatAttachment.value = ChatAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = loaded.displayName,
                    mimeType = loaded.mimeType,
                    isImage = loaded.isImage,
                    previewBitmap = loaded.bitmap,
                    sizeBytes = loaded.sizeBytes
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Attach document failed", e)
                _events.emit(AiToolsEvent.ShowMessage(e.localizedMessage ?: "Failed to attach file."))
            } finally {
                _isAttachmentLoading.value = false
            }
        }
    }

    fun clearPendingChatAttachment() {
        stagedAttachmentPayload = null
        _pendingChatAttachment.value = null
    }

    fun clearChat() {
        chatJob?.cancel()
        activeChat = null
        stagedAttachmentPayload = null
        _pendingChatAttachment.value = null
        _isChatSending.value = false
        _chatMessages.value = listOf(
            ChatMessageItem(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "New conversation started with ${_selectedChatModel.value.label}."
            )
        )
    }

    fun sendChatMessage(rawPrompt: String) {
        val currentPayload = stagedAttachmentPayload
        val currentUiAttachment = _pendingChatAttachment.value
        val trimmed = rawPrompt.trim()
        if ((trimmed.isBlank() && currentPayload == null) || _isChatSending.value) return

        val prompt = trimmed.ifBlank {
            if (currentPayload?.isImage == true) {
                "Analyze this uploaded photo carefully and summarize all key information clearly."
            } else {
                "Summarize this uploaded file clearly in structured key points and highlight important takeaways."
            }
        }

        if (ConductDisciplineGuard.inspectText(prompt).isViolation) {
            viewModelScope.launch {
                _events.emit(AiToolsEvent.ConductViolationDetected(prompt, "Super-Chat AI"))
            }
            return
        }

        stagedAttachmentPayload = null
        _pendingChatAttachment.value = null

        val userMsg = ChatMessageItem(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
            attachmentLabel = currentUiAttachment?.displayName,
            attachmentIsImage = currentUiAttachment?.isImage == true,
            attachmentPreview = currentUiAttachment?.previewBitmap
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = ChatMessageItem(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        val previousMessagesSnapshot = _chatMessages.value
        _chatMessages.value = previousMessagesSnapshot + userMsg + placeholderMsg
        _isChatSending.value = true

        chatJob = viewModelScope.launch {
            val baseModel = _selectedChatModel.value
            val role = _selectedChatRole.value
            val baseSearch = _searchGroundingEnabled.value
            val baseMaps = _mapsGroundingEnabled.value
            val priorHistory = buildCleanChatHistory(previousMessagesSnapshot)

            val failoverConfigs = buildList {
                add(Triple(baseModel, baseSearch, baseMaps))
                add(Triple(AiChatModelOption.FLASH_LITE_35, baseSearch, baseMaps))
                add(Triple(AiChatModelOption.HYDROGEN_4, baseSearch, baseMaps))
                if (baseSearch || baseMaps) {
                    add(Triple(baseModel, false, false))
                    add(Triple(AiChatModelOption.FLASH_LITE_35, false, false))
                }
                add(Triple(AiChatModelOption.FLASH_38, false, false))
                add(Triple(AiChatModelOption.HYDROGEN_4, false, false))
            }.distinct()

            val accumulated = StringBuilder()
            val webSources = linkedMapOf<String, WebSourceLink>()
            val mapsPlaces = linkedMapOf<String, MapsPlaceLink>()
            val searchQueries = linkedSetOf<String>()
            var lastError: Exception? = null
            var succeeded = false

            try {
                for ((idx, config) in failoverConfigs.withIndex()) {
                    val (attemptModel, attemptSearch, attemptMaps) = config
                    val attemptTimeoutMs = if (idx == 0) 25_000L else 35_000L
                    val existingChat = activeChat
                    var session = if (idx == 0 && existingChat != null) {
                        existingChat
                    } else {
                        repository.createChatSession(
                            modelOption = attemptModel,
                            role = role,
                            enableSearchGrounding = attemptSearch,
                            enableMapsGrounding = attemptMaps,
                            initialHistory = priorHistory
                        )
                    }

                    try {
                        withTimeout(attemptTimeoutMs) {
                            repository.sendChatMessageStream(
                                chat = session,
                                message = prompt,
                                attachmentBytes = currentPayload?.bytes,
                                attachmentMimeType = currentPayload?.mimeType,
                                attachmentBitmap = currentPayload?.bitmap
                            ).collect { chunk ->
                                chunk.text?.let { accumulated.append(it) }
                                val grounded = repository.extractGrounding(chunk)
                                grounded.webSources.forEach { webSources[it.uri] = it }
                                grounded.mapsPlaces.forEach { mapsPlaces[it.placeId.ifBlank { it.uri }] = it }
                                searchQueries.addAll(grounded.searchQueries)

                                updateChatMessage(assistantMsgId) { msg ->
                                    msg.copy(
                                        text = accumulated.toString(),
                                        isStreaming = true,
                                        webSources = webSources.values.toList(),
                                        mapsPlaces = mapsPlaces.values.toList(),
                                        searchQueries = searchQueries.toList()
                                    )
                                }
                            }
                        }

                        if (accumulated.isBlank()) {
                            // If stream closed without text chunks (e.g. thought-only / empty SSE), run clean unary fallback
                            session = repository.createChatSession(
                                modelOption = attemptModel,
                                role = role,
                                enableSearchGrounding = attemptSearch,
                                enableMapsGrounding = attemptMaps,
                                initialHistory = priorHistory
                            )
                            val unaryResp = withTimeout(attemptTimeoutMs) {
                                repository.sendChatMessageUnary(
                                    chat = session,
                                    message = prompt,
                                    attachmentBytes = currentPayload?.bytes,
                                    attachmentMimeType = currentPayload?.mimeType,
                                    attachmentBitmap = currentPayload?.bitmap
                                )
                            }
                            unaryResp.text?.let { accumulated.append(it) }
                            val grounded = repository.extractGrounding(unaryResp)
                            grounded.webSources.forEach { webSources[it.uri] = it }
                            grounded.mapsPlaces.forEach { mapsPlaces[it.placeId.ifBlank { it.uri }] = it }
                            searchQueries.addAll(grounded.searchQueries)
                        }

                        activeChat = session
                        if (idx > 0) {
                            _selectedChatModel.value = attemptModel
                            _searchGroundingEnabled.value = attemptSearch
                            _mapsGroundingEnabled.value = attemptMaps
                        }
                        succeeded = true
                        break
                    } catch (e: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        if (accumulated.isNotEmpty()) throw e
                        lastError = e
                        activeChat = null
                        Log.w(TAG, "Chat timed out on ${attemptModel.modelId}; failing over", e)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val isFailoverWorthy = isTransientToolsAiFailure(e) ||
                            QuotaErrorSanitizer.isQuotaOrRateLimitError(e) ||
                            QuotaErrorSanitizer.isBlazeOrZeroLimitError(e)
                        if (accumulated.isNotEmpty() || !isFailoverWorthy) throw e

                        // Try unary recovery on the same model before failing over if stream threw UnknownException
                        var unaryRecovered = false
                        if (idx == 0 && e is com.google.firebase.ai.type.UnknownException) {
                            try {
                                val recoverySession = repository.createChatSession(
                                    modelOption = attemptModel,
                                    role = role,
                                    enableSearchGrounding = false,
                                    enableMapsGrounding = false,
                                    initialHistory = priorHistory
                                )
                                val unaryResp = withTimeout(attemptTimeoutMs) {
                                    repository.sendChatMessageUnary(
                                        chat = recoverySession,
                                        message = prompt,
                                        attachmentBytes = currentPayload?.bytes,
                                        attachmentMimeType = currentPayload?.mimeType,
                                        attachmentBitmap = currentPayload?.bitmap
                                    )
                                }
                                val unaryText = unaryResp.text
                                if (!unaryText.isNullOrBlank()) {
                                    accumulated.append(unaryText)
                                    val grounded = repository.extractGrounding(unaryResp)
                                    grounded.webSources.forEach { webSources[it.uri] = it }
                                    grounded.mapsPlaces.forEach { mapsPlaces[it.placeId.ifBlank { it.uri }] = it }
                                    searchQueries.addAll(grounded.searchQueries)
                                    activeChat = recoverySession
                                    succeeded = true
                                    unaryRecovered = true
                                }
                            } catch (recoveryErr: CancellationException) {
                                throw recoveryErr
                            } catch (recoveryErr: Exception) {
                                Log.w(TAG, "Unary chat recovery on ${attemptModel.modelId} also failed", recoveryErr)
                            }
                        }
                        if (unaryRecovered) break

                        lastError = e
                        activeChat = null
                        Log.w(TAG, "Chat hit transient/unknown error on ${attemptModel.modelId}: ${e::class.java.simpleName} (${e.message}); failing over", e)
                    }

                    if (idx < failoverConfigs.lastIndex) {
                        delay(300L)
                    }
                }

                if (succeeded) {
                    val finalText = accumulated.toString().ifBlank {
                        "I didn't receive a text response. Try rephrasing your prompt."
                    }
                    updateChatMessage(assistantMsgId) { msg ->
                        msg.copy(
                            text = finalText,
                            isStreaming = false,
                            webSources = webSources.values.toList(),
                            mapsPlaces = mapsPlaces.values.toList(),
                            searchQueries = searchQueries.toList()
                        )
                    }
                } else {
                    throw lastError ?: IllegalStateException("All AYZENIX chat models are temporarily busy.")
                }
            } catch (e: TimeoutCancellationException) {
                activeChat = null
                Log.e(TAG, "Chat response timed out", e)
                updateChatMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = accumulated.toString().ifBlank { "Request timed out. Please retry or switch to AYZENIX Lite." },
                        isStreaming = false
                    )
                }
            } catch (e: QuotaExceededException) {
                activeChat = null
                Log.e(TAG, "Quota exceeded", e)
                updateChatMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = QuotaErrorSanitizer.sanitizeAiError(e),
                        isStreaming = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                activeChat = null
                Log.e(TAG, "Chat generation failed (${e::class.java.simpleName}, cause=${e.cause})", e)
                updateChatMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to reach AYZENIX AI."),
                        isStreaming = false
                    )
                }
            } finally {
                _isChatSending.value = false
            }
        }
    }

    private fun buildCleanChatHistory(messages: List<ChatMessageItem>): List<Content> {
        val pairs = mutableListOf<Content>()
        var pendingUser: ChatMessageItem? = null
        for (msg in messages) {
            if (msg.id.startsWith("welcome") || msg.isStreaming || msg.text.isBlank()) continue
            val isErrorLike = !msg.isUser && (
                msg.text.startsWith("Failed to reach AYZENIX AI") ||
                    msg.text.startsWith("Request timed out") ||
                    msg.text.startsWith("AYZENIX AI capacity limit") ||
                    msg.text.startsWith("AYZENIX AI stream was interrupted") ||
                    msg.text.startsWith("AYZENIX AI security verification") ||
                    msg.text.startsWith("Network connection issue")
                )
            if (isErrorLike) {
                pendingUser = null
                continue
            }
            if (msg.isUser) {
                pendingUser = msg
            } else if (pendingUser != null) {
                val uText = pendingUser.text.take(2500)
                val mText = msg.text.take(4000)
                pairs += content("user") { text(uText) }
                pairs += content("model") { text(mText) }
                pendingUser = null
            }
        }
        // Keep last 8 clean turns (16 Content messages) to avoid prompt bloat
        return if (pairs.size > 16) pairs.takeLast(16) else pairs
    }

    private fun updateChatMessage(id: String, transform: (ChatMessageItem) -> ChatMessageItem) {
        _chatMessages.value = _chatMessages.value.map { if (it.id == id) transform(it) else it }
    }

    // --- Image Studio Actions ---
    fun onPhotoPickedForEdit(uri: Uri) {
        viewModelScope.launch {
            val bitmap = repository.decodeUriBitmap(uri)
            if (bitmap != null) {
                _pickedEditBitmap.value = bitmap
                _events.emit(AiToolsEvent.ShowMessage("Photo loaded for editing with AYZENIX Vision AI."))
            } else {
                _events.emit(AiToolsEvent.ShowMessage("Could not load selected photo."))
            }
        }
    }

    fun clearPickedPhoto() {
        _pickedEditBitmap.value = null
    }

    fun generateOrEditImage(prompt: String, aspectRatio: StudioAspectRatio) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _imageStudioState.value = ImageStudioUiState.Error("Enter an image prompt or edit instruction.")
            return
        }
        if (ConductDisciplineGuard.inspectText(cleanPrompt).isViolation) {
            _imageStudioState.value = ImageStudioUiState.Error("Blocked by FlashMind Conduct Guard.")
            viewModelScope.launch {
                _events.emit(AiToolsEvent.ConductViolationDetected(cleanPrompt, "Image Studio"))
            }
            return
        }
        val source = _pickedEditBitmap.value
        viewModelScope.launch {
            _imageStudioState.value = ImageStudioUiState.Generating(
                if (source != null) "Editing your photo with AYZENIX Vision AI..." else "Synthesizing 1K image with AYZENIX Vision AI..."
            )
            try {
                val result = repository.generateOrEditImage(cleanPrompt, aspectRatio, source)
                _imageStudioState.value = ImageStudioUiState.Success(
                    bitmap = result,
                    promptUsed = cleanPrompt,
                    wasEdit = source != null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageStudioState.value = ImageStudioUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image quota exceeded", e)
                _imageStudioState.value = ImageStudioUiState.Error(QuotaErrorSanitizer.sanitizeAiError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image studio failed", e)
                _imageStudioState.value = ImageStudioUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Image generation failed.")
                )
            }
        }
    }

    fun shareGeneratedImage(bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                val file = repository.saveImageToShareFile(bitmap)
                val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
                _events.emit(AiToolsEvent.ShareImageUri(uri, file.name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(AiToolsEvent.ShowMessage(e.localizedMessage ?: "Failed to share image."))
            }
        }
    }

    // --- Live Voice Conversation Actions ---
    fun setLiveVoiceOption(option: LiveVoiceOption) {
        _selectedLiveVoice.value = option
    }

    fun startLiveVoiceConversation() {
        if (_liveVoiceState.value == LiveVoiceUiState.Connecting || _liveVoiceState.value == LiveVoiceUiState.Active) return

        liveConnectJob = viewModelScope.launch {
            _liveVoiceState.value = LiveVoiceUiState.Connecting
            try {
                val liveModel = repository.createLiveVoiceModel(_selectedLiveVoice.value)
                val session = withTimeout(30_000L) { liveModel.connect() }
                liveSession = session
                _liveVoiceState.value = LiveVoiceUiState.Active

                session.startAudioConversation(
                    transcriptHandler = { inputTranscript, outputTranscript ->
                        val userText = inputTranscript?.text?.trim().orEmpty()
                        if (userText.isNotEmpty()) {
                            appendOrUpdateLiveLine(speaker = "You", isUser = true, chunk = userText)
                        }
                        val aiText = outputTranscript?.text?.trim().orEmpty()
                        if (aiText.isNotEmpty()) {
                            appendOrUpdateLiveLine(speaker = "AYZENIX Live", isUser = false, chunk = aiText)
                        }
                    },
                    goAwayHandler = {
                        viewModelScope.launch {
                            stopLiveVoiceConversation()
                            _events.emit(AiToolsEvent.ShowMessage("Live session closed by server (time limit reached)."))
                        }
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live session connect timed out", e)
                _liveVoiceState.value = LiveVoiceUiState.Error("Voice connection timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice conversation failed", e)
                _liveVoiceState.value = LiveVoiceUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Failed to start AYZENIX Live voice session.")
                )
            }
        }
    }

    private fun appendOrUpdateLiveLine(speaker: String, isUser: Boolean, chunk: String) {
        val list = _liveTranscripts.value.toMutableList()
        val last = list.lastOrNull()
        if (last != null && last.isUser == isUser) {
            val combined = if (last.text.endsWith(chunk)) last.text else "${last.text} $chunk".trim()
            list[list.lastIndex] = last.copy(text = combined)
        } else {
            list += LiveTranscriptLine(
                id = UUID.randomUUID().toString(),
                speaker = speaker,
                isUser = isUser,
                text = chunk
            )
        }
        _liveTranscripts.value = list
    }

    fun stopLiveVoiceConversation() {
        liveConnectJob?.cancel()
        liveConnectJob = null
        val session = liveSession
        liveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            viewModelScope.launch {
                runCatching { session.close() }
            }
        }
        _liveVoiceState.value = LiveVoiceUiState.Idle
    }

    // --- Audio Transcription Actions ---
    fun startAudioRecording() {
        if (_transcribeState.value is TranscribeUiState.Recording ||
            _transcribeState.value is TranscribeUiState.Transcribing
        ) return

        try {
            audioRecorder.startRecording()
            _transcribeState.value = TranscribeUiState.Recording(elapsedSeconds = 0)
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                var sec = 0
                while (true) {
                    delay(1000L)
                    sec++
                    _transcribeState.value = TranscribeUiState.Recording(elapsedSeconds = sec)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio recording failed to start", e)
            audioRecorder.stopSilently()
            _transcribeState.value = TranscribeUiState.Error(e.localizedMessage ?: "Unable to start microphone.")
        }
    }

    fun stopAndTranscribeRecording() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        val file: File? = audioRecorder.stopRecording()
        if (file == null) {
            _transcribeState.value = TranscribeUiState.Error("No audio captured. Hold or tap Record again.")
            return
        }

        viewModelScope.launch {
            _transcribeState.value = TranscribeUiState.Transcribing
            try {
                val result = repository.transcribeAudioFile(file)
                _transcribeState.value = TranscribeUiState.Success(
                    transcript = result.transcript,
                    summaryBullets = result.summaryBullets,
                    suggestedTopic = result.suggestedTopic
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio transcription timed out", e)
                _transcribeState.value = TranscribeUiState.Error("Transcription timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Transcription failed", e)
                _transcribeState.value = TranscribeUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Audio transcription failed.")
                )
            } finally {
                runCatching { file.delete() }
            }
        }
    }

    // --- Online Study AI Mentor Actions ---
    fun askStudyMentor(track: StudyTrack, question: String, contextSnippet: String = "") {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) {
            _studyMentorState.value = StudyMentorUiState.Error("Enter a question about PPT, Cybersecurity, or Coding.")
            return
        }
        viewModelScope.launch {
            _studyMentorState.value = StudyMentorUiState.Thinking
            try {
                val answer = repository.askOnlineStudyMentor(
                    track = track,
                    question = cleanQuestion,
                    contextSnippet = contextSnippet
                )
                _studyMentorState.value = StudyMentorUiState.Answer(
                    question = cleanQuestion,
                    answerText = answer,
                    trackName = track.displayName
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study mentor timed out", e)
                _studyMentorState.value = StudyMentorUiState.Error("Study mentor timed out after 45s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study mentor failed", e)
                _studyMentorState.value = StudyMentorUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Failed to reach AYZENIX Study Mentor.")
                )
            }
        }
    }

    fun clearStudyMentor() {
        _studyMentorState.value = StudyMentorUiState.Idle
    }

    // --- AI Customer Support Actions ---
    fun askCustomerSupport(question: String, adminSettings: AdminSettings) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) {
            _supportAiState.value = SupportAiAssistantState.Error("Please enter your question for AYZENIX AI Support.")
            return
        }
        val channelsSummary = buildString {
            appendLine("Institution: ${adminSettings.institutionName}")
            val waUrl = adminSettings.resolvedWhatsAppLaunchUrl()
            if (waUrl.isNotBlank()) appendLine("Official WhatsApp: $waUrl")
            val igUrl = adminSettings.resolvedInstagramLaunchUrl()
            if (igUrl.isNotBlank()) appendLine("Official Instagram: $igUrl")
            val fbUrl = adminSettings.resolvedFacebookLaunchUrl()
            if (fbUrl.isNotBlank()) appendLine("Official Facebook: $fbUrl")
        }
        viewModelScope.launch {
            _supportAiState.value = SupportAiAssistantState.Thinking
            try {
                val answer = repository.askCustomerSupport(
                    question = cleanQuestion,
                    configuredChannelsSummary = channelsSummary
                )
                _supportAiState.value = SupportAiAssistantState.Answer(
                    question = cleanQuestion,
                    answerText = answer
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Customer Support AI timed out", e)
                _supportAiState.value = SupportAiAssistantState.Error("AI Support timed out after 45s. Please try again or reach us on WhatsApp.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Customer Support AI failed", e)
                _supportAiState.value = SupportAiAssistantState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Failed to reach AYZENIX AI Customer Support.")
                )
            }
        }
    }

    fun clearSupportAi() {
        _supportAiState.value = SupportAiAssistantState.Idle
    }

    // --- Blue Pulse Voice-to-Voice AI Actions ---
    fun setBluePulseLanguage(language: BluePulseLanguage) {
        _bluePulseState.value = _bluePulseState.value.copy(
            language = language,
            errorMessage = null
        )
    }

    fun setBluePulseHandsFree(enabled: Boolean) {
        _bluePulseState.value = _bluePulseState.value.copy(handsFreeLoop = enabled)
    }

    fun setBluePulseAutoSpeak(enabled: Boolean) {
        _bluePulseState.value = _bluePulseState.value.copy(autoSpeakReplies = enabled)
    }

    fun updateBluePulseStage(stage: BluePulseStage, partialText: String? = null) {
        _bluePulseState.value = _bluePulseState.value.copy(
            stage = stage,
            partialSpeechText = partialText ?: if (stage == BluePulseStage.IDLE) "" else _bluePulseState.value.partialSpeechText,
            errorMessage = if (stage == BluePulseStage.LISTENING || stage == BluePulseStage.RECORDING_AUDIO) null else _bluePulseState.value.errorMessage
        )
    }

    fun updateBluePulsePartialSpeech(partialText: String) {
        _bluePulseState.value = _bluePulseState.value.copy(partialSpeechText = partialText)
    }

    fun showBluePulseError(message: String) {
        _bluePulseState.value = _bluePulseState.value.copy(
            stage = BluePulseStage.IDLE,
            errorMessage = message
        )
    }

    fun clearBluePulseConversation() {
        bluePulseQueryJob?.cancel()
        audioRecorder.stopSilently()
        _bluePulseState.value = BluePulseUiState(
            language = _bluePulseState.value.language,
            handsFreeLoop = _bluePulseState.value.handsFreeLoop,
            autoSpeakReplies = _bluePulseState.value.autoSpeakReplies
        )
    }

    private fun currentTimeLabel(): String {
        val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return sdf.format(java.util.Date())
    }

    fun submitBluePulseQuery(
        rawQuery: String,
        onSpeakReply: (String) -> Unit
    ) {
        val cleanQuery = rawQuery.trim()
        if (cleanQuery.isBlank()) {
            _bluePulseState.value = _bluePulseState.value.copy(
                stage = BluePulseStage.IDLE,
                partialSpeechText = "",
                errorMessage = "Aapki awaaz clear nahi aayi. Blue Pulse Orb dabakar dobara boliye."
            )
            return
        }
        if (ConductDisciplineGuard.inspectText(cleanQuery).isViolation) {
            _bluePulseState.value = _bluePulseState.value.copy(
                stage = BluePulseStage.IDLE,
                partialSpeechText = "",
                errorMessage = "Conduct Guard: Abusive language detected."
            )
            viewModelScope.launch {
                _events.emit(AiToolsEvent.ConductViolationDetected(cleanQuery, "Blue Pulse Voice AI"))
            }
            return
        }

        val current = _bluePulseState.value
        val userTurn = BluePulseTurn(
            id = "bp_u_${UUID.randomUUID()}",
            isUser = true,
            text = cleanQuery,
            timestampLabel = currentTimeLabel()
        )
        val updatedTurns = current.turns + userTurn
        _bluePulseState.value = current.copy(
            stage = BluePulseStage.THINKING,
            partialSpeechText = "",
            errorMessage = null,
            turns = updatedTurns
        )

        bluePulseQueryJob?.cancel()
        bluePulseQueryJob = viewModelScope.launch {
            try {
                val copilot = repository.askBluePulseCopilot(
                    spokenQuery = cleanQuery,
                    language = _bluePulseState.value.language,
                    recentTurns = updatedTurns
                )
                val reply = copilot.spokenReply
                val aiTurn = BluePulseTurn(
                    id = "bp_a_${UUID.randomUUID()}",
                    isUser = false,
                    text = reply,
                    timestampLabel = currentTimeLabel()
                )
                val shouldSpeak = _bluePulseState.value.autoSpeakReplies
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = if (shouldSpeak) BluePulseStage.SPEAKING else BluePulseStage.IDLE,
                    turns = _bluePulseState.value.turns + aiTurn,
                    errorMessage = null
                )
                if (shouldSpeak) {
                    onSpeakReply(reply)
                }
                if (copilot.action != BluePulseCopilotAction.ANSWER_ONLY) {
                    _events.emit(AiToolsEvent.ExecuteCopilotCommand(copilot))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Blue Pulse timed out", e)
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = BluePulseStage.IDLE,
                    errorMessage = "Blue Pulse response timed out. Dobara koshish karein."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Blue Pulse failed", e)
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = BluePulseStage.IDLE,
                    errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Blue Pulse AI se connect nahi ho paaya.")
                )
            }
        }
    }

    fun startBluePulseAudioFallbackRecording() {
        val currentStage = _bluePulseState.value.stage
        if (currentStage == BluePulseStage.RECORDING_AUDIO || currentStage == BluePulseStage.THINKING) return
        try {
            audioRecorder.startRecording()
            _bluePulseState.value = _bluePulseState.value.copy(
                stage = BluePulseStage.RECORDING_AUDIO,
                partialSpeechText = "Recording voice clip... Tap orb again to send.",
                errorMessage = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Blue Pulse audio fallback start failed", e)
            audioRecorder.stopSilently()
            _bluePulseState.value = _bluePulseState.value.copy(
                stage = BluePulseStage.IDLE,
                partialSpeechText = "",
                errorMessage = e.localizedMessage ?: "Microphone could not start."
            )
        }
    }

    fun stopAndAskBluePulseAudioFallback(onSpeakReply: (String) -> Unit) {
        val file = audioRecorder.stopRecording()
        if (file == null) {
            _bluePulseState.value = _bluePulseState.value.copy(
                stage = BluePulseStage.IDLE,
                partialSpeechText = "",
                errorMessage = "Audio record nahi ho paaya. Dobara try karein."
            )
            return
        }
        val snapshotTurns = _bluePulseState.value.turns
        val lang = _bluePulseState.value.language
        _bluePulseState.value = _bluePulseState.value.copy(
            stage = BluePulseStage.THINKING,
            partialSpeechText = "Analyzing your voice with Blue Pulse AI...",
            errorMessage = null
        )

        bluePulseQueryJob?.cancel()
        bluePulseQueryJob = viewModelScope.launch {
            try {
                val (heard, reply) = repository.askBluePulseAudioFile(
                    audioFile = file,
                    language = lang,
                    recentTurns = snapshotTurns
                )
                val userTurn = BluePulseTurn(
                    id = "bp_u_${UUID.randomUUID()}",
                    isUser = true,
                    text = heard,
                    timestampLabel = currentTimeLabel()
                )
                val aiTurn = BluePulseTurn(
                    id = "bp_a_${UUID.randomUUID()}",
                    isUser = false,
                    text = reply,
                    timestampLabel = currentTimeLabel()
                )
                val shouldSpeak = _bluePulseState.value.autoSpeakReplies
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = if (shouldSpeak) BluePulseStage.SPEAKING else BluePulseStage.IDLE,
                    partialSpeechText = "",
                    turns = _bluePulseState.value.turns + userTurn + aiTurn,
                    errorMessage = null
                )
                if (shouldSpeak) {
                    onSpeakReply(reply)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Blue Pulse audio fallback timed out", e)
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = BluePulseStage.IDLE,
                    partialSpeechText = "",
                    errorMessage = "Blue Pulse voice clip timed out. Dobara bolein."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Blue Pulse audio fallback failed", e)
                _bluePulseState.value = _bluePulseState.value.copy(
                    stage = BluePulseStage.IDLE,
                    partialSpeechText = "",
                    errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Voice audio process nahi ho paaya.")
                )
            } finally {
                runCatching { file.delete() }
            }
        }
    }

    // --- V25 AI Mind Map Studio Actions ---
    fun generateMindMap(topicOrNotes: String) {
        val clean = topicOrNotes.trim()
        if (clean.isBlank()) {
            _mindMapState.value = MindMapUiState.Error("Enter a topic or study notes to build a Mind Map.")
            return
        }
        if (ConductDisciplineGuard.inspectText(clean).isViolation) {
            _mindMapState.value = MindMapUiState.Error("Blocked by FlashMind Conduct Guard.")
            viewModelScope.launch {
                _events.emit(AiToolsEvent.ConductViolationDetected(clean, "AI Mind Map Studio"))
            }
            return
        }
        viewModelScope.launch {
            _mindMapState.value = MindMapUiState.Generating
            try {
                val result = repository.generateMindMap(clean)
                _mindMapState.value = MindMapUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mind map generation timed out", e)
                _mindMapState.value = MindMapUiState.Error("Mind Map timed out after 55s. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mind map generation failed", e)
                _mindMapState.value = MindMapUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(e, "Failed to build AI Mind Map.")
                )
            }
        }
    }

    fun clearMindMap() {
        _mindMapState.value = MindMapUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        bluePulseQueryJob?.cancel()
        recordingTimerJob?.cancel()
        audioRecorder.stopSilently()
        val session = liveSession
        liveSession = null
        runCatching { session?.stopAudioConversation() }
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AiToolsViewModel(
                    repository = AiToolsRepository(app.applicationContext),
                    audioRecorder = AudioRecorderHelper(app.applicationContext),
                    appContext = app.applicationContext
                )
            }
        }
    }
}
