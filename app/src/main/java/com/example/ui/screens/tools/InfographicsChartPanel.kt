package com.example.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.ChartDataPoint
import com.example.model.ChartVisualType
import com.example.model.InfographicChartResult
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlin.math.max

private val CHART_PALETTE = listOf(
    Color(0xFF00D4FF),
    Color(0xFFFF2E54),
    Color(0xFF34D399),
    Color(0xFFF59E0B),
    Color(0xFF818CF8),
    Color(0xFF38BDF8)
)

@Composable
fun InfographicsChartPanel(
    onSendTopicToPpt: (String) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var metricInput by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var chartResult by remember { mutableStateOf<InfographicChartResult?>(null) }
    var activeChartType by remember { mutableStateOf(ChartVisualType.BAR) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun generateChart() {
        val clean = metricInput.trim()
        if (clean.isBlank()) {
            errorMessage = "Enter a topic or numeric stats to visualize."
            return
        }
        isGenerating = true
        errorMessage = null
        scope.launch {
            try {
                val res = repository.generateInfographicChart(clean)
                chartResult = res
                activeChartType = res.recommendedType
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Chart synthesis timed out after 60s."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to generate chart.")
            } finally {
                isGenerating = false
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.6f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Auto-Generated Data Charts & Infographics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Turn any topic or raw numbers into crisp vector Bar & Donut infographic visuals ready for your presentation slides.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    OutlinedTextField(
                        value = metricInput,
                        onValueChange = { metricInput = it },
                        label = { Text("Topic or Raw Data Values *") },
                        placeholder = { Text("e.g., Global Cloud Market Share 2026: AWS 31%, Azure 25%, GCP 12%, Others 32%") },
                        minLines = 2,
                        maxLines = 4,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chart_data_input")
                    )

                    Button(
                        onClick = ::generateChart,
                        enabled = !isGenerating && metricInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_chart_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Building Vector Infographic...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Infographic Chart", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        errorMessage?.let { err ->
            item {
                AyzenixQuotaErrorBanner(
                    message = err,
                    onDismiss = { errorMessage = null }
                )
            }
        }

        chartResult?.let { chart ->
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = chart.chartTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChartVisualType.entries.forEach { type ->
                                FilterChip(
                                    selected = activeChartType == type,
                                    onClick = { activeChartType = type },
                                    label = { Text(type.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }

                        Surface(
                            color = CyberVoid,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                when (activeChartType) {
                                    ChartVisualType.BAR -> NativeBarChartCanvas(points = chart.dataPoints)
                                    ChartVisualType.DONUT -> NativeDonutChartCanvas(points = chart.dataPoints)
                                }

                                // Color Legend
                                chart.dataPoints.forEachIndexed { idx, pt ->
                                    val dotColor = CHART_PALETTE[idx % CHART_PALETTE.size]
                                    val unitSuffix = if (chart.unit.isNotBlank()) " ${chart.unit}" else ""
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
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Text(
                                                text = pt.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White
                                            )
                                        }
                                        Text(
                                            text = "${formatChartVal(pt.value)}$unitSuffix",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = dotColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (chart.insightSummary.isNotBlank()) {
                            Text(
                                text = "Key Takeaway: ${chart.insightSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldAccent
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val dataSummary = chart.dataPoints.joinToString(", ") {
                                    "${it.label}: ${formatChartVal(it.value)} ${chart.unit}".trim()
                                }
                                onSendTopicToPpt("${chart.chartTitle} ($dataSummary)")
                            },
                            border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_chart_to_ppt_button")
                        ) {
                            Text("Build Presentation Slide Deck with This Data", color = NeonCrimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeBarChartCanvas(points: List<ChartDataPoint>) {
    val maxVal = max(1.0, points.maxOfOrNull { it.value } ?: 1.0)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas
        val count = points.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.54f).coerceAtLeast(12f)
        val topPad = 14f
        val bottomPad = 10f
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)

        // Subtle baseline
        drawLine(
            color = Color(0xFF334155),
            start = Offset(0f, size.height - bottomPad),
            end = Offset(size.width, size.height - bottomPad),
            strokeWidth = 2f
        )

        points.forEachIndexed { idx, pt ->
            val ratio = (pt.value / maxVal).toFloat().coerceIn(0.04f, 1f)
            val barH = usableHeight * ratio
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
            val top = size.height - bottomPad - barH
            drawRoundRect(
                color = CHART_PALETTE[idx % CHART_PALETTE.size],
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
    }
}

@Composable
private fun NativeDonutChartCanvas(points: List<ChartDataPoint>) {
    val total = max(0.001, points.sumOf { it.value })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            if (size.minDimension <= 2f) return@Canvas
            val strokePx = 28.dp.toPx().coerceAtMost(size.minDimension * 0.4f)
            val diameter = (minOf(size.width, size.height) - strokePx).coerceAtLeast(1f)
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            var startAngle = -90f
            points.forEachIndexed { idx, pt ->
                val sweep = ((pt.value / total) * 360.0).toFloat()
                drawArc(
                    color = CHART_PALETTE[idx % CHART_PALETTE.size],
                    startAngle = startAngle,
                    sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${points.size}",
                style = MaterialTheme.typography.titleLarge,
                color = PlasmaViolet,
                fontWeight = FontWeight.ExtraBold
            )
            Text("Metrics", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
        }
    }
}

private fun formatChartVal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format("%.1f", value)
}
