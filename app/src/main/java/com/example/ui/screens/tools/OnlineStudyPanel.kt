package com.example.ui.screens.tools

import android.content.Intent
import android.net.Uri
import com.example.security.SecurityUrlSanitizer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LiveStageMode
import com.example.model.PresentationDeck
import com.example.model.STUDY_CURRICULUM_LESSONS
import com.example.model.StudyDoubt
import com.example.model.StudyLesson
import com.example.model.StudyMentorUiState
import com.example.model.StudyParticipant
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.StudyTrack
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.components.InAppLiveClassroomDialog
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixSubtleSurfaceGradient
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixNeonBorder
import com.example.util.AiResponseFormatter

@Composable
fun OnlineStudyPanel(
    currentUserId: String,
    isOwner: Boolean,
    studySessions: List<StudySession>,
    activeSession: StudySession?,
    doubts: List<StudyDoubt>,
    participants: List<StudyParticipant> = emptyList(),
    activeInAppStudyRoomId: String? = null,
    myDecks: List<PresentationDeck> = emptyList(),
    isPublishingClass: Boolean,
    mentorState: StudyMentorUiState,
    onSelectSession: (String) -> Unit,
    onStartLiveClass: (
        title: String,
        track: StudyTrack,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String,
        liveStatus: StudySessionStatus
    ) -> Unit,
    onUpdateLiveClass: (
        sessionId: String,
        title: String,
        track: StudyTrack,
        liveStatus: StudySessionStatus,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String
    ) -> Unit,
    onEndLiveClass: (StudySession) -> Unit,
    onDeleteLiveClass: (String) -> Unit,
    onOpenInAppRoom: (StudySession) -> Unit = {},
    onCloseInAppRoom: (StudySession?) -> Unit = {},
    onUpdateStage: (
        sessionId: String,
        cameraLive: Boolean?,
        micLive: Boolean?,
        liveStageMode: LiveStageMode?,
        liveTranscriptLine: String?,
        whiteboardJson: String?,
        liveSlidePayloadJson: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onPushDeckSlide: (sessionId: String, deck: PresentationDeck, slideIndex: Int) -> Unit = { _, _, _ -> },
    onToggleRaiseHand: (sessionId: String, raised: Boolean) -> Unit = { _, _ -> },
    onLowerStudentHand: (sessionId: String, participantUid: String) -> Unit = { _, _ -> },
    onPostDoubt: (StudySession, String) -> Unit,
    onAnswerDoubt: (sessionId: String, doubtId: String, replyText: String) -> Unit,
    generatingRecapSessionId: String? = null,
    onOpenClassRecapPpt: (StudySession) -> Unit = {},
    onGenerateClassRecapPpt: (StudySession) -> Unit = {},
    onAskAiMentor: (StudyTrack, String, String) -> Unit,
    onSendTopicToPpt: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTrackName by rememberSaveable { mutableStateOf(StudyTrack.ALL_IN_ONE.name) }
    val selectedTrack = StudyTrack.fromRaw(selectedTrackName)

    var showCreateClassDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySession?>(null) }
    var replyingDoubt by remember { mutableStateOf<StudyDoubt?>(null) }
    var doubtInput by rememberSaveable { mutableStateOf("") }
    var mentorQuestionInput by rememberSaveable { mutableStateOf("") }

    val filteredLessons = remember(selectedTrack) {
        if (selectedTrack == StudyTrack.ALL_IN_ONE) {
            STUDY_CURRICULUM_LESSONS
        } else {
            STUDY_CURRICULUM_LESSONS.filter { it.track == selectedTrack }
        }
    }

    val filteredSessions = remember(studySessions, selectedTrack) {
        if (selectedTrack == StudyTrack.ALL_IN_ONE) {
            studySessions
        } else {
            studySessions.filter {
                it.resolvedTrack() == selectedTrack || it.resolvedTrack() == StudyTrack.ALL_IN_ONE
            }.ifEmpty { studySessions }
        }
    }

    val displayedSession = remember(activeSession, filteredSessions) {
        activeSession ?: filteredSessions.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header + Go Live CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AyzenixSubtleSurfaceGradient)
                .ayzenixNeonBorder(width = 1.3.dp, shape = RoundedCornerShape(20.dp), alpha = 0.8f)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Surface(
                            color = NeonCyan.copy(alpha = 0.16f),
                            shape = CircleShape,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "In-App Live Studio • Zero External Meeting App",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cam, Mic Captions, Whiteboard, Live Slides & Q&A direct app mein",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showCreateClassDialog = true },
                        enabled = !isPublishingClass,
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("study_go_live_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BroadcastOnPersonal,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPublishingClass) "Starting Studio..." else "Go Live In-App",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { onSendTopicToPpt(selectedTrack.defaultPptTopic) },
                        border = AyzenixDefaults.subtleBorder(0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("study_practice_ppt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Slideshow,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Build PPT", color = Color.White, maxLines = 1)
                    }
                }
            }
        }

        // Track Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudyTrack.entries.forEach { track ->
                val icon = when (track) {
                    StudyTrack.PPT_MASTERY -> Icons.Rounded.Slideshow
                    StudyTrack.CYBERSECURITY -> Icons.Rounded.Security
                    StudyTrack.CODING -> Icons.Rounded.Code
                    StudyTrack.ALL_IN_ONE -> Icons.Rounded.School
                }
                FilterChip(
                    selected = selectedTrack == track,
                    onClick = { selectedTrackName = track.name },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(track.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = CyberObsidian,
                        selectedLeadingIconColor = CyberObsidian
                    ),
                    modifier = Modifier.testTag("study_track_${track.name}")
                )
            }
        }

        // Live & Upcoming Sessions List
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live & Recent Online Classes (${filteredSessions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (filteredSessions.isNotEmpty()) {
                    Text(
                        text = "Real-time Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldAccent
                    )
                }
            }

            if (filteredSessions.isEmpty()) {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No Live Class Running Right Now",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap 'Go Live & Teach' above to start an online batch for PPT Creation, Cybersecurity, or Coding. Students see your live blackboard, code snippets, and join link immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    itemsIndexed(filteredSessions, key = { index, item -> "study_${index}_${item.id}" }) { _, session ->
                        val isSelected = displayedSession?.id == session.id
                        val status = session.resolvedStatus()
                        val canManageCard = isOwner || session.instructorUid == currentUserId
                        val isGeneratingThisPpt = generatingRecapSessionId == session.id
                        val badgeColor = when (status) {
                            StudySessionStatus.LIVE -> EmeraldAccent
                            StudySessionStatus.SCHEDULED -> NeonCyan
                            StudySessionStatus.ARCHIVED -> TextSecondaryDark
                        }
                        Surface(
                            color = if (isSelected) Color(0xFF0E2133) else CyberCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) NeonCyan else CyberBorder
                            ),
                            modifier = Modifier
                                .width(276.dp)
                                .clickable { onSelectSession(session.id) }
                                .testTag("study_session_card_${session.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = session.resolvedTrack().shortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCrimson
                                        )
                                    }
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "By ${session.instructorName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Side-by-side AI Class PPT Mini Card right next to the Class
                                Surface(
                                    color = when {
                                        session.hasRecapPpt() -> EmeraldAccent.copy(alpha = 0.14f)
                                        isGeneratingThisPpt -> NeonCyan.copy(alpha = 0.14f)
                                        else -> CyberObsidian
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = when {
                                            session.hasRecapPpt() -> EmeraldAccent.copy(alpha = 0.7f)
                                            isGeneratingThisPpt -> NeonCyan
                                            else -> CyberBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .width(86.dp)
                                        .clickable(enabled = !isGeneratingThisPpt && (session.hasRecapPpt() || canManageCard)) {
                                            onSelectSession(session.id)
                                            if (session.hasRecapPpt()) {
                                                onOpenClassRecapPpt(session)
                                            } else if (canManageCard) {
                                                onGenerateClassRecapPpt(session)
                                            }
                                        }
                                        .testTag("study_card_side_ppt_${session.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isGeneratingThisPpt) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = NeonCyan
                                            )
                                            Text(
                                                text = "AI PPT...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else if (session.hasRecapPpt()) {
                                            Icon(
                                                imageVector = Icons.Rounded.Slideshow,
                                                contentDescription = "Open class AI PPT",
                                                tint = EmeraldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "AI PPT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldAccent,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "${session.recapSlideCount}p • Open",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "Class AI PPT status",
                                                tint = if (canManageCard) NeonCyan else TextSecondaryDark,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = if (canManageCard) "Make PPT" else "Auto PPT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (canManageCard) NeonCyan else TextSecondaryDark,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = if (canManageCard) "1-Tap" else "After End",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondaryDark,
                                                maxLines = 1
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

        // Active Class Blackboard + Code Lab + Join Link + Doubts Q&A
        displayedSession?.let { session ->
            val canManage = isOwner || session.instructorUid == currentUserId
            val status = session.resolvedStatus()

            Card(
                colors = AyzenixDefaults.cardColors(Color(0xFF0A1B2E)),
                border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_active_blackboard_card")
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (status == StudySessionStatus.LIVE) EmeraldAccent.copy(alpha = 0.2f) else CyberVoid,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (status == StudySessionStatus.LIVE) EmeraldAccent else TextSecondaryDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = session.resolvedTrack().displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Instructor: ${session.instructorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                        if (canManage) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingSession = session },
                                    modifier = Modifier.testTag("study_edit_board_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Update live blackboard",
                                        tint = NeonCyan
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLiveClass(session.id) },
                                    modifier = Modifier.testTag("study_delete_class_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete class",
                                        tint = NeonCrimson
                                    )
                                }
                            }
                        }
                    }

                    if (session.blackboardNotes.isNotBlank()) {
                        Surface(
                            color = CyberObsidian,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "LIVE BLACKBOARD NOTES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = session.blackboardNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }

                    if (session.codeSnippet.isNotBlank()) {
                        Surface(
                            color = Color(0xFF050810),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LIVE CODE / CYBER LAB SNIPPET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(session.codeSnippet))
                                            onShowMessage("Code snippet copied!")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeonCyan)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = session.codeSnippet,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                        }
                    }

                    // Side-by-Side Split: Class Live Snapshot (Left) + AI Class PPT Side Attachment (Right)
                    val isGeneratingThisRecap = generatingRecapSessionId == session.id
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Side: Class Snapshot & Live Status
                        Surface(
                            color = CyberObsidian,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyberBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "CLASS WORKSPACE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (status) {
                                        StudySessionStatus.LIVE -> "Live In-App Class Running"
                                        StudySessionStatus.SCHEDULED -> "Scheduled Batch Ready"
                                        StudySessionStatus.ARCHIVED -> "Class Completed • Archived"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${doubts.size} Q&A • ${session.resolvedTrack().shortBadge} Track",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                                Button(
                                    onClick = { onOpenInAppRoom(session) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldAccent,
                                        contentColor = CyberObsidian
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("study_enter_inapp_room_button")
                                ) {
                                    Icon(Icons.Rounded.BroadcastOnPersonal, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (canManage) "Host Studio" else "Join Live",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Right Side: AI-Generated Post-Class PPT Docked Right Beside the Class
                        Surface(
                            color = if (session.hasRecapPpt()) Color(0xFF072326) else CyberObsidian,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.2.dp,
                                when {
                                    isGeneratingThisRecap -> NeonCyan
                                    session.hasRecapPpt() -> EmeraldAccent.copy(alpha = 0.75f)
                                    else -> CyberBorder
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("study_side_recap_ppt_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (session.hasRecapPpt()) Icons.Rounded.Slideshow else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (session.hasRecapPpt()) EmeraldAccent else NeonCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "AI CLASS PPT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (session.hasRecapPpt()) EmeraldAccent else NeonCyan,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                if (isGeneratingThisRecap) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = NeonCyan
                                        )
                                        Text(
                                            text = "AI PPT ban raha hai...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                } else if (session.hasRecapPpt()) {
                                    Text(
                                        text = session.recapDeckTitle.ifBlank { session.title },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${session.recapSlideCount} Slides" +
                                            if (session.recapJoinCode.isNotBlank()) " • Code ${session.recapJoinCode}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent,
                                        maxLines = 1
                                    )
                                    Button(
                                        onClick = { onOpenClassRecapPpt(session) },
                                        colors = AyzenixDefaults.primaryCtaColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("study_open_recap_ppt_button")
                                    ) {
                                        Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Open PPT", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    if (canManage) {
                                        TextButton(
                                            onClick = { onGenerateClassRecapPpt(session) },
                                            enabled = generatingRecapSessionId == null,
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .testTag("study_regen_recap_ppt_button")
                                        ) {
                                            Text("AI Regen PPT", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                        }
                                    }
                                } else if (canManage) {
                                    Text(
                                        text = "End Live karte hi AI PPT auto banega, ya abhi 1-tap me banao:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark,
                                        maxLines = 3
                                    )
                                    OutlinedButton(
                                        onClick = { onGenerateClassRecapPpt(session) },
                                        enabled = generatingRecapSessionId == null,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("study_generate_recap_ppt_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("AI PPT Banao", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                } else {
                                    Text(
                                        text = "Class khatam hone ke baad AI Recap PPT yahan side me add ho jayega.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                }
                            }
                        }
                    }

                    // Secondary Class Actions (Topic -> PPT, Backup Link, End Live)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (session.pptTopicHint.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onSendTopicToPpt(session.pptTopicHint) },
                                border = AyzenixDefaults.subtleBorder(0.6f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Topic -> PPT", color = Color.White, maxLines = 1)
                            }
                        }
                        val safeLink = SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(session.meetingLink)
                        if (safeLink.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeLink)))
                                    }.onFailure {
                                        onShowMessage("Could not open backup link.")
                                    }
                                },
                                border = AyzenixDefaults.subtleBorder(0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("study_join_meeting_button")
                            ) {
                                Icon(Icons.Rounded.VideoCall, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup Link", color = TextSecondaryDark, maxLines = 1)
                            }
                        }
                        if (canManage && status != StudySessionStatus.ARCHIVED) {
                            OutlinedButton(
                                onClick = { onEndLiveClass(session) },
                                enabled = generatingRecapSessionId == null,
                                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("study_end_class_button")
                            ) {
                                Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("End & AI PPT", color = NeonCrimson, maxLines = 1)
                            }
                        }
                    }

                    // Live Student Doubts & Instructor Q&A
                    Surface(
                        color = CyberVoid.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Live Class Doubts & Q&A (${doubts.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = doubtInput,
                                    onValueChange = { doubtInput = it },
                                    placeholder = { Text("Ask a doubt in this live class...") },
                                    singleLine = true,
                                    colors = AyzenixDefaults.cyberTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_ask_doubt_input")
                                )
                                Button(
                                    onClick = {
                                        val q = doubtInput.trim()
                                        if (q.isNotBlank()) {
                                            onPostDoubt(session, q)
                                            doubtInput = ""
                                        }
                                    },
                                    enabled = doubtInput.isNotBlank(),
                                    colors = AyzenixDefaults.primaryCtaColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("study_post_doubt_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send doubt", modifier = Modifier.size(18.dp))
                                }
                            }

                            doubts.take(8).forEach { doubt ->
                                Surface(
                                    color = CyberCard,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (doubt.resolved) EmeraldAccent.copy(alpha = 0.4f) else CyberBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = doubt.studentName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (doubt.resolved) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(13.dp))
                                                    Text("Solved", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                                                }
                                            }
                                        }
                                        Text(
                                            text = doubt.question,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                        if (doubt.instructorReply.isNotBlank()) {
                                            Text(
                                                text = "Mentor Reply: ${doubt.instructorReply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFA7F3D0)
                                            )
                                        }
                                        if (canManage) {
                                            TextButton(
                                                onClick = { replyingDoubt = doubt },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier.align(Alignment.End)
                                            ) {
                                                Text(
                                                    text = if (doubt.instructorReply.isBlank()) "Reply as Mentor" else "Update Reply",
                                                    color = NeonCyan,
                                                    style = MaterialTheme.typography.labelSmall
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
        }

        // AI Live Study Mentor Card (PPT, Cyber, Coding Q&A)
        Card(
            colors = AyzenixDefaults.cardColors(),
            border = AyzenixDefaults.subtleBorder(0.6f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = NeonCyan)
                    Column {
                        Text(
                            text = "AI Live Study Mentor (${selectedTrack.displayName})",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Instant coding examples, security audits & slide coaching in English/Hinglish",
                            style = MaterialTheme.typography.labelSmall,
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
                    val quickPrompts = listOf(
                        "Explain OWASP Top 10 & SQL Injection defense in Hinglish",
                        "Teach Kotlin StateFlow + Compose best practices with code",
                        "How to structure a winning 8-slide tech PPT?"
                    )
                    quickPrompts.forEach { sample ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                mentorQuestionInput = sample
                                onAskAiMentor(
                                    selectedTrack,
                                    sample,
                                    displayedSession?.blackboardNotes.orEmpty()
                                )
                            },
                            label = { Text(sample, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                OutlinedTextField(
                    value = mentorQuestionInput,
                    onValueChange = { mentorQuestionInput = it },
                    label = { Text("Ask AI Mentor (PPT / Cyber / Code)") },
                    placeholder = { Text("e.g., How do Firestore security rules stop unauthorized writes?") },
                    minLines = 2,
                    maxLines = 4,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_mentor_question_input")
                )

                Button(
                    onClick = {
                        onAskAiMentor(
                            selectedTrack,
                            mentorQuestionInput,
                            displayedSession?.let { "${it.blackboardNotes}\n${it.codeSnippet}" }.orEmpty()
                        )
                    },
                    enabled = mentorState !is StudyMentorUiState.Thinking && mentorQuestionInput.isNotBlank(),
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("study_mentor_ask_button")
                ) {
                    if (mentorState is StudyMentorUiState.Thinking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CyberObsidian, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Mentor Explaining...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ask AI Study Mentor", fontWeight = FontWeight.Bold)
                    }
                }

                when (mentorState) {
                    is StudyMentorUiState.Answer -> {
                        Surface(
                            color = CyberObsidian,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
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
                                        text = "MENTOR GUIDE • ${mentorState.trackName.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(
                                                AnnotatedString(AiResponseFormatter.formatProfessionalPlainText(mentorState.answerText))
                                            )
                                            onShowMessage("Mentor notes copied!")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeonCyan)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                val formattedMentorAnswer = remember(mentorState.answerText) {
                                    AiResponseFormatter.formatProfessionalAnnotatedReply(
                                        raw = mentorState.answerText,
                                        headingColor = EmeraldAccent,
                                        bulletColor = NeonCyan,
                                        boldColor = Color.White
                                    )
                                }
                                Text(
                                    text = formattedMentorAnswer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                    is StudyMentorUiState.Error -> {
                        AyzenixQuotaErrorBanner(message = mentorState.message)
                    }
                    else -> Unit
                }
            }
        }

        // Interactive Study Modules Catalog (PPT + Cybersecurity + Coding)
        Text(
            text = "Interactive Study Modules (${filteredLessons.size})",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        filteredLessons.forEach { lesson ->
            StudyLessonCard(
                lesson = lesson,
                onCopyCode = {
                    clipboard.setText(AnnotatedString(lesson.codeOrCommandExample))
                    onShowMessage("Copied ${lesson.title} snippet!")
                },
                onAskAiAboutLesson = {
                    mentorQuestionInput = "Teach me '${lesson.title}' step-by-step in simple Hinglish/English with practical tips."
                    onAskAiMentor(
                        lesson.track,
                        mentorQuestionInput,
                        lesson.keyPoints.joinToString("\n") + "\n" + lesson.codeOrCommandExample
                    )
                },
                onCreatePptFromLesson = {
                    onSendTopicToPpt(lesson.pptPracticeTopic)
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    val liveRoomSession = remember(activeInAppStudyRoomId, studySessions, displayedSession) {
        if (activeInAppStudyRoomId.isNullOrBlank()) null
        else studySessions.firstOrNull { it.id == activeInAppStudyRoomId } ?: displayedSession
    }
    if (liveRoomSession != null) {
        InAppLiveClassroomDialog(
            session = liveRoomSession,
            currentUserId = currentUserId,
            isOwner = isOwner,
            participants = participants,
            doubts = doubts,
            myDecks = myDecks,
            isGeneratingRecapPpt = generatingRecapSessionId == liveRoomSession.id,
            onLeaveRoom = { onCloseInAppRoom(liveRoomSession) },
            onEndClass = onEndLiveClass,
            onUpdateStage = onUpdateStage,
            onPushDeckSlide = onPushDeckSlide,
            onToggleRaiseHand = onToggleRaiseHand,
            onLowerStudentHand = onLowerStudentHand,
            onPostDoubt = onPostDoubt,
            onAnswerDoubt = onAnswerDoubt,
            onShowMessage = onShowMessage
        )
    }

    if (showCreateClassDialog) {
        StudySessionEditorDialog(
            initialSession = null,
            defaultTrack = selectedTrack,
            onDismiss = { showCreateClassDialog = false },
            onSubmit = { title, track, status, notes, code, link, pptHint ->
                onStartLiveClass(title, track, notes, code, link, pptHint, status)
                showCreateClassDialog = false
            }
        )
    }

    editingSession?.let { target ->
        StudySessionEditorDialog(
            initialSession = target,
            defaultTrack = target.resolvedTrack(),
            onDismiss = { editingSession = null },
            onSubmit = { title, track, status, notes, code, link, pptHint ->
                onUpdateLiveClass(target.id, title, track, status, notes, code, link, pptHint)
                editingSession = null
            }
        )
    }

    replyingDoubt?.let { doubt ->
        var replyDraft by remember(doubt.id) { mutableStateOf(doubt.instructorReply) }
        AlertDialog(
            onDismissRequest = { replyingDoubt = null },
            containerColor = CyberCard,
            title = { Text("Reply to ${doubt.studentName}", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Doubt: ${doubt.question}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text("Mentor Answer") },
                        minLines = 3,
                        maxLines = 5,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyDraft.isNotBlank()) {
                            onAnswerDoubt(doubt.sessionId, doubt.id, replyDraft)
                            replyingDoubt = null
                        }
                    },
                    enabled = replyDraft.isNotBlank(),
                    colors = AyzenixDefaults.primaryCtaColors()
                ) {
                    Text("Post Reply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingDoubt = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudyLessonCard(
    lesson: StudyLesson,
    onCopyCode: () -> Unit,
    onAskAiAboutLesson: () -> Unit,
    onCreatePptFromLesson: () -> Unit
) {
    Card(
        colors = AyzenixDefaults.cardColors(),
        border = AyzenixDefaults.subtleBorder(0.45f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lesson.track.shortBadge} • ${lesson.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = lesson.durationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }
            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = lesson.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryDark
            )
            lesson.keyPoints.forEach { point ->
                Text(
                    text = "• $point",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
            }
            Surface(
                color = Color(0xFF050810),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LAB REFERENCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent
                        )
                        TextButton(
                            onClick = onCopyCode,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp), tint = NeonCyan)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Copy", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = lesson.codeOrCommandExample,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFBAE6FD)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAskAiAboutLesson,
                    border = AyzenixDefaults.subtleBorder(0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ask AI", color = Color.White, maxLines = 1)
                }
                Button(
                    onClick = onCreatePptFromLesson,
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Make PPT Deck", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StudySessionEditorDialog(
    initialSession: StudySession?,
    defaultTrack: StudyTrack,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        track: StudyTrack,
        status: StudySessionStatus,
        blackboardNotes: String,
        codeSnippet: String,
        meetingLink: String,
        pptTopicHint: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialSession?.title ?: "") }
    var track by remember { mutableStateOf(initialSession?.resolvedTrack() ?: defaultTrack) }
    var status by remember { mutableStateOf(initialSession?.resolvedStatus() ?: StudySessionStatus.LIVE) }
    var blackboardNotes by remember {
        mutableStateOf(
            initialSession?.blackboardNotes
                ?: "Aaj hum live sikhenge: crisp 16:9 PPT structure, Zero-Trust security rules aur clean Kotlin/Python code."
        )
    }
    var codeSnippet by remember {
        mutableStateOf(
            initialSession?.codeSnippet
                ?: "// Security Rule Check\nallow write: if request.auth != null && request.resource.data.userId == request.auth.uid;"
        )
    }
    var meetingLink by remember { mutableStateOf(initialSession?.meetingLink ?: "") }
    var pptHint by remember {
        mutableStateOf(initialSession?.pptTopicHint ?: track.defaultPptTopic)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCard,
        title = {
            Text(
                text = if (initialSession == null) "Go Live & Start Online Class" else "Update Live Blackboard",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Class Title *") },
                    placeholder = { Text("e.g., Live Workshop: Cybersecurity + PPT + Kotlin") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_dialog_title_input")
                )

                Text("Select Teaching Track", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudyTrack.entries.forEach { option ->
                        FilterChip(
                            selected = track == option,
                            onClick = {
                                track = option
                                if (initialSession == null) pptHint = option.defaultPptTopic
                            },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                Text("Class Status", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudySessionStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = blackboardNotes,
                    onValueChange = { blackboardNotes = it },
                    label = { Text("Live Blackboard Notes") },
                    minLines = 3,
                    maxLines = 5,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = codeSnippet,
                    onValueChange = { codeSnippet = it },
                    label = { Text("Code / Cyber Security Snippet") },
                    minLines = 3,
                    maxLines = 5,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val normalizedMeeting = SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(meetingLink)
                val isMeetingValid = meetingLink.isBlank() || normalizedMeeting.isNotBlank()
                OutlinedTextField(
                    value = meetingLink,
                    onValueChange = { meetingLink = it },
                    label = { Text("Backup External Link (Optional — Not Needed!)") },
                    placeholder = { Text("Leave blank to use AYZENIX In-App Live Studio") },
                    isError = !isMeetingValid,
                    supportingText = if (!isMeetingValid) {
                        { Text("Enter a valid https:// URL or leave blank", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pptHint,
                    onValueChange = { pptHint = it },
                    label = { Text("Practice PPT Topic for Students") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeMeeting = SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(meetingLink)
                    onSubmit(title, track, status, blackboardNotes, codeSnippet, safeMeeting, pptHint)
                },
                enabled = title.isNotBlank() && (meetingLink.isBlank() || SecurityUrlSanitizer.sanitizeMeetingHttpsUrl(meetingLink).isNotBlank()),
                colors = AyzenixDefaults.primaryCtaColors(),
                modifier = Modifier.testTag("study_dialog_publish_button")
            ) {
                Text(if (initialSession == null) "Start Live In-App" else "Save Board", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
