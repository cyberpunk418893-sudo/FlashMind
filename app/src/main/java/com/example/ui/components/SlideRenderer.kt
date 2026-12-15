package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiPresentationGenerator
import com.example.data.BrandingWatermarkStore
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId
import com.example.ui.theme.PlusJakartaSansFontFamily
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StarAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SlideCardCanvas(
    deck: PresentationDeck,
    slide: SlideItem,
    totalSlides: Int,
    modifier: Modifier = Modifier,
    isPhotoLoading: Boolean = false,
    isThumbnail: Boolean = false,
    highlightedBulletIndex: Int? = null,
    isSpatialHologramEnabled: Boolean = false
) {
    val context = LocalContext.current
    val theme = deck.resolvedTheme()
    val layout = slide.resolvedLayout()
    val watermarkConfig by BrandingWatermarkStore.config.collectAsStateWithLifecycle()

    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "holo_matrix")
    val autoTiltPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auto_tilt"
    )

    val computedTiltX = if (isSpatialHologramEnabled) (sin(autoTiltPhase) * 5.5f + dragTiltY).coerceIn(-14f, 14f) else 0f
    val computedTiltY = if (isSpatialHologramEnabled) (cos(autoTiltPhase) * 7.5f + dragTiltX).coerceIn(-18f, 18f) else 0f

    val reqMaxDim = if (isThumbnail) 420 else 960
    val preloadedBitmap = remember(deck.id, slide.imageFileName, reqMaxDim) {
        AiPresentationGenerator.getCachedSlideBitmap(deck.id, slide.imageFileName, reqMaxDim)
    }
    val slideBitmapState = produceState<Bitmap?>(
        initialValue = preloadedBitmap,
        key1 = deck.id,
        key2 = slide.imageFileName,
        key3 = reqMaxDim
    ) {
        if (value == null || value?.isRecycled == true) {
            value = withContext(Dispatchers.IO) {
                AiPresentationGenerator.loadSlideBitmap(context, deck.id, slide.imageFileName, reqMaxDim)
            }
        }
    }

    val crestBitmapState = produceState<Bitmap?>(
        initialValue = null,
        key1 = watermarkConfig.stampEnabled,
        key2 = watermarkConfig.updatedAtMillis
    ) {
        value = if (watermarkConfig.stampEnabled && watermarkConfig.hasCustomCrest) {
            withContext(Dispatchers.IO) {
                BrandingWatermarkStore.loadActiveCrestBitmap(context)
            }
        } else null
    }
    val crestBitmap = crestBitmapState.value?.takeIf { !it.isRecycled }
    val footerLabel = if (watermarkConfig.stampEnabled) watermarkConfig.customFooterLabel else ""

    val spatialModifier = if (isSpatialHologramEnabled) {
        modifier
            .graphicsLayer {
                rotationX = -computedTiltX
                rotationY = computedTiltY
                cameraDistance = 22f * density
                shadowElevation = 26.dp.toPx()
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragTiltX = (dragTiltX + dragAmount.x * 0.07f).coerceIn(-14f, 14f)
                        dragTiltY = (dragTiltY - dragAmount.y * 0.07f).coerceIn(-10f, 10f)
                    },
                    onDragEnd = {
                        dragTiltX = 0f
                        dragTiltY = 0f
                    }
                )
            }
    } else modifier

    BoxWithConstraints(
        modifier = spatialModifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(theme.backgroundColor)
            .border(
                width = if (isSpatialHologramEnabled) 1.6.dp else 1.dp,
                brush = if (isSpatialHologramEnabled) {
                    Brush.horizontalGradient(
                        listOf(
                            NeonCyan.copy(alpha = 0.85f),
                            StarAmber.copy(alpha = 0.70f),
                            NeonCyan.copy(alpha = 0.85f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                            if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        val scale = (maxWidth.value / 380f).coerceIn(0.75f, 2.2f)
        val bitmap = slideBitmapState.value?.takeIf { !it.isRecycled }

        when (layout) {
            SlideLayoutType.COVER -> CoverSlideLayout(deck, slide, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale)
            SlideLayoutType.CLOSING -> ClosingSlideLayout(deck, slide, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, highlightedBulletIndex)
            SlideLayoutType.SPLIT_PHOTO_LEFT -> SplitSlideLayout(
                deck, slide, totalSlides, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, photoOnLeft = true, highlightedBulletIndex = highlightedBulletIndex
            )
            SlideLayoutType.FULL_HERO_PHOTO -> FullHeroSlideLayout(
                deck, slide, totalSlides, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, highlightedBulletIndex
            )
            SlideLayoutType.METRICS_HIGHLIGHT -> MetricsSlideLayout(
                deck, slide, totalSlides, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, highlightedBulletIndex
            )
            SlideLayoutType.COMPARISON -> ComparisonSlideLayout(
                deck, slide, totalSlides, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, highlightedBulletIndex
            )
            SlideLayoutType.SPLIT_PHOTO_RIGHT -> SplitSlideLayout(
                deck, slide, totalSlides, theme, bitmap, crestBitmap, footerLabel, isPhotoLoading, scale, photoOnLeft = false, highlightedBulletIndex = highlightedBulletIndex
            )
        }

        if (isSpatialHologramEnabled) {
            // Futuristic 2036 Hologram HUD Overlays
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                NeonCyan.copy(alpha = 0.06f),
                                Color.Transparent,
                                StarAmber.copy(alpha = 0.04f)
                            )
                        )
                    )
            )
            Surface(
                color = Color(0xFF030814).copy(alpha = 0.75f),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.85f)),
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopEnd)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    )
                    Text(
                        text = "2036 HOLO MATRIX",
                        fontFamily = SpaceGroteskFontFamily,
                        color = NeonCyan,
                        fontSize = (6.5f * scale).sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding((14 * scale).dp),
        horizontalArrangement = Arrangement.spacedBy((12 * scale).dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
                ) {
                    if (crestBitmap != null) {
                        Image(
                            bitmap = crestBitmap.asImageBitmap(),
                            contentDescription = "Institution crest watermark",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size((20 * scale).dp)
                                .clip(RoundedCornerShape((4 * scale).dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width((36 * scale).dp)
                                .height((4 * scale).dp)
                                .clip(CircleShape)
                                .background(theme.accentColor)
                        )
                    }
                    if (footerLabel.isNotBlank()) {
                        Text(
                            text = footerLabel.uppercase(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (7 * scale).sp,
                            color = theme.bodyColor.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height((6 * scale).dp))
                val instCourse = listOf(deck.institution, deck.course)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "PRESENTATION DECK" }
                Text(
                    text = instCourse.uppercase(),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (8.5f * scale).sp,
                    color = theme.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height((5 * scale).dp))
                Text(
                    text = slide.title.ifBlank { deck.topic },
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (16 * scale).sp,
                    lineHeight = (19 * scale).sp,
                    color = theme.titleColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (slide.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height((4 * scale).dp))
                    Text(
                        text = slide.subtitle,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = (9 * scale).sp,
                        lineHeight = (12 * scale).sp,
                        color = theme.bodyColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Student Name & Roll Number Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((8 * scale).dp))
                    .background(theme.surfaceColor)
                    .padding(horizontal = (8 * scale).dp, vertical = (6 * scale).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
            ) {
                Box(
                    modifier = Modifier
                        .width((3 * scale).dp)
                        .height((22 * scale).dp)
                        .clip(CircleShape)
                        .background(theme.accentColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deck.studentName,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (9.5f * scale).sp,
                        color = theme.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Roll No: ${deck.rollNumber}",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (8 * scale).sp,
                        color = theme.accentColor,
                        maxLines = 1
                    )
                }
            }
        }

        SlidePhotoBox(
            bitmap = bitmap,
            isLoading = isPhotoLoading,
            theme = theme,
            scale = scale,
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun SplitSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    totalSlides: Int,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float,
    photoOnLeft: Boolean,
    highlightedBulletIndex: Int? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding((12 * scale).dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        SlideHeader(slide = slide, theme = theme, scale = scale)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = (6 * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)
        ) {
            if (photoOnLeft) {
                SlidePhotoBox(
                    bitmap = bitmap,
                    isLoading = isPhotoLoading,
                    theme = theme,
                    scale = scale,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                )
                BulletsCard(slide = slide, theme = theme, scale = scale, highlightedBulletIndex = highlightedBulletIndex, modifier = Modifier.weight(1.05f))
            } else {
                BulletsCard(slide = slide, theme = theme, scale = scale, highlightedBulletIndex = highlightedBulletIndex, modifier = Modifier.weight(1.05f))
                SlidePhotoBox(
                    bitmap = bitmap,
                    isLoading = isPhotoLoading,
                    theme = theme,
                    scale = scale,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                )
            }
        }

        SlideFooter(
            deck = deck,
            slideNumber = slide.slideNumber.toInt(),
            totalSlides = totalSlides,
            theme = theme,
            crestBitmap = crestBitmap,
            footerLabel = footerLabel,
            scale = scale
        )
    }
}

@Composable
private fun FullHeroSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    totalSlides: Int,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float,
    highlightedBulletIndex: Int? = null
) {
    Box(modifier = Modifier.fillMaxSize()) {
        SlidePhotoBox(
            bitmap = bitmap,
            isLoading = isPhotoLoading,
            theme = theme,
            scale = scale,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            theme.backgroundColor.copy(alpha = 0.94f),
                            theme.backgroundColor.copy(alpha = 0.78f),
                            theme.backgroundColor.copy(alpha = 0.25f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding((14 * scale).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth(0.68f)) {
                Box(
                    modifier = Modifier
                        .width((28 * scale).dp)
                        .height((3 * scale).dp)
                        .background(theme.accentColor)
                )
                Spacer(modifier = Modifier.height((5 * scale).dp))
                Text(
                    text = slide.title,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (14 * scale).sp,
                    lineHeight = (17 * scale).sp,
                    color = theme.titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (slide.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height((3 * scale).dp))
                    Text(
                        text = slide.subtitle,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = (8.5f * scale).sp,
                        color = theme.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height((6 * scale).dp))
                slide.bullets.take(3).forEachIndexed { idx, bullet ->
                    val isHighlighted = highlightedBulletIndex == idx
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape((5 * scale).dp))
                            .background(if (isHighlighted) theme.accentColor.copy(alpha = 0.22f) else Color.Transparent)
                            .padding(horizontal = (if (isHighlighted) 4f * scale else 0f).dp, vertical = (2 * scale).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "• ",
                            fontSize = (8.5f * scale).sp,
                            color = theme.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = bullet,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                            fontSize = (8.5f * scale).sp,
                            lineHeight = (11 * scale).sp,
                            color = if (isHighlighted) theme.titleColor else theme.bodyColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            SlideFooter(
                deck = deck,
                slideNumber = slide.slideNumber.toInt(),
                totalSlides = totalSlides,
                theme = theme,
                crestBitmap = crestBitmap,
                footerLabel = footerLabel,
                scale = scale
            )
        }
    }
}

@Composable
private fun MetricsSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    totalSlides: Int,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float,
    highlightedBulletIndex: Int? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding((12 * scale).dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        SlideHeader(slide = slide, theme = theme, scale = scale)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = (6 * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy((6 * scale).dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape((10 * scale).dp))
                        .background(theme.surfaceColor)
                        .padding((8 * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((8 * scale).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width((3 * scale).dp)
                            .height((28 * scale).dp)
                            .background(theme.accentColor)
                    )
                    Column {
                        Text(
                            text = slide.highlightMetric.ifBlank { "95%" },
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (18 * scale).sp,
                            color = theme.accentColor,
                            maxLines = 1
                        )
                        Text(
                            text = slide.highlightLabel.ifBlank { slide.subtitle },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = (8 * scale).sp,
                            color = theme.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape((10 * scale).dp))
                        .background(theme.surfaceColor.copy(alpha = 0.7f))
                        .padding((8 * scale).dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    slide.bullets.take(3).forEachIndexed { idx, bullet ->
                        val isHighlighted = highlightedBulletIndex == idx
                        Text(
                            text = "• $bullet",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                            fontSize = (8 * scale).sp,
                            lineHeight = (10.5f * scale).sp,
                            color = if (isHighlighted) theme.accentColor else theme.bodyColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape((4 * scale).dp))
                                .background(if (isHighlighted) theme.accentColor.copy(alpha = 0.14f) else Color.Transparent)
                                .padding(horizontal = (if (isHighlighted) 4f * scale else 0f).dp, vertical = (2 * scale).dp)
                        )
                    }
                }
            }

            SlidePhotoBox(
                bitmap = bitmap,
                isLoading = isPhotoLoading,
                theme = theme,
                scale = scale,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
            )
        }

        SlideFooter(
            deck = deck,
            slideNumber = slide.slideNumber.toInt(),
            totalSlides = totalSlides,
            theme = theme,
            crestBitmap = crestBitmap,
            footerLabel = footerLabel,
            scale = scale
        )
    }
}

@Composable
private fun ComparisonSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    totalSlides: Int,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float,
    highlightedBulletIndex: Int? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding((12 * scale).dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        SlideHeader(slide = slide, theme = theme, scale = scale)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = (6 * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((8 * scale).dp)
        ) {
            val leftBullets = slide.bullets.take(2)
            val rightBullets = slide.bullets.drop(2).take(2)

            Column(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape((10 * scale).dp))
                    .background(theme.surfaceColor)
                    .padding((8 * scale).dp),
                verticalArrangement = Arrangement.spacedBy((4 * scale).dp)
            ) {
                Text(
                    text = "KEY ASPECTS",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (7.5f * scale).sp,
                    color = theme.accentColor
                )
                leftBullets.forEachIndexed { idx, txt ->
                    val isHighlighted = highlightedBulletIndex == idx
                    Text(
                        text = "• $txt",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                        fontSize = (8 * scale).sp,
                        lineHeight = (10.5f * scale).sp,
                        color = if (isHighlighted) theme.accentColor else theme.bodyColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape((10 * scale).dp))
                    .background(theme.surfaceColor)
                    .padding((8 * scale).dp),
                verticalArrangement = Arrangement.spacedBy((4 * scale).dp)
            ) {
                Text(
                    text = "IMPACT & OUTLOOK",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (7.5f * scale).sp,
                    color = theme.secondaryAccent
                )
                (if (rightBullets.isNotEmpty()) rightBullets else leftBullets).forEachIndexed { idx, txt ->
                    val absoluteIdx = if (rightBullets.isNotEmpty()) idx + 2 else idx
                    val isHighlighted = highlightedBulletIndex == absoluteIdx
                    Text(
                        text = "• $txt",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                        fontSize = (8 * scale).sp,
                        lineHeight = (10.5f * scale).sp,
                        color = if (isHighlighted) theme.secondaryAccent else theme.bodyColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SlidePhotoBox(
                bitmap = bitmap,
                isLoading = isPhotoLoading,
                theme = theme,
                scale = scale,
                modifier = Modifier
                    .weight(0.8f)
                    .fillMaxHeight()
            )
        }

        SlideFooter(
            deck = deck,
            slideNumber = slide.slideNumber.toInt(),
            totalSlides = totalSlides,
            theme = theme,
            crestBitmap = crestBitmap,
            footerLabel = footerLabel,
            scale = scale
        )
    }
}

@Composable
private fun ClosingSlideLayout(
    deck: PresentationDeck,
    slide: SlideItem,
    theme: SlideThemeId,
    bitmap: Bitmap?,
    crestBitmap: Bitmap?,
    footerLabel: String,
    isPhotoLoading: Boolean,
    scale: Float,
    highlightedBulletIndex: Int? = null
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding((14 * scale).dp),
        horizontalArrangement = Arrangement.spacedBy((12 * scale).dp)
    ) {
        SlidePhotoBox(
            bitmap = bitmap,
            isLoading = isPhotoLoading,
            theme = theme,
            scale = scale,
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
        )
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape((12 * scale).dp))
                .background(theme.surfaceColor)
                .padding((12 * scale).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
                ) {
                    if (crestBitmap != null) {
                        Image(
                            bitmap = crestBitmap.asImageBitmap(),
                            contentDescription = "Institution crest watermark",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size((18 * scale).dp)
                                .clip(RoundedCornerShape((4 * scale).dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width((30 * scale).dp)
                                .height((3.5f * scale).dp)
                                .background(theme.accentColor)
                        )
                    }
                    if (footerLabel.isNotBlank()) {
                        Text(
                            text = footerLabel.uppercase(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (7 * scale).sp,
                            color = theme.bodyColor.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height((6 * scale).dp))
                Text(
                    text = slide.title.ifBlank { "Thank You" },
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (16 * scale).sp,
                    color = theme.titleColor,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height((6 * scale).dp))
                slide.bullets.take(3).forEachIndexed { idx, bullet ->
                    val isHighlighted = highlightedBulletIndex == idx
                    Text(
                        text = "• $bullet",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                        fontSize = (8 * scale).sp,
                        lineHeight = (10.5f * scale).sp,
                        color = if (isHighlighted) theme.accentColor else theme.bodyColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = (3 * scale).dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = theme.accentColor,
                    modifier = Modifier.size((13 * scale).dp)
                )
                Text(
                    text = "${deck.studentName} • Roll No: ${deck.rollNumber}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (8.5f * scale).sp,
                    color = theme.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SlideHeader(slide: SlideItem, theme: SlideThemeId, scale: Float) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
        ) {
            Box(
                modifier = Modifier
                    .width((18 * scale).dp)
                    .height((3 * scale).dp)
                    .clip(CircleShape)
                    .background(theme.accentColor)
            )
            Text(
                text = slide.title,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (12.5f * scale).sp,
                color = theme.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (slide.subtitle.isNotBlank()) {
            Text(
                text = slide.subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = (8.2f * scale).sp,
                color = theme.bodyColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = (24 * scale).dp)
            )
        }
    }
}

@Composable
private fun BulletsCard(
    slide: SlideItem,
    theme: SlideThemeId,
    scale: Float,
    highlightedBulletIndex: Int? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape((10 * scale).dp))
            .background(theme.surfaceColor)
            .padding((10 * scale).dp),
        verticalArrangement = Arrangement.Center
    ) {
        slide.bullets.take(4).forEachIndexed { idx, bullet ->
            val isHighlighted = highlightedBulletIndex == idx
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = (3 * scale).dp)
                    .clip(RoundedCornerShape((6 * scale).dp))
                    .background(if (isHighlighted) theme.accentColor.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = (if (isHighlighted) 5f * scale else 0f).dp, vertical = (2 * scale).dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = (4 * scale).dp, end = (6 * scale).dp)
                        .size(((if (isHighlighted) 6f else 4.5f) * scale).dp)
                        .clip(CircleShape)
                        .background(theme.accentColor)
                )
                Text(
                    text = bullet,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    fontSize = (8.5f * scale).sp,
                    lineHeight = (11.5f * scale).sp,
                    color = if (isHighlighted) theme.titleColor else theme.bodyColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SlideFooter(
    deck: PresentationDeck,
    slideNumber: Int,
    totalSlides: Int,
    theme: SlideThemeId,
    crestBitmap: Bitmap?,
    footerLabel: String,
    scale: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)
        ) {
            if (crestBitmap != null) {
                Image(
                    bitmap = crestBitmap.asImageBitmap(),
                    contentDescription = "Institution crest badge",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size((13 * scale).dp)
                        .clip(RoundedCornerShape((3 * scale).dp))
                )
            }
            val rightTail = footerLabel.ifBlank { deck.institution }
            Text(
                text = "${deck.studentName}  •  Roll No: ${deck.rollNumber}" +
                    if (rightTail.isNotBlank()) "  •  $rightTail" else "",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = (7 * scale).sp,
                color = theme.bodyColor.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            color = theme.accentColor.copy(alpha = 0.16f),
            shape = CircleShape
        ) {
            Text(
                text = "$slideNumber / $totalSlides",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (7 * scale).sp,
                color = theme.accentColor,
                modifier = Modifier.padding(horizontal = (6 * scale).dp, vertical = (1.5f * scale).dp)
            )
        }
    }
}

@Composable
private fun SlidePhotoBox(
    bitmap: Bitmap?,
    isLoading: Boolean,
    theme: SlideThemeId,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape((10 * scale).dp))
            .background(theme.surfaceColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Realistic slide photograph",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isLoading) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((4 * scale).dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size((20 * scale).dp),
                    color = theme.accentColor,
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Rendering real photo...",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = (7.5f * scale).sp,
                    color = theme.bodyColor
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((4 * scale).dp),
                modifier = Modifier.padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = "Photo placeholder",
                    tint = theme.accentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size((20 * scale).dp)
                )
                Text(
                    text = "AI Photo Pending",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = (7.5f * scale).sp,
                    color = theme.bodyColor.copy(alpha = 0.7f)
                )
            }
        }

        if (isLoading && bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size((22 * scale).dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            }
        }
    }
}
