package com.danrey.liquidos.engine.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.danrey.liquidos.MainActivity
import com.danrey.liquidos.R
import com.danrey.liquidos.app.permissions.PermissionChecker
import com.danrey.liquidos.core.appdetector.AppDetector
import com.danrey.liquidos.core.appdetector.ForegroundWatcher
import com.danrey.liquidos.core.compatibility.CompatStatus
import com.danrey.liquidos.core.compatibility.CompatibilityEngine
import com.danrey.liquidos.core.performance.PerfSnapshot
import com.danrey.liquidos.core.performance.PerformanceManager
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.sessionmanager.SessionManager
import com.danrey.liquidos.core.sessionmanager.SessionState
import com.danrey.liquidos.data.datastore.AppSettings
import com.danrey.liquidos.data.repositories.ActivityRepository
import com.danrey.liquidos.data.repositories.ProfileRepository
import com.danrey.liquidos.data.repositories.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The engine loop. Runs as a foreground service only while the user has started it, polls the
 * foreground app (paused while the screen is off), and shows glass only for enabled, non-blocked apps.
 */
class LiquidService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loop: Job? = null

    private lateinit var overlay: OverlayController
    private lateinit var watcher: ForegroundWatcher
    private lateinit var detector: AppDetector
    private lateinit var perf: PerformanceManager
    private val compat = CompatibilityEngine()
    private lateinit var activity: ActivityRepository

    @Volatile private var profiles: Map<String, AppProfile> = emptyMap()
    @Volatile private var settings = AppSettings()
    @Volatile private var screenOn = true
    private var snap: PerfSnapshot? = null
    private var snapAt = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            screenOn = i.action != Intent.ACTION_SCREEN_OFF
            if (!screenOn) overlay.hide(animate = false)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        if (loop == null) {
            enterForeground()
            overlay = OverlayController(this)
            watcher = ForegroundWatcher(this)
            detector = AppDetector(this)
            perf = PerformanceManager(this)
            activity = ActivityRepository(this)
            registerReceiver(screenReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON)
            })
            SessionManager.publish(SessionState.Running(null, null))
            scope.launch { activity.add("Engine started") }
            scope.launch { ProfileRepository(this@LiquidService).profiles.collect { profiles = it } }
            scope.launch { SettingsRepository(this@LiquidService).settings.collect { settings = it } }
            loop = scope.launch { runLoop() }
        }
        return START_NOT_STICKY // never restarts on its own; the user decides when it runs
    }

    private suspend fun runLoop() {
        var lastPkg: String? = null
        while (scope.isActive) {
            if (!screenOn) { delay(2_000); continue }
            if (!PermissionChecker.hasOverlay(this) || !PermissionChecker.hasUsageAccess(this)) {
                activity.add("Engine stopped: a required permission was removed")
                stopSelf(); return
            }
            val fg = watcher.poll()
            val profile = fg?.let { profiles[it] }?.takeIf { it.enabled }
            val app = if (profile != null && fg != null) detector.describe(fg) else null
            val allowed = app != null && compat.evaluate(app).status != CompatStatus.BLOCKED

            if (profile != null && app != null && allowed) {
                val s = currentSnapshot()
                val q = PerformanceManager.resolve(profile.quality ?: settings.quality, s)
                val ok = withContext(Dispatchers.Main) {
                    overlay.show(app.packageName, app.label, profile, q, s.windowBlur,
                        profile.animation && settings.animations) { stopSelf() }
                }
                if (!ok) { activity.add("Engine stopped: Android refused the overlay"); stopSelf(); return }
                if (lastPkg != app.packageName) {
                    lastPkg = app.packageName
                    SessionManager.publish(SessionState.Running(app.packageName, app.label))
                    activity.add("Glass active on ${app.label}")
                }
            } else {
                withContext(Dispatchers.Main) { overlay.hide(settings.animations) }
                if (lastPkg != null) { lastPkg = null; SessionManager.publish(SessionState.Running(null, null)) }
            }
            delay(if (profile != null) 1_200 else 1_800)
        }
    }

    private fun currentSnapshot(): PerfSnapshot {
        val now = System.currentTimeMillis()
        val cached = snap
        if (cached == null || now - snapAt > 10_000) { snap = perf.snapshot(); snapAt = now }
        return snap!!
    }

    private fun enterForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "LiquidOS engine", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, LiquidService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_liquid)
            .setContentTitle("LiquidOS engine is running")
            .setContentText("Glass shows only while a selected app is open.")
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, n)
    }

    override fun onDestroy() {
        scope.cancel()
        if (::overlay.isInitialized) overlay.hide(animate = false)
        runCatching { unregisterReceiver(screenReceiver) }
        SessionManager.publish(SessionState.Idle)
        if (::activity.isInitialized) {
            val repo = activity
            CoroutineScope(Dispatchers.IO).launch { repo.add("Engine stopped") }
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.danrey.liquidos.START"
        const val ACTION_STOP = "com.danrey.liquidos.STOP"
        private const val CHANNEL = "engine"
        private const val NOTIF_ID = 1001
    }
}
