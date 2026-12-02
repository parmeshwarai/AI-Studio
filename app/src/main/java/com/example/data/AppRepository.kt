package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.AppConfig
import com.example.model.ChatMessageRecord
import com.example.model.ChatThread
import com.example.model.ErrorLog
import com.example.model.GeminiModelOption
import com.example.model.SubscriptionTier
import com.example.model.UsageLog
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  // =========================================================
  // User Profile & Preferences
  // =========================================================

  fun observeUserProfile(userId: String): Flow<UserProfile?> =
    db.collection("users").document(userId)
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
          null
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exceptionToLog, OperationType.GET, "users/$userId")
        }
        throw error
      }

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String,
    photoUrl: String,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed." }
      val docRef = db.collection("users").document(userId)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val safeName = displayName.trim().ifBlank { "Studio User" }.take(80)
        val payload = mapOf(
          "userId" to userId,
          "displayName" to safeName,
          "email" to email.take(120),
          "photoUrl" to photoUrl.take(2000),
          "preferredLanguage" to AiLanguage.AUTO.code,
          "preferredModel" to GeminiModelOption.FLASH.modelId,
          "planId" to SubscriptionTier.FREE.id,
          "banned" to false,
          "dailyRequestsUsed" to 0L,
          "lastUsageDay" to todayKey(),
          "totalRequests" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    userId: String,
    displayName: String,
    photoUrl: String,
    preferredLanguage: AiLanguage,
    preferredModel: GeminiModelOption,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Cross-user profile write blocked." }
      val safeName = displayName.trim().ifBlank { "Studio User" }.take(80)
      val payload = mapOf(
        "displayName" to safeName,
        "photoUrl" to photoUrl.take(2000),
        "preferredLanguage" to preferredLanguage.code,
        "preferredModel" to preferredModel.modelId,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("users").document(userId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun incrementUserUsage(userId: String, currentProfile: UserProfile?): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Cross-user usage write blocked." }
      val today = todayKey()
      val isSameDay = currentProfile?.lastUsageDay == today
      val nextDaily = if (isSameDay) (currentProfile?.dailyRequestsUsed ?: 0L) + 1L else 1L
      val nextTotal = (currentProfile?.totalRequests ?: 0L) + 1L
      db.collection("users").document(userId).update(
        mapOf(
          "dailyRequestsUsed" to nextDaily,
          "lastUsageDay" to today,
          "totalRequests" to nextTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // =========================================================
  // Chats & Conversation Memory
  // =========================================================

  fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$userId/chats"
    emitAll(
      db.collection("users").document(userId).collection("chats")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessageRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$userId/chats/$chatId/messages"
    emitAll(
      db.collection("users").document(userId)
        .collection("chats").document(chatId)
        .collection("messages")
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .snapshots()
        .map { snap ->
          snap.toObjects(ChatMessageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  suspend fun createChat(
    userId: String,
    title: String,
    mode: AiFeatureType,
    language: AiLanguage,
  ): Result<String> {
    val path = "users/$userId/chats"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val docRef = db.collection("users").document(userId).collection("chats").document()
      val payload = mapOf(
        "userId" to userId,
        "title" to title.trim().ifBlank { "New Chat" }.take(120),
        "mode" to mode.id,
        "language" to language.code,
        "lastMessagePreview" to "",
        "messageCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun addMessageAndTouchChat(
    userId: String,
    chatId: String,
    role: String,
    content: String,
    attachmentType: String = "none",
    attachmentName: String = "",
    modelUsed: String = "",
    newTitleIfFirst: String? = null,
    currentMessageCount: Long = 0L,
  ): Result<String> {
    val msgPath = "users/$userId/chats/$chatId/messages"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val chatRef = db.collection("users").document(userId).collection("chats").document(chatId)
      val msgRef = chatRef.collection("messages").document()
      val clippedContent = content.take(39_000)

      val msgPayload = mapOf(
        "userId" to userId,
        "chatId" to chatId,
        "role" to role,
        "content" to clippedContent,
        "attachmentType" to attachmentType,
        "attachmentName" to attachmentName.take(120),
        "modelUsed" to modelUsed.take(60),
        "createdAt" to FieldValue.serverTimestamp(),
      )

      val chatUpdates = mutableMapOf<String, Any>(
        "lastMessagePreview" to clippedContent.replace("\n", " ").take(200),
        "messageCount" to (currentMessageCount + 1L),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!newTitleIfFirst.isNullOrBlank()) {
        chatUpdates["title"] = newTitleIfFirst.trim().take(120)
      }

      db.runBatch { batch ->
        batch.set(msgRef, msgPayload)
        batch.update(chatRef, chatUpdates)
      }.await()

      Result.success(msgRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, msgPath)
      Result.failure(e)
    }
  }

  suspend fun updateModelMessage(
    userId: String,
    chatId: String,
    messageId: String,
    newContent: String,
    modelUsed: String,
  ): Result<Unit> {
    val path = "users/$userId/chats/$chatId/messages/$messageId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val chatRef = db.collection("users").document(userId).collection("chats").document(chatId)
      val msgRef = chatRef.collection("messages").document(messageId)
      val clipped = newContent.take(39_000)
      db.runBatch { batch ->
        batch.update(
          msgRef,
          mapOf(
            "content" to clipped,
            "modelUsed" to modelUsed.take(60),
          ),
        )
        batch.update(
          chatRef,
          mapOf(
            "lastMessagePreview" to clipped.replace("\n", " ").take(200),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
    val path = "users/$userId/chats/$chatId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val chatRef = db.collection("users").document(userId).collection("chats").document(chatId)
      val messagesSnap = chatRef.collection("messages").get().await()
      val batch = db.batch()
      messagesSnap.documents.forEach { batch.delete(it.reference) }
      batch.delete(chatRef)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // =========================================================
  // Global Config & Telemetry
  // =========================================================

  fun observeAppConfig(): Flow<AppConfig> =
    db.collection("app_config").document("global")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig(id = "global")
        } else {
          AppConfig(id = "global")
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
          handleFirestoreError(exceptionToLog, OperationType.GET, "app_config/global")
        }
        emit(AppConfig(id = "global"))
      }

  suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
    val path = "app_config/global"
    return try {
      requireUserId()
      val payload = mapOf(
        "freePriceLabel" to config.freePriceLabel.trim().ifBlank { "$0 / mo" }.take(40),
        "freeDailyLimit" to config.freeDailyLimit.coerceIn(1L, 100_000L),
        "basicPriceLabel" to config.basicPriceLabel.trim().ifBlank { "$4.99 / mo" }.take(40),
        "basicDailyLimit" to config.basicDailyLimit.coerceIn(1L, 100_000L),
        "proPriceLabel" to config.proPriceLabel.trim().ifBlank { "$14.99 / mo" }.take(40),
        "proDailyLimit" to config.proDailyLimit.coerceIn(1L, 100_000L),
        "premiumPriceLabel" to config.premiumPriceLabel.trim().ifBlank { "$29.99 / mo" }.take(40),
        "premiumDailyLimit" to config.premiumDailyLimit.coerceIn(1L, 100_000L),
        "paymentsEnabled" to config.paymentsEnabled,
        "chatEnabled" to config.chatEnabled,
        "writingEnabled" to config.writingEnabled,
        "codingEnabled" to config.codingEnabled,
        "studyEnabled" to config.studyEnabled,
        "imageAnalysisEnabled" to config.imageAnalysisEnabled,
        "pdfReaderEnabled" to config.pdfReaderEnabled,
        "researchEnabled" to config.researchEnabled,
        "mathEnabled" to config.mathEnabled,
        "translateEnabled" to config.translateEnabled,
        "videoComingSoonVisible" to config.videoComingSoonVisible,
        "musicComingSoonVisible" to config.musicComingSoonVisible,
        "videoBannerMessage" to config.videoBannerMessage.take(240),
        "musicBannerMessage" to config.musicBannerMessage.take(240),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("app_config").document("global").set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun logUsage(
    userId: String,
    userEmail: String,
    feature: String,
    modelName: String,
    language: String,
    success: Boolean,
  ): Result<Unit> {
    val path = "usage_logs"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val payload = mapOf(
        "userId" to userId,
        "userEmail" to userEmail.take(120),
        "feature" to feature.ifBlank { "AI Chat" }.take(50),
        "modelName" to modelName.ifBlank { "gemini-3.8-flash" }.take(60),
        "language" to language.ifBlank { "Auto" }.take(30),
        "success" to success,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("usage_logs").document().set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun logError(
    userId: String,
    feature: String,
    errorCode: String,
    message: String,
  ): Result<Unit> {
    val path = "error_logs"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val payload = mapOf(
        "userId" to userId,
        "feature" to feature.ifBlank { "AI Studio" }.take(50),
        "errorCode" to errorCode.ifBlank { "AI_ERROR" }.take(60),
        "message" to message.ifBlank { "Unknown error" }.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("error_logs").document().set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  // =========================================================
  // Admin Operations
  // =========================================================

  fun observeIsAdminDoc(userId: String): Flow<Boolean> =
    db.collection("admins").document(userId)
      .snapshots()
      .map { it.exists() }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(false)
      }

  fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
    db.collection("users")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap ->
        snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null) {
          handleFirestoreError(firestoreError, OperationType.LIST, "users")
        }
        throw error
      }

  fun observeUsageLogsForAdmin(): Flow<List<UsageLog>> =
    db.collection("usage_logs")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(UsageLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null) {
          handleFirestoreError(firestoreError, OperationType.LIST, "usage_logs")
        }
        throw error
      }

  fun observeErrorLogsForAdmin(): Flow<List<ErrorLog>> =
    db.collection("error_logs")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(100)
      .snapshots()
      .map { snap ->
        snap.toObjects(ErrorLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null) {
          handleFirestoreError(firestoreError, OperationType.LIST, "error_logs")
        }
        throw error
      }

  suspend fun adminUpdateUser(
    targetUserId: String,
    banned: Boolean,
    planId: String,
  ): Result<Unit> {
    val path = "users/$targetUserId"
    return try {
      requireUserId()
      db.collection("users").document(targetUserId).update(
        mapOf(
          "banned" to banned,
          "planId" to planId,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
