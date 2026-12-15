package com.example.ui.screens.tools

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MovieCreation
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.example.util.AiResponseFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class CreatorToolMode(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val primaryLabel: String,
    val primaryPlaceholder: String,
    val secondaryLabel: String,
    val secondaryPlaceholder: String,
    val ctaText: String
) {
    RESUME_CV(
        label = "Resume & CV",
        icon = Icons.Rounded.Badge,
        accent = NeonCyan,
        primaryLabel = "Target Role & Skills *",
        primaryPlaceholder = "e.g., Android Kotlin Developer | Jetpack Compose, Firebase, Git",
        secondaryLabel = "Projects / Experience (optional)",
        secondaryPlaceholder = "e.g., Built AYZENIX AI PPT app, 2 internships, BCA 2026",
        ctaText = "Generate ATS Resume & Cover Letter"
    ),
    CODE_DEBUGGER(
        label = "Code Debugger",
        icon = Icons.Rounded.BugReport,
        accent = EmeraldAccent,
        primaryLabel = "Paste Code or Error Log *",
        primaryPlaceholder = "Paste Kotlin, Python, Java, JS, HTML or stacktrace here...",
        secondaryLabel = "What should happen? (optional)",
        secondaryPlaceholder = "e.g., App crashes on null URI or API call returns blank",
        ctaText = "Find Bug & Fix Code"
    ),
    REEL_SCRIPT(
        label = "Reels / YT Script",
        icon = Icons.Rounded.MovieCreation,
        accent = StarAmber,
        primaryLabel = "Video Topic or Product *",
        primaryPlaceholder = "e.g., 5 AI hacks every student should use in 2026",
        secondaryLabel = "Audience / Language (optional)",
        secondaryPlaceholder = "e.g., Hinglish, 45s energetic Instagram Reel",
        ctaText = "Write Viral Hook & Script"
    ),
    PRO_WRITER(
        label = "Formal Email",
        icon = Icons.Rounded.MailOutline,
        accent = PlasmaViolet,
        primaryLabel = "Email / Application Subject *",
        primaryPlaceholder = "e.g., Internship application / 3-day medical leave / Client proposal",
        secondaryLabel = "Recipient & Tone (optional)",
        secondaryPlaceholder = "e.g., To College HOD or Tech Recruiter, polite & concise",
        ctaText = "Draft Professional Email"
    )
}

@Composable
fun AiCreatorToolkitPanel(
    onSendToPpt: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val mood = LocalAyzenixGlassMood.current

    var activeMode by rememberSaveable { mutableStateOf(CreatorToolMode.RESUME_CV) }
    var primaryInput by rememberSaveable { mutableStateOf("") }
    var secondaryInput by rememberSaveable { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copiedResult by remember { mutableStateOf(false) }

    fun runCreatorTool() {
        val main = primaryInput.trim()
        if (main.isBlank()) {
            errorMessage = "Please fill in the required field above first."
            return
        }
        isGenerating = true
        errorMessage = null
        resultText = null
        copiedResult = false

        val extra = secondaryInput.trim()
        val prompt = when (activeMode) {
            CreatorToolMode.RESUME_CV -> buildString {
                appendLine("You are AYZENIX Career & ATS Resume Architect.")
                appendLine("Create a clean, high-impact ATS Resume Profile + Key Skills + Achievement Bullets + Short Cover Letter for:")
                appendLine("Role & Skills: $main")
                if (extra.isNotBlank()) appendLine("Projects & Background: $extra")
                appendLine("Do NOT use markdown asterisks (**), hashtags (###), or backticks. Format with clean uppercase section headers and numbered/bullet points.")
            }
            CreatorToolMode.CODE_DEBUGGER -> buildString {
                appendLine("You are AYZENIX Senior Software Engineer & Code Debugger.")
                appendLine("Analyze this code or error carefully:")
                appendLine(main)
                if (extra.isNotBlank()) appendLine("Expected behavior: $extra")
                appendLine("Provide: 1) Root Cause, 2) Exact Fixed Code, 3) Key Explanation & Edge-Case Tips. Keep prose free of ** markdown stars.")
            }
            CreatorToolMode.REEL_SCRIPT -> buildString {
                appendLine("You are AYZENIX Viral Video & YouTube Script Director.")
                appendLine("Write a high-retention video script for topic: $main")
                if (extra.isNotBlank()) appendLine("Style / Audience: $extra")
                appendLine("Include: 1) Scroll-Stopping 3-Second Hook, 2) Scene-by-Scene Script with visual cues, 3) Strong Call-To-Action, 4) 8 SEO Tags/Hashtags. Do not use ** markdown stars.")
            }
            CreatorToolMode.PRO_WRITER -> buildString {
                appendLine("You are AYZENIX Executive Communication Writer.")
                appendLine("Draft a polished, ready-to-send email or formal application for: $main")
                if (extra.isNotBlank()) appendLine("Context / Recipient / Tone: $extra")
                appendLine("Provide a crisp Subject Line + clear body + sign-off placeholder without raw ** markdown syntax.")
            }
        }

        scope.launch {
            runCatching {
                repository.generateCustomResponse(prompt)
            }.onSuccess { raw ->
                resultText = raw
                isGenerating = false
            }.onFailure { err ->
                if (err is CancellationException) throw err
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(err, "Could not generate output. Please try again.")
                isGenerating = false
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(activeMode.accent.copy(alpha = 0.18f))
                                .border(1.dp, activeMode.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = activeMode.icon,
                                contentDescription = activeMode.label,
                                tint = activeMode.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Creator & Career Toolkit",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Resume, Code Debugger, Reels Script & Formal Emails",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorToolMode.entries.forEach { mode ->
                            val selected = activeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    activeMode = mode
                                    errorMessage = null
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = mode.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = mode.accent,
                                    selectedLabelColor = CyberVoid,
                                    selectedLeadingIconColor = CyberVoid,
                                    iconColor = mode.accent
                                ),
                                modifier = Modifier.testTag("creator_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = { primaryInput = it },
                        label = { Text(activeMode.primaryLabel) },
                        placeholder = { Text(activeMode.primaryPlaceholder) },
                        minLines = 3,
                        maxLines = 6,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_primary_input")
                    )

                    OutlinedTextField(
                        value = secondaryInput,
                        onValueChange = { secondaryInput = it },
                        label = { Text(activeMode.secondaryLabel) },
                        placeholder = { Text(activeMode.secondaryPlaceholder) },
                        minLines = 2,
                        maxLines = 3,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_secondary_input")
                    )

                    Button(
                        onClick = { runCreatorTool() },
                        enabled = !isGenerating && primaryInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("creator_generate_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = CyberVoid,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crafting Output...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(activeMode.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(activeMode.ctaText, fontWeight = FontWeight.Bold)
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

        resultText?.let { raw ->
            item {
                val formatted = remember(raw, mood.accentPrimary) {
                    AiResponseFormatter.formatProfessionalAnnotatedReply(
                        raw = raw,
                        headingColor = activeMode.accent,
                        bulletColor = mood.accentPrimary,
                        boldColor = Color.White,
                        codeTextColor = Color(0xFFA5F3FC),
                        codeBgColor = activeMode.accent.copy(alpha = 0.14f)
                    )
                }
                Surface(
                    color = Color(0xFF0A1429).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, activeMode.accent.copy(alpha = 0.45f)),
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
                                text = "${activeMode.label} Output",
                                style = MaterialTheme.typography.titleMedium,
                                color = activeMode.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        val snippet = AiResponseFormatter.formatProfessionalPlainText(raw)
                                            .lineSequence().firstOrNull { it.isNotBlank() }?.take(80).orEmpty()
                                        if (snippet.isNotBlank()) onSendToPpt(snippet)
                                    }
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Make PPT", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = {
                                        val plain = AiResponseFormatter.formatProfessionalPlainText(raw)
                                        clipboard.setText(AnnotatedString(plain))
                                        copiedResult = true
                                    },
                                    modifier = Modifier.testTag("creator_copy_output_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy output",
                                        tint = if (copiedResult) EmeraldAccent else NeonCyan
                                    )
                                }
                            }
                        }

                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
