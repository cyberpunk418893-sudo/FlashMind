package com.example.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.RehearsalEvaluation
import com.example.model.RehearsalPersona
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaVioletSoft
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun RehearsalCoachPanel() {
    val context = LocalContext.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var pitchInput by remember { mutableStateOf("") }
    var selectedPersona by remember { mutableStateOf(RehearsalPersona.STRICT_PROFESSOR) }
    var isEvaluating by remember { mutableStateOf(false) }
    var evaluation by remember { mutableStateOf<RehearsalEvaluation?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun evaluatePitch() {
        val clean = pitchInput.trim()
        if (clean.isBlank()) {
            errorMessage = "Enter your presentation pitch, abstract, or speaker notes."
            return
        }
        isEvaluating = true
        errorMessage = null
        scope.launch {
            try {
                evaluation = repository.evaluateRehearsalPitch(clean, selectedPersona)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Coach evaluation timed out after 60s. Try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to evaluate pitch.")
            } finally {
                isEvaluating = false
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
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "AI Audience Persona Rehearsal Coach",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Practice against a realistic judge persona. Get clarity & pacing scores plus tough follow-up Q&A defense questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    Text("Choose Judge Persona", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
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
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pitchInput,
                        onValueChange = { pitchInput = it },
                        label = { Text("Speaker Notes / Pitch Summary *") },
                        placeholder = { Text("Paste your opening pitch, thesis methodology, or speaker script...") },
                        minLines = 3,
                        maxLines = 6,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rehearsal_pitch_input")
                    )

                    Button(
                        onClick = ::evaluatePitch,
                        enabled = !isEvaluating && pitchInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("evaluate_rehearsal_button")
                    ) {
                        if (isEvaluating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Evaluating Pitch...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rehearse with ${selectedPersona.displayName}", fontWeight = FontWeight.Bold)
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

        evaluation?.let { eval ->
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedPersona.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = eval.verdictHeadline,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = if (eval.clarityScore >= 75) EmeraldSoft else PlasmaVioletSoft,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${eval.clarityScore}/100",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (eval.clarityScore >= 75) EmeraldAccent else NeonCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text("Pacing Feedback: ${eval.pacingAdvice}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)

                        if (eval.strengths.isNotEmpty()) {
                            Text("Strengths", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
                            eval.strengths.forEach { s ->
                                Text("• $s", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            }
                        }

                        if (eval.improvements.isNotEmpty()) {
                            Text("Key Improvements", style = MaterialTheme.typography.labelLarge, color = NeonCrimson)
                            eval.improvements.forEach { imp ->
                                Text("• $imp", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            }
                        }

                        if (eval.qaItems.isNotEmpty()) {
                            Text("Tough Judge Follow-Up Q&A", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            eval.qaItems.forEachIndexed { idx, qa ->
                                Surface(
                                    color = CyberVoid,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CyberBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Q${idx + 1}: ${qa.question}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NeonCrimson,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Model Answer: ${qa.modelAnswer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldAccent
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
}
