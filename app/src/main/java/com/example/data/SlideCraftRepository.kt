package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AdminInvite
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.AyzenixIdCardHelper
import com.example.model.BroadcastAnnouncement
import com.example.model.ClassroomShare
import com.example.model.CuratedTemplate
import com.example.model.DeckStatus
import com.example.model.DownloadStats
import com.example.model.FcmDeviceRecord
import com.example.model.LiveStageMode
import com.example.model.PresentationDeck
import com.example.model.WebsiteDownloadEvent
import com.example.model.PresentationDraft
import com.example.model.PresenterProfile
import com.example.model.ResumeSessionMetadata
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
import com.example.model.UserActivityLog
import com.example.model.UserRole
import com.example.security.ConductDisciplineGuard
import com.example.security.ConductDisciplineStore
import com.example.security.OwnershipTransferState
import com.example.security.SecurityUrlSanitizer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SlideCraftRepository(
    private val rawDb: FirebaseFirestore?,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
    private val appContext: Context? = null
) {
    val hasFirestoreBackend: Boolean get() = rawDb != null

    private val db: FirebaseFirestore
        get() = rawDb ?: throw IllegalStateException("Cloud sync unavailable: app/google-services.json is missing in this build.")

    constructor(context: Context) : this(
        rawDb = FirestoreProvider.getDbOrNull(context),
        appContext = context.applicationContext
    )

    companion object {
        const val OWNER_EMAIL = "cyberpunk418893@gmail.com"
        const val BOOTSTRAPPED_ADMIN_EMAIL = OWNER_EMAIL
        private const val PRESENTATIONS = "presentations"
        private const val PRESENTATION_DRAFTS = "presentation_drafts"
        private const val PRESENTATION_SESSIONS = "presentation_sessions"
        private const val USERS = "users"
        private const val ADMIN_SETTINGS = "admin_settings"
        private const val CURATED_TEMPLATES = "curated_templates"
        private const val ADMINS = "admins"
        private const val ADMIN_INVITES = "admin_invites"
        private const val CLASSROOM_SHARES = "classroom_shares"
        private const val BROADCASTS = "broadcasts"
        private const val FCM_DEVICES = "fcm_devices"
        private const val STUDY_SESSIONS = "study_sessions"
        private const val DOUBTS = "doubts"
        private const val PARTICIPANTS = "participants"
        private const val SUPPORT_TICKETS = "support_tickets"
        private const val USER_ACTIVITY_LOGS = "user_activity_logs"
        private const val PUBLIC_STATS = "public_stats"
        private const val APP_DOWNLOADS_DOC = "app_downloads"
        private const val DOWNLOAD_EVENTS = "download_events"
        private const val GLOBAL_SETTINGS_DOC = "global"
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private val _ownershipTransferState = MutableStateFlow(
        appContext?.let { ConductDisciplineStore.getActiveTransferState(it) } ?: OwnershipTransferState()
    )
    val ownershipTransferState: StateFlow<OwnershipTransferState> = _ownershipTransferState.asStateFlow()

    fun refreshLocalTransferState(nowMs: Long = System.currentTimeMillis()): OwnershipTransferState {
        val local = appContext?.let { ConductDisciplineStore.getActiveTransferState(it, nowMs) }
            ?: _ownershipTransferState.value.let { current ->
                if (current.isActive && current.suspendedUntilMs > nowMs) current else OwnershipTransferState(strikeCount = current.strikeCount)
            }
        _ownershipTransferState.value = local
        return local
    }

    fun isOriginalOwnerAccount(): Boolean {
        val user = auth?.currentUser ?: return false
        return user.isEmailVerified && user.email?.trim()?.lowercase() == OWNER_EMAIL
    }

    fun isCurrentUserActingOwner(state: OwnershipTransferState = refreshLocalTransferState()): Boolean {
        if (!state.isActive || state.suspendedUntilMs <= System.currentTimeMillis()) return false
        val user = auth?.currentUser ?: return false
        if (!user.isEmailVerified) return false
        val email = user.email?.trim()?.lowercase().orEmpty()
        val matchesUid = state.actingOwnerUid.isNotBlank() && user.uid == state.actingOwnerUid
        val matchesEmail = state.actingOwnerEmail.isNotBlank() && email == state.actingOwnerEmail.trim().lowercase()
        return matchesUid || matchesEmail
    }

    fun isCurrentUserOwner(): Boolean {
        val transfer = refreshLocalTransferState()
        if (transfer.isActive && transfer.suspendedUntilMs > System.currentTimeMillis()) {
            return isCurrentUserActingOwner(transfer)
        }
        return isOriginalOwnerAccount()
    }

    fun isCurrentUserBootstrappedAdmin(): Boolean = isCurrentUserOwner()

    private suspend fun claimAdminInviteIfEligible(userId: String) {
        val user = auth?.currentUser ?: return
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (!user.isEmailVerified || email.isBlank() || user.uid != userId) return
        try {
            val adminRef = db.collection(ADMINS).document(userId)
            if (adminRef.get().await().exists()) return

            val invites = db.collection(ADMIN_INVITES)
                .whereEqualTo("email", email)
                .get()
                .await()
            val inviteDoc = invites.documents.firstOrNull() ?: return
            val grantedBy = inviteDoc.getString("grantedBy").orEmpty().ifBlank { return }
            val inviteRole = inviteDoc.getString("role").orEmpty().ifBlank { "HALF_ADMIN" }
            val inviteIdCard = inviteDoc.getString("idCardNumber").orEmpty().trim().take(32)
            val displayName = inviteDoc.getString("displayName").orEmpty()
                .ifBlank { user.displayName.orEmpty() }
                .take(80)

            val payload = mutableMapOf<String, Any>(
                "email" to email,
                "displayName" to displayName,
                "role" to inviteRole,
                "inviteId" to inviteDoc.id,
                "grantedBy" to grantedBy,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (inviteIdCard.isNotBlank()) {
                payload["idCardNumber"] = inviteIdCard
            }
            adminRef.set(payload).await()

            runCatching { inviteDoc.reference.delete().await() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort invite claim; fallback gracefully to snapshot check
        }
    }

    private suspend fun resolveCurrentUserRole(): UserRole {
        if (isCurrentUserOwner()) return UserRole.OWNER
        val transfer = refreshLocalTransferState()
        if (transfer.isActive && isOriginalOwnerAccount()) {
            return UserRole.STUDENT
        }
        val user = auth?.currentUser ?: return UserRole.STUDENT
        if (!user.isEmailVerified) return UserRole.STUDENT
        return try {
            val snap = db.collection(ADMINS).document(user.uid).get().await()
            if (snap.exists()) {
                UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
            } else {
                UserRole.STUDENT
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            UserRole.STUDENT
        }
    }

    fun observeUserRole(userId: String): Flow<UserRole> {
        val user = auth?.currentUser
        if (user == null || !user.isEmailVerified || userId.isBlank() || user.uid != userId) {
            return flowOf(UserRole.STUDENT)
        }
        val baseRoleFlow: Flow<UserRole> = flow {
            if (isOriginalOwnerAccount()) {
                emit(UserRole.OWNER)
                return@flow
            }
            claimAdminInviteIfEligible(userId)
            val path = "$ADMINS/$userId"
            emitAll(
                db.collection(ADMINS).document(userId)
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) {
                            UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
                        } else {
                            UserRole.STUDENT
                        }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            emit(UserRole.STUDENT)
                        } else {
                            handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                            emit(UserRole.STUDENT)
                        }
                    }
            )
        }
        return combine(baseRoleFlow, _ownershipTransferState) { baseRole, transfer ->
            val now = System.currentTimeMillis()
            val lockActive = transfer.isActive && transfer.suspendedUntilMs > now
            when {
                lockActive && isCurrentUserActingOwner(transfer) -> UserRole.OWNER
                lockActive && isOriginalOwnerAccount() -> UserRole.STUDENT
                else -> baseRole
            }
        }
    }

    fun observeCurrentAdminRecord(userId: String): Flow<AdminUserRecord?> {
        val user = auth?.currentUser
        if (user == null || !user.isEmailVerified || userId.isBlank() || user.uid != userId) {
            return flowOf(null)
        }
        val baseRecordFlow: Flow<AdminUserRecord?> = flow {
            if (isOriginalOwnerAccount()) {
                emit(
                    AdminUserRecord(
                        uid = userId,
                        email = OWNER_EMAIL,
                        displayName = user.displayName?.ifBlank { "Ayush" } ?: "Ayush",
                        role = UserRole.OWNER.firestoreRole,
                        idCardNumber = AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER,
                        grantedBy = userId
                    )
                )
                return@flow
            }
            claimAdminInviteIfEligible(userId)
            val path = "$ADMINS/$userId"
            emitAll(
                db.collection(ADMINS).document(userId)
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) {
                            snap.toObject(
                                AdminUserRecord::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } else null
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                        }
                        emit(null)
                    }
            )
        }
        return combine(baseRecordFlow, _ownershipTransferState) { baseRecord, transfer ->
            val now = System.currentTimeMillis()
            val lockActive = transfer.isActive && transfer.suspendedUntilMs > now
            when {
                lockActive && isOriginalOwnerAccount() -> null
                lockActive && isCurrentUserActingOwner(transfer) -> AdminUserRecord(
                    uid = userId,
                    email = user.email.orEmpty(),
                    displayName = user.displayName?.ifBlank { "Acting Owner" } ?: "Acting Owner",
                    role = UserRole.OWNER.firestoreRole,
                    idCardNumber = AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER,
                    grantedBy = "SABAK-48H-TRANSFER"
                )
                else -> baseRecord
            }
        }
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> =
        observeUserRole(userId).map { it.hasAdminAccess }

    fun observeAdmins(): Flow<List<AdminUserRecord>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || !resolveCurrentUserRole().canManageTeam) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(ADMINS)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminUserRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, ADMINS)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAdminInvites(): Flow<List<AdminInvite>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || !resolveCurrentUserRole().canManageTeam) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(ADMIN_INVITES)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, ADMIN_INVITES)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeMyPresentations(userId: String): Flow<List<PresentationDeck>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = PRESENTATIONS
        emitAll(
            db.collection(PRESENTATIONS)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PresentationDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observePresentation(deckId: String): Flow<PresentationDeck?> = flow {
        if (deckId.isBlank() || deckId.startsWith("share_")) {
            emit(null)
            return@flow
        }
        val path = "$PRESENTATIONS/$deckId"
        emitAll(
            db.collection(PRESENTATIONS).document(deckId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PresentationDeck::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    fun observeAllPresentationsForAdmin(): Flow<List<PresentationDeck>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = PRESENTATIONS
        emitAll(
            db.collection(PRESENTATIONS)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PresentationDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observePresenterProfile(userId: String): Flow<PresenterProfile?> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(null)
            return@flow
        }
        val path = "$USERS/$uid"
        emitAll(
            db.collection(USERS).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PresenterProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeAdminSettings(): Flow<AdminSettings> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(AdminSettings())
            return@flow
        }
        val path = "$ADMIN_SETTINGS/$GLOBAL_SETTINGS_DOC"
        emitAll(
            db.collection(ADMIN_SETTINGS).document(GLOBAL_SETTINGS_DOC)
                .snapshots()
                .map { snap ->
                    val loaded = if (snap.exists()) {
                        snap.toObject(
                            AdminSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AdminSettings()
                    } else {
                        AdminSettings()
                    }
                    val now = System.currentTimeMillis()
                    appContext?.let { ctx ->
                        ConductDisciplineStore.syncFromRemoteSettings(
                            context = ctx,
                            transferredAtMs = loaded.ownershipTransferredAtMs,
                            suspendedUntilMs = loaded.ownershipSuspendedUntilMs,
                            actingOwnerUid = loaded.actingOwnerUid,
                            actingOwnerEmail = loaded.actingOwnerEmail,
                            actingOwnerName = loaded.actingOwnerName,
                            reason = loaded.ownershipTransferReason,
                            strikeCount = loaded.disciplineStrikeCount,
                            nowMs = now
                        )
                    }
                    val localLock = appContext?.let { ConductDisciplineStore.getActiveTransferState(it, now) }
                    if (localLock != null && localLock.isActive) {
                        _ownershipTransferState.value = localLock
                        loaded.copy(
                            ownershipTransferredAtMs = localLock.transferredAtMs,
                            ownershipSuspendedUntilMs = localLock.suspendedUntilMs,
                            actingOwnerUid = localLock.actingOwnerUid,
                            actingOwnerEmail = localLock.actingOwnerEmail,
                            actingOwnerName = localLock.actingOwnerName,
                            ownershipTransferReason = localLock.reason,
                            disciplineStrikeCount = maxOf(loaded.disciplineStrikeCount, localLock.strikeCount)
                        )
                    } else {
                        _ownershipTransferState.value = OwnershipTransferState(
                            isActive = false,
                            strikeCount = maxOf(loaded.disciplineStrikeCount, _ownershipTransferState.value.strikeCount)
                        )
                        loaded
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(AdminSettings())
                }
        )
    }

    fun observeCuratedTemplates(): Flow<List<CuratedTemplate>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = CURATED_TEMPLATES
        emitAll(
            db.collection(CURATED_TEMPLATES)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CuratedTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun savePresentation(
        deck: PresentationDeck,
        targetStatus: DeckStatus = DeckStatus.GENERATED
    ): Result<String> {
        var docPath = PRESENTATIONS
        return try {
            val uid = requireUserId()
            val deckId = deck.id.ifBlank { "deck_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
            val docRef = db.collection(PRESENTATIONS).document(deckId)
            docPath = docRef.path

            val safeTopic = deck.topic.trim().take(200).ifBlank { "Untitled Presentation" }
            val safeName = deck.studentName.trim().take(80).ifBlank { "Presenter" }
            val safeRoll = deck.rollNumber.trim().take(40).ifBlank { "N/A" }
            val safeSlides = deck.slides.take(12)
            val safeStatus = if (targetStatus == DeckStatus.DRAFT) DeckStatus.DRAFT else DeckStatus.GENERATED
            require(safeSlides.isNotEmpty()) { "Presentation must contain at least one slide." }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "topic" to safeTopic,
                "studentName" to safeName,
                "rollNumber" to safeRoll,
                "course" to deck.course.trim().take(80),
                "institution" to deck.institution.trim().take(120),
                "themeId" to deck.resolvedTheme().name,
                "layoutTemplateId" to deck.resolvedLayoutTemplate().name,
                "photoStyle" to deck.resolvedPhotoStyle().name,
                "status" to safeStatus.name,
                "slideCount" to safeSlides.size.toLong(),
                "slides" to safeSlides.map { it.toMap() },
                "joinCode" to deck.joinCode.trim().take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(deckId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertDraftPresentation(
        deck: PresentationDeck,
        targetStatus: DeckStatus = DeckStatus.DRAFT
    ): Result<String> {
        var docPath = PRESENTATIONS
        return try {
            val uid = requireUserId()
            val deckId = deck.id.ifBlank { "deck_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
            val docRef = db.collection(PRESENTATIONS).document(deckId)
            docPath = docRef.path

            val safeTopic = deck.topic.trim().take(200).ifBlank { "Untitled Presentation" }
            val safeName = deck.studentName.trim().take(80).ifBlank { "Presenter" }
            val safeRoll = deck.rollNumber.trim().take(40).ifBlank { "N/A" }
            val safeSlides = deck.slides.take(12)
            val safeStatus = if (targetStatus == DeckStatus.DRAFT) DeckStatus.DRAFT else DeckStatus.GENERATED
            require(safeSlides.isNotEmpty()) { "Presentation draft must contain at least one slide." }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "topic" to safeTopic,
                    "studentName" to safeName,
                    "rollNumber" to safeRoll,
                    "course" to deck.course.trim().take(80),
                    "institution" to deck.institution.trim().take(120),
                    "themeId" to deck.resolvedTheme().name,
                    "layoutTemplateId" to deck.resolvedLayoutTemplate().name,
                    "photoStyle" to deck.resolvedPhotoStyle().name,
                    "status" to safeStatus.name,
                    "slideCount" to safeSlides.size.toLong(),
                    "slides" to safeSlides.map { it.toMap() },
                    "joinCode" to deck.joinCode.trim().take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "topic" to safeTopic,
                    "studentName" to safeName,
                    "rollNumber" to safeRoll,
                    "course" to deck.course.trim().take(80),
                    "institution" to deck.institution.trim().take(120),
                    "themeId" to deck.resolvedTheme().name,
                    "layoutTemplateId" to deck.resolvedLayoutTemplate().name,
                    "photoStyle" to deck.resolvedPhotoStyle().name,
                    "status" to safeStatus.name,
                    "slideCount" to safeSlides.size.toLong(),
                    "slides" to safeSlides.map { it.toMap() },
                    "joinCode" to deck.joinCode.trim().take(16),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(deckId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePresentationDraft(userId: String): Flow<PresentationDraft?> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(null)
            return@flow
        }
        val path = "$PRESENTATION_DRAFTS/$uid"
        emitAll(
            db.collection(PRESENTATION_DRAFTS).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PresentationDraft::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun upsertPresentationDraft(draft: PresentationDraft): Result<Unit> {
        var docPath = PRESENTATION_DRAFTS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(PRESENTATION_DRAFTS).document(uid)
            docPath = docRef.path

            val safeTopic = draft.topic.trim().take(200)
            val safeName = draft.studentName.trim().take(80)
            val safeRoll = draft.rollNumber.trim().take(40)
            val safeCourse = draft.course.trim().take(80)
            val safeInstitution = draft.institution.trim().take(120)
            val safeTheme = draft.resolvedTheme().name
            val safeLayout = draft.resolvedLayoutTemplate().name
            val safePhoto = draft.resolvedPhotoStyle().name
            val safeSlideCount = draft.slideCount.coerceIn(4L, 10L)
            val safeActiveDeckId = draft.activeDraftDeckId.trim().take(128)
            val safeStage = draft.generationStage.trim().take(160)
            val safeCompleted = draft.completedSlides.coerceIn(0L, 12L)
            val safeTotal = draft.totalSlides.coerceIn(0L, 12L)

            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "topic" to safeTopic,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to safeCourse,
                        "institution" to safeInstitution,
                        "themeId" to safeTheme,
                        "layoutTemplateId" to safeLayout,
                        "photoStyle" to safePhoto,
                        "slideCount" to safeSlideCount,
                        "activeDraftDeckId" to safeActiveDeckId,
                        "generationStage" to safeStage,
                        "completedSlides" to safeCompleted,
                        "totalSlides" to safeTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "topic" to safeTopic,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to safeCourse,
                        "institution" to safeInstitution,
                        "themeId" to safeTheme,
                        "layoutTemplateId" to safeLayout,
                        "photoStyle" to safePhoto,
                        "slideCount" to safeSlideCount,
                        "activeDraftDeckId" to safeActiveDeckId,
                        "generationStage" to safeStage,
                        "completedSlides" to safeCompleted,
                        "totalSlides" to safeTotal,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePresentationDraft(): Result<Unit> {
        var docPath = PRESENTATION_DRAFTS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(PRESENTATION_DRAFTS).document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeResumeSession(userId: String): Flow<ResumeSessionMetadata?> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(null)
            return@flow
        }
        val path = "$PRESENTATION_SESSIONS/$uid"
        emitAll(
            db.collection(PRESENTATION_SESSIONS).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ResumeSessionMetadata::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun fetchPresentationById(deckId: String): Result<PresentationDeck?> {
        val docPath = "$PRESENTATIONS/$deckId"
        return try {
            requireUserId()
            if (deckId.isBlank() || deckId.startsWith("share_")) {
                return Result.success(null)
            }
            val snap = db.collection(PRESENTATIONS).document(deckId).get().await()
            val deck = if (snap.exists()) {
                snap.toObject(
                    PresentationDeck::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(deck)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveResumeSessionMetadata(
        deck: PresentationDeck,
        slideIndex: Int,
        editingNote: String
    ): Result<Unit> {
        var docPath = PRESENTATION_SESSIONS
        return try {
            val uid = requireUserId()
            require(deck.id.isNotBlank() && !deck.id.startsWith("share_")) {
                "Only saved personal presentations can be bookmarked for resume."
            }
            val docRef = db.collection(PRESENTATION_SESSIONS).document(uid)
            docPath = docRef.path

            val safeDeckId = deck.id.trim().take(128)
            val safeTopic = deck.topic.trim().take(200).ifBlank { "Untitled Presentation" }
            val safeName = deck.studentName.trim().take(80).ifBlank { "Presenter" }
            val safeRoll = deck.rollNumber.trim().take(40).ifBlank { "N/A" }
            val safeCourse = deck.course.trim().take(80)
            val safeInstitution = deck.institution.trim().take(120)
            val safeTheme = deck.resolvedTheme().name
            val safePhoto = deck.resolvedPhotoStyle().name
            val safeSlideCount = deck.slides.size.toLong().coerceIn(1L, 12L)
            val maxSlideIdx = (safeSlideCount - 1L).coerceIn(0L, 11L)
            val safeLastSlideIdx = slideIndex.toLong().coerceIn(0L, maxSlideIdx)
            val safeNote = editingNote.trim().take(160)

            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "deckId" to safeDeckId,
                        "topic" to safeTopic,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to safeCourse,
                        "institution" to safeInstitution,
                        "themeId" to safeTheme,
                        "photoStyle" to safePhoto,
                        "slideCount" to safeSlideCount,
                        "lastSlideIndex" to safeLastSlideIdx,
                        "editingNote" to safeNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "deckId" to safeDeckId,
                        "topic" to safeTopic,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to safeCourse,
                        "institution" to safeInstitution,
                        "themeId" to safeTheme,
                        "photoStyle" to safePhoto,
                        "slideCount" to safeSlideCount,
                        "lastSlideIndex" to safeLastSlideIdx,
                        "editingNote" to safeNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearResumeSessionMetadata(): Result<Unit> {
        var docPath = PRESENTATION_SESSIONS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(PRESENTATION_SESSIONS).document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePresentation(deck: PresentationDeck): Result<Unit> {
        var docPath = "$PRESENTATIONS/${deck.id}"
        return try {
            requireUserId()
            require(deck.id.isNotBlank()) { "Presentation ID must not be blank." }
            val docRef = db.collection(PRESENTATIONS).document(deck.id)
            docPath = docRef.path

            val safeSlides = deck.slides.take(12)
            require(safeSlides.isNotEmpty()) { "Presentation must have at least 1 slide." }

            val updates = mapOf(
                "topic" to deck.topic.trim().take(200).ifBlank { "Untitled Presentation" },
                "studentName" to deck.studentName.trim().take(80).ifBlank { "Presenter" },
                "rollNumber" to deck.rollNumber.trim().take(40).ifBlank { "N/A" },
                "course" to deck.course.trim().take(80),
                "institution" to deck.institution.trim().take(120),
                "themeId" to deck.resolvedTheme().name,
                "layoutTemplateId" to deck.resolvedLayoutTemplate().name,
                "photoStyle" to deck.resolvedPhotoStyle().name,
                "slideCount" to safeSlides.size.toLong(),
                "slides" to safeSlides.map { it.toMap() },
                "joinCode" to deck.joinCode.trim().take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePresentation(deckId: String): Result<Unit> {
        val docPath = "$PRESENTATIONS/$deckId"
        return try {
            requireUserId()
            require(deckId.isNotBlank()) { "Deck ID cannot be blank" }
            db.collection(PRESENTATIONS).document(deckId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moderatePresentation(
        deckId: String,
        status: DeckStatus,
        adminNote: String
    ): Result<Unit> {
        val docPath = "$PRESENTATIONS/$deckId"
        return try {
            requireUserId()
            require(deckId.isNotBlank()) { "Deck ID cannot be blank" }
            db.collection(PRESENTATIONS).document(deckId).update(
                mapOf(
                    "status" to status.name,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePresenterProfile(profile: PresenterProfile): Result<Unit> {
        var docPath = USERS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(USERS).document(uid)
            docPath = docRef.path

            val snapshot = docRef.get().await()
            val role = resolveCurrentUserRole()
            val existingIdCard = snapshot.getString("idCardNumber").orEmpty()
            val resolvedIdCard = AyzenixIdCardHelper.resolve(
                role = role,
                explicit = profile.idCardNumber.ifBlank { existingIdCard },
                seed = uid
            ).take(32)
            val resolvedSsoProvider = when {
                profile.aurixSsoId.isNotBlank() || profile.ssoProvider.equals("AURIX_SSO", ignoreCase = true) -> "AURIX_SSO"
                snapshot.getString("ssoProvider").equals("AURIX_SSO", ignoreCase = true) -> "AURIX_SSO"
                else -> "GOOGLE"
            }
            val resolvedAurixId = profile.aurixSsoId.trim()
                .ifBlank { snapshot.getString("aurixSsoId").orEmpty() }
                .take(100)
            val resolvedAurixWs = profile.aurixWorkspace.trim()
                .ifBlank { snapshot.getString("aurixWorkspace").orEmpty() }
                .take(80)
            val resolvedBackup = profile.aurixAccountsBackup.trim()
                .ifBlank { snapshot.getString("aurixAccountsBackup").orEmpty() }
                .take(4000)
            val safeName = profile.studentName.trim().take(80).ifBlank { "Student" }
            val safeRoll = profile.rollNumber.trim().take(40).ifBlank { "001" }
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to profile.course.trim().take(80),
                        "institution" to profile.institution.trim().take(120),
                        "preferredThemeId" to profile.preferredThemeId,
                        "idCardNumber" to resolvedIdCard,
                        "ssoProvider" to resolvedSsoProvider,
                        "aurixSsoId" to resolvedAurixId,
                        "aurixWorkspace" to resolvedAurixWs,
                        "aurixAccountsBackup" to resolvedBackup,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to profile.course.trim().take(80),
                        "institution" to profile.institution.trim().take(120),
                        "preferredThemeId" to profile.preferredThemeId,
                        "idCardNumber" to resolvedIdCard,
                        "ssoProvider" to resolvedSsoProvider,
                        "aurixSsoId" to resolvedAurixId,
                        "aurixWorkspace" to resolvedAurixWs,
                        "aurixAccountsBackup" to resolvedBackup,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bindAurixSsoIdentity(
        aurixSsoId: String,
        aurixWorkspace: String = "AURIX Core",
        fallbackName: String = "FlashMind User",
        aurixAccountsBackup: String = ""
    ): Result<Unit> {
        var docPath = USERS
        return try {
            val uid = requireUserId()
            val cleanHandle = SecurityUrlSanitizer.normalizeAurixHandle(aurixSsoId).take(100)
            require(cleanHandle.isNotBlank()) { "AURIX SSO ID cannot be blank." }
            val cleanWs = aurixWorkspace.trim().ifBlank { "AURIX Core" }.take(80)
            val docRef = db.collection(USERS).document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val resolvedBackup = aurixAccountsBackup.trim()
                .ifBlank { snapshot.getString("aurixAccountsBackup").orEmpty() }
                .take(4000)
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "ssoProvider" to "AURIX_SSO",
                        "aurixSsoId" to cleanHandle,
                        "aurixWorkspace" to cleanWs,
                        "aurixAccountsBackup" to resolvedBackup,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val role = resolveCurrentUserRole()
                val resolvedIdCard = AyzenixIdCardHelper.resolve(role = role, explicit = "", seed = uid).take(32)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to fallbackName.trim().ifBlank { "AURIX User" }.take(80),
                        "rollNumber" to "AURIX-${uid.take(6).uppercase()}".take(40),
                        "course" to "",
                        "institution" to cleanWs,
                        "preferredThemeId" to com.example.model.SlideThemeId.AYZENIX_CYBER.name,
                        "idCardNumber" to resolvedIdCard,
                        "ssoProvider" to "AURIX_SSO",
                        "aurixSsoId" to cleanHandle,
                        "aurixWorkspace" to cleanWs,
                        "aurixAccountsBackup" to resolvedBackup,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncAurixAccountsBackup(
        accountsBackup: String,
        fallbackName: String = "FlashMind User"
    ): Result<Unit> {
        var docPath = USERS
        return try {
            val uid = requireUserId()
            val safeBackup = accountsBackup.trim().take(4000)
            val docRef = db.collection(USERS).document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "aurixAccountsBackup" to safeBackup,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val role = resolveCurrentUserRole()
                val resolvedIdCard = AyzenixIdCardHelper.resolve(role = role, explicit = "", seed = uid).take(32)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to fallbackName.trim().ifBlank { "FlashMind User" }.take(80),
                        "rollNumber" to "AURIX-${uid.take(6).uppercase()}".take(40),
                        "course" to "",
                        "institution" to "AURIX Core",
                        "preferredThemeId" to com.example.model.SlideThemeId.AYZENIX_CYBER.name,
                        "idCardNumber" to resolvedIdCard,
                        "ssoProvider" to "GOOGLE",
                        "aurixSsoId" to "",
                        "aurixWorkspace" to "AURIX Core",
                        "aurixAccountsBackup" to safeBackup,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchMyPresenterProfile(): Result<PresenterProfile?> {
        var docPath = USERS
        return try {
            val uid = requireUserId()
            val docRef = db.collection(USERS).document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val parsed = if (snapshot.exists()) {
                snapshot.toObject(
                    PresenterProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeAllStudentsForAdmin(): Flow<List<PresenterProfile>> = flow {
        val uid = auth?.currentUser?.uid
        val role = resolveCurrentUserRole()
        if (uid.isNullOrBlank() || !(role.isOwner || role == UserRole.ADMIN)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(USERS)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PresenterProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, USERS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun adminUpdateStudentProfile(profile: PresenterProfile): Result<Unit> {
        val targetUid = profile.userId.ifBlank { profile.id }.trim().take(128)
        val docPath = "$USERS/$targetUid"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can edit or create student profiles." }
            require(targetUid.isNotBlank()) { "Student UID cannot be blank." }
            val docRef = db.collection(USERS).document(targetUid)
            val snapshot = docRef.get().await()
            val existingIdCard = snapshot.getString("idCardNumber").orEmpty()
            val resolvedIdCard = AyzenixIdCardHelper.resolve(
                role = UserRole.STUDENT,
                explicit = profile.idCardNumber.ifBlank { existingIdCard },
                seed = targetUid
            ).take(32)
            val safeName = profile.studentName.trim().take(80).ifBlank { "Student" }
            val safeRoll = profile.rollNumber.trim().take(40).ifBlank { "001" }
            val safeTheme = com.example.model.SlideThemeId.fromRaw(profile.preferredThemeId).name
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to profile.course.trim().take(80),
                        "institution" to profile.institution.trim().take(120),
                        "preferredThemeId" to safeTheme,
                        "idCardNumber" to resolvedIdCard,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to targetUid,
                        "studentName" to safeName,
                        "rollNumber" to safeRoll,
                        "course" to profile.course.trim().take(80),
                        "institution" to profile.institution.trim().take(120),
                        "preferredThemeId" to safeTheme,
                        "idCardNumber" to resolvedIdCard,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteStudentProfile(studentUid: String): Result<Unit> {
        val cleanUid = studentUid.trim().take(128)
        val docPath = "$USERS/$cleanUid"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can delete student profiles." }
            require(cleanUid.isNotBlank()) { "Student UID cannot be blank." }
            db.collection(USERS).document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAdminSettings(settings: AdminSettings): Result<Unit> {
        val docPath = "$ADMIN_SETTINGS/$GLOBAL_SETTINGS_DOC"
        return try {
            val uid = requireUserId()
            require(isCurrentUserOwner()) { "Only the active Tier-0 Owner can update global settings." }
            val safeInsta = settings.supportInstagramUrl.trim().take(250).let {
                if (SecurityUrlSanitizer.hasDangerousScheme(it)) "" else it
            }
            val safeWa = settings.supportWhatsAppUrl.trim().take(250).let {
                if (SecurityUrlSanitizer.hasDangerousScheme(it)) "" else it
            }
            val safeFb = settings.supportFacebookUrl.trim().take(250).let {
                if (SecurityUrlSanitizer.hasDangerousScheme(it)) "" else it
            }
            val docRef = db.collection(ADMIN_SETTINGS).document(GLOBAL_SETTINGS_DOC)
            val snap = docRef.get().await()
            val existingRemote = if (snap.exists()) {
                snap.toObject(AdminSettings::class.java)
            } else null
            val currentTransfer = refreshLocalTransferState()
            val effectiveSuspendedUntil = maxOf(
                existingRemote?.ownershipSuspendedUntilMs ?: 0L,
                currentTransfer.suspendedUntilMs
            )
            val effectiveTransferredAt = if (effectiveSuspendedUntil > System.currentTimeMillis()) {
                existingRemote?.ownershipTransferredAtMs?.takeIf { it > 0L } ?: currentTransfer.transferredAtMs
            } else {
                existingRemote?.ownershipTransferredAtMs ?: 0L
            }
            val payload = mutableMapOf<String, Any>(
                "brandName" to settings.brandName.trim().take(60).ifBlank { "FlashMind" },
                "brandTagline" to settings.brandTagline.trim().take(140),
                "customApiKey" to settings.customApiKey.trim().take(120),
                "customSupportPhone" to settings.customSupportPhone.filter { it.isDigit() }.take(15).ifBlank { "917631452816" },
                "institutionName" to settings.institutionName.trim().take(120).ifBlank { "FlashMind Institute" },
                "defaultDepartment" to settings.defaultDepartment.trim().take(100),
                "defaultThemeId" to settings.resolvedTheme().name,
                "defaultSlideCount" to settings.defaultSlideCount.coerceIn(4L, 10L),
                "photoRealismStyle" to settings.resolvedPhotoStyle().name,
                "footerWatermark" to settings.footerWatermark.trim().take(120),
                "publicTemplatesEnabled" to settings.publicTemplatesEnabled,
                "supportInstagramUrl" to safeInsta,
                "supportWhatsAppUrl" to safeWa,
                "supportFacebookUrl" to safeFb,
                "latestVersionCode" to settings.latestVersionCode.coerceIn(0L, 999999L),
                "latestVersionName" to settings.latestVersionName.trim().take(32),
                "updateApkUrl" to settings.resolvedUpdateHttpsUrl(),
                "updateChangelog" to settings.updateChangelog.trim().take(600),
                "forceUpdate" to settings.forceUpdate,
                "aurixSsoEnabled" to settings.aurixSsoEnabled,
                "aurixSsoDomain" to settings.aurixSsoDomain.trim().lowercase().ifBlank { "aurix.id" }.take(80),
                "aurixSsoPortalUrl" to settings.resolvedAurixSsoHttpsUrl(),
                "ownershipSuspendedUntilMs" to effectiveSuspendedUntil,
                "ownershipTransferredAtMs" to effectiveTransferredAt,
                "actingOwnerUid" to (existingRemote?.actingOwnerUid?.ifBlank { currentTransfer.actingOwnerUid } ?: currentTransfer.actingOwnerUid),
                "actingOwnerEmail" to (existingRemote?.actingOwnerEmail?.ifBlank { currentTransfer.actingOwnerEmail } ?: currentTransfer.actingOwnerEmail),
                "actingOwnerName" to (existingRemote?.actingOwnerName?.ifBlank { currentTransfer.actingOwnerName } ?: currentTransfer.actingOwnerName),
                "ownershipTransferReason" to (existingRemote?.ownershipTransferReason?.ifBlank { currentTransfer.reason } ?: currentTransfer.reason),
                "disciplineStrikeCount" to maxOf(existingRemote?.disciplineStrikeCount ?: 0L, currentTransfer.strikeCount),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Triggers an automatic 48-hour (2-day) full ownership transfer away from the Original Owner
     * whenever abusive language / gali or misconduct is detected ("Sabak Mode").
     *
     * Picks any verified admin or registered user (excluding OWNER_EMAIL) at random,
     * falling back to a locked Community Guardian escrow identity if no other user is registered yet.
     */
    suspend fun triggerOwnershipTransferPenalty(
        reason: String,
        cachedAdmins: List<AdminUserRecord> = emptyList(),
        cachedDevices: List<FcmDeviceRecord> = emptyList(),
        currentSettings: AdminSettings = AdminSettings()
    ): Result<OwnershipTransferState> {
        val nowMs = System.currentTimeMillis()
        val existingLock = refreshLocalTransferState(nowMs)
        if (existingLock.isActive && existingLock.suspendedUntilMs > nowMs) {
            return Result.success(existingLock)
        }
        val untilMs = nowMs + ConductDisciplineGuard.PENALTY_DURATION_MS
        val strikes = maxOf(currentSettings.disciplineStrikeCount, existingLock.strikeCount) + 1L

        // Pick a recipient ("kisi ko bhi") from team admins or registered app users
        val eligibleAdmins = cachedAdmins.filter {
            it.email.trim().lowercase().let { em -> em.isNotBlank() && em != OWNER_EMAIL }
        }.ifEmpty {
            runCatching {
                db.collection(ADMINS).get().await()
                    .toObjects(AdminUserRecord::class.java)
                    .filter { it.email.trim().lowercase().let { em -> em.isNotBlank() && em != OWNER_EMAIL } }
            }.getOrDefault(emptyList())
        }

        val chosenAdmin = eligibleAdmins.randomOrNull()
        val chosenDevice = if (chosenAdmin == null) {
            cachedDevices.filter {
                it.email.trim().lowercase().let { em -> em.isNotBlank() && em != OWNER_EMAIL }
            }.ifEmpty {
                runCatching {
                    db.collection(FCM_DEVICES).get().await()
                        .toObjects(FcmDeviceRecord::class.java)
                        .filter { it.email.trim().lowercase().let { em -> em.isNotBlank() && em != OWNER_EMAIL } }
                }.getOrDefault(emptyList())
            }.randomOrNull()
        } else null

        val targetUid = chosenAdmin?.uid?.take(128)
            ?: chosenDevice?.userId?.take(128)
            ?: "sabak_guardian_escrow"
        val targetEmail = chosenAdmin?.email?.trim()?.lowercase()?.take(120)
            ?: chosenDevice?.email?.trim()?.lowercase()?.take(120)
            ?: "guardian-escrow@flashmind.lock"
        val targetName = chosenAdmin?.displayName?.ifBlank { targetEmail.substringBefore('@') }?.take(80)
            ?: chosenDevice?.displayName?.ifBlank { targetEmail.substringBefore('@') }?.take(80)
            ?: "Random Acting Custodian"

        val cleanReason = reason.trim().take(280).ifBlank {
            "Abusive language / Conduct violation — 48h full ownership transferred for discipline."
        }

        val transferState = OwnershipTransferState(
            isActive = true,
            transferredAtMs = nowMs,
            suspendedUntilMs = untilMs,
            actingOwnerUid = targetUid,
            actingOwnerEmail = targetEmail,
            actingOwnerName = targetName,
            reason = cleanReason,
            strikeCount = strikes
        )

        // Immediately persist locally so even offline or instant recomposition enforces the 48h lock
        appContext?.let { ConductDisciplineStore.saveTransferState(it, transferState) }
        _ownershipTransferState.value = transferState

        // Persist to Firestore if signed in as the un-suspended Original Owner right now
        val uid = auth?.currentUser?.uid
        if (!uid.isNullOrBlank() && isOriginalOwnerAccount()) {
            runCatching {
                val docRef = db.collection(ADMIN_SETTINGS).document(GLOBAL_SETTINGS_DOC)
                val snap = docRef.get().await()
                val baseSettings = if (snap.exists()) {
                    snap.toObject(AdminSettings::class.java) ?: currentSettings
                } else {
                    currentSettings
                }
                val payload = mapOf(
                    "brandName" to baseSettings.brandName.trim().take(60).ifBlank { "FlashMind" },
                    "brandTagline" to baseSettings.brandTagline.trim().take(140),
                    "customApiKey" to baseSettings.customApiKey.trim().take(120),
                    "customSupportPhone" to baseSettings.customSupportPhone.filter { it.isDigit() }.take(15).ifBlank { "917631452816" },
                    "institutionName" to baseSettings.institutionName.trim().take(120).ifBlank { "FlashMind Institute" },
                    "defaultDepartment" to baseSettings.defaultDepartment.trim().take(100),
                    "defaultThemeId" to baseSettings.resolvedTheme().name,
                    "defaultSlideCount" to baseSettings.defaultSlideCount.coerceIn(4L, 10L),
                    "photoRealismStyle" to baseSettings.resolvedPhotoStyle().name,
                    "footerWatermark" to baseSettings.footerWatermark.trim().take(120),
                    "publicTemplatesEnabled" to baseSettings.publicTemplatesEnabled,
                    "supportInstagramUrl" to baseSettings.supportInstagramUrl.trim().take(250),
                    "supportWhatsAppUrl" to baseSettings.supportWhatsAppUrl.trim().take(250),
                    "supportFacebookUrl" to baseSettings.supportFacebookUrl.trim().take(250),
                    "latestVersionCode" to baseSettings.latestVersionCode.coerceIn(0L, 999999L),
                    "latestVersionName" to baseSettings.latestVersionName.trim().take(32),
                    "updateApkUrl" to baseSettings.resolvedUpdateHttpsUrl(),
                    "updateChangelog" to baseSettings.updateChangelog.trim().take(600),
                    "forceUpdate" to baseSettings.forceUpdate,
                    "aurixSsoEnabled" to baseSettings.aurixSsoEnabled,
                    "aurixSsoDomain" to baseSettings.aurixSsoDomain.trim().lowercase().ifBlank { "aurix.id" }.take(80),
                    "aurixSsoPortalUrl" to baseSettings.resolvedAurixSsoHttpsUrl(),
                    "ownershipSuspendedUntilMs" to untilMs,
                    "ownershipTransferredAtMs" to nowMs,
                    "actingOwnerUid" to targetUid,
                    "actingOwnerEmail" to targetEmail,
                    "actingOwnerName" to targetName,
                    "ownershipTransferReason" to cleanReason,
                    "disciplineStrikeCount" to strikes,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (snap.exists()) {
                    docRef.update(payload).await()
                } else {
                    docRef.set(payload).await()
                }
            }
        }
        return Result.success(transferState)
    }

    suspend fun saveCuratedTemplate(template: CuratedTemplate): Result<String> {
        var docPath = CURATED_TEMPLATES
        return try {
            val uid = requireUserId()
            val templateId = template.id.ifBlank {
                "tmpl_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            }
            val docRef = db.collection(CURATED_TEMPLATES).document(templateId)
            docPath = docRef.path

            val safeTitle = template.title.trim().take(150).ifBlank { "Untitled Topic" }
            val safeCategory = template.category.trim().take(60).ifBlank { "General" }
            val safeDesc = template.description.trim().take(300)
            val safeCount = template.suggestedSlideCount.coerceIn(4L, 10L)
            val safeTheme = template.resolvedTheme().name

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "category" to safeCategory,
                        "description" to safeDesc,
                        "suggestedSlideCount" to safeCount,
                        "recommendedThemeId" to safeTheme,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "title" to safeTitle,
                        "category" to safeCategory,
                        "description" to safeDesc,
                        "suggestedSlideCount" to safeCount,
                        "recommendedThemeId" to safeTheme,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(templateId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCuratedTemplate(templateId: String): Result<Unit> {
        val docPath = "$CURATED_TEMPLATES/$templateId"
        return try {
            requireUserId()
            require(templateId.isNotBlank()) { "Template ID cannot be blank" }
            db.collection(CURATED_TEMPLATES).document(templateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createAdminInvite(
        email: String,
        displayName: String,
        targetRole: UserRole = UserRole.SUB_ADMIN,
        customIdCardNumber: String = ""
    ): Result<String> {
        var docPath = ADMIN_INVITES
        return try {
            val granterUid = requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam && targetRole in callerRole.assignableRoles()) {
                "Your role (${callerRole.shortBadge}) cannot invite ${targetRole.shortBadge}."
            }
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) {
                "Enter a valid email address."
            }
            require(cleanEmail != OWNER_EMAIL) { "Owner already has full control." }

            if (customIdCardNumber.isNotBlank()) {
                require(AyzenixIdCardHelper.isValidCustomFormat(customIdCardNumber)) {
                    "ID Card Number must be 4-24 letters/numbers/dashes (e.g. AYZ-ADM-0007)."
                }
            }
            val resolvedIdCard = AyzenixIdCardHelper.resolve(
                role = targetRole,
                explicit = customIdCardNumber,
                seed = cleanEmail
            ).take(32)

            val inviteId = "inv_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection(ADMIN_INVITES).document(inviteId)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "email" to cleanEmail,
                "role" to targetRole.firestoreRole,
                "idCardNumber" to resolvedIdCard,
                "grantedBy" to granterUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val safeName = displayName.trim().take(80)
            if (safeName.isNotBlank()) {
                payload["displayName"] = safeName
            }
            docRef.set(payload).await()
            Result.success(inviteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appointAdminDirectly(
        targetUid: String,
        email: String,
        displayName: String,
        targetRole: UserRole = UserRole.SUB_ADMIN,
        customIdCardNumber: String = ""
    ): Result<Unit> {
        var docPath = ADMINS
        return try {
            val granterUid = requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam && targetRole in callerRole.assignableRoles()) {
                "Your role (${callerRole.shortBadge}) cannot appoint ${targetRole.shortBadge}."
            }
            val cleanUid = targetUid.trim()
            require(cleanUid.isNotBlank() && cleanUid.length <= 128 && cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Invalid User UID format."
            }
            if (customIdCardNumber.isNotBlank()) {
                require(AyzenixIdCardHelper.isValidCustomFormat(customIdCardNumber)) {
                    "ID Card Number must be 4-24 letters/numbers/dashes (e.g. AYZ-ADM-0007)."
                }
            }
            val resolvedIdCard = AyzenixIdCardHelper.resolve(
                role = targetRole,
                explicit = customIdCardNumber,
                seed = cleanUid
            ).take(32)
            val safeEmail = email.trim().lowercase().ifBlank { "${cleanUid.take(16)}@ayzenix.member" }
                .take(120)
            val safeName = displayName.trim().take(80)

            val docRef = db.collection(ADMINS).document(cleanUid)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "email" to safeEmail,
                "role" to targetRole.firestoreRole,
                "idCardNumber" to resolvedIdCard,
                "grantedBy" to granterUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (safeName.isNotBlank()) {
                payload["displayName"] = safeName
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAdminIdCardNumber(
        adminUid: String,
        rawIdCardNumber: String
    ): Result<String> {
        val docPath = "$ADMINS/$adminUid"
        return try {
            requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam) { "You do not have permission to assign ID Card Numbers." }
            require(adminUid.isNotBlank()) { "Member UID cannot be blank." }
            require(AyzenixIdCardHelper.isValidCustomFormat(rawIdCardNumber)) {
                "ID Card Number must be 4-24 letters/numbers/dashes (e.g. AYZ-ADM-0007)."
            }
            val cleanIdCard = AyzenixIdCardHelper.normalize(rawIdCardNumber).take(32)
            if (!callerRole.isOwner) {
                val snap = db.collection(ADMINS).document(adminUid).get().await()
                val targetRole = UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
                require(callerRole.canRevoke(targetRole)) {
                    "Half-Control Admin cannot modify ${targetRole.shortBadge} ID Card Number."
                }
            }
            db.collection(ADMINS).document(adminUid).update(
                mapOf("idCardNumber" to cleanIdCard)
            ).await()
            Result.success(cleanIdCard)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInviteIdCardNumber(
        inviteId: String,
        rawIdCardNumber: String
    ): Result<String> {
        val docPath = "$ADMIN_INVITES/$inviteId"
        return try {
            requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam) { "You do not have permission to edit invite ID Card Numbers." }
            require(inviteId.isNotBlank()) { "Invite ID cannot be blank." }
            require(AyzenixIdCardHelper.isValidCustomFormat(rawIdCardNumber)) {
                "ID Card Number must be 4-24 letters/numbers/dashes (e.g. AYZ-ADM-0007)."
            }
            val cleanIdCard = AyzenixIdCardHelper.normalize(rawIdCardNumber).take(32)
            if (!callerRole.isOwner) {
                val snap = db.collection(ADMIN_INVITES).document(inviteId).get().await()
                val targetRole = UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
                require(callerRole.canRevoke(targetRole)) {
                    "Half-Control Admin cannot modify invite for ${targetRole.shortBadge}."
                }
            }
            db.collection(ADMIN_INVITES).document(inviteId).update(
                mapOf("idCardNumber" to cleanIdCard)
            ).await()
            Result.success(cleanIdCard)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun revokeAdmin(adminUid: String): Result<Unit> {
        val docPath = "$ADMINS/$adminUid"
        return try {
            requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam) { "You do not have permission to remove team roles." }
            require(adminUid.isNotBlank()) { "Member UID cannot be blank." }
            if (!callerRole.isOwner) {
                val snap = db.collection(ADMINS).document(adminUid).get().await()
                val targetRole = UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
                require(callerRole.canRevoke(targetRole)) {
                    "Half-Control Admin cannot revoke ${targetRole.shortBadge}."
                }
            }
            db.collection(ADMINS).document(adminUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminInvite(inviteId: String): Result<Unit> {
        val docPath = "$ADMIN_INVITES/$inviteId"
        return try {
            requireUserId()
            val callerRole = resolveCurrentUserRole()
            require(callerRole.canManageTeam) { "You do not have permission to cancel invites." }
            require(inviteId.isNotBlank()) { "Invite ID cannot be blank." }
            if (!callerRole.isOwner) {
                val snap = db.collection(ADMIN_INVITES).document(inviteId).get().await()
                val targetRole = UserRole.fromFirestoreRole(snap.getString("role"), defaultRole = UserRole.ADMIN)
                require(callerRole.canRevoke(targetRole)) {
                    "Half-Control Admin cannot cancel invite for ${targetRole.shortBadge}."
                }
            }
            db.collection(ADMIN_INVITES).document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CLASSROOM QR & JOIN CODE SHARING ---
    private fun generateJoinCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet.random())
            }
        }
    }

    suspend fun publishClassroomShare(deck: PresentationDeck): Result<ClassroomShare> {
        var docPath = CLASSROOM_SHARES
        return try {
            val uid = requireUserId()
            require(deck.id.isNotBlank() && deck.slides.isNotEmpty()) {
                "Save a valid deck with slides before sharing."
            }
            val code = deck.joinCode.trim().uppercase()
                .takeIf { it.matches(Regex("^[A-Z0-9]{6,12}$")) }
                ?: generateJoinCode()

            val shareRef = db.collection(CLASSROOM_SHARES).document(code)
            docPath = shareRef.path
            val safeSlides = deck.slides.take(12)
            val existing = shareRef.get().await()

            if (existing.exists()) {
                shareRef.update(
                    mapOf(
                        "topic" to deck.topic.trim().take(200).ifBlank { "Shared Presentation" },
                        "studentName" to deck.studentName.trim().take(80).ifBlank { "Presenter" },
                        "rollNumber" to deck.rollNumber.trim().take(40).ifBlank { "N/A" },
                        "course" to deck.course.trim().take(80),
                        "institution" to deck.institution.trim().take(120),
                        "themeId" to deck.resolvedTheme().name,
                        "photoStyle" to deck.resolvedPhotoStyle().name,
                        "status" to deck.resolvedStatus().name,
                        "slideCount" to safeSlides.size.toLong(),
                        "slides" to safeSlides.map { it.toMap() },
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ownerUid = deck.userId.ifBlank { uid }
                val payload = mapOf(
                    "joinCode" to code,
                    "deckId" to deck.id,
                    "ownerUid" to ownerUid,
                    "ownerName" to (auth?.currentUser?.displayName ?: deck.studentName).trim().take(100),
                    "topic" to deck.topic.trim().take(200).ifBlank { "Shared Presentation" },
                    "studentName" to deck.studentName.trim().take(80).ifBlank { "Presenter" },
                    "rollNumber" to deck.rollNumber.trim().take(40).ifBlank { "N/A" },
                    "course" to deck.course.trim().take(80),
                    "institution" to deck.institution.trim().take(120),
                    "themeId" to deck.resolvedTheme().name,
                    "photoStyle" to deck.resolvedPhotoStyle().name,
                    "status" to deck.resolvedStatus().name,
                    "slideCount" to safeSlides.size.toLong(),
                    "slides" to safeSlides.map { it.toMap() },
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                shareRef.set(payload).await()
            }

            if (deck.joinCode != code) {
                runCatching {
                    db.collection(PRESENTATIONS).document(deck.id).update(
                        mapOf(
                            "joinCode" to code,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val updatedSnap = shareRef.get().await()
            val share = updatedSnap.toObject(
                ClassroomShare::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: ClassroomShare(
                id = code,
                joinCode = code,
                deckId = deck.id,
                ownerUid = deck.userId.ifBlank { uid },
                topic = deck.topic,
                studentName = deck.studentName,
                rollNumber = deck.rollNumber,
                course = deck.course,
                institution = deck.institution,
                themeId = deck.resolvedTheme().name,
                photoStyle = deck.resolvedPhotoStyle().name,
                status = deck.resolvedStatus().name,
                slideCount = safeSlides.size.toLong(),
                slides = safeSlides,
                active = true
            )
            Result.success(share)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchClassroomShareByCode(rawCode: String): Result<ClassroomShare> {
        val code = rawCode.trim().uppercase()
            .substringAfter("ayzenix://join/", missingDelimiterValue = rawCode.trim().uppercase())
            .filter { it.isLetterOrDigit() }
            .take(12)
        val docPath = "$CLASSROOM_SHARES/$code"
        return try {
            requireUserId()
            require(code.length in 6..12) { "Enter a valid 6-character classroom join code." }
            val snap = db.collection(CLASSROOM_SHARES).document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No classroom deck found for code $code."))
            }
            val share = snap.toObject(
                ClassroomShare::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Classroom share payload could not be read."))
            if (!share.active) {
                return Result.failure(IllegalStateException("Classroom share $code has been closed by its presenter."))
            }
            Result.success(share)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun importSharedDeck(
        share: ClassroomShare,
        importerName: String,
        importerRoll: String
    ): Result<PresentationDeck> {
        return try {
            val uid = requireUserId()
            val newDeckId = "deck_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val imported = PresentationDeck(
                id = newDeckId,
                userId = uid,
                topic = share.topic,
                studentName = importerName.ifBlank { share.studentName },
                rollNumber = importerRoll.ifBlank { share.rollNumber },
                course = share.course,
                institution = share.institution,
                themeId = share.themeId,
                photoStyle = share.photoStyle,
                status = DeckStatus.GENERATED.name,
                slideCount = share.slides.size.toLong(),
                slides = share.slides,
                joinCode = ""
            )
            savePresentation(imported).getOrThrow()
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAllClassroomSharesForAdmin(): Flow<List<ClassroomShare>> = flow {
        val uid = auth?.currentUser?.uid
        val role = resolveCurrentUserRole()
        if (uid.isNullOrBlank() || !(role.isOwner || role == UserRole.ADMIN)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(CLASSROOM_SHARES)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ClassroomShare::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, CLASSROOM_SHARES)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun setClassroomShareActive(joinCode: String, active: Boolean): Result<Unit> {
        val cleanCode = joinCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
        val docPath = "$CLASSROOM_SHARES/$cleanCode"
        return try {
            requireUserId()
            val role = resolveCurrentUserRole()
            require(role.isOwner || role == UserRole.ADMIN) { "Admin clearance required to manage classroom shares." }
            require(cleanCode.length in 6..12) { "Invalid join code." }
            db.collection(CLASSROOM_SHARES).document(cleanCode).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClassroomShare(joinCode: String): Result<Unit> {
        val cleanCode = joinCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
        val docPath = "$CLASSROOM_SHARES/$cleanCode"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can delete classroom shares." }
            require(cleanCode.length in 6..12) { "Invalid join code." }
            db.collection(CLASSROOM_SHARES).document(cleanCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- OWNER PUSH BROADCASTS & FCM DEVICE REGISTRY ---
    fun observeBroadcasts(): Flow<List<BroadcastAnnouncement>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(BROADCASTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BroadcastAnnouncement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, BROADCASTS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendOwnerBroadcast(
        title: String,
        message: String,
        audience: String,
        priority: String,
        joinCode: String
    ): Result<String> {
        var docPath = BROADCASTS
        return try {
            val uid = requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can publish student broadcasts." }
            val cleanTitle = title.trim().take(120)
            val cleanMessage = message.trim().take(600)
            require(cleanTitle.isNotBlank() && cleanMessage.isNotBlank()) {
                "Broadcast title and message are required."
            }

            val id = "bcast_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection(BROADCASTS).document(id)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "message" to cleanMessage,
                "audience" to if (audience == "ADMINS_ONLY") "ADMINS_ONLY" else "ALL_STUDENTS",
                "priority" to if (priority == "URGENT") "URGENT" else "NORMAL",
                "senderUid" to uid,
                "senderName" to (auth?.currentUser?.displayName ?: "FlashMind Owner").trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val cleanCode = joinCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
            if (cleanCode.isNotBlank()) {
                payload["joinCode"] = cleanCode
            }
            docRef.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBroadcast(broadcastId: String): Result<Unit> {
        val docPath = "$BROADCASTS/$broadcastId"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can delete broadcasts." }
            db.collection(BROADCASTS).document(broadcastId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeDownloadStats(): Flow<DownloadStats> = flow {
        val path = "$PUBLIC_STATS/$APP_DOWNLOADS_DOC"
        emitAll(
            db.collection(PUBLIC_STATS).document(APP_DOWNLOADS_DOC)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(DownloadStats::class.java) ?: DownloadStats()
                    } else {
                        DownloadStats()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(DownloadStats())
                }
        )
    }

    fun observeDownloadEvents(): Flow<List<WebsiteDownloadEvent>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || !resolveCurrentUserRole().canManageTeam) {
            emit(emptyList())
            return@flow
        }
        val path = DOWNLOAD_EVENTS
        emitAll(
            db.collection(DOWNLOAD_EVENTS)
                .orderBy("downloadedAtMs", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WebsiteDownloadEvent::class.java)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun deleteDownloadEvent(eventId: String): Result<Unit> {
        val docPath = "$DOWNLOAD_EVENTS/$eventId"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the active Owner can delete download logs." }
            db.collection(DOWNLOAD_EVENTS).document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun registerFcmDeviceToken(
        fcmToken: String,
        email: String,
        displayName: String,
        topicSubscribed: Boolean
    ): Result<Unit> {
        var docPath = FCM_DEVICES
        return try {
            val uid = requireUserId()
            if (fcmToken.length < 10) return Result.success(Unit)
            val docRef = db.collection(FCM_DEVICES).document(uid)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "fcmToken" to fcmToken.take(512),
                "email" to email.trim().take(120),
                "displayName" to displayName.trim().take(80),
                "topicSubscribed" to topicSubscribed,
                "platform" to "android",
                "appVersion" to "1.0",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeRegisteredDevices(): Flow<List<FcmDeviceRecord>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || !isCurrentUserOwner()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FCM_DEVICES)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FcmDeviceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, FCM_DEVICES)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun deleteRegisteredDevice(targetUid: String): Result<Unit> {
        val cleanUid = targetUid.trim().take(128)
        val docPath = "$FCM_DEVICES/$cleanUid"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can remove registered devices." }
            require(cleanUid.isNotBlank()) { "Device UID cannot be blank." }
            db.collection(FCM_DEVICES).document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeRegisteredDeviceCount(): Flow<Int> =
        observeRegisteredDevices().map { it.size }

    // --- ONLINE STUDY HUB LIVE CLASSROOMS & DOUBTS ---

    fun observeStudySessions(): Flow<List<StudySession>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(STUDY_SESSIONS)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<StudySession> {
                            when (it.resolvedStatus()) {
                                StudySessionStatus.LIVE -> 0
                                StudySessionStatus.SCHEDULED -> 1
                                StudySessionStatus.ARCHIVED -> 2
                            }
                        }.thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, STUDY_SESSIONS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun createStudySession(
        title: String,
        track: StudyTrack,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String,
        liveStatus: StudySessionStatus = StudySessionStatus.LIVE
    ): Result<String> {
        var docPath = STUDY_SESSIONS
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotBlank()) { "Class title cannot be blank." }
            val safeMeetingLink = SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(meetingLink)
            require(meetingLink.isBlank() || safeMeetingLink.isNotBlank()) {
                "Meeting link must be a valid https:// URL."
            }
            val instructorName = (auth?.currentUser?.displayName ?: "Ayush Mentor")
                .trim()
                .take(80)
                .ifBlank { "Mentor" }
            val sessionId = "cls_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection(STUDY_SESSIONS).document(sessionId)
            docPath = docRef.path

            val payload = mapOf(
                "instructorUid" to uid,
                "instructorName" to instructorName,
                "title" to cleanTitle,
                "track" to track.name,
                "liveStatus" to liveStatus.name,
                "blackboardNotes" to blackboardNotes.trim().take(3000),
                "codeSnippet" to codeSnippet.trim().take(3000),
                "meetingLink" to safeMeetingLink,
                "pptTopicHint" to pptTopicHint.trim().take(200),
                "inAppRoomEnabled" to true,
                "cameraLive" to false,
                "micLive" to false,
                "liveStageMode" to LiveStageMode.STAGE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudySession(
        sessionId: String,
        title: String,
        track: StudyTrack,
        liveStatus: StudySessionStatus,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String
    ): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId"
        return try {
            requireUserId()
            require(sessionId.isNotBlank()) { "Session ID cannot be blank." }
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotBlank()) { "Class title cannot be blank." }
            val safeMeetingLink = SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(meetingLink)
            require(meetingLink.isBlank() || safeMeetingLink.isNotBlank()) {
                "Meeting link must be a valid https:// URL."
            }
            db.collection(STUDY_SESSIONS).document(sessionId).update(
                mapOf(
                    "title" to cleanTitle,
                    "track" to track.name,
                    "liveStatus" to liveStatus.name,
                    "blackboardNotes" to blackboardNotes.trim().take(3000),
                    "codeSnippet" to codeSnippet.trim().take(3000),
                    "meetingLink" to safeMeetingLink,
                    "pptTopicHint" to pptTopicHint.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudyLiveStageState(
        sessionId: String,
        cameraLive: Boolean? = null,
        micLive: Boolean? = null,
        liveStageMode: LiveStageMode? = null,
        liveTranscriptLine: String? = null,
        whiteboardJson: String? = null,
        liveSlidePayloadJson: String? = null,
        blackboardNotes: String? = null,
        codeSnippet: String? = null,
        liveStatus: StudySessionStatus? = null
    ): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId"
        return try {
            requireUserId()
            require(sessionId.isNotBlank()) { "Session ID cannot be blank." }
            val updates = mutableMapOf<String, Any>(
                "inAppRoomEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            cameraLive?.let { updates["cameraLive"] = it }
            micLive?.let { updates["micLive"] = it }
            liveStageMode?.let { updates["liveStageMode"] = it.name }
            liveTranscriptLine?.let { updates["liveTranscriptLine"] = it.trim().take(600) }
            whiteboardJson?.let { updates["whiteboardJson"] = it.take(25000) }
            liveSlidePayloadJson?.let { updates["liveSlidePayloadJson"] = it.take(10000) }
            blackboardNotes?.let { updates["blackboardNotes"] = it.trim().take(3000) }
            codeSnippet?.let { updates["codeSnippet"] = it.trim().take(3000) }
            liveStatus?.let { updates["liveStatus"] = it.name }
            db.collection(STUDY_SESSIONS).document(sessionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun attachRecapPptToStudySession(
        sessionId: String,
        deckId: String,
        joinCode: String,
        deckTitle: String,
        slideCount: Int
    ): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId"
        return try {
            requireUserId()
            require(sessionId.isNotBlank() && deckId.isNotBlank()) { "Invalid session or deck reference." }
            val cleanCode = joinCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
            require(cleanCode.length in 6..12) { "Invalid classroom share code for class PPT." }
            db.collection(STUDY_SESSIONS).document(sessionId).update(
                mapOf(
                    "recapDeckId" to deckId.trim().take(128),
                    "recapJoinCode" to cleanCode,
                    "recapDeckTitle" to deckTitle.trim().take(200),
                    "recapSlideCount" to slideCount.coerceIn(1, 12).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudyParticipants(sessionId: String): Flow<List<StudyParticipant>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || sessionId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "$STUDY_SESSIONS/$sessionId/$PARTICIPANTS"
        emitAll(
            db.collection(STUDY_SESSIONS).document(sessionId)
                .collection(PARTICIPANTS)
                .orderBy("lastSeenAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyParticipant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun joinStudyRoomParticipant(
        session: StudySession,
        micActive: Boolean = false,
        cameraActive: Boolean = false
    ): Result<Unit> {
        var docPath = STUDY_SESSIONS
        return try {
            val uid = requireUserId()
            require(session.id.isNotBlank()) { "Session ID cannot be blank." }
            val isHost = session.instructorUid == uid || isCurrentUserOwner()
            val displayName = (auth?.currentUser?.displayName ?: if (isHost) "Host" else "Student")
                .trim()
                .take(80)
                .ifBlank { "Member" }
            val roleLabel = if (isHost) "HOST" else "STUDENT"
            val docRef = db.collection(STUDY_SESSIONS)
                .document(session.id)
                .collection(PARTICIPANTS)
                .document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "roleLabel" to roleLabel,
                        "micActive" to micActive,
                        "cameraActive" to cameraActive,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "sessionId" to session.id,
                        "uid" to uid,
                        "displayName" to displayName,
                        "roleLabel" to roleLabel,
                        "handRaised" to false,
                        "micActive" to micActive,
                        "cameraActive" to cameraActive,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnParticipantState(
        sessionId: String,
        handRaised: Boolean? = null,
        micActive: Boolean? = null,
        cameraActive: Boolean? = null
    ): Result<Unit> {
        var docPath = STUDY_SESSIONS
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID cannot be blank." }
            val docRef = db.collection(STUDY_SESSIONS)
                .document(sessionId)
                .collection(PARTICIPANTS)
                .document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "lastSeenAt" to FieldValue.serverTimestamp()
            )
            handRaised?.let { updates["handRaised"] = it }
            micActive?.let { updates["micActive"] = it }
            cameraActive?.let { updates["cameraActive"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun lowerParticipantHand(
        sessionId: String,
        participantUid: String
    ): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId/$PARTICIPANTS/$participantUid"
        return try {
            requireUserId()
            require(sessionId.isNotBlank() && participantUid.isNotBlank()) { "Invalid participant ref." }
            db.collection(STUDY_SESSIONS)
                .document(sessionId)
                .collection(PARTICIPANTS)
                .document(participantUid)
                .update(
                    mapOf(
                        "handRaised" to false,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveStudyRoomParticipant(sessionId: String): Result<Unit> {
        var docPath = STUDY_SESSIONS
        return try {
            val uid = requireUserId()
            if (sessionId.isBlank()) return Result.success(Unit)
            val docRef = db.collection(STUDY_SESSIONS)
                .document(sessionId)
                .collection(PARTICIPANTS)
                .document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudySession(sessionId: String): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId"
        return try {
            requireUserId()
            require(sessionId.isNotBlank()) { "Session ID cannot be blank." }
            db.collection(STUDY_SESSIONS).document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudyDoubts(sessionId: String): Flow<List<StudyDoubt>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || sessionId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "$STUDY_SESSIONS/$sessionId/$DOUBTS"
        emitAll(
            db.collection(STUDY_SESSIONS).document(sessionId)
                .collection(DOUBTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyDoubt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun postStudyDoubt(
        session: StudySession,
        question: String
    ): Result<String> {
        var docPath = STUDY_SESSIONS
        return try {
            val uid = requireUserId()
            require(session.id.isNotBlank() && session.instructorUid.isNotBlank()) {
                "Select a valid live study session first."
            }
            val cleanQuestion = question.trim().take(600)
            require(cleanQuestion.isNotBlank()) { "Enter your doubt or question first." }
            val studentName = (auth?.currentUser?.displayName ?: "Student")
                .trim()
                .take(80)
                .ifBlank { "Student" }
            val doubtId = "dbt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection(STUDY_SESSIONS)
                .document(session.id)
                .collection(DOUBTS)
                .document(doubtId)
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "sessionId" to session.id,
                    "sessionInstructorUid" to session.instructorUid,
                    "studentUid" to uid,
                    "studentName" to studentName,
                    "question" to cleanQuestion,
                    "instructorReply" to "",
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(doubtId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun answerStudyDoubt(
        sessionId: String,
        doubtId: String,
        replyText: String,
        resolved: Boolean = true
    ): Result<Unit> {
        val docPath = "$STUDY_SESSIONS/$sessionId/$DOUBTS/$doubtId"
        return try {
            requireUserId()
            require(sessionId.isNotBlank() && doubtId.isNotBlank()) { "Invalid doubt reference." }
            val cleanReply = replyText.trim().take(1200)
            require(cleanReply.isNotBlank()) { "Reply cannot be empty." }
            db.collection(STUDY_SESSIONS)
                .document(sessionId)
                .collection(DOUBTS)
                .document(doubtId)
                .update(
                    mapOf(
                        "instructorReply" to cleanReply,
                        "resolved" to resolved,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- FEEDBACK & SUPPORT DESK (/support_tickets/{ticketId}) ---

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(SUPPORT_TICKETS)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, SUPPORT_TICKETS)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || !resolveCurrentUserRole().canModerateDecks) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(SUPPORT_TICKETS)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, SUPPORT_TICKETS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun submitSupportTicket(
        category: SupportCategory,
        priority: SupportPriority,
        rating: Int,
        subject: String,
        message: String,
        deviceSummary: String
    ): Result<String> {
        var docPath = SUPPORT_TICKETS
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(1500)
            require(cleanSubject.isNotBlank()) { "Please enter a short subject for your feedback or ticket." }
            require(cleanMessage.isNotBlank()) { "Please enter details before submitting." }

            val userName = (auth?.currentUser?.displayName ?: "FlashMind User")
                .trim()
                .take(80)
                .ifBlank { "FlashMind User" }
            val userEmail = (auth?.currentUser?.email ?: "").trim().take(120)
            val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection(SUPPORT_TICKETS).document(ticketId)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to userName,
                "category" to category.name,
                "priority" to priority.name,
                "status" to SupportTicketStatus.OPEN.name,
                "rating" to rating.coerceIn(1, 5).toLong(),
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "adminReply" to "",
                "repliedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (userEmail.isNotBlank()) {
                payload["userEmail"] = userEmail
            }
            val cleanDevice = deviceSummary.trim().take(160)
            if (cleanDevice.isNotBlank()) {
                payload["deviceSummary"] = cleanDevice
            }

            docRef.set(payload).await()
            Result.success(ticketId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replyToSupportTicket(
        ticketId: String,
        status: SupportTicketStatus,
        replyText: String
    ): Result<Unit> {
        val docPath = "$SUPPORT_TICKETS/$ticketId"
        return try {
            requireUserId()
            val role = resolveCurrentUserRole()
            require(role.canModerateDecks) { "Only Owner or Support Moderation staff can respond to tickets." }
            require(ticketId.isNotBlank()) { "Invalid ticket ID." }
            val cleanReply = replyText.trim().take(1200)
            require(cleanReply.isNotBlank()) { "Enter a support reply message first." }

            val responderName = (auth?.currentUser?.displayName ?: role.shortBadge)
                .trim()
                .take(80)
                .ifBlank { role.shortBadge }

            db.collection(SUPPORT_TICKETS).document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to cleanReply,
                    "repliedBy" to responderName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportTicket(ticketId: String): Result<Unit> {
        val docPath = "$SUPPORT_TICKETS/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank()) { "Invalid ticket ID." }
            db.collection(SUPPORT_TICKETS).document(ticketId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- AI ADMIN SENTINEL: USER ACTIVITY LOGS ---

    fun observeAllUserActivityLogsForAdmin(): Flow<List<UserActivityLog>> = flow {
        val uid = auth?.currentUser?.uid
        val role = resolveCurrentUserRole()
        if (uid.isNullOrBlank() || !role.canModerateDecks) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(USER_ACTIVITY_LOGS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, USER_ACTIVITY_LOGS)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeMyActivityLogs(userId: String): Flow<List<UserActivityLog>> = flow {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(USER_ACTIVITY_LOGS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: it.updatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, USER_ACTIVITY_LOGS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun logUserActivity(
        userName: String,
        category: ActivityCategory,
        severity: ActivitySeverity,
        actionTitle: String,
        detail: String = "",
        targetId: String = ""
    ): Result<String> {
        var docPath = USER_ACTIVITY_LOGS
        return try {
            val uid = requireUserId()
            val cleanTitle = actionTitle.trim().take(120).ifBlank { "User Activity" }
            val cleanName = userName.trim().ifBlank { auth?.currentUser?.displayName.orEmpty() }
                .ifBlank { auth?.currentUser?.email?.substringBefore("@").orEmpty() }
                .ifBlank { "FlashMind User" }
                .take(80)
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection(USER_ACTIVITY_LOGS).document(logId)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to cleanName,
                "category" to category.name,
                "severity" to severity.name,
                "actionTitle" to cleanTitle,
                "reviewedByAdmin" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanEmail = (auth?.currentUser?.email ?: "").trim().take(120)
            if (cleanEmail.isNotBlank()) payload["userEmail"] = cleanEmail
            val cleanDetail = detail.trim().take(600)
            if (cleanDetail.isNotBlank()) payload["detail"] = cleanDetail
            val cleanTarget = targetId.trim().take(128)
            if (cleanTarget.isNotBlank()) payload["targetId"] = cleanTarget

            docRef.set(payload).await()
            Result.success(logId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markActivityLogReviewed(
        logId: String,
        severity: ActivitySeverity? = null,
        resolutionNote: String = ""
    ): Result<Unit> {
        val docPath = "$USER_ACTIVITY_LOGS/$logId"
        return try {
            requireUserId()
            val role = resolveCurrentUserRole()
            require(role.canModerateDecks) { "Moderation clearance required to review activity logs." }
            require(logId.isNotBlank()) { "Invalid activity log ID." }
            val updates = mutableMapOf<String, Any>(
                "reviewedByAdmin" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (severity != null) {
                updates["severity"] = severity.name
            }
            val cleanNote = resolutionNote.trim().take(400)
            if (cleanNote.isNotBlank()) {
                updates["adminResolutionNote"] = cleanNote
            }
            db.collection(USER_ACTIVITY_LOGS).document(logId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteActivityLog(logId: String): Result<Unit> {
        val docPath = "$USER_ACTIVITY_LOGS/$logId"
        return try {
            requireUserId()
            require(isCurrentUserOwner()) { "Only the Owner can delete activity logs." }
            require(logId.isNotBlank()) { "Invalid activity log ID." }
            db.collection(USER_ACTIVITY_LOGS).document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}



