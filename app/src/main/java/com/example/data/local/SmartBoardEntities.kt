package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "boards")
data class BoardEntity(
    @PrimaryKey val id: String,
    val title: String,
    val pagesJson: String,
    val pageCount: Int,
    val primaryBgArgb: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ocr_scans")
data class OcrScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceLabel: String,
    val extractedText: String,
    val isSamplePreview: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
