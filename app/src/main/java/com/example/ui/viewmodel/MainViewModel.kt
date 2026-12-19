package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiPresentationGenerator
import com.example.data.AiToolsRepository
import com.example.data.AutoBugFixEngine
import com.example.data.AyzenixNotificationManager
import com.example.data.BrandingWatermarkStore
import com.example.data.FirestoreProvider
import com.example.data.GeneratedDeckOutline
import com.example.data.PdfExporter
import com.example.data.PptxExporter
import com.example.data.PushBroadcastManager
import com.example.data.QuotaErrorSanitizer
import com.example.data.SentinelHeuristicAnalyzer
import com.example.data.SlideCraftRepository
import com.example.data.SlideVoiceOverManager
import com.example.security.ConductDisciplineGuard
import com.example.security.OwnershipTransferState
import com.example.security.SecurityUrlSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import java.io.File
import com.example.data.local.AppDatabase
import com.example.data.local.PresentationHistoryEntity
import com.example.data.local.PresentationHistoryRepository
import com.example.model.AdminInvite
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.BroadcastAnnouncement
import com.example.model.ClassroomShare
import com.example.model.CuratedTemplate
import com.example.model.AudioSyncProgress
import com.example.model.DeckAudioPlaybackState
import com.example.model.DeckStatus
import com.example.model.DownloadStats
import com.example.model.ExportProgressState
import com.example.model.FcmDeviceRecord
import com.example.model.WebsiteDownloadEvent
import com.example.model.AiEngineModel
import com.example.model.LiveSlideStagePayload
import com.example.model.LiveStageMode
import com.example.model.PhotoStyle
import com.example.model.PresentationDeck
import com.example.model.PresentationDraft
import com.example.model.PresentationLayoutTemplate
import com.example.model.PresenterProfile
import com.example.model.ResumeSessionMetadata
import com.example.model.SlideAudioCue
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId
import com.example.model.StudyDoubt
import com.example.model.StudyParticipant
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.StudyTrack
import com.example.model.SupportCategory
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.ActivityCategory
import com.example.model.ActivitySeverity
import com.example.model.AiSentinelScanResult
import com.example.model.AutoBugFixReport
import com.example.model.UserActivityLog
import com.example.model.UserRole
import com.example.model.UserWatchSummary
import com.example.model.VoiceOverSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L
private const val FORM_AUTOSAVE_INTERVAL_MS = 8_000L
private const val GENERATION_AUTOSAVE_INTERVAL_MS = 4_000L

enum class AutoSaveStatus {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

data class AutoSaveUiState(
    val status: AutoSaveStatus = AutoSaveStatus.IDLE,
    val lastSavedAtMillis: Long? = null,
    val detail: String = ""
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(
        val stageMessage: String,
        val completedSteps: Int,
        val totalSteps: Int,
        val previewDeck: PresentationDeck? = null,
        val activeGeneratingSlideIndex: Int? = null,
        val currentSlideStageLabel: String = ""
    ) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface MainEvent {
    data class ShowMessage(val message: String) : MainEvent
    data class SharePptx(val uri: Uri, val fileName: String) : MainEvent
    data class SharePdf(val uri: Uri, val fileName: String) : MainEvent
    data class ShareImage(val uri: Uri, val fileName: String) : MainEvent
    data class RequestSafSave(val sourceFile: File, val suggestedFileName: String, val mimeType: String) : MainEvent
    data class OpenDeckViewer(val deckId: String) : MainEvent
    data class PromptExportChoiceOnCompletion(val deckId: String) : MainEvent
    data class OwnershipTransferredForConduct(val state: OwnershipTransferState) : MainEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: SlideCraftRepository,
    private val historyRepository: PresentationHistoryRepository,
    private val aiGenerator: AiPresentationGenerator,
    private val voiceOverManager: SlideVoiceOverManager,
    private val appContext: Context,
    private val currentUserId: String,
    private val currentUserEmail: String = "",
    private val currentUserDisplayName: String = "",
    private val isGuestPreview: Boolean = false,
    private val guestAurixHandle: String = "",
    private val guestAurixWorkspace: String = "",
    private val vaultAdminAccess: Boolean = false
) : ViewModel() {

    private val initialRole = when {
        !isGuestPreview && repository.isCurrentUserOwner() -> UserRole.OWNER
        vaultAdminAccess -> UserRole.OWNER
        else -> UserRole.STUDENT
    }

    private val _guestPreviewDecks = MutableStateFlow(
        if (isGuestPreview) buildSamplePreviewDecks(currentUserId) else emptyList()
    )
    private val _guestPresenterProfile = MutableStateFlow<PresenterProfile?>(
        if (isGuestPreview) {
            val isAurixLocal = guestAurixHandle.isNotBlank()
            PresenterProfile(
                userId = currentUserId,
                studentName = currentUserDisplayName.ifBlank { "Preview Explorer" },
                rollNumber = if (isAurixLocal) guestAurixHandle.substringBefore('@').uppercase().take(18) else "PREVIEW-01",
                course = if (isAurixLocal) "AURIX SSO Member" else "AYZENIX Demo",
                institution = guestAurixWorkspace.ifBlank { "Preview Workspace" },
                ssoProvider = if (isAurixLocal) "AURIX_SSO" else "",
                aurixSsoId = guestAurixHandle,
                aurixWorkspace = guestAurixWorkspace.ifBlank { "AURIX Core" }
            )
        } else null
    )

    private var syncHistoryJob: Job? = null
    private val aiToolsRepository by lazy { AiToolsRepository(appContext) }
    private val autoBugFixEngine by lazy {
        AutoBugFixEngine(
            context = appContext,
            repository = repository,
            historyRepository = historyRepository
        )
    }
    private val recentActionTimestamps = mutableListOf<Long>()
    private var lastBurstAlertMs: Long = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { BrandingWatermarkStore.init(appContext) }
            if (!isGuestPreview) {
                delay(1_100L)
                try {
                    PushBroadcastManager.syncFcmSubscriptionAndToken(
                        context = appContext,
                        repository = repository,
                        email = currentUserEmail,
                        displayName = currentUserDisplayName
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "Deferred FCM sync skipped safely", t)
                }
                delay(800L)
                trackUserActivity(
                    category = ActivityCategory.SESSION,
                    severity = ActivitySeverity.INFO,
                    actionTitle = "Workspace Session Active",
                    detail = "Signed in on ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})"
                )
            }
        }
        if (!isGuestPreview) {
            startPeriodicFormDraftAutoSave()
        }
    }

    val userRole: StateFlow<UserRole> = (
        when {
            isGuestPreview && vaultAdminAccess -> flowOf(UserRole.OWNER)
            isGuestPreview -> flowOf(UserRole.STUDENT)
            else -> repository.observeUserRole(currentUserId).map { resolved ->
                if (vaultAdminAccess && !resolved.hasAdminAccess) UserRole.OWNER else resolved
            }
        }
    )
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing userRole, falling back to $initialRole", error)
            emit(initialRole)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialRole)

    val currentAdminRecord: StateFlow<AdminUserRecord?> = (
        if (isGuestPreview) flowOf(null) else repository.observeCurrentAdminRecord(currentUserId)
    )
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing currentAdminRecord", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val isAdmin: StateFlow<Boolean> = userRole
        .map { it.hasAdminAccess }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(initialRole.hasAdminAccess)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialRole.hasAdminAccess)

    val ownershipTransferState: StateFlow<OwnershipTransferState> = repository.ownershipTransferState

    val isOwner: StateFlow<Boolean> = userRole
        .map { it.isOwner }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(initialRole.isOwner)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialRole.isOwner)

    val canManageTeam: StateFlow<Boolean> = userRole
        .map { it.canManageTeam }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(initialRole.canManageTeam)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialRole.canManageTeam)

    val adminsList: StateFlow<List<AdminUserRecord>> = canManageTeam
        .flatMapLatest { canManage ->
            if (isGuestPreview || !canManage) flowOf(emptyList()) else repository.observeAdmins()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing admins list", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminInvites: StateFlow<List<AdminInvite>> = canManageTeam
        .flatMapLatest { canManage ->
            if (isGuestPreview || !canManage) flowOf(emptyList()) else repository.observeAdminInvites()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing admin invites", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allStudentsForAdmin: StateFlow<List<PresenterProfile>> = canManageTeam
        .flatMapLatest { canManage ->
            if (isGuestPreview || !canManage) flowOf(emptyList()) else repository.observeAllStudentsForAdmin()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing students for admin", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allClassroomSharesForAdmin: StateFlow<List<ClassroomShare>> = canManageTeam
        .flatMapLatest { canManage ->
            if (isGuestPreview || !canManage) flowOf(emptyList()) else repository.observeAllClassroomSharesForAdmin()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing classroom shares for admin", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val registeredDevices: StateFlow<List<FcmDeviceRecord>> = isOwner
        .flatMapLatest { owner ->
            if (isGuestPreview || !owner) flowOf(emptyList()) else repository.observeRegisteredDevices()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing registered devices", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val registeredDeviceCount: StateFlow<Int> = registeredDevices
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    private var lastObservedDownloadCount: Long = -1L

    val downloadStats: StateFlow<DownloadStats> = (
        if (isGuestPreview) flowOf(DownloadStats()) else repository.observeDownloadStats()
    )
        .onEach { stats ->
            if (lastObservedDownloadCount >= 0L && stats.totalDownloads > lastObservedDownloadCount) {
                if (userRole.value.canManageTeam) {
                    val deviceNote = stats.latestDeviceLabel.ifBlank { "New Visitor" }
                    _events.emit(
                        MainEvent.ShowMessage("New Website APK Download! Total: ${stats.totalDownloads} ($deviceNote)")
                    )
                    if (AyzenixNotificationManager.hasNotificationPermission(appContext)) {
                        AyzenixNotificationManager.notifyCustomAlert(
                            context = appContext,
                            title = "New FlashMind Website Download!",
                            message = "$deviceNote just downloaded FlashMind APK (Total: ${stats.totalDownloads})"
                        )
                    }
                }
            }
            if (stats.totalDownloads >= 0L) {
                lastObservedDownloadCount = stats.totalDownloads
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(DownloadStats())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DownloadStats())

    val downloadEvents: StateFlow<List<WebsiteDownloadEvent>> = canManageTeam
        .flatMapLatest { canManage ->
            if (isGuestPreview || !canManage) flowOf(emptyList()) else repository.observeDownloadEvents()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminSettings: StateFlow<AdminSettings> = (
        if (isGuestPreview) flowOf(AdminSettings()) else repository.observeAdminSettings()
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing admin settings", firestoreError ?: error)
            emit(AdminSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdminSettings())

    val presenterProfile: StateFlow<PresenterProfile?> = (
        if (isGuestPreview) _guestPresenterProfile else repository.observePresenterProfile(currentUserId)
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing presenter profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val presentationDraft: StateFlow<PresentationDraft?> = (
        if (isGuestPreview) flowOf(null) else repository.observePresentationDraft(currentUserId)
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing presentation draft", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val resumeSession: StateFlow<ResumeSessionMetadata?> = (
        if (isGuestPreview) flowOf(null) else repository.observeResumeSession(currentUserId)
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing resume session metadata", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val studySessions: StateFlow<List<StudySession>> = (
        if (isGuestPreview) flowOf(emptyList()) else repository.observeStudySessions()
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing study sessions", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val mySupportTickets: StateFlow<List<SupportTicket>> = (
        if (isGuestPreview) flowOf(emptyList()) else repository.observeMySupportTickets(currentUserId)
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user support tickets", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allSupportTickets: StateFlow<List<SupportTicket>> = userRole
        .flatMapLatest { role ->
            if (isGuestPreview || !role.canModerateDecks) {
                flowOf(emptyList())
            } else {
                repository.observeAllSupportTickets()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing all support tickets", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val projectHistory: StateFlow<List<PresentationHistoryEntity>> =
        historyRepository.observeHistory(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing Room presentation history", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val broadcasts: StateFlow<List<BroadcastAnnouncement>> = (
        if (isGuestPreview) flowOf(emptyList()) else repository.observeBroadcasts()
    )
        .onEach { list ->
            runCatching {
                val now = System.currentTimeMillis()
                val adminAccess = userRole.value.hasAdminAccess
                list.forEach { bcast ->
                    val isForMe = bcast.audience != "ADMINS_ONLY" || adminAccess
                    val createdMs = bcast.createdAt?.toDate()?.time ?: now
                    val isFresh = (now - createdMs) <= 86_400_000L
                    if (isForMe &&
                        isFresh &&
                        bcast.senderUid != currentUserId &&
                        PushBroadcastManager.markAndFilterUnseenBroadcast(appContext, bcast.id)
                    ) {
                        AyzenixNotificationManager.notifyBroadcastAnnouncement(
                            context = appContext,
                            broadcastId = bcast.id,
                            title = bcast.title,
                            message = bcast.message,
                            priority = bcast.priority,
                            joinCode = bcast.joinCode
                        )
                    }
                }
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing broadcasts", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val lastKnownDeckStatuses = mutableMapOf<String, String>()
    private var initialDecksLoaded = false

    val myDecksState: StateFlow<UiState<List<PresentationDeck>>> = (
        if (isGuestPreview) {
            _guestPreviewDecks.map<List<PresentationDeck>, UiState<List<PresentationDeck>>> { UiState.Success(it) }
        } else {
            repository.observeMyPresentations(currentUserId)
                .onEach { decks ->
                    syncHistoryJob?.cancel()
                    syncHistoryJob = viewModelScope.launch(Dispatchers.IO) {
                        delay(450L)
                        runCatching { historyRepository.syncExistingDecks(decks) }
                            .onFailure {
                                if (it is CancellationException) throw it
                                Log.w(TAG, "Background Room history sync failed safely", it)
                            }
                    }

                    if (!initialDecksLoaded) {
                        decks.forEach { lastKnownDeckStatuses[it.id] = it.status }
                        initialDecksLoaded = true
                    } else {
                        decks.forEach { deck ->
                            val prev = lastKnownDeckStatuses[deck.id]
                            if (prev != null && prev != deck.status &&
                                (deck.status == DeckStatus.APPROVED.name || deck.status == DeckStatus.FEATURED.name)
                            ) {
                                runCatching {
                                    AyzenixNotificationManager.notifyStatusChanged(
                                        context = appContext,
                                        topic = deck.topic,
                                        newStatusLabel = deck.resolvedStatus().label,
                                        note = deck.adminNote
                                    )
                                }
                            }
                            lastKnownDeckStatuses[deck.id] = deck.status
                        }
                    }
                }
                .map<List<PresentationDeck>, UiState<List<PresentationDeck>>> { UiState.Success(it) }
        }
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user decks", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load presentations."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun observeLiveDeck(deckId: String): kotlinx.coroutines.flow.Flow<PresentationDeck?> =
        if (deckId.isBlank()) {
            flowOf(null)
        } else if (isGuestPreview) {
            _guestPreviewDecks.map { list -> list.firstOrNull { it.id == deckId } }
        } else {
            repository.observePresentation(deckId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing live deck $deckId", error)
                    emit(null)
                }
        }

    val allDecksForAdminState: StateFlow<UiState<List<PresentationDeck>>> = userRole
        .flatMapLatest { role ->
            if (isGuestPreview || !role.canModerateDecks) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllPresentationsForAdmin()
                    .map<List<PresentationDeck>, UiState<List<PresentationDeck>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing admin decks", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load all student decks."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val curatedTemplates: StateFlow<List<CuratedTemplate>> = (
        if (isGuestPreview) flowOf(buildSamplePreviewTemplates()) else repository.observeCuratedTemplates()
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing curated templates", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _autoSaveState = MutableStateFlow(AutoSaveUiState())
    val autoSaveState: StateFlow<AutoSaveUiState> = _autoSaveState.asStateFlow()

    private val _pendingFormDraft = MutableStateFlow<PresentationDraft?>(null)
    private var lastSyncedFormFingerprint: String = ""
    private var formDraftDirty: Boolean = false

    private val _activeDeckId = MutableStateFlow<String?>(null)
    val activeDeckId: StateFlow<String?> = _activeDeckId.asStateFlow()

    private val _offlineSelectedDeck = MutableStateFlow<PresentationDeck?>(null)
    val offlineSelectedDeck: StateFlow<PresentationDeck?> = _offlineSelectedDeck.asStateFlow()

    private val _isRegeneratingPhoto = MutableStateFlow(false)
    val isRegeneratingPhoto: StateFlow<Boolean> = _isRegeneratingPhoto.asStateFlow()

    private val _isRestylingTheme = MutableStateFlow(false)
    val isRestylingTheme: StateFlow<Boolean> = _isRestylingTheme.asStateFlow()

    private val _refiningDeckSlide = MutableStateFlow<Pair<String, Int>?>(null)
    val refiningDeckSlide: StateFlow<Pair<String, Int>?> = _refiningDeckSlide.asStateFlow()

    private val _exportProgress = MutableStateFlow(ExportProgressState())
    val exportProgress: StateFlow<ExportProgressState> = _exportProgress.asStateFlow()

    val isExporting: StateFlow<Boolean> = exportProgress
        .map { it.isExporting }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val _isSubmittingSupportTicket = MutableStateFlow(false)
    val isSubmittingSupportTicket: StateFlow<Boolean> = _isSubmittingSupportTicket.asStateFlow()

    private val _resumeTargetSlide = MutableStateFlow<Pair<String, Int>?>(null)
    val resumeTargetSlide: StateFlow<Pair<String, Int>?> = _resumeTargetSlide.asStateFlow()

    private val _isSavingSessionMetadata = MutableStateFlow(false)
    val isSavingSessionMetadata: StateFlow<Boolean> = _isSavingSessionMetadata.asStateFlow()

    private val _selectedStudySessionId = MutableStateFlow<String?>(null)
    val activeStudySession: StateFlow<StudySession?> = kotlinx.coroutines.flow.combine(
        studySessions,
        _selectedStudySessionId
    ) { list, selectedId ->
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val studyDoubts: StateFlow<List<StudyDoubt>> = activeStudySession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList()) else repository.observeStudyDoubts(session.id)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing study doubts", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val studyParticipants: StateFlow<List<StudyParticipant>> = activeStudySession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList()) else repository.observeStudyParticipants(session.id)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing study participants", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _activeInAppStudyRoomId = MutableStateFlow<String?>(null)
    val activeInAppStudyRoomId: StateFlow<String?> = _activeInAppStudyRoomId.asStateFlow()

    private val _isPublishingStudySession = MutableStateFlow(false)
    val isPublishingStudySession: StateFlow<Boolean> = _isPublishingStudySession.asStateFlow()

    private val _generatingRecapSessionId = MutableStateFlow<String?>(null)
    val generatingRecapSessionId: StateFlow<String?> = _generatingRecapSessionId.asStateFlow()

    private val _prefillTopic = MutableStateFlow<String?>(null)
    val prefillTopic: StateFlow<String?> = _prefillTopic.asStateFlow()

    private val _activeClassroomShare = MutableStateFlow<ClassroomShare?>(null)
    val activeClassroomShare: StateFlow<ClassroomShare?> = _activeClassroomShare.asStateFlow()

    private val _joinedClassroomShare = MutableStateFlow<ClassroomShare?>(null)
    val joinedClassroomShare: StateFlow<ClassroomShare?> = _joinedClassroomShare.asStateFlow()

    private val _previewSharedDeck = MutableStateFlow<PresentationDeck?>(null)
    val previewSharedDeck: StateFlow<PresentationDeck?> = _previewSharedDeck.asStateFlow()

    private val _isSharingOrJoining = MutableStateFlow(false)
    val isSharingOrJoining: StateFlow<Boolean> = _isSharingOrJoining.asStateFlow()

    private val _recordingSlideIndex = MutableStateFlow<Int?>(null)
    val recordingSlideIndex: StateFlow<Int?> = _recordingSlideIndex.asStateFlow()

    private val _recordingElapsedSec = MutableStateFlow(0)
    val recordingElapsedSec: StateFlow<Int> = _recordingElapsedSec.asStateFlow()

    private val _audioSyncProgress = MutableStateFlow(AudioSyncProgress())
    val audioSyncProgress: StateFlow<AudioSyncProgress> = _audioSyncProgress.asStateFlow()

    private val _playbackState = MutableStateFlow(DeckAudioPlaybackState())
    val playbackState: StateFlow<DeckAudioPlaybackState> = _playbackState.asStateFlow()

    private var voiceTimerJob: kotlinx.coroutines.Job? = null
    private var playbackTickerJob: kotlinx.coroutines.Job? = null
    private var activePlaybackDeck: PresentationDeck? = null

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    val userActivityLogs: StateFlow<List<UserActivityLog>> = userRole
        .flatMapLatest { role ->
            if (isGuestPreview) {
                flowOf(emptyList())
            } else if (role.canModerateDecks) {
                repository.observeAllUserActivityLogsForAdmin()
            } else {
                repository.observeMyActivityLogs(currentUserId)
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing user activity logs", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val userWatchSummaries: StateFlow<List<UserWatchSummary>> = kotlinx.coroutines.flow.combine(
        allStudentsForAdmin,
        allDecksForAdminState,
        userActivityLogs,
        allSupportTickets,
        registeredDevices
    ) { students, decksState, logs, tickets, devices ->
        val decks = (decksState as? UiState.Success)?.data.orEmpty()
        SentinelHeuristicAnalyzer.computeUserWatchSummaries(
            students = students,
            allDecks = decks,
            activityLogs = logs,
            supportTickets = tickets,
            registeredDevices = devices
        )
    }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error computing userWatchSummaries", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _autoFixReport = MutableStateFlow<AutoBugFixReport?>(null)
    val autoFixReport: StateFlow<AutoBugFixReport?> = _autoFixReport.asStateFlow()

    private val _isRunningAutoFix = MutableStateFlow(false)
    val isRunningAutoFix: StateFlow<Boolean> = _isRunningAutoFix.asStateFlow()

    private val _aiSentinelScanResult = MutableStateFlow<AiSentinelScanResult?>(null)
    val aiSentinelScanResult: StateFlow<AiSentinelScanResult?> = _aiSentinelScanResult.asStateFlow()

    private val _isScanningAiSentinel = MutableStateFlow(false)
    val isScanningAiSentinel: StateFlow<Boolean> = _isScanningAiSentinel.asStateFlow()

    private val _aiAdminChatReply = MutableStateFlow("")
    val aiAdminChatReply: StateFlow<String> = _aiAdminChatReply.asStateFlow()

    private val _isAskingAiAdmin = MutableStateFlow(false)
    val isAskingAiAdmin: StateFlow<Boolean> = _isAskingAiAdmin.asStateFlow()

    private fun trackUserActivity(
        category: ActivityCategory,
        severity: ActivitySeverity,
        actionTitle: String,
        detail: String = "",
        targetId: String = ""
    ) {
        if (isGuestPreview || currentUserId.isBlank()) return
        val now = System.currentTimeMillis()
        val burstTriggered = synchronized(recentActionTimestamps) {
            recentActionTimestamps.removeAll { (now - it) > 10L * 60L * 1000L }
            recentActionTimestamps.add(now)
            val trigger = recentActionTimestamps.size >= 6 && (now - lastBurstAlertMs) > 10L * 60L * 1000L
            if (trigger) lastBurstAlertMs = now
            trigger
        }
        val actorName = presenterProfile.value?.studentName?.takeIf { it.isNotBlank() }
            ?: currentUserDisplayName.takeIf { it.isNotBlank() }
            ?: currentUserEmail.substringBefore("@").ifBlank { "FlashMind User" }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.logUserActivity(
                    userName = actorName,
                    category = category,
                    severity = severity,
                    actionTitle = actionTitle,
                    detail = detail,
                    targetId = targetId
                )
                if (burstTriggered) {
                    repository.logUserActivity(
                        userName = actorName,
                        category = ActivityCategory.BURST_ALERT,
                        severity = ActivitySeverity.WATCH,
                        actionTitle = "Rapid Activity Burst Detected",
                        detail = "6+ actions recorded within 10 minutes; AI Admin Sentinel notified.",
                        targetId = targetId
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }
        }
    }

    private fun draftFingerprint(draft: PresentationDraft): String = listOf(
        draft.topic.trim(),
        draft.studentName.trim(),
        draft.rollNumber.trim(),
        draft.course.trim(),
        draft.institution.trim(),
        draft.slideCount.toString(),
        draft.themeId,
        draft.photoStyle
    ).joinToString("|")

    private fun startPeriodicFormDraftAutoSave() {
        viewModelScope.launch {
            while (isActive) {
                delay(FORM_AUTOSAVE_INTERVAL_MS)
                val draft = _pendingFormDraft.value ?: continue
                if (!formDraftDirty) continue
                if (_generationState.value is GenerationUiState.Generating) continue
                if (draft.topic.trim().isBlank()) continue
                persistFormDraftToFirestore(draft, isManual = false)
            }
        }
    }

    fun onWorkingFormDraftChanged(
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle
    ) {
        if (_generationState.value is GenerationUiState.Generating) return
        val existingCloud = presentationDraft.value
        val candidate = PresentationDraft(
            userId = currentUserId,
            topic = topic.trim(),
            studentName = studentName.trim(),
            rollNumber = rollNumber.trim(),
            course = course.trim(),
            institution = institution.trim(),
            themeId = theme.name,
            photoStyle = photoStyle.name,
            slideCount = slideCount.coerceIn(4, 10).toLong(),
            activeDraftDeckId = existingCloud?.activeDraftDeckId.orEmpty(),
            generationStage = existingCloud?.generationStage.orEmpty().ifBlank { "EDITING" },
            completedSlides = existingCloud?.completedSlides ?: 0L,
            totalSlides = existingCloud?.totalSlides ?: slideCount.toLong()
        )
        val fp = draftFingerprint(candidate)
        if (fp != lastSyncedFormFingerprint) {
            _pendingFormDraft.value = candidate
            formDraftDirty = candidate.topic.isNotBlank()
        }
    }

    fun saveDraftNow(
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle
    ) {
        val candidate = PresentationDraft(
            userId = currentUserId,
            topic = topic.trim(),
            studentName = studentName.trim(),
            rollNumber = rollNumber.trim(),
            course = course.trim(),
            institution = institution.trim(),
            themeId = theme.name,
            photoStyle = photoStyle.name,
            slideCount = slideCount.coerceIn(4, 10).toLong(),
            activeDraftDeckId = presentationDraft.value?.activeDraftDeckId.orEmpty(),
            generationStage = "SAVED_MANUALLY",
            completedSlides = presentationDraft.value?.completedSlides ?: 0L,
            totalSlides = slideCount.coerceIn(4, 10).toLong()
        )
        if (isGuestPreview) {
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage("Preview Mode: Sign in with Google to back up drafts to cloud."))
            }
            return
        }
        viewModelScope.launch {
            persistFormDraftToFirestore(candidate, isManual = true)
        }
    }

    private suspend fun persistFormDraftToFirestore(draft: PresentationDraft, isManual: Boolean) {
        if (isGuestPreview) return
        val fp = draftFingerprint(draft)
        if (!isManual && fp == lastSyncedFormFingerprint && !formDraftDirty) return
        _autoSaveState.value = _autoSaveState.value.copy(
            status = AutoSaveStatus.SAVING,
            detail = "Backing up draft to Firestore..."
        )
        repository.upsertPresentationDraft(draft).fold(
            onSuccess = {
                lastSyncedFormFingerprint = fp
                formDraftDirty = false
                _autoSaveState.value = AutoSaveUiState(
                    status = AutoSaveStatus.SAVED,
                    lastSavedAtMillis = System.currentTimeMillis(),
                    detail = if (isManual) "Draft backed up to Firestore" else "Auto-saved to Firestore"
                )
                if (isManual) {
                    _events.emit(MainEvent.ShowMessage("Draft backed up to Firestore!"))
                }
            },
            onFailure = { err ->
                _autoSaveState.value = _autoSaveState.value.copy(
                    status = AutoSaveStatus.ERROR,
                    detail = err.localizedMessage ?: "Auto-save paused offline"
                )
                if (isManual) {
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to back up draft."))
                }
            }
        )
    }

    fun discardDraftBackup(draftDeckId: String? = null) {
        viewModelScope.launch {
            formDraftDirty = false
            _pendingFormDraft.value = null
            lastSyncedFormFingerprint = ""
            if (!isGuestPreview) {
                repository.deletePresentationDraft()
                if (!draftDeckId.isNullOrBlank()) {
                    repository.deletePresentation(draftDeckId)
                    AiPresentationGenerator.evictDeckCache(draftDeckId)
                }
            }
            _autoSaveState.value = AutoSaveUiState(
                status = AutoSaveStatus.IDLE,
                detail = "Draft backup cleared"
            )
            _events.emit(MainEvent.ShowMessage("Draft backup cleared."))
        }
    }

    fun selectDeck(deckId: String?) {
        if (deckId == null || !deckId.startsWith("share_")) {
            _previewSharedDeck.value = null
        }
        if (deckId == null || _offlineSelectedDeck.value?.id != deckId) {
            _offlineSelectedDeck.value = null
        }
        _activeDeckId.value = deckId
    }

    fun openHistoryDeck(entry: PresentationHistoryEntity) {
        viewModelScope.launch {
            val offlineDeck = historyRepository.getOfflineDeck(entry.deckId)
                ?: historyRepository.toPresentationDeck(entry)
            _offlineSelectedDeck.value = offlineDeck
            _activeDeckId.value = offlineDeck.id
            _events.emit(MainEvent.OpenDeckViewer(offlineDeck.id))
        }
    }

    fun reExportHistoryEntry(entry: PresentationHistoryEntity, format: String) {
        viewModelScope.launch {
            val offlineDeck = historyRepository.getOfflineDeck(entry.deckId)
                ?: historyRepository.toPresentationDeck(entry)
            if (offlineDeck.slides.isEmpty()) {
                _events.emit(MainEvent.ShowMessage("No cached slides found for \"${entry.title}\". Open or regenerate it first."))
                return@launch
            }
            if (format.equals("PDF", ignoreCase = true)) {
                downloadDeckAsPdf(offlineDeck)
            } else {
                downloadDeckAsPptx(offlineDeck)
            }
        }
    }

    fun toOfflineDeck(entity: PresentationHistoryEntity): PresentationDeck =
        historyRepository.toPresentationDeck(entity)

    fun requestPrefillTopic(topic: String) {
        _prefillTopic.value = topic
    }

    fun consumePrefillTopic() {
        _prefillTopic.value = null
    }

    fun resetGenerationError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun generatePresentation(
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle,
        layoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED,
        aiEngine: AiEngineModel = AiEngineModel.AUTO_LADDER,
        presentationTone: com.example.model.PresentationTone = com.example.model.PresentationTone.STUDENT_SEMINAR
    ) {
        if (topic.isBlank() || studentName.isBlank() || rollNumber.isBlank()) {
            _generationState.value = GenerationUiState.Error("Please fill in Topic, Name, and Roll Number.")
            return
        }

        viewModelScope.launch {
            if (enforceConductGuard(topic, studentName, course, institution)) {
                _generationState.value = GenerationUiState.Error(
                    "Blocked by FlashMind Conduct Guard: Abusive language is strictly prohibited."
                )
                return@launch
            }
            val totalSteps = slideCount + 2
            val deckId = "deck_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val skeletonDeck = buildSkeletonPreviewDeck(
                deckId = deckId,
                topic = topic.trim(),
                studentName = studentName.trim(),
                rollNumber = rollNumber.trim(),
                course = course.trim(),
                institution = institution.trim(),
                slideCount = slideCount,
                theme = theme,
                photoStyle = photoStyle,
                layoutTemplate = layoutTemplate
            )
            _generationState.value = GenerationUiState.Generating(
                stageMessage = "Structuring $slideCount slides with ${aiEngine.displayName}...",
                completedSteps = 0,
                totalSteps = totalSteps,
                previewDeck = skeletonDeck,
                activeGeneratingSlideIndex = 0,
                currentSlideStageLabel = "AI Writing Outline (${aiEngine.tierBadge})..."
            )
            _autoSaveState.value = AutoSaveUiState(
                status = AutoSaveStatus.SAVING,
                detail = if (isGuestPreview) "Preparing preview outline..." else "Backing up outline request..."
            )
            if (!isGuestPreview) {
                runCatching {
                    repository.upsertPresentationDraft(
                        PresentationDraft(
                            userId = currentUserId,
                            topic = topic.trim(),
                            studentName = studentName.trim(),
                            rollNumber = rollNumber.trim(),
                            course = course.trim(),
                            institution = institution.trim(),
                            themeId = theme.name,
                            layoutTemplateId = layoutTemplate.name,
                            photoStyle = photoStyle.name,
                            slideCount = slideCount.coerceIn(4, 10).toLong(),
                            activeDraftDeckId = deckId,
                            generationStage = "GENERATING_OUTLINE",
                            completedSlides = 0L,
                            totalSlides = slideCount.toLong()
                        )
                    )
                }
            }
            try {
                val outline = aiGenerator.generateOutline(
                    topic = topic,
                    studentName = studentName,
                    rollNumber = rollNumber,
                    course = course,
                    institution = institution,
                    slideCount = slideCount,
                    theme = theme,
                    photoStyle = photoStyle,
                    layoutTemplate = layoutTemplate,
                    aiEngine = aiEngine,
                    presentationTone = presentationTone
                )
                completeDeckGenerationPipeline(
                    deckId = deckId,
                    studentName = studentName,
                    rollNumber = rollNumber,
                    course = course,
                    institution = institution,
                    outline = outline,
                    theme = theme,
                    photoStyle = photoStyle,
                    layoutTemplate = layoutTemplate,
                    totalSteps = totalSteps
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Presentation generation failed", e)
                if (!isGuestPreview) {
                    withContext(NonCancellable) {
                        runCatching {
                            repository.upsertPresentationDraft(
                                PresentationDraft(
                                    userId = currentUserId,
                                    topic = topic.trim(),
                                    studentName = studentName.trim(),
                                    rollNumber = rollNumber.trim(),
                                    course = course.trim(),
                                    institution = institution.trim(),
                                    themeId = theme.name,
                                    layoutTemplateId = layoutTemplate.name,
                                    photoStyle = photoStyle.name,
                                    slideCount = slideCount.coerceIn(4, 10).toLong(),
                                    activeDraftDeckId = deckId,
                                    generationStage = "INTERRUPTED",
                                    completedSlides = 0L,
                                    totalSlides = slideCount.toLong()
                                )
                            )
                        }
                    }
                }
                val sanitizedErr = QuotaErrorSanitizer.sanitizeAiError(
                    e,
                    if (isGuestPreview) {
                        "Failed to generate presentation in Preview Mode."
                    } else {
                        "Failed to generate presentation. Your draft is backed up in Firestore."
                    }
                )
                trackUserActivity(
                    category = ActivityCategory.DECK_ERROR,
                    severity = ActivitySeverity.WARNING,
                    actionTitle = "Deck Generation Interrupted",
                    detail = sanitizedErr.take(240),
                    targetId = deckId
                )
                _generationState.value = GenerationUiState.Error(sanitizedErr)
            }
        }
    }

    fun generatePresentationFromAudio(
        audioFile: File,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle,
        layoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED,
        aiEngine: AiEngineModel = AiEngineModel.AUTO_LADDER
    ) {
        val safeName = studentName.trim()
            .ifBlank { presenterProfile.value?.studentName.orEmpty() }
            .ifBlank { currentUserDisplayName }
            .ifBlank { "Student Presenter" }
        val safeRoll = rollNumber.trim()
            .ifBlank { presenterProfile.value?.rollNumber.orEmpty() }
            .ifBlank { "VOICE-01" }

        viewModelScope.launch {
            val totalSteps = slideCount + 2
            val deckId = "deck_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val skeletonDeck = buildSkeletonPreviewDeck(
                deckId = deckId,
                topic = "Voice Pitch Presentation",
                studentName = safeName,
                rollNumber = safeRoll,
                course = course.trim(),
                institution = institution.trim(),
                slideCount = slideCount,
                theme = theme,
                photoStyle = photoStyle,
                layoutTemplate = layoutTemplate
            )
            _generationState.value = GenerationUiState.Generating(
                stageMessage = "Analyzing voice memo with ${aiEngine.displayName}...",
                completedSteps = 0,
                totalSteps = totalSteps,
                previewDeck = skeletonDeck,
                activeGeneratingSlideIndex = 0,
                currentSlideStageLabel = "Transcribing & Outlining (${aiEngine.tierBadge})..."
            )
            try {
                val outline = aiGenerator.generateOutlineFromAudio(
                    audioFile = audioFile,
                    studentName = safeName,
                    rollNumber = safeRoll,
                    course = course,
                    institution = institution,
                    slideCount = slideCount,
                    theme = theme,
                    photoStyle = photoStyle,
                    layoutTemplate = layoutTemplate,
                    aiEngine = aiEngine
                )
                completeDeckGenerationPipeline(
                    deckId = deckId,
                    studentName = safeName,
                    rollNumber = safeRoll,
                    course = course,
                    institution = institution,
                    outline = outline,
                    theme = theme,
                    photoStyle = photoStyle,
                    layoutTemplate = layoutTemplate,
                    totalSteps = totalSteps
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice-to-Slide generation failed", e)
                _generationState.value = GenerationUiState.Error(
                    QuotaErrorSanitizer.sanitizeAiError(
                        e,
                        "Failed to convert voice memo to slides. Please try again."
                    )
                )
            } finally {
                runCatching { audioFile.delete() }
            }
        }
    }

    fun resumeDraftGeneration(draftDeck: PresentationDeck) {
        if (_generationState.value is GenerationUiState.Generating || draftDeck.slides.isEmpty()) return
        viewModelScope.launch {
            val existingSlides = draftDeck.slides
            val completedCount = existingSlides.count { slide ->
                AiPresentationGenerator.getSlideImageFile(appContext, draftDeck.id, slide.imageFileName) != null
            }
            val totalSteps = existingSlides.size + 2
            val firstPending = existingSlides.indexOfFirst { slide ->
                AiPresentationGenerator.getSlideImageFile(appContext, draftDeck.id, slide.imageFileName) == null
            }.takeIf { it >= 0 }
            _generationState.value = GenerationUiState.Generating(
                stageMessage = "Resuming draft backup (${completedCount}/${existingSlides.size} photos ready)...",
                completedSteps = completedCount + 1,
                totalSteps = totalSteps,
                previewDeck = draftDeck,
                activeGeneratingSlideIndex = firstPending,
                currentSlideStageLabel = "Resuming AI Visuals..."
            )
            runPhotoGenerationWithPeriodicAutoSave(
                initialDeck = draftDeck.copy(status = DeckStatus.DRAFT.name),
                totalSteps = totalSteps
            )
        }
    }

    private fun buildSkeletonPreviewDeck(
        deckId: String,
        topic: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        slideCount: Int,
        theme: SlideThemeId,
        photoStyle: PhotoStyle,
        layoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED
    ): PresentationDeck {
        val layouts = when (layoutTemplate) {
            PresentationLayoutTemplate.SPLIT_STORYTELLING -> listOf(
                SlideLayoutType.SPLIT_PHOTO_RIGHT,
                SlideLayoutType.SPLIT_PHOTO_LEFT
            )
            PresentationLayoutTemplate.DATA_METRICS_FOCUS -> listOf(
                SlideLayoutType.METRICS_HIGHLIGHT,
                SlideLayoutType.COMPARISON,
                SlideLayoutType.SPLIT_PHOTO_RIGHT
            )
            PresentationLayoutTemplate.HERO_VISUAL_SPOTLIGHT -> listOf(
                SlideLayoutType.FULL_HERO_PHOTO,
                SlideLayoutType.SPLIT_PHOTO_LEFT,
                SlideLayoutType.FULL_HERO_PHOTO
            )
            PresentationLayoutTemplate.COMPARISON_MATRIX -> listOf(
                SlideLayoutType.COMPARISON,
                SlideLayoutType.SPLIT_PHOTO_RIGHT,
                SlideLayoutType.METRICS_HIGHLIGHT
            )
            PresentationLayoutTemplate.AUTO_BALANCED -> listOf(
                SlideLayoutType.SPLIT_PHOTO_RIGHT,
                SlideLayoutType.METRICS_HIGHLIGHT,
                SlideLayoutType.SPLIT_PHOTO_LEFT,
                SlideLayoutType.COMPARISON,
                SlideLayoutType.FULL_HERO_PHOTO
            )
        }
        val clamped = slideCount.coerceIn(4, 10)
        val skeletonSlides = (1..clamped).map { num ->
            val layout = when (num) {
                1 -> SlideLayoutType.COVER
                clamped -> SlideLayoutType.CLOSING
                else -> layouts[(num - 2) % layouts.size]
            }
            SlideItem(
                slideNumber = num.toLong(),
                title = if (num == 1) topic.ifBlank { "Cover Slide" } else "Structuring Slide $num...",
                subtitle = "AI writing bullets & visual prompt",
                layoutType = layout.name,
                imageFileName = ""
            )
        }
        return PresentationDeck(
            id = deckId,
            userId = currentUserId,
            topic = topic,
            studentName = studentName,
            rollNumber = rollNumber,
            course = course,
            institution = institution,
            themeId = theme.name,
            layoutTemplateId = layoutTemplate.name,
            photoStyle = photoStyle.name,
            status = DeckStatus.DRAFT.name,
            slideCount = clamped.toLong(),
            slides = skeletonSlides
        )
    }

    private suspend fun completeDeckGenerationPipeline(
        deckId: String,
        studentName: String,
        rollNumber: String,
        course: String,
        institution: String,
        outline: GeneratedDeckOutline,
        theme: SlideThemeId,
        photoStyle: PhotoStyle,
        layoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED,
        totalSteps: Int
    ) {
        val profileSnapshot = PresenterProfile(
            userId = currentUserId,
            studentName = studentName,
            rollNumber = rollNumber,
            course = course,
            institution = institution,
            preferredThemeId = theme.name
        )
        if (isGuestPreview) {
            _guestPresenterProfile.value = profileSnapshot
        } else {
            repository.savePresenterProfile(profileSnapshot)
        }

        // Mark ungenerated slides with blank imageFileName until actual photo file is created
        val cleanSlides = outline.slides.map { slide ->
            val hasFile = AiPresentationGenerator.getSlideImageFile(appContext, deckId, slide.imageFileName) != null
            if (hasFile) slide else slide.copy(imageFileName = "")
        }
        val draftDeck = PresentationDeck(
            id = deckId,
            userId = currentUserId,
            topic = outline.polishedTopic,
            studentName = studentName.trim(),
            rollNumber = rollNumber.trim(),
            course = course.trim(),
            institution = institution.trim(),
            themeId = theme.name,
            layoutTemplateId = layoutTemplate.name,
            photoStyle = photoStyle.name,
            status = DeckStatus.DRAFT.name,
            slideCount = cleanSlides.size.toLong(),
            slides = cleanSlides
        )

        runPhotoGenerationWithPeriodicAutoSave(
            initialDeck = draftDeck,
            totalSteps = totalSteps
        )
    }

    private suspend fun runPhotoGenerationWithPeriodicAutoSave(
        initialDeck: PresentationDeck,
        totalSteps: Int
    ) {
        val workingSlides = initialDeck.slides.toMutableList()
        var currentDeck = initialDeck.copy(status = DeckStatus.DRAFT.name)
        var dirtyVersion = 1L
        var savedVersion = 0L
        var completedPhotos = workingSlides.count {
            AiPresentationGenerator.getSlideImageFile(appContext, initialDeck.id, it.imageFileName) != null
        }

        // Immediate outline checkpoint to Firestore as DRAFT
        repository.upsertDraftPresentation(currentDeck, targetStatus = DeckStatus.DRAFT)
            .onSuccess {
                savedVersion = dirtyVersion
                val now = System.currentTimeMillis()
                _autoSaveState.value = AutoSaveUiState(
                    status = AutoSaveStatus.SAVED,
                    lastSavedAtMillis = now,
                    detail = "Outline auto-saved to Firestore (${workingSlides.size} slides)"
                )
            }
        runCatching { historyRepository.recordDeck(currentDeck) }

        val formBackupBase = PresentationDraft(
            userId = currentUserId,
            topic = currentDeck.topic,
            studentName = currentDeck.studentName,
            rollNumber = currentDeck.rollNumber,
            course = currentDeck.course,
            institution = currentDeck.institution,
            themeId = currentDeck.themeId,
            layoutTemplateId = currentDeck.layoutTemplateId,
            photoStyle = currentDeck.photoStyle,
            slideCount = currentDeck.slideCount.coerceIn(4L, 10L),
            activeDraftDeckId = currentDeck.id,
            generationStage = "GENERATING_PHOTOS",
            completedSlides = completedPhotos.toLong(),
            totalSlides = workingSlides.size.toLong()
        )
        runCatching { repository.upsertPresentationDraft(formBackupBase) }

        val periodicAutoSaveJob = viewModelScope.launch {
            while (isActive) {
                delay(GENERATION_AUTOSAVE_INTERVAL_MS)
                val snapshot = currentDeck
                val snapshotVersion = dirtyVersion
                val doneCount = completedPhotos
                if (snapshotVersion > savedVersion) {
                    _autoSaveState.value = _autoSaveState.value.copy(
                        status = AutoSaveStatus.SAVING,
                        detail = "Auto-saving slide $doneCount/${workingSlides.size}..."
                    )
                    val deckRes = repository.upsertDraftPresentation(snapshot, targetStatus = DeckStatus.DRAFT)
                    runCatching {
                        repository.upsertPresentationDraft(
                            formBackupBase.copy(
                                completedSlides = doneCount.toLong(),
                                generationStage = "PHOTOS_${doneCount}_OF_${workingSlides.size}"
                            )
                        )
                    }
                    runCatching { historyRepository.recordDeck(snapshot) }
                    if (deckRes.isSuccess) {
                        savedVersion = snapshotVersion
                        _autoSaveState.value = AutoSaveUiState(
                            status = AutoSaveStatus.SAVED,
                            lastSavedAtMillis = System.currentTimeMillis(),
                            detail = "Auto-saved ($doneCount/${workingSlides.size} photos)"
                        )
                    } else {
                        _autoSaveState.value = _autoSaveState.value.copy(
                            status = AutoSaveStatus.ERROR,
                            detail = "Auto-save retrying..."
                        )
                    }
                }
            }
        }

        try {
            val initialPendingIdx = workingSlides.indexOfFirst { slide ->
                AiPresentationGenerator.getSlideImageFile(appContext, currentDeck.id, slide.imageFileName) == null
            }.takeIf { it >= 0 }
            _generationState.value = GenerationUiState.Generating(
                stageMessage = "Outline saved! Capturing realistic photos for ${workingSlides.size} slides...",
                completedSteps = completedPhotos + 1,
                totalSteps = totalSteps,
                previewDeck = currentDeck,
                activeGeneratingSlideIndex = initialPendingIdx,
                currentSlideStageLabel = "Preparing AI Visuals..."
            )

            val style = currentDeck.resolvedPhotoStyle()
            var photoQuotaNotice: String? = null
            for (index in workingSlides.indices) {
                val slide = workingSlides[index]
                val alreadyHasPhoto = AiPresentationGenerator.getSlideImageFile(
                    appContext,
                    currentDeck.id,
                    slide.imageFileName
                ) != null
                if (alreadyHasPhoto) continue

                _generationState.value = GenerationUiState.Generating(
                    stageMessage = "Shooting realistic photo ${index + 1} of ${workingSlides.size}: ${slide.title}",
                    completedSteps = completedPhotos + 1,
                    totalSteps = totalSteps,
                    previewDeck = currentDeck,
                    activeGeneratingSlideIndex = index,
                    currentSlideStageLabel = "Creating AI Photo..."
                )

                try {
                    val savedFileName = aiGenerator.generateSlidePhoto(
                        deckId = currentDeck.id,
                        slideNumber = slide.slideNumber,
                        imagePrompt = slide.imagePrompt,
                        photoStyle = style
                    )
                    workingSlides[index] = slide.copy(imageFileName = savedFileName)
                    completedPhotos += 1
                    currentDeck = currentDeck.copy(
                        slides = workingSlides.toList(),
                        slideCount = workingSlides.size.toLong()
                    )
                    dirtyVersion += 1L
                    _generationState.value = GenerationUiState.Generating(
                        stageMessage = "Completed Slide ${index + 1} of ${workingSlides.size}: ${slide.title}",
                        completedSteps = completedPhotos + 1,
                        totalSteps = totalSteps,
                        previewDeck = currentDeck,
                        activeGeneratingSlideIndex = index,
                        currentSlideStageLabel = "Slide Ready ✓"
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (QuotaErrorSanitizer.isQuotaOrRateLimitError(e) ||
                        QuotaErrorSanitizer.isBlazeOrZeroLimitError(e) ||
                        com.example.data.isTransientToolsAiFailure(e)
                    ) {
                        Log.w(TAG, "AI photo quota reached on slide ${index + 1}; finalizing deck in clean studio layout", e)
                        photoQuotaNotice = "Presentation ready! AI photo quota limit reached ($completedPhotos/${workingSlides.size} photos), remaining slides saved in clean studio layout."
                        break
                    } else {
                        throw e
                    }
                }
            }

            periodicAutoSaveJob.cancel()

            _generationState.value = GenerationUiState.Generating(
                stageMessage = "Finalizing presentation & syncing cloud backup...",
                completedSteps = totalSteps - 1,
                totalSteps = totalSteps,
                previewDeck = currentDeck,
                activeGeneratingSlideIndex = null,
                currentSlideStageLabel = "Finalizing Deck..."
            )

            val saveResult = repository.upsertDraftPresentation(
                deck = currentDeck,
                targetStatus = DeckStatus.GENERATED
            )
            saveResult.fold(
                onSuccess = { savedId ->
                    val savedDeck = currentDeck.copy(
                        id = savedId,
                        status = DeckStatus.GENERATED.name
                    )
                    runCatching { historyRepository.recordDeck(savedDeck) }
                        .onFailure {
                            if (it is CancellationException) throw it
                            Log.w(TAG, "Failed to save local Room history entry", it)
                        }
                    runCatching { repository.deletePresentationDraft() }
                    runCatching {
                        repository.saveResumeSessionMetadata(
                            deck = savedDeck,
                            slideIndex = 0,
                            editingNote = "Ready to edit & refine (${savedDeck.slides.size} slides)"
                        )
                    }
                    formDraftDirty = false
                    _pendingFormDraft.value = null
                    lastSyncedFormFingerprint = ""
                    _autoSaveState.value = AutoSaveUiState(
                        status = AutoSaveStatus.SAVED,
                        lastSavedAtMillis = System.currentTimeMillis(),
                        detail = "Presentation finalized & saved"
                    )
                    AyzenixNotificationManager.notifyDeckGenerated(
                        context = appContext,
                        topic = savedDeck.topic,
                        slideCount = savedDeck.slides.size,
                        deckId = savedId
                    )
                    trackUserActivity(
                        category = ActivityCategory.DECK_CREATE,
                        severity = ActivitySeverity.INFO,
                        actionTitle = "Generated AI Deck (${savedDeck.slides.size} slides)",
                        detail = savedDeck.topic,
                        targetId = savedId
                    )
                    _generationState.value = GenerationUiState.Idle
                    _activeDeckId.value = savedId
                    _events.emit(MainEvent.OpenDeckViewer(savedId))
                    _events.emit(MainEvent.PromptExportChoiceOnCompletion(savedId))
                    _events.emit(
                        MainEvent.ShowMessage(
                            photoQuotaNotice ?: "Presentation ready! Choose PDF or PPTX to export."
                        )
                    )
                },
                onFailure = { err ->
                    _generationState.value = GenerationUiState.Error(
                        err.localizedMessage ?: "Failed to finalize presentation; draft remains safely backed up in Firestore."
                    )
                }
            )
        } catch (e: CancellationException) {
            periodicAutoSaveJob.cancel()
            withContext(NonCancellable) {
                runCatching {
                    repository.upsertDraftPresentation(currentDeck, targetStatus = DeckStatus.DRAFT)
                    repository.upsertPresentationDraft(
                        formBackupBase.copy(
                            completedSlides = completedPhotos.toLong(),
                            generationStage = "INTERRUPTED"
                        )
                    )
                    historyRepository.recordDeck(currentDeck)
                }
            }
            throw e
        } catch (e: Exception) {
            periodicAutoSaveJob.cancel()
            Log.e(TAG, "Generation interrupted, backing up latest draft", e)
            withContext(NonCancellable) {
                runCatching {
                    repository.upsertDraftPresentation(currentDeck, targetStatus = DeckStatus.DRAFT)
                    repository.upsertPresentationDraft(
                        formBackupBase.copy(
                            completedSlides = completedPhotos.toLong(),
                            generationStage = "INTERRUPTED"
                        )
                    )
                    historyRepository.recordDeck(currentDeck)
                }
                _autoSaveState.value = AutoSaveUiState(
                    status = AutoSaveStatus.SAVED,
                    lastSavedAtMillis = System.currentTimeMillis(),
                    detail = "Saved $completedPhotos/${workingSlides.size} slides to Firestore before interruption"
                )
            }
            val sanitizedErr = QuotaErrorSanitizer.sanitizeAiError(e, "Generation interrupted.")
            _generationState.value = GenerationUiState.Error(
                "$sanitizedErr Progress ($completedPhotos/${workingSlides.size} slides) was auto-saved to Firestore — tap Resume Draft anytime."
            )
        } finally {
            periodicAutoSaveJob.cancel()
        }
    }

    fun regenerateSlidePhoto(deck: PresentationDeck, slideIndex: Int) {
        if (slideIndex !in deck.slides.indices) return
        viewModelScope.launch {
            _isRegeneratingPhoto.value = true
            try {
                val slide = deck.slides[slideIndex]
                val fileName = aiGenerator.generateSlidePhoto(
                    deckId = deck.id,
                    slideNumber = slide.slideNumber,
                    imagePrompt = slide.imagePrompt,
                    photoStyle = deck.resolvedPhotoStyle()
                )
                AiPresentationGenerator.evictDeckCache(deck.id)
                val updatedSlides = deck.slides.toMutableList()
                updatedSlides[slideIndex] = slide.copy(imageFileName = fileName)
                val updatedDeck = deck.copy(slides = updatedSlides)
                repository.updatePresentation(updatedDeck).fold(
                    onSuccess = {
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        runCatching {
                            repository.saveResumeSessionMetadata(
                                deck = updatedDeck,
                                slideIndex = slideIndex,
                                editingNote = "Updated photo on Slide ${slideIndex + 1}"
                            )
                        }
                        _events.emit(MainEvent.ShowMessage("Fresh realistic photo generated for Slide ${slideIndex + 1}!"))
                    },
                    onFailure = { err ->
                        _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save updated slide photo."))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo regeneration failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "Photo generation failed.")
                    )
                )
            } finally {
                _isRegeneratingPhoto.value = false
            }
        }
    }

    fun updateSlide(deck: PresentationDeck, slideIndex: Int, updatedSlide: SlideItem) {
        if (slideIndex !in deck.slides.indices) return
        viewModelScope.launch {
            val updatedSlides = deck.slides.toMutableList()
            updatedSlides[slideIndex] = updatedSlide
            val updatedDeck = deck.copy(slides = updatedSlides)
            repository.updatePresentation(updatedDeck).fold(
                onSuccess = {
                    runCatching { historyRepository.recordDeck(updatedDeck) }
                    runCatching {
                        repository.saveResumeSessionMetadata(
                            deck = updatedDeck,
                            slideIndex = slideIndex,
                            editingNote = "Edited Slide ${slideIndex + 1}"
                        )
                    }
                    _events.emit(MainEvent.ShowMessage("Slide ${slideIndex + 1} updated."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Could not update slide."))
                }
            )
        }
    }

    fun updateDeckTheme(deck: PresentationDeck, theme: SlideThemeId) {
        viewModelScope.launch {
            val updatedDeck = deck.copy(themeId = theme.name)
            repository.updatePresentation(updatedDeck).fold(
                onSuccess = {
                    runCatching { historyRepository.recordDeck(updatedDeck) }
                    runCatching {
                        repository.saveResumeSessionMetadata(
                            deck = updatedDeck,
                            slideIndex = resumeSession.value?.takeIf { it.deckId == updatedDeck.id }?.lastSlideIndex?.toInt() ?: 0,
                            editingNote = "Switched theme to ${theme.displayName}"
                        )
                    }
                    _events.emit(MainEvent.ShowMessage("Theme switched to ${theme.displayName} (${theme.category.displayName})"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update theme."))
                }
            )
        }
    }

    fun restyleDeckWithAiTheme(deck: PresentationDeck, theme: SlideThemeId) {
        if (_isRestylingTheme.value) return
        viewModelScope.launch {
            _isRestylingTheme.value = true
            try {
                val restyledSlides = aiGenerator.restyleSlidesForTheme(
                    topic = deck.topic,
                    existingSlides = deck.slides,
                    targetTheme = theme
                )
                val updatedDeck = deck.copy(
                    themeId = theme.name,
                    slides = restyledSlides,
                    slideCount = restyledSlides.size.toLong()
                )
                repository.updatePresentation(updatedDeck).fold(
                    onSuccess = {
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        _events.emit(
                            MainEvent.ShowMessage(
                                "AI applied ${theme.category.displayName} (${theme.displayName}) layouts to ${restyledSlides.size} slides!"
                            )
                        )
                    },
                    onFailure = { err ->
                        _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save restyled deck."))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _events.emit(MainEvent.ShowMessage("AI theme styling timed out. Please try again."))
            } catch (e: Exception) {
                Log.e(TAG, "AI theme restyling failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "Failed to apply AI layout theme.")
                    )
                )
            } finally {
                _isRestylingTheme.value = false
            }
        }
    }

    fun autoRefineSlideLayout(deck: PresentationDeck, slideIndex: Int) {
        if (slideIndex !in deck.slides.indices || _refiningDeckSlide.value != null) return
        viewModelScope.launch {
            _refiningDeckSlide.value = deck.id to slideIndex
            try {
                val targetSlide = deck.slides[slideIndex]
                val prevLayout = deck.slides.getOrNull(slideIndex - 1)?.layoutType
                val nextLayout = deck.slides.getOrNull(slideIndex + 1)?.layoutType

                val refined = aiGenerator.autoRefineSlideLayout(
                    deckTopic = deck.topic,
                    slide = targetSlide,
                    totalSlides = deck.slides.size,
                    theme = deck.resolvedTheme(),
                    previousLayout = prevLayout,
                    nextLayout = nextLayout
                )

                val updatedSlides = deck.slides.toMutableList()
                updatedSlides[slideIndex] = refined.slide
                val updatedDeck = deck.copy(slides = updatedSlides)

                repository.updatePresentation(updatedDeck).fold(
                    onSuccess = {
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        runCatching {
                            repository.saveResumeSessionMetadata(
                                deck = updatedDeck,
                                slideIndex = slideIndex,
                                editingNote = "Auto-Refined Slide ${slideIndex + 1}"
                            )
                        }
                        _events.emit(
                            MainEvent.ShowMessage("Slide ${slideIndex + 1} refined: ${refined.optimizationSummary}")
                        )
                    },
                    onFailure = { err ->
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        _events.emit(
                            MainEvent.ShowMessage(err.localizedMessage ?: "Refined locally, cloud save failed.")
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _events.emit(MainEvent.ShowMessage("Layout refinement timed out. Please retry."))
            } catch (e: Exception) {
                Log.e(TAG, "Auto-refine slide layout failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "Failed to refine slide layout.")
                    )
                )
            } finally {
                _refiningDeckSlide.value = null
            }
        }
    }

    fun polishSlideWithAi(
        deck: PresentationDeck,
        slideIndex: Int,
        mode: com.example.model.SlideAiPolishMode
    ) {
        if (slideIndex !in deck.slides.indices || _refiningDeckSlide.value != null) return
        viewModelScope.launch {
            _refiningDeckSlide.value = deck.id to slideIndex
            try {
                val targetSlide = deck.slides[slideIndex]
                val transformed = aiGenerator.transformSlideWithAi(
                    deckTopic = deck.topic,
                    slide = targetSlide,
                    totalSlides = deck.slides.size,
                    theme = deck.resolvedTheme(),
                    mode = mode
                )
                val updatedSlides = deck.slides.toMutableList()
                updatedSlides[slideIndex] = transformed.slide
                val updatedDeck = deck.copy(slides = updatedSlides)

                repository.updatePresentation(updatedDeck).fold(
                    onSuccess = {
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        runCatching {
                            repository.saveResumeSessionMetadata(
                                deck = updatedDeck,
                                slideIndex = slideIndex,
                                editingNote = "${mode.displayName} Slide ${slideIndex + 1}"
                            )
                        }
                        _events.emit(
                            MainEvent.ShowMessage("Slide ${slideIndex + 1} (${mode.displayName}): ${transformed.optimizationSummary}")
                        )
                    },
                    onFailure = { err ->
                        runCatching { historyRepository.recordDeck(updatedDeck) }
                        _events.emit(
                            MainEvent.ShowMessage(err.localizedMessage ?: "Polished locally, cloud save failed.")
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _events.emit(MainEvent.ShowMessage("Slide Architect timed out. Please retry."))
            } catch (e: Exception) {
                Log.e(TAG, "Slide Architect polish failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "Failed to transform slide with AI.")
                    )
                )
            } finally {
                _refiningDeckSlide.value = null
            }
        }
    }

    // --- PER-SLIDE VOICE-OVER RECORDING & AI SYNCHRONIZED AUDIO ---

    fun startSlideVoiceOver(deck: PresentationDeck, slideIndex: Int) {
        if (slideIndex !in deck.slides.indices) return
        if (_recordingSlideIndex.value != null || _audioSyncProgress.value.isProcessing) return
        stopDeckAudioPlayback()

        val slide = deck.slides[slideIndex]
        try {
            voiceOverManager.startSlideRecording(deck.id, slide.slideNumber)
            _recordingSlideIndex.value = slideIndex
            _recordingElapsedSec.value = 0
            voiceTimerJob?.cancel()
            voiceTimerJob = viewModelScope.launch {
                var sec = 0
                while (isActive) {
                    delay(1000L)
                    sec += 1
                    _recordingElapsedSec.value = sec
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start slide voice-over recording", e)
            voiceOverManager.stopRecordingSilently()
            _recordingSlideIndex.value = null
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Unable to start microphone for Slide ${slideIndex + 1}."))
            }
        }
    }

    fun stopAndSaveSlideVoiceOver(deck: PresentationDeck, slideIndex: Int) {
        if (_recordingSlideIndex.value == null) return
        voiceTimerJob?.cancel()
        voiceTimerJob = null
        _recordingSlideIndex.value = null
        _recordingElapsedSec.value = 0

        if (slideIndex !in deck.slides.indices) {
            voiceOverManager.stopRecordingSilently()
            return
        }

        viewModelScope.launch {
            val clip = voiceOverManager.stopSlideRecording()
            if (clip == null) {
                _events.emit(MainEvent.ShowMessage("No voice-over audio captured for Slide ${slideIndex + 1}."))
                return@launch
            }
            val currentSlide = deck.slides[slideIndex]
            val oldFile = currentSlide.voiceOverFileName
            if (oldFile.isNotBlank() && oldFile != clip.fileName) {
                SlideVoiceOverManager.deleteAudioFile(appContext, deck.id, oldFile)
            }
            val updatedSlides = deck.slides.toMutableList()
            updatedSlides[slideIndex] = currentSlide.copy(
                voiceOverFileName = clip.fileName,
                voiceOverDurationMs = clip.durationMs
            )
            val updatedDeck = deck.copy(slides = updatedSlides)
            saveUpdatedDeckVoiceState(
                updatedDeck = updatedDeck,
                successMsg = "Saved ${SlideVoiceOverManager.formatDurationMs(clip.durationMs)} voice-over for Slide ${slideIndex + 1}!"
            )
        }
    }

    fun deleteSlideVoiceOver(deck: PresentationDeck, slideIndex: Int) {
        if (slideIndex !in deck.slides.indices) return
        if (_playbackState.value.deckId == deck.id) {
            stopDeckAudioPlayback()
        }
        val slide = deck.slides[slideIndex]
        SlideVoiceOverManager.deleteAudioFile(appContext, deck.id, slide.voiceOverFileName)
        SlideVoiceOverManager.deleteAudioFile(appContext, deck.id, slide.aiSyncedAudioFileName)

        val updatedSlides = deck.slides.toMutableList()
        updatedSlides[slideIndex] = slide.copy(
            voiceOverFileName = "",
            aiSyncedAudioFileName = "",
            voiceOverDurationMs = 0L,
            aiSyncedDurationMs = 0L,
            syncedTranscript = "",
            syncedCuesJson = ""
        )
        viewModelScope.launch {
            saveUpdatedDeckVoiceState(
                updatedDeck = deck.copy(slides = updatedSlides),
                successMsg = "Removed voice-over for Slide ${slideIndex + 1}."
            )
        }
    }

    fun generateSynchronizedPresentationAudio(deck: PresentationDeck) {
        if (deck.slides.isEmpty() || _audioSyncProgress.value.isProcessing) return
        if (_recordingSlideIndex.value != null) {
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage("Stop recording before generating synchronized AI audio."))
            }
            return
        }
        stopDeckAudioPlayback()

        viewModelScope.launch {
            val total = deck.slides.size
            val updatedSlides = deck.slides.toMutableList()
            try {
                for (index in updatedSlides.indices) {
                    val slide = updatedSlides[index]
                    val recordedFile = SlideVoiceOverManager.getAudioFile(appContext, deck.id, slide.voiceOverFileName)
                    val stageHint = if (recordedFile != null) {
                        "Listening to Slide ${index + 1}/$total voice-over & aligning cues..."
                    } else {
                        "Scripting AI narration for Slide ${index + 1}/$total..."
                    }
                    _audioSyncProgress.value = AudioSyncProgress(
                        isProcessing = true,
                        currentSlide = index + 1,
                        totalSlides = total,
                        statusMessage = stageHint
                    )

                    val nextSlideTitle = updatedSlides.getOrNull(index + 1)?.title
                    val plan = aiGenerator.generateSynchronizedSlideNarration(
                        deckTopic = deck.topic,
                        slide = slide,
                        totalSlides = total,
                        recordedAudioFile = recordedFile,
                        recordedDurationMs = slide.voiceOverDurationMs,
                        nextSlideTitle = nextSlideTitle
                    )

                    _audioSyncProgress.value = AudioSyncProgress(
                        isProcessing = true,
                        currentSlide = index + 1,
                        totalSlides = total,
                        statusMessage = "Rendering studio AI audio for Slide ${index + 1}/$total..."
                    )

                    val synthesized = voiceOverManager.synthesizeNarrationToWavFile(
                        deckId = deck.id,
                        slideNumber = slide.slideNumber,
                        narrationText = plan.polishedNarration
                    )
                    if (slide.aiSyncedAudioFileName.isNotBlank() && slide.aiSyncedAudioFileName != synthesized.fileName) {
                        SlideVoiceOverManager.deleteAudioFile(appContext, deck.id, slide.aiSyncedAudioFileName)
                    }

                    val cueTargetDuration = when {
                        synthesized.durationMs > 0L -> synthesized.durationMs
                        slide.voiceOverDurationMs > 0L -> slide.voiceOverDurationMs
                        else -> 8_000L
                    }
                    val timedCues = plan.cueBlueprints.map { bp ->
                        SlideAudioCue(
                            timeMs = (bp.fractionOfSlide * cueTargetDuration).toLong().coerceAtLeast(0L),
                            caption = bp.caption,
                            bulletIndex = bp.bulletIndex
                        )
                    }
                    val cuesJson = SlideItem.encodeAudioCuesJson(timedCues)

                    updatedSlides[index] = slide.copy(
                        aiSyncedAudioFileName = synthesized.fileName,
                        aiSyncedDurationMs = synthesized.durationMs,
                        syncedTranscript = plan.polishedNarration,
                        syncedCuesJson = cuesJson
                    )
                }

                val syncedDeck = deck.copy(slides = updatedSlides)
                saveUpdatedDeckVoiceState(
                    updatedDeck = syncedDeck,
                    successMsg = "AI synchronized audio & live cues ready for all $total slides!"
                )
                _playbackState.value = _playbackState.value.copy(
                    deckId = syncedDeck.id,
                    source = VoiceOverSource.AI_SYNCED
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI audio synchronization timed out", e)
                _events.emit(MainEvent.ShowMessage("Audio synchronization timed out. Check connection and retry."))
            } catch (e: Exception) {
                Log.e(TAG, "AI audio synchronization failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "Failed to generate synchronized audio.")
                    )
                )
            } finally {
                _audioSyncProgress.value = AudioSyncProgress()
            }
        }
    }

    fun playPresentationAudio(
        deck: PresentationDeck,
        slideIndex: Int,
        preferredSource: VoiceOverSource = _playbackState.value.source,
        continuousDeckMode: Boolean = true
    ) {
        if (deck.slides.isEmpty()) return
        val clampedIndex = slideIndex.coerceIn(deck.slides.indices)
        activePlaybackDeck = deck
        startSlidePlaybackInternal(
            deck = deck,
            slideIndex = clampedIndex,
            preferredSource = preferredSource,
            continuousDeckMode = continuousDeckMode
        )
    }

    private fun startSlidePlaybackInternal(
        deck: PresentationDeck,
        slideIndex: Int,
        preferredSource: VoiceOverSource,
        continuousDeckMode: Boolean
    ) {
        if (slideIndex !in deck.slides.indices) {
            stopDeckAudioPlayback()
            return
        }
        val slide = deck.slides[slideIndex]
        val resolved = SlideVoiceOverManager.resolvePlayableAudio(appContext, deck.id, slide, preferredSource)
        if (resolved == null) {
            if (continuousDeckMode) {
                val nextPlayable = ((slideIndex + 1) until deck.slides.size).firstOrNull { idx ->
                    SlideVoiceOverManager.resolvePlayableAudio(appContext, deck.id, deck.slides[idx], preferredSource) != null
                }
                if (nextPlayable != null) {
                    startSlidePlaybackInternal(deck, nextPlayable, preferredSource, continuousDeckMode = true)
                    return
                }
            }
            stopDeckAudioPlayback()
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage("Record a voice-over or tap 'AI Generate Synced Audio' first."))
            }
            return
        }

        val cues = scaleCuesForPlayback(slide, resolved.actualSource, resolved.durationMs)
        val initialCue = cues.firstOrNull()
        _playbackState.value = DeckAudioPlaybackState(
            deckId = deck.id,
            isPlaying = true,
            continuousDeckMode = continuousDeckMode,
            currentSlideIndex = slideIndex,
            positionMs = 0L,
            durationMs = resolved.durationMs.coerceAtLeast(1_000L),
            source = preferredSource,
            activeCaption = initialCue?.caption ?: slide.syncedTranscript.ifBlank { slide.title },
            highlightedBulletIndex = initialCue?.bulletIndex?.takeIf { it >= 0 }
        )

        voiceOverManager.playAudioFile(
            file = resolved.file,
            onPreparedDurationMs = { actualDur ->
                val adjustedCues = scaleCuesForPlayback(slide, resolved.actualSource, actualDur)
                _playbackState.value = _playbackState.value.copy(durationMs = actualDur)
                startPlaybackTicker(adjustedCues, slide)
            },
            onCompleted = {
                playbackTickerJob?.cancel()
                val latestDeck = activePlaybackDeck ?: deck
                if (continuousDeckMode && slideIndex < latestDeck.slides.lastIndex) {
                    startSlidePlaybackInternal(
                        deck = latestDeck,
                        slideIndex = slideIndex + 1,
                        preferredSource = _playbackState.value.source,
                        continuousDeckMode = true
                    )
                } else {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        positionMs = 0L,
                        highlightedBulletIndex = null
                    )
                }
            },
            onError = { errMsg ->
                stopDeckAudioPlayback()
                viewModelScope.launch {
                    _events.emit(MainEvent.ShowMessage(errMsg))
                }
            }
        )
    }

    private fun scaleCuesForPlayback(
        slide: SlideItem,
        actualSource: VoiceOverSource,
        actualDurationMs: Long
    ): List<SlideAudioCue> {
        val rawCues = slide.parsedAudioCues()
        if (rawCues.isEmpty()) return emptyList()
        val cueBaseDuration = when {
            slide.aiSyncedDurationMs > 0L -> slide.aiSyncedDurationMs
            slide.voiceOverDurationMs > 0L -> slide.voiceOverDurationMs
            else -> actualDurationMs
        }.coerceAtLeast(1_000L)
        val ratio = if (actualSource == VoiceOverSource.AI_SYNCED) {
            1.0
        } else {
            actualDurationMs.toDouble() / cueBaseDuration.toDouble()
        }
        return rawCues.map { cue ->
            cue.copy(timeMs = (cue.timeMs * ratio).toLong().coerceIn(0L, actualDurationMs))
        }
    }

    private fun startPlaybackTicker(cues: List<SlideAudioCue>, slide: SlideItem) {
        playbackTickerJob?.cancel()
        playbackTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(160L)
                if (!voiceOverManager.isPlaying()) continue
                val pos = voiceOverManager.currentPositionMs()
                val matchedCue = cues.lastOrNull { it.timeMs <= pos } ?: cues.firstOrNull()
                _playbackState.value = _playbackState.value.copy(
                    positionMs = pos,
                    activeCaption = matchedCue?.caption ?: slide.syncedTranscript.ifBlank { slide.title },
                    highlightedBulletIndex = matchedCue?.bulletIndex?.takeIf { it >= 0 }
                )
            }
        }
    }

    fun togglePlaybackPause(deck: PresentationDeck, activeSlideIndex: Int) {
        val current = _playbackState.value
        if (current.deckId == deck.id && current.durationMs > 0L && voiceOverManager.currentPositionMs() > 0L) {
            if (current.isPlaying) {
                if (voiceOverManager.pausePlayback()) {
                    _playbackState.value = current.copy(isPlaying = false)
                }
            } else {
                if (voiceOverManager.resumePlayback()) {
                    _playbackState.value = current.copy(isPlaying = true)
                } else {
                    playPresentationAudio(deck, activeSlideIndex, current.source, continuousDeckMode = true)
                }
            }
        } else {
            playPresentationAudio(deck, activeSlideIndex, current.source, continuousDeckMode = true)
        }
    }

    fun seekPlaybackTo(positionMs: Long) {
        val dur = _playbackState.value.durationMs.coerceAtLeast(1L)
        val target = positionMs.coerceIn(0L, dur)
        voiceOverManager.seekTo(target)
        _playbackState.value = _playbackState.value.copy(positionMs = target)
    }

    fun switchPlaybackSource(deck: PresentationDeck, source: VoiceOverSource, currentSlideIndex: Int) {
        val wasPlaying = _playbackState.value.isPlaying && _playbackState.value.deckId == deck.id
        _playbackState.value = _playbackState.value.copy(deckId = deck.id, source = source)
        if (wasPlaying) {
            playPresentationAudio(deck, currentSlideIndex, source, continuousDeckMode = _playbackState.value.continuousDeckMode)
        }
    }

    fun stopDeckAudioPlayback() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        activePlaybackDeck = null
        voiceOverManager.stopPlayback()
        _playbackState.value = _playbackState.value.copy(
            isPlaying = false,
            positionMs = 0L,
            activeCaption = "",
            highlightedBulletIndex = null
        )
    }

    private suspend fun saveUpdatedDeckVoiceState(updatedDeck: PresentationDeck, successMsg: String) {
        repository.updatePresentation(updatedDeck).fold(
            onSuccess = {
                runCatching { historyRepository.recordDeck(updatedDeck) }
                _events.emit(MainEvent.ShowMessage(successMsg))
            },
            onFailure = {
                runCatching { historyRepository.recordDeck(updatedDeck) }
                _events.emit(MainEvent.ShowMessage("$successMsg (Saved offline)"))
            }
        )
    }

    fun exportDeckToPptx(deck: PresentationDeck) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            val totalEst = deck.slides.size.coerceAtLeast(1) + 2
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "PPTX",
                deckTopic = deck.topic,
                currentStep = 0,
                totalSteps = totalEst,
                progressFraction = 0f,
                statusMessage = "Initializing PowerPoint .pptx packager..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val (file, uri) = PptxExporter.exportDeckToPptx(
                    context = appContext,
                    deck = deck,
                    watermarkFooter = watermark
                ) { step, total, message ->
                    val fraction = if (total > 0) (step.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _exportProgress.value = _exportProgress.value.copy(
                        currentStep = step,
                        totalSteps = total,
                        progressFraction = fraction,
                        statusMessage = message
                    )
                }
                _events.emit(MainEvent.SharePptx(uri, file.name))
                runCatching {
                    historyRepository.recordDeck(deck)
                    historyRepository.markExported(deck.id, "PPTX")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PPTX export failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to export .pptx file."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun downloadDeckAsPptx(deck: PresentationDeck) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            val totalEst = deck.slides.size.coerceAtLeast(1) + 3
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "PPTX",
                deckTopic = deck.topic,
                currentStep = 0,
                totalSteps = totalEst,
                progressFraction = 0f,
                statusMessage = "Preparing .pptx archive & slide photos..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val result = PptxExporter.downloadDeckToPptx(
                    context = appContext,
                    deck = deck,
                    watermarkFooter = watermark
                ) { step, total, message ->
                    val fraction = if (total > 0) (step.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _exportProgress.value = _exportProgress.value.copy(
                        currentStep = step,
                        totalSteps = total,
                        progressFraction = fraction,
                        statusMessage = message
                    )
                }
                runCatching {
                    historyRepository.recordDeck(deck)
                    historyRepository.markExported(deck.id, "PPTX")
                }
                if (result.savedToDownloads) {
                    AyzenixNotificationManager.notifyExportCompleted(appContext, result.fileName, "PPTX Presentation")
                    _events.emit(MainEvent.ShowMessage("Downloaded ${result.fileName} to Downloads/AYZENIX"))
                } else {
                    _events.emit(
                        MainEvent.RequestSafSave(
                            sourceFile = result.localFile,
                            suggestedFileName = result.fileName,
                            mimeType = PptxExporter.MIME_PPTX
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PPTX download failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to download .pptx file."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun downloadDeckAsPdf(deck: PresentationDeck) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            val totalEst = deck.slides.size.coerceAtLeast(1) + 2
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "PDF",
                deckTopic = deck.topic,
                currentStep = 0,
                totalSteps = totalEst,
                progressFraction = 0f,
                statusMessage = "Initializing 16:9 PDF renderer..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val result = PdfExporter.downloadDeckToPdf(
                    context = appContext,
                    deck = deck,
                    watermarkFooter = watermark
                ) { step, total, message ->
                    val fraction = if (total > 0) (step.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _exportProgress.value = _exportProgress.value.copy(
                        currentStep = step,
                        totalSteps = total,
                        progressFraction = fraction,
                        statusMessage = message
                    )
                }
                runCatching {
                    historyRepository.recordDeck(deck)
                    historyRepository.markExported(deck.id, "PDF")
                }
                if (result.savedToDownloads) {
                    AyzenixNotificationManager.notifyExportCompleted(appContext, result.fileName, "PDF Document")
                    _events.emit(MainEvent.ShowMessage("Downloaded ${result.fileName} to Downloads/AYZENIX"))
                } else {
                    _events.emit(
                        MainEvent.RequestSafSave(
                            sourceFile = result.localFile,
                            suggestedFileName = result.fileName,
                            mimeType = PptxExporter.MIME_PDF
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF download failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to download .pdf file."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun exportDeckToPdf(deck: PresentationDeck) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            val totalEst = deck.slides.size.coerceAtLeast(1) + 1
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "PDF",
                deckTopic = deck.topic,
                currentStep = 0,
                totalSteps = totalEst,
                progressFraction = 0f,
                statusMessage = "Rendering slides to PDF..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val (file, uri) = PdfExporter.exportDeckToPdf(
                    context = appContext,
                    deck = deck,
                    watermarkFooter = watermark
                ) { step, total, message ->
                    val fraction = if (total > 0) (step.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _exportProgress.value = _exportProgress.value.copy(
                        currentStep = step,
                        totalSteps = total,
                        progressFraction = fraction,
                        statusMessage = message
                    )
                }
                _events.emit(MainEvent.SharePdf(uri, file.name))
                runCatching {
                    historyRepository.recordDeck(deck)
                    historyRepository.markExported(deck.id, "PDF")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF share export failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to export .pdf file."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun saveExportedFileToSafUri(sourceFile: File, destUri: Uri, fileName: String) {
        viewModelScope.launch {
            try {
                PptxExporter.copyFileToSafUri(appContext, sourceFile, destUri)
                _events.emit(MainEvent.ShowMessage("Saved $fileName successfully!"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SAF file save failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to save file."))
            }
        }
    }

    fun publishQrShare(deck: PresentationDeck) {
        viewModelScope.launch {
            _isSharingOrJoining.value = true
            repository.publishClassroomShare(deck).fold(
                onSuccess = { share ->
                    _activeClassroomShare.value = share
                    runCatching {
                        historyRepository.recordDeck(deck.copy(joinCode = share.joinCode))
                    }
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Could not publish QR share code."))
                }
            )
            _isSharingOrJoining.value = false
        }
    }

    fun shareQrPngCard(share: ClassroomShare) {
        viewModelScope.launch {
            runCatching {
                val file = com.example.data.QrCodeGenerator.createShareCardPngFile(
                    context = appContext,
                    topic = share.topic,
                    joinCode = share.joinCode,
                    studentName = share.studentName,
                    slideCount = share.slides.size
                )
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
                _events.emit(MainEvent.ShareImage(uri, file.name))
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to generate QR image card."))
            }
        }
    }

    fun shareIdentityCardPng(
        fullName: String,
        role: UserRole,
        idCardNumber: String,
        email: String,
        institution: String,
        department: String,
        uid: String
    ) {
        viewModelScope.launch {
            runCatching {
                val file = com.example.data.QrCodeGenerator.createIdentityCardPngFile(
                    context = appContext,
                    fullName = fullName,
                    roleBadge = role.shortBadge,
                    roleFirestoreKey = role.firestoreRole,
                    idCardNumber = idCardNumber,
                    email = email,
                    institution = institution,
                    department = department,
                    uid = uid
                )
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
                _events.emit(MainEvent.ShareImage(uri, file.name))
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to export ID card image."))
            }
        }
    }

    fun dismissQrShare() {
        _activeClassroomShare.value = null
    }

    fun lookupClassroomCode(rawCode: String) {
        viewModelScope.launch {
            _isSharingOrJoining.value = true
            repository.fetchClassroomShareByCode(rawCode).fold(
                onSuccess = { share ->
                    _joinedClassroomShare.value = share
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Classroom code not found."))
                }
            )
            _isSharingOrJoining.value = false
        }
    }

    fun importJoinedShare(share: ClassroomShare, studentName: String, rollNumber: String) {
        viewModelScope.launch {
            _isSharingOrJoining.value = true
            val resolvedName = studentName.trim()
                .ifBlank { presenterProfile.value?.studentName.orEmpty() }
                .ifBlank { currentUserDisplayName }
                .ifBlank { share.studentName }
            val resolvedRoll = rollNumber.trim()
                .ifBlank { presenterProfile.value?.rollNumber.orEmpty() }
                .ifBlank { share.rollNumber }
            repository.importSharedDeck(share, resolvedName, resolvedRoll).fold(
                onSuccess = { importedDeck ->
                    runCatching { historyRepository.recordDeck(importedDeck) }
                    _joinedClassroomShare.value = null
                    _activeDeckId.value = importedDeck.id
                    _events.emit(MainEvent.ShowMessage("Imported \"${importedDeck.topic}\" to My Decks!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to import shared deck."))
                }
            )
            _isSharingOrJoining.value = false
        }
    }

    fun openJoinedSharePreview(share: ClassroomShare) {
        val preview = PresentationDeck(
            id = "share_${share.joinCode}",
            userId = share.ownerUid,
            topic = share.topic,
            studentName = share.studentName,
            rollNumber = share.rollNumber,
            course = share.course,
            institution = share.institution,
            themeId = share.themeId,
            photoStyle = share.photoStyle,
            status = share.status,
            slideCount = share.slides.size.toLong(),
            slides = share.slides,
            joinCode = share.joinCode
        )
        _joinedClassroomShare.value = null
        _previewSharedDeck.value = preview
        _activeDeckId.value = preview.id
    }

    fun dismissJoinedShare() {
        _joinedClassroomShare.value = null
    }

    fun sendOwnerBroadcast(
        title: String,
        message: String,
        audience: String,
        priority: String,
        joinCode: String
    ) {
        viewModelScope.launch {
            if (enforceConductGuard(title, message)) return@launch
            repository.sendOwnerBroadcast(title, message, audience, priority, joinCode).fold(
                onSuccess = { id ->
                    AyzenixNotificationManager.notifyBroadcastAnnouncement(
                        context = appContext,
                        broadcastId = id,
                        title = title,
                        message = message,
                        priority = priority,
                        joinCode = joinCode
                    )
                    _events.emit(MainEvent.ShowMessage("Broadcast published to student devices!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to send broadcast."))
                }
            )
        }
    }

    fun deleteBroadcast(broadcastId: String) {
        viewModelScope.launch {
            repository.deleteBroadcast(broadcastId).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Broadcast deleted."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to delete broadcast."))
                }
            )
        }
    }

    fun deleteDownloadEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteDownloadEvent(eventId).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Download log removed."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to remove download log."))
                }
            )
        }
    }

    fun deleteDeck(deckId: String) {
        if (_playbackState.value.deckId == deckId) {
            stopDeckAudioPlayback()
        }
        viewModelScope.launch {
            repository.deletePresentation(deckId).fold(
                onSuccess = {
                    AiPresentationGenerator.evictDeckCache(deckId)
                    SlideVoiceOverManager.deleteDeckAudioDir(appContext, deckId)
                    if (_activeDeckId.value == deckId) _activeDeckId.value = null
                    if (resumeSession.value?.deckId == deckId) {
                        runCatching { repository.clearResumeSessionMetadata() }
                    }
                    _events.emit(MainEvent.ShowMessage("Presentation deleted."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Delete failed."))
                }
            )
        }
    }

    // --- PRESENTATION RESUME METADATA ACTIONS ---

    fun saveCurrentPresentationMetadata(
        deck: PresentationDeck,
        slideIndex: Int,
        editingNote: String = "Saved at Slide ${slideIndex + 1}",
        showConfirmation: Boolean = true
    ) {
        if (deck.id.isBlank() || deck.id.startsWith("share_")) {
            if (showConfirmation) {
                viewModelScope.launch {
                    _events.emit(MainEvent.ShowMessage("Import this shared deck first to bookmark it for resume."))
                }
            }
            return
        }
        viewModelScope.launch {
            if (showConfirmation) _isSavingSessionMetadata.value = true
            repository.saveResumeSessionMetadata(
                deck = deck,
                slideIndex = slideIndex,
                editingNote = editingNote
            ).fold(
                onSuccess = {
                    if (showConfirmation) {
                        _events.emit(
                            MainEvent.ShowMessage(
                                "Presentation metadata saved to Firestore (Slide ${slideIndex + 1}). Resume anytime from Home!"
                            )
                        )
                    }
                },
                onFailure = { err ->
                    if (showConfirmation) {
                        _events.emit(
                            MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save resume metadata.")
                        )
                    }
                }
            )
            if (showConfirmation) _isSavingSessionMetadata.value = false
        }
    }

    fun resumeEditingFromSession(session: ResumeSessionMetadata) {
        if (!session.hasValidTarget()) return
        val targetSlide = session.lastSlideIndex.toInt().coerceAtLeast(0)
        viewModelScope.launch {
            val remoteDeck = repository.fetchPresentationById(session.deckId).getOrNull()
            val deckFromList = (myDecksState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == session.deckId }
            val resolvedDeck = remoteDeck ?: deckFromList
            if (resolvedDeck != null) {
                _resumeTargetSlide.value = resolvedDeck.id to targetSlide.coerceIn(
                    0,
                    (resolvedDeck.slides.size - 1).coerceAtLeast(0)
                )
                _activeDeckId.value = resolvedDeck.id
            } else {
                repository.clearResumeSessionMetadata()
                _events.emit(MainEvent.ShowMessage("That saved presentation was removed. Bookmark cleared."))
            }
        }
    }

    fun consumeResumeTargetSlide(deckId: String) {
        if (_resumeTargetSlide.value?.first == deckId) {
            _resumeTargetSlide.value = null
        }
    }

    fun clearResumeSession() {
        viewModelScope.launch {
            repository.clearResumeSessionMetadata().fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Resume bookmark cleared from Home screen."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to clear resume bookmark."))
                }
            )
        }
    }

    // --- ONLINE STUDY HUB LIVE CLASSROOM ACTIONS ---

    fun selectStudySession(sessionId: String) {
        _selectedStudySessionId.value = sessionId
    }

    fun startLiveStudyClass(
        title: String,
        track: StudyTrack,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String,
        liveStatus: StudySessionStatus = StudySessionStatus.LIVE,
        enterRoomImmediately: Boolean = true
    ) {
        if (_isPublishingStudySession.value) return
        viewModelScope.launch {
            _isPublishingStudySession.value = true
            repository.createStudySession(
                title = title,
                track = track,
                blackboardNotes = blackboardNotes,
                codeSnippet = codeSnippet,
                meetingLink = meetingLink,
                pptTopicHint = pptTopicHint,
                liveStatus = liveStatus
            ).fold(
                onSuccess = { id ->
                    _selectedStudySessionId.value = id
                    if (enterRoomImmediately && liveStatus == StudySessionStatus.LIVE) {
                        _activeInAppStudyRoomId.value = id
                        val createdStub = StudySession(
                            id = id,
                            instructorUid = currentUserId,
                            title = title,
                            track = track.name,
                            liveStatus = liveStatus.name
                        )
                        repository.joinStudyRoomParticipant(createdStub)
                    }
                    _events.emit(MainEvent.ShowMessage("In-App Live Studio started! Students can join directly inside AYZENIX."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to publish online class."))
                }
            )
            _isPublishingStudySession.value = false
        }
    }

    fun openInAppStudyRoom(session: StudySession) {
        _selectedStudySessionId.value = session.id
        _activeInAppStudyRoomId.value = session.id
        viewModelScope.launch {
            repository.joinStudyRoomParticipant(session)
        }
    }

    fun closeInAppStudyRoom(session: StudySession?) {
        val targetId = _activeInAppStudyRoomId.value ?: session?.id
        _activeInAppStudyRoomId.value = null
        if (targetId.isNullOrBlank()) return
        viewModelScope.launch {
            val isHost = session != null && (session.instructorUid == currentUserId || userRole.value.isOwner)
            if (isHost) {
                repository.updateStudyLiveStageState(
                    sessionId = targetId,
                    cameraLive = false,
                    micLive = false
                )
            }
            repository.leaveStudyRoomParticipant(targetId)
        }
    }

    fun updateStudyStageState(
        sessionId: String,
        cameraLive: Boolean? = null,
        micLive: Boolean? = null,
        liveStageMode: LiveStageMode? = null,
        liveTranscriptLine: String? = null,
        whiteboardJson: String? = null,
        liveSlidePayloadJson: String? = null,
        blackboardNotes: String? = null,
        codeSnippet: String? = null
    ) {
        viewModelScope.launch {
            repository.updateStudyLiveStageState(
                sessionId = sessionId,
                cameraLive = cameraLive,
                micLive = micLive,
                liveStageMode = liveStageMode,
                liveTranscriptLine = liveTranscriptLine,
                whiteboardJson = whiteboardJson,
                liveSlidePayloadJson = liveSlidePayloadJson,
                blackboardNotes = blackboardNotes,
                codeSnippet = codeSnippet
            ).onFailure { err ->
                _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Live stage sync failed."))
            }
            if (cameraLive != null || micLive != null) {
                repository.updateOwnParticipantState(
                    sessionId = sessionId,
                    micActive = micLive,
                    cameraActive = cameraLive
                )
            }
        }
    }

    fun pushLiveDeckSlideToRoom(
        sessionId: String,
        deck: PresentationDeck,
        slideIndex: Int
    ) {
        if (deck.slides.isEmpty()) return
        val safeIdx = slideIndex.coerceIn(0, deck.slides.lastIndex)
        val slide = deck.slides[safeIdx]
        val payloadJson = LiveSlideStagePayload(
            deckTitle = deck.topic,
            slideIndex = safeIdx,
            slideCount = deck.slides.size,
            slideTitle = slide.title,
            slideSubtitle = slide.subtitle,
            highlightMetric = slide.highlightMetric,
            highlightLabel = slide.highlightLabel,
            bullets = slide.bullets,
            speakerNotes = slide.speakerNotes
        ).encode()
        updateStudyStageState(
            sessionId = sessionId,
            liveStageMode = LiveStageMode.SLIDES,
            liveSlidePayloadJson = payloadJson
        )
    }

    fun toggleRaiseHandInRoom(sessionId: String, raised: Boolean) {
        viewModelScope.launch {
            repository.updateOwnParticipantState(sessionId = sessionId, handRaised = raised)
                .onFailure { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Could not update hand-raise."))
                }
        }
    }

    fun lowerStudentHandInRoom(sessionId: String, participantUid: String) {
        viewModelScope.launch {
            repository.lowerParticipantHand(sessionId, participantUid)
        }
    }

    fun updateLiveStudyClass(
        sessionId: String,
        title: String,
        track: StudyTrack,
        liveStatus: StudySessionStatus,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String
    ) {
        if (_isPublishingStudySession.value) return
        viewModelScope.launch {
            _isPublishingStudySession.value = true
            repository.updateStudySession(
                sessionId = sessionId,
                title = title,
                track = track,
                liveStatus = liveStatus,
                blackboardNotes = blackboardNotes,
                codeSnippet = codeSnippet,
                meetingLink = meetingLink,
                pptTopicHint = pptTopicHint
            ).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Live classroom blackboard synced!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update live class."))
                }
            )
            _isPublishingStudySession.value = false
        }
    }

    fun endLiveStudyClass(session: StudySession, autoGenerateRecapPpt: Boolean = true) {
        if (_activeInAppStudyRoomId.value == session.id) {
            _activeInAppStudyRoomId.value = null
        }
        viewModelScope.launch {
            repository.updateStudyLiveStageState(
                sessionId = session.id,
                cameraLive = false,
                micLive = false,
                liveStatus = StudySessionStatus.ARCHIVED
            ).fold(
                onSuccess = {
                    repository.leaveStudyRoomParticipant(session.id)
                    if (autoGenerateRecapPpt && !isGuestPreview) {
                        _events.emit(MainEvent.ShowMessage("Class ended! AI Class PPT ban raha hai aur class ke side me add hoga..."))
                        generateRecapPptForClass(session)
                    } else {
                        _events.emit(MainEvent.ShowMessage("Live class ended and archived."))
                    }
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to end class."))
                }
            )
        }
    }

    fun generateRecapPptForClass(session: StudySession) {
        if (isGuestPreview) {
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage("Preview Mode: Sign in with Google to generate & attach AI Class PPT."))
            }
            return
        }
        if (_generatingRecapSessionId.value != null) {
            viewModelScope.launch {
                _events.emit(MainEvent.ShowMessage("AI is already generating a Class Recap PPT..."))
            }
            return
        }
        viewModelScope.launch {
            _generatingRecapSessionId.value = session.id
            try {
                val chosenTheme = when (session.resolvedTrack()) {
                    StudyTrack.CYBERSECURITY, StudyTrack.ALL_IN_ONE -> SlideThemeId.HYPERNOVA_V30
                    else -> SlideThemeId.CHROME_NOIR_V30
                }
                val doubtsSnapshot = studyDoubts.value
                    .filter { it.sessionId == session.id }
                    .take(8)
                val doubtsSummary = doubtsSnapshot.joinToString("\n") { doubt ->
                    val ans = doubt.instructorReply.trim().ifBlank { "Discussed live in class" }
                    "Q (${doubt.studentName}): ${doubt.question} -> Mentor Answer: $ans"
                }

                val outline = aiGenerator.generatePostClassRecapOutline(
                    sessionTitle = session.title,
                    trackDisplayName = session.resolvedTrack().displayName,
                    instructorName = session.instructorName.ifBlank { currentUserDisplayName.ifBlank { "Mentor" } },
                    pptTopicHint = session.pptTopicHint,
                    blackboardNotes = session.blackboardNotes,
                    codeSnippet = session.codeSnippet,
                    liveTranscript = session.liveTranscriptLine,
                    doubtsSummary = doubtsSummary,
                    slideCount = 6,
                    theme = chosenTheme,
                    photoStyle = PhotoStyle.DSLR_PHOTOJOURNALISM
                )

                val deckId = "recap_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                val slidesMutable = outline.slides.map { it.copy(imageFileName = "") }.toMutableList()

                // Quickly enrich the cover and first teaching slide with AI photography (graceful fallback on quota/timeout)
                for (photoIdx in slidesMutable.indices.take(2)) {
                    val slide = slidesMutable[photoIdx]
                    runCatching {
                        val fileName = aiGenerator.generateSlidePhoto(
                            deckId = deckId,
                            slideNumber = slide.slideNumber,
                            imagePrompt = slide.imagePrompt,
                            photoStyle = PhotoStyle.DSLR_PHOTOJOURNALISM
                        )
                        slidesMutable[photoIdx] = slide.copy(imageFileName = fileName)
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.w(TAG, "Recap slide photo ${photoIdx + 1} skipped gracefully", err)
                    }
                }

                val profile = presenterProfile.value
                val recapDeck = PresentationDeck(
                    id = deckId,
                    userId = currentUserId,
                    topic = outline.polishedTopic.take(180),
                    studentName = session.instructorName.ifBlank { currentUserDisplayName.ifBlank { "Mentor" } },
                    rollNumber = "CLASS-V15",
                    course = session.resolvedTrack().displayName,
                    institution = profile?.institution?.ifBlank { adminSettings.value.institutionName }
                        ?: adminSettings.value.institutionName,
                    themeId = chosenTheme.name,
                    layoutTemplateId = PresentationLayoutTemplate.AUTO_BALANCED.name,
                    photoStyle = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
                    status = DeckStatus.GENERATED.name,
                    slideCount = slidesMutable.size.toLong(),
                    slides = slidesMutable.toList()
                )

                val savedId = repository.upsertDraftPresentation(recapDeck, targetStatus = DeckStatus.GENERATED)
                    .getOrThrow()
                val finalizedDeck = recapDeck.copy(id = savedId)
                runCatching { historyRepository.recordDeck(finalizedDeck) }

                val share = repository.publishClassroomShare(finalizedDeck).getOrThrow()
                val attachedDeck = finalizedDeck.copy(joinCode = share.joinCode)
                runCatching { historyRepository.recordDeck(attachedDeck) }

                repository.attachRecapPptToStudySession(
                    sessionId = session.id,
                    deckId = savedId,
                    joinCode = share.joinCode,
                    deckTitle = attachedDeck.topic,
                    slideCount = attachedDeck.slides.size
                ).getOrThrow()

                AyzenixNotificationManager.notifyDeckGenerated(
                    context = appContext,
                    topic = "Class PPT: ${attachedDeck.topic}",
                    slideCount = attachedDeck.slides.size,
                    deckId = savedId
                )
                _events.emit(
                    MainEvent.ShowMessage(
                        "AI Class PPT ready (${attachedDeck.slides.size} slides) & attached beside class! Code: ${share.joinCode}"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Post-class AI Recap PPT generation failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(
                            e,
                            "Could not auto-create Class PPT right now. Tap 'AI Class PPT' button to retry."
                        )
                    )
                )
            } finally {
                _generatingRecapSessionId.value = null
            }
        }
    }

    fun openClassRecapPpt(session: StudySession) {
        if (!session.hasRecapPpt()) return
        viewModelScope.launch {
            val localOwnedDeck = (myDecksState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == session.recapDeckId }
            if (localOwnedDeck != null) {
                selectDeck(localOwnedDeck.id)
                _events.emit(MainEvent.OpenDeckViewer(localOwnedDeck.id))
                return@launch
            }
            if (session.recapDeckId.isNotBlank() &&
                (session.instructorUid == currentUserId || userRole.value.canModerateDecks)
            ) {
                val fetched = repository.fetchPresentationById(session.recapDeckId).getOrNull()
                if (fetched != null) {
                    selectDeck(fetched.id)
                    _events.emit(MainEvent.OpenDeckViewer(fetched.id))
                    return@launch
                }
            }
            if (session.recapJoinCode.isNotBlank()) {
                _isSharingOrJoining.value = true
                repository.fetchClassroomShareByCode(session.recapJoinCode).fold(
                    onSuccess = { share ->
                        openJoinedSharePreview(share)
                        _events.emit(MainEvent.OpenDeckViewer("share_${share.joinCode}"))
                    },
                    onFailure = { err ->
                        _events.emit(
                            MainEvent.ShowMessage(
                                err.localizedMessage ?: "Class Recap PPT could not be loaded."
                            )
                        )
                    }
                )
                _isSharingOrJoining.value = false
            } else {
                _events.emit(MainEvent.ShowMessage("Class Recap PPT is not shared yet."))
            }
        }
    }

    fun deleteLiveStudyClass(sessionId: String) {
        if (_activeInAppStudyRoomId.value == sessionId) {
            _activeInAppStudyRoomId.value = null
        }
        viewModelScope.launch {
            repository.deleteStudySession(sessionId).fold(
                onSuccess = {
                    if (_selectedStudySessionId.value == sessionId) {
                        _selectedStudySessionId.value = null
                    }
                    _events.emit(MainEvent.ShowMessage("Study class removed."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to delete class."))
                }
            )
        }
    }

    fun postStudyDoubt(session: StudySession, question: String) {
        viewModelScope.launch {
            if (enforceConductGuard(question)) return@launch
            repository.postStudyDoubt(session, question).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Doubt posted to live class Q&A!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to post doubt."))
                }
            )
        }
    }

    fun answerStudyDoubt(sessionId: String, doubtId: String, replyText: String) {
        viewModelScope.launch {
            repository.answerStudyDoubt(sessionId, doubtId, replyText, resolved = true).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Reply posted & doubt marked resolved!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to reply to doubt."))
                }
            )
        }
    }

    // --- FEEDBACK & SUPPORT DESK ACTIONS ---

    fun submitSupportTicket(
        category: SupportCategory,
        priority: SupportPriority,
        rating: Int,
        subject: String,
        message: String,
        includeDeviceContext: Boolean = true
    ) {
        if (_isSubmittingSupportTicket.value) return
        viewModelScope.launch {
            if (enforceConductGuard(subject, message)) return@launch
            _isSubmittingSupportTicket.value = true
            val deviceInfo = if (includeDeviceContext) {
                "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • ${Build.MODEL}"
            } else {
                ""
            }
            repository.submitSupportTicket(
                category = category,
                priority = priority,
                rating = rating,
                subject = subject,
                message = message,
                deviceSummary = deviceInfo
            ).fold(
                onSuccess = { ticketId ->
                    trackUserActivity(
                        category = ActivityCategory.SUPPORT,
                        severity = if (priority == SupportPriority.HIGH) ActivitySeverity.WATCH else ActivitySeverity.INFO,
                        actionTitle = "Support Ticket Submitted (${priority.label})",
                        detail = subject,
                        targetId = ticketId
                    )
                    _events.emit(MainEvent.ShowMessage("Thank you! Feedback & support ticket submitted."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to submit feedback."))
                }
            )
            _isSubmittingSupportTicket.value = false
        }
    }

    fun replyToSupportTicket(
        ticketId: String,
        status: SupportTicketStatus,
        replyText: String
    ) {
        if (_isSubmittingSupportTicket.value) return
        viewModelScope.launch {
            _isSubmittingSupportTicket.value = true
            repository.replyToSupportTicket(ticketId, status, replyText).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Support response saved (${status.label})!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to post support reply."))
                }
            )
            _isSubmittingSupportTicket.value = false
        }
    }

    fun deleteSupportTicket(ticketId: String) {
        viewModelScope.launch {
            repository.deleteSupportTicket(ticketId).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Support ticket deleted."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to delete ticket."))
                }
            )
        }
    }

    fun moderateDeck(deckId: String, status: DeckStatus, adminNote: String) {
        viewModelScope.launch {
            repository.moderatePresentation(deckId, status, adminNote).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Deck marked as ${status.label}"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Moderation failed."))
                }
            )
        }
    }

    fun saveAdminSettings(settings: AdminSettings) {
        viewModelScope.launch {
            repository.saveAdminSettings(settings).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Admin institutional settings saved!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save admin settings."))
                }
            )
        }
    }

    fun saveCuratedTemplate(template: CuratedTemplate) {
        viewModelScope.launch {
            repository.saveCuratedTemplate(template).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Topic template saved!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save template."))
                }
            )
        }
    }

    fun deleteCuratedTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteCuratedTemplate(templateId).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Template removed."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to remove template."))
                }
            )
        }
    }

    fun savePresenterProfile(profile: PresenterProfile) {
        viewModelScope.launch {
            repository.savePresenterProfile(profile).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Presenter profile saved!"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to save profile."))
                }
            )
        }
    }

    fun adminUpdateStudentProfile(profile: PresenterProfile) {
        viewModelScope.launch {
            repository.adminUpdateStudentProfile(profile).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Student record updated: ${profile.studentName.ifBlank { profile.userId }}"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update student profile."))
                }
            )
        }
    }

    fun adminDeleteStudentProfile(studentUid: String) {
        viewModelScope.launch {
            repository.adminDeleteStudentProfile(studentUid).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Student profile removed from directory."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to delete student profile."))
                }
            )
        }
    }

    fun deleteRegisteredDevice(targetUid: String) {
        viewModelScope.launch {
            repository.deleteRegisteredDevice(targetUid).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Device registration removed."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to remove device."))
                }
            )
        }
    }

    fun toggleClassroomShareActive(joinCode: String, active: Boolean) {
        viewModelScope.launch {
            repository.setClassroomShareActive(joinCode, active).fold(
                onSuccess = {
                    val stateLabel = if (active) "activated" else "paused"
                    _events.emit(MainEvent.ShowMessage("Classroom QR $joinCode $stateLabel."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update QR share state."))
                }
            )
        }
    }

    fun deleteClassroomShare(joinCode: String) {
        viewModelScope.launch {
            repository.deleteClassroomShare(joinCode).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Classroom QR share $joinCode deleted."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to delete QR share."))
                }
            )
        }
    }

    fun setStudySessionStatus(sessionId: String, status: StudySessionStatus) {
        viewModelScope.launch {
            repository.updateStudyLiveStageState(
                sessionId = sessionId,
                cameraLive = if (status == StudySessionStatus.ARCHIVED) false else null,
                micLive = if (status == StudySessionStatus.ARCHIVED) false else null,
                liveStatus = status
            ).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Class marked as ${status.label}."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update class status."))
                }
            )
        }
    }

    fun createAdminInvite(
        email: String,
        displayName: String,
        targetRole: UserRole = UserRole.SUB_ADMIN,
        customIdCardNumber: String = ""
    ) {
        viewModelScope.launch {
            repository.createAdminInvite(email, displayName, targetRole, customIdCardNumber).fold(
                onSuccess = {
                    val assignedId = com.example.model.AyzenixIdCardHelper.resolve(
                        role = targetRole,
                        explicit = customIdCardNumber,
                        seed = email.trim().lowercase()
                    )
                    _events.emit(
                        MainEvent.ShowMessage(
                            "${targetRole.shortBadge} invite sent for ${email.trim().lowercase()} • ID: $assignedId"
                        )
                    )
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to create team invite."))
                }
            )
        }
    }

    fun appointAdminDirectly(
        uid: String,
        email: String,
        displayName: String,
        targetRole: UserRole = UserRole.SUB_ADMIN,
        customIdCardNumber: String = ""
    ) {
        viewModelScope.launch {
            repository.appointAdminDirectly(uid, email, displayName, targetRole, customIdCardNumber).fold(
                onSuccess = {
                    val label = displayName.ifBlank { uid }
                    val assignedId = com.example.model.AyzenixIdCardHelper.resolve(
                        role = targetRole,
                        explicit = customIdCardNumber,
                        seed = uid.trim()
                    )
                    _events.emit(MainEvent.ShowMessage("$label appointed as ${targetRole.shortBadge} • ID: $assignedId"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to appoint member."))
                }
            )
        }
    }

    fun updateAdminIdCardNumber(adminUid: String, idCardNumber: String) {
        viewModelScope.launch {
            repository.updateAdminIdCardNumber(adminUid, idCardNumber).fold(
                onSuccess = { assigned ->
                    _events.emit(MainEvent.ShowMessage("ID Card Number updated: $assigned"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update ID Card Number."))
                }
            )
        }
    }

    fun updateInviteIdCardNumber(inviteId: String, idCardNumber: String) {
        viewModelScope.launch {
            repository.updateInviteIdCardNumber(inviteId, idCardNumber).fold(
                onSuccess = { assigned ->
                    _events.emit(MainEvent.ShowMessage("Invite ID Card Number updated: $assigned"))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to update invite ID Card Number."))
                }
            )
        }
    }

    fun revokeAdmin(adminUid: String) {
        viewModelScope.launch {
            repository.revokeAdmin(adminUid).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Admin access revoked."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to revoke admin."))
                }
            )
        }
    }

    fun deleteAdminInvite(inviteId: String) {
        viewModelScope.launch {
            repository.deleteAdminInvite(inviteId).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Admin invite cancelled."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to cancel invite."))
                }
            )
        }
    }

    fun sendPanelNotification(title: String, message: String) {
        viewModelScope.launch {
            if (enforceConductGuard(title, message)) return@launch
            if (!AyzenixNotificationManager.hasNotificationPermission(appContext)) {
                _events.emit(MainEvent.ShowMessage("Please allow notification permission to send alerts to the panel."))
                return@launch
            }
            AyzenixNotificationManager.notifyCustomAlert(appContext, title, message)
            _events.emit(MainEvent.ShowMessage("Notification sent to Android Notification Panel!"))
        }
    }

    fun deleteHistoryEntry(id: Long, thumbnailFileName: String = "") {
        viewModelScope.launch {
            runCatching { historyRepository.deleteEntry(id, thumbnailFileName) }
                .onSuccess { _events.emit(MainEvent.ShowMessage("Removed from local history.")) }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to remove history item."))
                }
        }
    }

    fun clearProjectHistory() {
        viewModelScope.launch {
            runCatching { historyRepository.clearHistory(currentUserId) }
                .onSuccess { _events.emit(MainEvent.ShowMessage("Local project history cleared.")) }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Failed to clear history."))
                }
        }
    }

    fun generateDeckDirectFromPrompt(
        topic: String,
        slideCount: Int = 6,
        themeHint: String = ""
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        val profile = presenterProfile.value
        val settings = adminSettings.value
        val name = profile?.studentName?.ifBlank { currentUserDisplayName }?.ifBlank { "Student Presenter" }
            ?: currentUserDisplayName.ifBlank { "Student Presenter" }
        val roll = profile?.rollNumber?.ifBlank { "AYZ-01" } ?: "AYZ-01"
        val course = profile?.course?.ifBlank { settings.defaultDepartment } ?: settings.defaultDepartment
        val inst = profile?.institution?.ifBlank { settings.institutionName } ?: settings.institutionName
        val hintUpper = themeHint.trim().uppercase()
        val chosenTheme = when {
            "CYBER" in hintUpper -> SlideThemeId.AYZENIX_CYBER
            "GOLD" in hintUpper -> SlideThemeId.OBSIDIAN_GOLD
            "EMERALD" in hintUpper -> SlideThemeId.EMERALD_EDITORIAL
            "ROYAL" in hintUpper -> SlideThemeId.ROYAL_INDIGO
            "HYPERNOVA" in hintUpper || "PLASMA" in hintUpper -> SlideThemeId.HYPERNOVA_PLASMA
            else -> SlideThemeId.fromRaw(profile?.preferredThemeId?.ifBlank { settings.defaultThemeId } ?: settings.defaultThemeId)
        }
        val photoStyle = PhotoStyle.fromRaw(settings.photoRealismStyle)
        generatePresentation(
            topic = cleanTopic,
            studentName = name,
            rollNumber = roll,
            course = course,
            institution = inst,
            slideCount = slideCount.coerceIn(4, 10),
            theme = chosenTheme,
            photoStyle = photoStyle
        )
    }

    fun downloadDeckExamNotesPdf(
        deck: PresentationDeck,
        examNotes: com.example.model.DeckExamNotesResult
    ) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "Notes PDF",
                deckTopic = deck.topic,
                currentStep = 1,
                totalSteps = 2,
                progressFraction = 0.55f,
                statusMessage = "Generating Exam Revision Notes PDF..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val result = PdfExporter.downloadExamNotesPdf(
                    context = appContext,
                    deck = deck,
                    examNotes = examNotes,
                    watermarkFooter = watermark
                )
                if (result.savedToDownloads) {
                    AyzenixNotificationManager.notifyExportCompleted(appContext, result.fileName, "Exam Notes PDF")
                    _events.emit(MainEvent.ShowMessage("Saved ${result.fileName} to Downloads/AYZENIX"))
                } else {
                    _events.emit(
                        MainEvent.RequestSafSave(
                            sourceFile = result.localFile,
                            suggestedFileName = result.fileName,
                            mimeType = PptxExporter.MIME_PDF
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exam Notes PDF download failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to export Exam Notes PDF."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun shareDeckExamNotesPdf(
        deck: PresentationDeck,
        examNotes: com.example.model.DeckExamNotesResult
    ) {
        if (_exportProgress.value.isExporting) return
        viewModelScope.launch {
            _exportProgress.value = ExportProgressState(
                isExporting = true,
                formatLabel = "Notes PDF",
                deckTopic = deck.topic,
                currentStep = 1,
                totalSteps = 2,
                progressFraction = 0.6f,
                statusMessage = "Preparing Exam Notes PDF to share..."
            )
            try {
                val watermark = adminSettings.value.footerWatermark.ifBlank { "AYZENIX • Hack The Limits" }
                val (file, uri) = PdfExporter.exportExamNotesPdf(
                    context = appContext,
                    deck = deck,
                    examNotes = examNotes,
                    watermarkFooter = watermark
                )
                _events.emit(MainEvent.SharePdf(uri, file.name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exam Notes PDF share failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Failed to share Exam Notes PDF."))
            } finally {
                _exportProgress.value = ExportProgressState()
            }
        }
    }

    fun remixEntireDeckWithAi(
        deck: PresentationDeck,
        mode: com.example.model.SlideAiPolishMode
    ) {
        if (_isRestylingTheme.value || _refiningDeckSlide.value != null || deck.slides.isEmpty()) return
        viewModelScope.launch {
            _isRestylingTheme.value = true
            try {
                val theme = deck.resolvedTheme()
                val newSlides = deck.slides.toMutableList()
                for (idx in newSlides.indices) {
                    _refiningDeckSlide.value = deck.id to idx
                    val res = aiGenerator.transformSlideWithAi(
                        deckTopic = deck.topic,
                        slide = newSlides[idx],
                        totalSlides = newSlides.size,
                        theme = theme,
                        mode = mode
                    )
                    newSlides[idx] = res.slide
                }
                val remixed = deck.copy(slides = newSlides)
                repository.updatePresentation(remixed).fold(
                    onSuccess = {
                        runCatching { historyRepository.recordDeck(remixed) }
                        _events.emit(
                            MainEvent.ShowMessage("Full deck remixed (${mode.displayName}) across all ${newSlides.size} slides!")
                        )
                    },
                    onFailure = { err ->
                        runCatching { historyRepository.recordDeck(remixed) }
                        _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Remixed locally, cloud sync pending."))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Full deck remix failed", e)
                _events.emit(MainEvent.ShowMessage(QuotaErrorSanitizer.sanitizeAiError(e, "Could not remix deck right now.")))
            } finally {
                _refiningDeckSlide.value = null
                _isRestylingTheme.value = false
            }
        }
    }

    // --- AUTO BUG FIX ENGINE & AI ADMIN SENTINEL ACTIONS ---

    fun runAutoBugFix(includeAdminDirectorySync: Boolean = false) {
        if (_isRunningAutoFix.value) return
        viewModelScope.launch {
            _isRunningAutoFix.value = true
            try {
                val myDecks = (myDecksState.value as? UiState.Success)?.data.orEmpty()
                val adminDecks = (allDecksForAdminState.value as? UiState.Success)?.data.orEmpty()
                val baseReport = autoBugFixEngine.runFullAutoFix(
                    currentUserId = currentUserId,
                    currentUserName = presenterProfile.value?.studentName
                        ?.ifBlank { currentUserDisplayName }
                        ?: currentUserDisplayName,
                    currentProfile = presenterProfile.value,
                    userDecks = myDecks,
                    allDecksForAdmin = adminDecks,
                    existingStudentsForAdmin = allStudentsForAdmin.value,
                    includeAdminDirectorySync = includeAdminDirectorySync && userRole.value.isOwner,
                    hasNotifPermission = AyzenixNotificationManager.hasNotificationPermission(appContext),
                    isGuestPreview = isGuestPreview
                )
                val advice = if (baseReport.totalIssuesFound > 0) {
                    runCatching {
                        val summaryPayload = baseReport.findings.joinToString("\n") {
                            "${it.title} [${it.status.label}]: ${it.summary}"
                        }
                        aiToolsRepository.suggestAutoBugFixAdvice(summaryPayload)
                    }.getOrDefault("")
                } else ""
                val finalReport = baseReport.copy(aiAdvice = advice)
                _autoFixReport.value = finalReport
                trackUserActivity(
                    category = ActivityCategory.AUTO_FIX,
                    severity = if (finalReport.totalIssuesFound > finalReport.totalRepaired) ActivitySeverity.WATCH else ActivitySeverity.INFO,
                    actionTitle = "Auto Bug Fix Scan (${finalReport.totalRepaired} repaired)",
                    detail = finalReport.summaryText
                )
                _events.emit(MainEvent.ShowMessage(finalReport.summaryText))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto Bug Fix run failed", e)
                _events.emit(MainEvent.ShowMessage(e.localizedMessage ?: "Auto Bug Fix scan could not finish."))
            } finally {
                _isRunningAutoFix.value = false
            }
        }
    }

    fun scanUsersWithAiSentinel() {
        if (_isScanningAiSentinel.value || !userRole.value.canModerateDecks) return
        viewModelScope.launch {
            _isScanningAiSentinel.value = true
            try {
                val snapshot = SentinelHeuristicAnalyzer.buildAiContextSnapshot(
                    summaries = userWatchSummaries.value,
                    recentLogs = userActivityLogs.value
                )
                val result = aiToolsRepository.analyzeUsersWithAiSentinel(snapshot)
                _aiSentinelScanResult.value = result
                _events.emit(MainEvent.ShowMessage("AI Admin scan complete: ${result.anomalousCount} user(s) highlighted."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Sentinel scan failed", e)
                _events.emit(
                    MainEvent.ShowMessage(
                        QuotaErrorSanitizer.sanitizeAiError(e, "AI Admin scan could not complete.")
                    )
                )
            } finally {
                _isScanningAiSentinel.value = false
            }
        }
    }

    fun askAiAdmin(question: String) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank() || _isAskingAiAdmin.value || !userRole.value.canModerateDecks) return
        viewModelScope.launch {
            if (enforceConductGuard(cleanQ)) return@launch
            _isAskingAiAdmin.value = true
            try {
                val snapshot = SentinelHeuristicAnalyzer.buildAiContextSnapshot(
                    summaries = userWatchSummaries.value,
                    recentLogs = userActivityLogs.value
                )
                val reply = aiToolsRepository.askAiAdminAssistant(cleanQ, snapshot)
                _aiAdminChatReply.value = reply
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ask AI Admin failed", e)
                _aiAdminChatReply.value = QuotaErrorSanitizer.sanitizeAiError(
                    e,
                    "AI Admin Assistant is momentarily busy. Try again."
                )
            } finally {
                _isAskingAiAdmin.value = false
            }
        }
    }

    fun markActivityLogReviewed(logId: String, resolutionNote: String = "Reviewed by AI Admin") {
        viewModelScope.launch {
            repository.markActivityLogReviewed(logId = logId, resolutionNote = resolutionNote).fold(
                onSuccess = {
                    _events.emit(MainEvent.ShowMessage("Activity log marked reviewed."))
                },
                onFailure = { err ->
                    _events.emit(MainEvent.ShowMessage(err.localizedMessage ?: "Could not review log."))
                }
            )
        }
    }

    fun markAllUserLogsReviewed(targetUserId: String) {
        viewModelScope.launch {
            val pending = userActivityLogs.value.filter { it.userId == targetUserId && !it.reviewedByAdmin }
            if (pending.isEmpty()) {
                _events.emit(MainEvent.ShowMessage("No pending alerts for this user."))
                return@launch
            }
            var cleared = 0
            for (log in pending) {
                if (repository.markActivityLogReviewed(log.id, ActivitySeverity.INFO, "Cleared via AI Admin Watchdog").isSuccess) {
                    cleared++
                }
            }
            _events.emit(MainEvent.ShowMessage("Marked $cleared alert(s) reviewed."))
        }
    }

    fun autoProvisionMissingCreatorProfile(userSummary: UserWatchSummary) {
        if (!userRole.value.isOwner || userSummary.userId.isBlank()) return
        val adminDecks = (allDecksForAdminState.value as? UiState.Success)?.data.orEmpty()
        val sampleDeck = adminDecks.firstOrNull { it.userId == userSummary.userId }
        val profile = PresenterProfile(
            userId = userSummary.userId,
            studentName = userSummary.displayName.ifBlank { "FlashMind Creator" }.take(80),
            rollNumber = userSummary.rollNumber.takeIf { it != "N/A" && it.isNotBlank() }
                ?: "FM-${userSummary.userId.take(6).uppercase()}",
            course = sampleDeck?.course.orEmpty(),
            institution = sampleDeck?.institution?.ifBlank { adminSettings.value.institutionName }
                ?: adminSettings.value.institutionName,
            preferredThemeId = sampleDeck?.resolvedTheme()?.name ?: adminSettings.value.defaultThemeId
        )
        adminUpdateStudentProfile(profile)
    }

    fun sendSentinelWarningNotice(targetName: String, message: String) {
        if (!userRole.value.isOwner) return
        val cleanMsg = message.trim().ifBlank {
            "Notice for $targetName: Please review your open drafts/alerts in FlashMind."
        }
        sendOwnerBroadcast(
            title = "AI Admin Sentinel Notice • $targetName",
            message = cleanMsg,
            audience = "ALL_STUDENTS",
            priority = "URGENT",
            joinCode = ""
        )
    }

    fun bindAurixSsoIdentity(aurixHandle: String, aurixWorkspace: String = "AURIX Core") {
        if (isGuestPreview) return
        val cleanHandle = SecurityUrlSanitizer.normalizeAurixHandle(
            raw = aurixHandle,
            defaultDomain = adminSettings.value.aurixSsoDomain.ifBlank { "aurix.id" }
        )
        if (cleanHandle.isBlank()) return
        val cleanWs = aurixWorkspace.trim().ifBlank { "AURIX Core" }.take(80)
        val encodedBackup = com.example.security.AurixAccountCodec.encodeList(
            com.example.security.AurixSsoPrefs.loadSavedAccounts(appContext)
        ).take(4000)
        viewModelScope.launch {
            repository.bindAurixSsoIdentity(
                aurixSsoId = cleanHandle,
                aurixWorkspace = cleanWs,
                fallbackName = currentUserDisplayName.ifBlank { "AURIX User" },
                aurixAccountsBackup = encodedBackup
            ).onSuccess {
                trackUserActivity(
                    category = ActivityCategory.SESSION,
                    severity = ActivitySeverity.INFO,
                    actionTitle = "AURIX SSO Login",
                    detail = "Authenticated via AURIX Unified SSO ($cleanHandle • $cleanWs)"
                )
                _events.emit(MainEvent.ShowMessage("AURIX SSO linked: $cleanHandle"))
            }
        }
    }

    fun syncAurixAccountsBackup(accountsBackup: String) {
        if (isGuestPreview) return
        val trimmed = accountsBackup.trim().take(4000)
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.syncAurixAccountsBackup(
                accountsBackup = trimmed,
                fallbackName = currentUserDisplayName.ifBlank { "FlashMind User" }
            )
        }
    }

    /**
     * Checks submitted text for abusive language / gali. If detected and the current account is
     * the Root Owner, automatically transfers full ownership to another team member/user for
     * 48 hours (2 days) as a discipline lesson ("Sabak Mode").
     */
    suspend fun enforceConductGuard(vararg texts: String): Boolean {
        val combined = texts.filter { it.isNotBlank() }.joinToString(" ")
        if (combined.isBlank()) return false
        val check = ConductDisciplineGuard.inspectText(combined)
        if (!check.isViolation) return false

        val isOwnerEmailAccount = repository.isOriginalOwnerAccount() ||
            currentUserEmail.trim().lowercase() == SlideCraftRepository.OWNER_EMAIL
        if (isOwnerEmailAccount) {
            val state = repository.triggerOwnershipTransferPenalty(
                reason = check.sanitizedReason,
                cachedAdmins = adminsList.value,
                cachedDevices = registeredDevices.value,
                currentSettings = adminSettings.value
            ).getOrNull() ?: repository.refreshLocalTransferState()

            trackUserActivity(
                category = ActivityCategory.ADMIN_ACTION,
                severity = ActivitySeverity.CRITICAL,
                actionTitle = "48h Ownership Transfer (Sabak Mode)",
                detail = "Abusive conduct detected. Full ownership transferred to ${state.actingOwnerEmail} for 48 hours."
            )
            _events.emit(MainEvent.OwnershipTransferredForConduct(state))
        } else {
            _events.emit(MainEvent.ShowMessage("Respectful Conduct Guard: Abusive language is blocked in FlashMind."))
        }
        return true
    }

    fun reportConductViolationFromTool(offendingText: String, sourceFeature: String) {
        viewModelScope.launch {
            val check = ConductDisciplineGuard.inspectText(offendingText)
            val reason = if (check.isViolation) {
                "${check.sanitizedReason} (Source: $sourceFeature)"
            } else {
                "Conduct policy violation in $sourceFeature — 48h full ownership transferred."
            }
            val isOwnerEmailAccount = repository.isOriginalOwnerAccount() ||
                currentUserEmail.trim().lowercase() == SlideCraftRepository.OWNER_EMAIL
            if (isOwnerEmailAccount) {
                val state = repository.triggerOwnershipTransferPenalty(
                    reason = reason,
                    cachedAdmins = adminsList.value,
                    cachedDevices = registeredDevices.value,
                    currentSettings = adminSettings.value
                ).getOrNull() ?: repository.refreshLocalTransferState()

                trackUserActivity(
                    category = ActivityCategory.ADMIN_ACTION,
                    severity = ActivitySeverity.CRITICAL,
                    actionTitle = "48h Ownership Transfer (Sabak Mode)",
                    detail = "Conduct violation in $sourceFeature. Ownership transferred to ${state.actingOwnerEmail}."
                )
                _events.emit(MainEvent.OwnershipTransferredForConduct(state))
            } else {
                _events.emit(MainEvent.ShowMessage("Respectful Conduct Guard: Abusive language is blocked in $sourceFeature."))
            }
        }
    }

    fun refreshConductTransferState() {
        repository.refreshLocalTransferState()
    }

    override fun onCleared() {
        super.onCleared()
        voiceTimerJob?.cancel()
        playbackTickerJob?.cancel()
        voiceOverManager.release()
    }

    companion object {
        fun provideFactory(
            currentUserId: String,
            currentUserEmail: String = "",
            currentUserDisplayName: String = "",
            isGuestPreview: Boolean = false,
            guestAurixHandle: String = "",
            guestAurixWorkspace: String = "",
            vaultAdminAccess: Boolean = false
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirestoreProvider.getDbOrNull(app.applicationContext)
                val localDb = AppDatabase.getInstance(app.applicationContext)
                val effectiveGuestMode = isGuestPreview || db == null
                MainViewModel(
                    repository = SlideCraftRepository(
                        rawDb = db,
                        appContext = app.applicationContext
                    ),
                    historyRepository = PresentationHistoryRepository(
                        historyDao = localDb.presentationHistoryDao(),
                        appContext = app.applicationContext
                    ),
                    aiGenerator = AiPresentationGenerator(app.applicationContext),
                    voiceOverManager = SlideVoiceOverManager(app.applicationContext),
                    appContext = app.applicationContext,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserDisplayName = currentUserDisplayName,
                    isGuestPreview = effectiveGuestMode,
                    guestAurixHandle = guestAurixHandle,
                    guestAurixWorkspace = guestAurixWorkspace,
                    vaultAdminAccess = vaultAdminAccess
                )
            }
        }
    }
}
