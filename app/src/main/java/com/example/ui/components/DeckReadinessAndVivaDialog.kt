package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.PresentationDeck
import com.example.model.RehearsalEvaluation
import com.example.model.RehearsalPersona
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

data class DeckReadinessMetrics(
    val overallScore: Int,
    val grade: String,
    val notesCoveragePct: Int,
    val visualCoveragePct: Int,
    val concisenessPct: Int,
    val totalWords: Int,
    val estimatedMinutes: Int
)

fun computeDeckReadinessMetrics(deck: PresentationDeck): DeckReadinessMetrics {
    val slides = deck.slides
    if (slides.isEmpty()) {
        return DeckReadinessMetrics(0, "N/A", 0, 0, 0, 0, 1)
    }
    val notesCount = slides.count { it.speakerNotes.isNotBlank() }
    val photoCount = slides.count { it.imageFileName.isNotBlank() }
    val notesPct = ((notesCount * 100f) / slides.size).toInt().coerceIn(0, 100)
    val visualPct = ((photoCount * 100f) / slides.size).toInt().coerceIn(0, 100)

    val avgBulletsPerSlide = slides.map { it.bullets.size }.average()
    val conciseness = when {
        avgBulletsPerSlide in 2.0..4.5 -> 95
        avgBulletsPerSlide in 1.0..5.5 -> 82
        else -> 68
    }

    val words = slides.sumOf { s ->
        val t = s.title.split(Regex("\\s+")).count { it.isNotBlank() }
        val b = s.bullets.sumOf { bp -> bp.split(Regex("\\s+")).count { it.isNotBlank() } }
        val n = s.speakerNotes.split(Regex("\\s+")).count { it.isNotBlank() }
        t + b + n
    }
    val estMin = (words / 130.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(2)

    val score = ((notesPct * 0.35f) + (visualPct * 0.30f) + (conciseness * 0.35f))
        .toInt()
        .coerceIn(50, 100)
    val grade = when {
        score >= 92 -> "A+"
        score >= 85 -> "A"
        score >= 76 -> "B+"
        else -> "B"
    }

    return DeckReadinessMetrics(
        overallScore = score,
        grade = grade,
        notesCoveragePct = notesPct,
        visualCoveragePct = visualPct,
        concisenessPct = conciseness,
        totalWords = words,
        estimatedMinutes = estMin
    )
}

@Composable
fun DeckReadinessAndVivaDialog(
    deck: PresentationDeck,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { AiToolsRepository(context) }
    val metrics = remember(deck) { computeDeckReadinessMetrics(deck) }
    val mood = LocalAyzenixGlassMood.current

    var selectedPersona by remember { mutableStateOf(RehearsalPersona.STRICT_PROFESSOR) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var evaluation by remember { mutableStateOf<RehearsalEvaluation?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun runVivaSimulation() {
        isAnalyzing = true
        errorMessage = null
        val compiledDeckText = buildString {
            appendLine("Presentation Topic: ${deck.topic}")
            appendLine("Presenter: ${deck.studentName} (${deck.course}, ${deck.institution})")
            deck.slides.forEachIndexed { idx, slide ->
                appendLine("Slide ${idx + 1}: ${slide.title}")
                if (slide.subtitle.isNotBlank()) appendLine("  Subtitle: ${slide.subtitle}")
                slide.bullets.forEach { appendLine("  - $it") }
                if (slide.speakerNotes.isNotBlank()) appendLine("  Notes: ${slide.speakerNotes}")
            }
        }
        scope.launch {
            try {
                evaluation = repository.evaluateRehearsalPitch(compiledDeckText, selectedPersona)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Viva simulator timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Could not generate Viva Q&A right now.")
            } finally {
                isAnalyzing = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberVoid.copy(alpha = 0.98f),
            modifier = Modifier
                .fillMaxSize()
                .testTag("deck_viva_readiness_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = HackerMatrixDeep,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = null,
                                    tint = HackerMatrixGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "FLASHMIND 2036 • NEURAL PITCH & AUDIENCE SIMULATOR",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HackerMatrixBright
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        evaluation?.let { evalResult ->
                            IconButton(
                                onClick = { shareVivaCheatSheet(context, deck, selectedPersona, evalResult) },
                                modifier = Modifier.testTag("viva_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Viva Q&A", tint = NeonCyan)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("viva_dialog_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Readiness Score Hero Card
                    Surface(
                        color = CyberCard,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, mood.accentPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Deck Readiness Score",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${deck.slides.size} Slides • ${metrics.totalWords} Words • ~${metrics.estimatedMinutes} min talk",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark
                                    )
                                }
                                Surface(
                                    color = HackerMatrixDeep,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, HackerMatrixGreen)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = metrics.grade,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = HackerMatrixBright
                                        )
                                        Text(
                                            text = "${metrics.overallScore}/100",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HackerMatrixGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            ReadinessMetricBar(
                                label = "Bullet Clarity & Balance",
                                pct = metrics.concisenessPct,
                                color = NeonCyan
                            )
                            ReadinessMetricBar(
                                label = "Speaker Notes Coverage",
                                pct = metrics.notesCoveragePct,
                                color = EmeraldAccent
                            )
                            ReadinessMetricBar(
                                label = "HD Visual Slide Assets",
                                pct = metrics.visualCoveragePct,
                                color = StarAmber
                            )
                        }
                    }

                    // AI Viva & Pitch Q&A Simulator Card
                    Surface(
                        color = Color(0xFF0A1428),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.50f)),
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
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "AI Viva & Investor Q&A Simulator",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "Choose who will evaluate your presentation, then generate likely cross-questions and ideal model answers straight from your slides.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RehearsalPersona.entries.forEach { persona ->
                                    FilterChip(
                                        selected = selectedPersona == persona,
                                        onClick = { selectedPersona = persona },
                                        label = { Text(persona.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan.copy(alpha = 0.20f),
                                            selectedLabelColor = NeonCyan
                                        )
                                    )
                                }
                            }

                            Button(
                                onClick = { runVivaSimulation() },
                                enabled = !isAnalyzing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = Color(0xFF04101D)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("run_viva_simulation_button")
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF04101D)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyzing Deck & Preparing Questions...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (evaluation == null) "Generate Viva Q&A & Audit" else "Re-Generate Viva Q&A",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            errorMessage?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonCrimson
                                )
                            }
                        }
                    }

                    // Evaluation Results
                    evaluation?.let { eval ->
                        Surface(
                            color = CyberCard,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        text = "${selectedPersona.displayName} Verdict",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldAccent
                                    )
                                    Surface(
                                        color = EmeraldAccent.copy(alpha = 0.16f),
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "Score: ${eval.clarityScore}/100",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldAccent,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = eval.verdictHeadline,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                if (eval.strengths.isNotEmpty()) {
                                    Text(
                                        text = "Strengths",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HackerMatrixBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                    eval.strengths.forEach { s ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(s, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                                        }
                                    }
                                }

                                if (eval.improvements.isNotEmpty()) {
                                    Text(
                                        text = "Quick Fixes Before Presenting",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StarAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    eval.improvements.forEach { imp ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                Icons.Rounded.TipsAndUpdates,
                                                contentDescription = null,
                                                tint = StarAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(imp, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                                        }
                                    }
                                }

                                if (eval.qaItems.isNotEmpty()) {
                                    Text(
                                        text = "Likely Viva / Cross-Questions & Ideal Answers",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    eval.qaItems.forEachIndexed { qIdx, qa ->
                                        Surface(
                                            color = CyberVoid.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.30f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.QuestionAnswer,
                                                        contentDescription = null,
                                                        tint = NeonCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Q${qIdx + 1}: ${qa.question}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "Ideal Answer: ${qa.modelAnswer}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFCBD5E1),
                                                    lineHeight = 19.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ReadinessMetricBar(
    label: String,
    pct: Int,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFE2E8F0)
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { (pct / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

private fun shareVivaCheatSheet(
    context: Context,
    deck: PresentationDeck,
    persona: RehearsalPersona,
    eval: RehearsalEvaluation
) {
    val sb = StringBuilder()
    sb.appendLine("AYZENIX v30.0.0 — VIVA & PITCH Q&A CHEAT SHEET")
    sb.appendLine("Topic: ${deck.topic}")
    sb.appendLine("Evaluator Persona: ${persona.displayName} (Score: ${eval.clarityScore}/100)")
    sb.appendLine("Verdict: ${eval.verdictHeadline}\n")
    eval.qaItems.forEachIndexed { index, qa ->
        sb.appendLine("Q${index + 1}: ${qa.question}")
        sb.appendLine("Ans: ${qa.modelAnswer}\n")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${deck.topic} - Viva Q&A Prep")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share Viva Prep Sheet"))
}
