package com.example.ui.screens.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.MindMapBranch
import com.example.model.MindMapResult
import com.example.model.MindMapUiState
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.ayzenixNeonBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val SingularityCyan = Color(0xFF00E5FF)
private val SingularityRose = Color(0xFFFF2A85)
private val SingularityGold = Color(0xFFFFE082)
private val SingularityEmerald = Color(0xFF10B981)
private val SingularityViolet = Color(0xFFB388FF)

private val BranchAccents = listOf(
    SingularityCyan,
    SingularityRose,
    SingularityGold,
    SingularityEmerald,
    SingularityViolet
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindMapPanel(
    mindMapState: MindMapUiState,
    onGenerateMindMap: (String) -> Unit,
    onClearMindMap: () -> Unit,
    onSendTopicToPpt: (String) -> Unit
) {
    var topicInput by rememberSaveable { mutableStateOf("") }
    val expandedState = remember(mindMapState) { mutableStateMapOf<Int, Boolean>() }
    var selectedBranchIdx by remember(mindMapState) { mutableStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = Color(0xFF060E21),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .ayzenixNeonBorder(width = 1.2.dp, shape = RoundedCornerShape(22.dp), alpha = 0.72f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            SingularityCyan.copy(alpha = 0.28f),
                                            SingularityRose.copy(alpha = 0.25f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = "AI Mind Map Builder",
                                tint = SingularityCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "AI Mind Map Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    color = SingularityRose.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, SingularityRose.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "v25",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SingularityGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Convert any chapter or notes into a radial study graph + 1-tap PPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                    }

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Topic, chapter, or pasted notes") },
                        placeholder = { Text("e.g., Operating Systems, Photosynthesis, Zero Trust Security") },
                        trailingIcon = {
                            if (topicInput.isNotBlank()) {
                                IconButton(onClick = { topicInput = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear topic",
                                        tint = TextSecondaryDark
                                    )
                                }
                            }
                        },
                        minLines = 2,
                        maxLines = 4,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mind_map_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Photosynthesis",
                            "Operating Systems",
                            "Cybersecurity Zero Trust",
                            "Quantum Computing"
                        ).forEach { sample ->
                            AssistChip(
                                onClick = { topicInput = sample },
                                label = { Text(sample, color = SingularityCyan) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = SingularityGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFF0C1834)
                                ),
                                border = BorderStroke(1.dp, SingularityCyan.copy(alpha = 0.35f))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateMindMap(topicInput) },
                            enabled = topicInput.isNotBlank() && mindMapState !is MindMapUiState.Generating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SingularityCyan,
                                contentColor = Color(0xFF030916)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("mind_map_generate_button")
                        ) {
                            if (mindMapState is MindMapUiState.Generating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF030916)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mapping Graph...", fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountTree,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Mind Map", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        if (mindMapState is MindMapUiState.Success) {
                            OutlinedButton(
                                onClick = onClearMindMap,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("mind_map_clear_button")
                            ) {
                                Text("Reset", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        when (mindMapState) {
            is MindMapUiState.Idle -> {
                item {
                    Surface(
                        color = Color(0xFF091229),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Visual Concept Mapping Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = SingularityCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pick a quick topic above or paste study notes. AYZENIX v25 builds an interactive radial hub-and-spoke diagram, core branch takeaways, a memory hook, and a 1-tap PPT converter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }
                }
            }

            is MindMapUiState.Generating -> {
                item {
                    Surface(
                        color = Color(0xFF07132B),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, SingularityCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = SingularityCyan,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = "Synthesizing Aether Mind Map...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Connecting central theme, branches & revision hooks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SingularityGold
                                )
                            }
                        }
                    }
                }
            }

            is MindMapUiState.Error -> {
                item {
                    AyzenixQuotaErrorBanner(
                        message = mindMapState.message,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is MindMapUiState.Success -> {
                val map = mindMapState.map

                // Radial Mind Map Canvas Graph
                item {
                    RadialMindMapDiagramCard(
                        map = map,
                        selectedBranchIndex = selectedBranchIdx,
                        onSelectBranch = { idx ->
                            selectedBranchIdx = idx
                            expandedState[idx] = true
                        }
                    )
                }

                // Memory Hook Flashcard
                if (map.memoryHook.isNotBlank()) {
                    item {
                        Surface(
                            color = Color(0xFF141126),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SingularityGold.copy(alpha = 0.48f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = "Memory Hook",
                                    tint = SingularityGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "MEMORY HOOK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SingularityGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = map.memoryHook,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Color-Coded Expandable Branches
                itemsIndexed(map.branches) { index, branch ->
                    val accent = BranchAccents[index % BranchAccents.size]
                    val isExpanded = expandedState[index] ?: (index == selectedBranchIdx)
                    MindMapBranchCard(
                        index = index,
                        branch = branch,
                        accent = accent,
                        isExpanded = isExpanded,
                        onToggle = {
                            selectedBranchIdx = index
                            expandedState[index] = !isExpanded
                        }
                    )
                }

                // 1-Tap Convert Mind Map to PPT CTA
                item {
                    val pptOutlinePrompt = remember(map) {
                        val branchSummary = map.branches.joinToString(" | ") { b ->
                            "${b.title}: ${b.subNodes.take(3).joinToString(", ")}"
                        }
                        "${map.topicTitle} — ${map.centralSummary}. Key branches: $branchSummary"
                    }
                    Button(
                        onClick = { onSendTopicToPpt(pptOutlinePrompt) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SingularityRose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 52.dp)
                            .testTag("mind_map_to_ppt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Slideshow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Convert Mind Map to PPT",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun RadialMindMapDiagramCard(
    map: MindMapResult,
    selectedBranchIndex: Int,
    onSelectBranch: (Int) -> Unit
) {
    Surface(
        color = Color(0xFF040917),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, SingularityCyan.copy(alpha = 0.50f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mind_map_diagram_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "INTERACTIVE STUDY GRAPH • TAP A NODE",
                style = MaterialTheme.typography.labelSmall,
                color = SingularityCyan,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = map.centralSummary,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryDark
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0E1F46),
                                Color(0xFF040815)
                            )
                        )
                    )
            ) {
                val count = map.branches.size.coerceAtLeast(1)
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                val centerX = wPx / 2f
                val centerY = hPx / 2f
                val radiusX = (wPx * 0.34f).coerceAtLeast(60f)
                val radiusY = (hPx * 0.34f).coerceAtLeast(52f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.minDimension <= 2f) return@Canvas
                    // Subtle orbital guide ring
                    drawCircle(
                        color = SingularityCyan.copy(alpha = 0.16f),
                        radius = (minOf(radiusX, radiusY) * 1.02f).coerceAtLeast(1f),
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    )

                    map.branches.forEachIndexed { idx, _ ->
                        val angle = (-PI / 2.0) + (2.0 * PI * idx / count)
                        val nodeX = (size.width / 2f) + (radiusX * cos(angle)).toFloat()
                        val nodeY = (size.height / 2f) + (radiusY * sin(angle)).toFloat()
                        val accent = BranchAccents[idx % BranchAccents.size]
                        val isSelected = idx == selectedBranchIndex

                        drawLine(
                            color = accent.copy(alpha = if (isSelected) 0.92f else 0.45f),
                            start = Offset(size.width / 2f, size.height / 2f),
                            end = Offset(nodeX, nodeY),
                            strokeWidth = if (isSelected) 5f else 2.5f
                        )
                        drawCircle(
                            color = accent.copy(alpha = if (isSelected) 0.40f else 0.18f),
                            radius = if (isSelected) 22f else 14f,
                            center = Offset(nodeX, nodeY)
                        )
                    }
                }

                // Central Hub Pill
                Surface(
                    color = Color(0xFF081B38),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, SingularityCyan),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(min = 90.dp, max = 148.dp)
                ) {
                    Text(
                        text = map.topicTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                // Radial Branch Pills positioned around center
                map.branches.forEachIndexed { idx, branch ->
                    val angle = (-PI / 2.0) + (2.0 * PI * idx / count)
                    val dx = (radiusX * cos(angle)).roundToInt()
                    val dy = (radiusY * sin(angle)).roundToInt()
                    val accent = BranchAccents[idx % BranchAccents.size]
                    val isSelected = idx == selectedBranchIndex

                    Surface(
                        color = if (isSelected) accent.copy(alpha = 0.28f) else Color(0xFF0A142B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else accent.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(dx, dy) }
                            .widthIn(max = 118.dp)
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onSelectBranch(idx) }
                            .testTag("mind_map_node_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. ${branch.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MindMapBranchCard(
    index: Int,
    branch: MindMapBranch,
    accent: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = Color(0xFF081126),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isExpanded) 1.4.dp else 1.dp,
            color = accent.copy(alpha = if (isExpanded) 0.78f else 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("mind_map_branch_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = branch.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse branch" else "Expand branch",
                    tint = accent
                )
            }

            Text(
                text = branch.coreInsight,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE2E8F0)
            )

            AnimatedVisibility(visible = isExpanded) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    branch.subNodes.forEach { sub ->
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
                        ) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
