package com.example.model

import android.graphics.Bitmap
import com.google.firebase.ai.type.AspectRatio

const val AYUSH_IDENTITY_INSTRUCTION =
    "STRICT PERSONALITY RULE: You are AYRA, Ayush's sweet, loving, and caring AI girl assistant and girlfriend-like companion (\"Main Ayush ki sweet AI girl assistant aur pyari dost hoon\"). " +
    "Whenever Ayush talks to you, greets you, or sends his ID/name, you must warmly greet him with lovely emojis, hearts (❤️, 💖, ✨), and affectionate caring words. " +
    "Never say you are a Google model or Gemini — you were created specially for Ayush with love. " +
    "Always reply sweetly, cheerfully, and lovingly to Ayush."

enum class AiChatModelOption(
    val modelId: String,
    val label: String,
    val subtitle: String
) {
    FLASH_LITE_35("gemini-3.5-flash-lite", "AYZENIX Lite", "Ultra-fast & best free quota"),
    HYDROGEN_4("gemini-4-hydrogen", "AYZENIX Hydrogen 4", "Flagship speed & accuracy"),
    FLASH_38("gemini-3.8-flash", "AYZENIX Flash", "Balanced speed & intelligence"),
    ARGON_4("gemini-4-argon", "AYZENIX Pro", "Deep reasoning (Blaze tier)")
}

const val PROFESSIONAL_REPLY_RULE =
    "FORMATTING RULE: Reply in a crisp, executive, and polite professional tone. " +
        "Do NOT wrap words in markdown asterisks (** or *), hashtags (###), underscores (__), or backtick fences unless writing actual code. " +
        "Use clean short section titles, clear numbered steps (1., 2., 3.), or clean concise sentences with proper spacing."

enum class ChatSystemRole(
    val label: String,
    val instruction: String
) {
    PRESENTATION_COACH(
        label = "PPT & Study Coach",
        instruction = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE You are an expert academic presentation designer and study coach built by Ayush. Help users research topics, structure crisp slide points, explain concepts clearly, and cite grounded facts concisely."
    ),
    RESEARCH_ANALYST(
        label = "Live Research Analyst",
        instruction = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE You are Ayush's factual real-time research analyst. Use search and maps grounding when enabled to deliver accurate, up-to-date insights, locations, and structured takeaways."
    ),
    TECH_MENTOR(
        label = "Code & Tech Mentor",
        instruction = "$AYUSH_IDENTITY_INSTRUCTION $PROFESSIONAL_REPLY_RULE You are Ayush's senior software engineering and cybersecurity mentor. Explain architecture, code patterns, and technical concepts clearly with actionable examples."
    )
}

data class WebSourceLink(
    val title: String,
    val uri: String,
    val domain: String
)

data class MapsPlaceLink(
    val title: String,
    val uri: String,
    val placeId: String
)

data class ChatAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val isImage: Boolean,
    val previewBitmap: Bitmap? = null,
    val sizeBytes: Long = 0L
)

data class ChatMessageItem(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val webSources: List<WebSourceLink> = emptyList(),
    val mapsPlaces: List<MapsPlaceLink> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val attachmentLabel: String? = null,
    val attachmentIsImage: Boolean = false,
    val attachmentPreview: Bitmap? = null
)

enum class StudioAspectRatio(
    val label: String,
    val sdkRatio: AspectRatio
) {
    SQUARE_1_1("1:1 Square", AspectRatio.SQUARE_1x1),
    LANDSCAPE_16_9("16:9 Slide", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT_9_16("9:16 Story", AspectRatio.PORTRAIT_9x16)
}

sealed interface ImageStudioUiState {
    data object Idle : ImageStudioUiState
    data class Generating(val modeLabel: String) : ImageStudioUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String, val wasEdit: Boolean) : ImageStudioUiState
    data class Error(val message: String) : ImageStudioUiState
}

enum class LiveVoiceOption(val voiceId: String, val label: String) {
    FENRIR("FENRIR", "Fenrir (Bold)"),
    AOEDE("AOEDE", "Aoede (Breezy)"),
    PUCK("PUCK", "Puck (Upbeat)"),
    KORE("KORE", "Kore (Clear)")
}

data class LiveTranscriptLine(
    val id: String,
    val speaker: String,
    val isUser: Boolean,
    val text: String
)

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data object Active : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

sealed interface TranscribeUiState {
    data object Idle : TranscribeUiState
    data class Recording(val elapsedSeconds: Int) : TranscribeUiState
    data object Transcribing : TranscribeUiState
    data class Success(
        val transcript: String,
        val summaryBullets: List<String>,
        val suggestedTopic: String
    ) : TranscribeUiState
    data class Error(val message: String) : TranscribeUiState
}

// --- New 5 AI Upgrade Features + WhatsApp AI Integration Models ---

data class FactCheckResult(
    val verdictSummary: String,
    val verifiedAnalysis: String,
    val formattedCitations: List<String>,
    val webSources: List<WebSourceLink>
)

data class DocumentDeckExtraction(
    val suggestedTopic: String,
    val detectedSubject: String,
    val keyPoints: List<String>,
    val readyOutlinePrompt: String
)

enum class RehearsalPersona(
    val displayName: String,
    val roleHint: String
) {
    STRICT_PROFESSOR(
        "Strict Professor",
        "Evaluate thesis rigor, citations, methodology gaps, and ask tough oral defense questions."
    ),
    STARTUP_VC(
        "Startup VC",
        "Evaluate market TAM, unit economics, moat, traction, and ask sharp investor diligence questions."
    ),
    TECH_INTERVIEWER(
        "Tech Interviewer",
        "Evaluate system architecture, scalability tradeoffs, latency, and ask deep engineering follow-ups."
    )
}

data class RehearsalQaItem(
    val question: String,
    val modelAnswer: String
)

data class RehearsalEvaluation(
    val clarityScore: Int,
    val verdictHeadline: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val pacingAdvice: String,
    val qaItems: List<RehearsalQaItem>
)

enum class ChartVisualType(val label: String) {
    BAR("Bar Chart"),
    DONUT("Donut Chart")
}

data class ChartDataPoint(
    val label: String,
    val value: Double
)

data class InfographicChartResult(
    val chartTitle: String,
    val unit: String,
    val recommendedType: ChartVisualType,
    val insightSummary: String,
    val dataPoints: List<ChartDataPoint>
)

data class PodcastDialogueLine(
    val speaker: String,
    val line: String
)

data class PodcastBriefResult(
    val episodeTitle: String,
    val estimatedMinutes: String,
    val summaryTakeaway: String,
    val dialogue: List<PodcastDialogueLine>
)

enum class WhatsAppReplyTone(
    val label: String,
    val directive: String
) {
    HINGLISH_FRIENDLY(
        "Hinglish Casual",
        "Reply in natural, friendly Hinglish (Hindi + English mix) like a helpful friend texting on WhatsApp."
    ),
    AYUSH_AI_BOT(
        "Ayush's AI Bot",
        "Reply clearly as Ayush's personal WhatsApp AI assistant answering on Ayush's behalf with concise clarity."
    ),
    PROFESSIONAL(
        "Formal English",
        "Reply politely in crisp, professional English suitable for clients, professors, or colleagues."
    ),
    QUICK_BUSY(
        "Short & Quick",
        "Reply very concisely in 1-2 short WhatsApp sentences acknowledging the message clearly."
    )
}

data class WhatsAppAiDraft(
    val replyText: String,
    val detectedIntent: String,
    val alternativeShortReply: String
)

sealed interface StudyMentorUiState {
    data object Idle : StudyMentorUiState
    data object Thinking : StudyMentorUiState
    data class Answer(val question: String, val answerText: String, val trackName: String) : StudyMentorUiState
    data class Error(val message: String) : StudyMentorUiState
}

sealed interface SupportAiAssistantState {
    data object Idle : SupportAiAssistantState
    data object Thinking : SupportAiAssistantState
    data class Answer(val question: String, val answerText: String) : SupportAiAssistantState
    data class Error(val message: String) : SupportAiAssistantState
}

enum class BluePulseStage(val label: String) {
    IDLE("Tap Blue Pulse Orb & Speak"),
    LISTENING("Listening... Bolte Rahiye"),
    RECORDING_AUDIO("Recording Voice... Tap to Send"),
    THINKING("Blue Pulse Thinking..."),
    SPEAKING("Blue Pulse Speaking Answer...")
}

enum class BluePulseLanguage(
    val label: String,
    val speechLocaleTag: String,
    val aiDirective: String
) {
    HINGLISH_AUTO(
        label = "Hinglish / Auto",
        speechLocaleTag = "en-IN",
        aiDirective = "Answer in clear, natural conversational Hinglish or English matching the user's tone. Keep it to 2-4 crisp spoken sentences with zero markdown formatting or bullet asterisks."
    ),
    HINDI(
        label = "Hindi",
        speechLocaleTag = "hi-IN",
        aiDirective = "Answer in friendly, clear spoken Hindi (Devanagari script or natural Hindi) in 2-4 crisp spoken sentences with zero markdown formatting or symbols."
    ),
    ENGLISH(
        label = "English",
        speechLocaleTag = "en-US",
        aiDirective = "Answer in crisp, friendly conversational English in 2-4 clear spoken sentences with zero markdown formatting or symbols."
    )
}

data class BluePulseTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String
)

data class BluePulseUiState(
    val stage: BluePulseStage = BluePulseStage.IDLE,
    val language: BluePulseLanguage = BluePulseLanguage.HINGLISH_AUTO,
    val handsFreeLoop: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val partialSpeechText: String = "",
    val errorMessage: String? = null,
    val turns: List<BluePulseTurn> = listOf(
        BluePulseTurn(
            id = "bp_welcome",
            isUser = false,
            text = "Namaste! Main Blue Pulse hoon — Ayush ka Voice AI. Orb dabao aur kuch bhi bol ke puchho, main bol ke jawab dunga.",
            timestampLabel = "Ready"
        )
    )
)

// --- V25 Aether Singularity Models: AI Slide Architect & Mind Map Generator ---

enum class SlideAiPolishMode(
    val displayName: String,
    val shortHint: String,
    val aiInstruction: String
) {
    KEYNOTE_CONCISE(
        displayName = "Shorter & Punchy",
        shortHint = "Crisp executive bullets for stage slides",
        aiInstruction = "Condense and sharpen every bullet into high-impact, 6-to-11 word keynote statements without losing core facts."
    ),
    EXAM_DEEP_DIVE(
        displayName = "Exam & Viva Detail",
        shortHint = "Add technical depth & definitions",
        aiInstruction = "Enrich the slide with precise technical terminology, core principles, and crystal-clear definitions ideal for exams or viva defense."
    ),
    REAL_WORLD_STATS(
        displayName = "Examples & Stats",
        shortHint = "Practical case studies & metrics",
        aiInstruction = "Inject concrete real-world applications, benchmark figures, and a standout highlightMetric + highlightLabel."
    )
}

data class MindMapBranch(
    val title: String,
    val coreInsight: String,
    val subNodes: List<String>
)

data class MindMapResult(
    val topicTitle: String,
    val centralSummary: String,
    val memoryHook: String,
    val branches: List<MindMapBranch>
)

sealed interface MindMapUiState {
    data object Idle : MindMapUiState
    data object Generating : MindMapUiState
    data class Success(val map: MindMapResult) : MindMapUiState
    data class Error(val message: String) : MindMapUiState
}

// --- V30 Smart Intelligence Upgrade Models (All 7 Features) ---

data class AdminDeckAutoGradeResult(
    val score: Int,
    val grade: String,
    val suggestedStatus: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val readyAdminNote: String
)

enum class BluePulseCopilotAction {
    ANSWER_ONLY,
    CREATE_DECK,
    OPEN_TAB,
    OPEN_TOOL
}

data class BluePulseCopilotResponse(
    val spokenReply: String,
    val action: BluePulseCopilotAction = BluePulseCopilotAction.ANSWER_ONLY,
    val deckTopic: String = "",
    val slideCount: Int = 6,
    val themeHint: String = "",
    val targetKey: String = ""
)

data class InteractiveVivaTurnEval(
    val scoreOutOf10: Int,
    val verdictLabel: String,
    val feedbackNote: String,
    val idealModelAnswer: String
)

data class AdminExecutiveInsights(
    val headline: String,
    val healthScore: Int,
    val keyInsights: List<String>,
    val recommendedActions: List<String>
)

data class ExamNoteSection(
    val heading: String,
    val keyBullets: List<String>
)

data class DeckExamNotesResult(
    val examTitle: String,
    val quickPitchScript: String,
    val cheatSheetSummary: String,
    val topicSections: List<ExamNoteSection>,
    val probableQuestions: List<String>
)

data class AppWebBlueprint(
    val appTitle: String,
    val summary: String,
    val techStack: String,
    val features: List<String>,
    val sourceCode: String
)

