package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.security.SecurityUrlSanitizer
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DesignThemeCategory(
    val displayName: String,
    val subtitle: String,
    val description: String,
    val bestFor: String,
    val layoutBlueprintSummary: String,
    val aiLayoutDirective: String,
    val preferredMiddleLayouts: List<SlideLayoutType>
) {
    CORPORATE(
        displayName = "Corporate",
        subtitle = "Executive Authority & KPI Focus",
        description = "Structured boardroom contrast, refined gold or steel accents, and sharp metric callouts for decision-makers.",
        bestFor = "Business Pitches, Investor Decks & Strategy Reviews",
        layoutBlueprintSummary = "AI emphasizes KPI Metrics, Side-by-Side Comparisons & Executive Splits",
        aiLayoutDirective = "Apply CORPORATE EXECUTIVE styling: use sharp, action-oriented headlines (<= 7 words), prioritize METRICS_HIGHLIGHT with concrete business KPIs/ROI numbers (e.g. '3.4x ROI', '$12M TAM', '+42% YoY') and COMPARISON slides (e.g. Current vs Future State), keep 3 concise bullets per slide (<= 12 words), and direct photography prompts toward modern boardrooms, architectural offices, enterprise teams, and executive product environments.",
        preferredMiddleLayouts = listOf(
            SlideLayoutType.METRICS_HIGHLIGHT,
            SlideLayoutType.SPLIT_PHOTO_RIGHT,
            SlideLayoutType.COMPARISON,
            SlideLayoutType.SPLIT_PHOTO_LEFT
        )
    ),
    MINIMALIST(
        displayName = "Minimalist",
        subtitle = "Swiss Grid & Calm Clarity",
        description = "Generous whitespace, crisp Swiss typography, and focused editorial restraint with effortless readability.",
        bestFor = "Product Launches, Design Reviews & Clean Briefings",
        layoutBlueprintSummary = "AI uses Clean Whitespace, Sparse 2-3 Bullets & Full-Bleed Visuals",
        aiLayoutDirective = "Apply MINIMALIST SWISS styling: use ultra-clean, high-clarity phrasing (<= 6 words per title), prioritize FULL_HERO_PHOTO and balanced SPLIT_PHOTO_LEFT / SPLIT_PHOTO_RIGHT layouts with ample breathing room, strictly limit bullets to 2-3 ultra-concise points (<= 10 words each), use highlight metrics sparingly for single iconic figures, and direct photography prompts toward serene minimalist architecture, clean daylight studio shots, and uncluttered compositions.",
        preferredMiddleLayouts = listOf(
            SlideLayoutType.FULL_HERO_PHOTO,
            SlideLayoutType.SPLIT_PHOTO_LEFT,
            SlideLayoutType.SPLIT_PHOTO_RIGHT,
            SlideLayoutType.METRICS_HIGHLIGHT
        )
    ),
    ACADEMIC(
        displayName = "Academic",
        subtitle = "Scholarly Rigor & Thesis Polish",
        description = "Collegiate typography, structured methodology comparisons, and evidence-backed research callouts.",
        bestFor = "Thesis Defense, College Seminars & Research Papers",
        layoutBlueprintSummary = "AI structures Methodology Comparisons, Research Stats & Scholarly Notes",
        aiLayoutDirective = "Apply ACADEMIC SCHOLARLY styling: structure slides like a rigorous university seminar or thesis defense (Problem Statement, Literature/Context, Methodology, Empirical Findings, Limitations & Future Work), prioritize COMPARISON and METRICS_HIGHLIGHT (citing sample sizes, accuracy %, p-values, or study benchmarks) alongside analytical SPLIT_PHOTO_RIGHT layouts, use formal academic terminology with 3-4 precise bullets per slide, write detailed oral defense speakerNotes, and direct photography prompts toward university laboratories, libraries, scientific instruments, and authentic field research.",
        preferredMiddleLayouts = listOf(
            SlideLayoutType.SPLIT_PHOTO_RIGHT,
            SlideLayoutType.COMPARISON,
            SlideLayoutType.METRICS_HIGHLIGHT,
            SlideLayoutType.SPLIT_PHOTO_LEFT
        )
    ),
    CREATIVE(
        displayName = "Creative",
        subtitle = "Bold Neon & Visual Storytelling",
        description = "High-impact futuristic contrast, vibrant electric highlights, and dynamic narrative-driven layouts.",
        bestFor = "Hackathons, Tech Demos & Innovation Showcases",
        layoutBlueprintSummary = "AI blends Cinematic Hero Photos, Dynamic Splits & Bold Vision Metrics",
        aiLayoutDirective = "Apply CREATIVE STORYTELLING styling: craft energetic, vivid headlines and punchy narrative hooks, prioritize FULL_HERO_PHOTO and alternating SPLIT_PHOTO_LEFT / SPLIT_PHOTO_RIGHT layouts paired with bold visionary METRICS_HIGHLIGHT callouts, keep bullets punchy and inspiring (3 bullets, <= 12 words), and direct photography prompts toward dramatic cinematic studio lighting, futuristic real-world technology scenes, and expressive wide-angle compositions.",
        preferredMiddleLayouts = listOf(
            SlideLayoutType.FULL_HERO_PHOTO,
            SlideLayoutType.SPLIT_PHOTO_LEFT,
            SlideLayoutType.METRICS_HIGHLIGHT,
            SlideLayoutType.SPLIT_PHOTO_RIGHT
        )
    );

    val defaultTheme: SlideThemeId
        get() = when (this) {
            CORPORATE -> SlideThemeId.OBSIDIAN_GOLD
            MINIMALIST -> SlideThemeId.NORDIC_MINIMAL
            ACADEMIC -> SlideThemeId.CRIMSON_ACADEMIC
            CREATIVE -> SlideThemeId.AYZENIX_CYBER
        }

    fun themes(): List<SlideThemeId> = SlideThemeId.entries.filter { it.category == this }
}

enum class SlideThemeId(
    val displayName: String,
    val tagline: String,
    val category: DesignThemeCategory,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val accentColor: Color,
    val secondaryAccent: Color,
    val titleColor: Color,
    val bodyColor: Color,
    val isDark: Boolean,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val titleHex: String,
    val bodyHex: String
) {
    AYZENIX_CYBER(
        displayName = "AYZENIX Cyber",
        tagline = "Neon Cyan & Crimson",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF060913),
        surfaceColor = Color(0xFF11182B),
        accentColor = Color(0xFF00D4FF),
        secondaryAccent = Color(0xFFFF2E54),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFCBD5E1),
        isDark = true,
        bgHex = "060913",
        surfaceHex = "11182B",
        accentHex = "00D4FF",
        titleHex = "F8FAFC",
        bodyHex = "CBD5E1"
    ),
    OBSIDIAN_GOLD(
        displayName = "Obsidian Gold",
        tagline = "Executive keynote dark",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF0E111B),
        surfaceColor = Color(0xFF1A2035),
        accentColor = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFF38BDF8),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFCBD5E1),
        isDark = true,
        bgHex = "0E111B",
        surfaceHex = "1A2035",
        accentHex = "F59E0B",
        titleHex = "F8FAFC",
        bodyHex = "CBD5E1"
    ),
    EXECUTIVE_NAVY(
        displayName = "Executive Navy",
        tagline = "Boardroom slate & steel",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF0B1324),
        surfaceColor = Color(0xFF16223B),
        accentColor = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFFBBF24),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFCBD5E1),
        isDark = true,
        bgHex = "0B1324",
        surfaceHex = "16223B",
        accentHex = "38BDF8",
        titleHex = "F8FAFC",
        bodyHex = "CBD5E1"
    ),
    ROYAL_INDIGO(
        displayName = "Royal Indigo",
        tagline = "Modern tech & innovation",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF161336),
        surfaceColor = Color(0xFF231F54),
        accentColor = Color(0xFF818CF8),
        secondaryAccent = Color(0xFF34D399),
        titleColor = Color(0xFFFFFFFF),
        bodyColor = Color(0xFFE0E7FF),
        isDark = true,
        bgHex = "161336",
        surfaceHex = "231F54",
        accentHex = "818CF8",
        titleHex = "FFFFFF",
        bodyHex = "E0E7FF"
    ),
    EMERALD_EDITORIAL(
        displayName = "Emerald Studio",
        tagline = "Crisp editorial ivory",
        category = DesignThemeCategory.MINIMALIST,
        backgroundColor = Color(0xFFF8FAF8),
        surfaceColor = Color(0xFFEBF3EE),
        accentColor = Color(0xFF059669),
        secondaryAccent = Color(0xFF0F766E),
        titleColor = Color(0xFF0F172A),
        bodyColor = Color(0xFF334155),
        isDark = false,
        bgHex = "F8FAF8",
        surfaceHex = "EBF3EE",
        accentHex = "059669",
        titleHex = "0F172A",
        bodyHex = "334155"
    ),
    CRIMSON_ACADEMIC(
        displayName = "Crimson Thesis",
        tagline = "University & seminar",
        category = DesignThemeCategory.ACADEMIC,
        backgroundColor = Color(0xFFFAF7F5),
        surfaceColor = Color(0xFFF3EAE6),
        accentColor = Color(0xFFBE123C),
        secondaryAccent = Color(0xFFD97706),
        titleColor = Color(0xFF1C1917),
        bodyColor = Color(0xFF44403C),
        isDark = false,
        bgHex = "FAF7F5",
        surfaceHex = "F3EAE6",
        accentHex = "BE123C",
        titleHex = "1C1917",
        bodyHex = "44403C"
    ),
    OXFORD_SCHOLAR(
        displayName = "Oxford Scholar",
        tagline = "Classic parchment & teal",
        category = DesignThemeCategory.ACADEMIC,
        backgroundColor = Color(0xFFF8FAFC),
        surfaceColor = Color(0xFFE2E8F0),
        accentColor = Color(0xFF0F766E),
        secondaryAccent = Color(0xFF1E3A8A),
        titleColor = Color(0xFF0F172A),
        bodyColor = Color(0xFF334155),
        isDark = false,
        bgHex = "F8FAFC",
        surfaceHex = "E2E8F0",
        accentHex = "0F766E",
        titleHex = "0F172A",
        bodyHex = "334155"
    ),
    NORDIC_MINIMAL(
        displayName = "Nordic Clean",
        tagline = "Ultra-clean Swiss grid",
        category = DesignThemeCategory.MINIMALIST,
        backgroundColor = Color(0xFFFFFFFF),
        surfaceColor = Color(0xFFF1F5F9),
        accentColor = Color(0xFF2563EB),
        secondaryAccent = Color(0xFF0EA5E9),
        titleColor = Color(0xFF090D16),
        bodyColor = Color(0xFF475569),
        isDark = false,
        bgHex = "FFFFFF",
        surfaceHex = "F1F5F9",
        accentHex = "2563EB",
        titleHex = "090D16",
        bodyHex = "475569"
    ),
    HYPERNOVA_PLASMA(
        displayName = "HyperNova v5",
        tagline = "Plasma violet & hyper-cyan",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF050714),
        surfaceColor = Color(0xFF101530),
        accentColor = Color(0xFF00F0FF),
        secondaryAccent = Color(0xFFA855F7),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "050714",
        surfaceHex = "101530",
        accentHex = "00F0FF",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    SOLARIS_TITANIUM(
        displayName = "Solaris v5",
        tagline = "Titanium slate & solar amber",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF0A0F1C),
        surfaceColor = Color(0xFF141D32),
        accentColor = Color(0xFFF97316),
        secondaryAccent = Color(0xFF38BDF8),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFCBD5E1),
        isDark = true,
        bgHex = "0A0F1C",
        surfaceHex = "141D32",
        accentHex = "F97316",
        titleHex = "F8FAFC",
        bodyHex = "CBD5E1"
    ),
    APEX_QUANTUM_V10(
        displayName = "Apex v10 Gold",
        tagline = "Obsidian titanium & hyper-gold",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF050811),
        surfaceColor = Color(0xFF111827),
        accentColor = Color(0xFFFFC857),
        secondaryAccent = Color(0xFF00F5D4),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "050811",
        surfaceHex = "111827",
        accentHex = "FFC857",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    NEBULA_OMNI_V10(
        displayName = "Nebula v10 Omni",
        tagline = "Cosmic ultraviolet & neon mint",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF080616),
        surfaceColor = Color(0xFF141030),
        accentColor = Color(0xFF00F5D4),
        secondaryAccent = Color(0xFFC084FC),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "080616",
        surfaceHex = "141030",
        accentHex = "00F5D4",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    TITANIUM_V15(
        displayName = "Titanium v15 Edge",
        tagline = "Brushed steel dark & plasma cyan",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF060911),
        surfaceColor = Color(0xFF101929),
        accentColor = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFFFC857),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "060911",
        surfaceHex = "101929",
        accentHex = "38BDF8",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    QUANTUM_PULSE_V15(
        displayName = "Quantum Pulse v15",
        tagline = "Electric emerald & crimson wave",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF050A14),
        surfaceColor = Color(0xFF0E1A2C),
        accentColor = Color(0xFF10B981),
        secondaryAccent = Color(0xFFFF2E54),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "050A14",
        surfaceHex = "0E1A2C",
        accentHex = "10B981",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    QUANTUM_INFINITY_V20(
        displayName = "Quantum Infinity v20",
        tagline = "Deep void obsidian & electric quantum violet",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF03050F),
        surfaceColor = Color(0xFF0B1226),
        accentColor = Color(0xFF00F0FF),
        secondaryAccent = Color(0xFFB026FF),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "03050F",
        surfaceHex = "0B1226",
        accentHex = "00F0FF",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    NEBULA_PULSE_V20(
        displayName = "Nebula Pulse v20",
        tagline = "Hyper-drive plasma & starlight gold",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF040714),
        surfaceColor = Color(0xFF0D1730),
        accentColor = Color(0xFFFFD166),
        secondaryAccent = Color(0xFF00F0FF),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "040714",
        surfaceHex = "0D1730",
        accentHex = "FFD166",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    AETHER_SINGULARITY_V25(
        displayName = "Aether Singularity v25",
        tagline = "Obsidian singularity, ionized cyan & hyper-rose",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF02040D),
        surfaceColor = Color(0xFF0A142D),
        accentColor = Color(0xFF00E5FF),
        secondaryAccent = Color(0xFFFF2A85),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "02040D",
        surfaceHex = "0A142D",
        accentHex = "00E5FF",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    SOLAR_AURORA_V25(
        displayName = "Solar Aurora v25",
        tagline = "Deep indigo obsidian, champagne gold & emerald glow",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF030714),
        surfaceColor = Color(0xFF0D1933),
        accentColor = Color(0xFFFFE082),
        secondaryAccent = Color(0xFF10B981),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "030714",
        surfaceHex = "0D1933",
        accentHex = "FFE082",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    HYPERNOVA_V30(
        displayName = "HyperNova Sovereign v30",
        tagline = "Void carbon obsidian, cyber-teal & razor crimson",
        category = DesignThemeCategory.CREATIVE,
        backgroundColor = Color(0xFF03040A),
        surfaceColor = Color(0xFF0D1426),
        accentColor = Color(0xFF00F5D4),
        secondaryAccent = Color(0xFFFF1E6E),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "03040A",
        surfaceHex = "0D1426",
        accentHex = "00F5D4",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    ),
    CHROME_NOIR_V30(
        displayName = "Chrome Noir Gold v30",
        tagline = "Architectural smoked slate, champagne gold & mint accent",
        category = DesignThemeCategory.CORPORATE,
        backgroundColor = Color(0xFF06070C),
        surfaceColor = Color(0xFF121624),
        accentColor = Color(0xFFFFE29A),
        secondaryAccent = Color(0xFF00F5D4),
        titleColor = Color(0xFFF8FAFC),
        bodyColor = Color(0xFFE2E8F0),
        isDark = true,
        bgHex = "06070C",
        surfaceHex = "121624",
        accentHex = "FFE29A",
        titleHex = "F8FAFC",
        bodyHex = "E2E8F0"
    );

    companion object {
        fun fromRaw(raw: String?): SlideThemeId =
            entries.firstOrNull { it.name == raw } ?: AYZENIX_CYBER
    }
}

enum class PhotoStyle(
    val displayName: String,
    val promptDirective: String
) {
    DSLR_PHOTOJOURNALISM(
        displayName = "Real DSLR Photo",
        promptDirective = "Shot on 35mm full-frame DSLR camera, natural realistic lighting, authentic textures, lifelike shadows, candid photojournalism style, zero text or watermarks"
    ),
    CINEMATIC_STUDIO(
        displayName = "Cinematic Studio",
        promptDirective = "Ultra-realistic commercial editorial photography, shallow depth of field, warm key light and subtle rim light, lifelike details, 8k photographic clarity, zero text"
    ),
    ARCHITECTURAL_NATURAL(
        displayName = "Natural Daylight",
        promptDirective = "Photorealistic natural daylight photography, crisp architectural and environmental detail, true-to-life colors, sharp focus, zero text or graphics"
    ),
    MACRO_DOCUMENTARY(
        displayName = "Documentary Close-Up",
        promptDirective = "Photorealistic macro documentary photograph, crisp tactile surface details, authentic real-world environment, natural bokeh, zero text"
    );

    companion object {
        fun fromRaw(raw: String?): PhotoStyle =
            entries.firstOrNull { it.name == raw } ?: DSLR_PHOTOJOURNALISM
    }
}

enum class SlideLayoutType {
    COVER,
    SPLIT_PHOTO_RIGHT,
    SPLIT_PHOTO_LEFT,
    FULL_HERO_PHOTO,
    METRICS_HIGHLIGHT,
    COMPARISON,
    CLOSING;

    companion object {
        fun fromRaw(raw: String?): SlideLayoutType =
            entries.firstOrNull { it.name == raw } ?: SPLIT_PHOTO_RIGHT
    }
}

enum class PresentationLayoutTemplate(
    val displayName: String,
    val tagline: String,
    val blueprintSteps: List<String>,
    val aiDirective: String
) {
    AUTO_BALANCED(
        displayName = "Smart Mix",
        tagline = "Adaptive storytelling rhythm",
        blueprintSteps = listOf("Cover", "Split", "Metrics", "Compare", "Closing"),
        aiDirective = "Balance visual storytelling by alternating between SPLIT_PHOTO_RIGHT, SPLIT_PHOTO_LEFT, METRICS_HIGHLIGHT, FULL_HERO_PHOTO, and COMPARISON layouts naturally."
    ),
    SPLIT_STORYTELLING(
        displayName = "Split Editorial",
        tagline = "Crisp photo + bullets side-by-side",
        blueprintSteps = listOf("Cover", "Photo R", "Photo L", "Photo R", "Closing"),
        aiDirective = "Prefer alternating SPLIT_PHOTO_RIGHT and SPLIT_PHOTO_LEFT across body slides so every core concept sits beside a crisp editorial visual."
    ),
    DATA_METRICS_FOCUS(
        displayName = "Data & KPIs",
        tagline = "Metrics, stats & impact cards",
        blueprintSteps = listOf("Cover", "Metrics", "Compare", "Metrics", "Closing"),
        aiDirective = "Prioritize METRICS_HIGHLIGHT and COMPARISON layouts on body slides, highlighting realistic numeric KPIs in highlightMetric and highlightLabel."
    ),
    HERO_VISUAL_SPOTLIGHT(
        displayName = "Visual Cinema",
        tagline = "Full-bleed visual impact slides",
        blueprintSteps = listOf("Cover", "Full Hero", "Split", "Full Hero", "Closing"),
        aiDirective = "Prioritize FULL_HERO_PHOTO and dramatic SPLIT_PHOTO_LEFT layouts with punchy short headlines and ultra-crisp photographic imagePrompts."
    ),
    COMPARISON_MATRIX(
        displayName = "Compare & Pro",
        tagline = "Architecture, pros/cons & Matrix",
        blueprintSteps = listOf("Cover", "Compare", "Split", "Compare", "Closing"),
        aiDirective = "Structure body slides heavily around COMPARISON and METRICS_HIGHLIGHT layouts to contrast architectures, before/after states, or key trade-offs clearly."
    );

    companion object {
        fun fromRaw(raw: String?): PresentationLayoutTemplate =
            entries.firstOrNull { it.name == raw } ?: AUTO_BALANCED
    }
}

enum class DeckStatus(val label: String) {
    DRAFT("Draft"),
    GENERATED("Ready"),
    APPROVED("Approved"),
    FEATURED("Featured");

    companion object {
        fun fromRaw(raw: String?): DeckStatus =
            entries.firstOrNull { it.name == raw } ?: GENERATED
    }
}

enum class VoiceOverSource(val label: String) {
    USER_RECORDING("My Voice"),
    AI_SYNCED("AI Synced")
}

enum class AiEngineModel(
    val modelId: String,
    val displayName: String,
    val subtitle: String,
    val tierBadge: String
) {
    AUTO_LADDER("auto", "Auto Multi-Model Ladder", "Cascades 4 models so quota never stops generation", "Recommended"),
    HYDROGEN_4("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Flagship speed & multimodal accuracy", "Flagship"),
    FLASH_LITE_35("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra-fast & minimum quota consumption", "Fastest"),
    FLASH_38("gemini-3.8-flash", "Gemini 3.8 Flash", "High-capacity reliable workhorse", "Standard"),
    ARGON_4("gemini-4-argon", "Gemini 4 Argon", "Deep reasoning & academic rigor", "Pro");

    companion object {
        fun fromRaw(raw: String?): AiEngineModel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.modelId.equals(raw, ignoreCase = true) }
                ?: AUTO_LADDER
    }
}

enum class PresentationTone(
    val displayName: String,
    val tagline: String,
    val aiDirective: String
) {
    STUDENT_SEMINAR(
        displayName = "Class Seminar",
        tagline = "Clear definitions & school-ready explanations",
        aiDirective = "Write crisp, structured educational bullets ideal for classroom seminars and science/tech viva presentations."
    ),
    EXECUTIVE_PITCH(
        displayName = "Pro Keynote",
        tagline = "High-impact metrics & boardroom punch",
        aiDirective = "Use executive keynote framing with bold strategic insights, measurable KPIs, and sharp closing takeaways."
    ),
    EXAM_REVISION(
        displayName = "Exam Prep",
        tagline = "Key formulas, comparisons & memory hooks",
        aiDirective = "Optimize every bullet for fast exam revision: clear key terms, side-by-side contrasts, and memorable facts."
    ),
    CREATIVE_STORY(
        displayName = "Storytelling",
        tagline = "Engaging narrative flow & real-world hooks",
        aiDirective = "Craft an engaging visual story arc from problem hook to breakthrough solution with vivid real-world analogies."
    );

    companion object {
        fun fromRaw(raw: String?): PresentationTone =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT_SEMINAR
    }
}

data class SlideAudioCue(
    val timeMs: Long,
    val caption: String,
    val bulletIndex: Int = -1
)

data class AudioSyncProgress(
    val isProcessing: Boolean = false,
    val currentSlide: Int = 0,
    val totalSlides: Int = 0,
    val statusMessage: String = ""
)

data class DeckAudioPlaybackState(
    val deckId: String = "",
    val isPlaying: Boolean = false,
    val continuousDeckMode: Boolean = false,
    val currentSlideIndex: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val source: VoiceOverSource = VoiceOverSource.AI_SYNCED,
    val activeCaption: String = "",
    val highlightedBulletIndex: Int? = null
)

@Keep
@IgnoreExtraProperties
data class SlideItem(
    val slideNumber: Long = 1L,
    val title: String = "",
    val subtitle: String = "",
    val layoutType: String = SlideLayoutType.SPLIT_PHOTO_RIGHT.name,
    val bullets: List<String> = emptyList(),
    val highlightMetric: String = "",
    val highlightLabel: String = "",
    val imagePrompt: String = "",
    val imageFileName: String = "",
    val speakerNotes: String = "",
    val voiceOverFileName: String = "",
    val aiSyncedAudioFileName: String = "",
    val voiceOverDurationMs: Long = 0L,
    val aiSyncedDurationMs: Long = 0L,
    val syncedTranscript: String = "",
    val syncedCuesJson: String = ""
) {
    fun resolvedLayout(): SlideLayoutType = SlideLayoutType.fromRaw(layoutType)

    fun hasUserVoiceOver(): Boolean = voiceOverFileName.isNotBlank()

    fun hasAiSyncedAudio(): Boolean = aiSyncedAudioFileName.isNotBlank()

    fun hasAnyVoiceAudio(): Boolean = hasUserVoiceOver() || hasAiSyncedAudio()

    fun parsedAudioCues(): List<SlideAudioCue> = parseAudioCuesJson(syncedCuesJson)

    fun toMap(): Map<String, Any> = mapOf(
        "slideNumber" to slideNumber,
        "title" to title.take(150),
        "subtitle" to subtitle.take(250),
        "layoutType" to layoutType,
        "bullets" to bullets.take(6).map { it.take(220) },
        "highlightMetric" to highlightMetric.take(40),
        "highlightLabel" to highlightLabel.take(80),
        "imagePrompt" to imagePrompt.take(450),
        "imageFileName" to imageFileName.take(120),
        "speakerNotes" to speakerNotes.take(500),
        "voiceOverFileName" to voiceOverFileName.take(120),
        "aiSyncedAudioFileName" to aiSyncedAudioFileName.take(120),
        "voiceOverDurationMs" to voiceOverDurationMs.coerceAtLeast(0L),
        "aiSyncedDurationMs" to aiSyncedDurationMs.coerceAtLeast(0L),
        "syncedTranscript" to syncedTranscript.take(700),
        "syncedCuesJson" to syncedCuesJson.take(1600)
    )

    companion object {
        fun encodeAudioCuesJson(cues: List<SlideAudioCue>): String {
            if (cues.isEmpty()) return ""
            val arr = org.json.JSONArray()
            cues.forEach { cue ->
                arr.put(
                    org.json.JSONObject().apply {
                        put("timeMs", cue.timeMs.coerceAtLeast(0L))
                        put("caption", cue.caption.take(160))
                        put("bulletIndex", cue.bulletIndex)
                    }
                )
            }
            return arr.toString().take(1600)
        }

        fun parseAudioCuesJson(raw: String): List<SlideAudioCue> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = org.json.JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val caption = obj.optString("caption", "").trim()
                    if (caption.isBlank()) return@mapNotNull null
                    SlideAudioCue(
                        timeMs = obj.optLong("timeMs", 0L).coerceAtLeast(0L),
                        caption = caption,
                        bulletIndex = obj.optInt("bulletIndex", -1)
                    )
                }.sortedBy { it.timeMs }
            }.getOrDefault(emptyList())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PresentationDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val course: String = "",
    val institution: String = "",
    val themeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val layoutTemplateId: String = PresentationLayoutTemplate.AUTO_BALANCED.name,
    val photoStyle: String = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
    val status: String = DeckStatus.GENERATED.name,
    val slideCount: Long = 6L,
    val slides: List<SlideItem> = emptyList(),
    val adminNote: String = "",
    val joinCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): SlideThemeId = SlideThemeId.fromRaw(themeId)
    fun resolvedLayoutTemplate(): PresentationLayoutTemplate = PresentationLayoutTemplate.fromRaw(layoutTemplateId)
    fun resolvedPhotoStyle(): PhotoStyle = PhotoStyle.fromRaw(photoStyle)
    fun resolvedStatus(): DeckStatus = DeckStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PresentationDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val course: String = "",
    val institution: String = "",
    val themeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val layoutTemplateId: String = PresentationLayoutTemplate.AUTO_BALANCED.name,
    val photoStyle: String = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
    val slideCount: Long = 6L,
    val activeDraftDeckId: String = "",
    val generationStage: String = "",
    val completedSlides: Long = 0L,
    val totalSlides: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): SlideThemeId = SlideThemeId.fromRaw(themeId)
    fun resolvedLayoutTemplate(): PresentationLayoutTemplate = PresentationLayoutTemplate.fromRaw(layoutTemplateId)
    fun resolvedPhotoStyle(): PhotoStyle = PhotoStyle.fromRaw(photoStyle)
    fun hasMeaningfulTopic(): Boolean = topic.trim().isNotBlank() || activeDraftDeckId.trim().isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ResumeSessionMetadata(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deckId: String = "",
    val topic: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val course: String = "",
    val institution: String = "",
    val themeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val photoStyle: String = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
    val slideCount: Long = 6L,
    val lastSlideIndex: Long = 0L,
    val editingNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): SlideThemeId = SlideThemeId.fromRaw(themeId)
    fun resolvedPhotoStyle(): PhotoStyle = PhotoStyle.fromRaw(photoStyle)
    fun hasValidTarget(): Boolean = deckId.isNotBlank() && topic.isNotBlank()
}

data class ExportProgressState(
    val isExporting: Boolean = false,
    val formatLabel: String = "PPTX",
    val deckTopic: String = "",
    val currentStep: Int = 0,
    val totalSteps: Int = 0,
    val progressFraction: Float = 0f,
    val statusMessage: String = ""
)

@Keep
@IgnoreExtraProperties
data class ClassroomShare(
    @DocumentId val id: String = "",
    val joinCode: String = "",
    val deckId: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val topic: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val course: String = "",
    val institution: String = "",
    val themeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val photoStyle: String = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
    val status: String = DeckStatus.GENERATED.name,
    val slideCount: Long = 0L,
    val slides: List<SlideItem> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPresentationDeck(): PresentationDeck = PresentationDeck(
        id = deckId.ifBlank { "shared_$joinCode" },
        userId = ownerUid,
        topic = topic,
        studentName = studentName,
        rollNumber = rollNumber,
        course = course,
        institution = institution,
        themeId = themeId,
        photoStyle = photoStyle,
        status = status,
        slideCount = slideCount.coerceAtLeast(slides.size.toLong()),
        slides = slides,
        joinCode = joinCode,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Keep
@IgnoreExtraProperties
data class BroadcastAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val audience: String = "ALL_STUDENTS",
    val priority: String = "NORMAL",
    val joinCode: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FcmDeviceRecord(
    @DocumentId val userId: String = "",
    val fcmToken: String = "",
    val email: String = "",
    val displayName: String = "",
    val topicSubscribed: Boolean = true,
    val platform: String = "android",
    val appVersion: String = "1.0",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PresenterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val course: String = "",
    val institution: String = "",
    val preferredThemeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val idCardNumber: String = "",
    val ssoProvider: String = "GOOGLE",
    val aurixSsoId: String = "",
    val aurixWorkspace: String = "",
    val aurixAccountsBackup: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "global",
    val brandName: String = "FlashMind",
    val brandTagline: String = "Beyond Limits. Built in a Flash.",
    val institutionName: String = "AYZENIX Institute",
    val defaultDepartment: String = "Computer Science & Engineering",
    val defaultThemeId: String = SlideThemeId.AYZENIX_CYBER.name,
    val defaultSlideCount: Long = 6L,
    val photoRealismStyle: String = PhotoStyle.DSLR_PHOTOJOURNALISM.name,
    val footerWatermark: String = "AYZENIX v30.0.0 • Hack The Limits",
    val publicTemplatesEnabled: Boolean = true,
    val customApiKey: String = "",
    val customSupportPhone: String = "917631452816",
    val supportInstagramUrl: String = "",
    val supportWhatsAppUrl: String = "",
    val supportFacebookUrl: String = "",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateApkUrl: String = "",
    val updateChangelog: String = "",
    val forceUpdate: Boolean = false,
    val aurixSsoEnabled: Boolean = true,
    val aurixSsoDomain: String = "aurix.id",
    val aurixSsoPortalUrl: String = "",
    val ownershipSuspendedUntilMs: Long = 0L,
    val ownershipTransferredAtMs: Long = 0L,
    val actingOwnerUid: String = "",
    val actingOwnerEmail: String = "",
    val actingOwnerName: String = "",
    val ownershipTransferReason: String = "",
    val disciplineStrikeCount: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isOwnershipTransferActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        ownershipSuspendedUntilMs > nowMs &&
            (actingOwnerEmail.isNotBlank() || actingOwnerUid.isNotBlank() || ownershipTransferReason.isNotBlank())

    fun remainingOwnershipTransferMs(nowMs: Long = System.currentTimeMillis()): Long =
        (ownershipSuspendedUntilMs - nowMs).coerceAtLeast(0L)

    fun resolvedTheme(): SlideThemeId = SlideThemeId.fromRaw(defaultThemeId)
    fun resolvedPhotoStyle(): PhotoStyle = PhotoStyle.fromRaw(photoRealismStyle)

    fun resolvedUpdateHttpsUrl(): String =
        SecurityUrlSanitizer.sanitizeHttpsUrl(updateApkUrl, maxLength = 400)

    fun resolvedAurixSsoHttpsUrl(): String =
        SecurityUrlSanitizer.sanitizeHttpsUrl(aurixSsoPortalUrl, maxLength = 300)

    fun isUpdateAvailableFor(installedVersionCode: Int): Boolean =
        latestVersionCode > installedVersionCode.toLong() &&
            resolvedUpdateHttpsUrl().isNotBlank()

    fun resolvedLatestVersionLabel(): String {
        val cleanName = latestVersionName.trim()
        return when {
            cleanName.isNotBlank() && latestVersionCode > 0L -> {
                val prefixed = if (cleanName.startsWith("v", ignoreCase = true)) cleanName else "v$cleanName"
                "$prefixed (Build $latestVersionCode)"
            }
            cleanName.isNotBlank() ->
                if (cleanName.startsWith("v", ignoreCase = true)) cleanName else "v$cleanName"
            latestVersionCode > 0L -> "Build $latestVersionCode"
            else -> "Latest Release"
        }
    }

    fun hasAnyCustomSupportLink(): Boolean =
        supportInstagramUrl.isNotBlank() ||
            supportWhatsAppUrl.isNotBlank() ||
            supportFacebookUrl.isNotBlank()

    fun resolvedInstagramLaunchUrl(): String =
        SecurityUrlSanitizer.sanitizeSocialProfileUrl(
            raw = supportInstagramUrl,
            allowedDomains = setOf("instagram.com"),
            defaultBaseUrl = "https://instagram.com/"
        )

    fun resolvedFacebookLaunchUrl(): String =
        SecurityUrlSanitizer.sanitizeSocialProfileUrl(
            raw = supportFacebookUrl,
            allowedDomains = setOf("facebook.com", "fb.com"),
            defaultBaseUrl = "https://facebook.com/"
        )

    fun resolvedWhatsAppLaunchUrl(
        prefillText: String = "Hi AYZENIX Support, mujhe app ke baare me madad chahiye.",
        fallbackPhoneDigits: String = "917631452816"
    ): String {
        val activePhone = customSupportPhone.filter { it.isDigit() }.ifBlank { fallbackPhoneDigits }
        val raw = supportWhatsAppUrl.trim()
        val encodedText = java.net.URLEncoder.encode(prefillText, "UTF-8")
        if (raw.isBlank()) {
            return "https://wa.me/$activePhone?text=$encodedText"
        }
        if (SecurityUrlSanitizer.hasDangerousScheme(raw)) {
            return "https://wa.me/$activePhone?text=$encodedText"
        }
        if (raw.startsWith("https://", ignoreCase = true)) {
            val safe = SecurityUrlSanitizer.sanitizeHttpsUrl(raw, maxLength = 250)
            if (safe.isBlank()) return "https://wa.me/$fallbackPhoneDigits?text=$encodedText"
            return if (prefillText.isNotBlank() && !safe.contains("text=", ignoreCase = true)) {
                val sep = if (safe.contains("?")) "&" else "?"
                "$safe${sep}text=$encodedText"
            } else {
                safe
            }
        }
        if (raw.startsWith("wa.me/", ignoreCase = true) ||
            raw.startsWith("api.whatsapp.com", ignoreCase = true)
        ) {
            return SecurityUrlSanitizer.sanitizeHttpsUrl("https://$raw", maxLength = 250)
                .ifBlank { "https://wa.me/$fallbackPhoneDigits?text=$encodedText" }
        }
        val digitsOnly = raw.filter { it.isDigit() }
        val normalizedPhone = when {
            digitsOnly.length == 10 -> "91$digitsOnly"
            digitsOnly.length > 10 -> digitsOnly
            else -> fallbackPhoneDigits
        }
        return "https://wa.me/$normalizedPhone?text=$encodedText"
    }
}

@Keep
@IgnoreExtraProperties
data class CuratedTemplate(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Technology",
    val description: String = "",
    val suggestedSlideCount: Long = 6L,
    val recommendedThemeId: String = SlideThemeId.ROYAL_INDIGO.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): SlideThemeId = SlideThemeId.fromRaw(recommendedThemeId)
}

enum class UserRole(
    val label: String,
    val shortBadge: String,
    val firestoreRole: String,
    val controlPercentage: Int,
    val hierarchyRank: Int,
    val scopeDescription: String
) {
    OWNER(
        label = "HACKER ROLE • ROOT OWNER",
        shortBadge = "HACKER ROLE",
        firestoreRole = "OWNER",
        controlPercentage = 100,
        hierarchyRank = 0,
        scopeDescription = "Apex Hacker Root (Tier 0 • Top Authority): Above Admin, Sub-Admin, Moderator & Editor — full system control, broadcasts, settings, deletion & role appointment."
    ),
    ADMIN(
        label = "ADMIN • HALF CONTROL",
        shortBadge = "50% ADMIN",
        firestoreRole = "HALF_ADMIN",
        controlPercentage = 50,
        hierarchyRank = 1,
        scopeDescription = "Half control: review/feature decks, manage templates, and add/revoke Sub-Admins, Moderators & Editors."
    ),
    SUB_ADMIN(
        label = "SUB-ADMIN • 25% CONTROL",
        shortBadge = "25% SUB-ADMIN",
        firestoreRole = "SUB_ADMIN",
        controlPercentage = 25,
        hierarchyRank = 2,
        scopeDescription = "Quarter control (half of Admin): approve/review student decks & publish own templates. Cannot appoint team members."
    ),
    MODERATOR(
        label = "MODERATOR • REVIEW ONLY",
        shortBadge = "12% MODERATOR",
        firestoreRole = "MODERATOR",
        controlPercentage = 12,
        hierarchyRank = 3,
        scopeDescription = "Review-only control: inspect student decks & add review grades/notes. No template or team access."
    ),
    EDITOR(
        label = "EDITOR • TEMPLATES",
        shortBadge = "12% EDITOR",
        firestoreRole = "EDITOR",
        controlPercentage = 12,
        hierarchyRank = 3,
        scopeDescription = "Content curator: create & manage curated topic templates. No access to student submissions or team roles."
    ),
    STUDENT(
        label = "STUDENT",
        shortBadge = "CREATOR",
        firestoreRole = "STUDENT",
        controlPercentage = 0,
        hierarchyRank = 4,
        scopeDescription = "Standard creator account: build AI presentations, collaborate live, & share classroom QR codes."
    );

    val hasAdminAccess: Boolean
        get() = this != STUDENT

    val isOwner: Boolean
        get() = this == OWNER

    val isHackerRoot: Boolean
        get() = this == OWNER

    val canModerateDecks: Boolean
        get() = this == OWNER || this == ADMIN || this == SUB_ADMIN || this == MODERATOR

    val canFeatureDecks: Boolean
        get() = this == OWNER || this == ADMIN

    val canManageTemplates: Boolean
        get() = this == OWNER || this == ADMIN || this == SUB_ADMIN || this == EDITOR

    val canManageTeam: Boolean
        get() = this == OWNER || this == ADMIN

    val canAppointHalfAdmin: Boolean
        get() = this == OWNER

    val canDeleteAnyDeck: Boolean
        get() = this == OWNER

    val canEditGlobalSettings: Boolean
        get() = this == OWNER

    val canSendBroadcasts: Boolean
        get() = this == OWNER

    fun assignableRoles(): List<UserRole> = when (this) {
        OWNER -> listOf(ADMIN, SUB_ADMIN, MODERATOR, EDITOR)
        ADMIN -> listOf(SUB_ADMIN, MODERATOR, EDITOR)
        else -> emptyList()
    }

    fun canRevoke(target: UserRole): Boolean = when (this) {
        OWNER -> target != OWNER
        ADMIN -> target == SUB_ADMIN || target == MODERATOR || target == EDITOR
        else -> false
    }

    companion object {
        fun fromFirestoreRole(
            raw: String?,
            defaultRole: UserRole = STUDENT
        ): UserRole = when (raw?.trim()?.uppercase()) {
            "OWNER", "HACKER", "HACKER_ROLE", "HACKER ROLE" -> OWNER
            "HALF_ADMIN", "ADMIN" -> ADMIN
            "SUB_ADMIN" -> SUB_ADMIN
            "MODERATOR" -> MODERATOR
            "EDITOR" -> EDITOR
            "STUDENT" -> STUDENT
            else -> defaultRole
        }
    }
}

object AyzenixIdCardHelper {
    const val OWNER_ID_CARD_NUMBER = "AYZ-HCK-0001"

    fun rolePrefix(role: UserRole): String = when (role) {
        UserRole.OWNER -> "AYZ-HCK"
        UserRole.ADMIN -> "AYZ-ADM"
        UserRole.SUB_ADMIN -> "AYZ-SUB"
        UserRole.MODERATOR -> "AYZ-MOD"
        UserRole.EDITOR -> "AYZ-EDT"
        UserRole.STUDENT -> "AYZ-STU"
    }

    fun normalize(raw: String): String =
        raw.trim()
            .uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' }
            .take(24)

    fun isValidCustomFormat(raw: String): Boolean {
        val clean = normalize(raw)
        return clean.length in 4..24 && clean.matches(Regex("^[A-Z0-9][A-Z0-9\\-_]{2,22}[A-Z0-9]$"))
    }

    fun generateDeterministic(role: UserRole, seed: String): String {
        if (role == UserRole.OWNER) return OWNER_ID_CARD_NUMBER
        val cleanSeed = seed.trim().lowercase().ifBlank { role.firestoreRole.lowercase() }
        var hash = 17
        for (ch in cleanSeed) {
            hash = ((hash * 31) + ch.code) and 0x7FFFFFFF
        }
        val fourDigits = (hash % 9000) + 1000
        return "${rolePrefix(role)}-$fourDigits"
    }

    fun resolve(role: UserRole, explicit: String?, seed: String): String {
        if (role == UserRole.OWNER) {
            val clean = normalize(explicit.orEmpty())
            return if (clean.length >= 4) clean else OWNER_ID_CARD_NUMBER
        }
        val clean = normalize(explicit.orEmpty())
        return if (clean.length >= 4) clean else generateDeterministic(role, seed)
    }
}

@Keep
@IgnoreExtraProperties
data class AdminUserRecord(
    @DocumentId val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "HALF_ADMIN",
    val idCardNumber: String = "",
    val grantedBy: String = "",
    val inviteId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromFirestoreRole(role, defaultRole = UserRole.ADMIN)
    fun resolvedIdCardNumber(): String = AyzenixIdCardHelper.resolve(
        role = resolvedRole(),
        explicit = idCardNumber,
        seed = uid.ifBlank { email }
    )
}

@Keep
@IgnoreExtraProperties
data class AdminInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "HALF_ADMIN",
    val idCardNumber: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromFirestoreRole(role, defaultRole = UserRole.ADMIN)
    fun resolvedIdCardNumber(): String = AyzenixIdCardHelper.resolve(
        role = resolvedRole(),
        explicit = idCardNumber,
        seed = email.ifBlank { id }
    )
}

// --- ONLINE STUDY & LIVE TEACHING HUB MODELS ---

enum class StudyTrack(
    val displayName: String,
    val shortBadge: String,
    val subtitle: String,
    val defaultPptTopic: String
) {
    ALL_IN_ONE(
        displayName = "All-In-One Live",
        shortBadge = "BOOTCAMP",
        subtitle = "PPT Creation + Cybersecurity + Coding Live Workshop",
        defaultPptTopic = "Full-Stack Coding, Cybersecurity & Modern Presentation Mastery"
    ),
    PPT_MASTERY(
        displayName = "PPT Creation",
        shortBadge = "PPT LAB",
        subtitle = "Slide Design, Visual Hierarchy, Voice-Over Sync & Export",
        defaultPptTopic = "High-Impact 16:9 Presentation Design & Storytelling"
    ),
    CYBERSECURITY(
        displayName = "Cybersecurity",
        shortBadge = "CYBER SEC",
        subtitle = "Zero-Trust Rules, OWASP Top 10, Encryption & Network Defense",
        defaultPptTopic = "Zero-Trust Architecture & OWASP Top 10 Security Defense"
    ),
    CODING(
        displayName = "Coding Lab",
        shortBadge = "CODING",
        subtitle = "Kotlin Compose, Python Automation, APIs & Clean Architecture",
        defaultPptTopic = "Modern Kotlin Jetpack Compose & Clean App Architecture"
    );

    companion object {
        fun fromRaw(raw: String?): StudyTrack =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: ALL_IN_ONE
    }
}

enum class StudySessionStatus(val label: String) {
    LIVE("LIVE NOW"),
    SCHEDULED("UPCOMING"),
    ARCHIVED("ENDED");

    companion object {
        fun fromRaw(raw: String?): StudySessionStatus =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: LIVE
    }
}

enum class LiveStageMode(val label: String) {
    STAGE("Cam & Stage"),
    WHITEBOARD("Whiteboard"),
    SLIDES("Live Slides"),
    CODE("Code Lab");

    companion object {
        fun fromRaw(raw: String?): LiveStageMode =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: STAGE
    }
}

data class WhiteboardPoint(val x: Float, val y: Float)

data class WhiteboardStroke(
    val colorKey: String = "CYAN",
    val points: List<WhiteboardPoint> = emptyList()
) {
    companion object {
        private val STROKE_REGEX = Regex("""\{"c":"([A-Za-z0-9_]+)","pts":\[(\[[^}]*])]}""")
        private val POINT_REGEX = Regex("""\[(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)]""")

        fun encodeList(strokes: List<WhiteboardStroke>): String {
            val validStrokes = strokes.takeLast(45).filter { it.points.size >= 2 }
            if (validStrokes.isEmpty()) return ""
            return validStrokes.joinToString(prefix = "[", postfix = "]", separator = ",") { stroke ->
                val cleanColor = stroke.colorKey.uppercase().filter { it.isLetterOrDigit() || it == '_' }
                    .ifBlank { "CYAN" }
                    .take(16)
                val ptsStr = stroke.points.take(120).joinToString(prefix = "[", postfix = "]", separator = ",") { pt ->
                    val rx = ((pt.x * 1000f).toInt() / 1000.0).coerceIn(0.0, 1.0)
                    val ry = ((pt.y * 1000f).toInt() / 1000.0).coerceIn(0.0, 1.0)
                    "[$rx,$ry]"
                }
                """{"c":"$cleanColor","pts":$ptsStr}"""
            }.take(24500)
        }

        fun decodeList(raw: String): List<WhiteboardStroke> {
            if (raw.isBlank()) return emptyList()
            return STROKE_REGEX.findAll(raw).mapNotNull { match ->
                val colorKey = match.groupValues[1]
                val ptsBlock = match.groupValues[2]
                val pts = POINT_REGEX.findAll(ptsBlock).mapNotNull { pm ->
                    val x = pm.groupValues[1].toFloatOrNull()?.coerceIn(0f, 1f) ?: return@mapNotNull null
                    val y = pm.groupValues[2].toFloatOrNull()?.coerceIn(0f, 1f) ?: return@mapNotNull null
                    WhiteboardPoint(x, y)
                }.toList()
                if (pts.size < 2) null else WhiteboardStroke(colorKey = colorKey, points = pts)
            }.toList()
        }
    }
}

data class LiveSlideStagePayload(
    val deckTitle: String = "",
    val slideIndex: Int = 0,
    val slideCount: Int = 1,
    val slideTitle: String = "",
    val slideSubtitle: String = "",
    val highlightMetric: String = "",
    val highlightLabel: String = "",
    val bullets: List<String> = emptyList(),
    val speakerNotes: String = ""
) {
    fun encode(): String {
        if (slideTitle.isBlank() && deckTitle.isBlank()) return ""
        return org.json.JSONObject().apply {
            put("deckTitle", deckTitle.take(120))
            put("slideIndex", slideIndex.coerceAtLeast(0))
            put("slideCount", slideCount.coerceAtLeast(1))
            put("slideTitle", slideTitle.take(150))
            put("slideSubtitle", slideSubtitle.take(200))
            put("highlightMetric", highlightMetric.take(40))
            put("highlightLabel", highlightLabel.take(80))
            put("speakerNotes", speakerNotes.take(450))
            val bArr = org.json.JSONArray()
            bullets.take(6).forEach { bArr.put(it.take(220)) }
            put("bullets", bArr)
        }.toString().take(9500)
    }

    companion object {
        fun decode(raw: String): LiveSlideStagePayload? {
            if (raw.isBlank()) return null
            return runCatching {
                val obj = org.json.JSONObject(raw)
                val bArr = obj.optJSONArray("bullets")
                val bulletsList = if (bArr != null) {
                    (0 until bArr.length()).mapNotNull { i ->
                        bArr.optString(i, "").takeIf { it.isNotBlank() }
                    }
                } else emptyList()
                LiveSlideStagePayload(
                    deckTitle = obj.optString("deckTitle", ""),
                    slideIndex = obj.optInt("slideIndex", 0),
                    slideCount = obj.optInt("slideCount", 1).coerceAtLeast(1),
                    slideTitle = obj.optString("slideTitle", ""),
                    slideSubtitle = obj.optString("slideSubtitle", ""),
                    highlightMetric = obj.optString("highlightMetric", ""),
                    highlightLabel = obj.optString("highlightLabel", ""),
                    bullets = bulletsList,
                    speakerNotes = obj.optString("speakerNotes", "")
                )
            }.getOrNull()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val instructorUid: String = "",
    val instructorName: String = "",
    val title: String = "",
    val track: String = StudyTrack.ALL_IN_ONE.name,
    val liveStatus: String = StudySessionStatus.LIVE.name,
    val blackboardNotes: String = "",
    val codeSnippet: String = "",
    val meetingLink: String = "",
    val pptTopicHint: String = "",
    val inAppRoomEnabled: Boolean = true,
    val cameraLive: Boolean = false,
    val micLive: Boolean = false,
    val liveStageMode: String = LiveStageMode.STAGE.name,
    val liveTranscriptLine: String = "",
    val whiteboardJson: String = "",
    val liveSlidePayloadJson: String = "",
    val recapDeckId: String = "",
    val recapJoinCode: String = "",
    val recapDeckTitle: String = "",
    val recapSlideCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTrack(): StudyTrack = StudyTrack.fromRaw(track)
    fun resolvedStatus(): StudySessionStatus = StudySessionStatus.fromRaw(liveStatus)
    fun resolvedStageMode(): LiveStageMode = LiveStageMode.fromRaw(liveStageMode)
    fun hasRecapPpt(): Boolean =
        (recapDeckId.isNotBlank() || recapJoinCode.isNotBlank()) && recapSlideCount > 0L
}

@Keep
@IgnoreExtraProperties
data class StudyParticipant(
    val sessionId: String = "",
    val uid: String = "",
    val displayName: String = "",
    val roleLabel: String = "STUDENT",
    val handRaised: Boolean = false,
    val micActive: Boolean = false,
    val cameraActive: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyDoubt(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val sessionInstructorUid: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val question: String = "",
    val instructorReply: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StudyLesson(
    val id: String,
    val track: StudyTrack,
    val level: String,
    val durationLabel: String,
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val codeOrCommandExample: String,
    val pptPracticeTopic: String
)

val STUDY_CURRICULUM_LESSONS: List<StudyLesson> = listOf(
    StudyLesson(
        id = "ppt_1",
        track = StudyTrack.PPT_MASTERY,
        level = "Beginner",
        durationLabel = "15 min",
        title = "6x6 Rule, Contrast & Visual Hierarchy",
        summary = "Design crisp 16:9 slides that audiences scan in 3 seconds without cluttered paragraphs.",
        keyPoints = listOf(
            "Keep max 3-4 bullets per slide, under 12 words each",
            "Use 1 strong focal KPI metric or hero photograph per slide",
            "Alternate SPLIT_PHOTO_RIGHT, METRICS_HIGHLIGHT & COMPARISON layouts"
        ),
        codeOrCommandExample = """
            // Slide Storyboard Blueprint
            Slide 1 (COVER): Hook Title + Presenter Name + Roll No.
            Slide 2 (METRICS): 1 Hero Stat + 3 Evidence Points
            Slide 3 (COMPARISON): Problem vs Solution Matrix
            Slide 4 (CLOSING): Action Takeaway + Q&A
        """.trimIndent(),
        pptPracticeTopic = "Visual Hierarchy and Executive Slide Storytelling"
    ),
    StudyLesson(
        id = "ppt_2",
        track = StudyTrack.PPT_MASTERY,
        level = "Pro",
        durationLabel = "20 min",
        title = "AI Voice-Over Sync & Live Stage Delivery",
        summary = "Combine recorded voice notes, synchronized bullet cues, and clean PPTX/PDF handouts.",
        keyPoints = listOf(
            "Record 15-25 sec natural voice narration per slide",
            "Run AI Sync to generate timed captions and bullet highlights",
            "Export .PPTX for editable stage projection and .PDF for WhatsApp handouts"
        ),
        codeOrCommandExample = """
            // Presenter Checklist Before Going Live
            [1] Check 16:9 aspect ratio on Slide Preview Carousel
            [2] Auto-Refine Layout if text wraps near image edge
            [3] Attach Voice-Over & Verify Synced Captions
            [4] Export both PPTX + PDF to Downloads/AYZENIX
        """.trimIndent(),
        pptPracticeTopic = "Mastering Live Presentations with Synchronized Voice-Over"
    ),
    StudyLesson(
        id = "cyber_1",
        track = StudyTrack.CYBERSECURITY,
        level = "Core Security",
        durationLabel = "25 min",
        title = "Zero-Trust Firestore Rules & Auth Verification",
        summary = "Stop unauthorized data leaks by enforcing fail-closed rules, strict ownership, and schema checks.",
        keyPoints = listOf(
            "Always fail closed at root: allow read, write: if false;",
            "Verify request.auth.uid == resource.data.userId on reads/updates",
            "Use keys().hasAll() + hasOnly() + email_verified == true for admin roles"
        ),
        codeOrCommandExample = """
            match /presentations/{deckId} {
              allow get: if request.auth != null &&
                resource.data.userId == request.auth.uid;
              allow create: if request.auth != null &&
                request.resource.data.userId == request.auth.uid &&
                request.resource.data.status in ['DRAFT', 'GENERATED'];
            }
        """.trimIndent(),
        pptPracticeTopic = "Zero-Trust Cloud Database Security & RBAC Rules"
    ),
    StudyLesson(
        id = "cyber_2",
        track = StudyTrack.CYBERSECURITY,
        level = "Applied Defense",
        durationLabel = "30 min",
        title = "OWASP Top 10, Hashing & API Secret Hygiene",
        summary = "Understand injection defense, JWT/OAuth token safety, and preventing hardcoded secrets.",
        keyPoints = listOf(
            "Never hardcode API keys or tokens inside Kotlin or git repos",
            "Parameterize every SQL/NoSQL query (Room @Query / typed SDKs)",
            "Enforce HTTPS/TLS, App Check attestation & least-privilege permissions"
        ),
        codeOrCommandExample = """
            # Check TLS certificate & HTTP security headers
            curl -I https://example.com
            # Safe parameterized Room query (prevents SQLi)
            @Query("SELECT * FROM history WHERE userId = :uid")
            fun observeByUser(uid: String): Flow<List<HistoryEntity>>
        """.trimIndent(),
        pptPracticeTopic = "OWASP Top 10 Web and Mobile Security Essentials"
    ),
    StudyLesson(
        id = "code_1",
        track = StudyTrack.CODING,
        level = "Android / Kotlin",
        durationLabel = "25 min",
        title = "Kotlin Coroutines, StateFlow & Jetpack Compose",
        summary = "Build reactive, crash-free UIs with unidirectional state flow and sealed UI states.",
        keyPoints = listOf(
            "Keep immutable UI state in MutableStateFlow<UiState>",
            "Collect safely in Compose with collectAsStateWithLifecycle()",
            "Run network & file I/O on Dispatchers.IO without blocking Main thread"
        ),
        codeOrCommandExample = """
            sealed interface StudyUiState {
                data object Loading : StudyUiState
                data class Ready(val sessions: List<StudySession>) : StudyUiState
            }
            // In Compose:
            val state by viewModel.uiState.collectAsStateWithLifecycle()
        """.trimIndent(),
        pptPracticeTopic = "Modern Android Development with Kotlin Coroutines and Compose"
    ),
    StudyLesson(
        id = "code_2",
        track = StudyTrack.CODING,
        level = "Python & APIs",
        durationLabel = "20 min",
        title = "Python Automation, JSON APIs & Rate-Limit Resilience",
        summary = "Write clean Python scripts for security scanning, data parsing, and resilient REST clients.",
        keyPoints = listOf(
            "Validate HTTP status codes & set explicit request timeouts",
            "Parse structured JSON safely with schema checks & defaults",
            "Use exponential backoff when handling HTTP 429 rate limits"
        ),
        codeOrCommandExample = """
            import requests

            def fetch_json_safe(url: str) -> dict:
                resp = requests.get(url, timeout=10)
                resp.raise_for_status()
                return resp.json()
        """.trimIndent(),
        pptPracticeTopic = "Python Backend Automation and Secure REST APIs"
    )
)

enum class SupportCategory(val label: String, val hint: String) {
    BUG_REPORT("Bug Report", "Report a crash, visual glitch, or export bug"),
    FEATURE_REQUEST("Feature Idea", "Suggest a new tool, layout, or workflow"),
    EXPORT_HELP("Export Help", "Questions about .PPTX or .PDF formatting"),
    STUDY_SUPPORT("Online Study", "Help with Live Study Hub, doubts, or lessons"),
    GENERAL_FEEDBACK("Feedback", "Share your overall AYZENIX experience");

    companion object {
        fun fromRaw(raw: String?): SupportCategory =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: GENERAL_FEEDBACK
    }
}

enum class SupportPriority(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): SupportPriority =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: NORMAL
    }
}

enum class SupportTicketStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): SupportTicketStatus =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val category: String = SupportCategory.GENERAL_FEEDBACK.name,
    val priority: String = SupportPriority.NORMAL.name,
    val status: String = SupportTicketStatus.OPEN.name,
    val rating: Long = 5L,
    val subject: String = "",
    val message: String = "",
    val deviceSummary: String = "",
    val adminReply: String = "",
    val repliedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): SupportCategory = SupportCategory.fromRaw(category)
    fun resolvedPriority(): SupportPriority = SupportPriority.fromRaw(priority)
    fun resolvedStatus(): SupportTicketStatus = SupportTicketStatus.fromRaw(status)
    fun safeRatingInt(): Int = rating.toInt().coerceIn(1, 5)
}

data class SupportFaqItem(
    val id: String,
    val question: String,
    val answer: String,
    val categoryTag: String
)

val AYZENIX_SUPPORT_FAQS: List<SupportFaqItem> = listOf(
    SupportFaqItem(
        id = "faq_export",
        question = "Where are my exported PPTX & PDF files saved?",
        answer = "Downloads go directly into your phone's Downloads/AYZENIX folder (or any folder you pick via Save As). During packaging, the Export Progress bar shows live progress for every slide.",
        categoryTag = "Export"
    ),
    SupportFaqItem(
        id = "faq_resume",
        question = "How do I resume editing slides from where I left off?",
        answer = "While viewing or editing any deck, tap the bookmark icon or 'Save & Resume Later'. A 'Resume Editing Presentation' card appears on the Home screen showing your saved slide number.",
        categoryTag = "Workspace"
    ),
    SupportFaqItem(
        id = "faq_voice",
        question = "How does Voice-Over & AI Audio Sync work?",
        answer = "Open any deck, record your voice-over per slide, then tap 'Sync AI Audio' to align timed captions and highlighted bullet points for smooth continuous playback.",
        categoryTag = "Audio"
    ),
    SupportFaqItem(
        id = "faq_study",
        question = "How do I join or host Live Online Study classes?",
        answer = "Tap 'Live Online Study Hub' on Home or open Studio -> Online Study. Mentors can go live with blackboard notes, code snippets & Meet links, and students can ask real-time doubts.",
        categoryTag = "Study Hub"
    ),
    SupportFaqItem(
        id = "faq_qr",
        question = "How can classmates view my slides with a QR code?",
        answer = "Inside any deck, generate a 6-character Classroom Join Code & QR card. Any signed-in student can scan or enter the code from 'My Decks' to preview your presentation.",
        categoryTag = "Sharing"
    )
)

@Keep
@IgnoreExtraProperties
data class DownloadStats(
    @DocumentId val id: String = "app_downloads",
    val totalDownloads: Long = 0L,
    val lastDownloadAtMs: Long = 0L,
    val latestDeviceLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class WebsiteDownloadEvent(
    @DocumentId val id: String = "",
    val deviceLabel: String = "Android Phone",
    val platform: String = "Android",
    val versionName: String = "30.0.0",
    val source: String = "Website Direct",
    val downloadedAtMs: Long = 0L
)


