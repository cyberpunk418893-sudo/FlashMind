package com.example.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import com.example.model.AYZENIX_SUPPORT_FAQS
import com.example.model.AdminSettings
import com.example.model.SupportAiAssistantState
import com.example.model.SupportCategory
import com.example.model.SupportPriority
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.AyzenixSubtleSurfaceGradient
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.StarAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.TextSecondaryDark
import com.example.util.AiResponseFormatter
import com.example.ui.theme.ayzenixNeonBorder
import java.text.SimpleDateFormat
import java.util.Locale

private const val SUPPORT_WHATSAPP_E164 = "917631452816"
private const val SUPPORT_EMAIL = "cyberpunk418893@gmail.com"

@Composable
fun FeedbackSupportPanel(
    currentUserId: String,
    canManageSupport: Boolean,
    adminSettings: AdminSettings,
    supportAiState: SupportAiAssistantState,
    myTickets: List<SupportTicket>,
    allTickets: List<SupportTicket>,
    isSubmitting: Boolean,
    onAskAiSupport: (String) -> Unit,
    onClearAiSupport: () -> Unit,
    onSubmitTicket: (
        category: SupportCategory,
        priority: SupportPriority,
        rating: Int,
        subject: String,
        message: String,
        includeDeviceContext: Boolean
    ) -> Unit,
    onReplyToTicket: (ticketId: String, status: SupportTicketStatus, replyText: String) -> Unit,
    onDeleteTicket: (ticketId: String) -> Unit,
    onOpenAiHelp: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var aiSupportQuestion by rememberSaveable { mutableStateOf("") }

    var selectedCategoryName by rememberSaveable { mutableStateOf(SupportCategory.GENERAL_FEEDBACK.name) }
    val selectedCategory = SupportCategory.fromRaw(selectedCategoryName)

    var selectedPriorityName by rememberSaveable { mutableStateOf(SupportPriority.NORMAL.name) }
    val selectedPriority = SupportPriority.fromRaw(selectedPriorityName)

    var rating by rememberSaveable { mutableIntStateOf(5) }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var includeDeviceInfo by rememberSaveable { mutableStateOf(true) }

    var expandedFaqId by rememberSaveable { mutableStateOf<String?>(AYZENIX_SUPPORT_FAQS.firstOrNull()?.id) }
    var adminStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val statsSource = if (canManageSupport && allTickets.isNotEmpty()) allTickets else myTickets
    val openCount = remember(statsSource) {
        statsSource.count { it.resolvedStatus() != SupportTicketStatus.RESOLVED }
    }
    val resolvedCount = remember(statsSource) {
        statsSource.count { it.resolvedStatus() == SupportTicketStatus.RESOLVED }
    }
    val avgRatingText = remember(statsSource) {
        if (statsSource.isEmpty()) "5.0"
        else String.format(Locale.US, "%.1f", statsSource.map { it.safeRatingInt() }.average())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AyzenixSubtleSurfaceGradient)
                .ayzenixNeonBorder(width = 1.4.dp, shape = RoundedCornerShape(20.dp), alpha = 0.8f)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = "AYZENIX Support Desk",
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Feedback & Support Desk",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rate AYZENIX, report bugs, request features, or get live team help",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }

                // Live Stats Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportMetricPill(
                        label = "Open",
                        value = "$openCount",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    SupportMetricPill(
                        label = "Resolved",
                        value = "$resolvedCount",
                        accent = EmeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    SupportMetricPill(
                        label = "Avg Rating",
                        value = "$avgRatingText ★",
                        accent = StarAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Official App Support Channels (WhatsApp, Instagram, Facebook live from Owner Settings)
                val resolvedWhatsAppUrl = remember(adminSettings.supportWhatsAppUrl) {
                    adminSettings.resolvedWhatsAppLaunchUrl(
                        prefillText = "Hi AYZENIX Support Team, mujhe app ke baare me madad chahiye.",
                        fallbackPhoneDigits = SUPPORT_WHATSAPP_E164
                    )
                }
                val resolvedInstagramUrl = remember(adminSettings.supportInstagramUrl) {
                    adminSettings.resolvedInstagramLaunchUrl()
                }
                val resolvedFacebookUrl = remember(adminSettings.supportFacebookUrl) {
                    adminSettings.resolvedFacebookLaunchUrl()
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Official Support Channels (${adminSettings.institutionName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val waUri = Uri.parse(resolvedWhatsAppUrl)
                                val opened = runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                                }.isSuccess
                                if (!opened) {
                                    onShowMessage("WhatsApp not found. Support link: $resolvedWhatsAppUrl")
                                }
                            },
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("support_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp", color = EmeraldAccent)
                        }

                        if (resolvedInstagramUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val opened = runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resolvedInstagramUrl)))
                                    }.isSuccess
                                    if (!opened) {
                                        onShowMessage("Unable to open Instagram: $resolvedInstagramUrl")
                                    }
                                },
                                border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("support_instagram_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Official Instagram",
                                    tint = NeonCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Instagram", color = NeonCrimson)
                            }
                        }

                        if (resolvedFacebookUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val opened = runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resolvedFacebookUrl)))
                                    }.isSuccess
                                    if (!opened) {
                                        onShowMessage("Unable to open Facebook: $resolvedFacebookUrl")
                                    }
                                },
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("support_facebook_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = "Official Facebook",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Facebook", color = NeonCyan)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$SUPPORT_EMAIL")
                                    putExtra(Intent.EXTRA_SUBJECT, "AYZENIX Support Inquiry")
                                }
                                val opened = runCatching { context.startActivity(mailIntent) }.isSuccess
                                if (!opened) {
                                    onShowMessage("No email app installed. Contact: $SUPPORT_EMAIL")
                                }
                            },
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("support_email_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email", color = NeonCyan)
                        }

                        OutlinedButton(
                            onClick = onOpenAiHelp,
                            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("support_ai_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = PlasmaViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Full AI Chat", color = Color.White)
                        }
                    }
                }
            }
        }

        // Embedded AI Customer Support Assistant Card
        Card(
            colors = AyzenixDefaults.cardColors(CyberCard),
            border = BorderStroke(1.2.dp, PlasmaViolet.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_ai_assistant_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = PlasmaViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "AI Customer Support Assistant",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "24x7 instant help on themes, offline Room re-exports, voice-overs & support",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                        }
                    }
                    if (supportAiState !is SupportAiAssistantState.Idle) {
                        IconButton(
                            onClick = {
                                aiSupportQuestion = ""
                                onClearAiSupport()
                            },
                            modifier = Modifier.testTag("support_ai_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset AI Support",
                                tint = TextSecondaryDark
                            )
                        }
                    }
                }

                // Quick-Ask Help Prompts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "How to pick layout template?",
                        "Re-export offline PPTX or PDF?",
                        "Voice-over sync kaise kare?",
                        "Official Instagram & WhatsApp?"
                    ).forEach { quickPrompt ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                aiSupportQuestion = quickPrompt
                                onAskAiSupport(quickPrompt)
                            },
                            label = { Text(quickPrompt, maxLines = 1) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = aiSupportQuestion,
                        onValueChange = { if (it.length <= 500) aiSupportQuestion = it },
                        placeholder = { Text("Ask AI Support in English or Hinglish...") },
                        singleLine = true,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("support_ai_question_input")
                    )
                    Button(
                        onClick = { onAskAiSupport(aiSupportQuestion) },
                        enabled = aiSupportQuestion.isNotBlank() && supportAiState !is SupportAiAssistantState.Thinking,
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("support_ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Ask AI Support",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when (val aiState = supportAiState) {
                    SupportAiAssistantState.Idle -> Unit
                    SupportAiAssistantState.Thinking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = PlasmaViolet,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "AYZENIX Support AI is preparing your answer...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                    is SupportAiAssistantState.Answer -> {
                        Surface(
                            color = CyberVoid.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_ai_answer_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Q: ${aiState.question}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val formattedSupportReply = remember(aiState.answerText) {
                                    AiResponseFormatter.formatProfessionalAnnotatedReply(
                                        raw = aiState.answerText,
                                        headingColor = NeonCyan,
                                        bulletColor = NeonCyan,
                                        boldColor = Color.White
                                    )
                                }
                                Text(
                                    text = formattedSupportReply,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    is SupportAiAssistantState.Error -> {
                        AyzenixQuotaErrorBanner(message = aiState.message)
                    }
                }
            }
        }

        // Submit Feedback / New Ticket Form
        Card(
            colors = AyzenixDefaults.cardColors(CyberCard),
            border = AyzenixDefaults.subtleBorder(0.6f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_form_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Share Feedback or Open Ticket",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                // Interactive Star Rating Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "How is your experience with AYZENIX? ($rating/5)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryDark
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (1..5).forEach { star ->
                            val active = star <= rating
                            IconButton(
                                onClick = { rating = star },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("support_rating_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Rate $star out of 5 stars",
                                    tint = if (active) StarAmber else TextSecondaryDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                // Category Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Topic Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryDark
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupportCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategoryName = category.name },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = Color(0xFF05070D)
                                ),
                                modifier = Modifier.testTag("support_category_${category.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = selectedCategory.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }

                // Priority Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Urgency:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryDark
                    )
                    SupportPriority.entries.forEach { priority ->
                        val selected = selectedPriority == priority
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPriorityName = priority.name },
                            label = { Text(priority.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (priority == SupportPriority.HIGH) NeonCrimson else EmeraldAccent,
                                selectedLabelColor = Color(0xFF05070D)
                            ),
                            modifier = Modifier.testTag("support_priority_${priority.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 120) subject = it },
                    label = { Text("Subject / Short Title") },
                    placeholder = { Text("e.g. Slide voice-over suggestion or PPTX issue") },
                    singleLine = true,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_subject_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 1500) message = it },
                    label = { Text("Feedback or Issue Details") },
                    placeholder = { Text("Tell us what worked well, what broke, or how we can help...") },
                    minLines = 3,
                    maxLines = 5,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_message_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Attach Android device info",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Helps debug device-specific export or layout glitches",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                    Switch(
                        checked = includeDeviceInfo,
                        onCheckedChange = { includeDeviceInfo = it }
                    )
                }

                Button(
                    onClick = {
                        onSubmitTicket(
                            selectedCategory,
                            selectedPriority,
                            rating,
                            subject,
                            message,
                            includeDeviceInfo
                        )
                        if (subject.isNotBlank() && message.isNotBlank()) {
                            subject = ""
                            message = ""
                        }
                    },
                    enabled = !isSubmitting && subject.isNotBlank() && message.isNotBlank(),
                    colors = AyzenixDefaults.primaryCtaColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("support_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color(0xFF05070D),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submitting...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Submit Feedback & Ticket", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Owner / Staff Support Desk Queue
        if (canManageSupport) {
            SupportAdminQueueSection(
                tickets = allTickets,
                filterStatus = adminStatusFilter,
                onSelectFilter = { adminStatusFilter = it },
                onReplyClick = { replyingTicket = it },
                onDeleteClick = onDeleteTicket
            )
        }

        // Current User's Submitted Tickets
        Card(
            colors = AyzenixDefaults.cardColors(CyberObsidian),
            border = AyzenixDefaults.subtleBorder(0.55f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("my_support_tickets_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Tickets & Replies (${myTickets.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live Cloud Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldAccent
                    )
                }

                if (myTickets.isEmpty()) {
                    Text(
                        text = "No support tickets submitted yet. Share feedback or ask a question above!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                } else {
                    myTickets.forEach { ticket ->
                        SupportTicketItemCard(
                            ticket = ticket,
                            isStaffView = false,
                            canDelete = ticket.userId == currentUserId || canManageSupport,
                            onReplyClick = {},
                            onDeleteClick = { onDeleteTicket(ticket.id) }
                        )
                    }
                }
            }
        }

        // Self-Service FAQ Accordion
        Card(
            colors = AyzenixDefaults.cardColors(CyberCard),
            border = AyzenixDefaults.subtleBorder(0.55f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_faq_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Quick Help & FAQs",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                AYZENIX_SUPPORT_FAQS.forEach { faq ->
                    val expanded = expandedFaqId == faq.id
                    Surface(
                        color = CyberVoid.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (expanded) NeonCyan.copy(alpha = 0.55f) else CyberBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaqId = if (expanded) null else faq.id }
                            .testTag("support_faq_${faq.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = faq.question,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                                    tint = NeonCyan
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFBAE6FD)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    replyingTicket?.let { ticket ->
        SupportReplyDialog(
            ticket = ticket,
            isSubmitting = isSubmitting,
            onDismiss = { replyingTicket = null },
            onConfirmReply = { newStatus, replyText ->
                onReplyToTicket(ticket.id, newStatus, replyText)
                replyingTicket = null
            }
        )
    }
}

@Composable
fun SupportAdminQueueSection(
    tickets: List<SupportTicket>,
    filterStatus: String,
    onSelectFilter: (String) -> Unit,
    onReplyClick: (SupportTicket) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    val filtered = remember(tickets, filterStatus) {
        when (filterStatus) {
            "OPEN" -> tickets.filter { it.resolvedStatus() != SupportTicketStatus.RESOLVED }
            "RESOLVED" -> tickets.filter { it.resolvedStatus() == SupportTicketStatus.RESOLVED }
            else -> tickets
        }
    }

    Card(
        colors = AyzenixDefaults.cardColors(Color(0xFF0A1D29)),
        border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_support_queue_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Staff Support Inbox (${tickets.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "All", "OPEN" to "Open", "RESOLVED" to "Solved").forEach { (key, label) ->
                        FilterChip(
                            selected = filterStatus == key,
                            onClick = { onSelectFilter(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = Color(0xFF05070D)
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "No tickets match this filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            } else {
                filtered.forEach { ticket ->
                    SupportTicketItemCard(
                        ticket = ticket,
                        isStaffView = true,
                        canDelete = true,
                        onReplyClick = { onReplyClick(ticket) },
                        onDeleteClick = { onDeleteClick(ticket.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CyberVoid.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark
            )
        }
    }
}

@Composable
fun SupportTicketItemCard(
    ticket: SupportTicket,
    isStaffView: Boolean,
    canDelete: Boolean,
    onReplyClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val status = ticket.resolvedStatus()
    val statusColor = when (status) {
        SupportTicketStatus.OPEN -> NeonCrimson
        SupportTicketStatus.IN_REVIEW -> StarAmber
        SupportTicketStatus.RESOLVED -> EmeraldAccent
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val timeLabel = remember(ticket.updatedAt, ticket.createdAt) {
        (ticket.updatedAt ?: ticket.createdAt)?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
    }

    Surface(
        color = CyberVoid.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_ticket_card_${ticket.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = status.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = ticket.resolvedCategory().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "• ${"★".repeat(ticket.safeRatingInt())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StarAmber
                    )
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_support_ticket_${ticket.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ticket",
                            tint = TextSecondaryDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = ticket.subject,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE2E8F0)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isStaffView) {
                        "${ticket.userName}${if (ticket.userEmail.isNotBlank()) " (${ticket.userEmail})" else ""}"
                    } else {
                        "Priority: ${ticket.resolvedPriority().label}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }

            if (ticket.deviceSummary.isNotBlank() && isStaffView) {
                Text(
                    text = "Device: ${ticket.deviceSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }

            if (ticket.adminReply.isNotBlank()) {
                Surface(
                    color = EmeraldSoft.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Support Reply • ${ticket.repliedBy.ifBlank { "AYZENIX Team" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = ticket.adminReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }
            }

            if (isStaffView) {
                Button(
                    onClick = onReplyClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = Color(0xFF05070D)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reply_support_ticket_${ticket.id}")
                ) {
                    Icon(Icons.Rounded.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (ticket.adminReply.isBlank()) "Reply & Update Status" else "Update Reply",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SupportReplyDialog(
    ticket: SupportTicket,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmReply: (SupportTicketStatus, String) -> Unit
) {
    var replyText by remember(ticket.id) { mutableStateOf(ticket.adminReply) }
    var targetStatus by remember(ticket.id) {
        mutableStateOf(
            if (ticket.resolvedStatus() == SupportTicketStatus.OPEN) {
                SupportTicketStatus.RESOLVED
            } else {
                ticket.resolvedStatus()
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent)
                Text("Respond to Support Ticket", color = Color.White)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${ticket.userName}: \"${ticket.subject}\"",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SupportTicketStatus.IN_REVIEW, SupportTicketStatus.RESOLVED).forEach { st ->
                        FilterChip(
                            selected = targetStatus == st,
                            onClick = { targetStatus = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color(0xFF05070D)
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { if (it.length <= 1200) replyText = it },
                    label = { Text("Official Support Reply") },
                    minLines = 3,
                    maxLines = 5,
                    colors = AyzenixDefaults.cyberTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_admin_reply_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReply(targetStatus, replyText) },
                enabled = !isSubmitting && replyText.isNotBlank(),
                colors = AyzenixDefaults.primaryCtaColors(),
                modifier = Modifier.testTag("support_admin_reply_submit")
            ) {
                Text("Send Reply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondaryDark)
            }
        }
    )
}
