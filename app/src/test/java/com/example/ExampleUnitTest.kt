package com.example

import com.example.ai.ComingSoonMusicGenerationService
import com.example.ai.ComingSoonVideoGenerationService
import com.example.ai.FutureEngineResult
import com.example.ai.MusicDurationOption
import com.example.ai.MusicGenerationRequest
import com.example.ai.MusicGenreMood
import com.example.ai.MusicInputMode
import com.example.ai.MusicLanguage
import com.example.ai.MusicVocalStyle
import com.example.ai.VideoDurationOption
import com.example.ai.VideoGenerationRequest
import com.example.ai.VideoMode
import com.example.ai.VideoQualityOption
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.AppConfig
import com.example.model.GeminiModelOption
import com.example.model.SubscriptionTier
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun `app config maps plan limits and prices accurately`() {
    val config = AppConfig(
      freePriceLabel = "$0",
      freeDailyLimit = 20L,
      basicPriceLabel = "$5",
      basicDailyLimit = 100L,
      proPriceLabel = "$15",
      proDailyLimit = 500L,
      premiumPriceLabel = "$30",
      premiumDailyLimit = 2000L,
      codingEnabled = false,
    )
    assertEquals(20L, config.limitForPlan("free"))
    assertEquals(100L, config.limitForPlan("basic"))
    assertEquals(500L, config.limitForPlan("pro"))
    assertEquals(2000L, config.limitForPlan("premium"))
    assertEquals("$15", config.priceForPlan("pro"))
    assertFalse(config.isFeatureEnabled(AiFeatureType.CODING))
    assertTrue(config.isFeatureEnabled(AiFeatureType.CHAT))
  }

  @Test
  fun `languages models and tiers resolve safely with fallback`() {
    assertEquals(AiLanguage.BHOJPURI, AiLanguage.fromCode("Bhojpuri"))
    assertEquals(AiLanguage.AUTO, AiLanguage.fromCode("unknown"))
    assertEquals(GeminiModelOption.ARGON, GeminiModelOption.fromId("gemini-4-argon"))
    assertEquals(GeminiModelOption.FLASH, GeminiModelOption.fromId(null))
    assertEquals(SubscriptionTier.PREMIUM, SubscriptionTier.fromId("premium"))
    assertEquals(SubscriptionTier.FREE, SubscriptionTier.fromId("other"))
  }

  @Test
  fun `modular video and music services return coming soon cleanly`() = runTest {
    val videoService = ComingSoonVideoGenerationService()
    val videoRes = videoService.submitGenerationRequest(
      VideoGenerationRequest(
        mode = VideoMode.CINEMATIC,
        prompt = "Sunset drone shot over Himalayas",
        hasReferenceImage = false,
        duration = VideoDurationOption.FIVE_MIN,
        quality = VideoQualityOption.UHD_4K,
        includeBackgroundMusic = true,
        includeVoiceDialogue = true,
      ),
    ) as FutureEngineResult.ComingSoon
    assertTrue(videoRes.message.contains("Coming Soon"))
    assertTrue(videoRes.configurationSummary.contains("Cinematic Video"))
    assertTrue(videoRes.configurationSummary.contains("5 Minutes"))
    assertTrue(videoRes.configurationSummary.contains("4K"))

    val musicService = ComingSoonMusicGenerationService()
    val musicRes = musicService.submitGenerationRequest(
      MusicGenerationRequest(
        inputMode = MusicInputMode.LYRICS_TO_SONG,
        promptOrLyrics = "Sample Bhojpuri folk verse",
        language = MusicLanguage.BHOJPURI,
        vocalStyle = MusicVocalStyle.FEMALE_VOICE,
        genreMood = MusicGenreMood.DEVOTIONAL_MUSIC,
        duration = MusicDurationOption.TEN_MIN,
      ),
    ) as FutureEngineResult.ComingSoon
    assertTrue(musicRes.message.contains("Coming Soon"))
    assertTrue(musicRes.configurationSummary.contains("Bhojpuri"))
    assertTrue(musicRes.configurationSummary.contains("Female Voice"))
    assertTrue(musicRes.configurationSummary.contains("10 Minutes"))
  }
}
