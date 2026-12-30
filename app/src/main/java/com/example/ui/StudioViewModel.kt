package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiService
import com.example.audio.AudioPlayerController
import com.example.audio.DeviceTtsSynthesizer
import com.example.audio.Mp3Encoder
import com.example.data.AppTab
import com.example.data.ExportFolder
import com.example.data.LanguageOption
import com.example.data.Mp3Bitrate
import com.example.data.PlaybackSnapshot
import com.example.data.StarterPreset
import com.example.data.ThemeMode
import com.example.data.UserDefaults
import com.example.data.VoxCatalog
import com.example.data.VoiceEngine
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.data.local.AudioClipEntity
import com.example.data.local.AudioClipRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.VoxLinguaDatabase
import com.example.export.AudioExportManager
import com.example.export.ShareTarget
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "StudioViewModel"

data class StudioUiState(
    val selectedTab: AppTab = AppTab.STUDIO,
    val sourceLanguage: LanguageOption = VoxCatalog.autoDetectLanguage,
    val targetLanguage: LanguageOption = VoxCatalog.findLanguageByCode("en-US"),
    val sourceText: String = "",
    val translatedText: String = "",
    val phoneticGuide: String = "",
    val detectedSourceLanguage: String = "",
    val isTranslating: Boolean = false,
    val isSynthesizing: Boolean = false,
    val synthesisStage: String = "",
    val voiceEngine: VoiceEngine = VoiceEngine.GEMINI_AI,
    val selectedVoice: VoiceProfile = VoxCatalog.aiVoices.first(),
    val voiceTone: VoiceTone = VoiceTone.NATURAL,
    val speechSpeed: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val bitrate: Mp3Bitrate = Mp3Bitrate.STANDARD,
    val activeClip: AudioClipEntity? = null,
    val activeWaveform: List<Float> = emptyList(),
    val errorMessage: String? = null,
    val libraryQuery: String = "",
    val libraryLanguageFilter: String? = null,
    val shareSheetClip: AudioClipEntity? = null,
    val isExporting: Boolean = false,
    val installedTargets: Set<ShareTarget> = ShareTarget.entries.toSet(),
    val userDefaultsApplied: Boolean = false,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VoxLinguaDatabase.getInstance(application)
    private val clipRepository = AudioClipRepository(database.audioClipDao())
    private val preferencesRepository = PreferencesRepository(application)
    private val geminiService = GeminiService()
    private val deviceTts = DeviceTtsSynthesizer(application)
    val exportManager = AudioExportManager(application)
    private val playerController = AudioPlayerController(viewModelScope)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackSnapshot> = playerController.state

    val savedClips: StateFlow<List<AudioClipEntity>> = clipRepository.clips
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val userDefaults: StateFlow<UserDefaults> = preferencesRepository.defaults
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserDefaults(),
        )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _safSaveRequest = MutableSharedFlow<AudioClipEntity>(extraBufferCapacity = 2)
    val safSaveRequest: SharedFlow<AudioClipEntity> = _safSaveRequest.asSharedFlow()

    private var pendingSafClip: AudioClipEntity? = null

    init {
        refreshInstalledTargets()
        viewModelScope.launch {
            preferencesRepository.defaults.collect { defaults ->
                _uiState.update { state ->
                    if (!state.userDefaultsApplied) {
                        state.copy(
                            voiceEngine = defaults.defaultEngine,
                            selectedVoice = VoxCatalog.findVoice(defaults.defaultVoiceId),
                            voiceTone = defaults.defaultTone,
                            bitrate = defaults.defaultBitrate,
                            userDefaultsApplied = true,
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun refreshInstalledTargets() {
        val installed = ShareTarget.entries.filter { exportManager.isTargetInstalled(it) }.toSet()
        _uiState.update { it.copy(installedTargets = installed) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectSourceLanguage(language: LanguageOption) {
        _uiState.update { it.copy(sourceLanguage = language, errorMessage = null) }
    }

    fun selectTargetLanguage(language: LanguageOption) {
        _uiState.update { it.copy(targetLanguage = language, errorMessage = null) }
    }

    fun swapLanguages() {
        _uiState.update { state ->
            if (state.sourceLanguage.isAutoDetect) {
                val detected = state.detectedSourceLanguage
                val matched = VoxCatalog.worldLanguages.firstOrNull {
                    it.englishName.equals(detected, ignoreCase = true)
                }
                if (matched != null) {
                    state.copy(
                        sourceLanguage = state.targetLanguage,
                        targetLanguage = matched,
                        sourceText = state.translatedText.ifBlank { state.sourceText },
                        translatedText = "",
                        phoneticGuide = "",
                    )
                } else {
                    state.copy(
                        sourceText = state.translatedText.ifBlank { state.sourceText },
                        translatedText = "",
                        phoneticGuide = "",
                    )
                }
            } else {
                state.copy(
                    sourceLanguage = state.targetLanguage,
                    targetLanguage = state.sourceLanguage,
                    sourceText = state.translatedText.ifBlank { state.sourceText },
                    translatedText = "",
                    phoneticGuide = "",
                )
            }
        }
    }

    fun updateSourceText(text: String) {
        _uiState.update { it.copy(sourceText = text, errorMessage = null) }
    }

    fun updateTranslatedText(text: String) {
        _uiState.update { it.copy(translatedText = text, errorMessage = null) }
    }

    fun clearEditor() {
        _uiState.update {
            it.copy(
                sourceText = "",
                translatedText = "",
                phoneticGuide = "",
                detectedSourceLanguage = "",
                errorMessage = null,
            )
        }
    }

    fun setVoiceEngine(engine: VoiceEngine) {
        _uiState.update { it.copy(voiceEngine = engine, errorMessage = null) }
    }

    fun setVoiceProfile(profile: VoiceProfile) {
        _uiState.update { it.copy(selectedVoice = profile) }
    }

    fun setVoiceTone(tone: VoiceTone) {
        _uiState.update { it.copy(voiceTone = tone) }
    }

    fun setSpeechSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _uiState.update { it.copy(speechSpeed = clamped) }
    }

    fun setSpeechPitch(pitch: Float) {
        _uiState.update { it.copy(speechPitch = pitch.coerceIn(0.6f, 1.5f)) }
    }

    fun setBitrate(bitrate: Mp3Bitrate) {
        _uiState.update { it.copy(bitrate = bitrate) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun updateLibraryQuery(query: String) {
        _uiState.update { it.copy(libraryQuery = query) }
    }

    fun updateLibraryLanguageFilter(languageName: String?) {
        _uiState.update { it.copy(libraryLanguageFilter = languageName) }
    }

    fun openShareSheet(clip: AudioClipEntity) {
        refreshInstalledTargets()
        _uiState.update { it.copy(shareSheetClip = clip) }
    }

    fun closeShareSheet() {
        _uiState.update { it.copy(shareSheetClip = null) }
    }

    fun translate() {
        val snapshot = _uiState.value
        val input = snapshot.sourceText.trim()
        if (input.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter some text first to translate.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, errorMessage = null) }
            try {
                val result = geminiService.translateText(
                    text = input,
                    sourceLanguage = snapshot.sourceLanguage,
                    targetLanguage = snapshot.targetLanguage,
                    tone = snapshot.voiceTone,
                )
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        translatedText = result.translatedText,
                        detectedSourceLanguage = result.detectedSourceLanguage,
                        phoneticGuide = result.phoneticGuide,
                    )
                }
                emitMessage("Translated to ${snapshot.targetLanguage.englishName}")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out", e)
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = "Translation timed out. Check your connection and try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = e.localizedMessage ?: "Translation failed. Please try again.",
                    )
                }
            }
        }
    }

    fun generateMp3() {
        val state = _uiState.value
        val spokenText = state.translatedText.trim().ifEmpty { state.sourceText.trim() }
        if (spokenText.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Type or paste a script before creating an MP3.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSynthesizing = true,
                    synthesisStage = if (state.voiceEngine == VoiceEngine.GEMINI_AI) {
                        "Generating ${state.targetLanguage.englishName} voice…"
                    } else {
                        "Synthesizing offline voice…"
                    },
                    errorMessage = null,
                )
            }

            try {
                val appContext = getApplication<Application>()
                val audioDir = File(appContext.filesDir, "audio").apply { mkdirs() }
                val title = buildTitle(spokenText, state.sourceText)
                val fileName = AudioExportManager.buildFileName(title, state.targetLanguage.code)
                val outputMp3 = File(audioDir, fileName)

                val pcmAudio = if (state.voiceEngine == VoiceEngine.GEMINI_AI) {
                    val synthesized = geminiService.synthesizeSpeech(
                        text = spokenText,
                        language = state.targetLanguage,
                        voiceId = state.selectedVoice.id,
                        tone = state.voiceTone,
                        speedRate = state.speechSpeed,
                    )
                    withContext(Dispatchers.IO) {
                        Mp3Encoder.decodeInputToPcm(synthesized.bytes, synthesized.sampleRateHz)
                    }
                } else {
                    val tempWav = File(appContext.cacheDir, "tts_temp_${System.currentTimeMillis()}.wav")
                    try {
                        deviceTts.synthesizeToWav(
                            text = spokenText,
                            languageTag = state.targetLanguage.code,
                            speechRate = state.speechSpeed,
                            pitch = state.speechPitch,
                            tempWavFile = tempWav,
                        )
                        withContext(Dispatchers.IO) {
                            Mp3Encoder.decodeWavFileToPcm(tempWav)
                        }
                    } finally {
                        runCatching { if (tempWav.exists()) tempWav.delete() }
                    }
                }

                _uiState.update { it.copy(synthesisStage = "Encoding ${state.bitrate.label} MP3…") }

                val encoded = withContext(Dispatchers.IO) {
                    Mp3Encoder.encodePcmToMp3(
                        pcmAudio = pcmAudio,
                        outputFile = outputMp3,
                        bitrateKbps = state.bitrate.kbps,
                    )
                }

                val voiceDisplayName = if (state.voiceEngine == VoiceEngine.GEMINI_AI) {
                    state.selectedVoice.displayName
                } else {
                    "Device TTS"
                }

                val entity = AudioClipEntity(
                    title = title,
                    sourceText = state.sourceText.trim().ifEmpty { spokenText },
                    spokenText = spokenText,
                    phoneticGuide = state.phoneticGuide,
                    sourceLanguage = state.detectedSourceLanguage.ifBlank { state.sourceLanguage.englishName },
                    targetLanguage = state.targetLanguage.englishName,
                    targetLanguageCode = state.targetLanguage.code,
                    voiceEngine = state.voiceEngine.name,
                    voiceName = voiceDisplayName,
                    tone = state.voiceTone.label,
                    filePath = encoded.file.absolutePath,
                    fileName = fileName,
                    durationMs = encoded.durationMs,
                    fileSizeBytes = encoded.fileSizeBytes,
                    bitrateKbps = state.bitrate.kbps,
                )

                val newId = clipRepository.saveClip(entity)
                val persisted = entity.copy(id = newId)

                _uiState.update {
                    it.copy(
                        isSynthesizing = false,
                        synthesisStage = "",
                        activeClip = persisted,
                        activeWaveform = encoded.waveform,
                    )
                }

                playerController.playFile(persisted.id, persisted.filePath, encoded.waveform)
                emitMessage("MP3 ready (${AudioExportManager.formatFileSize(encoded.fileSizeBytes)})")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "MP3 synthesis timed out", e)
                _uiState.update {
                    it.copy(
                        isSynthesizing = false,
                        synthesisStage = "",
                        errorMessage = "Audio generation timed out. Try a shorter script or switch to Device Voice.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP3 generation failed", e)
                _uiState.update {
                    it.copy(
                        isSynthesizing = false,
                        synthesisStage = "",
                        errorMessage = e.localizedMessage ?: "Failed to generate MP3 audio.",
                    )
                }
            }
        }
    }

    fun togglePlayClip(clip: AudioClipEntity) {
        val waveform = if (_uiState.value.activeClip?.id == clip.id && _uiState.value.activeWaveform.isNotEmpty()) {
            _uiState.value.activeWaveform
        } else {
            Mp3Encoder.fallbackWaveformForSeed(clip.fileName)
        }
        _uiState.update { it.copy(activeClip = clip, activeWaveform = waveform) }
        playerController.togglePlayClip(clip.id, clip.filePath, waveform)
    }

    fun seekPlayback(fraction: Float) = playerController.seekTo(fraction)

    fun skipPlayback(deltaMs: Int) = playerController.skipBy(deltaMs)

    fun setPlaybackSpeed(speed: Float) = playerController.setSpeed(speed)

    fun toggleLoop() = playerController.toggleLoop()

    fun downloadClip(
        clip: AudioClipEntity,
        folder: ExportFolder = userDefaults.value.defaultExportFolder,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = exportManager.downloadToDevice(clip, folder)
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess { savedPath ->
                clipRepository.markSavedToDevice(clip.id, savedPath)
                _uiState.update { state ->
                    state.copy(
                        activeClip = if (state.activeClip?.id == clip.id) {
                            state.activeClip.copy(savedToDevicePath = savedPath)
                        } else {
                            state.activeClip
                        },
                        shareSheetClip = if (state.shareSheetClip?.id == clip.id) {
                            state.shareSheetClip.copy(savedToDevicePath = savedPath)
                        } else {
                            state.shareSheetClip
                        },
                    )
                }
                emitMessage("Saved MP3 to $savedPath")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not save MP3 to device.")
            }
        }
    }

    fun requestSaveAs(clip: AudioClipEntity) {
        pendingSafClip = clip
        viewModelScope.launch { _safSaveRequest.emit(clip) }
    }

    fun handleSafDestination(uri: Uri?) {
        val clip = pendingSafClip ?: return
        pendingSafClip = null
        if (uri == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = exportManager.copyToSafUri(clip, uri)
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess {
                emitMessage("Exported ${clip.fileName}")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun shareClip(clip: AudioClipEntity, target: ShareTarget) {
        val outcome = exportManager.shareClip(
            clip = clip,
            target = target,
            includeCaption = userDefaults.value.includeCaptionOnShare,
        )
        emitMessage(outcome.message)
    }

    fun copyText(label: String, text: String) {
        if (text.isBlank()) return
        exportManager.copyTextToClipboard(label, text)
        emitMessage("Copied $label")
    }

    fun loadClipIntoStudio(clip: AudioClipEntity) {
        val targetLang = VoxCatalog.findLanguageByCode(clip.targetLanguageCode)
        val engine = runCatching { VoiceEngine.valueOf(clip.voiceEngine) }.getOrDefault(VoiceEngine.GEMINI_AI)
        val voice = VoxCatalog.aiVoices.firstOrNull {
            it.displayName.equals(clip.voiceName, ignoreCase = true)
        } ?: VoxCatalog.aiVoices.first()
        val tone = VoiceTone.entries.firstOrNull {
            it.label.equals(clip.tone, ignoreCase = true)
        } ?: VoiceTone.NATURAL

        _uiState.update {
            it.copy(
                selectedTab = AppTab.STUDIO,
                sourceText = clip.sourceText,
                translatedText = if (clip.spokenText != clip.sourceText) clip.spokenText else "",
                phoneticGuide = clip.phoneticGuide,
                targetLanguage = targetLang,
                voiceEngine = engine,
                selectedVoice = voice,
                voiceTone = tone,
                activeClip = clip,
                activeWaveform = Mp3Encoder.fallbackWaveformForSeed(clip.fileName),
                errorMessage = null,
            )
        }
        emitMessage("Loaded \"${clip.title}\" in Studio")
    }

    fun applyStarterPreset(preset: StarterPreset) {
        val target = VoxCatalog.findLanguageByCode(preset.suggestedTargetCode)
        _uiState.update {
            it.copy(
                selectedTab = AppTab.STUDIO,
                sourceLanguage = VoxCatalog.autoDetectLanguage,
                targetLanguage = target,
                sourceText = preset.text,
                translatedText = "",
                phoneticGuide = "",
                voiceTone = preset.suggestedTone,
                errorMessage = null,
            )
        }
        emitMessage("Loaded \"${preset.title}\" template")
    }

    fun deleteClip(clip: AudioClipEntity) {
        playerController.stopIfActive(clip.id)
        viewModelScope.launch {
            clipRepository.deleteClip(clip)
            _uiState.update { state ->
                state.copy(
                    activeClip = if (state.activeClip?.id == clip.id) null else state.activeClip,
                    shareSheetClip = if (state.shareSheetClip?.id == clip.id) null else state.shareSheetClip,
                )
            }
            emitMessage("Deleted \"${clip.title}\"")
        }
    }

    // Persistent default preferences
    fun updateDefaultEngine(engine: VoiceEngine) {
        viewModelScope.launch {
            preferencesRepository.updateEngine(engine)
            _uiState.update { it.copy(voiceEngine = engine) }
        }
    }

    fun updateDefaultVoice(voiceId: String) {
        viewModelScope.launch {
            preferencesRepository.updateVoiceId(voiceId)
            _uiState.update { it.copy(selectedVoice = VoxCatalog.findVoice(voiceId)) }
        }
    }

    fun updateDefaultTone(tone: VoiceTone) {
        viewModelScope.launch {
            preferencesRepository.updateTone(tone)
            _uiState.update { it.copy(voiceTone = tone) }
        }
    }

    fun updateDefaultBitrate(bitrate: Mp3Bitrate) {
        viewModelScope.launch {
            preferencesRepository.updateBitrate(bitrate)
            _uiState.update { it.copy(bitrate = bitrate) }
        }
    }

    fun updateDefaultExportFolder(folder: ExportFolder) {
        viewModelScope.launch { preferencesRepository.updateExportFolder(folder) }
    }

    fun updateIncludeCaption(include: Boolean) {
        viewModelScope.launch { preferencesRepository.updateIncludeCaption(include) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.updateThemeMode(mode) }
    }

    private fun buildTitle(spokenText: String, sourceText: String): String {
        val candidate = sourceText.trim().ifEmpty { spokenText.trim() }
        val words = candidate.replace(Regex("\\s+"), " ").split(" ").take(5).joinToString(" ")
        return words.take(36).ifBlank { "Voice Clip" }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }

    override fun onCleared() {
        playerController.release()
        deviceTts.shutdown()
        super.onCleared()
    }
}
