package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SpeakerNotes
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FullscreenPresenterOverlay(
    deck: PresentationDeck,
    slides: List<SlideItem>,
    initialPage: Int,
    onExit: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    var targetSecondsPerSlide by remember { mutableIntStateOf(60) }
    var slideElapsedSeconds by remember { mutableIntStateOf(0) }
    var totalElapsedSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(true) }

    var showTeleprompter by remember { mutableStateOf(true) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var teleprompterFontSp by remember { mutableIntStateOf(16) }
    val notesScrollState = rememberScrollState()

    val currentIndex = pagerState.currentPage.coerceIn(slides.indices)
    val activeSlide = slides[currentIndex]

    // Reset per-slide timer and scroll position on slide change
    LaunchedEffect(currentIndex) {
        slideElapsedSeconds = 0
        notesScrollState.scrollTo(0)
    }

    // Rehearsal 1s clock ticker
    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000L)
            slideElapsedSeconds++
            totalElapsedSeconds++
        }
    }

    // Smooth auto-scrolling teleprompter ticker
    LaunchedEffect(isAutoScrolling, showTeleprompter, currentIndex) {
        while (isAutoScrolling && showTeleprompter) {
            delay(65L)
            if (notesScrollState.value < notesScrollState.maxValue) {
                notesScrollState.scrollTo((notesScrollState.value + 2).coerceAtMost(notesScrollState.maxValue))
            }
        }
    }

    val slideRemaining = targetSecondsPerSlide - slideElapsedSeconds
    val isOvertime = slideRemaining < 0
    val slideCountdownText = formatTimerDuration(kotlin.math.abs(slideRemaining), prefixMinus = isOvertime)
    val totalClockText = formatTimerDuration(totalElapsedSeconds, prefixMinus = false)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightInk)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Rehearsal Timer & Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                // Per-slide countdown pill
                Surface(
                    color = if (isOvertime) NeonCrimson.copy(alpha = 0.25f) else NeonCyan.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isOvertime) NeonCrimson else NeonCyan.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .testTag("rehearsal_slide_timer")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Per-slide timer",
                            tint = if (isOvertime) NeonCrimson else NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOvertime) "OT $slideCountdownText" else slideCountdownText,
                            color = if (isOvertime) NeonCrimson else Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Total Session Clock
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Total $totalClockText",
                        color = TextSecondaryDark,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Target seconds per slide selector
                listOf(30, 60, 90, 120).forEach { preset ->
                    FilterChip(
                        selected = targetSecondsPerSlide == preset,
                        onClick = { targetSecondsPerSlide = preset },
                        label = { Text("${preset}s") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { isTimerRunning = !isTimerRunning },
                    modifier = Modifier.testTag("toggle_rehearsal_timer_button")
                ) {
                    Icon(
                        imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isTimerRunning) "Pause timer" else "Start timer",
                        tint = NeonCyan
                    )
                }
                IconButton(
                    onClick = {
                        slideElapsedSeconds = 0
                        totalElapsedSeconds = 0
                    },
                    modifier = Modifier.testTag("reset_rehearsal_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset timers",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { showTeleprompter = !showTeleprompter },
                    modifier = Modifier.testTag("toggle_teleprompter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SpeakerNotes,
                        contentDescription = "Toggle teleprompter notes",
                        tint = if (showTeleprompter) NeonCyan else Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("exit_presenter_mode_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit presenter mode", tint = Color.White)
                }
            }
        }

        // Main 16:9 Slide Pager
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) { page ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SlideCardCanvas(
                        deck = deck,
                        slide = slides[page],
                        totalSlides = slides.size
                    )
                }
            }
        }

        // Expandable Teleprompter Speaker Notes Drawer
        AnimatedVisibility(visible = showTeleprompter) {
            Surface(
                color = CyberCard.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .border(
                        1.dp,
                        CyberBorder,
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .testTag("teleprompter_drawer")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                Icons.Rounded.SpeakerNotes,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Teleprompter • Slide ${currentIndex + 1}/${slides.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("S" to 13, "M" to 16, "L" to 20).forEach { (label, spVal) ->
                                Surface(
                                    color = if (teleprompterFontSp == spVal) NeonCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { teleprompterFontSp = spVal }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (teleprompterFontSp == spVal) NeonCyan else Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            TextButton(
                                onClick = { isAutoScrolling = !isAutoScrolling },
                                modifier = Modifier.testTag("teleprompter_autoscroll_button")
                            ) {
                                Icon(
                                    imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isAutoScrolling) NeonCrimson else NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isAutoScrolling) "Scrolling" else "Auto-Scroll",
                                    color = if (isAutoScrolling) NeonCrimson else NeonCyan
                                )
                            }
                        }
                    }

                    val displayNotes = activeSlide.speakerNotes.ifBlank {
                        val fallbackBullets = activeSlide.bullets.joinToString(". ")
                        if (fallbackBullets.isNotBlank()) {
                            "Key talking points for \"${activeSlide.title}\": $fallbackBullets."
                        } else {
                            "Present \"${activeSlide.title}\" clearly to your audience."
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp, max = 140.dp)
                            .verticalScroll(notesScrollState)
                    ) {
                        Text(
                            text = displayNotes,
                            fontSize = teleprompterFontSp.sp,
                            lineHeight = (teleprompterFontSp + 6).sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Prev / Slide Counter / Next Footer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (pagerState.currentPage > 0) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                },
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.testTag("presenter_prev_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous slide", tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Prev", color = Color.White)
            }

            Surface(color = Color.White.copy(alpha = 0.12f), shape = CircleShape) {
                Text(
                    text = "${currentIndex + 1} / ${slides.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < slides.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                enabled = pagerState.currentPage < slides.lastIndex,
                colors = AyzenixDefaults.primaryCtaColors(),
                modifier = Modifier.testTag("presenter_next_button")
            ) {
                Text("Next", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next slide")
            }
        }
    }
}

private fun formatTimerDuration(totalSec: Int, prefixMinus: Boolean): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    val sign = if (prefixMinus) "-" else ""
    return "$sign%02d:%02d".format(mins, secs)
}
