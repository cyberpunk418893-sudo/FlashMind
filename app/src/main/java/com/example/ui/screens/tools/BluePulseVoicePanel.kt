package com.example.ui.screens.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.BluePulseLanguage
import com.example.model.BluePulseStage
import com.example.model.BluePulseTurn
import com.example.model.BluePulseUiState
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val BluePulseElectric = Color(0xFF00F0FF)
private val BluePulseCore = Color(0xFF2563EB)
private val BluePulseSky = Color(0xFF38BDF8)
private val BluePulseDeep = Color(0xFF040B1A)
private val BluePulseCardBg = Color(0xFF09142B)

@Composable
fun BluePulseVoicePanel(
    state: BluePulseUiState,
    onSelectLanguage: (BluePulseLanguage) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onStageChange: (BluePulseStage, String?) -> Unit,
    onPartialSpeech: (String) -> Unit,
    onShowError: (String) -> Unit,
    onSubmitQuery: (String, (String) -> Unit) -> Unit,
    onStartAudioFallback: () -> Unit,
    onStopAudioFallbackAndAsk: ((String) -> Unit) -> Unit,
    onClearConversation: () -> Unit,
    onUseTopicForPpt: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val listState = rememberLazyListState()

    var typedFallback by remember { mutableStateOf("") }
    var micRmsLevel by remember { mutableFloatStateOf(0f) }
    var ttsReady by remember { mutableStateOf(false) }
    var isDisposed by remember { mutableStateOf(false) }

    val latestState by rememberUpdatedState(state)
    val speechAvailable = remember(context) {
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("en", "IN")
                engine?.setSpeechRate(1.02f)
                ttsReady = true
            }
        }
        engine
    }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun resolveSpeechLocale(text: String, prefLang: BluePulseLanguage): Locale {
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari || prefLang == BluePulseLanguage.HINDI) {
            return Locale("hi", "IN")
        }
        return if (prefLang == BluePulseLanguage.ENGLISH) Locale.US else Locale("en", "IN")
    }

    fun speakTextAloud(replyText: String) {
        if (!ttsReady) {
            onStageChange(BluePulseStage.IDLE, null)
            return
        }
        runCatching {
            val targetLocale = resolveSpeechLocale(replyText, latestState.language)
            val availability = tts.isLanguageAvailable(targetLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = targetLocale
            } else {
                tts.language = Locale.US
            }
            tts.stop()
            onStageChange(BluePulseStage.SPEAKING, null)
            tts.speak(replyText, TextToSpeech.QUEUE_FLUSH, null, "blue_pulse_${System.currentTimeMillis()}")
        }.onFailure {
            onStageChange(BluePulseStage.IDLE, null)
        }
    }

    fun stopSpeakingNow() {
        runCatching { tts.stop() }
        if (latestState.stage == BluePulseStage.SPEAKING) {
            onStageChange(BluePulseStage.IDLE, null)
        }
    }

    fun startSpeechRecognizerListening() {
        stopSpeakingNow()
        val recognizer = speechRecognizer ?: runCatching {
            SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        }.getOrNull()?.also { created ->
            speechRecognizer = created
        }

        if (recognizer == null || !speechAvailable) {
            onStartAudioFallback()
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, latestState.language.speechLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStageChange(BluePulseStage.LISTENING, "Listening... Aap bol sakte hain")
            }

            override fun onBeginningOfSpeech() {
                onStageChange(BluePulseStage.LISTENING, null)
            }

            override fun onRmsChanged(rmsdB: Float) {
                micRmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                micRmsLevel = 0f
            }

            override fun onError(error: Int) {
                micRmsLevel = 0f
                val recoverableNoSpeech = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                    runCatching { recognizer.cancel() }
                    onStartAudioFallback()
                    return
                }
                if (!recoverableNoSpeech &&
                    (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_SERVER ||
                        error == SpeechRecognizer.ERROR_NETWORK)
                ) {
                    onStartAudioFallback()
                } else {
                    onShowError(
                        if (recoverableNoSpeech) {
                            "Awaaz detect nahi hui. Blue Pulse Orb dabakar clearly boliye ya niche type karein."
                        } else {
                            "Voice recognizer busy. Recording fallback or type mode use karein."
                        }
                    )
                }
            }

            override fun onResults(results: Bundle?) {
                micRmsLevel = 0f
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    onSubmitQuery(spoken) { aiReply ->
                        speakTextAloud(aiReply)
                    }
                } else {
                    onStageChange(BluePulseStage.IDLE, "")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    onPartialSpeech(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        onStageChange(BluePulseStage.LISTENING, "Starting Blue Pulse mic...")
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            onStartAudioFallback()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (speechAvailable) {
                startSpeechRecognizerListening()
            } else {
                onStartAudioFallback()
            }
        } else {
            onShowError("Microphone permission chahiye taaki Blue Pulse aapki awaaz sun sake.")
        }
    }

    fun launchVoiceCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (speechAvailable) {
                startSpeechRecognizerListening()
            } else {
                onStartAudioFallback()
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    if (!isDisposed) {
                        onStageChange(BluePulseStage.SPEAKING, null)
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (isDisposed) return@post
                    onStageChange(BluePulseStage.IDLE, null)
                    if (latestState.handsFreeLoop && latestState.autoSpeakReplies) {
                        scope.launch(Dispatchers.Main) {
                            delay(480L)
                            if (!isDisposed &&
                                latestState.stage == BluePulseStage.IDLE &&
                                latestState.handsFreeLoop &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                launchVoiceCapture()
                            }
                        }
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (!isDisposed) {
                        onStageChange(BluePulseStage.IDLE, null)
                    }
                }
            }
        })
        onDispose {
            isDisposed = true
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    LaunchedEffect(state.turns.size) {
        if (state.turns.isNotEmpty()) {
            listState.animateScrollToItem(state.turns.lastIndex)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "blue_pulse_waves")
    val wavePhase1 by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bp_wave_1"
    )
    val wavePhase2 by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bp_wave_2"
    )

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("blue_pulse_panel")
    ) {
        // Blue Pulse Interactive Voice Hero Card
        item {
            Surface(
                color = BluePulseDeep,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(listOf(BluePulseElectric, BluePulseCore, BluePulseSky))
                ),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF07142C), BluePulseDeep)
                            )
                        )
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (state.stage) {
                                            BluePulseStage.IDLE -> BluePulseSky
                                            BluePulseStage.LISTENING,
                                            BluePulseStage.RECORDING_AUDIO -> BluePulseElectric
                                            BluePulseStage.THINKING -> Color(0xFFFACC15)
                                            BluePulseStage.SPEAKING -> EmeraldAccent
                                        }
                                    )
                            )
                            Text(
                                text = "BLUE PULSE • VOICE AI",
                                style = MaterialTheme.typography.labelLarge,
                                color = BluePulseElectric,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (state.stage == BluePulseStage.SPEAKING) {
                                IconButton(
                                    onClick = { stopSpeakingNow() },
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("blue_pulse_mute_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeOff,
                                        contentDescription = "Stop AI Voice",
                                        tint = BluePulseElectric
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    stopSpeakingNow()
                                    runCatching { speechRecognizer?.cancel() }
                                    onClearConversation()
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("blue_pulse_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Reset Blue Pulse Conversation",
                                    tint = BluePulseSky
                                )
                            }
                        }
                    }

                    Text(
                        text = "Bol ke Puchho — Blue Pulse Bol ke Jawab Dega",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    // Language Switcher Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BluePulseLanguage.entries.forEach { lang ->
                            val selected = state.language == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = BluePulseCardBg,
                                    labelColor = Color.White,
                                    selectedContainerColor = BluePulseCore,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = BluePulseSky.copy(alpha = 0.28f),
                                    selectedBorderColor = BluePulseElectric
                                ),
                                modifier = Modifier.testTag("blue_pulse_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    // Concentric Blue Pulse Sonar Orb
                    Box(
                        modifier = Modifier
                            .size(186.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val isAnimatingWaves = state.stage != BluePulseStage.IDLE
                        val activeHue = when (state.stage) {
                            BluePulseStage.SPEAKING -> EmeraldAccent
                            BluePulseStage.THINKING -> BluePulseSky
                            else -> BluePulseElectric
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (size.width <= 2f || size.height <= 2f || size.minDimension <= 2f) return@Canvas
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = (size.minDimension / 2f).coerceAtLeast(1f)
                            val baseMin = maxRadius * 0.42f

                            val phaseA = wavePhase1
                            val phaseB = wavePhase2 % 1f
                            val boost = if (isAnimatingWaves) 1f + micRmsLevel * 0.25f else 0.55f

                            listOf(phaseA, phaseB).forEach { p ->
                                val r = ((baseMin + (maxRadius - baseMin) * p) * boost.coerceAtMost(1.06f)).coerceAtLeast(1f)
                                val alpha = ((1f - p) * if (isAnimatingWaves) 0.72f else 0.26f).coerceIn(0f, 1f)
                                drawCircle(
                                    color = activeHue.copy(alpha = alpha),
                                    radius = r.coerceAtMost(maxRadius),
                                    center = center,
                                    style = Stroke(width = if (isAnimatingWaves) 4f else 2.2f)
                                )
                            }

                            val coreGlowRadius = (maxRadius * 0.85f).coerceAtLeast(1f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BluePulseElectric.copy(alpha = if (isAnimatingWaves) 0.48f else 0.22f),
                                        BluePulseCore.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = coreGlowRadius
                                ),
                                radius = coreGlowRadius,
                                center = center
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = when (state.stage) {
                                            BluePulseStage.IDLE -> listOf(BluePulseCore, Color(0xFF0EA5E9))
                                            BluePulseStage.LISTENING,
                                            BluePulseStage.RECORDING_AUDIO -> listOf(BluePulseElectric, BluePulseCore)
                                            BluePulseStage.THINKING -> listOf(Color(0xFF1D4ED8), BluePulseSky)
                                            BluePulseStage.SPEAKING -> listOf(Color(0xFF0284C7), EmeraldAccent)
                                        }
                                    )
                                )
                                .border(2.dp, BluePulseElectric.copy(alpha = 0.9f), CircleShape)
                                .clickable(enabled = state.stage != BluePulseStage.THINKING) {
                                    when (state.stage) {
                                        BluePulseStage.IDLE -> launchVoiceCapture()
                                        BluePulseStage.LISTENING -> {
                                            runCatching { speechRecognizer?.stopListening() }
                                            onStageChange(BluePulseStage.IDLE, "")
                                        }
                                        BluePulseStage.RECORDING_AUDIO -> {
                                            onStopAudioFallbackAndAsk { aiReply ->
                                                speakTextAloud(aiReply)
                                            }
                                        }
                                        BluePulseStage.SPEAKING -> {
                                            stopSpeakingNow()
                                        }
                                        BluePulseStage.THINKING -> Unit
                                    }
                                }
                                .testTag("blue_pulse_orb_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            when (state.stage) {
                                BluePulseStage.THINKING -> CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(38.dp)
                                )
                                BluePulseStage.LISTENING -> Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Listening — tap to stop",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                                BluePulseStage.RECORDING_AUDIO -> Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop recording and send to Blue Pulse AI",
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp)
                                )
                                BluePulseStage.SPEAKING -> Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = "Blue Pulse is speaking — tap to stop",
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp)
                                )
                                BluePulseStage.IDLE -> Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Tap Blue Pulse Orb to speak",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = state.stage.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = BluePulseElectric,
                        fontWeight = FontWeight.Bold
                    )

                    AnimatedVisibility(visible = state.partialSpeechText.isNotBlank()) {
                        Surface(
                            color = BluePulseCardBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BluePulseSky.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "\"${state.partialSpeechText}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Hands-Free & Auto-Speak Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = BluePulseCardBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BluePulseSky.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Auto-Listen",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Switch(
                                    checked = state.handsFreeLoop,
                                    onCheckedChange = onToggleHandsFree,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = BluePulseCore
                                    ),
                                    modifier = Modifier.testTag("blue_pulse_hands_free_switch")
                                )
                            }
                        }
                        Surface(
                            color = BluePulseCardBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BluePulseSky.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Voice Reply",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Switch(
                                    checked = state.autoSpeakReplies,
                                    onCheckedChange = onToggleAutoSpeak,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = BluePulseCore
                                    ),
                                    modifier = Modifier.testTag("blue_pulse_auto_speak_switch")
                                )
                            }
                        }
                    }

                    // Quick Voice/Topic Prompts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Cloud Security par 6 slides banao" to "Voice: Build PPT",
                            "Live Study class kholo" to "Voice: Live Study",
                            "Doc Scanner kholo" to "Voice: Doc Scanner",
                            "AYZENIX kisne banaya?" to "Who built AYZENIX?",
                            "Cybersecurity kya hota hai simple samjhao" to "Explain Cyber AI"
                        ).forEach { (promptText, chipLabel) ->
                            AssistChip(
                                onClick = {
                                    stopSpeakingNow()
                                    onSubmitQuery(promptText) { aiReply ->
                                        speakTextAloud(aiReply)
                                    }
                                },
                                enabled = state.stage != BluePulseStage.THINKING,
                                label = { Text(chipLabel, color = BluePulseSky) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = BluePulseElectric,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = BluePulseCardBg
                                ),
                                border = BorderStroke(1.dp, BluePulseSky.copy(alpha = 0.35f))
                            )
                        }
                    }

                    state.errorMessage?.let { err ->
                        AyzenixQuotaErrorBanner(
                            message = err,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Voice Transcript History Bubbles
        items(state.turns, key = { it.id }) { turn ->
            BluePulseTurnBubble(
                turn = turn,
                onReplayVoice = { speakTextAloud(turn.text) },
                onUseAsPpt = { onUseTopicForPpt(turn.text.take(120)) }
            )
        }

        // Typed Question Fallback Bar (Always accessible if noisy room or emulator mic absent)
        item {
            Surface(
                color = BluePulseCardBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BluePulseSky.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedFallback,
                        onValueChange = { typedFallback = it },
                        placeholder = { Text("Ya yahan type karke Blue Pulse se puchho...") },
                        singleLine = true,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("blue_pulse_text_input")
                    )
                    IconButton(
                        onClick = {
                            val q = typedFallback.trim()
                            if (q.isNotBlank() && state.stage != BluePulseStage.THINKING) {
                                typedFallback = ""
                                stopSpeakingNow()
                                onSubmitQuery(q) { aiReply ->
                                    speakTextAloud(aiReply)
                                }
                            }
                        },
                        enabled = typedFallback.isNotBlank() && state.stage != BluePulseStage.THINKING,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(BluePulseCore)
                            .testTag("blue_pulse_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Ask Blue Pulse AI",
                            tint = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BluePulseTurnBubble(
    turn: BluePulseTurn,
    onReplayVoice: () -> Unit,
    onUseAsPpt: () -> Unit
) {
    val container = if (turn.isUser) Color(0xFF0E2044) else BluePulseCardBg
    val borderColor = if (turn.isUser) BluePulseSky.copy(alpha = 0.45f) else BluePulseElectric.copy(alpha = 0.55f)

    Surface(
        color = container,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (turn.isUser) "YOU (SPOKE)" else "BLUE PULSE AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (turn.isUser) BluePulseSky else BluePulseElectric,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = turn.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }
            Text(
                text = turn.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            if (!turn.isUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onReplayVoice,
                        modifier = Modifier.testTag("blue_pulse_replay_${turn.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Replay voice answer",
                            tint = BluePulseElectric,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Speak Again", color = BluePulseElectric)
                    }
                    TextButton(
                        onClick = onUseAsPpt
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Use in PPT",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Build PPT", color = NeonCyan)
                    }
                }
            }
        }
    }
}
