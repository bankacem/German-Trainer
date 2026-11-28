package com.example.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

object WavAudioUtils {

    data class PreparedAudio(
        val bytes: ByteArray,
        val fileExtension: String
    )

    fun parseSampleRate(mimeType: String?, defaultRate: Int = 24000): Int {
        if (mimeType.isNullOrBlank()) return defaultRate
        val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8000..96000 } ?: defaultRate
    }

    fun prepareAudioForPlayback(rawBytes: ByteArray, mimeType: String?): PreparedAudio {
        val lower = mimeType?.lowercase().orEmpty()
        return when {
            lower.contains("mp3") || lower.contains("mpeg") -> PreparedAudio(rawBytes, "mp3")
            lower.contains("ogg") || lower.contains("opus") -> PreparedAudio(rawBytes, "ogg")
            lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac") -> PreparedAudio(rawBytes, "m4a")
            lower.contains("wav") || hasRiffWaveHeader(rawBytes) -> PreparedAudio(rawBytes, "wav")
            else -> {
                val sampleRate = parseSampleRate(mimeType, defaultRate = 24000)
                PreparedAudio(wrapPcm16MonoAsWav(rawBytes, sampleRate = sampleRate), "wav")
            }
        }
    }

    fun hasRiffWaveHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    fun wrapPcm16MonoAsWav(
        pcmData: ByteArray,
        sampleRate: Int = 24000,
        channels: Short = 1,
        bitsPerSample: Short = 16
    ): ByteArray {
        val dataSize = pcmData.size
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val chunkSize = 36 + dataSize

        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF header
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(chunkSize)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())

        // fmt subchunk
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16) // PCM subchunk size
        buffer.putShort(1) // AudioFormat = 1 (PCM)
        buffer.putShort(channels)
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign)
        buffer.putShort(bitsPerSample)

        // data subchunk
        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(dataSize)
        buffer.put(pcmData)

        return buffer.array()
    }

    fun cacheKeyForText(cleanText: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(cleanText.trim().lowercase().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
