package com.danrey.liquidos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.danrey.liquidos.app.permissions.PermissionChecker
import com.danrey.liquidos.app.permissions.PermissionState
import com.danrey.liquidos.core.appdetector.AppDetector
import com.danrey.liquidos.core.appdetector.InstalledApp
import com.danrey.liquidos.core.appdetector.UiAnalyzer
import com.danrey.liquidos.core.compatibility.Compatibility
import com.danrey.liquidos.core.compatibility.CompatibilityEngine
import com.danrey.liquidos.core.performance.PerfSnapshot
import com.danrey.liquidos.core.performance.PerformanceManager
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.core.profilemanager.ProfileManager
import com.danrey.liquidos.core.sessionmanager.SessionManager
import com.danrey.liquidos.core.sessionmanager.SessionState
import com.danrey.liquidos.data.datastore.AppSettings
import com.danrey.liquidos.data.datastore.ThemeMode
import com.danrey.liquidos.data.repositories.ActivityEntry
import com.danrey.liquidos.data.repositories.ActivityRepository
import com.danrey.liquidos.data.repositories.ProfileRepository
import com.danrey.liquidos.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppEntry(val app: InstalledApp, val compat: Compatibility)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val ctx = application.applicationContext
    private val settingsRepo = SettingsRepository(ctx)
    private val profileRepo = ProfileRepository(ctx)
    private val activityRepo = ActivityRepository(ctx)
    private val detector = AppDetector(ctx)
    private val analyzer = UiAnalyzer(ctx.packageManager)
    private val compat = CompatibilityEngine()
    private val perf = PerformanceManager(ctx)
    private val profileManager = ProfileManager(profileRepo, activityRepo)

    /** Null until DataStore has delivered the first value (avoids a theme flash on launch). */
    val settings: StateFlow<AppSettings?> = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val profiles: StateFlow<Map<String, AppProfile>> = profileRepo.profiles.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val activity: StateFlow<List<ActivityEntry>> = activityRepo.entries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val session: StateFlow<SessionState> = SessionManager.state

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _permissions = MutableStateFlow(PermissionChecker.check(ctx))
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()
    private val _perf = MutableStateFlow(perf.snapshot())
    val perfSnapshot: StateFlow<PerfSnapshot> = _perf.asStateFlow()
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    init { refreshApps() }

    fun refreshApps() = viewModelScope.launch {
        _loading.value = true
        _apps.value = detector.installed().map { AppEntry(it, compat.evaluate(it)) }
        _loading.value = false
    }

    /** Cheap; called on every resume so permission and battery-saver changes show immediately. */
    fun refreshSystemState() {
        _permissions.value = PermissionChecker.check(ctx)
        _perf.value = perf.snapshot()
    }

    fun toggleApp(entry: AppEntry, enabled: Boolean) = viewModelScope.launch {
        val current = profiles.value[entry.app.packageName]
        val tint = if (current == null && enabled) analyzer.analyze(entry.app).dominantColor else null
        val ok = profileManager.setEnabled(entry.app, entry.compat, current, enabled, tint)
        if (!ok) _messages.tryEmit(entry.compat.reason)
    }

    fun updateProfile(p: AppProfile) = viewModelScope.launch { profileManager.update(p) }

    fun suggestTint(entry: AppEntry, onResult: (Int) -> Unit) = viewModelScope.launch {
        onResult(analyzer.analyze(entry.app).dominantColor)
    }

    fun setTheme(m: ThemeMode) = viewModelScope.launch { settingsRepo.setTheme(m) }
    fun setQuality(q: GlassQuality?) = viewModelScope.launch { settingsRepo.setQuality(q) }
    fun setAnimations(on: Boolean) = viewModelScope.launch { settingsRepo.setAnimations(on) }

    fun clearData() = viewModelScope.launch {
        profileRepo.clearAll(); activityRepo.clear()
        _messages.tryEmit("Profiles and activity cleared")
    }

    fun message(text: String) { _messages.tryEmit(text) }

    enum class StartResult { STARTED, NEEDS_PERMISSIONS, NO_APPS }

    fun startEngine(): StartResult {
        refreshSystemState()
        if (!_permissions.value.allGranted) return StartResult.NEEDS_PERMISSIONS
        val installed = _apps.value.associateBy { it.app.packageName }
        val hasTarget = profiles.value.values.any { it.enabled && installed.containsKey(it.packageName) }
        if (!hasTarget) return StartResult.NO_APPS
        SessionManager.start(ctx)
        return StartResult.STARTED
    }

    fun stopEngine() = SessionManager.stop(ctx)
}
