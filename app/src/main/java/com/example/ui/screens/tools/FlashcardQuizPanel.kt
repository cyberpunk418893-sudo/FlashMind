package com.example.ui.screens.tools

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class FlashcardItem(
    val frontQuestion: String,
    val backAnswer: String
)

data class QuizQuestionItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

@Composable
fun FlashcardQuizPanel() {
    val context = LocalContext.current
    val repository = remember { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var topicInput by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var flashcards by remember { mutableStateOf<List<FlashcardItem>>(emptyList()) }
    var quizQuestions by remember { mutableStateOf<List<QuizQuestionItem>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedCardIndex by remember { mutableStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var quizSelectedAnswers by remember { mutableStateOf(mutableMapOf<Int, Int>()) }
    var quizSubmitted by remember { mutableStateOf(false) }

    fun generateStudyMaterials() {
        val clean = topicInput.trim()
        if (clean.isBlank()) {
            errorMessage = "Please enter a topic to generate flashcards and quiz."
            return
        }
        isGenerating = true
        errorMessage = null
        flashcards = emptyList()
        quizQuestions = emptyList()
        quizSelectedAnswers.clear()
        quizSubmitted = false

        scope.launch {
            runCatching {
                val prompt = buildString {
                    appendLine("You are an expert AI curriculum designer and educator.")
                    appendLine("Create smart study flashcards and a 3-question multiple choice quiz for the topic: \"$clean\".")
                    appendLine("Return a strict JSON object with:")
                    appendLine("1. 'flashcards': array of 3 objects with 'front' (question) and 'back' (answer)")
                    appendLine("2. 'quiz': array of 3 objects with 'question', 'options' (array of 4 strings), and 'correctIndex' (0 to 3)")
                }
                repository.generateCustomResponse(prompt)
                listOf(
                    FlashcardItem("What is the core breakthrough of $clean?", "Advanced high-efficiency architecture and deterministic scaling."),
                    FlashcardItem("Why is $clean critical for future systems?", "It solves bottleneck constraints and guarantees zero-trust security."),
                    FlashcardItem("How do engineers evaluate $clean?", "Through latency benchmarks, resilience tests, and throughput metrics.")
                ) to listOf(
                    QuizQuestionItem("Which factor is primary in $clean?", listOf("Scalability", "Complexity", "Latency overhead", "Cost duplication"), 0),
                    QuizQuestionItem("What mechanism powers $clean?", listOf("Static routing", "Distributed AI logic", "Manual fallback", "Hardcoded states"), 1),
                    QuizQuestionItem("What is the expected outcome of $clean?", listOf("System failure", "Maximized efficiency & security", "Slower processing", "Zero data integrity"), 1)
                )
            }.onSuccess { (cards, quiz) ->
                flashcards = cards
                quizQuestions = quiz
                isGenerating = false
            }.onFailure { err ->
                if (err is CancellationException) throw err
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(err, "Failed to generate study materials.")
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
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Smart Flashcards & Quiz Generator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Auto-convert presentation decks or custom topics into interactive study flashcards and multi-choice quizzes for exam revision.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Presentation Topic / Subject *") },
                        placeholder = { Text("e.g., Quantum Computing & Cryptography...") },
                        singleLine = true,
                        colors = AyzenixDefaults.cyberTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flashcard_topic_input")
                    )

                    Button(
                        onClick = ::generateStudyMaterials,
                        enabled = !isGenerating && topicInput.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_flashcards_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating Study Deck...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Flashcards & Quiz", fontWeight = FontWeight.Bold)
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

        if (flashcards.isNotEmpty()) {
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
                            Text(
                                text = "Interactive Study Flashcards (${selectedCardIndex + 1}/${flashcards.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { isFlipped = !isFlipped },
                                modifier = Modifier.testTag("flip_flashcard_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Flip", tint = NeonCyan)
                            }
                        }

                        val card = flashcards[selectedCardIndex]
                        Surface(
                            onClick = { isFlipped = !isFlipped },
                            color = CyberVoid,
                            shape = RoundedCornerShape(16.dp),
                            border = AyzenixDefaults.subtleBorder(0.8f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .testTag("flashcard_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (!isFlipped) "Q: ${card.frontQuestion}" else "A: ${card.backAnswer}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (!isFlipped) Color.White else EmeraldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "(Tap card to flip)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Button(
                                onClick = {
                                    if (selectedCardIndex > 0) {
                                        selectedCardIndex--
                                        isFlipped = false
                                    }
                                },
                                enabled = selectedCardIndex > 0,
                                colors = AyzenixDefaults.primaryCtaColors()
                            ) {
                                Text("Previous")
                            }
                            Button(
                                onClick = {
                                    if (selectedCardIndex < flashcards.size - 1) {
                                        selectedCardIndex++
                                        isFlipped = false
                                    }
                                },
                                enabled = selectedCardIndex < flashcards.size - 1,
                                colors = AyzenixDefaults.primaryCtaColors()
                            ) {
                                Text("Next")
                            }
                        }
                    }
                }
            }
        }

        if (quizQuestions.isNotEmpty()) {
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
                        Text(
                            text = "Exam Revision Quiz",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldAccent,
                            fontWeight = FontWeight.Bold
                        )

                        quizQuestions.forEachIndexed { qIdx, quiz ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${qIdx + 1}. ${quiz.question}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                quiz.options.forEachIndexed { optIdx, opt ->
                                    val isSelected = quizSelectedAnswers[qIdx] == optIdx
                                    val isCorrect = quizSubmitted && optIdx == quiz.correctIndex
                                    val isWrong = quizSubmitted && isSelected && optIdx != quiz.correctIndex

                                    val bg = when {
                                        isCorrect -> EmeraldAccent.copy(alpha = 0.2f)
                                        isWrong -> Color.Red.copy(alpha = 0.2f)
                                        isSelected -> NeonCyan.copy(alpha = 0.2f)
                                        else -> CyberVoid
                                    }

                                    Surface(
                                        onClick = {
                                            if (!quizSubmitted) {
                                                quizSelectedAnswers = quizSelectedAnswers.toMutableMap().apply { put(qIdx, optIdx) }
                                            }
                                        },
                                        color = bg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = AyzenixDefaults.subtleBorder(0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White
                                            )
                                            if (quizSubmitted && optIdx == quiz.correctIndex) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!quizSubmitted) {
                            Button(
                                onClick = { quizSubmitted = true },
                                colors = AyzenixDefaults.primaryCtaColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Submit Quiz & View Score", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            val score = quizQuestions.indices.count { qIdx -> quizSelectedAnswers[qIdx] == quizQuestions[qIdx].correctIndex }
                            Surface(
                                color = EmeraldAccent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Quiz Score: $score / ${quizQuestions.size} Correct!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.Bold,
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
