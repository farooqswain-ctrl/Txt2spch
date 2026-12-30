package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ExportFolder
import com.example.data.Mp3Bitrate
import com.example.data.ThemeMode
import com.example.data.UserDefaults
import com.example.data.VoiceEngine
import com.example.data.VoiceTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voxPreferences by preferencesDataStore(name = "voxlingua_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ENGINE = stringPreferencesKey("default_engine")
        val VOICE_ID = stringPreferencesKey("default_voice_id")
        val TONE = stringPreferencesKey("default_tone")
        val BITRATE = intPreferencesKey("default_bitrate")
        val EXPORT_FOLDER = stringPreferencesKey("default_export_folder")
        val INCLUDE_CAPTION = booleanPreferencesKey("include_caption_on_share")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val defaults: Flow<UserDefaults> = context.voxPreferences.data.map { prefs ->
        val engine = prefs[Keys.ENGINE]
            ?.let { runCatching { VoiceEngine.valueOf(it) }.getOrNull() }
            ?: VoiceEngine.GEMINI_AI
        val voiceId = prefs[Keys.VOICE_ID] ?: "Kore"
        val tone = prefs[Keys.TONE]
            ?.let { runCatching { VoiceTone.valueOf(it) }.getOrNull() }
            ?: VoiceTone.NATURAL
        val bitrate = prefs[Keys.BITRATE]
            ?.let { kbps -> Mp3Bitrate.entries.firstOrNull { it.kbps == kbps } }
            ?: Mp3Bitrate.STANDARD
        val folder = prefs[Keys.EXPORT_FOLDER]
            ?.let { runCatching { ExportFolder.valueOf(it) }.getOrNull() }
            ?: ExportFolder.MUSIC
        val includeCaption = prefs[Keys.INCLUDE_CAPTION] ?: true
        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        UserDefaults(
            defaultEngine = engine,
            defaultVoiceId = voiceId,
            defaultTone = tone,
            defaultBitrate = bitrate,
            defaultExportFolder = folder,
            includeCaptionOnShare = includeCaption,
            themeMode = themeMode,
        )
    }

    suspend fun updateEngine(engine: VoiceEngine) {
        context.voxPreferences.edit { it[Keys.ENGINE] = engine.name }
    }

    suspend fun updateVoiceId(voiceId: String) {
        context.voxPreferences.edit { it[Keys.VOICE_ID] = voiceId }
    }

    suspend fun updateTone(tone: VoiceTone) {
        context.voxPreferences.edit { it[Keys.TONE] = tone.name }
    }

    suspend fun updateBitrate(bitrate: Mp3Bitrate) {
        context.voxPreferences.edit { it[Keys.BITRATE] = bitrate.kbps }
    }

    suspend fun updateExportFolder(folder: ExportFolder) {
        context.voxPreferences.edit { it[Keys.EXPORT_FOLDER] = folder.name }
    }

    suspend fun updateIncludeCaption(include: Boolean) {
        context.voxPreferences.edit { it[Keys.INCLUDE_CAPTION] = include }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.voxPreferences.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
