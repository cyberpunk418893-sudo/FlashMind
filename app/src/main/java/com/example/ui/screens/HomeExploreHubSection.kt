package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminSettings
import com.example.model.AiEngineModel
import com.example.model.UserRole
import com.example.ui.components.DeveloperIntroCompactCard
import com.example.ui.theme.AyzenixAnimatedButton
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixGlassMood
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGraphite
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun V30HomeCommandHeader(
    adminSettings: AdminSettings,
    userRole: UserRole,
    totalDecksCount: Int,
    totalSlidesCount: Int,
    selectedEngine: AiEngineModel,
    onOpenHackerCommand: (() -> Unit)?,
    onOpenTourDialog: () -> Unit,
    onOpenQuotaPortal: () -> Unit,
    onOpenMyDecks: () -> Unit,
    onSelectGlassMood: (AyzenixGlassMood) -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current
    var showMoodDrawer by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Editorial Status Strip (unboxed, whisper-quiet hierarchy)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (userRole.isOwner) {
                    Surface(
                        color = HackerMatrixDeep.copy(alpha = 0.85f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clickable { onOpenHackerCommand?.invoke() }
                            .testTag("home_hacker_role_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "Owner Hacker Role",
                                tint = HackerMatrixGreen,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "ROOT",
                                style = MaterialTheme.typography.labelSmall,
                                color = HackerMatrixGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(
                    color = StudioSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StudioHairline),
                    modifier = Modifier
                        .clickable { onOpenTourDialog() }
                        .testTag("home_v5_whats_new_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = "FlashMind Release Highlights",
                            tint = activeMood.accentPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "FLASHMIND OS • 2036",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimaryDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Compact Atmosphere Pill Toggle (saves vertical space until tapped)
            Surface(
                color = if (showMoodDrawer) activeMood.accentPrimary.copy(alpha = 0.14f) else StudioSurface,
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (showMoodDrawer) activeMood.accentPrimary.copy(alpha = 0.55f) else StudioHairline
                ),
                modifier = Modifier
                    .clickable { showMoodDrawer = !showMoodDrawer }
                    .testTag("home_live_theme_switcher")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(activeMood.orbPrimary, activeMood.orbSecondary)
                                )
                            )
                    )
                    Text(
                        text = activeMood.displayName.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (showMoodDrawer) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Switch app atmosphere mood",
                        tint = activeMood.accentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Open Editorial Brand Lockup + Inline Architectural Metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = adminSettings.brandName.ifBlank { "FlashMind" },
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimaryDark,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = adminSettings.brandTagline.ifBlank { "Beyond Limits. Built in a Flash." },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Minimal Architectural Stat Capsule
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StudioHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    V30StatColumn(
                        value = totalDecksCount.toString(),
                        label = "Decks",
                        accent = activeMood.accentPrimary,
                        modifier = Modifier.clickable { onOpenMyDecks() }
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(StudioHairline)
                    )
                    V30StatColumn(
                        value = totalSlidesCount.toString(),
                        label = "Slides",
                        accent = TextPrimaryDark,
                        modifier = Modifier.clickable { onOpenMyDecks() }
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(StudioHairline)
                    )
                    V30StatColumn(
                        value = selectedEngine.tierBadge,
                        label = "Engine",
                        accent = activeMood.accentSecondary,
                        modifier = Modifier.clickable { onOpenQuotaPortal() }
                    )
                }
            }
        }

        // Expandable Atmosphere Switcher Drawer
        AnimatedVisibility(visible = showMoodDrawer) {
            Surface(
                color = StudioGraphite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StudioHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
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
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = activeMood.accentPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Studio Atmosphere • ${activeMood.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimaryDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AyzenixGlassMood.entries.forEach { moodOption ->
                            val isCurrent = moodOption == activeMood
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isCurrent) moodOption.accentPrimary.copy(alpha = 0.16f)
                                        else StudioSurface
                                    )
                                    .border(
                                        width = if (isCurrent) 1.25.dp else 1.dp,
                                        color = if (isCurrent) moodOption.accentPrimary else StudioHairline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectGlassMood(moodOption) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("home_theme_orb_${moodOption.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        moodOption.orbPrimary,
                                                        moodOption.orbSecondary,
                                                        moodOption.orbTertiary
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected theme",
                                                tint = CyberVoid,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = moodOption.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) TextPrimaryDark else TextSecondaryDark,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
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

@Composable
private fun V30StatColumn(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryDark,
            maxLines = 1
        )
    }
}

@Composable
fun V30QuickActionDock(
    onOpenAiStudio: () -> Unit,
    onOpenOnlineStudy: () -> Unit,
    onOpenMyDecks: () -> Unit,
    onOpenSupportDesk: () -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current

    // Asymmetric Sleek Launchpad Rail (1 Featured Action + 3 Compact Action Chips)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QuickActionPill(
            icon = Icons.Rounded.Forum,
            label = "AI Super-Chat",
            accent = activeMood.accentPrimary,
            featured = true,
            onClick = onOpenAiStudio,
            modifier = Modifier.testTag("home_open_ai_superchat_dock")
        )
        QuickActionPill(
            icon = Icons.Rounded.School,
            label = "Live Class",
            accent = activeMood.accentSecondary,
            onClick = onOpenOnlineStudy,
            modifier = Modifier.testTag("home_open_online_study_card")
        )
        QuickActionPill(
            icon = Icons.Rounded.FolderCopy,
            label = "Library",
            accent = StudioAmber,
            onClick = onOpenMyDecks,
            modifier = Modifier.testTag("home_open_my_decks_card")
        )
        QuickActionPill(
            icon = Icons.Rounded.SupportAgent,
            label = "Support",
            accent = NeonCrimson,
            onClick = onOpenSupportDesk,
            modifier = Modifier.testTag("home_open_support_dock")
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    featured: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_action_scale"
    )
    Surface(
        color = if (featured) accent.copy(alpha = 0.14f) else StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (featured) accent.copy(alpha = 0.55f) else StudioHairline
        ),
        modifier = modifier
            .scale(scale)
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimaryDark,
                fontWeight = if (featured) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun V30WorkspaceModeBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current
    Surface(
        color = StudioGraphite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, StudioHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WorkspaceModePill(
                icon = Icons.Rounded.AutoAwesome,
                label = "Deck Composer",
                selected = selectedTab == 0,
                accent = activeMood.accentPrimary,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_mode_builder_tab")
            )
            WorkspaceModePill(
                icon = Icons.Rounded.GridView,
                label = "Studio Hub",
                selected = selectedTab == 1,
                accent = activeMood.accentSecondary,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_mode_explore_tab")
            )
        }
    }
}

@Composable
private fun WorkspaceModePill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "workspace_pill_scale"
    )
    Surface(
        color = if (selected) StudioElevated else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .scale(scale)
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextSecondaryDark,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimaryDark else TextSecondaryDark,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun V30ExploreHubContent(
    onOpenAiStudio: () -> Unit,
    onOpenOnlineStudy: () -> Unit,
    onOpenAppEvolution: () -> Unit,
    onOpenMyDecks: () -> Unit,
    onOpenSupportDesk: () -> Unit,
    onOpenDeveloperIntro: () -> Unit,
    onSwitchToBuilder: () -> Unit
) {
    val activeMood = LocalAyzenixGlassMood.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ExploreCategoryHeader(
            title = "FlashMind Super-Workspaces",
            badge = "AI MERGED",
            accent = activeMood.accentPrimary
        )

        // Asymmetric Featured Card for Unified AI Super-Chat
        Card(
            colors = AyzenixDefaults.cardColors(StudioSurface),
            border = BorderStroke(1.dp, activeMood.accentPrimary.copy(alpha = 0.42f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAiStudio)
                .testTag("home_open_ai_studio_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(activeMood.accentPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = "AI Super-Chat Hub",
                        tint = activeMood.accentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "AI Super-Chat & Studio Hub",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Voice Orb, 1K Art, Mind Map, Flashcards, Quiz & App Code in one feed",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open AI Super-Chat Hub",
                    tint = activeMood.accentPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExploreBentoCard(
                icon = Icons.Rounded.School,
                title = "Live Class",
                subtitle = "Camera, Whiteboard & Side AI Recap",
                accent = activeMood.accentSecondary,
                onClick = onOpenOnlineStudy,
                modifier = Modifier.weight(1f)
            )
            ExploreBentoCard(
                icon = Icons.Rounded.FolderCopy,
                title = "Cloud Library",
                subtitle = "Present & export .PPTX / .PDF",
                accent = StudioAmber,
                onClick = onOpenMyDecks,
                modifier = Modifier.weight(1f)
            )
        }

        ExploreCategoryHeader(
            title = "Evolution & Concierge",
            badge = "JOURNEY",
            accent = EmeraldAccent
        )

        Card(
            colors = AyzenixDefaults.cardColors(StudioSurface),
            border = BorderStroke(1.dp, StudioHairline),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenAppEvolution() }
                .testTag("home_open_app_evolution_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = "FlashMind Evolution Timeline",
                        tint = EmeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FlashMind Evolution Showcase",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Explore every milestone from v1.0 to Spatial 2036",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open App Evolution Timeline",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExploreBentoCard(
                icon = Icons.Rounded.SupportAgent,
                title = "Help & Support",
                subtitle = "Raise tickets & FAQs",
                accent = PlasmaViolet,
                onClick = onOpenSupportDesk,
                modifier = Modifier.weight(1f)
            )
            ExploreBentoCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "Deck Composer",
                subtitle = "Return to prompt canvas",
                accent = activeMood.accentPrimary,
                onClick = onSwitchToBuilder,
                modifier = Modifier.weight(1f)
            )
        }

        DeveloperIntroCompactCard(onClick = onOpenDeveloperIntro)

        AyzenixAnimatedButton(
            onClick = onSwitchToBuilder,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_back_to_builder_button")
        ) {
            Text(
                text = "Back to Deck Composer",
                style = MaterialTheme.typography.labelLarge,
                color = CyberVoid,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = CyberVoid,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExploreCategoryHeader(
    title: String,
    badge: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimaryDark,
            fontWeight = FontWeight.Bold
        )
        Surface(
            color = accent.copy(alpha = 0.12f),
            shape = CircleShape,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ExploreBentoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bento_card_scale"
    )
    Card(
        colors = AyzenixDefaults.cardColors(StudioSurface),
        border = BorderStroke(1.dp, StudioHairline),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open $title",
                    tint = TextSecondaryDark,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimaryDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
