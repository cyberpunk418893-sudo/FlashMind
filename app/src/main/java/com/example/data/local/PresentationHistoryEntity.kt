package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "presentation_history",
    indices = [
        Index(value = ["deckId"], unique = true),
        Index(value = ["userId", "createdAtMillis"])
    ]
)
data class PresentationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val deckId: String,
    val userId: String,
    val title: String,
    val studentName: String,
    val rollNumber: String,
    val themeName: String,
    val slideCount: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val course: String = "",
    val institution: String = "",
    val themeId: String = "AYZENIX_CYBER",
    val photoStyle: String = "DSLR_PHOTOJOURNALISM",
    val status: String = "GENERATED",
    val joinCode: String = "",
    val slidesJson: String = "",
    val updatedAtMillis: Long = createdAtMillis,
    val layoutTemplateId: String = "AUTO_BALANCED",
    val thumbnailFileName: String = "",
    val lastExportFormat: String = "",
    val lastExportedAtMillis: Long = 0L
)
