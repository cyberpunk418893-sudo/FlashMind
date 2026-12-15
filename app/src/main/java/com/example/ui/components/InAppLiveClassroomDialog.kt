package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.model.LiveStageMode
import com.example.model.PresentationDeck
import com.example.model.StudyDoubt
import com.example.model.StudyParticipant
import com.example.model.StudySession
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun InAppLiveClassroomDialog(
    session: StudySession,
    currentUserId: String,
    isOwner: Boolean,
    participants: List<StudyParticipant>,
    doubts: List<StudyDoubt>,
    myDecks: List<PresentationDeck>,
    isGeneratingRecapPpt: Boolean = false,
    onLeaveRoom: () -> Unit,
    onEndClass: (StudySession) -> Unit,
    onUpdateStage: (
        sessionId: String,
        cameraLive: Boolean?,
        micLive: Boolean?,
        liveStageMode: LiveStageMode?,
        liveTranscriptLine: String?,
        whiteboardJson: String?,
        liveSlidePayloadJson: String?
    ) -> Unit,
    onPushDeckSlide: (sessionId: String, deck: PresentationDeck, slideIndex: Int) -> Unit,
    onToggleRaiseHand: (sessionId: String, raised: Boolean) -> Unit,
    onLowerStudentHand: (sessionId: String, participantUid: String) -> Unit,
    onPostDoubt: (StudySession, String) -> Unit,
    onAnswerDoubt: (sessionId: String, doubtId: String, replyText: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val canManage = isOwner || session.instructorUid == currentUserId
    val syncedMode = session.resolvedStageMode()
    var localStudentPeekMode by remember(session.id) { mutableStateOf<LiveStageMode?>(null) }
    val activeStageMode = if (canManage) syncedMode else (localStudentPeekMode ?: syncedMode)

    var useFrontCamera by remember { mutableStateOf(true) }
    var elapsedSec by remember(session.id) { mutableIntStateOf(0) }
    var showParticipantsSheet by remember { mutableStateOf(false) }
    var replyingDoubt by remember { mutableStateOf<StudyDoubt?>(null) }
    var doubtInput by remember { mutableStateOf("") }
    var captionBroadcastDraft by remember { mutableStateOf("") }
    var autoVoiceSpeakerOn by remember(session.id) { mutableStateOf(!canManage) }
    var lastSpokenTranscript by remember(session.id) { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            onUpdateStage(session.id, true, null, LiveStageMode.STAGE, null, null, null)
        } else {
            onShowMessage("Camera permission denied. Use Whiteboard or Slides stage anytime!")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            onUpdateStage(session.id, null, true, null, null, null, null)
        } else {
            onShowMessage("Mic permission denied. Type live captions to broadcast voice notes.")
        }
    }

    // Live class elapsed duration clock
    LaunchedEffect(session.id) {
        while (true) {
            delay(1000)
            elapsedSec += 1
        }
    }

    // Student TextToSpeech auto-reader for Host's live streamed captions
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        lateinit var instance: TextToSpeech
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance.language = Locale.getDefault()
                ttsEngine = instance
            }
        }
        onDispose {
            runCatching {
                instance.stop()
                instance.shutdown()
            }
            ttsEngine = null
        }
    }

    LaunchedEffect(session.liveTranscriptLine, autoVoiceSpeakerOn, ttsEngine) {
        val line = session.liveTranscriptLine.trim()
        if (autoVoiceSpeakerOn && line.isNotBlank() && line != lastSpokenTranscript) {
            lastSpokenTranscript = line
            ttsEngine?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "live_study_${session.id}")
        }
    }

    // Host live SpeechRecognizer caption broadcaster when Mic is toggled ON
    DisposableEffect(canManage, session.micLive, hasMicPermission) {
        if (!canManage || !session.micLive || !hasMicPermission || !SpeechRecognizer.isRecognitionAvailable(context)) {
            onDispose { }
        } else {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            var active = true
            fun startListeningLoop() {
                if (!active) return
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                runCatching { recognizer.startListening(intent) }
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onPartialResults(partialResults: Bundle?) {
                    val spoken = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotBlank()) {
                        onUpdateStage(session.id, null, null, null, spoken, null, null)
                    }
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotBlank()) {
                        onUpdateStage(session.id, null, null, null, spoken, null, null)
                    }
                    if (active) {
                        coroutineScope.launch {
                            delay(250)
                            startListeningLoop()
                        }
                    }
                }
                override fun onError(error: Int) {
                    if (active) {
                        coroutineScope.launch {
                            delay(900)
                            startListeningLoop()
                        }
                    }
                }
            })
            startListeningLoop()

            onDispose {
                active = false
                runCatching {
                    recognizer.stopListening()
                    recognizer.destroy()
                }
            }
        }
    }

    val myParticipant = remember(participants, currentUserId) {
        participants.firstOrNull { it.uid == currentUserId }
    }
    val raisedHandsCount = remember(participants) { participants.count { it.handRaised } }
    val onlineCount = participants.size.coerceAtLeast(1)

    Dialog(
        onDismissRequest = onLeaveRoom,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        BackHandler { onLeaveRoom() }

        Surface(
            color = CyberVoid,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Live Classroom Bar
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
                            Surface(color = NeonCrimson, shape = CircleShape) {
                                Text(
                                    text = "● LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            val mins = elapsedSec / 60
                            val secs = elapsedSec % 60
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (raisedHandsCount > 0) StarAmber.copy(alpha = 0.2f) else CyberCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (raisedHandsCount > 0) StarAmber else CyberBorder),
                            modifier = Modifier
                                .clickable { showParticipantsSheet = true }
                                .testTag("live_room_participants_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "Online participants",
                                    tint = if (raisedHandsCount > 0) StarAmber else NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (raisedHandsCount > 0) "$onlineCount • ✋$raisedHandsCount" else "$onlineCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = onLeaveRoom,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("live_room_leave_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = "Leave live room",
                                tint = TextSecondaryDark
                            )
                        }
                    }
                }

                // Stage Mode Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveStageMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            LiveStageMode.STAGE -> Icons.Rounded.Videocam
                            LiveStageMode.WHITEBOARD -> Icons.Rounded.Brush
                            LiveStageMode.SLIDES -> Icons.Rounded.Slideshow
                            LiveStageMode.CODE -> Icons.Rounded.Code
                        }
                        FilterChip(
                            selected = activeStageMode == mode,
                            onClick = {
                                if (canManage) {
                                    onUpdateStage(session.id, null, null, mode, null, null, null)
                                } else {
                                    localStudentPeekMode = if (mode == syncedMode) null else mode
                                }
                            },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberObsidian,
                                selectedLeadingIconColor = CyberObsidian
                            ),
                            modifier = Modifier.testTag("live_stage_tab_${mode.name}")
                        )
                    }
                }

                // Main Live Stage Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    when (activeStageMode) {
                        LiveStageMode.STAGE -> LivePresenterStageCard(
                            session = session,
                            onlineCount = onlineCount,
                            canManage = canManage,
                            hasCameraPermission = hasCameraPermission,
                            useFrontCamera = useFrontCamera,
                            onFlipCamera = { useFrontCamera = !useFrontCamera },
                            onRequestEnableCamera = {
                                if (hasCameraPermission) {
                                    onUpdateStage(session.id, true, null, null, null, null, null)
                                } else {
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        LiveStageMode.WHITEBOARD -> LiveInteractiveWhiteboardStage(
                            whiteboardJson = session.whiteboardJson,
                            canDraw = canManage,
                            onSyncWhiteboard = { encoded ->
                                onUpdateStage(session.id, null, null, null, null, encoded, null)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        LiveStageMode.SLIDES -> LiveSlidesProjectorStage(
                            liveSlidePayloadJson = session.liveSlidePayloadJson,
                            canManage = canManage,
                            myDecks = myDecks,
                            onPushDeckSlide = { deck, idx ->
                                onPushDeckSlide(session.id, deck, idx)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        LiveStageMode.CODE -> LiveCodeLabStage(
                            codeSnippet = session.codeSnippet,
                            onCopyCode = {
                                clipboard.setText(AnnotatedString(session.codeSnippet))
                                onShowMessage("Code lab snippet copied!")
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Live Voice Subtitles & Auto-Voice Bar
                Surface(
                    color = CyberCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (session.micLive) EmeraldAccent.copy(alpha = 0.6f) else CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (session.micLive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = if (session.micLive) EmeraldAccent else TextSecondaryDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = session.liveTranscriptLine.ifBlank {
                                if (canManage) "Tap Mic ON or type voice caption below to speak live to students..."
                                else "Live audio captions & TTS readout from ${session.instructorName} appear here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (session.liveTranscriptLine.isNotBlank()) Color.White else TextSecondaryDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { autoVoiceSpeakerOn = !autoVoiceSpeakerOn },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("live_room_tts_toggle")
                        ) {
                            Icon(
                                imageVector = if (autoVoiceSpeakerOn) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = "Toggle voice audio readout",
                                tint = if (autoVoiceSpeakerOn) NeonCyan else TextSecondaryDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Host Quick Voice Caption / Broadcast Input
                if (canManage) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = captionBroadcastDraft,
                            onValueChange = { captionBroadcastDraft = it },
                            placeholder = { Text("Speak / Broadcast live caption to class...") },
                            singleLine = true,
                            colors = AyzenixDefaults.cyberTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_room_caption_input")
                        )
                        Button(
                            onClick = {
                                val text = captionBroadcastDraft.trim()
                                if (text.isNotBlank()) {
                                    onUpdateStage(session.id, null, null, null, text, null, null)
                                    captionBroadcastDraft = ""
                                }
                            },
                            enabled = captionBroadcastDraft.isNotBlank(),
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("live_room_caption_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Broadcast voice caption", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Live Class Doubts & Chat Feed
                Surface(
                    color = CyberCard.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Live Class Chat & Doubts (${doubts.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (doubts.isEmpty()) {
                                item {
                                    Text(
                                        text = "No messages yet. Ask a live doubt or share class notes below!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            } else {
                                items(doubts, key = { it.id }) { doubt ->
                                    Surface(
                                        color = CyberObsidian,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (doubt.resolved) EmeraldAccent.copy(alpha = 0.4f) else CyberBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Solved", tint = EmeraldAccent, modifier = Modifier.size(13.dp))
                                                }
                                            }
                                            Text(
                                                text = doubt.question,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White
                                            )
                                            if (doubt.instructorReply.isNotBlank()) {
                                                Text(
                                                    text = "Mentor: ${doubt.instructorReply}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFA7F3D0)
                                                )
                                            }
                                            if (canManage) {
                                                TextButton(
                                                    onClick = { replyingDoubt = doubt },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                    modifier = Modifier.align(Alignment.End)
                                                ) {
                                                    Text(
                                                        text = if (doubt.instructorReply.isBlank()) "Reply" else "Edit Reply",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NeonCyan
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = doubtInput,
                                onValueChange = { doubtInput = it },
                                placeholder = { Text("Ask doubt in live class...") },
                                singleLine = true,
                                colors = AyzenixDefaults.cyberTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_room_doubt_input")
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
                                    .testTag("live_room_doubt_send")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send doubt", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Bottom In-App Broadcast Controls Dock
                Surface(
                    color = CyberCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canManage) {
                            IconButton(
                                onClick = {
                                    val nextCam = !session.cameraLive
                                    if (nextCam && !hasCameraPermission) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        onUpdateStage(
                                            session.id,
                                            nextCam,
                                            null,
                                            if (nextCam) LiveStageMode.STAGE else null,
                                            null,
                                            null,
                                            null
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        if (session.cameraLive) EmeraldAccent.copy(alpha = 0.2f) else CyberObsidian,
                                        CircleShape
                                    )
                                    .testTag("live_room_cam_toggle")
                            ) {
                                Icon(
                                    imageVector = if (session.cameraLive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                    contentDescription = "Toggle camera",
                                    tint = if (session.cameraLive) EmeraldAccent else TextSecondaryDark
                                )
                            }

                            IconButton(
                                onClick = { useFrontCamera = !useFrontCamera },
                                enabled = session.cameraLive,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(CyberObsidian, CircleShape)
                                    .testTag("live_room_flip_cam")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FlipCameraAndroid,
                                    contentDescription = "Flip camera",
                                    tint = if (session.cameraLive) NeonCyan else TextSecondaryDark
                                )
                            }

                            IconButton(
                                onClick = {
                                    val nextMic = !session.micLive
                                    if (nextMic && !hasMicPermission) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        onUpdateStage(session.id, null, nextMic, null, null, null, null)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        if (session.micLive) EmeraldAccent.copy(alpha = 0.2f) else CyberObsidian,
                                        CircleShape
                                    )
                                    .testTag("live_room_mic_toggle")
                            ) {
                                Icon(
                                    imageVector = if (session.micLive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = "Toggle mic",
                                    tint = if (session.micLive) EmeraldAccent else TextSecondaryDark
                                )
                            }

                            Button(
                                onClick = { onEndClass(session) },
                                enabled = !isGeneratingRecapPpt,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCrimson,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("live_room_end_class_button")
                            ) {
                                Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isGeneratingRecapPpt) "AI PPT..." else "End & AI PPT",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            val handRaised = myParticipant?.handRaised == true
                            OutlinedButton(
                                onClick = { onToggleRaiseHand(session.id, !handRaised) },
                                border = BorderStroke(
                                    1.2.dp,
                                    if (handRaised) StarAmber else NeonCyan.copy(alpha = 0.6f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("live_room_raise_hand_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PanTool,
                                    contentDescription = null,
                                    tint = if (handRaised) StarAmber else NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (handRaised) "Hand Raised (Tap Lower)" else "Raise Hand",
                                    color = if (handRaised) StarAmber else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onLeaveRoom,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCrimson.copy(alpha = 0.2f),
                                    contentColor = NeonCrimson
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("live_room_leave_dock_button")
                            ) {
                                Text("Leave", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showParticipantsSheet) {
        AlertDialog(
            onDismissRequest = { showParticipantsSheet = false },
            containerColor = CyberCard,
            title = {
                Text(
                    text = "Online in Classroom ($onlineCount)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (participants.isEmpty()) {
                        Text(
                            text = "You are live in this classroom.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(participants, key = { it.uid }) { member ->
                                Surface(
                                    color = CyberObsidian,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (member.handRaised) StarAmber else CyberBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = member.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = member.roleLabel + if (member.handRaised) " • ✋ Hand Raised" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (member.handRaised) StarAmber else NeonCyan
                                            )
                                        }
                                        if (canManage && member.handRaised) {
                                            TextButton(
                                                onClick = { onLowerStudentHand(session.id, member.uid) }
                                            ) {
                                                Text("Lower", color = EmeraldAccent, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showParticipantsSheet = false }) {
                    Text("Close", color = NeonCyan)
                }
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(doubt.question, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text("Mentor Answer") },
                        minLines = 3,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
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
