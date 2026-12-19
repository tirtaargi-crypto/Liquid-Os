package com.danrey.liquidos.data.repositories

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.core.profilemanager.ProfileJson
import com.danrey.liquidos.data.datastore.AppSettings
import com.danrey.liquidos.data.datastore.StoreKeys
import com.danrey.liquidos.data.datastore.ThemeMode
import com.danrey.liquidos.data.datastore.liquidDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private fun Context.safeData() = liquidDataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

class SettingsRepository(context: Context) {
    private val ctx = context.applicationContext

    val settings: Flow<AppSettings> = ctx.safeData().map { p ->
        AppSettings(
            theme = p[StoreKeys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            quality = p[StoreKeys.QUALITY]?.let { runCatching { GlassQuality.valueOf(it) }.getOrNull() },
            animations = p[StoreKeys.ANIMATIONS] ?: true,
        )
    }.distinctUntilChanged()

    suspend fun setTheme(mode: ThemeMode) { ctx.liquidDataStore.edit { it[StoreKeys.THEME] = mode.name } }

    suspend fun setQuality(q: GlassQuality?) {
        ctx.liquidDataStore.edit { if (q == null) it.remove(StoreKeys.QUALITY) else it[StoreKeys.QUALITY] = q.name }
    }

    suspend fun setAnimations(on: Boolean) { ctx.liquidDataStore.edit { it[StoreKeys.ANIMATIONS] = on } }
}

class ProfileRepository(context: Context) {
    private val ctx = context.applicationContext

    val profiles: Flow<Map<String, AppProfile>> =
        ctx.safeData().map { ProfileJson.decode(it[StoreKeys.PROFILES]) }.distinctUntilChanged()

    suspend fun upsert(profile: AppProfile) {
        ctx.liquidDataStore.edit {
            val m = ProfileJson.decode(it[StoreKeys.PROFILES]).toMutableMap()
            m[profile.packageName] = profile
            it[StoreKeys.PROFILES] = ProfileJson.encode(m.values)
        }
    }

    suspend fun clearAll() { ctx.liquidDataStore.edit { it.remove(StoreKeys.PROFILES) } }
}

data class ActivityEntry(val timestamp: Long, val text: String)

class ActivityRepository(context: Context) {
    private val ctx = context.applicationContext

    val entries: Flow<List<ActivityEntry>> = ctx.safeData().map { p ->
        runCatching {
            val arr = JSONArray(p[StoreKeys.ACTIVITY] ?: "[]")
            List(arr.length()) { i -> arr.getJSONObject(i).let { ActivityEntry(it.getLong("t"), it.getString("m")) } }
        }.getOrDefault(emptyList())
    }.distinctUntilChanged()

    suspend fun add(text: String) {
        ctx.liquidDataStore.edit { prefs ->
            val old = runCatching { JSONArray(prefs[StoreKeys.ACTIVITY] ?: "[]") }.getOrDefault(JSONArray())
            val list = mutableListOf(JSONObject().put("t", System.currentTimeMillis()).put("m", text))
            for (i in 0 until minOf(old.length(), MAX - 1)) list += old.getJSONObject(i)
            prefs[StoreKeys.ACTIVITY] = JSONArray(list).toString()
        }
    }

    suspend fun clear() { ctx.liquidDataStore.edit { it.remove(StoreKeys.ACTIVITY) } }

    private companion object { const val MAX = 30 }
}
