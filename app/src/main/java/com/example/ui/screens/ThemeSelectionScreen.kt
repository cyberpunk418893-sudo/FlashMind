package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DesignThemeCategory
import com.example.model.PresentationDeck
import com.example.model.PresentationLayoutTemplate
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId
import com.example.ui.components.SlideCardCanvas
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixAnimatedGlassCard
import com.example.ui.theme.ayzenixNeonBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectionScreen(
    topic: String,
    studentName: String,
    rollNumber: String,
    course: String,
    institution: String,
    slideCount: Int,
    initialTheme: SlideThemeId,
    initialLayoutTemplate: PresentationLayoutTemplate = PresentationLayoutTemplate.AUTO_BALANCED,
    isGenerateActionPending: Boolean,
    onBack: () -> Unit,
    onConfirmTheme: (SlideThemeId, PresentationLayoutTemplate) -> Unit
) {
    BackHandler { onBack() }

    var selectedCategoryName by rememberSaveable { mutableStateOf(initialTheme.category.name) }
    var selectedThemeName by rememberSaveable { mutableStateOf(initialTheme.name) }
    var selectedLayoutName by rememberSaveable { mutableStateOf(initialLayoutTemplate.name) }

    val selectedCategory = DesignThemeCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: DesignThemeCategory.MINIMALIST
    val selectedTheme = SlideThemeId.fromRaw(selectedThemeName)
    val selectedLayout = PresentationLayoutTemplate.fromRaw(selectedLayoutName)

    val glassMood = LocalAyzenixGlassMood.current

    AyzenixAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Theme & Layout Studio",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pick Visual Theme + Slide Layout Blueprint before AI runs",
                                style = MaterialTheme.typography.labelSmall,
                                color = glassMood.accentPrimary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("theme_selection_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Create"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = glassMood.glassChromeTint,
                        titleContentColor = TextPrimaryDark
                    )
                )
            },
            bottomBar = {
                Surface(
                    color = glassMood.glassChromeTint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = { onConfirmTheme(selectedTheme, selectedLayout) },
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .height(54.dp)
                                .testTag("confirm_theme_generate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGenerateActionPending) {
                                    "Generate: ${selectedTheme.displayName} • ${selectedLayout.displayName}"
                                } else {
                                    "Apply ${selectedTheme.displayName} + ${selectedLayout.displayName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Brief context header card
                Surface(
                    color = glassMood.glassTint,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .ayzenixAnimatedGlassCard(shape = RoundedCornerShape(16.dp), borderAlpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(glassMood.accentPrimary.copy(alpha = 0.25f), glassMood.accentSecondary.copy(alpha = 0.25f)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = glassMood.accentPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topic.ifBlank { "Your Presentation Preview" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${studentName.ifBlank { "Presenter" }} • Roll: ${rollNumber.ifBlank { "CS-01" }} • $slideCount Slides",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Section 1: Layout Template Blueprint Pre-Selection (Before AI Processes Content)
                Surface(
                    color = glassMood.glassTint,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .ayzenixNeonBorder(shape = RoundedCornerShape(20.dp), alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DashboardCustomize,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. Slide Layout Template Blueprint",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimaryDark
                                )
                                Text(
                                    text = "Guides how AI arranges text, KPIs, comparisons & photos across slides",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PresentationLayoutTemplate.entries.forEach { layoutTemplate ->
                                LayoutTemplateCard(
                                    template = layoutTemplate,
                                    accentColor = selectedTheme.accentColor,
                                    isSelected = layoutTemplate == selectedLayout,
                                    onClick = { selectedLayoutName = layoutTemplate.name }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "2. Visual Theme & Color Palette",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark,
                    modifier = Modifier.padding(top = 2.dp)
                )

                // Design Theme Category Cards: Corporate, Minimalist, Academic, Creative
                DesignThemeCategory.entries.forEach { category ->
                    val isSelectedCategory = category == selectedCategory
                    val activeVariant = if (isSelectedCategory && selectedTheme.category == category) {
                        selectedTheme
                    } else {
                        category.defaultTheme
                    }

                    ThemeCategorySelectionCard(
                        category = category,
                        activeTheme = activeVariant,
                        selectedLayout = selectedLayout,
                        isSelected = isSelectedCategory,
                        topic = topic,
                        studentName = studentName,
                        rollNumber = rollNumber,
                        course = course,
                        institution = institution,
                        slideCount = slideCount,
                        onSelectCategory = {
                            selectedCategoryName = category.name
                            if (selectedTheme.category != category) {
                                selectedThemeName = category.defaultTheme.name
                            }
                        },
                        onSelectThemeVariant = { chosenVariant ->
                            selectedCategoryName = category.name
                            selectedThemeName = chosenVariant.name
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
    }
}

@Composable
private fun LayoutTemplateCard(
    template: PresentationLayoutTemplate,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else LocalAyzenixGlassMood.current.glassTint,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) LocalAyzenixGlassMood.current.accentPrimary else Color.White.copy(alpha = 0.16f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(194.dp)
            .clickable(onClick = onClick)
            .testTag("layout_template_card_${template.name}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini Visual Structural Wireframe Diagram
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberCard.copy(alpha = 0.9f))
                    .border(0.8.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                LayoutWireframeDiagram(template = template, accentColor = accentColor)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = template.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) NeonCyan else TextPrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected layout",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = template.tagline,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                template.blueprintSteps.take(4).forEach { step ->
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = step,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutWireframeDiagram(
    template: PresentationLayoutTemplate,
    accentColor: Color
) {
    val blockMuted = TextSecondaryDark.copy(alpha = 0.28f)
    val blockStrong = accentColor.copy(alpha = 0.72f)
    when (template) {
        PresentationLayoutTemplate.AUTO_BALANCED -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(3.dp)).background(blockStrong))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(blockMuted))
                    Box(Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(blockMuted))
                }
                Column(modifier = Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(blockStrong.copy(alpha = 0.4f)))
                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(blockMuted))
                }
            }
        }
        PresentationLayoutTemplate.SPLIT_STORYTELLING -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth(0.8f).height(8.dp).clip(RoundedCornerShape(3.dp)).background(blockStrong))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(2.dp)).background(blockMuted))
                    Box(Modifier.fillMaxWidth(0.9f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(blockMuted))
                    Box(Modifier.fillMaxWidth(0.75f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(blockMuted))
                }
                Box(Modifier.weight(0.9f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(blockStrong.copy(alpha = 0.45f)))
            }
        }
        PresentationLayoutTemplate.DATA_METRICS_FOCUS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth(0.55f).height(7.dp).clip(RoundedCornerShape(3.dp)).background(blockStrong))
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockStrong.copy(alpha = 0.45f)))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockMuted))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockMuted))
                }
            }
        }
        PresentationLayoutTemplate.HERO_VISUAL_SPOTLIGHT -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockStrong.copy(alpha = 0.35f))
                    .padding(6.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth(0.65f).height(8.dp).clip(RoundedCornerShape(3.dp)).background(blockStrong))
                    Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.65f)))
                }
            }
        }
        PresentationLayoutTemplate.COMPARISON_MATRIX -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth(0.6f).height(7.dp).clip(RoundedCornerShape(3.dp)).background(blockStrong))
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockStrong.copy(alpha = 0.36f)))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockMuted))
                }
            }
        }
    }
}

@Composable
private fun ThemeCategorySelectionCard(
    category: DesignThemeCategory,
    activeTheme: SlideThemeId,
    selectedLayout: PresentationLayoutTemplate,
    isSelected: Boolean,
    topic: String,
    studentName: String,
    rollNumber: String,
    course: String,
    institution: String,
    slideCount: Int,
    onSelectCategory: () -> Unit,
    onSelectThemeVariant: (SlideThemeId) -> Unit
) {
    val categoryIcon: ImageVector = when (category) {
        DesignThemeCategory.CORPORATE -> Icons.Rounded.BusinessCenter
        DesignThemeCategory.MINIMALIST -> Icons.Rounded.GridView
        DesignThemeCategory.ACADEMIC -> Icons.Rounded.School
        DesignThemeCategory.CREATIVE -> Icons.Rounded.AutoAwesome
    }

    val categoryAccent = activeTheme.accentColor

    val sampleDeck = remember(activeTheme, selectedLayout, topic, studentName, rollNumber, course, institution) {
        PresentationDeck(
            id = "preview_${category.name}",
            topic = topic.ifBlank { "${category.displayName} Presentation" },
            studentName = studentName.ifBlank { "Ayush Kumar" },
            rollNumber = rollNumber.ifBlank { "CS-2026-42" },
            course = course.ifBlank { "B.Tech CSE" },
            institution = institution.ifBlank { "AYZENIX Institute" },
            themeId = activeTheme.name,
            layoutTemplateId = selectedLayout.name,
            slideCount = slideCount.toLong()
        )
    }

    val sampleSlide = remember(category, activeTheme, selectedLayout, topic) {
        SlideItem(
            slideNumber = 1L,
            title = topic.ifBlank { "${category.displayName} Keynote Deck" },
            subtitle = "${activeTheme.displayName} • ${selectedLayout.displayName}",
            layoutType = SlideLayoutType.COVER.name,
            bullets = listOf(
                "Blueprint: ${selectedLayout.displayName} (${selectedLayout.tagline})",
                "Lifelike AI photography matched to your topic"
            )
        )
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                LocalAyzenixGlassMood.current.glassElevatedTint
            } else {
                LocalAyzenixGlassMood.current.glassTint
            }
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.ayzenixAnimatedGlassCard(shape = RoundedCornerShape(22.dp), borderAlpha = 0.85f)
                } else {
                    Modifier.ayzenixNeonBorder(width = 1.dp, shape = RoundedCornerShape(22.dp), alpha = 0.32f)
                }
            )
            .clickable(onClick = onSelectCategory)
            .testTag("theme_card_${category.name}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(categoryAccent.copy(alpha = 0.16f))
                            .border(1.dp, categoryAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = categoryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryDark
                        )
                        Text(
                            text = category.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = categoryAccent
                        )
                    }
                }

                if (isSelected) {
                    Surface(
                        color = NeonCyan,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = CyberVoid,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SELECTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberVoid,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            SlideCardCanvas(
                deck = sampleDeck,
                slide = sampleSlide,
                totalSlides = slideCount,
                isPhotoLoading = false
            )

            Text(
                text = category.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryDark
            )

            Surface(
                color = CyberVoid.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "AI Layout Style: ${category.layoutBlueprintSummary}",
                        style = MaterialTheme.typography.labelMedium,
                        color = categoryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Best for: ${category.bestFor}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimaryDark.copy(alpha = 0.85f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Color Palette Style",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    category.themes().forEach { variant ->
                        val variantSelected = variant == activeTheme && isSelected
                        FilterChip(
                            selected = variantSelected,
                            onClick = { onSelectThemeVariant(variant) },
                            leadingIcon = {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(variant.backgroundColor)
                                            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(variant.accentColor)
                                    )
                                }
                            },
                            label = { Text(variant.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("theme_variant_${variant.name}")
                        )
                    }
                }
            }
        }
    }
}
