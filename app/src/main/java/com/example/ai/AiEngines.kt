package com.example.ai

import android.graphics.Bitmap
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.GeminiModelOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class AiTurnHistory(
  val role: String,
  val text: String,
)

data class AiAttachmentPayload(
  val bitmap: Bitmap? = null,
  val pdfBytes: ByteArray? = null,
  val fileName: String = "",
)

/**
 * Modular integration point #1: Gemini AI Engine.
 */
interface GeminiAiService {
  fun streamResponse(
    prompt: String,
    feature: AiFeatureType,
    language: AiLanguage,
    modelOption: GeminiModelOption,
    history: List<AiTurnHistory>,
    attachment: AiAttachmentPayload? = null,
  ): Flow<String>
}

class FirebaseGeminiAiService : GeminiAiService {
  private val modelCache = mutableMapOf<String, GenerativeModel>()

  private fun getOrCreateModel(
    modelOption: GeminiModelOption,
    systemInstructionText: String,
  ): GenerativeModel {
    val cacheKey = "${modelOption.modelId}::${systemInstructionText.hashCode()}"
    return modelCache.getOrPut(cacheKey) {
      Firebase.ai.generativeModel(
        modelName = modelOption.modelId,
        generationConfig = generationConfig {
          temperature = 0.7f
        },
        systemInstruction = content {
          text(systemInstructionText)
        },
      )
    }
  }

  override fun streamResponse(
    prompt: String,
    feature: AiFeatureType,
    language: AiLanguage,
    modelOption: GeminiModelOption,
    history: List<AiTurnHistory>,
    attachment: AiAttachmentPayload?,
  ): Flow<String> = flow {
    val fullSystemInstruction = buildString {
      append(feature.systemInstruction)
      append("\nLanguage rule: ")
      append(language.systemDirective)
      append("\nBe accurate, clear, and well-structured.")
    }

    val model = getOrCreateModel(modelOption, fullSystemInstruction)

    val userContent: Content = content("user") {
      if (attachment?.bitmap != null) {
        image(attachment.bitmap)
      }
      if (attachment?.pdfBytes != null) {
        inlineData(attachment.pdfBytes, "application/pdf")
      }
      val effectivePrompt = prompt.ifBlank {
        when {
          attachment?.pdfBytes != null -> "Analyze this PDF document and provide a clear summary and key insights."
          attachment?.bitmap != null -> "Analyze this image thoroughly and describe what you see."
          else -> "Hello"
        }
      }
      text(effectivePrompt)
    }

    val sdkHistory = history.takeLast(14).map { turn ->
      content(if (turn.role == "model") "model" else "user") {
        text(turn.text)
      }
    }

    val accumulated = StringBuilder()
    withTimeout(60_000L) {
      val stream = if (sdkHistory.isNotEmpty() && attachment?.bitmap == null && attachment?.pdfBytes == null) {
        val chat = model.startChat(history = sdkHistory)
        chat.sendMessageStream(userContent)
      } else if (sdkHistory.isNotEmpty()) {
        val chat = model.startChat(history = sdkHistory)
        chat.sendMessageStream(userContent)
      } else {
        model.generateContentStream(userContent)
      }

      stream.collect { chunk ->
        val delta = chunk.text.orEmpty()
        if (delta.isNotEmpty()) {
          accumulated.append(delta)
          emit(accumulated.toString())
        }
      }
    }

    if (accumulated.isBlank()) {
      throw IllegalStateException("Gemini returned an empty response. Please try rephrasing your prompt.")
    }
  }
}

// =========================================================================
// Modular integration point #2: Future Video Generation Engine
// =========================================================================

enum class VideoMode(val label: String, val description: String) {
  TEXT_TO_VIDEO("Text to Video", "Generate video scenes directly from text prompts"),
  IMAGE_TO_VIDEO("Image to Video", "Animate a reference image with camera motion"),
  TEXT_IMAGE_TO_VIDEO("Text + Image to Video", "Combine a visual reference and script prompt"),
  AI_VIDEO_EDITING("AI Video Editing", "Style transfer, object edits, and scene polish"),
  CINEMATIC("Cinematic Video", "Film-grade lighting, depth of field & color"),
  ANIMATED("Animated Video", "Stylized 2D/3D animation and motion graphics"),
  REALISTIC("Realistic Video", "Photorealistic live-action synthesis"),
  VIDEO_EXTENSION("Video Extension", "Extend an existing clip seamlessly"),
}

enum class VideoDurationOption(val label: String, val minutes: Int) {
  ONE_MIN("1 Minute", 1),
  TWO_MIN("2 Minutes", 2),
  FIVE_MIN("5 Minutes", 5),
  TEN_MIN("10 Minutes", 10),
  TWENTY_MIN("20 Minutes", 20),
}

enum class VideoQualityOption(val label: String, val resolutionTag: String) {
  STANDARD("Standard", "480p"),
  HD("HD", "720p"),
  FULL_HD("Full HD", "1080p"),
  UHD_4K("4K", "2160p"),
}

data class VideoGenerationRequest(
  val mode: VideoMode,
  val prompt: String,
  val hasReferenceImage: Boolean,
  val duration: VideoDurationOption,
  val quality: VideoQualityOption,
  val includeBackgroundMusic: Boolean,
  val includeVoiceDialogue: Boolean,
)

sealed interface FutureEngineResult {
  data class ComingSoon(
    val engineName: String,
    val message: String,
    val configurationSummary: String,
  ) : FutureEngineResult
}

interface VideoGenerationService {
  suspend fun submitGenerationRequest(request: VideoGenerationRequest): FutureEngineResult
}

class ComingSoonVideoGenerationService : VideoGenerationService {
  override suspend fun submitGenerationRequest(request: VideoGenerationRequest): FutureEngineResult {
    return FutureEngineResult.ComingSoon(
      engineName = "AI Video Studio Engine",
      message = "Coming Soon: External Video Generation API is not yet connected. Your preset is modularly ready once the Video API adapter is plugged in.",
      configurationSummary = "${request.mode.label} • ${request.duration.label} • ${request.quality.label} (${request.quality.resolutionTag})" +
        (if (request.includeBackgroundMusic) " • BG Music" else "") +
        (if (request.includeVoiceDialogue) " • Voice & Dialogue" else ""),
    )
  }
}

// =========================================================================
// Modular integration point #3: Future Music Generation Engine
// =========================================================================

enum class MusicInputMode(val label: String) {
  TEXT_TO_MUSIC("Text to Music"),
  LYRICS_TO_SONG("Lyrics to Song"),
}

enum class MusicLanguage(val label: String) {
  HINDI("Hindi"),
  BHOJPURI("Bhojpuri"),
  ENGLISH("English"),
}

enum class MusicVocalStyle(val label: String) {
  MALE_VOICE("Male Voice"),
  FEMALE_VOICE("Female Voice"),
  INSTRUMENTAL("Instrumental Only"),
}

enum class MusicGenreMood(val label: String) {
  DJ_MUSIC("DJ Music"),
  REMIX_MUSIC("Remix Music"),
  SAD_MUSIC("Sad Music"),
  ROMANTIC_MUSIC("Romantic Music"),
  DEVOTIONAL_MUSIC("Devotional Music"),
  PARTY_MUSIC("Party Music"),
  INSTRUMENTAL_MUSIC("Instrumental Music"),
  BACKGROUND_MUSIC("Background Music"),
}

enum class MusicDurationOption(val label: String, val minutes: Int) {
  FIVE_MIN("5 Minutes", 5),
  TEN_MIN("10 Minutes", 10),
}

data class MusicGenerationRequest(
  val inputMode: MusicInputMode,
  val promptOrLyrics: String,
  val language: MusicLanguage,
  val vocalStyle: MusicVocalStyle,
  val genreMood: MusicGenreMood,
  val duration: MusicDurationOption,
)

interface MusicGenerationService {
  suspend fun submitGenerationRequest(request: MusicGenerationRequest): FutureEngineResult
}

class ComingSoonMusicGenerationService : MusicGenerationService {
  override suspend fun submitGenerationRequest(request: MusicGenerationRequest): FutureEngineResult {
    return FutureEngineResult.ComingSoon(
      engineName = "AI Music Studio Engine",
      message = "Coming Soon: External Music Generation API is not yet connected. No fake audio is generated; connect your Music API adapter to activate.",
      configurationSummary = "${request.inputMode.label} • ${request.language.label} • ${request.genreMood.label} • ${request.vocalStyle.label} • ${request.duration.label}",
    )
  }
}
