package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// FlashMind Spatial Graphite Studio Tokens (Matte Architectural Carbon + Warm Gold + Crisp Aqua)
val StudioVoid = Color(0xFF0B0C10)
val StudioGraphite = Color(0xFF12141B)
val StudioSurface = Color(0xFF171A23)
val StudioElevated = Color(0xFF1F2330)
val StudioHairline = Color(0xFFFFFFFF).copy(alpha = 0.09f)

// Compatibility Aliases mapped smoothly into FlashMind's Architectural Canvas
val CyberVoid = StudioVoid
val CyberObsidian = StudioGraphite
val CyberCard = StudioSurface
val CyberCardElevated = StudioElevated
val CyberBorder = Color(0xFF2B3040)

// Translucent Studio Layer Tokens
val GlassSurface = StudioSurface.copy(alpha = 0.88f)
val GlassSurfaceElevated = StudioElevated.copy(alpha = 0.94f)
val GlassChrome = StudioVoid.copy(alpha = 0.92f)
val GlassDialog = StudioGraphite.copy(alpha = 0.96f)
val GlassSpecularHighlight = Color.White.copy(alpha = 0.14f)

val NeonCyan = Color(0xFF38BDF8)
val NeonCyanGlow = Color(0xFF7DD3FC)
val NeonCyanSoft = Color(0xFF0C2438)
val ElectricBlue = Color(0xFF3B82F6)

val NeonCrimson = Color(0xFFFB7185)
val NeonCrimsonGlow = Color(0xFFFDA4AF)
val NeonCrimsonSoft = Color(0xFF38121E)

val PlasmaViolet = Color(0xFF818CF8)
val PlasmaVioletSoft = Color(0xFF1E1F3B)

val EmeraldAccent = Color(0xFF2EE6A6)
val EmeraldSoft = Color(0xFF0D3329)
val HackerMatrixGreen = Color(0xFF22E58A)
val HackerMatrixBright = Color(0xFF39FF14)
val HackerMatrixDeep = Color(0xFF052E1E)
val HackerCharcoal = Color(0xFF090C0B)
val HackerCharcoalSurface = Color(0xFF101513)
val HackerCharcoalCard = Color(0xFF151C19)
val HackerCharcoalBorder = Color(0xFF1F3D2F)
val HackerAmberWarn = Color(0xFFFFB020)
val HackerAlertRed = Color(0xFFFF3860)

val StudioAmber = Color(0xFFFFC83D)
val StudioAmberSoft = Color(0xFF332609)
val StarAmber = Color(0xFFFBBF24)
val RoyalIndigo = Color(0xFF6366F1)

val CoralError = Color(0xFFFB7185)
val CoralErrorSoft = Color(0xFF3D131E)

val TextPrimaryDark = Color(0xFFF4F5F8)
val TextSecondaryDark = Color(0xFF9EA5B8)

val IvoryCanvas = CyberVoid
val CrispPaper = CyberCard
val SoftMist = CyberCardElevated
val LightBorder = CyberBorder
val MidnightInk = CyberVoid
val StudioSlate = CyberObsidian

val AyzenixNeonGradient = Brush.linearGradient(
    colors = listOf(StudioAmber, EmeraldAccent, NeonCyan)
)

val AyzenixSubtleSurfaceGradient = Brush.linearGradient(
    colors = listOf(
        StudioElevated.copy(alpha = 0.72f),
        StudioSurface.copy(alpha = 0.86f)
    )
)

/**
 * Selectable animated frosted-glass moods powering the entire app's surfaces and spatial canvas.
 */
enum class AyzenixGlassMood(
    val displayName: String,
    val subtitle: String,
    val backdropBaseStart: Color,
    val backdropBaseMid: Color,
    val backdropBaseEnd: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val glassTint: Color,
    val glassElevatedTint: Color,
    val glassChromeTint: Color
) {
    FLASHMIND_NOVA(
        displayName = "FlashMind Atelier",
        subtitle = "Matte architectural graphite with electric flash gold (#FFC83D) & mint aqua (#2EE6A6)",
        backdropBaseStart = Color(0xFF0B0C10),
        backdropBaseMid = Color(0xFF111319),
        backdropBaseEnd = Color(0xFF161822),
        orbPrimary = Color(0xFFFFC83D),
        orbSecondary = Color(0xFF6366F1),
        orbTertiary = Color(0xFF2EE6A6),
        accentPrimary = Color(0xFFFFC83D),
        accentSecondary = Color(0xFF2EE6A6),
        glassTint = Color(0xFF151821).copy(alpha = 0.90f),
        glassElevatedTint = Color(0xFF1C202C).copy(alpha = 0.95f),
        glassChromeTint = Color(0xFF0E1016).copy(alpha = 0.94f)
    ),
    SOLAR_VOLT(
        displayName = "Warm Obsidian",
        subtitle = "Espresso charcoal with tangerine amber, rose coral & warm champagne",
        backdropBaseStart = Color(0xFF0E0B0C),
        backdropBaseMid = Color(0xFF171214),
        backdropBaseEnd = Color(0xFF1C1418),
        orbPrimary = Color(0xFFFFB020),
        orbSecondary = Color(0xFFFB7185),
        orbTertiary = Color(0xFFFDE68A),
        accentPrimary = Color(0xFFFFB020),
        accentSecondary = Color(0xFFFB7185),
        glassTint = Color(0xFF191416).copy(alpha = 0.90f),
        glassElevatedTint = Color(0xFF231B1E).copy(alpha = 0.95f),
        glassChromeTint = Color(0xFF100C0D).copy(alpha = 0.94f)
    ),
    GLACIER_PULSE(
        displayName = "Nordic Slate",
        subtitle = "Calm slate-titanium with glacier sky (#38BDF8), iris (#818CF8) & silver",
        backdropBaseStart = Color(0xFF090D14),
        backdropBaseMid = Color(0xFF101622),
        backdropBaseEnd = Color(0xFF141D2E),
        orbPrimary = Color(0xFF38BDF8),
        orbSecondary = Color(0xFF818CF8),
        orbTertiary = Color(0xFF2DD4BF),
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        glassTint = Color(0xFF121926).copy(alpha = 0.90f),
        glassElevatedTint = Color(0xFF192233).copy(alpha = 0.95f),
        glassChromeTint = Color(0xFF0B1019).copy(alpha = 0.94f)
    ),
    HYPERNOVA_V30(
        displayName = "HyperNova Sovereign v30",
        subtitle = "Next-gen void carbon glass with razor cyber-teal, hyper-crimson & champagne gold",
        backdropBaseStart = Color(0xFF03040A),
        backdropBaseMid = Color(0xFF0B1020),
        backdropBaseEnd = Color(0xFF190718),
        orbPrimary = Color(0xFF00F5D4),
        orbSecondary = Color(0xFFFF1E6E),
        orbTertiary = Color(0xFFFFE29A),
        accentPrimary = Color(0xFF00F5D4),
        accentSecondary = Color(0xFFFF1E6E),
        glassTint = Color(0xFF080D1C).copy(alpha = 0.56f),
        glassElevatedTint = Color(0xFF111936).copy(alpha = 0.68f),
        glassChromeTint = Color(0xFF040712).copy(alpha = 0.72f)
    ),
    AETHER_SINGULARITY_V25(
        displayName = "Aether Singularity v25",
        subtitle = "Deep obsidian singularity with ionized cyan, hyper-rose & champagne gold",
        backdropBaseStart = Color(0xFF010206),
        backdropBaseMid = Color(0xFF050D22),
        backdropBaseEnd = Color(0xFF13061F),
        orbPrimary = Color(0xFF00E5FF),
        orbSecondary = Color(0xFFFF2A85),
        orbTertiary = Color(0xFFFFE082),
        accentPrimary = Color(0xFF00E5FF),
        accentSecondary = Color(0xFFFF2A85),
        glassTint = Color(0xFF060E21).copy(alpha = 0.54f),
        glassElevatedTint = Color(0xFF0F1D3D).copy(alpha = 0.66f),
        glassChromeTint = Color(0xFF020714).copy(alpha = 0.62f)
    ),
    QUANTUM_INFINITY_V20(
        displayName = "Quantum Infinity v20",
        subtitle = "Infinite hyper-drive obsidian with quantum cyan, plasma ultraviolet & starlight gold",
        backdropBaseStart = Color(0xFF010207),
        backdropBaseMid = Color(0xFF050B1E),
        backdropBaseEnd = Color(0xFF0B0620),
        orbPrimary = Color(0xFF00F0FF),
        orbSecondary = Color(0xFFB026FF),
        orbTertiary = Color(0xFFFFD166),
        accentPrimary = Color(0xFF00F0FF),
        accentSecondary = Color(0xFFB026FF),
        glassTint = Color(0xFF070E20).copy(alpha = 0.52f),
        glassElevatedTint = Color(0xFF101B36).copy(alpha = 0.64f),
        glassChromeTint = Color(0xFF030714).copy(alpha = 0.60f)
    ),
    TITANIUM_V15(
        displayName = "Titanium v15",
        subtitle = "Quantum titanium obsidian with electric cyan & solar amber",
        backdropBaseStart = Color(0xFF02040A),
        backdropBaseMid = Color(0xFF081226),
        backdropBaseEnd = Color(0xFF0D0E26),
        orbPrimary = Color(0xFF00F0FF),
        orbSecondary = Color(0xFFFFC857),
        orbTertiary = Color(0xFF7C3AED),
        accentPrimary = Color(0xFF00F0FF),
        accentSecondary = Color(0xFFFFC857),
        glassTint = Color(0xFF0A1428).copy(alpha = 0.50f),
        glassElevatedTint = Color(0xFF132240).copy(alpha = 0.62f),
        glassChromeTint = Color(0xFF050B18).copy(alpha = 0.58f)
    ),
    APEX_OMNI_V10(
        displayName = "Apex Omni v10",
        subtitle = "Obsidian midnight glass with titanium gold & hyper-mint neon",
        backdropBaseStart = Color(0xFF03050C),
        backdropBaseMid = Color(0xFF0B1124),
        backdropBaseEnd = Color(0xFF130B28),
        orbPrimary = Color(0xFFFFC857),
        orbSecondary = Color(0xFF00F5D4),
        orbTertiary = Color(0xFFA855F7),
        accentPrimary = Color(0xFFFFC857),
        accentSecondary = Color(0xFF00F5D4),
        glassTint = Color(0xFF0B1224).copy(alpha = 0.48f),
        glassElevatedTint = Color(0xFF14203E).copy(alpha = 0.60f),
        glassChromeTint = Color(0xFF060A18).copy(alpha = 0.56f)
    ),
    HYPERNOVA_V5(
        displayName = "HyperNova v5",
        subtitle = "Royal ultraviolet frost with solar gold & aqua glow",
        backdropBaseStart = Color(0xFF070416),
        backdropBaseMid = Color(0xFF150A36),
        backdropBaseEnd = Color(0xFF230B2E),
        orbPrimary = Color(0xFFFFD166),
        orbSecondary = Color(0xFFA855F7),
        orbTertiary = Color(0xFF2EE6D6),
        accentPrimary = Color(0xFFFFD166),
        accentSecondary = Color(0xFF2EE6D6),
        glassTint = Color(0xFF160E36).copy(alpha = 0.46f),
        glassElevatedTint = Color(0xFF22164D).copy(alpha = 0.58f),
        glassChromeTint = Color(0xFF0E0826).copy(alpha = 0.54f)
    ),
    SOLAR_EMBER_V5(
        displayName = "Solar Ember v5",
        subtitle = "Volcanic plum glass with tangerine gold & rose neon",
        backdropBaseStart = Color(0xFF0E050A),
        backdropBaseMid = Color(0xFF260B15),
        backdropBaseEnd = Color(0xFF1D0F2D),
        orbPrimary = Color(0xFFFF8A3D),
        orbSecondary = Color(0xFFFF4D8D),
        orbTertiary = Color(0xFFFFD166),
        accentPrimary = Color(0xFFFF9F43),
        accentSecondary = Color(0xFFFF4D8D),
        glassTint = Color(0xFF220D1A).copy(alpha = 0.46f),
        glassElevatedTint = Color(0xFF331426).copy(alpha = 0.58f),
        glassChromeTint = Color(0xFF160811).copy(alpha = 0.54f)
    ),
    NEON_MATRIX_V5(
        displayName = "Neon Matrix v5",
        subtitle = "Electric mint cyber-grid & deep obsidian glass",
        backdropBaseStart = Color(0xFF02090C),
        backdropBaseMid = Color(0xFF052023),
        backdropBaseEnd = Color(0xFF0A172B),
        orbPrimary = Color(0xFF22E58A),
        orbSecondary = Color(0xFF06B6D4),
        orbTertiary = Color(0xFF6366F1),
        accentPrimary = Color(0xFF22E58A),
        accentSecondary = Color(0xFF00D4FF),
        glassTint = Color(0xFF071D20).copy(alpha = 0.44f),
        glassElevatedTint = Color(0xFF0E2F34).copy(alpha = 0.56f),
        glassChromeTint = Color(0xFF041315).copy(alpha = 0.50f)
    ),
    LIQUID_PRISM(
        displayName = "Liquid Prism",
        subtitle = "Iridescent aqua & ultraviolet crystal mist",
        backdropBaseStart = Color(0xFF030B17),
        backdropBaseMid = Color(0xFF0A1F38),
        backdropBaseEnd = Color(0xFF1A1038),
        orbPrimary = Color(0xFF38BDF8),
        orbSecondary = Color(0xFFA855F7),
        orbTertiary = Color(0xFFEC4899),
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFFA855F7),
        glassTint = Color(0xFF0D1B36).copy(alpha = 0.42f),
        glassElevatedTint = Color(0xFF182C52).copy(alpha = 0.54f),
        glassChromeTint = Color(0xFF081226).copy(alpha = 0.48f)
    ),
    CRIMSON_ECLIPSE(
        displayName = "Crimson Pulse",
        subtitle = "Smoked ruby glass with violet neon waves",
        backdropBaseStart = Color(0xFF0B040D),
        backdropBaseMid = Color(0xFF1F0A1E),
        backdropBaseEnd = Color(0xFF110C29),
        orbPrimary = Color(0xFFFF2E54),
        orbSecondary = Color(0xFF9333EA),
        orbTertiary = Color(0xFFF59E0B),
        accentPrimary = Color(0xFFFF4D6D),
        accentSecondary = Color(0xFF00D4FF),
        glassTint = Color(0xFF1C0D22).copy(alpha = 0.44f),
        glassElevatedTint = Color(0xFF2B1433).copy(alpha = 0.56f),
        glassChromeTint = Color(0xFF120816).copy(alpha = 0.50f)
    ),
    COSMIC_SAPPHIRE(
        displayName = "Midnight Crystal",
        subtitle = "Ultra-clear sapphire frost & starlight",
        backdropBaseStart = Color(0xFF020612),
        backdropBaseMid = Color(0xFF091A3A),
        backdropBaseEnd = Color(0xFF0D254F),
        orbPrimary = Color(0xFF60A5FA),
        orbSecondary = Color(0xFF22D3EE),
        orbTertiary = Color(0xFF818CF8),
        accentPrimary = Color(0xFF60A5FA),
        accentSecondary = Color(0xFF22D3EE),
        glassTint = Color(0xFF0B1936).copy(alpha = 0.40f),
        glassElevatedTint = Color(0xFF132752).copy(alpha = 0.52f),
        glassChromeTint = Color(0xFF061026).copy(alpha = 0.46f)
    ),
    AURORA_CYBER(
        displayName = "Classic Cyber v2",
        subtitle = "Original electric cyan & laser crimson",
        backdropBaseStart = Color(0xFF030713),
        backdropBaseMid = Color(0xFF08142B),
        backdropBaseEnd = Color(0xFF130922),
        orbPrimary = Color(0xFF00D4FF),
        orbSecondary = Color(0xFF7C3AED),
        orbTertiary = Color(0xFFFF2E54),
        accentPrimary = Color(0xFF00D4FF),
        accentSecondary = Color(0xFFFF2E54),
        glassTint = Color(0xFF0B1428).copy(alpha = 0.44f),
        glassElevatedTint = Color(0xFF142342).copy(alpha = 0.56f),
        glassChromeTint = Color(0xFF070E20).copy(alpha = 0.48f)
    );

    companion object {
        fun fromRaw(raw: String?): AyzenixGlassMood =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: HYPERNOVA_V30
    }
}
