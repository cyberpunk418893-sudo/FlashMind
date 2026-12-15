package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PresentationHistoryEntity
import com.example.data.local.PresentationHistoryRepository
import com.example.model.PresentationDeck
import com.example.model.PresentationLayoutTemplate
import com.example.model.SlideThemeId
import com.example.ui.theme.AyzenixAmbientBackdrop
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberCard
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(
    historyEntries: List<PresentationHistoryEntity>,
    decksById: Map<String, PresentationDeck>,
    onOpenDeck: (PresentationDeck) -> Unit,
    onOpenHistoryEntry: (PresentationHistoryEntity) -> Unit,
    onReExportEntry: (PresentationHistoryEntity, String) -> Unit,
    onReuseTopic: (String) -> Unit,
    onDeleteHistoryEntry: (Long, String) -> Unit,
    onClearHistory: () -> Unit,
    onCreateNewClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredHistory = remember(historyEntries, searchQuery) {
        if (searchQuery.isBlank()) historyEntries
        else {
            val q = searchQuery.trim().lowercase()
            historyEntries.filter {
                it.title.lowercase().contains(q) ||
                    it.studentName.lowercase().contains(q) ||
                    it.rollNumber.lowercase().contains(q) ||
                    it.themeName.lowercase().contains(q)
            }
        }
    }

    AyzenixAmbientBackdrop(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            val mood = com.example.ui.theme.LocalAyzenixGlassMood.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column {
                        Text(
                            text = "Offline Archive",
                            style = MaterialTheme.typography.headlineMedium,
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${historyEntries.size} locally cached decks • Reopen & export offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.TextSecondaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (historyEntries.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search past project titles, student or theme...") },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredHistory.isEmpty()) {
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
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text(
                            text = if (searchQuery.isBlank()) "No History Yet" else "No Matching Projects",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Every presentation you generate saves its metadata, cover thumbnail, and slides in local Room storage so you can re-open or re-export anytime — even offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onCreateNewClick) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Presentation")
                        }
                    }
                }
            } else {
                val dateFormatter = remember {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(filteredHistory, key = { index, item -> "hist_${index}_${item.id}" }) { _, entry ->
                        val matchingDeck = decksById[entry.deckId]
                        val hasCachedSlides = matchingDeck != null || entry.slidesJson.isNotBlank()
                        val formattedDate = remember(entry.updatedAtMillis, entry.createdAtMillis) {
                            val stamp = if (entry.updatedAtMillis > 0L) entry.updatedAtMillis else entry.createdAtMillis
                            dateFormatter.format(Date(stamp))
                        }
                        HistoryItemCard(
                            entry = entry,
                            formattedDate = formattedDate,
                            hasOpenableDeck = hasCachedSlides,
                            onOpenDeck = {
                                if (matchingDeck != null) {
                                    onOpenDeck(matchingDeck)
                                } else {
                                    onOpenHistoryEntry(entry)
                                }
                            },
                            onReExportPptx = { onReExportEntry(entry, "PPTX") },
                            onReExportPdf = { onReExportEntry(entry, "PDF") },
                            onReuseTopic = { onReuseTopic(entry.title) },
                            onDeleteEntry = { onDeleteHistoryEntry(entry.id, entry.thumbnailFileName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    entry: PresentationHistoryEntity,
    formattedDate: String,
    hasOpenableDeck: Boolean,
    onOpenDeck: () -> Unit,
    onReExportPptx: () -> Unit,
    onReExportPdf: () -> Unit,
    onReuseTopic: () -> Unit,
    onDeleteEntry: () -> Unit
) {
    val context = LocalContext.current
    val resolvedTheme = remember(entry.themeId) { SlideThemeId.fromRaw(entry.themeId) }
    val resolvedLayout = remember(entry.layoutTemplateId) {
        PresentationLayoutTemplate.fromRaw(entry.layoutTemplateId)
    }

    val thumbnailBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = entry.thumbnailFileName,
        key2 = entry.updatedAtMillis
    ) {
        value = if (entry.thumbnailFileName.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = PresentationHistoryRepository.getThumbnailFile(context, entry.thumbnailFileName)
                    com.example.util.DevicePerformanceProfile.decodeSampledBitmapFromFile(
                        file = file,
                        reqMaxDim = 480,
                        useRgb565 = true
                    )
                }.getOrNull()
            }
        }
    }

    Card(
        colors = AyzenixDefaults.cardColors(),
        border = AyzenixDefaults.subtleBorder(0.48f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = if (hasOpenableDeck) onOpenDeck else onReuseTopic)
            .testTag("history_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 16:9 Local Cached Cover Thumbnail Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(resolvedTheme.backgroundColor, resolvedTheme.surfaceColor)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = resolvedTheme.accentColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("history_thumbnail_${entry.id}")
            ) {
                val bmp = thumbnailBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Cover thumbnail for ${entry.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "FLASHMIND • ${resolvedTheme.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = resolvedTheme.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = resolvedTheme.titleColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.slideCount} Slides • ${resolvedLayout.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = resolvedTheme.bodyColor
                        )
                    }
                }

                // Floating Slide Count & Export Status Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.lastExportFormat.isNotBlank()) {
                        Surface(
                            color = EmeraldAccent.copy(alpha = 0.9f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "Last: ${entry.lastExportFormat}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${entry.slideCount} Slides",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.studentName.isNotBlank() || entry.rollNumber.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${entry.studentName}  •  Roll No: ${entry.rollNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDeleteEntry,
                    modifier = Modifier.testTag("delete_history_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete history entry",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = entry.themeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DashboardCustomize,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = NeonCyan
                        )
                        Text(
                            text = resolvedLayout.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Primary Actions: Quick Open & Reuse Topic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasOpenableDeck) {
                    Button(
                        onClick = onOpenDeck,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_open_${entry.id}")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Deck")
                    }
                }
                OutlinedButton(
                    onClick = onReuseTopic,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_reuse_${entry.id}")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reuse Topic")
                }
            }

            // Secondary Fast Re-Export Row (PPTX + PDF directly from Room offline cache)
            if (hasOpenableDeck) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReExportPptx,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_reexport_pptx_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Re-Export PPTX", color = NeonCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onReExportPdf,
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_reexport_pdf_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Re-Export PDF", color = EmeraldAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
