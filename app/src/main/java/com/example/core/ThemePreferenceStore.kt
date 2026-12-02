package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioPrefsDataStore by preferencesDataStore(name = "ai_studio_pro_prefs")

class ThemePreferenceStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("app_theme_mode")

  val themeModeFlow: Flow<AppThemeMode> = context.studioPrefsDataStore.data.map { prefs ->
    val saved = prefs[themeKey]
    AppThemeMode.entries.firstOrNull { it.name == saved } ?: AppThemeMode.DARK
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.studioPrefsDataStore.edit { prefs ->
      prefs[themeKey] = mode.name
    }
  }
}
