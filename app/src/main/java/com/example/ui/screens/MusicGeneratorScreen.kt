package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.ai.MusicDurationOption
import com.example.ai.MusicGenerationRequest
import com.example.ai.MusicGenreMood
import com.example.ai.MusicInputMode
import com.example.ai.MusicLanguage
import com.example.ai.MusicVocalStyle
import com.example.model.AppConfig
import com.example.ui.components.ComingSoonDialog
import com.example.ui.components.StudioBadgePill

@Composable
fun MusicGeneratorScreen(
  appConfig: AppConfig,
  comingSoonResult: FutureEngineResult.ComingSoon?,
  onSubmitPreset: (MusicGenerationRequest) -> Unit,
  onDismissResult: () -> Unit,
) {
  var inputMode by remember { mutableStateOf(MusicInputMode.TEXT_TO_MUSIC) }
  var language by remember { mutableStateOf(MusicLanguage.HINDI) }
  var vocalStyle by remember { mutableStateOf(MusicVocalStyle.MALE_VOICE) }
  var genreMood by remember { mutableStateOf(MusicGenreMood.ROMANTIC_MUSIC) }
  var duration by remember { mutableStateOf(MusicDurationOption.FIVE_MIN) }
  var promptOrLyrics by remember { mutableStateOf("") }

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
                  imageVector = Icons.Filled.LibraryMusic,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Music Studio", style = MaterialTheme.typography.headlineMedium)
              }
              StudioBadgePill(
                text = "COMING SOON",
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              )
            }
            Text(
              text = appConfig.musicBannerMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Input Mode & Language
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Creation Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MusicInputMode.entries.forEach { mode ->
                FilterChip(
                  selected = inputMode == mode,
                  onClick = { inputMode = mode },
                  label = { Text(mode.label) },
                )
              }
            }

            Text("Song Language", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MusicLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = language == lang,
                  onClick = { language = lang },
                  label = { Text("${lang.label} Song") },
                )
              }
            }

            Text("Vocal Style", style = MaterialTheme.typography.titleSmall)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MusicVocalStyle.entries.forEach { style ->
                FilterChip(
                  selected = vocalStyle == style,
                  onClick = { vocalStyle = style },
                  label = { Text(style.label) },
                )
              }
            }
          }
        }
      }

      // Genre & Mood (all 8 styles)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Music Style & Mood", style = MaterialTheme.typography.titleSmall)
            MusicGenreMood.entries.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEach { mood ->
                  FilterChip(
                    selected = genreMood == mood,
                    onClick = { genreMood = mood },
                    label = { Text(mood.label) },
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            Text("Song Duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MusicDurationOption.entries.forEach { dur ->
                FilterChip(
                  selected = duration == dur,
                  onClick = { duration = dur },
                  label = { Text(dur.label) },
                )
              }
            }
          }
        }
      }

      // Prompt / Lyrics Input
      item {
        OutlinedTextField(
          value = promptOrLyrics,
          onValueChange = { promptOrLyrics = it },
          label = {
            Text(
              if (inputMode == MusicInputMode.LYRICS_TO_SONG) "Song Lyrics" else "Music Style & Tempo Prompt",
            )
          },
          placeholder = {
            Text(
              if (inputMode == MusicInputMode.LYRICS_TO_SONG) {
                "Paste Hindi, Bhojpuri, or English lyrics..."
              } else {
                "Describe rhythm, instruments, mood, and tempo..."
              },
            )
          },
          minLines = 4,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("music_prompt_input"),
        )
      }

      item {
        Button(
          onClick = {
            onSubmitPreset(
              MusicGenerationRequest(
                inputMode = inputMode,
                promptOrLyrics = promptOrLyrics.trim(),
                language = language,
                vocalStyle = vocalStyle,
                genreMood = genreMood,
                duration = duration,
              ),
            )
          },
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("music_generate_coming_soon_button"),
        ) {
          Icon(Icons.Filled.Schedule, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Create Song (Coming Soon)")
        }
      }
    }
  }
}
