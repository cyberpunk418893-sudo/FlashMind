package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay

@Composable
fun PresenterTeleprompterDialog(
    deck: PresentationDeck,
    initialSlideIndex: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val slides = deck.slides
    if (slides.isEmpty()) {
        onDismiss()
        return
    }

    var currentSlideIndex by remember {
        mutableIntStateOf(initialSlideIndex.coerceIn(0, slides.lastIndex))
    }
    val currentSlide = slides[currentSlideIndex]

    // Teleprompter Auto-scroll engine
    var isAutoScrolling by remember { mutableStateOf(false) }
    var scrollSpeed by remember { mutableFloatStateOf(1f) } // 0.5x, 1x, 2x
    val scrollState = rememberScrollState()

    // Presentation rehearsal timer
    var isTimerRunning by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    LaunchedEffect(isAutoScrolling, scrollSpeed, currentSlideIndex) {
        while (isAutoScrolling) {
            delay((45 / scrollSpeed).toLong().coerceAtLeast(15L))
            if (scrollState.value < scrollState.maxValue) {
                scrollState.dispatchRawDelta(1.5f * scrollSpeed)
            } else {
                isAutoScrolling = false
            }
        }
    }

    // Reset scroll when slide changes
    LaunchedEffect(currentSlideIndex) {
        scrollState.scrollTo(0)
    }

    val mood = LocalAyzenixGlassMood.current
    val totalWords = remember(currentSlide) {
        val titleWords = currentSlide.title.split(Regex("\\s+")).count { it.isNotBlank() }
        val bulletWords = currentSlide.bullets.sumOf { bp ->
            bp.split(Regex("\\s+")).count { it.isNotBlank() }
        }
        val noteWords = currentSlide.speakerNotes.split(Regex("\\s+")).count { it.isNotBlank() }
        titleWords + bulletWords + noteWords
    }
    val estimatedSeconds = remember(totalWords) {
        // Average speaking rate ~130 words per minute
        ((totalWords / 130.0) * 60).toInt().coerceAtLeast(15)
    }

    Dialog(
        onDismissRequest = {
            isAutoScrolling = false
            isTimerRunning = false
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberVoid.copy(alpha = 0.98f),
            modifier = Modifier
                .fillMaxSize()
                .testTag("presenter_teleprompter_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Top HUD Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = HackerMatrixDeep,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = HackerMatrixGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "AYZENIX HUD v30.0.0",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HackerMatrixBright
                                )
                            }
                        }

                        // Rehearsal Stopwatch
                        Surface(
                            color = Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                val mins = elapsedSeconds / 60
                                val secs = elapsedSeconds % 60
                                Text(
                                    text = "%02d:%02d".format(mins, secs),
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                IconButton(
                                    onClick = { isTimerRunning = !isTimerRunning },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isTimerRunning) "Pause Timer" else "Start Timer",
                                        tint = if (isTimerRunning) NeonCrimson else EmeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (elapsedSeconds > 0) {
                                    IconButton(
                                        onClick = {
                                            isTimerRunning = false
                                            elapsedSeconds = 0
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset Timer",
                                            tint = TextSecondaryDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1-Tap Share Presentation Script
                        IconButton(
                            onClick = {
                                shareDeckScript(context, deck)
                            },
                            modifier = Modifier.testTag("teleprompter_share_script_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share Full Script",
                                tint = NeonCyan
                            )
                        }

                        IconButton(
                            onClick = {
                                isAutoScrolling = false
                                isTimerRunning = false
                                onDismiss()
                            },
                            modifier = Modifier.testTag("teleprompter_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Teleprompter",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Teleprompter Controls Bar
                Surface(
                    color = CyberCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Slide Stepper
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (currentSlideIndex > 0) currentSlideIndex--
                                },
                                enabled = currentSlideIndex > 0
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Previous Slide",
                                    tint = if (currentSlideIndex > 0) Color.White else Color.Gray
                                )
                            }
                            Text(
                                text = "Slide ${currentSlideIndex + 1} / ${slides.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonCyan
                            )
                            IconButton(
                                onClick = {
                                    if (currentSlideIndex < slides.lastIndex) currentSlideIndex++
                                },
                                enabled = currentSlideIndex < slides.lastIndex
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Next Slide",
                                    tint = if (currentSlideIndex < slides.lastIndex) Color.White else Color.Gray
                                )
                            }
                        }

                        // Auto-scroll toggle and speed
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { isAutoScrolling = !isAutoScrolling },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAutoScrolling) HackerMatrixGreen else Color.White.copy(alpha = 0.12f),
                                    contentColor = if (isAutoScrolling) Color(0xFF04101D) else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("teleprompter_auto_scroll_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.Speed,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isAutoScrolling) "Scrolling" else "Auto-Scroll",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Speed Toggles: 0.8x, 1.2x, 1.8x
                            FilterChip(
                                selected = scrollSpeed > 1.4f,
                                onClick = {
                                    scrollSpeed = when {
                                        scrollSpeed <= 0.9f -> 1.3f
                                        scrollSpeed <= 1.4f -> 2.0f
                                        else -> 0.8f
                                    }
                                },
                                label = {
                                    Text("${"%.1f".format(scrollSpeed)}x", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Speaking Stats Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Words: $totalWords (~$estimatedSeconds sec pace)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Target: Clear & Confident",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Teleprompter High-Contrast Reading Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF070B14))
                        .border(1.2.dp, NeonCyan.copy(alpha = 0.40f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Slide Big Title
                        Text(
                            text = currentSlide.title.ifBlank { "Slide ${currentSlideIndex + 1}" },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            lineHeight = 34.sp
                        )

                        if (currentSlide.subtitle.isNotBlank()) {
                            Text(
                                text = currentSlide.subtitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonCyan
                            )
                        }

                        // Bullet Points formatted with high readability
                        if (currentSlide.bullets.isNotEmpty()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.03f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "KEY POINTS TO DELIVER:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = HackerMatrixBright,
                                        letterSpacing = 1.sp
                                    )
                                    currentSlide.bullets.forEachIndexed { idx, bp ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = "•",
                                                color = NeonCyan,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = bp,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFFF1F5F9),
                                                lineHeight = 26.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Speaker Notes & Talking Script
                        Surface(
                            color = HackerMatrixDeep.copy(alpha = 0.60f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.40f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = HackerMatrixGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "EXPLAIN IT LIKE THIS (SCRIPT):",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = HackerMatrixGreen,
                                        letterSpacing = 1.sp
                                    )
                                }

                                val speechText = if (currentSlide.speakerNotes.isNotBlank()) {
                                    currentSlide.speakerNotes
                                } else {
                                    "\"In this slide, we explore ${currentSlide.title}. The primary takeaway is ${currentSlide.bullets.firstOrNull() ?: currentSlide.title}. Make sure to pause here for 2 seconds and ask the audience if they have questions.\""
                                }

                                Text(
                                    text = speechText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFE2E8F0),
                                    lineHeight = 28.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}

private fun shareDeckScript(context: Context, deck: PresentationDeck) {
    val sb = StringBuilder()
    sb.appendLine("==========================================")
    sb.appendLine("AYZENIX v30.0.0 PRESENTATION SCRIPT & NOTES")
    sb.appendLine("TOPIC: ${deck.topic}")
    sb.appendLine("PRESENTER: ${deck.studentName} (Roll: ${deck.rollNumber})")
    sb.appendLine("INSTITUTION: ${deck.institution}")
    sb.appendLine("==========================================\n")

    deck.slides.forEachIndexed { index, slide ->
        sb.appendLine("--- SLIDE ${index + 1}: ${slide.title} ---")
        if (slide.subtitle.isNotBlank()) sb.appendLine("Subtitle: ${slide.subtitle}")
        sb.appendLine("Bullet Points:")
        slide.bullets.forEach { bp ->
            sb.appendLine("  • $bp")
        }
        sb.appendLine("Speaker Speech Note:")
        if (slide.speakerNotes.isNotBlank()) {
            sb.appendLine("  \"${slide.speakerNotes}\"")
        } else {
            sb.appendLine("  \"Explain the main concept of ${slide.title} and highlight the key takeaways.\"")
        }
        sb.appendLine()
    }

    sb.appendLine("Generated by AYZENIX v30.0.0 HyperNova Sovereign // Hack The Limits")

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${deck.topic} - Presentation Script")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share Presentation Script"))
}
