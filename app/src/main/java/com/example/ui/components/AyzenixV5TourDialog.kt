package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixNeonBorder

@Composable
fun AyzenixV5TourDialog(
    onDismiss: () -> Unit,
    onOpenDeveloperIntro: () -> Unit = {},
    onOpenAppEvolution: () -> Unit = {},
    onOpenBluePulse: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color(0xFF090E1D),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.65f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .heightIn(max = 680.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = NeonCyan
                            )
                            Text(
                                text = "WHAT'S NEW IN AYZENIX v30.0.0",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("v5_tour_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A1428), Color(0xFF24091B))
                                )
                            )
                            .ayzenixNeonBorder(width = 1.2.dp, shape = RoundedCornerShape(20.dp), alpha = 0.9f)
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = StarAmber.copy(alpha = 0.18f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, StarAmber.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "HYPERNOVA SOVEREIGN • v30.0.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StarAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Fresh V30 Crest, Bento Login & Reorganized Studio",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Engineered by Developer Ayush (Class 9th) — sleek brand-new UI from Login to Deck Studio, plus Mind Map AI & Blue Pulse Voice.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }

                    V5FeatureItem(
                        icon = Icons.Rounded.Palette,
                        accent = PlasmaViolet,
                        title = "New V30 Cyber Crest + HyperNova & Chrome Noir Themes",
                        description = "Upgraded 3D obsidian-gold Cyber Crest logo, void carbon glass mood, and 2 new V30 flagship slide themes."
                    )
                    V5FeatureItem(
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StarAmber,
                        title = "Asymmetric Bento Login & 2-Mode Home Workspace",
                        description = "Cleaner Login with 2-col Bento highlights + Home split into instant PPT Builder & categorized Explore Hub."
                    )
                    V5FeatureItem(
                        icon = Icons.Rounded.Tune,
                        accent = NeonCyan,
                        title = "AI Mind Map Studio & 1-Tap AI Slide Architect",
                        description = "Build interactive radial Mind Maps from notes or 1-tap rewrite any slide for Keynote, Exam Viva, or Stats."
                    )
                    V5FeatureItem(
                        icon = Icons.Rounded.GraphicEq,
                        accent = EmeraldAccent,
                        title = "Blue Pulse Voice AI + In-App Live Study + Auto Recap PPT",
                        description = "Ask Blue Pulse aloud & hear spoken answers, or run in-app live classes that auto-generate Recap PPTs beside the class."
                    )
                    V5FeatureItem(
                        icon = Icons.Rounded.Shield,
                        accent = NeonCrimson,
                        title = "Zero-Trust Security & 4-Tier AI Shield",
                        description = "Strict host-only class controls, HTTPS link sanitization, and Hydrogen 4 / Flash-Lite / Argon auto-failover."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenAppEvolution()
                            },
                            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tour_open_evolution_button")
                        ) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null, tint = Color(0xFFD8B4FE), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("v1 -> v30.0.0", color = Color(0xFFD8B4FE), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenBluePulse()
                            },
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tour_open_blue_pulse_button")
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Blue Pulse AI", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenDeveloperIntro()
                            },
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Meet Dev Ayush", color = EmeraldAccent, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color(0xFF04101D)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Creating", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun V5FeatureItem(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    Surface(
        color = CyberCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyberBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }
    }
}
