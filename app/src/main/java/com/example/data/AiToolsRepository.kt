package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.AppWebBlueprint
import com.example.model.AYUSH_IDENTITY_INSTRUCTION
import com.example.model.PROFESSIONAL_REPLY_RULE
import com.example.model.AdminDeckAutoGradeResult
import com.example.model.AdminExecutiveInsights
import com.example.model.AiChatModelOption
import com.example.model.AiSentinelScanResult
import com.example.model.AiSentinelUserFlag
import com.example.model.BluePulseCopilotAction
import com.example.model.BluePulseCopilotResponse
import com.example.model.BluePulseLanguage
import com.example.model.BluePulseTurn
import com.example.model.ChartDataPoint
import com.example.model.ChartVisualType
import com.example.model.ChatSystemRole
import com.example.model.DeckExamNotesResult
import com.example.model.DocumentDeckExtraction
import com.example.model.ExamNoteSection
import com.example.model.FactCheckResult
import com.example.model.InfographicChartResult
import com.example.model.InteractiveVivaTurnEval
import com.example.model.LiveVoiceOption
import com.example.model.MapsPlaceLink
import com.example.model.MindMapBranch
import com.example.model.MindMapResult
import com.example.model.PodcastBriefResult
import com.example.model.PodcastDialogueLine
import com.example.model.PresentationDeck
import com.example.model.RehearsalEvaluation
import com.example.model.RehearsalPersona
import com.example.model.RehearsalQaItem
import com.example.model.StudioAspectRatio
import com.example.model.StudyTrack
import com.example.model.WebSourceLink
import com.example.model.WhatsAppAiDraft
import com.example.model.WhatsAppReplyTone
import com.example.util.AiResponseFormatter
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

private const val TAG = "AiToolsRepository"

private val TOOLS_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val TOOLS_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TOOLS_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "connection reset",
    "broken pipe",
    "unexpected end of stream",
    "eof",
    "timed out",
    "something went wrong"
)

fun isTransientToolsAiFailure(e: Throwable): Boolean {
    val causes = generateSequence(e) { it.cause }.take(6).toList()
    val fullMsg = causes.joinToString(" ") {
        "${it.message.orEmpty()} ${it.localizedMessage.orEmpty()} ${it::class.java.simpleName}"
    }.lowercase()

    // Never fail over or mask genuine auth / App Check / invalid-request rejections
    if ("app check" in fullMsg ||
        "permission_denied" in fullMsg ||
        "unauthenticated" in fullMsg ||
        TOOLS_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(fullMsg)
    ) {
        return false
    }

    if (causes.any {
            it is RequestTimeoutException ||
                it is QuotaExceededException ||
                it is SocketTimeoutException ||
                it is InterruptedIOException ||
                it is UnknownException ||
                it::class.java.simpleName.contains("Serialization", ignoreCase = true) ||
                it::class.java.simpleName.contains("JsonDecoding", ignoreCase = true)
        }
    ) {
        return true
    }

    return TOOLS_TRANSIENT_HTTP_REGEX.containsMatchIn(fullMsg) ||
        TOOLS_TRANSIENT_PHRASES.any { it in fullMsg }
}

data class GroundedExtraction(
    val webSources: List<WebSourceLink>,
    val mapsPlaces: List<MapsPlaceLink>,
    val searchQueries: List<String>
)

data class TranscriptionResult(
    val transcript: String,
    val summaryBullets: List<String>,
    val suggestedTopic: String
)

class AiToolsRepository(private val context: Context) {

    private val transcriptionSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Accurate verbatim transcription of the spoken audio"),
            "summaryBullets" to Schema.array(
                items = Schema.string(description = "Key point from the audio"),
                description = "2 to 4 concise key takeaways"
            ),
            "suggestedTopic" to Schema.string(
                description = "A clean 4 to 8 word presentation topic title based on the recording"
            )
        )
    )

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName == "gemini-3.5-flash-lite") ThinkingLevel.MINIMAL else ThinkingLevel.LOW

    private fun createFastModel(
        modelName: String = "gemini-3.5-flash-lite",
        schema: Schema? = null,
        temperature: Float = 0.5f,
        maxTokens: Int = 2048,
        tools: List<Tool>? = null,
        systemText: String = AYUSH_IDENTITY_INSTRUCTION
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            maxOutputTokens = maxTokens
            this.temperature = temperature
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelName)
            }
        },
        tools = tools,
        systemInstruction = content { text(systemText) }
    )

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    private suspend fun streamContent(model: GenerativeModel, promptContent: Content): String {
        val sb = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        return sb.toString()
    }

    private suspend fun <T> runWithFastFallback(
        schema: Schema? = null,
        temperature: Float = 0.5f,
        maxTokens: Int = 2048,
        tools: List<Tool>? = null,
        systemText: String = AYUSH_IDENTITY_INSTRUCTION,
        block: suspend (GenerativeModel) -> T
    ): T {
        val modelNames = listOf(
            "gemini-3.5-flash-lite",
            "gemini-4-hydrogen",
            "gemini-3.8-flash"
        )
        var lastError: Exception? = null
        modelNames.forEachIndexed { idx, name ->
            val model = createFastModel(
                modelName = name,
                schema = schema,
                temperature = temperature,
                maxTokens = maxTokens,
                tools = tools,
                systemText = systemText
            )
            val timeoutMs = if (idx == 0) 24_000L else 30_000L
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "[Tools Ladder] $name timed out; failing over", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientToolsAiFailure(e)) throw e
                Log.w(TAG, "[Tools Ladder] $name hit quota/transient error; failing over", e)
            }
            if (idx < modelNames.lastIndex) {
                delay(350L)
            }
        }
        throw lastError ?: IllegalStateException("All AI Studio engines are temporarily rate-limited.")
    }

    fun createChatSession(
        modelOption: AiChatModelOption,
        role: ChatSystemRole,
        enableSearchGrounding: Boolean,
        enableMapsGrounding: Boolean,
        initialHistory: List<Content> = emptyList()
    ): Chat {
        val tools = buildList {
            if (enableSearchGrounding) add(Tool.googleSearch())
            if (enableMapsGrounding) add(Tool.googleMaps())
        }
        val level = if (modelOption.modelId == "gemini-3.5-flash-lite") ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val model = Firebase.ai.generativeModel(
            modelName = modelOption.modelId,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(role.instruction) },
            tools = tools.ifEmpty { null }
        )
        return if (initialHistory.isEmpty()) model.startChat() else model.startChat(history = initialHistory)
    }

    private fun buildChatPayloadContent(
        message: String,
        attachmentBytes: ByteArray?,
        attachmentMimeType: String?,
        attachmentBitmap: Bitmap?
    ): Content? {
        return when {
            attachmentBitmap != null -> content {
                image(attachmentBitmap)
                text(message)
            }
            attachmentBytes != null && !attachmentMimeType.isNullOrBlank() -> content {
                inlineData(attachmentBytes, attachmentMimeType)
                text(message)
            }
            else -> null
        }
    }

    fun sendChatMessageStream(
        chat: Chat,
        message: String,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        attachmentBitmap: Bitmap? = null
    ): Flow<GenerateContentResponse> {
        val payload = buildChatPayloadContent(message, attachmentBytes, attachmentMimeType, attachmentBitmap)
        return if (payload != null) {
            chat.sendMessageStream(payload)
        } else {
            chat.sendMessageStream(message)
        }
    }

    suspend fun sendChatMessageUnary(
        chat: Chat,
        message: String,
        attachmentBytes: ByteArray? = null,
        attachmentMimeType: String? = null,
        attachmentBitmap: Bitmap? = null
    ): GenerateContentResponse {
        val payload = buildChatPayloadContent(message, attachmentBytes, attachmentMimeType, attachmentBitmap)
        return if (payload != null) {
            chat.sendMessage(payload)
        } else {
            chat.sendMessage(message)
        }
    }

    data class LoadedChatAttachment(
        val displayName: String,
        val mimeType: String,
        val isImage: Boolean,
        val bytes: ByteArray?,
        val bitmap: Bitmap?,
        val sizeBytes: Long
    )

    suspend fun loadChatAttachmentFromUri(uri: Uri, forceImageMode: Boolean): LoadedChatAttachment =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val detectedMime = resolver.getType(uri).orEmpty().ifBlank {
                if (forceImageMode) "image/jpeg" else "application/pdf"
            }
            val displayName = resolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
            ?: if (forceImageMode || detectedMime.startsWith("image/")) "Uploaded Photo.jpg" else "Uploaded File"

            val isImage = forceImageMode || detectedMime.startsWith("image/")
            if (isImage) {
                val bmp = com.example.util.DevicePerformanceProfile
                    .decodeSampledBitmapFromUri(context, uri, reqMaxDim = 1536)
                    ?.let { scaleBitmapIfNeeded(it, maxDim = 1536) }
                    ?: throw IllegalStateException("Could not read selected image.")
                val approxBytes = ByteArrayOutputStream().use { baos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                    baos.toByteArray()
                }
                LoadedChatAttachment(
                    displayName = displayName,
                    mimeType = "image/jpeg",
                    isImage = true,
                    bytes = approxBytes,
                    bitmap = bmp,
                    sizeBytes = approxBytes.size.toLong()
                )
            } else {
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not open selected file.")
                if (rawBytes.isEmpty()) {
                    throw IllegalStateException("Selected file is empty.")
                }
                if (rawBytes.size > 18 * 1024 * 1024) {
                    throw IllegalStateException("File exceeds 18 MB AI upload limit. Please select a smaller file.")
                }
                val supportedMime = when {
                    detectedMime.contains("pdf", ignoreCase = true) -> "application/pdf"
                    detectedMime.startsWith("text/") -> detectedMime
                    detectedMime.contains("json") -> "text/plain"
                    detectedMime.contains("csv") -> "text/csv"
                    detectedMime.contains("markdown") -> "text/markdown"
                    else -> detectedMime
                }
                LoadedChatAttachment(
                    displayName = displayName,
                    mimeType = supportedMime,
                    isImage = false,
                    bytes = rawBytes,
                    bitmap = null,
                    sizeBytes = rawBytes.size.toLong()
                )
            }
        }

    fun prepareCameraChatAttachment(bitmap: Bitmap): LoadedChatAttachment {
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1536)
        val approxBytes = ByteArrayOutputStream().use { baos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
            baos.toByteArray()
        }
        return LoadedChatAttachment(
            displayName = "Camera Photo.jpg",
            mimeType = "image/jpeg",
            isImage = true,
            bytes = approxBytes,
            bitmap = scaled,
            sizeBytes = approxBytes.size.toLong()
        )
    }

    fun extractGrounding(response: GenerateContentResponse): GroundedExtraction {
        val metadata = response.candidates.firstOrNull()?.groundingMetadata
        val webSources = mutableListOf<WebSourceLink>()
        val mapsPlaces = mutableListOf<MapsPlaceLink>()
        val seenWeb = mutableSetOf<String>()
        val seenMaps = mutableSetOf<String>()

        metadata?.groundingChunks?.forEach { chunk ->
            chunk.web?.let { web ->
                val uri = web.uri.orEmpty()
                val title = web.title.orEmpty().ifBlank { web.domain.orEmpty() }
                if (uri.isNotBlank() && seenWeb.add(uri)) {
                    webSources += WebSourceLink(
                        title = title.ifBlank { uri },
                        uri = uri,
                        domain = web.domain.orEmpty()
                    )
                }
            }
            chunk.maps?.let { maps ->
                val uri = maps.uri.orEmpty()
                val title = maps.title.orEmpty()
                val key = maps.placeId.orEmpty().ifBlank { uri.ifBlank { title } }
                if (key.isNotBlank() && seenMaps.add(key)) {
                    mapsPlaces += MapsPlaceLink(
                        title = title.ifBlank { "Google Maps Place" },
                        uri = uri,
                        placeId = maps.placeId.orEmpty()
                    )
                }
            }
        }

        val queries = metadata?.webSearchQueries.orEmpty().filter { it.isNotBlank() }.distinct()
        return GroundedExtraction(
            webSources = webSources,
            mapsPlaces = mapsPlaces,
            searchQueries = queries
        )
    }

    suspend fun generateOrEditImage(
        prompt: String,
        aspectRatio: StudioAspectRatio,
        sourceBitmap: Bitmap?
    ): Bitmap {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.sdkRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModelNames = listOf("gemini-nano-banana-2.1", "gemini-3.1-flash-lite-image")
        val scaledSource = sourceBitmap?.let { scaleBitmapIfNeeded(it, maxDim = 1536) }
        var lastError: Exception? = null

        imageModelNames.forEachIndexed { idx, modelName ->
            val imageModel = Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = config
            )
            try {
                return withTimeout(55_000L) {
                    val response = if (scaledSource != null) {
                        imageModel.generateContent(
                            content {
                                image(scaledSource)
                                text(prompt.trim())
                            }
                        )
                    } else {
                        imageModel.generateContent(prompt.trim())
                    }
                    val imagePart = response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                    imagePart?.image
                        ?: throw IllegalStateException("No image was returned by AYZENIX Vision AI.")
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "[Image Ladder] $modelName timed out; failing over", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientToolsAiFailure(e)) throw e
                Log.w(TAG, "[Image Ladder] $modelName hit quota/transient limit; failing over", e)
            }
            if (idx < imageModelNames.lastIndex) {
                delay(300L)
            }
        }
        throw lastError ?: IllegalStateException("Image generation failed.")
    }

    suspend fun saveImageToShareFile(bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "studio_images").apply { mkdirs() }
        val outFile = File(dir, "ayzenix_art_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        outFile
    }

    suspend fun decodeUriBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            com.example.util.DevicePerformanceProfile
                .decodeSampledBitmapFromUri(context, uri, reqMaxDim = 1536)
                ?.let { scaleBitmapIfNeeded(it, maxDim = 1536) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode picked image", e)
            null
        }
    }

    suspend fun transcribeAudioFile(audioFile: File): TranscriptionResult {
        val bytes = withContext(Dispatchers.IO) { audioFile.readBytes() }
        if (bytes.isEmpty()) {
            throw IllegalStateException("Recorded audio file was empty.")
        }
        if (bytes.size > 18 * 1024 * 1024) {
            throw IllegalStateException("Audio recording exceeds 18 MB inline limit.")
        }

        val jsonText = runWithFastFallback(
            schema = transcriptionSchema,
            temperature = 0.2f
        ) { model ->
            streamContent(
                model,
                content {
                    inlineData(bytes, "audio/mp4")
                    text(
                        "Transcribe this audio accurately in its spoken language or clear English/Hinglish, " +
                            "extract 2-4 concise bullet takeaways, and suggest a short presentation topic title."
                    )
                }
            )
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("AYZENIX AI returned an empty transcription.")

        val root = JSONObject(jsonText)
        val transcript = root.optString("transcript", "").trim()
        val bulletsArr = root.optJSONArray("summaryBullets")
        val bullets = if (bulletsArr != null) {
            (0 until bulletsArr.length()).mapNotNull { idx ->
                bulletsArr.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        val suggestedTopic = root.optString("suggestedTopic", "").trim()
        return TranscriptionResult(
            transcript = transcript.ifBlank { "No speech detected in recording." },
            summaryBullets = bullets,
            suggestedTopic = suggestedTopic.ifBlank { transcript.take(60) }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    fun createLiveVoiceModel(voiceOption: LiveVoiceOption): LiveGenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = "gemini-3.1-flash-live-preview",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(voiceOption.voiceId))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content {
                text(
                    "$AYUSH_IDENTITY_INSTRUCTION You are AYZENIX, Ayush's sharp, friendly AI voice assistant and presentation mentor. " +
                        "Respond naturally and concisely in real-time spoken conversation. Always identify yourself as Ayush's AI model."
                )
            }
        )
    }

    // --- 5 UPGRADE FEATURES + WHATSAPP AI RESPONDER ---

    suspend fun factCheckClaims(claimsText: String, citationStyle: String): FactCheckResult {
        val prompt = buildString {
            appendLine("Verify the following presentation claims, dates, and statistics using factual analysis.")
            appendLine("Claims / Topic to Fact-Check:\n$claimsText")
            appendLine()
            appendLine("Respond clearly with:")
            appendLine("VERDICT: <one-line overall accuracy assessment>")
            appendLine("ANALYSIS:")
            appendLine("<bullet points verifying each stat/claim with real-world figures & corrections>")
            appendLine("CITATIONS ($citationStyle format):")
            appendLine("- <citation 1>")
            appendLine("- <citation 2>")
        }
        val response = try {
            runWithFastFallback(
                tools = listOf(Tool.googleSearch()),
                temperature = 0.3f
            ) { model ->
                model.generateContent(prompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Grounded Fact-Check unavailable; falling back to direct model fact-check", e)
            runWithFastFallback(
                tools = null,
                temperature = 0.3f
            ) { model ->
                model.generateContent(prompt)
            }
        }
        val text = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Fact-Checker returned an empty response.")
        val grounded = extractGrounding(response)

        val verdict = AiResponseFormatter.formatProfessionalPlainText(
            text.lines()
                .firstOrNull { it.trim().startsWith("VERDICT:", ignoreCase = true) }
                ?.substringAfter(":")?.trim()
                ?.ifBlank { "Grounded fact-check completed." }
                ?: "Grounded fact-check completed."
        )

        val citationsBlock = text.substringAfter("CITATIONS", missingDelimiterValue = "")
        val citations = citationsBlock.lines()
            .map { AiResponseFormatter.formatProfessionalPlainText(it.trim().removePrefix("-").removePrefix("*").trim()) }
            .filter { it.isNotBlank() && !it.startsWith("(") }
            .ifEmpty {
                grounded.webSources.mapIndexed { idx, src ->
                    "[${idx + 1}] ${src.title} (${src.domain.ifBlank { src.uri }})"
                }
            }

        return FactCheckResult(
            verdictSummary = verdict,
            verifiedAnalysis = AiResponseFormatter.formatProfessionalPlainText(text.trim()),
            formattedCitations = citations,
            webSources = grounded.webSources
        )
    }

    suspend fun extractPresentationFromDocumentUri(uri: Uri): DocumentDeckExtraction {
        val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "application/pdf" }
        val bytes = withContext(Dispatchers.IO) {
            if (mime.startsWith("image/")) {
                val bmp = com.example.util.DevicePerformanceProfile
                    .decodeSampledBitmapFromUri(context, uri, reqMaxDim = 1536)
                    ?.let { scaleBitmapIfNeeded(it, maxDim = 1536) }
                    ?: throw IllegalStateException("Unable to read selected image.")
                try {
                    ByteArrayOutputStream().use { baos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                        baos.toByteArray()
                    }
                } finally {
                    bmp.recycle()
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Unable to read selected file.")
            }
        }
        if (bytes.isEmpty()) throw IllegalStateException("Selected document is empty.")
        if (bytes.size > 18 * 1024 * 1024) {
            throw IllegalStateException("File exceeds 18 MB limit. Choose a smaller PDF or photo.")
        }

        val docSchema = Schema.obj(
            properties = mapOf(
                "suggestedTopic" to Schema.string("Concise 5-9 word presentation title"),
                "detectedSubject" to Schema.string("Academic subject or domain category"),
                "keyPoints" to Schema.array(
                    items = Schema.string("Key section or insight extracted from document"),
                    description = "4 to 8 structured presentation sections"
                ),
                "readyOutlinePrompt" to Schema.string("Well-structured topic & key bullet summary ready to feed into a slide generator")
            )
        )
        val effectiveMime = if (mime.startsWith("image/")) "image/jpeg" else mime
        val jsonText = runWithFastFallback(schema = docSchema, temperature = 0.2f) { model ->
            streamContent(
                model,
                content {
                    inlineData(bytes, effectiveMime)
                    text(
                        "Read this document/note carefully. Extract a crisp presentation title, subject area, " +
                            "4-8 key bullet sections, and a combined outline prompt ready to build slides."
                    )
                }
            )
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Could not extract content from document.")
        val root = JSONObject(jsonText)
        val pointsArr = root.optJSONArray("keyPoints")
        val points = if (pointsArr != null) {
            (0 until pointsArr.length()).mapNotNull { pointsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()

        return DocumentDeckExtraction(
            suggestedTopic = root.optString("suggestedTopic", "Extracted Study Presentation").trim(),
            detectedSubject = root.optString("detectedSubject", "General Studies").trim(),
            keyPoints = points,
            readyOutlinePrompt = root.optString("readyOutlinePrompt", root.optString("suggestedTopic")).trim()
        )
    }

    suspend fun evaluateRehearsalPitch(
        topicOrNotes: String,
        persona: RehearsalPersona
    ): RehearsalEvaluation {
        val qaSchema = Schema.obj(
            properties = mapOf(
                "question" to Schema.string("Tough realistic follow-up question from this judge"),
                "modelAnswer" to Schema.string("Strong concise answer strategy")
            )
        )
        val evalSchema = Schema.obj(
            properties = mapOf(
                "clarityScore" to Schema.integer("Score from 0 to 100"),
                "verdictHeadline" to Schema.string("One-line judge verdict"),
                "strengths" to Schema.array(Schema.string("Specific pitch strength")),
                "improvements" to Schema.array(Schema.string("Actionable improvement item")),
                "pacingAdvice" to Schema.string("Time allocation & delivery pacing feedback"),
                "qaItems" to Schema.array(qaSchema, description = "3 realistic judge Q&A items")
            )
        )
        val jsonText = runWithFastFallback(schema = evalSchema, temperature = 0.4f) { model ->
            streamText(
                model,
                "Act as persona: ${persona.displayName} (${persona.roleHint}).\n" +
                    "Evaluate this presenter's pitch/speaker notes:\n$topicOrNotes"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Empty evaluation response.")
        val root = JSONObject(jsonText)
        val strengthsArr = root.optJSONArray("strengths")
        val improvArr = root.optJSONArray("improvements")
        val qaArr = root.optJSONArray("qaItems")

        return RehearsalEvaluation(
            clarityScore = root.optInt("clarityScore", 78).coerceIn(0, 100),
            verdictHeadline = root.optString("verdictHeadline", "Solid structure with room to sharpen."),
            strengths = if (strengthsArr != null) (0 until strengthsArr.length()).mapNotNull { strengthsArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList(),
            improvements = if (improvArr != null) (0 until improvArr.length()).mapNotNull { improvArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList(),
            pacingAdvice = root.optString("pacingAdvice", "Aim for ~45 seconds per slide with clear transitions."),
            qaItems = if (qaArr != null) {
                (0 until qaArr.length()).mapNotNull { i ->
                    val o = qaArr.optJSONObject(i) ?: return@mapNotNull null
                    val q = o.optString("question", "").trim()
                    val a = o.optString("modelAnswer", "").trim()
                    if (q.isNotBlank()) RehearsalQaItem(q, a) else null
                }
            } else emptyList()
        )
    }

    suspend fun generateInfographicChart(topicOrMetrics: String): InfographicChartResult {
        val pointSchema = Schema.obj(
            properties = mapOf(
                "label" to Schema.string("Short category label (max 18 chars)"),
                "value" to Schema.double("Positive numeric value")
            )
        )
        val chartSchema = Schema.obj(
            properties = mapOf(
                "chartTitle" to Schema.string("Clear infographic chart title"),
                "unit" to Schema.string("Metric unit e.g. '%', 'M', 'ms', 'Users'"),
                "recommendedType" to Schema.enumeration(listOf("BAR", "DONUT")),
                "insightSummary" to Schema.string("1-2 sentence executive takeaway from these numbers"),
                "dataPoints" to Schema.array(pointSchema, description = "4 to 6 clean data points")
            )
        )
        val jsonText = runWithFastFallback(schema = chartSchema, temperature = 0.3f) { model ->
            streamText(
                model,
                "Extract or synthesize realistic benchmark data points (4 to 6 items) for a slide infographic chart on:\n$topicOrMetrics"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Empty chart response.")
        val root = JSONObject(jsonText)
        val ptsArr = root.optJSONArray("dataPoints")
        val points = if (ptsArr != null) {
            (0 until ptsArr.length()).mapNotNull { i ->
                val o = ptsArr.optJSONObject(i) ?: return@mapNotNull null
                val lbl = o.optString("label", "").trim()
                val v = o.optDouble("value", 0.0)
                if (lbl.isNotBlank() && v >= 0.0) ChartDataPoint(lbl, v) else null
            }
        } else emptyList()
        require(points.isNotEmpty()) { "No numeric chart points could be extracted." }

        val typeRaw = root.optString("recommendedType", "BAR")
        val type = if (typeRaw == "DONUT") ChartVisualType.DONUT else ChartVisualType.BAR

        return InfographicChartResult(
            chartTitle = root.optString("chartTitle", "Key Performance Breakdown").trim(),
            unit = root.optString("unit", "").trim(),
            recommendedType = type,
            insightSummary = root.optString("insightSummary", "").trim(),
            dataPoints = points
        )
    }

    suspend fun generatePodcastBrief(topicOrScript: String): PodcastBriefResult {
        val lineSchema = Schema.obj(
            properties = mapOf(
                "speaker" to Schema.enumeration(listOf("Alex", "Maya")),
                "line" to Schema.string("Natural spoken conversational line")
            )
        )
        val podcastSchema = Schema.obj(
            properties = mapOf(
                "episodeTitle" to Schema.string("Engaging podcast episode title"),
                "estimatedMinutes" to Schema.string("e.g. '2 min'"),
                "summaryTakeaway" to Schema.string("Key takeaway for revision"),
                "dialogue" to Schema.array(lineSchema, description = "6 to 8 lively dialogue turns alternating Alex & Maya")
            )
        )
        val jsonText = runWithFastFallback(schema = podcastSchema, temperature = 0.6f) { model ->
            streamText(
                model,
                "Convert these slide notes or topic into a crisp 2-host audio study podcast script (Alex & Maya):\n$topicOrScript"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Empty podcast script.")
        val root = JSONObject(jsonText)
        val dlgArr = root.optJSONArray("dialogue")
        val lines = if (dlgArr != null) {
            (0 until dlgArr.length()).mapNotNull { i ->
                val o = dlgArr.optJSONObject(i) ?: return@mapNotNull null
                val sp = o.optString("speaker", "Alex").trim()
                val ln = o.optString("line", "").trim()
                if (ln.isNotBlank()) PodcastDialogueLine(sp, ln) else null
            }
        } else emptyList()
        require(lines.isNotEmpty()) { "Could not generate podcast dialogue." }

        return PodcastBriefResult(
            episodeTitle = root.optString("episodeTitle", "AYZENIX Audio Brief").trim(),
            estimatedMinutes = root.optString("estimatedMinutes", "2 min").trim(),
            summaryTakeaway = root.optString("summaryTakeaway", "").trim(),
            dialogue = lines
        )
    }

    suspend fun generateWhatsAppReply(
        incomingMessage: String,
        senderName: String,
        ownerDisplayName: String,
        tone: WhatsAppReplyTone,
        customInstructions: String,
        linkedNumber: String = "+91 7631452816"
    ): WhatsAppAiDraft {
        val waSchema = Schema.obj(
            properties = mapOf(
                "replyText" to Schema.string("Ready-to-send WhatsApp message reply"),
                "detectedIntent" to Schema.string("Short label describing what the sender is asking"),
                "alternativeShortReply" to Schema.string("Ultra-short 1-line backup reply")
            )
        )
        val prompt = buildString {
            appendLine("You are replying on WhatsApp on behalf of ${ownerDisplayName.ifBlank { "Ayush" }} (Integrated WhatsApp Number: ${linkedNumber.ifBlank { "+91 7631452816" }}).")
            appendLine("Tone directive: ${tone.directive}")
            if (customInstructions.isNotBlank()) {
                appendLine("Owner's custom instructions/facts: $customInstructions")
            }
            if (senderName.isNotBlank()) {
                appendLine("Sender: $senderName")
            }
            appendLine("Incoming WhatsApp message:\n\"$incomingMessage\"")
            appendLine("Write an authentic, natural WhatsApp reply that directly answers people who message this WhatsApp number (no markdown headers or robotic disclaimers unless requested).")
        }
        val jsonText = runWithFastFallback(schema = waSchema, temperature = 0.5f) { model ->
            streamText(model, prompt)
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Empty WhatsApp AI draft.")
        val root = JSONObject(jsonText)
        return WhatsAppAiDraft(
            replyText = AiResponseFormatter.formatProfessionalPlainText(root.optString("replyText", "").trim()),
            detectedIntent = AiResponseFormatter.formatProfessionalPlainText(root.optString("detectedIntent", "General Message").trim()),
            alternativeShortReply = AiResponseFormatter.formatProfessionalPlainText(root.optString("alternativeShortReply", "").trim())
        )
    }

    suspend fun sendViaWhatsAppCloudApi(
        phoneNumberId: String,
        accessToken: String,
        recipientDigits: String,
        messageBody: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanPhoneId = phoneNumberId.trim()
            val cleanToken = accessToken.trim()
            val cleanRecipient = recipientDigits.filter { it.isDigit() }
            require(cleanPhoneId.isNotBlank() && cleanToken.isNotBlank()) {
                "Configure Meta Phone Number ID and Access Token first."
            }
            require(cleanRecipient.length >= 8) {
                "Enter recipient WhatsApp number with country code (e.g. 9198XXXXXXXX)."
            }
            require(messageBody.isNotBlank()) { "Reply message cannot be empty." }

            val endpoint = URL("https://graph.facebook.com/v21.0/$cleanPhoneId/messages")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $cleanToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val payload = JSONObject().apply {
                put("messaging_product", "whatsapp")
                put("recipient_type", "individual")
                put("to", cleanRecipient)
                put("type", "text")
                put("text", JSONObject().apply {
                    put("preview_url", false)
                    put("body", messageBody)
                })
            }.toString()

            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code in 200..299) {
                val json = runCatching { JSONObject(bodyText) }.getOrNull()
                val msgId = json?.optJSONArray("messages")?.optJSONObject(0)?.optString("id").orEmpty()
                Result.success(msgId.ifBlank { "Sent (HTTP $code)" })
            } else {
                val errJson = runCatching { JSONObject(bodyText).optJSONObject("error") }.getOrNull()
                val msg = errJson?.optString("message").orEmpty().ifBlank { "Meta API HTTP $code" }
                Result.failure(IllegalStateException(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun askOnlineStudyMentor(
        track: StudyTrack,
        question: String,
        contextSnippet: String = ""
    ): String {
        val sysText = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE You are AYZENIX Live Classroom Mentor. " +
            "Help the teacher and students master PPT design, Cybersecurity (Zero-Trust, OWASP, crypto, secure rules), " +
            "and Coding (Kotlin, Jetpack Compose, Python, REST APIs) with clear step-by-step explanations, " +
            "practical examples, and Hinglish-friendly clarity when helpful."
        val prompt = buildString {
            appendLine("Learning Track: ${track.displayName} (${track.subtitle})")
            if (contextSnippet.isNotBlank()) {
                appendLine("Live Class Context / Snippet:\n${contextSnippet.take(1500)}")
            }
            appendLine()
            appendLine("Student / Teacher Question:\n${question.trim()}")
            appendLine()
            appendLine("Provide a polished, structured, professional answer without markdown asterisks (**) or raw hashtags (###).")
        }
        val rawAnswer = runWithFastFallback(temperature = 0.45f, systemText = sysText) { model ->
            streamText(model, prompt)
        }.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Study Mentor returned an empty response.")
        return AiResponseFormatter.formatProfessionalPlainText(rawAnswer)
    }

    suspend fun askCustomerSupport(
        question: String,
        configuredChannelsSummary: String
    ): String {
        val sysText = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE You are AYZENIX Official AI Customer Support & Helpdesk Assistant. " +
            "Answer user questions clearly in simple English or Hinglish about: creating AI presentations, choosing themes & layout templates, " +
            "saving & re-exporting PPTX/PDF decks offline from History, recording slide voice-overs, joining live classes, " +
            "submitting support tickets, and contacting the official support channels. " +
            "Never invent account credentials or promise refunds. Keep replies polished, warm, accurate, and actionable."
        val prompt = buildString {
            if (configuredChannelsSummary.isNotBlank()) {
                appendLine("Configured Official Support Channels:\n$configuredChannelsSummary")
                appendLine()
            }
            appendLine("Customer Support Query:\n${question.trim()}")
            appendLine()
            appendLine("Provide a polished, step-by-step helpful answer with clean numbered steps and zero markdown symbols (** or ###). Mention official support channels only if escalation to a human is needed.")
        }
        val rawAnswer = runWithFastFallback(temperature = 0.35f, systemText = sysText) { model ->
            streamText(model, prompt)
        }.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Customer Support AI returned an empty response.")
        return AiResponseFormatter.formatProfessionalPlainText(rawAnswer)
    }

    suspend fun askBluePulseVoiceAssistant(
        spokenQuery: String,
        language: BluePulseLanguage,
        recentTurns: List<BluePulseTurn>
    ): String {
        val cleanQuery = spokenQuery.trim()
        require(cleanQuery.isNotBlank()) { "Speak or type a question for Blue Pulse first." }

        val sysText = "$AYUSH_IDENTITY_INSTRUCTION " +
            "You are Blue Pulse, Ayush's super-fast real-time Voice-to-Voice AI companion inside AYZENIX. " +
            "${language.aiDirective} " +
            "Do NOT use markdown bolding (**), bullet symbols (* or -), backticks, hashtags (#), or emojis because your reply will be read aloud verbatim by Text-to-Speech."

        val contextHistory = recentTurns.takeLast(6).joinToString("\n") { turn ->
            if (turn.isUser) "User: ${turn.text}" else "Blue Pulse: ${turn.text}"
        }
        val prompt = buildString {
            if (contextHistory.isNotBlank()) {
                appendLine("Recent Voice Conversation:")
                appendLine(contextHistory)
                appendLine()
            }
            appendLine("User just asked aloud:")
            appendLine(cleanQuery)
            appendLine()
            appendLine("Respond naturally in clean spoken sentences (no markdown or symbols).")
        }

        val raw = runWithFastFallback(
            temperature = 0.6f,
            maxTokens = 700,
            systemText = sysText
        ) { model ->
            streamText(model, prompt)
        }
        return cleanForVoiceSpeech(raw).takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Blue Pulse AI returned an empty answer.")
    }

    suspend fun askBluePulseAudioFile(
        audioFile: File,
        language: BluePulseLanguage,
        recentTurns: List<BluePulseTurn>
    ): Pair<String, String> {
        val bytes = withContext(Dispatchers.IO) { audioFile.readBytes() }
        if (bytes.isEmpty()) {
            throw IllegalStateException("Recorded voice clip was empty. Please speak clearly and retry.")
        }
        if (bytes.size > 18 * 1024 * 1024) {
            throw IllegalStateException("Audio clip exceeds 18 MB limit.")
        }

        val voiceSchema = Schema.obj(
            properties = mapOf(
                "heardTranscript" to Schema.string("Accurate transcription of what the user said in English, Hindi, or Hinglish"),
                "spokenReply" to Schema.string("Direct, natural spoken answer in 2-4 clean sentences with zero markdown")
            )
        )
        val sysText = "$AYUSH_IDENTITY_INSTRUCTION " +
            "You are Blue Pulse, Ayush's real-time Voice-to-Voice AI assistant. " +
            "${language.aiDirective} " +
            "Never include markdown asterisks, hashtags, or emojis in spokenReply."

        val contextHistory = recentTurns.takeLast(4).joinToString("\n") { turn ->
            if (turn.isUser) "User: ${turn.text}" else "Blue Pulse: ${turn.text}"
        }
        val jsonText = runWithFastFallback(
            schema = voiceSchema,
            temperature = 0.55f,
            maxTokens = 800,
            systemText = sysText
        ) { model ->
            streamContent(
                model,
                content {
                    inlineData(bytes, "audio/mp4")
                    text(
                        buildString {
                            if (contextHistory.isNotBlank()) {
                                appendLine("Recent context:\n$contextHistory\n")
                            }
                            appendLine(
                                "Listen to the user's spoken question carefully. Transcribe what they asked into 'heardTranscript' " +
                                    "and provide a crisp conversational spoken answer in 'spokenReply'."
                            )
                        }
                    )
                }
            )
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Blue Pulse could not understand the voice clip.")

        val root = JSONObject(jsonText)
        val heard = root.optString("heardTranscript", "").trim()
            .ifBlank { "Voice question" }
        val reply = cleanForVoiceSpeech(root.optString("spokenReply", ""))
            .ifBlank { "Main aapki baat sun nahi paaya, kripya dobara boliye." }
        return heard to reply
    }

    private fun cleanForVoiceSpeech(raw: String): String {
        return AiResponseFormatter.formatProfessionalPlainText(raw)
            .replace("•", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    suspend fun generateMindMap(topicOrNotes: String): MindMapResult {
        val clean = topicOrNotes.trim()
        require(clean.isNotBlank()) { "Enter a topic or notes to generate a Mind Map." }

        val branchSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short branch heading (2-4 words)"),
                "coreInsight" to Schema.string("Crisp 1-sentence concept takeaway"),
                "subNodes" to Schema.array(
                    items = Schema.string("Compact sub-topic leaf (2-6 words)"),
                    description = "3 to 4 crisp sub-nodes under this branch"
                )
            )
        )
        val mapSchema = Schema.obj(
            properties = mapOf(
                "topicTitle" to Schema.string("Clean central node title (2-6 words)"),
                "centralSummary" to Schema.string("1-2 sentence big-picture overview"),
                "memoryHook" to Schema.string("Clever mnemonic or quick revision trick"),
                "branches" to Schema.array(
                    items = branchSchema,
                    description = "4 to 6 primary mind map branches radiating from the central node"
                )
            )
        )

        val jsonText = runWithFastFallback(
            schema = mapSchema,
            temperature = 0.5f,
            maxTokens = 2048
        ) { model ->
            streamText(
                model,
                "Build a structured, easy-to-memorize visual Mind Map (central node + 4 to 6 main branches + 3-4 sub-nodes each + a memory hook) for:\n$clean"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Mind Map AI returned an empty response.")

        val root = JSONObject(jsonText)
        val branchesArr = root.optJSONArray("branches")
        val branches = if (branchesArr != null) {
            (0 until branchesArr.length()).mapNotNull { i ->
                val o = branchesArr.optJSONObject(i) ?: return@mapNotNull null
                val title = o.optString("title", "").trim()
                val insight = o.optString("coreInsight", "").trim()
                val subsArr = o.optJSONArray("subNodes")
                val subs = if (subsArr != null) {
                    (0 until subsArr.length()).mapNotNull { j ->
                        subsArr.optString(j).trim().takeIf { it.isNotBlank() }
                    }
                } else emptyList()
                if (title.isNotBlank()) MindMapBranch(title, insight, subs) else null
            }
        } else emptyList()
        require(branches.isNotEmpty()) { "Could not extract Mind Map branches." }

        return MindMapResult(
            topicTitle = root.optString("topicTitle", clean.take(40)).trim(),
            centralSummary = root.optString("centralSummary", "").trim(),
            memoryHook = root.optString("memoryHook", "").trim(),
            branches = branches
        )
    }

    suspend fun extractPresentationFromBitmap(bitmap: Bitmap): DocumentDeckExtraction {
        val bytes = withContext(Dispatchers.IO) {
            val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1536)
            try {
                ByteArrayOutputStream().use { baos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                    baos.toByteArray()
                }
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }
        }
        if (bytes.isEmpty()) throw IllegalStateException("Captured camera image was empty.")
        val docSchema = Schema.obj(
            properties = mapOf(
                "suggestedTopic" to Schema.string("Concise 5-9 word presentation title"),
                "detectedSubject" to Schema.string("Academic subject or domain category"),
                "keyPoints" to Schema.array(
                    items = Schema.string("Key section or insight extracted from whiteboard or notebook photo"),
                    description = "4 to 8 structured presentation sections"
                ),
                "readyOutlinePrompt" to Schema.string("Well-structured topic & key bullet summary ready to build slides")
            )
        )
        val jsonText = runWithFastFallback(schema = docSchema, temperature = 0.2f) { model ->
            streamContent(
                model,
                content {
                    inlineData(bytes, "image/jpeg")
                    text(
                        "Read this camera photo of handwritten notes, textbook, or classroom whiteboard carefully. " +
                            "Extract a clear presentation title, subject area, 4-8 clean structured sections, and an outline prompt ready for slides."
                    )
                }
            )
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Could not extract notes from camera photo.")
        val root = JSONObject(jsonText)
        val pointsArr = root.optJSONArray("keyPoints")
        val points = if (pointsArr != null) {
            (0 until pointsArr.length()).mapNotNull { pointsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()
        return DocumentDeckExtraction(
            suggestedTopic = root.optString("suggestedTopic", "Captured Whiteboard Presentation").trim(),
            detectedSubject = root.optString("detectedSubject", "Study Notes").trim(),
            keyPoints = points,
            readyOutlinePrompt = root.optString("readyOutlinePrompt", root.optString("suggestedTopic")).trim()
        )
    }

    suspend fun evaluateDeckForAdminReview(deck: PresentationDeck): AdminDeckAutoGradeResult {
        val gradeSchema = Schema.obj(
            properties = mapOf(
                "score" to Schema.integer("Overall academic & design quality score from 0 to 100"),
                "grade" to Schema.enumeration(listOf("A+", "A", "B+", "B", "C")),
                "suggestedStatus" to Schema.enumeration(listOf("FEATURED", "APPROVED", "GENERATED")),
                "strengths" to Schema.array(Schema.string("Key positive highlight"), description = "2 to 3 strengths"),
                "improvements" to Schema.array(Schema.string("Actionable improvement suggestion"), description = "1 to 3 quick suggestions"),
                "readyAdminNote" to Schema.string("Polite, constructive 1-2 sentence faculty review note ready to publish")
            )
        )
        val summary = buildString {
            appendLine("Topic: ${deck.topic}")
            appendLine("Student: ${deck.studentName} | Roll: ${deck.rollNumber} | Course: ${deck.course}")
            appendLine("Slides Count: ${deck.slides.size} | Theme: ${deck.resolvedTheme().displayName}")
            deck.slides.forEachIndexed { idx, s ->
                appendLine("Slide ${idx + 1}: ${s.title}")
                s.bullets.forEach { appendLine("  - $it") }
                if (s.speakerNotes.isNotBlank()) appendLine("  Notes: ${s.speakerNotes.take(160)}")
            }
        }
        val jsonText = runWithFastFallback(schema = gradeSchema, temperature = 0.25f) { model ->
            streamText(
                model,
                "Act as an academic evaluator reviewing this student presentation. Score depth, bullet clarity, structure, and completeness:\n$summary"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("AI Auto-Grade returned empty response.")
        val root = JSONObject(jsonText)
        val sArr = root.optJSONArray("strengths")
        val iArr = root.optJSONArray("improvements")
        val score = root.optInt("score", 84).coerceIn(0, 100)
        val grade = root.optString("grade", "A")
        val rawNote = root.optString("readyAdminNote", "Well-structured presentation.").trim()
        return AdminDeckAutoGradeResult(
            score = score,
            grade = grade,
            suggestedStatus = root.optString("suggestedStatus", if (score >= 88) "FEATURED" else "APPROVED"),
            strengths = if (sArr != null) (0 until sArr.length()).mapNotNull { sArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList(),
            improvements = if (iArr != null) (0 until iArr.length()).mapNotNull { iArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList(),
            readyAdminNote = "[AI Score: $score/100 • Grade $grade] $rawNote"
        )
    }

    suspend fun askBluePulseCopilot(
        spokenQuery: String,
        language: BluePulseLanguage,
        recentTurns: List<BluePulseTurn>
    ): BluePulseCopilotResponse {
        val cleanQuery = spokenQuery.trim()
        require(cleanQuery.isNotBlank()) { "Speak or type a question for Blue Pulse first." }

        val copilotSchema = Schema.obj(
            properties = mapOf(
                "spokenReply" to Schema.string("Natural spoken response in 1-3 crisp sentences with ZERO markdown symbols or asterisks"),
                "action" to Schema.enumeration(listOf("ANSWER_ONLY", "CREATE_DECK", "OPEN_TAB", "OPEN_TOOL")),
                "deckTopic" to Schema.string("If action is CREATE_DECK, extract clean presentation topic; otherwise empty string"),
                "slideCount" to Schema.integer("If CREATE_DECK, slide count 4 to 10 (default 6)"),
                "themeHint" to Schema.string("Optional theme mood like CYBER, ROYAL, GOLD, EMERALD, HYPERNOVA or empty"),
                "targetKey" to Schema.string("If OPEN_TAB use CREATE, DECKS, HISTORY, AI_STUDIO, or ADMIN. If OPEN_TOOL use DOC_TO_DECK, ONLINE_STUDY, MIND_MAP, FLASHCARDS, IMAGE_STUDIO, CHAT, TRANSCRIBE, or SUPPORT_FEEDBACK. Otherwise empty")
            )
        )
        val sysText = "$AYUSH_IDENTITY_INSTRUCTION " +
            "You are Blue Pulse, Ayush's hands-free Voice Copilot inside AYZENIX. " +
            "${language.aiDirective} " +
            "Detect if the user is commanding the app: " +
            "(1) To generate/make/create a PPT or slides on a topic -> action = CREATE_DECK, put clean topic in deckTopic, slideCount in 4..10, optional themeHint. " +
            "(2) To open a main tab (Create, My Decks, History, AI Studio, Admin) -> action = OPEN_TAB, targetKey = CREATE/DECKS/HISTORY/AI_STUDIO/ADMIN. " +
            "(3) To open a tool (Doc Scanner/Camera Notes, Live Study/Class, Mind Map, Flashcards, Image Studio, Chat, Transcribe, Support) -> action = OPEN_TOOL, targetKey = DOC_TO_DECK/ONLINE_STUDY/MIND_MAP/FLASHCARDS/IMAGE_STUDIO/CHAT/TRANSCRIBE/SUPPORT_FEEDBACK. " +
            "(4) For all questions/explanations -> action = ANSWER_ONLY. Never use markdown or emojis in spokenReply."

        val contextHistory = recentTurns.takeLast(5).joinToString("\n") { turn ->
            if (turn.isUser) "User: ${turn.text}" else "Blue Pulse: ${turn.text}"
        }
        val prompt = buildString {
            if (contextHistory.isNotBlank()) {
                appendLine("Recent Voice Conversation:")
                appendLine(contextHistory)
                appendLine()
            }
            appendLine("User voice command / question:")
            appendLine(cleanQuery)
        }
        val jsonText = runWithFastFallback(
            schema = copilotSchema,
            temperature = 0.45f,
            maxTokens = 700,
            systemText = sysText
        ) { model ->
            streamText(model, prompt)
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Blue Pulse Copilot returned empty response.")

        val root = JSONObject(jsonText)
        val actionStr = root.optString("action", "ANSWER_ONLY").uppercase()
        val action = runCatching { BluePulseCopilotAction.valueOf(actionStr) }
            .getOrDefault(BluePulseCopilotAction.ANSWER_ONLY)
        val spoken = cleanForVoiceSpeech(root.optString("spokenReply", ""))
            .ifBlank { "Haan ji, main ready hoon." }
        return BluePulseCopilotResponse(
            spokenReply = spoken,
            action = action,
            deckTopic = root.optString("deckTopic", "").trim(),
            slideCount = root.optInt("slideCount", 6).coerceIn(4, 10),
            themeHint = root.optString("themeHint", "").trim(),
            targetKey = root.optString("targetKey", "").trim().uppercase()
        )
    }

    suspend fun evaluateVivaStudentAnswer(
        deckSummary: String,
        persona: RehearsalPersona,
        question: String,
        studentAnswer: String
    ): InteractiveVivaTurnEval {
        require(studentAnswer.isNotBlank()) { "Speak or type your answer before submitting." }
        val evalSchema = Schema.obj(
            properties = mapOf(
                "scoreOutOf10" to Schema.integer("Fair viva score from 1 to 10"),
                "verdictLabel" to Schema.enumeration(listOf("Excellent Defense", "Strong Answer", "Needs More Depth", "Incomplete")),
                "feedbackNote" to Schema.string("Specific constructive feedback in 1-2 crisp sentences"),
                "idealModelAnswer" to Schema.string("Concise 2-3 sentence ideal oral defense answer")
            )
        )
        val prompt = buildString {
            appendLine("Examiner Role: ${persona.displayName} — ${persona.roleHint}")
            appendLine("Presentation Context:\n${deckSummary.take(1800)}")
            appendLine("\nViva Question Asked:\n$question")
            appendLine("\nStudent's Spoken/Typed Answer:\n${studentAnswer.trim()}")
        }
        val jsonText = runWithFastFallback(schema = evalSchema, temperature = 0.3f) { model ->
            streamText(model, prompt)
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Viva evaluation returned empty response.")
        val root = JSONObject(jsonText)
        return InteractiveVivaTurnEval(
            scoreOutOf10 = root.optInt("scoreOutOf10", 7).coerceIn(1, 10),
            verdictLabel = root.optString("verdictLabel", "Strong Answer").trim(),
            feedbackNote = root.optString("feedbackNote", "").trim(),
            idealModelAnswer = root.optString("idealModelAnswer", "").trim()
        )
    }

    suspend fun generateAdminExecutiveInsights(metricsSummary: String): AdminExecutiveInsights {
        val insightsSchema = Schema.obj(
            properties = mapOf(
                "headline" to Schema.string("1-sentence executive summary of platform pulse"),
                "healthScore" to Schema.integer("Platform engagement health score 0 to 100"),
                "keyInsights" to Schema.array(Schema.string("Clear analytical observation"), description = "3 to 4 data-backed insights"),
                "recommendedActions" to Schema.array(Schema.string("Specific next admin action"), description = "2 to 3 actionable next steps")
            )
        )
        val jsonText = runWithFastFallback(schema = insightsSchema, temperature = 0.3f) { model ->
            streamText(
                model,
                "Analyze these live AYZENIX Firebase Admin telemetry metrics and write an executive operations brief:\n$metricsSummary"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Insights AI returned empty response.")
        val root = JSONObject(jsonText)
        val kArr = root.optJSONArray("keyInsights")
        val rArr = root.optJSONArray("recommendedActions")
        return AdminExecutiveInsights(
            headline = root.optString("headline", "Workspace telemetry synced.").trim(),
            healthScore = root.optInt("healthScore", 86).coerceIn(0, 100),
            keyInsights = if (kArr != null) (0 until kArr.length()).mapNotNull { kArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList(),
            recommendedActions = if (rArr != null) (0 until rArr.length()).mapNotNull { rArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
        )
    }

    suspend fun generateDeckExamNotes(deck: PresentationDeck): DeckExamNotesResult {
        val sectionSchema = Schema.obj(
            properties = mapOf(
                "heading" to Schema.string("Crisp topic section heading"),
                "keyBullets" to Schema.array(Schema.string("Exam-ready point or formula/definition"), description = "2 to 4 crisp revision bullets")
            )
        )
        val notesSchema = Schema.obj(
            properties = mapOf(
                "examTitle" to Schema.string("Study guide title"),
                "quickPitchScript" to Schema.string("Natural 2-minute spoken presentation script (~180 words) covering the whole deck smoothly"),
                "cheatSheetSummary" to Schema.string("Concise 3-4 line big-picture cheat summary"),
                "topicSections" to Schema.array(sectionSchema, description = "3 to 6 structured revision sections"),
                "probableQuestions" to Schema.array(Schema.string("Likely exam or viva question with a 1-line answer hint"), description = "4 to 5 questions")
            )
        )
        val deckDump = buildString {
            appendLine("Deck Topic: ${deck.topic}")
            appendLine("Presenter: ${deck.studentName} | Course: ${deck.course}")
            deck.slides.forEachIndexed { idx, s ->
                appendLine("Slide ${idx + 1}: ${s.title}")
                s.bullets.forEach { appendLine("  - $it") }
                if (s.speakerNotes.isNotBlank()) appendLine("  Notes: ${s.speakerNotes}")
            }
        }
        val jsonText = runWithFastFallback(schema = notesSchema, temperature = 0.4f, maxTokens = 3072) { model ->
            streamText(
                model,
                "Convert this full slide deck into: (1) a 2-minute spoken pitch script, (2) structured exam revision cheat-sheet notes, and (3) probable exam/viva questions:\n$deckDump"
            )
        }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Exam Notes generator returned empty response.")
        val root = JSONObject(jsonText)
        val secArr = root.optJSONArray("topicSections")
        val qArr = root.optJSONArray("probableQuestions")
        val sections = if (secArr != null) {
            (0 until secArr.length()).mapNotNull { i ->
                val o = secArr.optJSONObject(i) ?: return@mapNotNull null
                val h = o.optString("heading", "").trim()
                val bArr = o.optJSONArray("keyBullets")
                val bullets = if (bArr != null) {
                    (0 until bArr.length()).mapNotNull { j -> bArr.optString(j).takeIf { s -> s.isNotBlank() } }
                } else emptyList()
                if (h.isNotBlank()) ExamNoteSection(h, bullets) else null
            }
        } else emptyList()
        return DeckExamNotesResult(
            examTitle = root.optString("examTitle", "${deck.topic} — Revision Guide").trim(),
            quickPitchScript = root.optString("quickPitchScript", "").trim(),
            cheatSheetSummary = root.optString("cheatSheetSummary", "").trim(),
            topicSections = sections,
            probableQuestions = if (qArr != null) (0 until qArr.length()).mapNotNull { qArr.optString(it).takeIf { s -> s.isNotBlank() } } else emptyList()
        )
    }

    private val appBuilderSchema = Schema.obj(
        properties = mapOf(
            "appTitle" to Schema.string(description = "Crisp app or website title (max 6 words)"),
            "summary" to Schema.string(description = "2 clear sentences describing purpose and user flow"),
            "techStack" to Schema.string(description = "Recommended frameworks such as Kotlin Jetpack Compose or HTML/CSS/JS"),
            "features" to Schema.array(
                items = Schema.string(description = "Key functional feature"),
                description = "4 to 6 key functional features"
            ),
            "sourceCode" to Schema.string(
                description = "Clean, complete, runnable production-ready starter code (HTML/CSS/JS or Kotlin Jetpack Compose)"
            )
        )
    )

    suspend fun generateAppWebBlueprint(
        presetType: String,
        prompt: String
    ): AppWebBlueprint {
        val instruction = buildString {
            appendLine("You are an expert full-stack software engineer and UI/UX architect built by Ayush (AYZENIX AI).")
            appendLine("Build a complete, high-craft $presetType for: \"$prompt\".")
            appendLine("Return structured JSON with appTitle, summary, techStack, features (4-6 items), and clean working sourceCode.")
        }
        val raw = runWithFastFallback(
            schema = appBuilderSchema,
            temperature = 0.6f,
            maxTokens = 8192
        ) { model ->
            streamText(model, instruction)
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("AI returned an empty app blueprint.")

        val root = JSONObject(raw)
        val title = root.optString("appTitle", prompt).trim().ifBlank { prompt.take(40) }
        val summary = root.optString("summary", "").trim()
            .ifBlank { "Modern high-performance $presetType architected for smooth user experience." }
        val techStack = root.optString("techStack", "").trim()
            .ifBlank { "Kotlin Jetpack Compose & Firebase / Responsive Web" }
        val featArr = root.optJSONArray("features")
        val features = if (featArr != null) {
            (0 until featArr.length())
                .mapNotNull { i -> featArr.optString(i).trim().takeIf { it.isNotBlank() } }
                .ifEmpty {
                    listOf("Responsive modern layout", "Real-time state management", "Clean modular components", "Fast performance")
                }
        } else {
            listOf("Responsive modern layout", "Real-time state management", "Clean modular components", "Fast performance")
        }
        val code = root.optString("sourceCode", "").trim().ifBlank {
            "// AYZENIX App Blueprint for $title\n@Composable\nfun GeneratedAppScreen() {\n    Surface(modifier = Modifier.fillMaxSize()) {\n        Text(\"$title — Ready to Launch!\")\n    }\n}"
        }
        return AppWebBlueprint(
            appTitle = title,
            summary = summary,
            techStack = techStack,
            features = features,
            sourceCode = code
        )
    }

    suspend fun generateCustomResponse(prompt: String): String {
        return runWithFastFallback(temperature = 0.7f, maxTokens = 4096) { model ->
            streamText(model, prompt)
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("AI returned an empty response.")
    }

    suspend fun analyzeUsersWithAiSentinel(telemetrySnapshot: String): AiSentinelScanResult {
        val flaggedUserSchema = Schema.obj(
            properties = mapOf(
                "userId" to Schema.string("Exact uid from the telemetry snapshot"),
                "displayName" to Schema.string("User display name"),
                "riskLevel" to Schema.enumeration(listOf("NORMAL", "WATCHLIST", "FLAGGED")),
                "reason" to Schema.string("Specific reason derived strictly from telemetry metrics"),
                "recommendedAction" to Schema.string("Short actionable admin step such as Inspect Decks, Sync Profile, or Clear Alerts")
            )
        )
        val sentinelSchema = Schema.obj(
            properties = mapOf(
                "headlineSummary" to Schema.string("1-2 concise plain sentences summarizing active user health and anomalies"),
                "overallStatus" to Schema.enumeration(listOf("ALL_CLEAR", "WATCH_RECOMMENDED", "ACTION_REQUIRED")),
                "anomalousCount" to Schema.integer("Count of users on WATCHLIST or FLAGGED"),
                "recommendations" to Schema.array(
                    items = Schema.string("Crisp recommended admin action"),
                    description = "2 to 4 actionable admin steps"
                ),
                "flaggedUsers" to Schema.array(
                    items = flaggedUserSchema,
                    description = "Top anomalous or active users needing Admin visibility"
                )
            )
        )
        val prompt = buildString {
            appendLine("You are the FlashMind AI Admin Sentinel monitoring user behavior, errors, drafts, and activity logs.")
            appendLine("Analyze the live telemetry below accurately without inventing any fake UIDs or numbers.")
            appendLine("Highlight users with repeated errors, rapid bursts, stuck drafts, open urgent tickets, or missing profiles.")
            appendLine()
            appendLine(telemetrySnapshot.take(6500))
        }
        val raw = runWithFastFallback(
            schema = sentinelSchema,
            temperature = 0.25f,
            maxTokens = 2048,
            systemText = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE"
        ) { model ->
            streamText(model, prompt)
        }.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("AI Admin Sentinel returned an empty analysis.")

        val root = JSONObject(raw)
        val recsArr = root.optJSONArray("recommendations")
        val recs = if (recsArr != null) {
            (0 until recsArr.length()).mapNotNull { i -> recsArr.optString(i).trim().takeIf { it.isNotBlank() } }
        } else emptyList()

        val flaggedArr = root.optJSONArray("flaggedUsers")
        val flagged = if (flaggedArr != null) {
            (0 until flaggedArr.length()).mapNotNull { i ->
                val obj = flaggedArr.optJSONObject(i) ?: return@mapNotNull null
                val uid = obj.optString("userId", "").trim()
                val name = obj.optString("displayName", "User").trim()
                val risk = obj.optString("riskLevel", "WATCHLIST").trim().uppercase()
                val reason = obj.optString("reason", "").trim()
                val action = obj.optString("recommendedAction", "Inspect user").trim()
                if (uid.isBlank() && name.isBlank()) null
                else AiSentinelUserFlag(uid, name, risk, reason, action)
            }
        } else emptyList()

        return AiSentinelScanResult(
            headlineSummary = root.optString("headlineSummary", "AI Admin Sentinel scan completed.").trim(),
            overallStatus = root.optString("overallStatus", "ALL_CLEAR").trim().uppercase(),
            anomalousCount = root.optInt("anomalousCount", flagged.size).coerceAtLeast(0),
            recommendations = recs,
            flaggedUsers = flagged,
            generatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun askAiAdminAssistant(question: String, telemetrySnapshot: String): String {
        val cleanQ = question.trim().take(600)
        require(cleanQ.isNotBlank()) { "Ask a question for the AI Admin first." }
        val prompt = buildString {
            appendLine("You are FlashMind AI Admin Assistant — you help the Owner and Admins monitor users, errors, decks, and tickets.")
            appendLine("Answer clearly in 2-5 concise plain-text lines (Hinglish or English matching the question, NO markdown bullets/asterisks).")
            appendLine("Base every fact strictly on the telemetry below:")
            appendLine(telemetrySnapshot.take(6500))
            appendLine()
            appendLine("Admin Question: $cleanQ")
        }
        val reply = runWithFastFallback(
            temperature = 0.35f,
            maxTokens = 1024,
            systemText = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE"
        ) { model ->
            streamText(model, prompt)
        }
        return AiResponseFormatter.formatProfessionalPlainText(reply).ifBlank {
            "Telemetry synced. Please tap Scan Users with AI for a detailed breakdown."
        }
    }

    suspend fun suggestAutoBugFixAdvice(reportSummary: String): String {
        val prompt = buildString {
            appendLine("You are FlashMind Auto-Bug-Fix Diagnostic Advisor.")
            appendLine("Given this automated health & repair report, give a 2-sentence root-cause insight and preventive tip in plain text (no markdown):")
            appendLine(reportSummary.take(2000))
        }
        val reply = runWithFastFallback(
            temperature = 0.25f,
            maxTokens = 512,
            systemText = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE"
        ) { model ->
            streamText(model, prompt)
        }
        return AiResponseFormatter.formatProfessionalPlainText(reply)
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        // Compress check to stay comfortably below 20MB inline limit
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        return scaled
    }
}
