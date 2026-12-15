package com.example

import com.example.data.local.PresentationHistoryDao
import com.example.data.local.PresentationHistoryEntity
import com.example.data.local.PresentationHistoryRepository
import com.example.model.PresentationDeck
import com.example.model.SlideThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresentationHistoryRepositoryTest {

    private class FakePresentationHistoryDao : PresentationHistoryDao {
        private val entries = MutableStateFlow<List<PresentationHistoryEntity>>(emptyList())
        private var nextId = 1L

        override fun observeHistoryByUser(userId: String): Flow<List<PresentationHistoryEntity>> =
            entries.map { list ->
                list.filter { it.userId == userId }.sortedByDescending { it.createdAtMillis }
            }

        override suspend fun upsertHistory(entry: PresentationHistoryEntity) {
            val current = entries.value.filterNot { it.deckId == entry.deckId }
            val assigned = if (entry.id == 0L) entry.copy(id = nextId++) else entry
            entries.value = current + assigned
        }

        override suspend fun insertMissing(entries: List<PresentationHistoryEntity>) {
            val existingDeckIds = this.entries.value.map { it.deckId }.toSet()
            val toInsert = entries
                .filterNot { it.deckId in existingDeckIds }
                .map { if (it.id == 0L) it.copy(id = nextId++) else it }
            if (toInsert.isNotEmpty()) {
                this.entries.value = this.entries.value + toInsert
            }
        }

        override suspend fun getByDeckId(deckId: String): PresentationHistoryEntity? {
            return entries.value.firstOrNull { it.deckId == deckId }
        }

        override suspend fun markExported(deckId: String, format: String, exportedAtMillis: Long) {
            entries.value = entries.value.map {
                if (it.deckId == deckId) {
                    it.copy(lastExportFormat = format, lastExportedAtMillis = exportedAtMillis)
                } else {
                    it
                }
            }
        }

        override suspend fun deleteById(id: Long) {
            entries.value = entries.value.filterNot { it.id == id }
        }

        override suspend fun clearByUser(userId: String) {
            entries.value = entries.value.filterNot { it.userId == userId }
        }
    }

    @Test
    fun recordSyncAndDeleteHistory_behavesCorrectlyPerUser() = runTest {
        val repository = PresentationHistoryRepository(FakePresentationHistoryDao())

        val deck1 = PresentationDeck(
            id = "deck_1",
            userId = "user_a",
            topic = "Quantum Cryptography",
            studentName = "Ayush",
            rollNumber = "CS-101",
            themeId = SlideThemeId.AYZENIX_CYBER.name,
            layoutTemplateId = "DATA_METRICS_FOCUS",
            slideCount = 6L
        )
        val deck2 = PresentationDeck(
            id = "deck_2",
            userId = "user_a",
            topic = "Zero Trust Security",
            studentName = "Ayush",
            rollNumber = "CS-101",
            themeId = SlideThemeId.OBSIDIAN_GOLD.name,
            slideCount = 8L
        )
        val otherUserDeck = PresentationDeck(
            id = "deck_3",
            userId = "user_b",
            topic = "Solar Microgrids",
            studentName = "Riya",
            rollNumber = "EE-202",
            themeId = SlideThemeId.EMERALD_EDITORIAL.name,
            slideCount = 5L
        )

        repository.recordDeck(deck1)
        repository.recordDeck(deck2)
        repository.recordDeck(otherUserDeck)
        repository.markExported("deck_1", "PDF")

        val userAHistory = repository.observeHistory("user_a").first()
        assertEquals(2, userAHistory.size)
        assertEquals(
            setOf("Quantum Cryptography", "Zero Trust Security"),
            userAHistory.map { it.title }.toSet()
        )
        val recordedDeck1 = userAHistory.first { it.deckId == "deck_1" }
        assertEquals("DATA_METRICS_FOCUS", recordedDeck1.layoutTemplateId)
        assertEquals("PDF", recordedDeck1.lastExportFormat)
        assertTrue(recordedDeck1.lastExportedAtMillis > 0L)

        val offlineDeck = repository.getOfflineDeck("deck_1")
        assertEquals("DATA_METRICS_FOCUS", offlineDeck?.layoutTemplateId)

        // Syncing existing decks does not duplicate records
        repository.syncExistingDecks(listOf(deck1, deck2))
        assertEquals(2, repository.observeHistory("user_a").first().size)

        // Delete a single entry
        repository.deleteEntry(userAHistory.first().id, userAHistory.first().thumbnailFileName)
        assertEquals(1, repository.observeHistory("user_a").first().size)

        // Clear user_a history without affecting user_b
        repository.clearHistory("user_a")
        assertTrue(repository.observeHistory("user_a").first().isEmpty())
        assertEquals(1, repository.observeHistory("user_b").first().size)
    }
}
