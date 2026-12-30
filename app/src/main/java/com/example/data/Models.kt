package com.example.data

data class LanguageOption(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val badgeCode: String,
    val isAutoDetect: Boolean = false,
    val isCustom: Boolean = false,
) {
    val displayLabel: String
        get() = if (isAutoDetect) "Auto-Detect" else englishName
}

enum class VoiceEngine(val label: String, val subtitle: String) {
    GEMINI_AI("AI Studio Voice", "Any language • Expressive neural"),
    DEVICE_TTS("Device Voice", "Offline • Instant • Pitch & speed"),
}

data class VoiceProfile(
    val id: String,
    val displayName: String,
    val character: String,
    val genderTag: String,
)

enum class VoiceTone(val label: String, val styleInstruction: String) {
    NATURAL("Natural", "Speak clearly in a warm, natural conversational tone."),
    FRIENDLY("Friendly", "Speak with an upbeat, welcoming, and approachable tone."),
    SLOW_CLEAR("Slow & Clear", "Speak slowly, distinctly, and carefully enunciate every word for easy listening."),
    NEWS_ANCHOR("Broadcast", "Speak with crisp, confident, authoritative broadcast clarity."),
    STORYTELLER("Storyteller", "Speak expressively with engaging cadence and natural pauses."),
    CALM("Calm", "Speak gently, peacefully, and evenly with a soothing voice."),
}

enum class Mp3Bitrate(val kbps: Int, val label: String, val description: String) {
    LOW(64, "64 kbps", "Smallest file • Best for chat apps"),
    STANDARD(128, "128 kbps", "Balanced clarity • Recommended"),
    HIGH(192, "192 kbps", "Studio quality • Larger file"),
}

enum class ExportFolder(val label: String, val pathHint: String) {
    MUSIC("Music / VoxLingua", "Music/VoxLingua"),
    DOWNLOADS("Downloads / VoxLingua", "Downloads/VoxLingua"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class TranslationResult(
    val translatedText: String,
    val detectedSourceLanguage: String,
    val phoneticGuide: String,
)

data class StarterPreset(
    val id: String,
    val category: String,
    val title: String,
    val text: String,
    val suggestedTargetCode: String,
    val suggestedTone: VoiceTone,
)

data class UserDefaults(
    val defaultEngine: VoiceEngine = VoiceEngine.GEMINI_AI,
    val defaultVoiceId: String = "Kore",
    val defaultTone: VoiceTone = VoiceTone.NATURAL,
    val defaultBitrate: Mp3Bitrate = Mp3Bitrate.STANDARD,
    val defaultExportFolder: ExportFolder = ExportFolder.MUSIC,
    val includeCaptionOnShare: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

data class PlaybackSnapshot(
    val activeClipId: Long? = null,
    val activeFilePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f,
    val isLooping: Boolean = false,
    val waveform: List<Float> = emptyList(),
)

enum class AppTab(val label: String) {
    STUDIO("Studio"),
    LIBRARY("Library"),
    PRESETS("Customize"),
}
