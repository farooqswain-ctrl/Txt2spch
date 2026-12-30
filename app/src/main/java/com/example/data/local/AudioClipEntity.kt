package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_clips")
data class AudioClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceText: String,
    val spokenText: String,
    val phoneticGuide: String = "",
    val sourceLanguage: String,
    val targetLanguage: String,
    val targetLanguageCode: String,
    val voiceEngine: String,
    val voiceName: String,
    val tone: String,
    val filePath: String,
    val fileName: String,
    val durationMs: Int,
    val fileSizeBytes: Long,
    val bitrateKbps: Int,
    val savedToDevicePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
