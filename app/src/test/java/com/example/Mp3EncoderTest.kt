package com.example

import com.example.audio.Mp3Encoder
import com.example.audio.PcmAudio
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mp3EncoderTest {

    @Test
    fun encodesSineWavePcmToValidMp3File() {
        val sampleRate = 24000
        val sampleCount = sampleRate / 2 // 0.5 seconds
        val pcmBuffer = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val sample = (sin(2.0 * PI * 440.0 * i / sampleRate) * 16000.0).toInt().toShort()
            pcmBuffer.putShort(sample)
        }

        val outFile = File.createTempFile("voxlingua_test_", ".mp3")
        try {
            val result = Mp3Encoder.encodePcmToMp3(
                pcmAudio = PcmAudio(pcmBuffer.array(), sampleRate, channels = 1, bitsPerSample = 16),
                outputFile = outFile,
                bitrateKbps = 128,
            )

            assertTrue("MP3 file should exist and be non-empty", result.fileSizeBytes > 500L)
            assertEquals(48, result.waveform.size)
            assertTrue("Duration should be ~500ms", result.durationMs in 450..550)

            val header = outFile.readBytes()
            val isValidMp3Header = (header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte()) ||
                ((header[0].toInt() and 0xFF) == 0xFF && (header[1].toInt() and 0xE0) == 0xE0)
            assertTrue("Encoded output must start with a valid MP3 frame sync or ID3 header", isValidMp3Header)
        } finally {
            outFile.delete()
        }
    }
}
