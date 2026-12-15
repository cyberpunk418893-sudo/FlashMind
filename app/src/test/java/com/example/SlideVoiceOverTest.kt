package com.example

import com.example.data.SlideVoiceOverManager
import com.example.model.SlideItem
import com.example.model.VoiceOverSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideVoiceOverTest {

    @Test
    fun formatDurationMs_formatsMinutesAndSecondsProperly() {
        assertEquals("00:00", SlideVoiceOverManager.formatDurationMs(0L))
        assertEquals("00:09", SlideVoiceOverManager.formatDurationMs(9_200L))
        assertEquals("01:05", SlideVoiceOverManager.formatDurationMs(65_000L))
        assertEquals("02:30", SlideVoiceOverManager.formatDurationMs(150_900L))
    }

    @Test
    fun slideItemVoiceHelpersAndMapSerialization_workAndRespectBounds() {
        val slide = SlideItem(
            slideNumber = 2L,
            title = "AI Edge Compute",
            voiceOverFileName = "raw_slide_2_1001.m4a",
            aiSyncedAudioFileName = "ai_sync_slide_2_1002.wav",
            voiceOverDurationMs = 14_500L,
            aiSyncedDurationMs = 15_200L,
            syncedTranscript = "A".repeat(900),
            syncedCuesJson = "B".repeat(2000)
        )

        assertTrue(slide.hasUserVoiceOver())
        assertTrue(slide.hasAiSyncedAudio())
        assertTrue(slide.hasAnyVoiceAudio())

        val map = slide.toMap()
        assertEquals("raw_slide_2_1001.m4a", map["voiceOverFileName"])
        assertEquals("ai_sync_slide_2_1002.wav", map["aiSyncedAudioFileName"])
        assertEquals(14_500L, map["voiceOverDurationMs"])
        assertEquals(15_200L, map["aiSyncedDurationMs"])
        assertEquals(700, (map["syncedTranscript"] as String).length)
        assertEquals(1600, (map["syncedCuesJson"] as String).length)

        val emptySlide = SlideItem(slideNumber = 1L, title = "Cover")
        assertFalse(emptySlide.hasUserVoiceOver())
        assertFalse(emptySlide.hasAiSyncedAudio())
        assertFalse(emptySlide.hasAnyVoiceAudio())
        assertEquals("My Voice", VoiceOverSource.USER_RECORDING.label)
        assertEquals("AI Synced", VoiceOverSource.AI_SYNCED.label)
    }
}
