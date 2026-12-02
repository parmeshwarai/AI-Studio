package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.FutureEngineResult
import com.example.ai.VideoDurationOption
import com.example.ai.VideoGenerationRequest
import com.example.ai.VideoMode
import com.example.ai.VideoQualityOption
import com.example.model.AppConfig
import com.example.ui.components.ComingSoonDialog
import com.example.ui.components.StudioBadgePill

@Composable
fun VideoGeneratorScreen(
  appConfig: AppConfig,
  comingSoonResult: FutureEngineResult.ComingSoon?,
  onSubmitPreset: (VideoGenerationRequest) -> Unit,
  onDismissResult: () -> Unit,
) {
  var selectedMode by remember { mutableStateOf(VideoMode.TEXT_TO_VIDEO) }
  var selectedDuration by remember { mutableStateOf(VideoDurationOption.ONE_MIN) }
  var selectedQuality by remember { mutableStateOf(VideoQualityOption.FULL_HD) }
  var promptText by remember { mutableStateOf("") }
  var includeBgMusic by remember { mutableStateOf(true) }
  var includeVoiceDialogue by remember { mutableStateOf(false) }
  var referenceImageUri by remember { mutableStateOf<Uri?>(null) }

  val imagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    referenceImageUri = uri
  }

  if (comingSoonResult != null) {
    ComingSoonDialog(result = comingSoonResult, onDismiss = onDismissResult)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 840.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.MovieCreation,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Video Studio", style = MaterialTheme.typography.headlineMedium)
              }
              StudioBadgePill(
                text = "COMING SOON",
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              )
            }
            Text(
              text = appConfig.videoBannerMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Generation Modes (all 8 + BG Music + Voice/Dialogue = 10 capabilities)
      item {
        Text("Video Creation Mode", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          VideoMode.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { mode ->
                val selected = selectedMode == mode
                Surface(
                  onClick = { selectedMode = mode },
                  color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .weight(1f)
                    .border(
                      1.dp,
                      if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      RoundedCornerShape(16.dp),
                    ),
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text(mode.label, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      mode.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                    )
                  }
                }
              }
              if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      // Prompt & Reference Image
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = promptText,
              onValueChange = { promptText = it },
              label = { Text("Scene Prompt / Script") },
              placeholder = { Text("Describe camera motion, lighting, characters, and story...") },
              minLines = 3,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("video_prompt_input"),
            )

            OutlinedButton(
              onClick = {
                imagePicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (referenceImageUri != null) "Reference Image Attached (Tap to change)"
                else "Attach Reference Image (Image to Video / Editing)",
              )
            }
          }
        }
      }

      // Duration & Quality Options
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Video Duration", style = MaterialTheme.typography.titleSmall)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              VideoDurationOption.entries.forEach { dur ->
                FilterChip(
                  selected = selectedDuration == dur,
                  onClick = { selectedDuration = dur },
                  label = { Text(dur.label) },
                )
              }
            }

            Text("Export Quality", style = MaterialTheme.typography.titleSmall)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              VideoQualityOption.entries.forEach { quality ->
                FilterChip(
                  selected = selectedQuality == quality,
                  onClick = { selectedQuality = quality },
                  label = { Text("${quality.label} (${quality.resolutionTag})") },
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Background Music", style = MaterialTheme.typography.bodyMedium)
              }
              Switch(checked = includeBgMusic, onCheckedChange = { includeBgMusic = it })
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Voice & Dialogue", style = MaterialTheme.typography.bodyMedium)
              }
              Switch(checked = includeVoiceDialogue, onCheckedChange = { includeVoiceDialogue = it })
            }
          }
        }
      }

      item {
        Button(
          onClick = {
            onSubmitPreset(
              VideoGenerationRequest(
                mode = selectedMode,
                prompt = promptText.trim(),
                hasReferenceImage = referenceImageUri != null,
                duration = selectedDuration,
                quality = selectedQuality,
                includeBackgroundMusic = includeBgMusic,
                includeVoiceDialogue = includeVoiceDialogue,
              ),
            )
          },
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("video_generate_coming_soon_button"),
        ) {
          Icon(Icons.Filled.Schedule, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Generate Video (Coming Soon)")
        }
      }
    }
  }
}
