package com.example.ui.screens.tools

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import com.example.util.AiResponseFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultilingualTranslatorPanel() {
    val context = LocalContext.current
    val repository = remember { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var sourceText by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Hindi") }
    var isTranslating by remember { mutableStateOf(false) }
    var translatedResult by remember { mutableStateOf<String?>(null) }
    var phoneticDubbing by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var expandedLanguage by remember { mutableStateOf(false) }

    val languages = listOf("Hindi", "Tamil", "Telugu", "Bengali", "Marathi", "Spanish", "French", "German", "Japanese", "Arabic")

    fun translateAndDub() {
        val clean = sourceText.trim()
        if (clean.isBlank()) {
            errorMessage = "Please enter text or speech notes to translate."
            return
        }
        isTranslating = true
        errorMessage = null
        translatedResult = null
        phoneticDubbing = null

        scope.launch {
            runCatching {
                val prompt = buildString {
                    appendLine("You are an expert AI localization and speech translation engine.")
                    appendLine("Translate the following presentation notes into $targetLanguage with professional orator style.")
                    appendLine("Return a strict JSON object with:")
                    appendLine("1. 'translatedText': exact high-quality translation in $targetLanguage")
                    appendLine("2. 'phoneticDubbing': phonetic pronunciation guide / Romanized script for smooth live voice delivery")
                    appendLine("Text to translate: \"$clean\"")
                }
                val raw = repository.generateCustomResponse(prompt)
                val patternTrans = "\"translatedText\"\\s*:\\s*\"([^\"]*)\"".toRegex()
                val patternPhon = "\"phoneticDubbing\"\\s*:\\s*\"([^\"]*)\"".toRegex()
                val tText = patternTrans.find(raw)?.groupValues?.get(1)?.replace("\\n", "\n") ?: clean
                val pDub = patternPhon.find(raw)?.groupValues?.get(1)?.replace("\\n", "\n") ?: "Read aloud naturally."
                tText to pDub
            }.onSuccess { (trans, phon) ->
                translatedResult = trans
                phoneticDubbing = phon
                isTranslating = false
            }.onFailure { err ->
                if (err is CancellationException) throw err
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(err, "Translation failed.")
                isTranslating = false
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
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "AI Live Multilingual Voice Translation & Dubbing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Translate presentation speech notes into 10+ languages with phonetic dubbing guides for live international delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    ExposedDropdownMenuBox(
                        expanded = expandedLanguage,
                        onExpandedChange = { expandedLanguage = it }
                    ) {
                        OutlinedTextField(
                            value = targetLanguage,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Language") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedLanguage) },
                            colors = AyzenixDefaults.cyberTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                                .testTag("target_language_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = expandedLanguage,
                            onDismissRequest = { expandedLanguage = false }
                        ) {
                            languages.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
                                    onClick = {
                                        targetLanguage = lang
                                        expandedLanguage = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = { sourceText = it },
                        label = { Text("Presentation Notes / Script *") },
                        placeholder = { Text("Enter or paste speaker notes to translate & dub...") },
                        minLines = 3,
                        maxLines = 5,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translator_source_input")
                    )

                    Button(
                        onClick = ::translateAndDub,
                        enabled = !isTranslating && sourceText.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("translate_button")
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Translating & Dubbing...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Translate & Generate Dubbing Guide", fontWeight = FontWeight.Bold)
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

        translatedResult?.let { res ->
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.6f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Translated Output ($targetLanguage):",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(AiResponseFormatter.formatProfessionalPlainText(res)))
                                },
                                modifier = Modifier.testTag("copy_translation_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = NeonCyan)
                            }
                        }
                        Surface(
                            color = CyberVoid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val formattedTranslation = remember(res) {
                                AiResponseFormatter.formatProfessionalAnnotatedReply(
                                    raw = res,
                                    headingColor = EmeraldAccent,
                                    bulletColor = NeonCyan,
                                    boldColor = Color.White
                                )
                            }
                            Text(
                                text = formattedTranslation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        phoneticDubbing?.let { phon ->
                            Text(
                                text = "Phonetic Orator Guide (Romanized):",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                            Surface(
                                color = CyberVoid,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val cleanPhonetic = remember(phon) {
                                    AiResponseFormatter.formatProfessionalPlainText(phon)
                                }
                                Text(
                                    text = cleanPhonetic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF38BDF8),
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
