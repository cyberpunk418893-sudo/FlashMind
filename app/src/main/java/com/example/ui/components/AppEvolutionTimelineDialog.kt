package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppEvolutionCatalog
import com.example.model.AppVersionRelease
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixNeonBorder

@Composable
fun AppEvolutionTimelineDialog(
    onDismiss: () -> Unit,
    onOpenBluePulse: () -> Unit = {}
) {
    val releases = remember { AppEvolutionCatalog.allReleases }
    var selectedReleaseId by remember { mutableStateOf(releases.first().id) }
    var showAllTimeline by remember { mutableStateOf(false) }

    val selectedRelease = remember(selectedReleaseId, releases) {
        releases.firstOrNull { it.id == selectedReleaseId } ?: releases.first()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color(0xFF070B18),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.65f)),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .heightIn(max = 720.dp)
                    .testTag("app_evolution_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NeonCyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timeline,
                                    contentDescription = "App Evolution Timeline",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "HOW AYZENIX EVOLVED",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "v1.0 Genesis -> v30.0.0 HyperNova Sovereign",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("evolution_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close evolution timeline",
                                tint = Color.White
                            )
                        }
                    }

                    // View Mode Switcher: Time-Machine Explorer vs All Versions List
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (!showAllTimeline) NeonCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (!showAllTimeline) NeonCyan else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clickable { showAllTimeline = false }
                                .testTag("evolution_mode_explorer")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = if (!showAllTimeline) NeonCyan else TextSecondaryDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Version Look & Story",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (!showAllTimeline) Color.White else TextSecondaryDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = if (showAllTimeline) PlasmaViolet.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (showAllTimeline) PlasmaViolet else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clickable { showAllTimeline = true }
                                .testTag("evolution_mode_all")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = if (showAllTimeline) Color(0xFFD8B4FE) else TextSecondaryDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "All ${releases.size} Versions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showAllTimeline) Color.White else TextSecondaryDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!showAllTimeline) {
                        // Version Stepper Pills (v1.0 -> v30.0.0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            releases.forEach { release ->
                                val selected = release.id == selectedRelease.id
                                Surface(
                                    color = if (selected) release.previewAccentColor.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.05f),
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) release.previewAccentColor else Color.White.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clickable { selectedReleaseId = release.id }
                                        .testTag("evolution_chip_${release.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(release.previewAccentColor)
                                        )
                                        Text(
                                            text = release.versionTag,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else TextSecondaryDark,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = selectedRelease,
                            transitionSpec = {
                                fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                            },
                            label = "evolution_release_card"
                        ) { release ->
                            ReleaseDetailShowcase(release = release)
                        }
                    } else {
                        // Full Chronological Timeline of All Versions
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            releases.forEach { release ->
                                TimelineMilestoneCard(
                                    release = release,
                                    onInspectLook = {
                                        selectedReleaseId = release.id
                                        showAllTimeline = false
                                    }
                                )
                            }
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenBluePulse()
                            },
                            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Try Blue Pulse AI", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color(0xFF04101D)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseDetailShowcase(release: AppVersionRelease) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Release Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(release.previewBgColor, release.previewSurfaceColor)
                    )
                )
                .ayzenixNeonBorder(width = 1.2.dp, shape = RoundedCornerShape(20.dp), alpha = 0.85f)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = release.previewAccentColor.copy(alpha = 0.20f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, release.previewAccentColor.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${release.versionTag} • ${release.releasePhase}",
                            style = MaterialTheme.typography.labelSmall,
                            color = release.previewAccentColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = release.devDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                }
                Text(
                    text = release.codename,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = release.storySummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
            }
        }

        // Visual Look Mockup Frame ("Kaise Dikhta Tha")
        Surface(
            color = release.previewBgColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.4.dp, release.previewAccentColor.copy(alpha = 0.65f)),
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
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = release.previewAccentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "HOW ${release.versionTag} LOOKED (UI PREVIEW)",
                        style = MaterialTheme.typography.labelSmall,
                        color = release.previewAccentColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Simulated Mini App Screen Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(release.previewSurfaceColor)
                        .border(1.dp, release.previewSecondaryColor.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = release.mockupBadge,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = release.previewAccentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(release.previewAccentColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(release.previewSecondaryColor)
                                )
                            }
                        }
                        Text(
                            text = release.mockupHeaderTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = release.mockupSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = release.previewAccentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        release.mockupBullets.forEach { bullet ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(release.previewSecondaryColor)
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = release.uiLookDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }

        // All Features Shipped in This Version
        Surface(
            color = Color(0xFF0E1528),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = StarAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${release.versionTag} FEATURES & CAPABILITIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = StarAmber,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                release.keyFeatures.forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = release.previewAccentColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, release.previewAccentColor.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = release.previewAccentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tech Stack: ${release.architectureMilestone}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineMilestoneCard(
    release: AppVersionRelease,
    onInspectLook: () -> Unit
) {
    Surface(
        color = release.previewSurfaceColor.copy(alpha = 0.85f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, release.previewAccentColor.copy(alpha = 0.48f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspectLook)
            .testTag("timeline_card_${release.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = release.previewAccentColor.copy(alpha = 0.22f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = release.versionTag,
                            style = MaterialTheme.typography.labelMedium,
                            color = release.previewAccentColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = release.codename,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "See Look ->",
                    style = MaterialTheme.typography.labelSmall,
                    color = release.previewAccentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = release.storySummary,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            release.keyFeatures.forEach { feat ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "•",
                        color = release.previewAccentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = feat,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}
