package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.SlideItem
import com.example.model.VoiceOverSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "SlideVoiceOverManager"

data class RecordedVoiceOverClip(
    val file: File,
    val fileName: String,
    val durationMs: Long
)

data class SynthesizedAudioClip(
    val file: File,
    val fileName: String,
    val durationMs: Long
)

data class ResolvedSlideAudio(
    val file: File,
    val actualSource: VoiceOverSource,
    val durationMs: Long
)

class SlideVoiceOverManager(private val context: Context) {

    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null

    private var mediaPlayer: MediaPlayer? = null
    private var playerPrepared = false
    private var activeCompletionCallback: (() -> Unit)? = null

    private val ttsMutex = Mutex()
    private val pendingUtterances = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private var ttsEngine: TextToSpeech? = null
    private var ttsInitDeferred: CompletableDeferred<Boolean>? = null

    fun startSlideRecording(deckId: String, slideNumber: Long): File {
        stopRecordingSilently()
        stopPlayback()
        val dir = voiceOverDir(appContext, deckId).apply { mkdirs() }
        val fileName = "raw_slide_${slideNumber}_${System.currentTimeMillis()}.m4a"
        val outFile = File(dir, fileName)

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(outFile.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        recordingFile = outFile
        return outFile
    }

    suspend fun stopSlideRecording(): RecordedVoiceOverClip? = withContext(Dispatchers.IO) {
        val target = recordingFile
        recordingFile = null
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping slide MediaRecorder", e)
            runCatching { recorder?.release() }
        } finally {
            recorder = null
        }
        val valid = target?.takeIf { it.exists() && it.length() > 0L } ?: return@withContext null
        val durationMs = measureAudioDurationMs(valid).coerceAtLeast(1_000L)
        RecordedVoiceOverClip(
            file = valid,
            fileName = valid.name,
            durationMs = durationMs
        )
    }

    fun stopRecordingSilently() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        recordingFile = null
    }

    private suspend fun ensureTtsReady(): TextToSpeech = ttsMutex.withLock {
        val existing = ttsEngine
        val existingInit = ttsInitDeferred
        if (existing != null && existingInit != null && existingInit.isCompleted && existingInit.getCompleted()) {
            return existing
        }
        runCatching { existing?.shutdown() }
        val deferred = CompletableDeferred<Boolean>()
        ttsInitDeferred = deferred

        val created = withContext(Dispatchers.Main) {
            lateinit var instance: TextToSpeech
            instance = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val langRes = instance.setLanguage(Locale.US)
                    if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        instance.language = Locale.getDefault()
                    }
                    instance.setSpeechRate(1.02f)
                    instance.setPitch(1.0f)
                    deferred.complete(true)
                } else {
                    deferred.complete(false)
                }
            }
            instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(true)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(false)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(false)
                    }
                }
            })
            instance
        }
        ttsEngine = created
        val ready = withTimeout(10_000L) { deferred.await() }
        if (!ready) {
            throw IllegalStateException("Android Speech Synthesis engine is unavailable on this device.")
        }
        created
    }

    suspend fun synthesizeNarrationToWavFile(
        deckId: String,
        slideNumber: Long,
        narrationText: String
    ): SynthesizedAudioClip {
        val cleanText = narrationText.trim()
        require(cleanText.isNotBlank()) { "Narration script cannot be empty." }

        val dir = withContext(Dispatchers.IO) {
            voiceOverDir(appContext, deckId).apply { mkdirs() }
        }
        val fileName = "ai_sync_slide_${slideNumber}_${System.currentTimeMillis() % 100_000}.wav"
        val outFile = File(dir, fileName)

        val engine = ensureTtsReady()
        val utteranceId = "sync_${deckId}_${slideNumber}_${UUID.randomUUID().toString().take(8)}"
        val completion = CompletableDeferred<Boolean>()
        pendingUtterances[utteranceId] = completion

        try {
            val status = withContext(Dispatchers.Main) {
                engine.synthesizeToFile(cleanText, Bundle(), outFile, utteranceId)
            }
            if (status != TextToSpeech.SUCCESS) {
                throw IllegalStateException("Failed to enqueue audio synthesis for slide $slideNumber.")
            }
            val succeeded = withTimeout(30_000L) { completion.await() }
            if (!succeeded || !outFile.exists() || outFile.length() <= 44L) {
                throw IllegalStateException("Audio synthesis produced empty output for slide $slideNumber.")
            }
        } finally {
            pendingUtterances.remove(utteranceId)
        }

        val durationMs = withContext(Dispatchers.IO) {
            measureAudioDurationMs(outFile).coerceAtLeast(1_500L)
        }
        return SynthesizedAudioClip(
            file = outFile,
            fileName = fileName,
            durationMs = durationMs
        )
    }

    fun playAudioFile(
        file: File,
        onPreparedDurationMs: (Long) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        if (!file.exists() || file.length() == 0L) {
            onError("Audio file missing for playback.")
            return
        }
        activeCompletionCallback = onCompleted
        val player = MediaPlayer()
        mediaPlayer = player
        playerPrepared = false
        try {
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { mp ->
                playerPrepared = true
                val dur = mp.duration.toLong().coerceAtLeast(500L)
                onPreparedDurationMs(dur)
                mp.start()
            }
            player.setOnCompletionListener {
                playerPrepared = false
                activeCompletionCallback?.invoke()
            }
            player.setOnErrorListener { _, what, extra ->
                playerPrepared = false
                Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                onError("Unable to play audio clip.")
                true
            }
            player.prepareAsync()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaPlayer", e)
            stopPlayback()
            onError(e.localizedMessage ?: "Audio playback failed.")
        }
    }

    fun pausePlayback(): Boolean {
        val mp = mediaPlayer ?: return false
        return runCatching {
            if (playerPrepared && mp.isPlaying) {
                mp.pause()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun resumePlayback(): Boolean {
        val mp = mediaPlayer ?: return false
        return runCatching {
            if (playerPrepared && !mp.isPlaying) {
                mp.start()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!playerPrepared) return
        runCatching {
            val clamped = positionMs.coerceIn(0L, mp.duration.toLong().coerceAtLeast(0L)).toInt()
            mp.seekTo(clamped)
        }
    }

    fun currentPositionMs(): Long {
        val mp = mediaPlayer ?: return 0L
        if (!playerPrepared) return 0L
        return runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
    }

    fun isPlaying(): Boolean {
        val mp = mediaPlayer ?: return false
        if (!playerPrepared) return false
        return runCatching { mp.isPlaying }.getOrDefault(false)
    }

    fun stopPlayback() {
        activeCompletionCallback = null
        playerPrepared = false
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        stopRecordingSilently()
        stopPlayback()
        pendingUtterances.values.forEach { it.cancel() }
        pendingUtterances.clear()
        runCatching { ttsEngine?.stop() }
        runCatching { ttsEngine?.shutdown() }
        ttsEngine = null
        ttsInitDeferred = null
    }

    companion object {
        fun voiceOverDir(context: Context, deckId: String): File {
            return File(context.filesDir, "voiceovers/$deckId")
        }

        fun getAudioFile(context: Context, deckId: String, fileName: String): File? {
            if (deckId.isBlank() || fileName.isBlank()) return null
            val f = File(voiceOverDir(context, deckId), fileName)
            return if (f.exists() && f.length() > 0L) f else null
        }

        fun resolvePlayableAudio(
            context: Context,
            deckId: String,
            slide: SlideItem,
            preferredSource: VoiceOverSource
        ): ResolvedSlideAudio? {
            val userFile = getAudioFile(context, deckId, slide.voiceOverFileName)
            val aiFile = getAudioFile(context, deckId, slide.aiSyncedAudioFileName)
            return when (preferredSource) {
                VoiceOverSource.USER_RECORDING -> {
                    when {
                        userFile != null -> ResolvedSlideAudio(
                            file = userFile,
                            actualSource = VoiceOverSource.USER_RECORDING,
                            durationMs = slide.voiceOverDurationMs.takeIf { it > 0L } ?: measureAudioDurationMs(userFile)
                        )
                        aiFile != null -> ResolvedSlideAudio(
                            file = aiFile,
                            actualSource = VoiceOverSource.AI_SYNCED,
                            durationMs = slide.aiSyncedDurationMs.takeIf { it > 0L } ?: measureAudioDurationMs(aiFile)
                        )
                        else -> null
                    }
                }
                VoiceOverSource.AI_SYNCED -> {
                    when {
                        aiFile != null -> ResolvedSlideAudio(
                            file = aiFile,
                            actualSource = VoiceOverSource.AI_SYNCED,
                            durationMs = slide.aiSyncedDurationMs.takeIf { it > 0L } ?: measureAudioDurationMs(aiFile)
                        )
                        userFile != null -> ResolvedSlideAudio(
                            file = userFile,
                            actualSource = VoiceOverSource.USER_RECORDING,
                            durationMs = slide.voiceOverDurationMs.takeIf { it > 0L } ?: measureAudioDurationMs(userFile)
                        )
                        else -> null
                    }
                }
            }
        }

        fun deleteAudioFile(context: Context, deckId: String, fileName: String) {
            if (deckId.isBlank() || fileName.isBlank()) return
            runCatching { File(voiceOverDir(context, deckId), fileName).delete() }
        }

        fun deleteDeckAudioDir(context: Context, deckId: String) {
            if (deckId.isBlank()) return
            runCatching { voiceOverDir(context, deckId).deleteRecursively() }
        }

        fun measureAudioDurationMs(file: File): Long {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(file.absolutePath)
                val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                durStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            } catch (e: Exception) {
                Log.w(TAG, "Could not measure audio duration for ${file.name}", e)
                0L
            } finally {
                runCatching { retriever.release() }
            }
        }

        fun formatDurationMs(durationMs: Long): String {
            val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
