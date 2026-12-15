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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.SlideCraftRepository
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.launch

data class PollItem(
    val question: String,
    val options: List<String>,
    val votes: MutableMap<Int, Int> = mutableMapOf()
)

@Composable
fun LivePollsQnAPanel() {
    val context = LocalContext.current
    val repository = remember { SlideCraftRepository(context) }
    val scope = rememberCoroutineScope()

    var activePollQuestion by remember { mutableStateOf("Is AI revolutionizing academic research and productivity?") }
    var pollOptions by remember { mutableStateOf(listOf("Strongly Agree", "Somewhat Agree", "Neutral / Undecided", "Skeptical")) }
    var userVoteIndex by remember { mutableStateOf<Int?>(null) }
    val voteCounts = remember { mutableStateOf(mutableMapOf(0 to 42, 1 to 18, 2 to 5, 3 to 2)) }

    var qaQuestions by remember { mutableStateOf(listOf(
        "How does AYZENIX handle offline presentation caching?",
        "Can we export directly to PDF with vector quality?",
        "Is real-time collaboration supported across different universities?"
    )) }
    var newQaInput by remember { mutableStateOf("") }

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
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Live Classroom Polls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = activePollQuestion,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    val totalVotes = voteCounts.value.values.sum().coerceAtLeast(1)
                    pollOptions.forEachIndexed { idx, option ->
                        val count = voteCounts.value[idx] ?: 0
                        val fraction = count.toFloat() / totalVotes.toFloat()
                        val isSelected = userVoteIndex == idx

                        Surface(
                            onClick = {
                                userVoteIndex = idx
                                val map = voteCounts.value.toMutableMap()
                                map[idx] = (map[idx] ?: 0) + 1
                                voteCounts.value = map
                            },
                            color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberVoid,
                            shape = RoundedCornerShape(12.dp),
                            border = AyzenixDefaults.subtleBorder(if (isSelected) 1f else 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("poll_option_$idx")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) NeonCyan else Color.White,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "$count votes (${(fraction * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = NeonCyan,
                                    trackColor = Color.DarkGray,
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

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
                        Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = EmeraldAccent)
                        Text(
                            text = "Audience Live Q&A Room",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Submit questions for the presenter in real-time during the classroom session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newQaInput,
                            onValueChange = { newQaInput = it },
                            label = { Text("Ask a question...") },
                            singleLine = true,
                            colors = AyzenixDefaults.cyberTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qa_input")
                        )
                        Button(
                            onClick = {
                                val clean = newQaInput.trim()
                                if (clean.isNotBlank()) {
                                    qaQuestions = listOf(clean) + qaQuestions
                                    newQaInput = ""
                                }
                            },
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("submit_qa_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ask")
                        }
                    }

                    qaQuestions.forEachIndexed { index, q ->
                        Surface(
                            color = CyberVoid,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• $q",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Live",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
