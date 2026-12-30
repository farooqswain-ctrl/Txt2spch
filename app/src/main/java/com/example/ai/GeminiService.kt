package com.example.ai

import android.util.Log
import com.example.data.LanguageOption
import com.example.data.TranslationResult
import com.example.data.VoiceTone
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TTS_TIMEOUT_MS = 45_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SynthesizedAudioData(
    val bytes: ByteArray,
    val mimeType: String,
    val sampleRateHz: Int,
)

class GeminiService {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedText" to Schema.string(
                description = "Accurate, natural-sounding translation suitable for spoken audio"
            ),
            "detectedSourceLanguage" to Schema.string(
                description = "English name of the detected source language"
            ),
            "phoneticGuide" to Schema.string(
                description = "Simple Latin-script pronunciation guide if target uses a non-Latin script, else empty string"
            ),
        ),
        optionalProperties = listOf("phoneticGuide"),
    )

    private fun translationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val translationSystemInstruction = content {
        text(
            "You are a professional multilingual translator and speech scriptwriter. " +
                "Translate text accurately into the requested target language so it sounds natural when read aloud. " +
                "Preserve tone, names, numbers, and punctuation. Do not add commentary or extra explanations. " +
                "If the target language uses a non-Latin script (Arabic, Urdu, Hindi, Japanese, Korean, Chinese, Cyrillic, Greek, etc.), " +
                "include a clean Latin pronunciation guide in phoneticGuide; otherwise leave phoneticGuide empty."
        )
    }

    private val primaryTranslator by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = translationConfig(ThinkingLevel.LOW),
            systemInstruction = translationSystemInstruction,
        )
    }

    private val fallbackTranslator by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = translationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = translationSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateText(
        text: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        tone: VoiceTone,
    ): TranslationResult {
        val sourceHint = if (sourceLanguage.isAutoDetect) {
            "Auto-detect the source language"
        } else {
            "Source language: ${sourceLanguage.englishName} (${sourceLanguage.code})"
        }
        val prompt = buildString {
            appendLine(sourceHint)
            appendLine("Target language: ${targetLanguage.englishName} (${targetLanguage.code})")
            appendLine("Desired spoken style: ${tone.label} — ${tone.styleInstruction}")
            appendLine("Text to translate:")
            append(text.trim())
        }

        val jsonString = runWithFallback(primaryTranslator, fallbackTranslator) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Translation model returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return TranslationResult(
            translatedText = json.getString("translatedText").trim(),
            detectedSourceLanguage = json.optString("detectedSourceLanguage", sourceLanguage.englishName).trim(),
            phoneticGuide = json.optString("phoneticGuide", "").trim(),
        )
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeSpeech(
        text: String,
        language: LanguageOption,
        voiceId: String,
        tone: VoiceTone,
        speedRate: Float,
    ): SynthesizedAudioData {
        val ttsModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceId))
            },
        )

        val paceInstruction = when {
            speedRate <= 0.85f -> "Speak at a noticeably slow, deliberate pace."
            speedRate >= 1.35f -> "Speak at a brisk, lively pace."
            speedRate >= 1.15f -> "Speak at a slightly upbeat pace."
            else -> "Speak at a comfortable, steady pace."
        }

        val prompt = buildString {
            append("Read the following text aloud in ${language.englishName}. ")
            append(tone.styleInstruction)
            append(" ")
            append(paceInstruction)
            append(" Output only the spoken words without adding intro or outro commentary:\n\n")
            append(text.trim())
        }

        return withTimeout(TTS_TIMEOUT_MS) {
            val response = ttsModel.generateContent(prompt)
            val audioPart = response.inlineDataParts.firstOrNull { part ->
                part.mimeType.startsWith("audio/", ignoreCase = true) ||
                    part.inlineData.isNotEmpty()
            } ?: throw IllegalStateException("Voice model returned no audio data. Try again or switch to Device Voice.")

            val mime = audioPart.mimeType.ifBlank { "audio/L16;codec=pcm;rate=24000" }
            val parsedRate = parseSampleRate(mime) ?: 24000
            SynthesizedAudioData(
                bytes = audioPart.inlineData,
                mimeType = mime,
                sampleRateHz = parsedRate,
            )
        }
    }

    private fun parseSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
}
