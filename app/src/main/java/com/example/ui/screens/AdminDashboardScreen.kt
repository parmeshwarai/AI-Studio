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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppConfig
import com.example.model.ErrorLog
import com.example.model.SubscriptionTier
import com.example.model.UsageLog
import com.example.model.UserProfile
import com.example.ui.components.StudioAvatar
import com.example.ui.components.StudioBadgePill
import com.example.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
  usersState: AdminUiState<List<UserProfile>>,
  usageLogsState: AdminUiState<List<UsageLog>>,
  errorLogsState: AdminUiState<List<ErrorLog>>,
  appConfig: AppConfig,
  statusMessage: String?,
  onToggleBan: (UserProfile) -> Unit,
  onChangeUserPlan: (UserProfile, String) -> Unit,
  onSaveAppConfig: (AppConfig) -> Unit,
  onClearStatus: () -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Analytics", "Users", "Config & Plans", "Logs")

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 900.dp),
    ) {
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Admin Control Center", style = MaterialTheme.typography.titleLarge)
          }
          TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
              Tab(
                selected = selectedTab == idx,
                onClick = { selectedTab = idx },
                text = { Text(title, maxLines = 1) },
              )
            }
          }
        }
      }

      if (statusMessage != null) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            OutlinedButton(onClick = onClearStatus) { Text("OK") }
          }
        }
      }

      when (selectedTab) {
        0 -> AdminAnalyticsTab(usersState, usageLogsState, errorLogsState)
        1 -> AdminUsersTab(usersState, onToggleBan, onChangeUserPlan)
        2 -> AdminConfigTab(appConfig, onSaveAppConfig)
        3 -> AdminLogsTab(usageLogsState, errorLogsState)
      }
    }
  }
}

@Composable
private fun AdminAnalyticsTab(
  usersState: AdminUiState<List<UserProfile>>,
  usageLogsState: AdminUiState<List<UsageLog>>,
  errorLogsState: AdminUiState<List<ErrorLog>>,
) {
  val users = (usersState as? AdminUiState.Success)?.data.orEmpty()
  val usage = (usageLogsState as? AdminUiState.Success)?.data.orEmpty()
  val errors = (errorLogsState as? AdminUiState.Success)?.data.orEmpty()

  val bannedCount = users.count { it.banned }
  val totalAiCalls = users.sumOf { it.totalRequests }.coerceAtLeast(usage.size.toLong())
  val successCount = usage.count { it.success }
  val successRate = if (usage.isEmpty()) 100 else ((successCount * 100) / usage.size)

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricCard("Registered Users", "${users.size}", "$bannedCount banned", Modifier.weight(1f))
        MetricCard("Total AI Calls", "$totalAiCalls", "$successRate% recent OK", Modifier.weight(1f))
      }
    }
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricCard("Usage Events", "${usage.size}", "Last 100 tracked", Modifier.weight(1f))
        MetricCard("Logged Errors", "${errors.size}", "Error monitor", Modifier.weight(1f))
      }
    }
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Subscription Distribution", style = MaterialTheme.typography.titleMedium)
          SubscriptionTier.entries.forEach { tier ->
            val count = users.count { it.planId == tier.id }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(tier.title, style = MaterialTheme.typography.bodyMedium)
              StudioBadgePill(text = "$count users")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricCard(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(modifier = Modifier.height(6.dp))
      Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun AdminUsersTab(
  usersState: AdminUiState<List<UserProfile>>,
  onToggleBan: (UserProfile) -> Unit,
  onChangeUserPlan: (UserProfile, String) -> Unit,
) {
  when (usersState) {
    AdminUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    is AdminUiState.Error -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
      Text(usersState.message, color = MaterialTheme.colorScheme.error)
    }
    is AdminUiState.Success -> {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(usersState.data, key = { it.userId }) { user ->
          var planMenuOpen by remember { mutableStateOf(false) }
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                StudioAvatar(user.photoUrl, user.displayName, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                  Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    "Today: ${user.dailyRequestsUsed} • Total: ${user.totalRequests}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                if (user.banned) {
                  StudioBadgePill(
                    text = "BANNED",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                  )
                } else {
                  StudioBadgePill(text = user.planId.uppercase())
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(modifier = Modifier.weight(1f)) {
                  OutlinedButton(
                    onClick = { planMenuOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("Plan: ${user.planId.uppercase()}")
                  }
                  DropdownMenu(expanded = planMenuOpen, onDismissRequest = { planMenuOpen = false }) {
                    SubscriptionTier.entries.forEach { tier ->
                      DropdownMenuItem(
                        text = { Text(tier.title) },
                        onClick = {
                          planMenuOpen = false
                          onChangeUserPlan(user, tier.id)
                        },
                      )
                    }
                  }
                }
                OutlinedButton(
                  onClick = { onToggleBan(user) },
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    if (user.banned) Icons.Filled.CheckCircle else Icons.Filled.Block,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (user.banned) "Unban User" else "Ban User")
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
private fun AdminConfigTab(
  appConfig: AppConfig,
  onSaveAppConfig: (AppConfig) -> Unit,
) {
  var draft by remember(appConfig) { mutableStateOf(appConfig) }
  LaunchedEffect(appConfig) { draft = appConfig }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Subscription Pricing & Daily Limits", style = MaterialTheme.typography.titleMedium)
          PlanConfigRow("Free Plan", draft.freePriceLabel, draft.freeDailyLimit.toString(),
            onPrice = { draft = draft.copy(freePriceLabel = it) },
            onLimit = { draft = draft.copy(freeDailyLimit = it.toLongOrNull() ?: draft.freeDailyLimit) },
          )
          PlanConfigRow("Basic Plan", draft.basicPriceLabel, draft.basicDailyLimit.toString(),
            onPrice = { draft = draft.copy(basicPriceLabel = it) },
            onLimit = { draft = draft.copy(basicDailyLimit = it.toLongOrNull() ?: draft.basicDailyLimit) },
          )
          PlanConfigRow("Pro Plan", draft.proPriceLabel, draft.proDailyLimit.toString(),
            onPrice = { draft = draft.copy(proPriceLabel = it) },
            onLimit = { draft = draft.copy(proDailyLimit = it.toLongOrNull() ?: draft.proDailyLimit) },
          )
          PlanConfigRow("Premium Plan", draft.premiumPriceLabel, draft.premiumDailyLimit.toString(),
            onPrice = { draft = draft.copy(premiumPriceLabel = it) },
            onLimit = { draft = draft.copy(premiumDailyLimit = it.toLongOrNull() ?: draft.premiumDailyLimit) },
          )
        }
      }
    }

    item {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Feature Availability & Coming Soon Modules", style = MaterialTheme.typography.titleMedium)
          AdminToggleRow("AI Chat", draft.chatEnabled) { draft = draft.copy(chatEnabled = it) }
          AdminToggleRow("AI Writing", draft.writingEnabled) { draft = draft.copy(writingEnabled = it) }
          AdminToggleRow("AI Coding", draft.codingEnabled) { draft = draft.copy(codingEnabled = it) }
          AdminToggleRow("AI Study", draft.studyEnabled) { draft = draft.copy(studyEnabled = it) }
          AdminToggleRow("Image Understanding", draft.imageAnalysisEnabled) { draft = draft.copy(imageAnalysisEnabled = it) }
          AdminToggleRow("PDF Reader", draft.pdfReaderEnabled) { draft = draft.copy(pdfReaderEnabled = it) }
          AdminToggleRow("AI Research", draft.researchEnabled) { draft = draft.copy(researchEnabled = it) }
          AdminToggleRow("Math Solver", draft.mathEnabled) { draft = draft.copy(mathEnabled = it) }
          AdminToggleRow("Translator", draft.translateEnabled) { draft = draft.copy(translateEnabled = it) }
          AdminToggleRow("Show Video Generator (Coming Soon)", draft.videoComingSoonVisible) {
            draft = draft.copy(videoComingSoonVisible = it)
          }
          AdminToggleRow("Show Music Generator (Coming Soon)", draft.musicComingSoonVisible) {
            draft = draft.copy(musicComingSoonVisible = it)
          }
          OutlinedTextField(
            value = draft.videoBannerMessage,
            onValueChange = { draft = draft.copy(videoBannerMessage = it) },
            label = { Text("Video Coming Soon Banner") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = draft.musicBannerMessage,
            onValueChange = { draft = draft.copy(musicBannerMessage = it) },
            label = { Text("Music Coming Soon Banner") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    item {
      Button(
        onClick = { onSaveAppConfig(draft) },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("admin_save_config_button"),
      ) {
        Icon(Icons.Filled.Save, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Publish Live Config")
      }
    }
  }
}

@Composable
private fun PlanConfigRow(
  label: String,
  price: String,
  limit: String,
  onPrice: (String) -> Unit,
  onLimit: (String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    OutlinedTextField(
      value = price,
      onValueChange = onPrice,
      label = { Text("$label Price") },
      singleLine = true,
      modifier = Modifier.weight(1f),
    )
    OutlinedTextField(
      value = limit,
      onValueChange = onLimit,
      label = { Text("Daily Limit") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun AdminToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun AdminLogsTab(
  usageLogsState: AdminUiState<List<UsageLog>>,
  errorLogsState: AdminUiState<List<ErrorLog>>,
) {
  var showErrorsOnly by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = !showErrorsOnly,
        onClick = { showErrorsOnly = false },
        label = { Text("API Usage Logs") },
      )
      FilterChip(
        selected = showErrorsOnly,
        onClick = { showErrorsOnly = true },
        label = { Text("Error Logs") },
      )
    }

    if (!showErrorsOnly) {
      when (usageLogsState) {
        AdminUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is AdminUiState.Error -> Text(usageLogsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        is AdminUiState.Success -> {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(usageLogsState.data, key = { it.id }) { log ->
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text("${log.feature} • ${log.modelName}", style = MaterialTheme.typography.titleSmall)
                    StudioBadgePill(
                      text = if (log.success) "OK" else "FAIL",
                      containerColor = if (log.success) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                      contentColor = if (log.success) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                  Text(
                    "${log.userEmail.ifBlank { log.userId }} • ${log.language}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    } else {
      when (errorLogsState) {
        AdminUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is AdminUiState.Error -> Text(errorLogsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        is AdminUiState.Success -> {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(errorLogsState.data, key = { it.id }) { err ->
              Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                  Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text("${err.feature} (${err.errorCode})", style = MaterialTheme.typography.titleSmall)
                    Text(err.message, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
