package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.model.AppConfig
import com.example.model.ErrorLog
import com.example.model.UsageLog
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminUiState<out T> {
  data object Loading : AdminUiState<Nothing>
  data class Success<T>(val data: T) : AdminUiState<T>
  data class Error(val message: String) : AdminUiState<Nothing>
}

class AdminViewModel(
  private val repository: AppRepository,
) : ViewModel() {

  private companion object {
    const val TAG = "AdminViewModel"
    const val STOP_TIMEOUT = 5000L
  }

  val usersState: StateFlow<AdminUiState<List<UserProfile>>> = repository.observeAllUsersForAdmin()
    .map<List<UserProfile>, AdminUiState<List<UserProfile>>> { AdminUiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      Log.w(TAG, "Error observing users", root)
      emit(AdminUiState.Error(root.message ?: "Unable to load users"))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AdminUiState.Loading)

  val usageLogsState: StateFlow<AdminUiState<List<UsageLog>>> = repository.observeUsageLogsForAdmin()
    .map<List<UsageLog>, AdminUiState<List<UsageLog>>> { AdminUiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      Log.w(TAG, "Error observing usage logs", root)
      emit(AdminUiState.Error(root.message ?: "Unable to load usage logs"))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AdminUiState.Loading)

  val errorLogsState: StateFlow<AdminUiState<List<ErrorLog>>> = repository.observeErrorLogsForAdmin()
    .map<List<ErrorLog>, AdminUiState<List<ErrorLog>>> { AdminUiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      Log.w(TAG, "Error observing error logs", root)
      emit(AdminUiState.Error(root.message ?: "Unable to load error logs"))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AdminUiState.Loading)

  val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppConfig(id = "global"))

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun toggleBan(user: UserProfile) {
    viewModelScope.launch {
      val nextBanned = !user.banned
      val res = repository.adminUpdateUser(
        targetUserId = user.userId,
        banned = nextBanned,
        planId = user.planId,
      )
      _statusMessage.value = if (res.isSuccess) {
        if (nextBanned) "Banned ${user.displayName}" else "Unbanned ${user.displayName}"
      } else {
        res.exceptionOrNull()?.localizedMessage ?: "Failed to update user status"
      }
    }
  }

  fun updateUserPlan(user: UserProfile, newPlanId: String) {
    viewModelScope.launch {
      val res = repository.adminUpdateUser(
        targetUserId = user.userId,
        banned = user.banned,
        planId = newPlanId,
      )
      _statusMessage.value = if (res.isSuccess) {
        "Updated ${user.displayName} to ${newPlanId.uppercase()} plan"
      } else {
        res.exceptionOrNull()?.localizedMessage ?: "Failed to update plan"
      }
    }
  }

  fun saveAppConfig(config: AppConfig) {
    viewModelScope.launch {
      val res = repository.saveAppConfig(config)
      _statusMessage.value = if (res.isSuccess) {
        "Global studio settings saved & live"
      } else {
        res.exceptionOrNull()?.localizedMessage ?: "Failed to save config"
      }
    }
  }
}
