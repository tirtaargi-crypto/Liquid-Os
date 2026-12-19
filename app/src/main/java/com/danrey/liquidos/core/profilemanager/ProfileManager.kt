package com.danrey.liquidos.core.profilemanager

import com.danrey.liquidos.core.appdetector.InstalledApp
import com.danrey.liquidos.core.compatibility.CompatStatus
import com.danrey.liquidos.core.compatibility.Compatibility
import com.danrey.liquidos.data.repositories.ActivityRepository
import com.danrey.liquidos.data.repositories.ProfileRepository

class ProfileManager(
    private val repo: ProfileRepository,
    private val activity: ActivityRepository,
) {
    /** Returns false (and changes nothing) when the app is BLOCKED. */
    suspend fun setEnabled(
        app: InstalledApp,
        compat: Compatibility,
        current: AppProfile?,
        enabled: Boolean,
        suggestedTint: Int?,
    ): Boolean {
        if (enabled && compat.status == CompatStatus.BLOCKED) return false
        val base = current ?: AppProfile(app.packageName, tint = suggestedTint ?: 0xFF8AB4FF.toInt())
        repo.upsert(base.copy(enabled = enabled))
        activity.add(if (enabled) "Enabled glass for ${app.label}" else "Disabled glass for ${app.label}")
        return true
    }

    suspend fun update(profile: AppProfile) = repo.upsert(profile)
}
