package com.example.ui.screens.tools

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.PodcastBriefResult
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaVioletSoft
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AudioPodcastPanel() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var topicOrNotes by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var podcast by remember { mutableStateOf<PodcastBriefResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var activeLineIndex by remember { mutableIntStateOf(-1) }

    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val idx = utteranceId?.removePrefix("line_")?.toIntOrNull() ?: -1
                activeLineIndex = idx
                isPlaying = true
            }

            override fun onDone(utteranceId: String?) {
                val total = podcast?.dialogue?.size ?: 0
                val idx = utteranceId?.removePrefix("line_")?.toIntOrNull() ?: -1
                if (idx >= total - 1) {
                    isPlaying = false
                    activeLineIndex = -1
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isPlaying = false
                activeLineIndex = -1
            }
        })
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    fun playAllLines(brief: PodcastBriefResult) {
        if (!ttsReady) {
            errorMessage = "Device speech synthesizer is still warming up."
            return
        }
        tts.stop()
        isPlaying = true
        brief.dialogue.forEachIndexed { idx, line ->
            val pitch = if (line.speaker.equals("Maya", ignoreCase = true)) 1.12f else 0.92f
            tts.setPitch(pitch)
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(line.line, mode, null, "line_$idx")
        }
    }

    fun stopPlayback() {
        tts.stop()
        isPlaying = false
        activeLineIndex = -1
    }

    fun generatePodcast() {
        val clean = topicOrNotes.trim()
        if (clean.isBlank()) {
            errorMessage = "Enter your presentation topic or speaker notes to turn into an audio brief."
            return
        }
        stopPlayback()
        isGenerating = true
        errorMessage = null
        copiedNotice = false
        scope.launch {
            try {
                podcast = repository.generatePodcastBrief(clean)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Podcast generation timed out after 60s."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to build audio podcast.")
            } finally {
                isGenerating = false
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.6f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Speaker Script to Audio Podcast",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Turn dry presentation notes into an engaging 2-host audio revision podcast (Alex & Maya) with live voice playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    OutlinedTextField(
                        value = topicOrNotes,
                        onValueChange = { topicOrNotes = it },
                        label = { Text("Topic or Slide Speaker Script *") },
                        placeholder = { Text("e.g., How Retrieval-Augmented Generation (RAG) reduces LLM hallucinations...") },
                        minLines = 3,
                        maxLines = 5,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("podcast_topic_input")
                    )
                    Button(
                        onClick = ::generatePodcast,
                        enabled = !isGenerating && topicOrNotes.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_podcast_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Writing Audio Script...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate 2-Host Audio Brief", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        errorMessage?.let { err ->
            item {
                AyzenixQuotaErrorBanner(
                    message = err,
                    onDismiss = { errorMessage = null }
                )
            }
        }

        podcast?.let { brief ->
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(20.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${brief.estimatedMinutes} AUDIO BRIEF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = brief.episodeTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    val fullScript = buildString {
                                        appendLine(brief.episodeTitle)
                                        appendLine()
                                        brief.dialogue.forEach { appendLine("${it.speaker}: ${it.line}") }
                                    }
                                    clipboard.setText(AnnotatedString(fullScript))
                                    copiedNotice = true
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy podcast script", tint = NeonCyan)
                            }
                        }

                        if (copiedNotice) {
                            Text("Podcast script copied!", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                        }
                        if (brief.summaryTakeaway.isNotBlank()) {
                            Text(brief.summaryTakeaway, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { if (isPlaying) stopPlayback() else playAllLines(brief) },
                                colors = if (isPlaying) AyzenixDefaults.crimsonCtaColors() else AyzenixDefaults.primaryCtaColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("play_podcast_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPlaying) "Stop Audio Playback" else "Listen to Podcast Now",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(brief.dialogue) { idx, line ->
                val isMaya = line.speaker.equals("Maya", ignoreCase = true)
                val isSpeakingThis = isPlaying && activeLineIndex == idx
                Surface(
                    color = if (isSpeakingThis) PlasmaVioletSoft else CyberVoid,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSpeakingThis) 1.5.dp else 1.dp,
                        color = if (isSpeakingThis) NeonCyan else CyberBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = line.speaker,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isMaya) NeonCrimson else NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = line.line,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
