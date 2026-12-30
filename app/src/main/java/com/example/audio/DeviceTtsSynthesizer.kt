package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class DeviceTtsSynthesizer(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private suspend fun ensureReady(): TextToSpeech {
        val current = tts
        if (current != null && isInitialized) return current

        return withTimeout(12_000L) {
            suspendCancellableCoroutine { cont ->
                lateinit var engine: TextToSpeech
                engine = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        tts = engine
                        isInitialized = true
                        if (cont.isActive) cont.resume(engine)
                    } else {
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Offline device speech engine is unavailable.")
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun synthesizeToWav(
        text: String,
        languageTag: String,
        speechRate: Float,
        pitch: Float,
        tempWavFile: File,
    ): File {
        val engine = ensureReady()
        val locale = Locale.forLanguageTag(languageTag).takeIf { it.language.isNotBlank() }
            ?: Locale.getDefault()

        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            throw IllegalStateException(
                "Offline voice pack for ${locale.displayLanguage.ifBlank { languageTag }} isn't installed on this device. Use AI Studio Voice for any language."
            )
        }

        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))

        tempWavFile.parentFile?.mkdirs()
        if (tempWavFile.exists()) tempWavFile.delete()

        val utteranceId = "vox_${UUID.randomUUID()}"

        return withTimeout(40_000L) {
            suspendCancellableCoroutine { cont ->
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit

                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) {
                            if (tempWavFile.exists() && tempWavFile.length() > 44L) {
                                cont.resume(tempWavFile)
                            } else {
                                cont.resumeWithException(
                                    IllegalStateException("Device TTS produced an empty audio file.")
                                )
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) {
                            cont.resumeWithException(IllegalStateException("Device TTS synthesis failed."))
                        }
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Device TTS synthesis failed (code $errorCode).")
                            )
                        }
                    }
                })

                val params = Bundle()
                val queueResult = engine.synthesizeToFile(text.trim(), params, tempWavFile, utteranceId)
                if (queueResult != TextToSpeech.SUCCESS && cont.isActive) {
                    cont.resumeWithException(
                        IllegalStateException("Could not start offline speech synthesis.")
                    )
                }

                cont.invokeOnCancellation {
                    runCatching { engine.stop() }
                }
            }
        }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isInitialized = false
    }
}
