package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SlideItem
import com.example.model.SlideThemeId
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.TextSecondaryDark
import kotlin.math.roundToInt

@Composable
fun SlidePreviewCarousel(
    slides: List<SlideItem>,
    theme: SlideThemeId,
    selectedIndex: Int,
    onSelectSlide: (Int) -> Unit,
    onPreviewFullScreen: (Int) -> Unit,
    isGenerating: Boolean = false,
    activeGeneratingSlideIndex: Int? = null,
    currentSlideStageLabel: String = "",
    refiningSlideIndex: Int? = null,
    onAutoRefineSlide: ((Int) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val pulseFraction = if (isGenerating) {
        val infiniteTransition = rememberInfiniteTransition(label = "carousel_live_pulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.56f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_progress"
        )
        animated
    } else {
        1f
    }

    LaunchedEffect(isGenerating, activeGeneratingSlideIndex) {
        if (isGenerating && activeGeneratingSlideIndex != null && activeGeneratingSlideIndex in slides.indices) {
            listState.animateScrollToItem(activeGeneratingSlideIndex)
        }
    }

    val readyCount = remember(slides) { slides.count { it.imageFileName.isNotBlank() } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("slide_preview_carousel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isGenerating) {
                    "Live Slide Carousel ($readyCount/${slides.size} Ready)"
                } else {
                    "Slide Layout & Content Preview (${slides.size} Slides)"
                },
                style = MaterialTheme.typography.titleSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isGenerating) "Building Card-by-Card" else "Swipe to Inspect",
                style = MaterialTheme.typography.labelSmall,
                color = if (isGenerating) EmeraldAccent else TextSecondaryDark
            )
        }

        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(slides, key = { index, item -> "carousel_${index}_${item.slideNumber}" }) { index, slide ->
                val isSelected = index == selectedIndex
                val isPhotoReady = slide.imageFileName.isNotBlank()
                val isOutlineWritten = slide.title.isNotBlank() && !slide.title.startsWith("Structuring Slide")
                val isActiveCard = isGenerating && index == activeGeneratingSlideIndex && !isPhotoReady

                val targetProgress = when {
                    !isGenerating || isPhotoReady -> 1f
                    isActiveCard -> pulseFraction
                    isOutlineWritten -> 0.42f
                    else -> 0.16f
                }
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(durationMillis = 400),
                    label = "slide_progress_$index"
                )
                val progressPercent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)

                val cardBorder = when {
                    isActiveCard -> BorderStroke(1.8.dp, NeonCyan)
                    isGenerating && isPhotoReady -> BorderStroke(1.2.dp, EmeraldAccent.copy(alpha = 0.75f))
                    isSelected -> AyzenixDefaults.subtleBorder(1.2f)
                    else -> AyzenixDefaults.subtleBorder(0.5f)
                }

                val statusText = when {
                    isPhotoReady -> "Ready"
                    isActiveCard -> currentSlideStageLabel.ifBlank { "Creating Visual..." }
                    isOutlineWritten -> "Queued"
                    else -> "Outlining..."
                }
                val progressColor = when {
                    isPhotoReady -> EmeraldAccent
                    isActiveCard -> NeonCyan
                    else -> StudioAmber
                }

                val cardHeight = when {
                    isGenerating -> 172.dp
                    onAutoRefineSlide != null -> 196.dp
                    else -> 156.dp
                }

                Card(
                    onClick = { onSelectSlide(index) },
                    colors = AyzenixDefaults.cardColors(),
                    border = cardBorder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .width(248.dp)
                        .height(cardHeight)
                        .testTag("carousel_slide_card_$index")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (isSelected || isActiveCard) theme.surfaceColor.copy(alpha = 0.92f)
                                else CyberVoid
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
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
                                Surface(
                                    color = when {
                                        isActiveCard -> NeonCyan
                                        isPhotoReady && isGenerating -> EmeraldAccent
                                        isSelected -> NeonCyan
                                        else -> Color.DarkGray
                                    },
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${slide.slideNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected || isActiveCard || (isPhotoReady && isGenerating)) Color.Black else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = slide.resolvedLayout().name.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!isGenerating) {
                                IconButton(
                                    onClick = { onPreviewFullScreen(index) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("carousel_preview_btn_$index")
                                ) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = "Preview slide ${index + 1}",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else if (isActiveCard) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.dp
                                )
                            } else if (isPhotoReady) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Slide ready",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Slide queued",
                                    tint = StudioAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = slide.title.ifBlank { "Untitled Slide" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = slide.subtitle.ifBlank {
                                    slide.bullets.firstOrNull() ?: "Tap card to inspect slide"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isGenerating) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isActiveCard) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = NeonCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = progressColor,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$progressPercent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = progressColor,
                                    trackColor = CyberBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .testTag("carousel_slide_progress_$index")
                                )
                            }
                        } else if (onAutoRefineSlide != null) {
                            val isRefiningThis = refiningSlideIndex == index
                            val isAnyRefining = refiningSlideIndex != null
                            OutlinedButton(
                                onClick = {
                                    onSelectSlide(index)
                                    onAutoRefineSlide(index)
                                },
                                enabled = !isAnyRefining,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = NeonCyan
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("carousel_auto_refine_button_$index")
                            ) {
                                if (isRefiningThis) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = NeonCyan
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Refining Balance...",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Auto-Refine Layout",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
