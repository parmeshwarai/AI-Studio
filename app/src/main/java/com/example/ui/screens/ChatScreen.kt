package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.ChatMessageRecord
import com.example.model.ChatThread
import com.example.model.GeminiModelOption
import com.example.ui.components.FormattedAiResponseText
import com.example.ui.components.StudioBadgePill
import com.example.ui.components.TypingDotsIndicator
import com.example.viewmodel.ChatStreamState
import com.example.viewmodel.PendingAttachment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
  messages: List<ChatMessageRecord>,
  chats: List<ChatThread>,
  activeChatId: String?,
  streamState: ChatStreamState,
  selectedFeature: AiFeatureType,
  selectedLanguage: AiLanguage,
  selectedModel: GeminiModelOption,
  pendingAttachment: PendingAttachment?,
  onSelectFeature: (AiFeatureType) -> Unit,
  onSelectLanguage: (AiLanguage) -> Unit,
  onSelectModel: (GeminiModelOption) -> Unit,
  onNewChat: () -> Unit,
  onOpenChat: (ChatThread) -> Unit,
  onDeleteChat: (String) -> Unit,
  onSendMessage: (String) -> Unit,
  onRegenerate: () -> Unit,
  onAttachImage: (android.net.Uri) -> Unit,
  onAttachPdf: (android.net.Uri) -> Unit,
  onClearAttachment: () -> Unit,
  onDismissError: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var inputText by remember { mutableStateOf("") }
  var showHistorySheet by remember { mutableStateOf(false) }
  var showModelMenu by remember { mutableStateOf(false) }
  var showLanguageMenu by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onAttachImage(uri)
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) onAttachPdf(uri)
  }

  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
      }
    }
  }

  val launchVoiceInput = {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(
        RecognizerIntent.EXTRA_LANGUAGE,
        when (selectedLanguage) {
          AiLanguage.HINDI -> "hi-IN"
          AiLanguage.BHOJPURI -> "hi-IN"
          else -> "en-US"
        },
      )
      putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question...")
    }
    try {
      voiceLauncher.launch(intent)
    } catch (_: Exception) {
      onShowMessage("Speech recognition service is unavailable on this device.")
    }
  }

  val audioPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchVoiceInput()
    } else {
      onShowMessage("Microphone permission is required for voice input.")
    }
  }

  LaunchedEffect(messages.size, streamState) {
    val totalItems = messages.size + if (streamState is ChatStreamState.Loading || streamState is ChatStreamState.Streaming) 1 else 0
    if (totalItems > 0) {
      listState.animateScrollToItem(totalItems - 1)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 840.dp)
        .imePadding(),
    ) {
      // Top Controls Strip
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              IconButton(
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("chat_history_button"),
              ) {
                Icon(Icons.Filled.History, contentDescription = "Chat History")
              }
              Column {
                Text(
                  text = selectedFeature.title,
                  style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Box {
                    Text(
                      text = selectedModel.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("model_selector_chip"),
                    )
                  }
                  TextButton(
                    onClick = { showModelMenu = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(22.dp),
                  ) {
                    Text("Switch Model", style = MaterialTheme.typography.labelSmall)
                  }
                  DropdownMenu(
                    expanded = showModelMenu,
                    onDismissRequest = { showModelMenu = false },
                  ) {
                    GeminiModelOption.entries.forEach { option ->
                      DropdownMenuItem(
                        text = {
                          Column {
                            Text(option.label, style = MaterialTheme.typography.titleSmall)
                            Text(option.subtitle, style = MaterialTheme.typography.bodySmall)
                          }
                        },
                        onClick = {
                          onSelectModel(option)
                          showModelMenu = false
                        },
                      )
                    }
                  }
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Box {
                TextButton(
                  onClick = { showLanguageMenu = true },
                  modifier = Modifier.testTag("chat_language_button"),
                ) {
                  Text(selectedLanguage.code)
                }
                DropdownMenu(
                  expanded = showLanguageMenu,
                  onDismissRequest = { showLanguageMenu = false },
                ) {
                  AiLanguage.entries.forEach { lang ->
                    DropdownMenuItem(
                      text = { Text(lang.displayLabel) },
                      onClick = {
                        onSelectLanguage(lang)
                        showLanguageMenu = false
                      },
                    )
                  }
                }
              }
              IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("new_chat_button"),
              ) {
                Icon(Icons.Filled.AddComment, contentDescription = "New Chat")
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // Mode Selector Chips
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AiFeatureType.entries.forEach { mode ->
              FilterChip(
                selected = selectedFeature == mode,
                onClick = { onSelectFeature(mode) },
                label = { Text(mode.title) },
              )
            }
          }
        }
      }

      // Messages List or Empty State
      LazyColumn(
        state = listState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (messages.isEmpty() && streamState is ChatStreamState.Idle) {
          item {
            ChatEmptyWelcome(
              feature = selectedFeature,
              language = selectedLanguage,
              onSuggestionClick = { onSendMessage(it) },
            )
          }
        }

        items(messages, key = { it.id }) { msg ->
          val isLastModel = msg.role == "model" && messages.lastOrNull()?.id == msg.id
          ChatMessageBubble(
            message = msg,
            showRegenerate = isLastModel && streamState is ChatStreamState.Idle,
            onCopy = {
              clipboard.setText(AnnotatedString(msg.content))
              onShowMessage("Response copied to clipboard")
            },
            onRegenerate = onRegenerate,
          )
        }

        if (streamState is ChatStreamState.Loading) {
          item {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
              TypingDotsIndicator(modifier = Modifier.padding(14.dp))
            }
          }
        } else if (streamState is ChatStreamState.Streaming) {
          item {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                FormattedAiResponseText(text = streamState.partialText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Streaming via ${selectedModel.label}...",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      // Error Banner
      if (streamState is ChatStreamState.Error) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = streamState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismissError, modifier = Modifier.size(28.dp)) {
              Icon(
                Icons.Filled.Close,
                contentDescription = "Dismiss error",
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }

      // Pending Attachment Preview
      if (pendingAttachment != null) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (pendingAttachment.bitmap != null) {
              Image(
                bitmap = pendingAttachment.bitmap.asImageBitmap(),
                contentDescription = pendingAttachment.name,
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = pendingAttachment.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (pendingAttachment.type == "pdf") "PDF ready for Gemini document analysis" else "Image ready for visual Q&A",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = onClearAttachment) {
              Icon(Icons.Filled.Close, contentDescription = "Remove attachment")
            }
          }
        }
      }

      // Composer Bar
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IconButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier.testTag("chat_upload_image_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = "Upload Image",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
              modifier = Modifier.testTag("chat_upload_pdf_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AttachFile,
                contentDescription = "Upload PDF",
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
            OutlinedTextField(
              value = inputText,
              onValueChange = { inputText = it },
              placeholder = {
                Text(
                  text = selectedFeature.promptHint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              maxLines = 4,
              shape = RoundedCornerShape(20.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("chat_prompt_input"),
            )
            IconButton(
              onClick = {
                val granted = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) launchVoiceInput()
                else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              },
              modifier = Modifier.testTag("chat_voice_input_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Voice Input",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            val isBusy = streamState is ChatStreamState.Loading || streamState is ChatStreamState.Streaming
            IconButton(
              onClick = {
                val prompt = inputText.trim()
                if (prompt.isNotEmpty() || pendingAttachment != null) {
                  inputText = ""
                  onSendMessage(prompt)
                }
              },
              enabled = !isBusy && (inputText.isNotBlank() || pendingAttachment != null),
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                  if (!isBusy && (inputText.isNotBlank() || pendingAttachment != null)) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                )
                .testTag("chat_send_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send Message",
                tint = if (!isBusy && (inputText.isNotBlank() || pendingAttachment != null)) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
            }
          }
        }
      }
    }

    // Chat History Sheet
    if (showHistorySheet) {
      ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Chat History (${chats.size})",
              style = MaterialTheme.typography.titleLarge,
            )
            TextButton(
              onClick = {
                onNewChat()
                showHistorySheet = false
              },
            ) {
              Text("+ New Chat")
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          if (chats.isEmpty()) {
            Text(
              text = "No saved conversations yet. Send a message to start!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 24.dp),
            )
          } else {
            LazyColumn(
              modifier = Modifier.height(380.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(chats, key = { it.id }) { thread ->
                val isSelected = thread.id == activeChatId
                Surface(
                  onClick = {
                    onOpenChat(thread)
                    showHistorySheet = false
                  },
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = thread.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${thread.mode.uppercase()} • ${thread.language} • ${thread.messageCount} msgs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = { onDeleteChat(thread.id) },
                      modifier = Modifier.testTag("delete_chat_${thread.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete chat",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(20.dp))
        }
      }
    }
  }
}

@Composable
private fun ChatMessageBubble(
  message: ChatMessageRecord,
  showRegenerate: Boolean,
  onCopy: () -> Unit,
  onRegenerate: () -> Unit,
) {
  val isUser = message.role == "user"
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
  ) {
    Surface(
      color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp,
      ),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .border(
          1.dp,
          if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant,
          RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 20.dp,
          ),
        ),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        if (message.attachmentType != "none" && message.attachmentName.isNotBlank()) {
          StudioBadgePill(
            text = "${message.attachmentType.uppercase()}: ${message.attachmentName}",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }

        if (isUser) {
          Text(
            text = message.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        } else {
          FormattedAiResponseText(text = message.content)
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (message.modelUsed.isNotBlank()) {
              Text(
                text = message.modelUsed,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Spacer(modifier = Modifier.width(1.dp))
            }
            Row {
              IconButton(
                onClick = onCopy,
                modifier = Modifier
                  .size(36.dp)
                  .testTag("copy_response_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = "Copy response",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              if (showRegenerate) {
                IconButton(
                  onClick = onRegenerate,
                  modifier = Modifier
                    .size(36.dp)
                    .testTag("regenerate_response_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Regenerate response",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChatEmptyWelcome(
  feature: AiFeatureType,
  language: AiLanguage,
  onSuggestionClick: (String) -> Unit,
) {
  val suggestions = when (feature) {
    AiFeatureType.CODING -> listOf(
      "Write a Kotlin Flow debounce helper with unit tests",
      "Explain Coroutine cancellation & SupervisorJob cleanly",
    )
    AiFeatureType.WRITING -> listOf(
      "Write a compelling launch announcement for a tech startup",
      "Write a heartfelt Hindi & Bhojpuri poem on monsoon rain",
    )
    AiFeatureType.STUDY, AiFeatureType.MATH -> listOf(
      "Solve step by step: integral of x * e^x dx",
      "Create a quick 5-point revision guide on Thermodynamics",
    )
    AiFeatureType.TRANSLATE -> listOf(
      "Translate to Bhojpuri and Hindi: Welcome to AI Studio Pro, how can I help you today?",
      "Translate an English business email into polite Hindi",
    )
    else -> listOf(
      "Explain quantum computing simply in ${language.code}",
      "Summarize the top 5 habits of high-performing engineers",
    )
  }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "${feature.title} • ${language.displayLabel}",
          style = MaterialTheme.typography.titleMedium,
        )
      }
      Text(
        text = feature.subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      suggestions.forEach { sample ->
        Surface(
          onClick = { onSuggestionClick(sample) },
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = sample,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }
  }
}
