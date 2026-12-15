package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixLogoWordmark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.LocalReduceMotionBackdrop
import com.example.ui.theme.TextSecondaryDark

/**
 * Full-bleed minimalist architectural launch & generation stage for FlashMind.
 * Clean spatial pacing with zero cluttered card boxes or neon brackets.
 */
@Composable
fun AyzenixDhakarLoadingOverlay(
    statusLine: String = "Igniting FlashMind Engine...",
    subStatusLine: String = "Preparing Spatial Studio, Voice AI & Cloud Decks",
    modifier: Modifier = Modifier
) {
    val mood = LocalAyzenixGlassMood.current
    val reduceMotion = LocalReduceMotionBackdrop.current
    val infinite = rememberInfiniteTransition(label = "flashmind_loading")
    val sweepFraction by infinite.animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "loading_sweep_rail"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.60f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "loading_status_pulse"
    )

    AyzenixAmbientBackdrop(
        forceOwnBackdrop = true,
        modifier = modifier
            .fillMaxSize()
            .testTag("ayzenix_dhakar_loading_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AyzenixAnimatedLogo(
                    size = 104.dp,
                    showHudBrackets = false,
                    coreAccentOverride = mood.accentPrimary,
                    secondaryAccentOverride = mood.accentSecondary,
                    contentDescription = "FlashMind animated emblem"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AyzenixLogoWordmark(
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 42.sp),
                        brandName = "FlashMind"
                    )
                    Text(
                        text = "Beyond Limits. Built in a Flash.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mood.accentSecondary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    val fillFraction = if (reduceMotion) 0.65f else sweepFraction
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(mood.accentPrimary, mood.accentSecondary)
                                )
                            )
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = if (reduceMotion) 1f else pulseAlpha),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subStatusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(
                text = "FLASHMIND STUDIO  •  v${BuildConfig.VERSION_NAME}  •  CRAFTED BY AYUSH",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = TextSecondaryDark.copy(alpha = 0.72f),
                letterSpacing = 0.9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
