package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AiLanguage
import com.example.model.AppConfig
import com.example.model.GeminiModelOption
import com.example.model.SubscriptionTier
import com.example.model.UserProfile
import com.example.ui.components.AVATAR_PRESETS
import com.example.ui.components.StudioAvatar
import com.example.ui.components.StudioBadgePill
import com.example.ui.theme.AppThemeMode

@Composable
fun ProfileAndPlansScreen(
  userProfile: UserProfile?,
  appConfig: AppConfig,
  isAdmin: Boolean,
  themeMode: AppThemeMode,
  googlePhotoUrl: String,
  onThemeChange: (AppThemeMode) -> Unit,
  onSaveProfile: (displayName: String, photoUrl: String, language: AiLanguage, model: GeminiModelOption) -> Unit,
  onOpenAdminPanel: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  var displayName by remember(userProfile?.displayName) {
    mutableStateOf(userProfile?.displayName ?: "Studio User")
  }
  var selectedAvatar by remember(userProfile?.photoUrl) {
    mutableStateOf(userProfile?.photoUrl?.ifBlank { googlePhotoUrl } ?: googlePhotoUrl)
  }
  var selectedLang by remember(userProfile?.preferredLanguage) {
    mutableStateOf(AiLanguage.fromCode(userProfile?.preferredLanguage))
  }
  var selectedModel by remember(userProfile?.preferredModel) {
    mutableStateOf(GeminiModelOption.fromId(userProfile?.preferredModel))
  }
  var selectedPlanInfo by remember { mutableStateOf<SubscriptionTier?>(null) }

  LaunchedEffect(userProfile) {
    if (userProfile != null) {
      displayName = userProfile.displayName
      selectedAvatar = userProfile.photoUrl
      selectedLang = AiLanguage.fromCode(userProfile.preferredLanguage)
      selectedModel = GeminiModelOption.fromId(userProfile.preferredModel)
    }
  }

  if (selectedPlanInfo != null) {
    val tier = selectedPlanInfo!!
    AlertDialog(
      onDismissRequest = { selectedPlanInfo = null },
      icon = { Icon(Icons.Filled.Payment, contentDescription = null) },
      title = { Text("${tier.title} — ${appConfig.priceForPlan(tier.id)}") },
      text = {
        Text(
          text = if (appConfig.paymentsEnabled) {
            "Payment gateway configuration is ready for admin activation. Your current active plan is ${SubscriptionTier.fromId(userProfile?.planId).title}."
          } else {
            "Payments are not activated yet until payment integration is configured. An administrator can assign or upgrade your subscription tier directly from the Admin Panel."
          },
        )
      },
      confirmButton = {
        Button(onClick = { selectedPlanInfo = null }) { Text("OK") }
      },
    )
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Profile Summary & Avatar Picker
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(22.dp),
          tonalElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StudioAvatar(
                photoUrl = selectedAvatar,
                displayName = displayName,
                size = 64.dp,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleLarge)
                Text(
                  text = userProfile?.email.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  StudioBadgePill(text = SubscriptionTier.fromId(userProfile?.planId).title)
                  StudioBadgePill(
                    text = "${userProfile?.totalRequests ?: 0} Total Calls",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }

            Text("Profile Picture", style = MaterialTheme.typography.labelLarge)
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (googlePhotoUrl.isNotBlank()) {
                FilterChip(
                  selected = selectedAvatar == googlePhotoUrl,
                  onClick = { selectedAvatar = googlePhotoUrl },
                  label = { Text("Google Photo") },
                )
              }
              AVATAR_PRESETS.forEach { (key, colors) ->
                val active = selectedAvatar == key
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(colors.first, colors.second)))
                    .border(
                      width = if (active) 3.dp else 1.dp,
                      color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                      shape = CircleShape,
                    )
                    .clickable { selectedAvatar = key },
                )
              }
            }

            OutlinedTextField(
              value = displayName,
              onValueChange = { displayName = it },
              label = { Text("Display Name") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_input"),
            )
          }
        }
      }

      // Admin Dashboard Entry (if Admin)
      if (isAdmin) {
        item {
          Surface(
            onClick = onOpenAdminPanel,
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(20.dp))
              .testTag("open_admin_dashboard_card"),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text("Admin Control Center", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "Manage users, bans, plan prices, limits, logs & feature toggles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
              StudioBadgePill(text = "ADMIN")
            }
          }
        }
      }

      // Account Settings & Appearance
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Appearance & AI Defaults", style = MaterialTheme.typography.titleMedium)
            }

            Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              AppThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = themeMode == mode,
                  onClick = { onThemeChange(mode) },
                  label = { Text(mode.label) },
                  modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                )
              }
            }

            Text("Default AI Language", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AiLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = selectedLang == lang,
                  onClick = { selectedLang = lang },
                  label = { Text(lang.displayLabel) },
                )
              }
            }

            Text("Default Gemini Model", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              GeminiModelOption.entries.forEach { model ->
                FilterChip(
                  selected = selectedModel == model,
                  onClick = { selectedModel = model },
                  label = { Text(model.label) },
                )
              }
            }

            Button(
              onClick = {
                onSaveProfile(displayName, selectedAvatar, selectedLang, selectedModel)
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("save_profile_settings_button"),
            ) {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Save Account Settings")
            }
          }
        }
      }

      // Subscription Plans Architecture
      item {
        Text("Subscription Plans", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "Prices and daily limits are live-configured from the Admin Panel. Payments remain inactive until configured.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      items(SubscriptionTier.entries.size) { index ->
        val tier = SubscriptionTier.entries[index]
        val isCurrent = (userProfile?.planId ?: SubscriptionTier.FREE.id) == tier.id
        Surface(
          onClick = { selectedPlanInfo = tier },
          color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(
              1.dp,
              if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              RoundedCornerShape(20.dp),
            ),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tier.title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.width(8.dp))
                StudioBadgePill(text = if (isCurrent) "Active" else tier.badge)
              }
              Text(
                text = appConfig.priceForPlan(tier.id),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "Daily Limit: ${appConfig.limitForPlan(tier.id)} AI requests / day",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.tertiary,
            )
            tier.highlights.forEach { bullet ->
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(bullet, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }

      // Account Security & Sign Out
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = {
              context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://accounts.google.com/signin/recovery")),
              )
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Google Password & Account Recovery")
          }

          Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout")
          }
        }
      }
    }
  }
}
