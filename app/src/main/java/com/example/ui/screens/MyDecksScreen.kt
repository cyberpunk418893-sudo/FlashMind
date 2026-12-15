package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeckStatus
import com.example.model.PresentationDeck
import com.example.ui.components.ExportFormat
import com.example.ui.components.SlideCardCanvas
import com.example.ui.components.SlideExportPreviewDialog
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioGraphite
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.viewmodel.UiState

private enum class MyDecksFilter(val label: String) {
    ALL("All"),
    READY("Ready"),
    DRAFTS("Drafts"),
    APPROVED("Approved")
}

@Composable
fun MyDecksScreen(
    decksState: UiState<List<PresentationDeck>>,
    isExporting: Boolean,
    onOpenDeck: (PresentationDeck) -> Unit,
    onDownloadPptx: (PresentationDeck) -> Unit,
    onDownloadPdf: (PresentationDeck) -> Unit,
    onSharePptx: (PresentationDeck) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onCreateNewClick: () -> Unit,
    onResumeDraft: (PresentationDeck) -> Unit = {},
    isAdmin: Boolean = false,
    refiningDeckSlide: Pair<String, Int>? = null,
    onAutoRefineSlide: ((PresentationDeck, Int) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(MyDecksFilter.ALL) }
    var pendingPreview by remember { mutableStateOf<Pair<PresentationDeck, ExportFormat>?>(null) }
    val haptics = LocalHapticFeedback.current

    AyzenixAmbientBackdrop(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            val mood = com.example.ui.theme.LocalAyzenixGlassMood.current
            val totalDecks = (decksState as? UiState.Success)?.data?.size ?: 0
            val totalSlides = (decksState as? UiState.Success)?.data?.sumOf { it.slides.size } ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cloud Library",
                        style = MaterialTheme.typography.headlineMedium,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Present, refine with AI & export .PPTX / .PDF",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
                Surface(
                    color = StudioSurface,
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioHairline)
                ) {
                    Text(
                        text = "$totalDecks Decks • $totalSlides Slides",
                        style = MaterialTheme.typography.labelSmall,
                        color = mood.accentPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search saved decks by title, name, or roll no...") },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("decks_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (decksState is UiState.Success && decksState.data.isNotEmpty()) {
                val allDecks = decksState.data
                val counts = remember(allDecks) {
                    mapOf(
                        MyDecksFilter.ALL to allDecks.size,
                        MyDecksFilter.READY to allDecks.count { it.resolvedStatus() == DeckStatus.GENERATED },
                        MyDecksFilter.DRAFTS to allDecks.count { it.resolvedStatus() == DeckStatus.DRAFT },
                        MyDecksFilter.APPROVED to allDecks.count {
                            val s = it.resolvedStatus()
                            s == DeckStatus.APPROVED || s == DeckStatus.FEATURED
                        }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MyDecksFilter.entries.forEach { filter ->
                        val count = counts[filter] ?: 0
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFilter = filter
                            },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StudioGraphite,
                                selectedContainerColor = mood.accentPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = mood.accentPrimary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            when (decksState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = decksState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(decksState.data, searchQuery, selectedFilter) {
                        val byFilter = when (selectedFilter) {
                            MyDecksFilter.ALL -> decksState.data
                            MyDecksFilter.READY -> decksState.data.filter { it.resolvedStatus() == DeckStatus.GENERATED }
                            MyDecksFilter.DRAFTS -> decksState.data.filter { it.resolvedStatus() == DeckStatus.DRAFT }
                            MyDecksFilter.APPROVED -> decksState.data.filter {
                                val s = it.resolvedStatus()
                                s == DeckStatus.APPROVED || s == DeckStatus.FEATURED
                            }
                        }
                        if (searchQuery.isBlank()) byFilter
                        else {
                            val q = searchQuery.trim().lowercase()
                            byFilter.filter {
                                it.topic.lowercase().contains(q) ||
                                    it.studentName.lowercase().contains(q) ||
                                    it.rollNumber.lowercase().contains(q)
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Slideshow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Text(
                                    text = if (searchQuery.isBlank()) "No Presentations Yet" else "No Matching Decks",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Enter a topic, your Name and Roll Number on the Create tab to generate a presentation with realistic photos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onCreateNewClick) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create Your First PPT")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(filtered, key = { index, item -> "deck_${index}_${item.id}" }) { _, deck ->
                                DeckGalleryCard(
                                    deck = deck,
                                    isExporting = isExporting,
                                    onOpen = { onOpenDeck(deck) },
                                    onResumeDraft = { onResumeDraft(deck) },
                                    onDownloadPptx = { pendingPreview = deck to ExportFormat.PPTX },
                                    onDownloadPdf = { pendingPreview = deck to ExportFormat.PDF },
                                    onShare = { onSharePptx(deck) },
                                    onDelete = { onDeleteDeck(deck.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingPreview?.let { (previewDeck, initialFmt) ->
        val liveDeck = (decksState as? UiState.Success)?.data
            ?.firstOrNull { it.id == previewDeck.id } ?: previewDeck
        val liveStatus = liveDeck.resolvedStatus()
        val canRefine = isAdmin || (liveStatus != DeckStatus.APPROVED && liveStatus != DeckStatus.FEATURED)
        SlideExportPreviewDialog(
            deck = liveDeck,
            initialFormat = initialFmt,
            isExporting = isExporting,
            canEditSlide = canRefine,
            refiningSlideIndex = refiningDeckSlide?.takeIf { it.first == liveDeck.id }?.second,
            onAutoRefineSlide = onAutoRefineSlide?.let { cb -> { idx -> cb(liveDeck, idx) } },
            onDismiss = { pendingPreview = null },
            onConfirmDownload = { chosen ->
                if (chosen == ExportFormat.PDF) onDownloadPdf(liveDeck) else onDownloadPptx(liveDeck)
            },
            onShareExport = { chosen ->
                if (chosen == ExportFormat.PPTX) onSharePptx(liveDeck) else onDownloadPdf(liveDeck)
            }
        )
    }
}

@Composable
private fun DeckGalleryCard(
    deck: PresentationDeck,
    isExporting: Boolean,
    onOpen: () -> Unit,
    onResumeDraft: () -> Unit,
    onDownloadPptx: () -> Unit,
    onDownloadPdf: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val status = deck.resolvedStatus()
    Card(
        colors = AyzenixDefaults.cardColors(),
        border = AyzenixDefaults.subtleBorder(0.48f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("deck_card_${deck.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            deck.slides.firstOrNull()?.let { coverSlide ->
                SlideCardCanvas(
                    deck = deck,
                    slide = coverSlide,
                    totalSlides = deck.slides.size,
                    isThumbnail = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = deck.topic,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${deck.studentName}  •  Roll No: ${deck.rollNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusBadge(status = status)
            }

            if (deck.adminNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Admin Note: ${deck.adminNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Row 1: Primary Open/Resume + Share & Delete Glass Icon Cluster
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (status == DeckStatus.DRAFT) {
                    Button(
                        onClick = onResumeDraft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("resume_draft_deck_button_${deck.id}")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resume AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Preview", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Button(
                        onClick = onOpen,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("View & Edit Slides", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = CircleShape
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onShare, enabled = !isExporting) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share presentation"
                            )
                        }
                        if (status != DeckStatus.APPROVED && status != DeckStatus.FEATURED) {
                            IconButton(onClick = onDelete) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete presentation",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Row 2: Clean 50/50 Export Actions (PPTX | PDF)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDownloadPptx,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PPTX", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onDownloadPdf,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: DeckStatus) {
    val (bg, fg) = when (status) {
        DeckStatus.APPROVED -> EmeraldSoft to EmeraldAccent
        DeckStatus.FEATURED -> StudioAmberSoft to StudioAmber
        DeckStatus.GENERATED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        DeckStatus.DRAFT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = CircleShape) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
