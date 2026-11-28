package com.example

import com.example.audio.WavAudioUtils
import com.example.audio.buildGermanStudioTtsPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavAudioUtilsTest {

    @Test
    fun `parses sample rate from Gemini PCM mimeType`() {
        assertEquals(24000, WavAudioUtils.parseSampleRate("audio/L16;codec=pcm;rate=24000"))
        assertEquals(16000, WavAudioUtils.parseSampleRate("audio/pcm;rate=16000"))
        assertEquals(24000, WavAudioUtils.parseSampleRate("audio/pcm"))
    }

    @Test
    fun `wraps raw PCM bytes with valid 44-byte RIFF WAVE header`() {
        val pcm = byteArrayOf(1, 2, 3, 4, 5, 6)
        val prepared = WavAudioUtils.prepareAudioForPlayback(pcm, "audio/L16;rate=24000")

        assertEquals("wav", prepared.fileExtension)
        assertEquals(44 + pcm.size, prepared.bytes.size)
        assertTrue(WavAudioUtils.hasRiffWaveHeader(prepared.bytes))

        val header = ByteBuffer.wrap(prepared.bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(36 + pcm.size, header.getInt(4)) // ChunkSize
        assertEquals(1.toShort(), header.getShort(20)) // AudioFormat = PCM (1)
        assertEquals(1.toShort(), header.getShort(22)) // Channels = 1
        assertEquals(24000, header.getInt(24)) // SampleRate
        assertEquals(16.toShort(), header.getShort(34)) // BitsPerSample
        assertEquals(pcm.size, header.getInt(40)) // Subchunk2Size
    }

    @Test
    fun `preserves mp3 and already-valid wav audio without double-wrapping`() {
        val fakeMp3 = byteArrayOf(0x49, 0x44, 0x33, 0x03)
        val preparedMp3 = WavAudioUtils.prepareAudioForPlayback(fakeMp3, "audio/mpeg")
        assertEquals("mp3", preparedMp3.fileExtension)
        assertEquals(fakeMp3.size, preparedMp3.bytes.size)

        val existingWav = WavAudioUtils.wrapPcm16MonoAsWav(byteArrayOf(10, 20), 24000)
        val preparedWav = WavAudioUtils.prepareAudioForPlayback(existingWav, "audio/wav")
        assertEquals("wav", preparedWav.fileExtension)
        assertEquals(existingWav.size, preparedWav.bytes.size)
    }

    @Test
    fun `cacheKeyForText is deterministic and case-insensitive`() {
        assertEquals(
            WavAudioUtils.cacheKeyForText("Das Haus"),
            WavAudioUtils.cacheKeyForText("  das haus ")
        )
        assertNotEquals(
            WavAudioUtils.cacheKeyForText("Das Haus"),
            WavAudioUtils.cacheKeyForText("Die Schule")
        )
    }

    @Test
    fun `buildGermanStudioTtsPrompt separates studio direction from transcript`() {
        val prompt = buildGermanStudioTtsPrompt("Der Bus kommt um acht Uhr.")
        assertTrue(prompt.contains("#### TRANSCRIPT"))
        assertTrue(prompt.endsWith("Der Bus kommt um acht Uhr."))
    }
}
