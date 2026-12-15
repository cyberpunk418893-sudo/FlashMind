package com.example.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.FactCheckResult
import com.example.security.SecurityUrlSanitizer
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import com.example.util.AiResponseFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun FactCheckerPanel() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var claimsInput by remember { mutableStateOf("") }
    var citationStyle by remember { mutableStateOf("IEEE") }
    var isChecking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<FactCheckResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copiedBanner by remember { mutableStateOf(false) }

    fun runFactCheck() {
        val clean = claimsInput.trim()
        if (clean.isBlank()) {
            errorMessage = "Enter a presentation claim, stat, or date to verify."
            return
        }
        isChecking = true
        errorMessage = null
        copiedBanner = false
        scope.launch {
            try {
                result = repository.factCheckClaims(clean, citationStyle)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Search verification timed out after 60s. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Fact-check failed.")
            } finally {
                isChecking = false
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
                        Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "AI Fact-Checker & Citation Finder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Verify statistics, dates, and research claims against live Google Search grounding and generate academic citations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    OutlinedTextField(
                        value = claimsInput,
                        onValueChange = { claimsInput = it },
                        label = { Text("Claims or Stats to Verify *") },
                        placeholder = { Text("e.g., Global solar capacity grew over 30% in 2024; India ranks 3rd in renewable growth.") },
                        minLines = 3,
                        maxLines = 5,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fact_checker_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Citation Style:", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        listOf("IEEE", "APA", "MLA").forEach { style ->
                            FilterChip(
                                selected = citationStyle == style,
                                onClick = { citationStyle = style },
                                label = { Text(style) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    Button(
                        onClick = ::runFactCheck,
                        enabled = !isChecking && claimsInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("run_fact_check_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying with Live Search...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verify Facts & Build Citations", fontWeight = FontWeight.Bold)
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

        result?.let { fc ->
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = EmeraldSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Verdict: ${fc.verdictSummary}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        val formattedAnalysis = remember(fc.verifiedAnalysis) {
                            AiResponseFormatter.formatProfessionalAnnotatedReply(
                                raw = fc.verifiedAnalysis,
                                headingColor = NeonCyan,
                                bulletColor = EmeraldAccent,
                                boldColor = Color.White
                            )
                        }
                        Text(
                            text = formattedAnalysis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )

                        if (fc.formattedCitations.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$citationStyle Citations (${fc.formattedCitations.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(fc.formattedCitations.joinToString("\n")))
                                        copiedBanner = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy citations", tint = NeonCyan)
                                }
                            }
                            if (copiedBanner) {
                                Text("Citations copied to clipboard!", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                            }
                            fc.formattedCitations.forEach { cite ->
                                Surface(
                                    color = CyberVoid,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CyberBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = cite,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        if (fc.webSources.isNotEmpty()) {
                            Text("Grounded Web Sources", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            fc.webSources.forEach { src ->
                                Surface(
                                    onClick = {
                                        val safeUri = SecurityUrlSanitizer.sanitizeExternalWebUrl(src.uri)
                                        if (safeUri.isNotBlank()) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUri)))
                                            }
                                        }
                                    },
                                    color = CyberVoid,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = src.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NeonCyan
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
