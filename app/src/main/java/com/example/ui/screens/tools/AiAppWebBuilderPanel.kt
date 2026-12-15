package com.example.ui.screens.tools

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.AppWebBlueprint
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AiAppWebBuilderPanel() {
    val context = LocalContext.current
    val repository = remember { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var promptInput by remember { mutableStateOf("") }
    var selectedPresetType by remember { mutableStateOf("Web App") }
    var isBuilding by remember { mutableStateOf(false) }
    var blueprint by remember { mutableStateOf<AppWebBlueprint?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copiedCode by remember { mutableStateOf(false) }

    fun buildAppOrWebsite(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            errorMessage = "Please enter what kind of website or app you want to build."
            return
        }
        isBuilding = true
        errorMessage = null
        blueprint = null

        scope.launch {
            runCatching {
                repository.generateAppWebBlueprint(
                    presetType = selectedPresetType,
                    prompt = clean
                )
            }.onSuccess { bp ->
                blueprint = bp
                isBuilding = false
            }.onFailure { err ->
                if (err is CancellationException) throw err
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(err, "Failed to build app. Please try again.")
                isBuilding = false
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
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "AI Web & App Builder Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Koi bhi website ya mobile app banayein! Type any concept and AYZENIX AI will generate complete architecture, features, and source code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Web App", "Android Mobile App", "E-Commerce Store", "Portfolio Landing", "AI Dashboard").forEach { preset ->
                            FilterChip(
                                selected = selectedPresetType == preset,
                                onClick = { selectedPresetType = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("Describe your Website or App Concept *") },
                        placeholder = { Text("e.g., Crypto portfolio tracker with live charts & AI alerts...") },
                        minLines = 3,
                        maxLines = 4,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_web_prompt_input")
                    )

                    Button(
                        onClick = { buildAppOrWebsite(promptInput) },
                        enabled = !isBuilding && promptInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("build_app_web_button")
                    ) {
                        if (isBuilding) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Architecting App & Generating Code...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Build My Website / App Now", fontWeight = FontWeight.Bold)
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

        blueprint?.let { bp ->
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bp.appTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tech Stack: ${bp.techStack}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(bp.sourceCode))
                                    copiedCode = true
                                },
                                modifier = Modifier.testTag("copy_generated_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy source code",
                                    tint = if (copiedCode) Color.Green else NeonCyan
                                )
                            }
                        }

                        Text(
                            text = bp.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE2E8F0)
                        )

                        Text(
                            text = "Core Features:",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        bp.features.forEach { feat ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NeonCyan)
                                )
                                Text(
                                    text = feat,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Generated Source Code Blueprint:",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )

                        Surface(
                            color = CyberVoid,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CyberBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = bp.sourceCode,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF38BDF8),
                                    maxLines = 40,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
