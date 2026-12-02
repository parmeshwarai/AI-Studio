package com.example.viewmodel

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAttachmentPayload
import com.example.ai.AiTurnHistory
import com.example.ai.FutureEngineResult
import com.example.ai.GeminiAiService
import com.example.ai.MusicGenerationRequest
import com.example.ai.MusicGenerationService
import com.example.ai.VideoGenerationRequest
import com.example.ai.VideoGenerationService
import com.example.data.AppRepository
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.AppConfig
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.ChatMessageRecord
import com.example.model.ChatThread
import com.example.model.GeminiModelOption
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ChatStreamState {
  data object Idle : ChatStreamState
  data object Loading : ChatStreamState
  data class Streaming(val partialText: String) : ChatStreamState
  data class Error(val message: String) : ChatStreamState
}

data class PendingAttachment(
  val type: String,
  val name: String,
  val bitmap: Bitmap? = null,
  val pdfBytes: ByteArray? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
  private val repository: AppRepository,
  private val geminiService: GeminiAiService,
  private val videoService: VideoGenerationService,
  private val musicService: MusicGenerationService,
  private val currentUserId: String,
  private val currentUserEmail: String,
  private val currentUserEmailVerified: Boolean,
  private val currentUserName: String,
  private val currentUserPhotoUrl: String,
) : ViewModel() {

  private companion object {
    const val TAG = "StudioViewModel"
    const val STOP_TIMEOUT = 5000L
    const val MAX_PDF_BYTES = 14 * 1024 * 1024
  }

  val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing profile", firestoreError ?: error)
      emit(null)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

  val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppConfig(id = "global"))

  val isAdmin: StateFlow<Boolean> = repository.observeIsAdminDoc(currentUserId)
    .map { hasDoc ->
      hasDoc || (currentUserEmailVerified && currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true))
    }
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(STOP_TIMEOUT),
      currentUserEmailVerified && currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true),
    )

  val chats: StateFlow<List<ChatThread>> = repository.observeChats(currentUserId)
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing chats", firestoreError ?: error)
      emit(emptyList())
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

  private val _activeChatId = MutableStateFlow<String?>(null)
  val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

  val activeMessages: StateFlow<List<ChatMessageRecord>> = _activeChatId
    .flatMapLatest { chatId ->
      if (chatId.isNullOrBlank()) {
        flowOf(emptyList())
      } else {
        repository.observeMessages(currentUserId, chatId)
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing messages", firestoreError ?: error)
            emit(emptyList())
          }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

  private val _chatStreamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
  val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

  private val _selectedFeature = MutableStateFlow(AiFeatureType.CHAT)
  val selectedFeature: StateFlow<AiFeatureType> = _selectedFeature.asStateFlow()

  private val _selectedLanguage = MutableStateFlow(AiLanguage.AUTO)
  val selectedLanguage: StateFlow<AiLanguage> = _selectedLanguage.asStateFlow()

  private val _selectedModel = MutableStateFlow(GeminiModelOption.FLASH)
  val selectedModel: StateFlow<GeminiModelOption> = _selectedModel.asStateFlow()

  private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
  val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

  private val _videoResult = MutableStateFlow<FutureEngineResult.ComingSoon?>(null)
  val videoResult: StateFlow<FutureEngineResult.ComingSoon?> = _videoResult.asStateFlow()

  private val _musicResult = MutableStateFlow<FutureEngineResult.ComingSoon?>(null)
  val musicResult: StateFlow<FutureEngineResult.ComingSoon?> = _musicResult.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private var generationJob: Job? = null
  private var preferencesSyncedOnce = false

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(
        userId = currentUserId,
        displayName = currentUserName,
        email = currentUserEmail,
        photoUrl = currentUserPhotoUrl,
      )
    }
    viewModelScope.launch {
      userProfile.collect { profile ->
        if (profile != null && !preferencesSyncedOnce) {
          preferencesSyncedOnce = true
          _selectedLanguage.value = AiLanguage.fromCode(profile.preferredLanguage)
          _selectedModel.value = GeminiModelOption.fromId(profile.preferredModel)
        }
      }
    }
  }

  fun clearToast() {
    _toastMessage.value = null
  }

  fun selectFeature(feature: AiFeatureType) {
    _selectedFeature.value = feature
  }

  fun selectLanguage(language: AiLanguage) {
    _selectedLanguage.value = language
  }

  fun selectModel(model: GeminiModelOption) {
    _selectedModel.value = model
  }

  fun startNewChat(feature: AiFeatureType = _selectedFeature.value) {
    generationJob?.cancel()
    _activeChatId.value = null
    _selectedFeature.value = feature
    _chatStreamState.value = ChatStreamState.Idle
    _pendingAttachment.value = null
  }

  fun openChat(chat: ChatThread) {
    generationJob?.cancel()
    _activeChatId.value = chat.id
    _selectedFeature.value = AiFeatureType.fromId(chat.mode)
    _selectedLanguage.value = AiLanguage.fromCode(chat.language)
    _chatStreamState.value = ChatStreamState.Idle
    _pendingAttachment.value = null
  }

  fun deleteChat(chatId: String) {
    viewModelScope.launch {
      val result = repository.deleteChat(currentUserId, chatId)
      if (result.isSuccess) {
        if (_activeChatId.value == chatId) {
          _activeChatId.value = null
          _chatStreamState.value = ChatStreamState.Idle
        }
        _toastMessage.value = "Chat deleted"
      } else {
        _toastMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not delete chat"
      }
    }
  }

  fun attachImageFromUri(uri: Uri, resolver: ContentResolver) {
    viewModelScope.launch {
      try {
        val result = withContext(Dispatchers.IO) {
          val fileName = queryFileName(resolver, uri) ?: "image.jpg"
          resolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream)
              ?: throw IllegalStateException("Unable to decode selected image.")
            val scaled = scaleBitmapIfNeeded(original, 1440)
            PendingAttachment(type = "image", name = fileName, bitmap = scaled)
          } ?: throw IllegalStateException("Unable to open image stream.")
        }
        _pendingAttachment.value = result
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Image attachment failed", e)
        _toastMessage.value = e.localizedMessage ?: "Failed to load image"
      }
    }
  }

  fun attachPdfFromUri(uri: Uri, resolver: ContentResolver) {
    viewModelScope.launch {
      try {
        val result = withContext(Dispatchers.IO) {
          val fileName = queryFileName(resolver, uri) ?: "document.pdf"
          resolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.isEmpty()) throw IllegalStateException("Selected PDF file is empty.")
            if (bytes.size > MAX_PDF_BYTES) {
              throw IllegalStateException("PDF exceeds 14 MB limit for inline Gemini analysis.")
            }
            PendingAttachment(type = "pdf", name = fileName, pdfBytes = bytes)
          } ?: throw IllegalStateException("Unable to open PDF document.")
        }
        _pendingAttachment.value = result
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "PDF attachment failed", e)
        _toastMessage.value = e.localizedMessage ?: "Failed to read PDF"
      }
    }
  }

  fun clearAttachment() {
    _pendingAttachment.value = null
  }

  fun sendMessage(rawPrompt: String) {
    val trimmed = rawPrompt.trim()
    val attachment = _pendingAttachment.value
    if (trimmed.isEmpty() && attachment == null) return

    val profile = userProfile.value
    if (profile?.banned == true) {
      _chatStreamState.value = ChatStreamState.Error(
        "Your account has been suspended by an administrator. Contact support for assistance.",
      )
      return
    }

    val config = appConfig.value
    val feature = _selectedFeature.value
    if (!config.isFeatureEnabled(feature)) {
      _chatStreamState.value = ChatStreamState.Error(
        "${feature.title} is currently disabled by the administrator.",
      )
      return
    }

    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val usedToday = if (profile?.lastUsageDay == today) profile.dailyRequestsUsed else 0L
    val limit = config.limitForPlan(profile?.planId ?: "free")
    if (usedToday >= limit) {
      _chatStreamState.value = ChatStreamState.Error(
        "Daily request limit ($usedToday/$limit) reached for your plan. Upgrade or wait until tomorrow.",
      )
      return
    }

    val language = _selectedLanguage.value
    val modelOption = _selectedModel.value
    val priorMessages = activeMessages.value

    generationJob?.cancel()
    generationJob = viewModelScope.launch {
      _chatStreamState.value = ChatStreamState.Loading
      _pendingAttachment.value = null

      try {
        val chatId = _activeChatId.value ?: run {
          val initialTitle = trimmed.ifBlank { attachment?.name ?: feature.title }.take(60)
          val created = repository.createChat(currentUserId, initialTitle, feature, language)
          val id = created.getOrElse { throw it }
          _activeChatId.value = id
          id
        }

        val effectiveUserText = trimmed.ifBlank {
          when (attachment?.type) {
            "pdf" -> "Analyze and summarize this PDF document: ${attachment.name}"
            "image" -> "Analyze this image and describe key details: ${attachment.name}"
            else -> "Hello"
          }
        }

        repository.addMessageAndTouchChat(
          userId = currentUserId,
          chatId = chatId,
          role = "user",
          content = effectiveUserText,
          attachmentType = attachment?.type ?: "none",
          attachmentName = attachment?.name ?: "",
          modelUsed = "",
          newTitleIfFirst = if (priorMessages.isEmpty()) effectiveUserText.take(60) else null,
          currentMessageCount = priorMessages.size.toLong(),
        ).getOrElse { throw it }

        val history = priorMessages.map { AiTurnHistory(it.role, it.content) }
        val payload = attachment?.let {
          AiAttachmentPayload(bitmap = it.bitmap, pdfBytes = it.pdfBytes, fileName = it.name)
        }

        var finalResponse = ""
        geminiService.streamResponse(
          prompt = effectiveUserText,
          feature = feature,
          language = language,
          modelOption = modelOption,
          history = history,
          attachment = payload,
        ).collect { accumulated ->
          finalResponse = accumulated
          _chatStreamState.value = ChatStreamState.Streaming(accumulated)
        }

        repository.addMessageAndTouchChat(
          userId = currentUserId,
          chatId = chatId,
          role = "model",
          content = finalResponse,
          attachmentType = "none",
          attachmentName = "",
          modelUsed = modelOption.modelId,
          currentMessageCount = (priorMessages.size + 1).toLong(),
        ).getOrElse { throw it }

        repository.incrementUserUsage(currentUserId, profile)
        repository.logUsage(
          userId = currentUserId,
          userEmail = currentUserEmail,
          feature = feature.title,
          modelName = modelOption.modelId,
          language = language.code,
          success = true,
        )
        _chatStreamState.value = ChatStreamState.Idle
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini request timed out", e)
        val msg = "AI response timed out after 60 seconds. Please try again."
        _chatStreamState.value = ChatStreamState.Error(msg)
        repository.logError(currentUserId, feature.title, "TIMEOUT", msg)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini generation failed", e)
        val msg = e.localizedMessage ?: "Failed to generate AI response."
        _chatStreamState.value = ChatStreamState.Error(msg)
        repository.logUsage(
          userId = currentUserId,
          userEmail = currentUserEmail,
          feature = feature.title,
          modelName = modelOption.modelId,
          language = language.code,
          success = false,
        )
        repository.logError(currentUserId, feature.title, e.javaClass.simpleName, msg)
      }
    }
  }

  fun regenerateLastResponse() {
    val chatId = _activeChatId.value ?: return
    val messages = activeMessages.value
    val lastUserIndex = messages.indexOfLast { it.role == "user" }
    if (lastUserIndex == -1) return

    val lastUserMessage = messages[lastUserIndex]
    val lastModelMessage = messages.drop(lastUserIndex + 1).lastOrNull { it.role == "model" }
    val historyBeforePrompt = messages.take(lastUserIndex).map { AiTurnHistory(it.role, it.content) }

    val feature = _selectedFeature.value
    val language = _selectedLanguage.value
    val modelOption = _selectedModel.value
    val profile = userProfile.value

    generationJob?.cancel()
    generationJob = viewModelScope.launch {
      _chatStreamState.value = ChatStreamState.Loading
      try {
        var finalResponse = ""
        geminiService.streamResponse(
          prompt = lastUserMessage.content,
          feature = feature,
          language = language,
          modelOption = modelOption,
          history = historyBeforePrompt,
          attachment = null,
        ).collect { accumulated ->
          finalResponse = accumulated
          _chatStreamState.value = ChatStreamState.Streaming(accumulated)
        }

        if (lastModelMessage != null) {
          repository.updateModelMessage(
            userId = currentUserId,
            chatId = chatId,
            messageId = lastModelMessage.id,
            newContent = finalResponse,
            modelUsed = modelOption.modelId,
          ).getOrElse { throw it }
        } else {
          repository.addMessageAndTouchChat(
            userId = currentUserId,
            chatId = chatId,
            role = "model",
            content = finalResponse,
            modelUsed = modelOption.modelId,
            currentMessageCount = messages.size.toLong(),
          ).getOrElse { throw it }
        }

        repository.incrementUserUsage(currentUserId, profile)
        repository.logUsage(
          userId = currentUserId,
          userEmail = currentUserEmail,
          feature = "${feature.title} (Regen)",
          modelName = modelOption.modelId,
          language = language.code,
          success = true,
        )
        _chatStreamState.value = ChatStreamState.Idle
      } catch (e: TimeoutCancellationException) {
        val msg = "Regeneration timed out after 60 seconds."
        _chatStreamState.value = ChatStreamState.Error(msg)
        repository.logError(currentUserId, feature.title, "TIMEOUT", msg)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Regenerate failed", e)
        val msg = e.localizedMessage ?: "Failed to regenerate response."
        _chatStreamState.value = ChatStreamState.Error(msg)
        repository.logError(currentUserId, feature.title, e.javaClass.simpleName, msg)
      }
    }
  }

  fun dismissError() {
    if (_chatStreamState.value is ChatStreamState.Error) {
      _chatStreamState.value = ChatStreamState.Idle
    }
  }

  fun updateProfile(
    displayName: String,
    photoUrl: String,
    preferredLanguage: AiLanguage,
    preferredModel: GeminiModelOption,
  ) {
    viewModelScope.launch {
      val res = repository.updateUserProfile(
        userId = currentUserId,
        displayName = displayName,
        photoUrl = photoUrl,
        preferredLanguage = preferredLanguage,
        preferredModel = preferredModel,
      )
      if (res.isSuccess) {
        _selectedLanguage.value = preferredLanguage
        _selectedModel.value = preferredModel
        _toastMessage.value = "Account settings saved"
      } else {
        _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings"
      }
    }
  }

  fun submitVideoPreset(request: VideoGenerationRequest) {
    viewModelScope.launch {
      when (val result = videoService.submitGenerationRequest(request)) {
        is FutureEngineResult.ComingSoon -> _videoResult.value = result
      }
    }
  }

  fun dismissVideoResult() {
    _videoResult.value = null
  }

  fun submitMusicPreset(request: MusicGenerationRequest) {
    viewModelScope.launch {
      when (val result = musicService.submitGenerationRequest(request)) {
        is FutureEngineResult.ComingSoon -> _musicResult.value = result
      }
    }
  }

  fun dismissMusicResult() {
    _musicResult.value = null
  }

  private fun queryFileName(resolver: ContentResolver, uri: Uri): String? {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) return cursor.getString(idx)
      }
    }
    return uri.lastPathSegment
  }

  private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}
