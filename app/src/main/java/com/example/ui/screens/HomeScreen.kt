package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiFeatureType
import com.example.model.AiLanguage
import com.example.model.AppConfig
import com.example.model.ChatThread
import com.example.model.SubscriptionTier
import com.example.model.UserProfile
import com.example.ui.components.StudioAvatar
import com.example.ui.components.StudioBadgePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomeTileItem(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
  val badge: String? = null,
  val enabled: Boolean = true,
  val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
  userProfile: UserProfile?,
  appConfig: AppConfig,
  selectedLanguage: AiLanguage,
  recentChats: List<ChatThread>,
  onLanguageChange: (AiLanguage) -> Unit,
  onSearchSubmit: (String) -> Unit,
  onLaunchFeature: (AiFeatureType) -> Unit,
  onOpenVideoStudio: () -> Unit,
  onOpenMusicStudio: () -> Unit,
  onOpenChatThread: (ChatThread) -> Unit,
  onOpenProfile: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }

  val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  val usedToday = if (userProfile?.lastUsageDay == todayKey) userProfile.dailyRequestsUsed else 0L
  val plan = SubscriptionTier.fromId(userProfile?.planId)
  val dailyLimit = appConfig.limitForPlan(plan.id)
  val quotaFraction = (usedToday.toFloat() / dailyLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

  val primaryTiles = buildList {
    add(
      HomeTileItem(
        title = "AI Chat",
        subtitle = "General knowledge & memory",
        icon = Icons.AutoMirrored.Filled.Chat,
        accent = MaterialTheme.colorScheme.primary,
        badge = "Live",
        enabled = appConfig.chatEnabled,
        onClick = { onLaunchFeature(AiFeatureType.CHAT) },
      ),
    )
    add(
      HomeTileItem(
        title = "AI Writing",
        subtitle = "Articles, emails & stories",
        icon = Icons.Filled.EditNote,
        accent = MaterialTheme.colorScheme.secondary,
        enabled = appConfig.writingEnabled,
        onClick = { onLaunchFeature(AiFeatureType.WRITING) },
      ),
    )
    add(
      HomeTileItem(
        title = "AI Coding",
        subtitle = "Generate, debug & explain",
        icon = Icons.Filled.Code,
        accent = MaterialTheme.colorScheme.tertiary,
        enabled = appConfig.codingEnabled,
        onClick = { onLaunchFeature(AiFeatureType.CODING) },
      ),
    )
    add(
      HomeTileItem(
        title = "AI Study",
        subtitle = "Tutor, notes & math help",
        icon = Icons.Filled.School,
        accent = Color(0xFFFFB74D),
        enabled = appConfig.studyEnabled,
        onClick = { onLaunchFeature(AiFeatureType.STUDY) },
      ),
    )
    add(
      HomeTileItem(
        title = "Image AI",
        subtitle = "Vision & image Q&A",
        icon = Icons.Filled.ImageSearch,
        accent = Color(0xFF4DD0E1),
        enabled = appConfig.imageAnalysisEnabled,
        onClick = { onLaunchFeature(AiFeatureType.IMAGE_UNDERSTANDING) },
      ),
    )
    add(
      HomeTileItem(
        title = "PDF Reader",
        subtitle = "Upload & analyze PDFs",
        icon = Icons.Filled.PictureAsPdf,
        accent = Color(0xFFFF7043),
        enabled = appConfig.pdfReaderEnabled,
        onClick = { onLaunchFeature(AiFeatureType.PDF_READER) },
      ),
    )
    add(
      HomeTileItem(
        title = "AI Research",
        subtitle = "Deep briefs & comparisons",
        icon = Icons.Filled.Psychology,
        accent = Color(0xFFBA68C8),
        enabled = appConfig.researchEnabled,
        onClick = { onLaunchFeature(AiFeatureType.RESEARCH) },
      ),
    )
    add(
      HomeTileItem(
        title = "Math & Logic",
        subtitle = "Step-by-step derivations",
        icon = Icons.Filled.Calculate,
        accent = Color(0xFF81C784),
        enabled = appConfig.mathEnabled,
        onClick = { onLaunchFeature(AiFeatureType.MATH) },
      ),
    )
    if (appConfig.videoComingSoonVisible) {
      add(
        HomeTileItem(
          title = "Video Generator",
          subtitle = "Text & Image to 4K Video",
          icon = Icons.Filled.MovieCreation,
          accent = MaterialTheme.colorScheme.secondary,
          badge = "Coming Soon",
          enabled = true,
          onClick = onOpenVideoStudio,
        ),
      )
    }
    if (appConfig.musicComingSoonVisible) {
      add(
        HomeTileItem(
          title = "Music Generator",
          subtitle = "Hindi, Bhojpuri & English",
          icon = Icons.Filled.LibraryMusic,
          accent = Color(0xFFF06292),
          badge = "Coming Soon",
          enabled = true,
          onClick = onOpenMusicStudio,
        ),
      )
    }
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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner Card
      item {
        Surface(
          shape = RoundedCornerShape(26.dp),
          tonalElevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth()
            .border(
              1.dp,
              MaterialTheme.colorScheme.outlineVariant,
              RoundedCornerShape(26.dp),
            ),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_studio),
              contentDescription = "AI Studio Pro banner",
              modifier = Modifier
                .matchParentSize()
                .alpha(0.45f),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.linearGradient(
                    listOf(
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    ),
                  ),
                ),
            )
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  StudioAvatar(
                    photoUrl = userProfile?.photoUrl.orEmpty(),
                    displayName = userProfile?.displayName ?: "Studio User",
                    size = 46.dp,
                    modifier = Modifier
                      .clickable(onClick = onOpenProfile)
                      .testTag("home_profile_avatar"),
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = "AI Studio Pro",
                      style = MaterialTheme.typography.headlineMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Welcome, ${userProfile?.displayName ?: "Creator"}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                StudioBadgePill(
                  text = plan.title,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }

              Spacer(modifier = Modifier.height(14.dp))

              // Search Bar: "Ask Anything to AI..."
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text(
                    text = "Ask Anything to AI...",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                },
                trailingIcon = {
                  IconButton(
                    onClick = {
                      val prompt = searchQuery.trim()
                      if (prompt.isNotEmpty()) {
                        searchQuery = ""
                        onSearchSubmit(prompt)
                      } else {
                        onLaunchFeature(AiFeatureType.CHAT)
                      }
                    },
                    modifier = Modifier.testTag("home_search_submit_button"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                      contentDescription = "Ask AI",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                  onSend = {
                    val prompt = searchQuery.trim()
                    if (prompt.isNotEmpty()) {
                      searchQuery = ""
                      onSearchSubmit(prompt)
                    } else {
                      onLaunchFeature(AiFeatureType.CHAT)
                    }
                  },
                ),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                  unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("home_search_input"),
              )

              Spacer(modifier = Modifier.height(12.dp))

              // Daily Usage Meter
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Daily Gemini Quota: $usedToday / $dailyLimit",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Gemini 3.8 Ready",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { quotaFraction },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }
          }
        }
      }

      // Multilingual Quick Selector + Utility Pills
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Conversation Language & Quick Utilities",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AiLanguage.entries.forEach { lang ->
              FilterChip(
                selected = selectedLanguage == lang,
                onClick = { onLanguageChange(lang) },
                label = { Text(lang.displayLabel) },
                modifier = Modifier.testTag("lang_chip_${lang.code.lowercase()}"),
              )
            }
            FilterChip(
              selected = false,
              onClick = { onLaunchFeature(AiFeatureType.TRANSLATE) },
              leadingIcon = {
                Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Translator") },
            )
            FilterChip(
              selected = false,
              onClick = { onLaunchFeature(AiFeatureType.SUMMARIZE) },
              leadingIcon = {
                Icon(Icons.Filled.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Summarizer") },
            )
          }
        }
      }

      // Studio Modules 2-Column Grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "AI Studio Capabilities",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${primaryTiles.size} Tools",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      val rows = primaryTiles.chunked(2)
      items(rows.size) { rowIndex ->
        val rowItems = rows[rowIndex]
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          rowItems.forEach { tile ->
            HomeFeatureCard(
              item = tile,
              modifier = Modifier.weight(1f),
            )
          }
          if (rowItems.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }

      // Recent Chats Preview
      if (recentChats.isNotEmpty()) {
        item {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Recent Conversations",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        items(recentChats.take(4).size) { idx ->
          val chat = recentChats[idx]
          Surface(
            onClick = { onOpenChatThread(chat) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Chat,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = chat.title,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = chat.lastMessagePreview.ifBlank { "${chat.mode.uppercase()} • ${chat.language}" },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StudioBadgePill(text = chat.language)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun HomeFeatureCard(
  item: HomeTileItem,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = item.onClick,
    enabled = item.enabled,
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
    modifier = modifier
      .alpha(if (item.enabled) 1f else 0.5f)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
      .testTag("home_tile_${item.title.lowercase().replace(" ", "_")}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(item.accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = item.accent,
            modifier = Modifier.size(22.dp),
          )
        }
        if (!item.enabled) {
          StudioBadgePill(
            text = "Disabled",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
          )
        } else if (item.badge != null) {
          val isComingSoon = item.badge == "Coming Soon"
          StudioBadgePill(
            text = item.badge,
            containerColor = if (isComingSoon) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = if (isComingSoon) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = item.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = item.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
