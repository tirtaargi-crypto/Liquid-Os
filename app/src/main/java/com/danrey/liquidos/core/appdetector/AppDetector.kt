package com.danrey.liquidos.core.appdetector

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isGame: Boolean,
)

/** Lists launchable apps. Nothing here leaves the device. */
class AppDetector(context: Context) {
    private val ctx = context.applicationContext
    private val pm: PackageManager = ctx.packageManager

    suspend fun installed(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(launcher, 0)
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != ctx.packageName }
            .distinctBy { it.packageName }
            .map { describe(it) }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun describe(packageName: String): InstalledApp? =
        runCatching { describe(pm.getApplicationInfo(packageName, 0)) }.getOrNull()

    private fun describe(info: ApplicationInfo) = InstalledApp(
        packageName = info.packageName,
        label = pm.getApplicationLabel(info).toString(),
        isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
        isGame = info.category == ApplicationInfo.CATEGORY_GAME,
    )
}

object AppIconLoader {
    private val cache = LruCache<String, ImageBitmap>(96)

    fun cached(pkg: String): ImageBitmap? = cache.get(pkg)

    suspend fun load(pm: PackageManager, pkg: String, px: Int = 96): ImageBitmap? {
        cache.get(pkg)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching { pm.getApplicationIcon(pkg).toBitmap(px, px).asImageBitmap() }.getOrNull()
        }?.also { cache.put(pkg, it) }
    }
}
