package com.example.audio

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.PsyModel
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.MPGLib
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class EncodedMp3Result(
    val file: File,
    val durationMs: Int,
    val fileSizeBytes: Long,
    val waveform: List<Float>,
)

data class PcmAudio(
    val samples: ByteArray,
    val sampleRateHz: Int,
    val channels: Int,
    val bitsPerSample: Int,
)

object Mp3Encoder {

    fun decodeInputToPcm(bytes: ByteArray, fallbackSampleRate: Int = 24000): PcmAudio {
        if (bytes.size >= 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
        ) {
            return parseWav(bytes)
        }
        return PcmAudio(
            samples = bytes,
            sampleRateHz = fallbackSampleRate,
            channels = 1,
            bitsPerSample = 16,
        )
    }

    fun decodeWavFileToPcm(wavFile: File): PcmAudio {
        val bytes = wavFile.readBytes()
        return decodeInputToPcm(bytes, fallbackSampleRate = 22050)
    }

    private fun parseWav(bytes: ByteArray): PcmAudio {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var channels = 1
        var sampleRate = 24000
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buffer.getInt(offset + 4)
            val chunkDataStart = offset + 8
            if (chunkId == "fmt " && chunkDataStart + 16 <= bytes.size) {
                channels = buffer.getShort(chunkDataStart + 2).toInt().coerceAtLeast(1)
                sampleRate = buffer.getInt(chunkDataStart + 4).coerceAtLeast(8000)
                bitsPerSample = buffer.getShort(chunkDataStart + 14).toInt().coerceAtLeast(8)
            } else if (chunkId == "data") {
                dataOffset = chunkDataStart
                dataSize = min(chunkSize.coerceAtLeast(0), bytes.size - chunkDataStart)
                break
            }
            val nextOffset = chunkDataStart + chunkSize + (chunkSize and 1)
            if (nextOffset <= offset) break
            offset = nextOffset
        }

        if (dataOffset >= 0 && dataSize > 0) {
            val pcm = bytes.copyOfRange(dataOffset, dataOffset + dataSize)
            return PcmAudio(pcm, sampleRate, channels, bitsPerSample)
        }

        val safeStart = min(44, bytes.size)
        return PcmAudio(bytes.copyOfRange(safeStart, bytes.size), sampleRate, channels, bitsPerSample)
    }

    fun encodePcmToMp3(
        pcmAudio: PcmAudio,
        outputFile: File,
        bitrateKbps: Int = 128,
    ): EncodedMp3Result {
        outputFile.parentFile?.mkdirs()

        val monoShorts = toMono16BitSamples(pcmAudio)
        val sampleRate = pcmAudio.sampleRateHz.coerceIn(8000, 48000)
        val durationMs = if (sampleRate > 0) {
            ((monoShorts.size.toDouble() / sampleRate.toDouble()) * 1000.0).toInt().coerceAtLeast(100)
        } else {
            1000
        }
        val waveform = extractWaveform(monoShorts, barCount = 48)

        val mp3Bytes = encodeWithLame(monoShorts, sampleRate, bitrateKbps)
        FileOutputStream(outputFile).use { fos ->
            fos.write(mp3Bytes)
            fos.flush()
        }

        return EncodedMp3Result(
            file = outputFile,
            durationMs = durationMs,
            fileSizeBytes = outputFile.length(),
            waveform = waveform,
        )
    }

    private fun createInitializedLame(): Pair<Lame, ID3Tag> {
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val presets = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val psy = PsyModel()
        val mpg = MPGLib()

        lame.setModules(ga, bs, presets, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        presets.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        return lame to id3
    }

    private fun encodeWithLame(
        monoSamples: ShortArray,
        sampleRate: Int,
        bitrateKbps: Int,
    ): ByteArray {
        val (lame, id3) = createInitializedLame()
        val gfp = lame.lame_init()
        id3.id3tag_init(gfp)
        gfp.write_id3tag_automatic = false
        gfp.num_channels = 1
        gfp.in_samplerate = sampleRate
        gfp.out_samplerate = sampleRate
        gfp.brate = bitrateKbps
        gfp.mode = MPEGMode.MONO
        gfp.quality = 5 // Balanced quality & fast pure-Java encode speed on mobile
        val initResult = lame.lame_init_params(gfp)
        require(initResult >= 0) { "MP3 encoder failed to initialize (code $initResult)." }

        val chunkSize = 4096
        val mp3Buf = ByteArray((chunkSize * 1.25 + 7200).toInt())
        val out = ByteArrayOutputStream()

        var offset = 0
        while (offset < monoSamples.size) {
            val remaining = monoSamples.size - offset
            val count = min(chunkSize, remaining)
            val leftChunk = IntArray(count) { i -> monoSamples[offset + i].toInt() shl 16 }
            val encoded = lame.lame_encode_buffer_int(gfp, leftChunk, leftChunk, count, mp3Buf, 0, mp3Buf.size)
            if (encoded > 0) {
                out.write(mp3Buf, 0, encoded)
            }
            offset += count
        }

        val flushed = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
        if (flushed > 0) {
            out.write(mp3Buf, 0, flushed)
        }
        lame.lame_close(gfp)
        return out.toByteArray()
    }

    private fun toMono16BitSamples(pcm: PcmAudio): ShortArray {
        if (pcm.samples.isEmpty()) return ShortArray(0)
        return if (pcm.bitsPerSample == 8) {
            val totalSamples = pcm.samples.size / pcm.channels
            ShortArray(totalSamples) { idx ->
                var acc = 0
                for (ch in 0 until pcm.channels) {
                    val unsigned = pcm.samples[idx * pcm.channels + ch].toInt() and 0xFF
                    acc += (unsigned - 128) shl 8
                }
                (acc / pcm.channels).toShort()
            }
        } else {
            val buffer = ByteBuffer.wrap(pcm.samples).order(ByteOrder.LITTLE_ENDIAN)
            val totalShorts = pcm.samples.size / 2
            val frames = totalShorts / pcm.channels
            ShortArray(frames) { idx ->
                var acc = 0
                for (ch in 0 until pcm.channels) {
                    val sampleIdx = (idx * pcm.channels + ch) * 2
                    if (sampleIdx + 1 < pcm.samples.size) {
                        acc += buffer.getShort(sampleIdx).toInt()
                    }
                }
                (acc / pcm.channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
    }

    fun extractWaveform(samples: ShortArray, barCount: Int = 48): List<Float> {
        if (samples.isEmpty() || barCount <= 0) {
            return List(barCount.coerceAtLeast(1)) { 0.25f }
        }
        val bucketSize = max(1, samples.size / barCount)
        val raw = FloatArray(barCount)
        var peak = 0.001f

        for (i in 0 until barCount) {
            val start = i * bucketSize
            if (start >= samples.size) {
                raw[i] = 0.12f
                continue
            }
            val end = min(samples.size, start + bucketSize)
            var sumSq = 0.0
            for (j in start until end) {
                val norm = samples[j].toDouble() / 32768.0
                sumSq += norm * norm
            }
            val rms = sqrt(sumSq / max(1, end - start)).toFloat()
            raw[i] = rms
            if (rms > peak) peak = rms
        }

        return raw.map { (it / peak).coerceIn(0.14f, 1.0f) }
    }

    fun fallbackWaveformForSeed(seed: String, barCount: Int = 48): List<Float> {
        var h = abs(seed.hashCode().toLong())
        return List(barCount) { idx ->
            h = (h * 6364136223846793005L + 1442695040888963407L) and 0x7FFFFFFFL
            val pseudo = (h % 1000L) / 1000f
            val envelope = when {
                idx < 4 -> 0.28f + idx * 0.1f
                idx > barCount - 5 -> 0.28f + (barCount - idx) * 0.08f
                else -> 0.45f + 0.5f * abs(kotlin.math.sin(idx * 0.45f))
            }
            (pseudo * 0.45f + envelope * 0.55f).coerceIn(0.18f, 1.0f)
        }
    }
}
