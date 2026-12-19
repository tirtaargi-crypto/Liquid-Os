package com.danrey.liquidos.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.danrey.liquidos.core.profilemanager.GlassQuality

val Context.liquidDataStore by preferencesDataStore(name = "liquidos")

object StoreKeys {
    val THEME = stringPreferencesKey("theme")
    val QUALITY = stringPreferencesKey("quality") // absent = Auto
    val ANIMATIONS = booleanPreferencesKey("animations")
    val PROFILES = stringPreferencesKey("profiles")
    val ACTIVITY = stringPreferencesKey("activity")
}

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** [quality] == null means Auto (device decides). */
data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val quality: GlassQuality? = null,
    val animations: Boolean = true,
)
