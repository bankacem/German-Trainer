package com.example

import com.example.data.InitialData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleDatasetTest {

  @Test
  fun `verify initial vocabulary and sentences count`() {
    val words = InitialData.getDefaultWords()
    assertEquals(42, words.size)

    val sentences = InitialData.getDefaultSentences()
    assertEquals(7, sentences.size)

    // Check first and last word
    assertEquals("der Apfel", words.first().german)
    assertEquals("تفاحة", words.first().arabicMeaning)
    assertEquals("دِيرْ أَبْفِلْ", words.first().arabicPronunciation)

    assertEquals("der Fahrer", words.last().german)
    assertEquals("سائق", words.last().arabicMeaning)

    // Check Catlangu sentences
    val busSentence = sentences.find { it.targetWord == "Bus" }
    assertTrue(busSentence != null)
    assertEquals("Der Bus kommt.", busSentence?.sentence)
    assertEquals("الحافلة جاية", busSentence?.arabicTranslation)
  }
}
