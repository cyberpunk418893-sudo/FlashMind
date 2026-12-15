package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.DevicePerformanceProfile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tracks whether a parent composable already hosts the live animated [AyzenixAmbientBackdrop],
 * preventing nested screens from painting over the persistent shared aurora canvas.
 */
val LocalIsInsideAyzenixBackdrop = compositionLocalOf { false }

/**
 * When true, disables continuous aurora/shimmer infinite animations for maximum smoothness & battery life.
 */
val LocalReduceMotionBackdrop = compositionLocalOf { false }

private data class BackdropParticle(
    val xFraction: Float,
    val yOffsetFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val driftAmplitude: Float,
    val phaseOffset: Float,
    val colorSlot: Int
)

private val BACKDROP_PARTICLES = listOf(
    BackdropParticle(0.12f, 0.14f, 2.2f, 1.0f, 18f, 0.1f, 0),
    BackdropParticle(0.28f, 0.42f, 3.0f, 0.75f, 22f, 1.2f, 1),
    BackdropParticle(0.45f, 0.22f, 1.8f, 1.2f, 14f, 2.4f, 2),
    BackdropParticle(0.67f, 0.68f, 2.6f, 0.85f, 24f, 0.7f, 0),
    BackdropParticle(0.84f, 0.30f, 3.2f, 0.95f, 20f, 3.1f, 2),
    BackdropParticle(0.19f, 0.78f, 2.0f, 1.15f, 16f, 4.0f, 1),
    BackdropParticle(0.54f, 0.86f, 2.8f, 0.7f, 26f, 1.9f, 0),
    BackdropParticle(0.75f, 0.12f, 1.9f, 1.25f, 15f, 5.2f, 1),
    BackdropParticle(0.91f, 0.56f, 2.4f, 0.9f, 18f, 2.8f, 2),
    BackdropParticle(0.36f, 0.62f, 1.7f, 1.3f, 12f, 0.5f, 0),
    BackdropParticle(0.62f, 0.37f, 2.5f, 0.8f, 21f, 3.6f, 2),
    BackdropParticle(0.08f, 0.52f, 2.1f, 1.05f, 17f, 4.7f, 0),
    BackdropParticle(0.49f, 0.08f, 2.9f, 0.88f, 20f, 2.1f, 1),
    BackdropParticle(0.80f, 0.88f, 2.2f, 1.1f, 15f, 1.5f, 2)
)

/**
 * Renders the dual-tone FlashMind brand wordmark ("Flash" + "Mind") synced with the active visual mood.
 */
@Composable
fun AyzenixLogoWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    brandName: String = "FlashMind"
) {
    val mood = LocalAyzenixGlassMood.current
    val firstColor by animateColorAsState(Color.White, tween(450), label = "logo_c1")
    val secondColor by animateColorAsState(mood.accentPrimary, tween(450), label = "logo_c2")
    val cleanBrand = brandName.trim().ifBlank { "FlashMind" }
    val splitIndex = if (cleanBrand.equals("AYZENIX", ignoreCase = true)) {
        3
    } else if (cleanBrand.equals("FlashMind", ignoreCase = true)) {
        5
    } else {
        (cleanBrand.length / 2).coerceAtLeast(1)
    }
    val prefix = cleanBrand.take(splitIndex)
    val suffix = cleanBrand.drop(splitIndex)

    val styled = buildAnnotatedString {
        withStyle(SpanStyle(color = firstColor, fontWeight = FontWeight.ExtraBold)) {
            append(prefix)
        }
        if (suffix.isNotEmpty()) {
            withStyle(SpanStyle(color = secondColor, fontWeight = FontWeight.ExtraBold)) {
                append(suffix)
            }
        }
    }
    Text(
        text = styled,
        style = style,
        modifier = modifier
    )
}

/**
 * FlashMind Kinetic Lightscape backdrop: radial ambient spotlights, diagonal prism beams,
 * architectural dot-matrix constellation, and soft bokeh light sparks.
 * When nested inside a screen/workspace that already hosts [AyzenixAmbientBackdrop],
 * it stays transparent so animations flow uninterrupted across tab transitions.
 */
@Composable
fun AyzenixAmbientBackdrop(
    modifier: Modifier = Modifier,
    forceOwnBackdrop: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val alreadyInsideBackdrop = LocalIsInsideAyzenixBackdrop.current
    if (alreadyInsideBackdrop && !forceOwnBackdrop) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
        }
        return
    }

    val context = LocalContext.current
    val isLowRamTier = remember(context) { DevicePerformanceProfile.isLowRamTier(context) }
    val reduceMotion = LocalReduceMotionBackdrop.current

    val mood = LocalAyzenixGlassMood.current
    val baseStart by animateColorAsState(mood.backdropBaseStart, tween(450), label = "bg_start")
    val baseMid by animateColorAsState(mood.backdropBaseMid, tween(450), label = "bg_mid")
    val baseEnd by animateColorAsState(mood.backdropBaseEnd, tween(450), label = "bg_end")
    val orb1Color by animateColorAsState(mood.orbPrimary, tween(450), label = "orb_1")
    val orb2Color by animateColorAsState(mood.orbSecondary, tween(450), label = "orb_2")
    val orb3Color by animateColorAsState(mood.orbTertiary, tween(450), label = "orb_3")

    // Keep State<Float> references instead of delegating with `by` so 60fps animation frames
    // only invalidate the Canvas draw phase and NEVER trigger full-screen Compose recomposition.
    val orbCycleAState: State<Float>
    val orbCycleBState: State<Float>
    val wavePhaseState: State<Float>
    val particleProgressState: State<Float>
    val pulseScaleState: State<Float>
    if (reduceMotion) {
        orbCycleAState = remember { mutableFloatStateOf(0.55f) }
        orbCycleBState = remember { mutableFloatStateOf(1.15f) }
        wavePhaseState = remember { mutableFloatStateOf(0.8f) }
        particleProgressState = remember { mutableFloatStateOf(0.25f) }
        pulseScaleState = remember { mutableFloatStateOf(1.0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "flashmind_kinetic_backdrop")
        orbCycleAState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLowRamTier) 22000 else 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_cycle_a"
        )
        orbCycleBState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLowRamTier) 28000 else 23000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_cycle_b"
        )
        wavePhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLowRamTier) 15000 else 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        particleProgressState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLowRamTier) 24000 else 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_progress"
        )
        pulseScaleState = infiniteTransition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    }

    val beamPath = remember { Path() }
    val density = LocalDensity.current
    val gridSpacingPx = remember(density, isLowRamTier) {
        with(density) { (if (isLowRamTier) 64.dp else 48.dp).toPx() }
    }
    val dotRadiusPx = remember(density) { with(density) { 1.15.dp.toPx() } }
    val activeParticles = remember(isLowRamTier) {
        if (isLowRamTier) BACKDROP_PARTICLES.take(6) else BACKDROP_PARTICLES
    }
    val particleRadiiPx = remember(density, activeParticles) {
        with(density) { activeParticles.map { it.radiusDp.dp.toPx() } }
    }
    val orb1Stops = remember(orb1Color) {
        listOf(orb1Color.copy(alpha = 0.22f), orb1Color.copy(alpha = 0.07f), Color.Transparent)
    }
    val orb2Stops = remember(orb2Color) {
        listOf(orb2Color.copy(alpha = 0.24f), orb2Color.copy(alpha = 0.08f), Color.Transparent)
    }
    val orb3Stops = remember(orb3Color) {
        listOf(orb3Color.copy(alpha = 0.22f), orb3Color.copy(alpha = 0.06f), Color.Transparent)
    }
    val beamStops = remember(orb1Color, orb3Color) {
        listOf(Color.Transparent, orb1Color.copy(alpha = 0.07f), orb3Color.copy(alpha = 0.06f), Color.Transparent)
    }
    val dotMatrixColor = remember(orb3Color) { orb3Color.copy(alpha = 0.14f) }
    val bgBrush = remember(baseStart, baseMid, baseEnd) {
        Brush.verticalGradient(colors = listOf(baseStart, baseMid, baseEnd))
    }

    CompositionLocalProvider(LocalIsInsideAyzenixBackdrop provides true) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgBrush)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val maxDim = size.maxDimension
                if (w <= 1f || h <= 1f || maxDim <= 1f) return@Canvas

                val orbCycleA = orbCycleAState.value
                val orbCycleB = orbCycleBState.value
                val wavePhase = wavePhaseState.value
                val particleProgress = particleProgressState.value
                val pulseScale = pulseScaleState.value

                // 1. Subtle Top Ambient Halo (editorial studio spotlight)
                val orb1Center = Offset(
                    x = w * (0.86f + 0.06f * cos(orbCycleA)),
                    y = h * (0.06f + 0.05f * sin(orbCycleA * 1.1f))
                )
                val orb1Radius = (maxDim * 0.62f * pulseScale).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb1Color.copy(alpha = 0.13f), orb1Color.copy(alpha = 0.03f), Color.Transparent),
                        center = orb1Center,
                        radius = orb1Radius
                    ),
                    radius = orb1Radius,
                    center = orb1Center
                )

                val orb2Center = Offset(
                    x = w * (0.10f + 0.07f * sin(orbCycleB)),
                    y = h * (0.58f + 0.08f * cos(orbCycleB * 0.9f))
                )
                val orb2Radius = (maxDim * 0.54f * (2.04f - pulseScale)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb2Color.copy(alpha = 0.11f), orb2Color.copy(alpha = 0.02f), Color.Transparent),
                        center = orb2Center,
                        radius = orb2Radius
                    ),
                    radius = orb2Radius,
                    center = orb2Center
                )

                if (!isLowRamTier) {
                    val orb3Center = Offset(
                        x = w * (0.80f + 0.08f * sin(orbCycleA + 1.4f)),
                        y = h * (0.90f + 0.05f * cos(orbCycleB + 0.8f))
                    )
                    val orb3Radius = (maxDim * 0.45f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb3Color.copy(alpha = 0.09f), Color.Transparent),
                            center = orb3Center,
                            radius = orb3Radius
                        ),
                        radius = orb3Radius,
                        center = orb3Center
                    )

                    // 2. Architectural Perspective Arcs (clean minimalist spatial rings)
                    val ringStroke = Stroke(width = 1.dp.toPx())
                    val horizonCenter = Offset(w * 0.5f, -h * 0.14f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.035f),
                        radius = w * 0.78f,
                        center = horizonCenter,
                        style = ringStroke
                    )
                    drawCircle(
                        color = orb1Color.copy(alpha = 0.045f),
                        radius = w * 1.06f,
                        center = horizonCenter,
                        style = ringStroke
                    )
                }

                // 3. Delicate Horizon Micro-Spark Accent (subtle, calm studio depth)
                for (idx in activeParticles.indices.take(5)) {
                    val p = activeParticles[idx]
                    val rawY = (p.yOffsetFraction - particleProgress * p.speedMultiplier * 0.45f)
                    val wrappedY = ((rawY % 1f) + 1f) % 1f
                    val px = w * p.xFraction + sin(wavePhase + p.phaseOffset) * (p.driftAmplitude * 0.6f)
                    val py = h * wrappedY
                    val twinkle = (0.30f + 0.50f * sin(wavePhase * 1.2f + p.phaseOffset)).coerceIn(0.12f, 0.8f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.20f * twinkle),
                        radius = particleRadiiPx[idx] * 0.65f,
                        center = Offset(px, py)
                    )
                }
            }
            content()
        }
    }
}

fun Modifier.ayzenixNeonBorder(
    width: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.30f
): Modifier = composed {
    val mood = LocalAyzenixGlassMood.current
    this.border(
        width = width,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (alpha * 0.36f).coerceIn(0.08f, 0.22f)),
                mood.accentPrimary.copy(alpha = (alpha * 0.28f).coerceIn(0.06f, 0.18f)),
                Color.White.copy(alpha = 0.05f)
            )
        ),
        shape = shape
    )
}

fun Modifier.ayzenixGlassCard(
    shape: Shape = RoundedCornerShape(22.dp),
    borderAlpha: Float = 0.26f,
    elevated: Boolean = false
): Modifier = composed {
    val mood = LocalAyzenixGlassMood.current
    val fillColor = if (elevated) mood.glassElevatedTint else mood.glassTint
    this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    fillColor.copy(alpha = (fillColor.alpha + 0.04f).coerceAtMost(0.98f)),
                    fillColor
                )
            )
        )
        .ayzenixNeonBorder(width = 1.dp, shape = shape, alpha = borderAlpha)
}

/**
 * Editorial Spatial surface card with crisp top specular hairline and ultra-subtle matte elevation.
 */
fun Modifier.ayzenixAnimatedGlassCard(
    shape: Shape = RoundedCornerShape(24.dp),
    borderAlpha: Float = 0.32f,
    shimmerDurationMs: Int = 5500
): Modifier = composed {
    val mood = LocalAyzenixGlassMood.current
    val cardFillBrush = remember(mood) {
        Brush.verticalGradient(
            colors = listOf(
                mood.glassElevatedTint,
                mood.glassTint
            )
        )
    }
    val borderBrush = remember(mood, borderAlpha) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                mood.accentPrimary.copy(alpha = (borderAlpha * 0.35f).coerceIn(0.08f, 0.26f)),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }
    this
        .clip(shape)
        .background(cardFillBrush)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

object AyzenixDefaults {
    @Composable
    fun cardColors(containerColor: Color = LocalAyzenixGlassMood.current.glassTint) =
        CardDefaults.cardColors(containerColor = containerColor)

    @Composable
    fun elevatedGlassCardColors() =
        CardDefaults.cardColors(containerColor = LocalAyzenixGlassMood.current.glassElevatedTint)

    @Composable
    fun dialogContainerColor(): Color =
        LocalAyzenixGlassMood.current.backdropBaseMid.copy(alpha = 0.96f)

    @Composable
    fun subtleBorder(alpha: Float = 0.30f): BorderStroke {
        val mood = LocalAyzenixGlassMood.current
        return BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (alpha * 0.38f).coerceIn(0.08f, 0.20f)),
                    mood.accentPrimary.copy(alpha = (alpha * 0.25f).coerceIn(0.05f, 0.16f)),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        )
    }

    @Composable
    fun primaryCtaColors(): ButtonColors {
        val mood = LocalAyzenixGlassMood.current
        return ButtonDefaults.buttonColors(
            containerColor = mood.accentPrimary,
            contentColor = CyberVoid,
            disabledContainerColor = Color.White.copy(alpha = 0.10f),
            disabledContentColor = TextSecondaryDark
        )
    }

    @Composable
    fun crimsonCtaColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = NeonCrimson,
        contentColor = Color.White,
        disabledContainerColor = Color.White.copy(alpha = 0.10f),
        disabledContentColor = TextSecondaryDark
    )

    @Composable
    fun cyberTextFieldColors() = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimaryDark,
        unfocusedTextColor = TextPrimaryDark,
        focusedContainerColor = Color.White.copy(alpha = 0.05f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
        disabledContainerColor = Color.White.copy(alpha = 0.02f),
        focusedBorderColor = LocalAyzenixGlassMood.current.accentPrimary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedLabelColor = LocalAyzenixGlassMood.current.accentPrimary,
        unfocusedLabelColor = TextSecondaryDark,
        cursorColor = LocalAyzenixGlassMood.current.accentPrimary
    )
}

/**
 * Tactile FlashMind high-contrast editorial action button with spring press physics & clean highlight sheen.
 */
@Composable
fun AyzenixAnimatedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(18.dp),
    containerBrush: Brush? = null,
    contentColor: Color = CyberVoid,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val mood = LocalAyzenixGlassMood.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_press_scale"
    )
    val fillBrush = containerBrush ?: remember(mood, enabled) {
        if (enabled) {
            Brush.linearGradient(
                colors = listOf(
                    mood.accentPrimary,
                    Color(0xFFFFD86F)
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        }
    }

    androidx.compose.material3.Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(pressScale)
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                shape = shape
            ),
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        contentColor = if (enabled) contentColor else TextSecondaryDark
    ) {
        Box(
            modifier = Modifier
                .background(fillBrush)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun AyzenixAnimatedOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    accentColor: Color = LocalAyzenixGlassMood.current.accentPrimary,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "outlined_btn_press_scale"
    )

    androidx.compose.material3.Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        enabled = enabled,
        shape = shape,
        color = Color.White.copy(alpha = if (enabled) 0.05f else 0.02f),
        border = BorderStroke(1.dp, if (enabled) accentColor.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.10f)),
        modifier = modifier
            .scale(pressScale)
            .clip(shape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

