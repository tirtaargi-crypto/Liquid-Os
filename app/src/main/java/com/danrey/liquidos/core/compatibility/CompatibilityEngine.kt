package com.danrey.liquidos.core.compatibility

import com.danrey.liquidos.core.appdetector.InstalledApp

enum class CompatStatus { SUPPORTED, LIMITED, BLOCKED }

data class Compatibility(val status: CompatStatus, val reason: String)

/**
 * Decides, per app, what LiquidOS is willing to do. BLOCKED apps can never be enabled:
 * system security surfaces and apps that handle money or credentials.
 */
class CompatibilityEngine {

    fun evaluate(app: InstalledApp): Compatibility {
        val pkg = app.packageName.lowercase()
        val name = app.label.lowercase()

        if (pkg in BLOCKED_PACKAGES || BLOCKED_PREFIXES.any { pkg.startsWith(it) }) {
            return Compatibility(CompatStatus.BLOCKED, "System security component. LiquidOS never overlays it.")
        }
        if (SENSITIVE_KEYWORDS.any { pkg.contains(it) || name.contains(it) }) {
            return Compatibility(CompatStatus.BLOCKED, "Looks like a payment or credential app. LiquidOS never overlays these.")
        }
        if (app.isGame) {
            return Compatibility(CompatStatus.LIMITED, "Game: the overlay adds GPU load, so only the light frame is recommended.")
        }
        if (app.isSystem) {
            return Compatibility(CompatStatus.LIMITED, "System app: behaviour can vary between devices.")
        }
        return Compatibility(CompatStatus.SUPPORTED, "Glass frame, tint and control dock are supported.")
    }

    private companion object {
        val BLOCKED_PACKAGES = setOf(
            "com.android.settings", "com.android.vending", "com.android.packageinstaller",
            "com.google.android.packageinstaller", "com.google.android.permissioncontroller",
            "com.android.permissioncontroller", "com.android.systemui", "com.google.android.gms",
            "com.google.android.apps.walletnfcrel", "com.samsung.android.spay",
        )
        val BLOCKED_PREFIXES = listOf("com.android.settings.", "com.android.providers.")
        val SENSITIVE_KEYWORDS = listOf(
            "bank", "wallet", "authenticator", "password", "keepass", "bitwarden", "vault", "paypal", "gopay",
        )
    }
}
