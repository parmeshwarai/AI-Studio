package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "cchotumarapo@gmail.com"

enum class AiLanguage(val code: String, val displayLabel: String, val systemDirective: String) {
  AUTO("Auto", "Auto Detect", "Respond naturally in the same language the user writes in (English, Hindi, Bhojpuri, or Hinglish)."),
  ENGLISH("English", "English", "Respond clearly in English."),
  HINDI("Hindi", "हिन्दी (Hindi)", "Respond in natural, accurate Hindi (Devanagari script) unless code or technical identifiers are required."),
  BHOJPURI("Bhojpuri", "भोजपुरी (Bhojpuri)", "Respond warmly and accurately in Bhojpuri language (Devanagari script or user's script), keeping technical terms clear."),
  ;

  companion object {
    fun fromCode(raw: String?): AiLanguage =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AUTO
  }
}

enum class GeminiModelOption(
  val modelId: String,
  val label: String,
  val subtitle: String,
) {
  FLASH("gemini-3.8-flash", "Gemini 3.8 Flash", "Fast multimodal flagship (Default)"),
  FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra-fast everyday tasks"),
  ARGON("gemini-4-argon", "Gemini 4 Argon", "Deep reasoning, math & advanced coding"),
  ;

  companion object {
    fun fromId(raw: String?): GeminiModelOption =
      entries.firstOrNull { it.modelId == raw } ?: FLASH
  }
}

enum class AiFeatureType(
  val id: String,
  val title: String,
  val subtitle: String,
  val promptHint: String,
  val systemInstruction: String,
  val supportsImage: Boolean = false,
  val supportsPdf: Boolean = false,
) {
  CHAT(
    id = "chat",
    title = "AI Chat",
    subtitle = "Multimodal assistant & general knowledge",
    promptHint = "Ask anything, upload an image or PDF, or use voice...",
    systemInstruction = "You are AI Studio Pro, a knowledgeable, accurate, and helpful multimodal AI assistant covering general knowledge, reasoning, and everyday problem solving.",
    supportsImage = true,
    supportsPdf = true,
  ),
  WRITING(
    id = "writing",
    title = "AI Writing",
    subtitle = "Essays, emails, creative stories & scripts",
    promptHint = "Describe what you want to write (article, email, poem, story)...",
    systemInstruction = "You are an expert writer and creative editor. Produce polished, engaging, well-structured writing tailored to the user's requested tone, format, and creative style.",
  ),
  CODING(
    id = "coding",
    title = "AI Coding",
    subtitle = "Code generation, debugging & architecture",
    promptHint = "Paste code to debug or describe what you want to build...",
    systemInstruction = "You are a senior principal software engineer. Write clean, idiomatic, production-ready code with clear explanations, edge-case handling, and fenced markdown code blocks.",
    supportsImage = true,
  ),
  STUDY(
    id = "study",
    title = "AI Study",
    subtitle = "Concept breakdowns, math & exam prep",
    promptHint = "Enter a topic, homework problem, or math equation...",
    systemInstruction = "You are a patient tutor and mathematics/STEM mentor. Break down concepts step by step, show full mathematical derivations clearly, and include practice questions when helpful.",
    supportsImage = true,
    supportsPdf = true,
  ),
  IMAGE_UNDERSTANDING(
    id = "image",
    title = "Image AI",
    subtitle = "Visual Q&A, OCR & scene analysis",
    promptHint = "Select an image and ask any question about it...",
    systemInstruction = "You are a precision visual analyst. Examine uploaded images thoroughly, answer visual questions accurately, extract visible text when needed, and describe key details clearly.",
    supportsImage = true,
  ),
  PDF_READER(
    id = "pdf",
    title = "PDF Reader",
    subtitle = "Document analysis, insights & Q&A",
    promptHint = "Upload a PDF document and ask to summarize or analyze it...",
    systemInstruction = "You are an expert document analyst. Read attached PDF documents carefully, extract structured insights, key figures, action items, and answer document questions accurately.",
    supportsPdf = true,
  ),
  RESEARCH(
    id = "research",
    title = "AI Research",
    subtitle = "Deep synthesis, comparisons & briefs",
    promptHint = "Enter a research topic, comparison, or analytical question...",
    systemInstruction = "You are a thorough research analyst. Deliver structured research briefs with executive summaries, comparative tables or bullet breakdowns, pros/cons, and clear conclusions.",
    supportsPdf = true,
  ),
  SUMMARIZE(
    id = "summarize",
    title = "Summarizer",
    subtitle = "Concise bullets & executive digests",
    promptHint = "Paste long text or attach a PDF to summarize...",
    systemInstruction = "You are a concise summarization specialist. Distill long texts or documents into TL;DR takeaways, structured bullet points, and key action items without losing critical meaning.",
    supportsPdf = true,
  ),
  TRANSLATE(
    id = "translate",
    title = "Translator",
    subtitle = "English, Hindi, Bhojpuri & global languages",
    promptHint = "Enter text to translate and specify target language...",
    systemInstruction = "You are an expert multilingual translator fluent in English, Hindi, Bhojpuri, and world languages. Provide natural, culturally accurate translations preserving tone and nuance.",
  ),
  MATH(
    id = "math",
    title = "Math Solver",
    subtitle = "Step-by-step algebra, calculus & logic",
    promptHint = "Type a math problem or upload a photo of an equation...",
    systemInstruction = "You are a mathematics professor. Solve mathematical problems step by step, verify intermediate steps, and state the final answer clearly.",
    supportsImage = true,
  ),
  ;

  companion object {
    fun fromId(id: String?): AiFeatureType =
      entries.firstOrNull { it.id == id } ?: CHAT
  }
}

enum class SubscriptionTier(
  val id: String,
  val title: String,
  val badge: String,
  val highlights: List<String>,
) {
  FREE(
    id = "free",
    title = "Free Plan",
    badge = "Starter",
    highlights = listOf(
      "Gemini 3.8 Flash access",
      "Chat, Writing, Study & Translation",
      "Image & PDF upload support",
    ),
  ),
  BASIC(
    id = "basic",
    title = "Basic Plan",
    badge = "Essential",
    highlights = listOf(
      "Expanded daily AI request limit",
      "Priority Flash & Flash-Lite models",
      "Full synced conversation memory",
    ),
  ),
  PRO(
    id = "pro",
    title = "Pro Plan",
    badge = "Popular",
    highlights = listOf(
      "High daily quota for heavy coding & research",
      "Gemini 4 Argon deep reasoning access",
      "Priority multimodal PDF & image analysis",
    ),
  ),
  PREMIUM(
    id = "premium",
    title = "Premium Plan",
    badge = "Max Studio",
    highlights = listOf(
      "Maximum daily studio request limit",
      "All Gemini models + priority access",
      "Early access when Video & Music APIs launch",
    ),
  ),
  ;

  companion object {
    fun fromId(id: String?): SubscriptionTier =
      entries.firstOrNull { it.id == id } ?: FREE
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Studio User",
  val email: String = "",
  val photoUrl: String = "",
  val preferredLanguage: String = AiLanguage.AUTO.code,
  val preferredModel: String = GeminiModelOption.FLASH.modelId,
  val planId: String = SubscriptionTier.FREE.id,
  val banned: Boolean = false,
  val dailyRequestsUsed: Long = 0L,
  val lastUsageDay: String = "",
  val totalRequests: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "New Conversation",
  val mode: String = AiFeatureType.CHAT.id,
  val language: String = AiLanguage.AUTO.code,
  val lastMessagePreview: String = "",
  val messageCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val chatId: String = "",
  val role: String = "user",
  val content: String = "",
  val attachmentType: String = "none",
  val attachmentName: String = "",
  val modelUsed: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
  @DocumentId val id: String = "",
  val freePriceLabel: String = "$0 / mo",
  val freeDailyLimit: Long = 25L,
  val basicPriceLabel: String = "$4.99 / mo",
  val basicDailyLimit: Long = 100L,
  val proPriceLabel: String = "$14.99 / mo",
  val proDailyLimit: Long = 500L,
  val premiumPriceLabel: String = "$29.99 / mo",
  val premiumDailyLimit: Long = 2500L,
  val paymentsEnabled: Boolean = false,
  val chatEnabled: Boolean = true,
  val writingEnabled: Boolean = true,
  val codingEnabled: Boolean = true,
  val studyEnabled: Boolean = true,
  val imageAnalysisEnabled: Boolean = true,
  val pdfReaderEnabled: Boolean = true,
  val researchEnabled: Boolean = true,
  val mathEnabled: Boolean = true,
  val translateEnabled: Boolean = true,
  val videoComingSoonVisible: Boolean = true,
  val musicComingSoonVisible: Boolean = true,
  val videoBannerMessage: String = "Coming Soon — Video Generation API integration pending",
  val musicBannerMessage: String = "Coming Soon — Music Generation API integration pending",
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun limitForPlan(planId: String): Long = when (planId) {
    SubscriptionTier.BASIC.id -> basicDailyLimit
    SubscriptionTier.PRO.id -> proDailyLimit
    SubscriptionTier.PREMIUM.id -> premiumDailyLimit
    else -> freeDailyLimit
  }

  fun priceForPlan(planId: String): String = when (planId) {
    SubscriptionTier.BASIC.id -> basicPriceLabel
    SubscriptionTier.PRO.id -> proPriceLabel
    SubscriptionTier.PREMIUM.id -> premiumPriceLabel
    else -> freePriceLabel
  }

  fun isFeatureEnabled(feature: AiFeatureType): Boolean = when (feature) {
    AiFeatureType.CHAT -> chatEnabled
    AiFeatureType.WRITING -> writingEnabled
    AiFeatureType.CODING -> codingEnabled
    AiFeatureType.STUDY -> studyEnabled
    AiFeatureType.IMAGE_UNDERSTANDING -> imageAnalysisEnabled
    AiFeatureType.PDF_READER -> pdfReaderEnabled
    AiFeatureType.RESEARCH -> researchEnabled
    AiFeatureType.MATH -> mathEnabled
    AiFeatureType.TRANSLATE -> translateEnabled
    AiFeatureType.SUMMARIZE -> chatEnabled
  }
}

@Keep
@IgnoreExtraProperties
data class UsageLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val feature: String = "",
  val modelName: String = "",
  val language: String = "",
  val success: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ErrorLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val feature: String = "",
  val errorCode: String = "",
  val message: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
