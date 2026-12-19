package com.danrey.liquidos.app.permissions

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.danrey.liquidos.design.components.GlassButton
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.StatusDot
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid

/** Each permission states what it is for, what LiquidOS does not do with it, and opens the right system screen. */
@Composable
fun PermissionsSection(state: PermissionState, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onChanged() }
    GlassSurface(Modifier.fillMaxWidth(), radius = 28.dp) {
        Column(Modifier.padding(vertical = 8.dp)) {
            PermRow(
                "Display over other apps", "Draws the glass frame and the Stop dock above apps you selected. Never intercepts touches.",
                state.overlay,
            ) { ctx.startActivity(PermissionChecker.overlayIntent(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PermRow(
                "Usage access", "Lets LiquidOS know which app is in front, so glass appears only for selected apps. App contents are never read.",
                state.usage,
            ) { ctx.startActivity(PermissionChecker.usageIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PermRow(
                "Notifications", "Shows the required notice (with a Stop button) while the engine runs.",
                state.notifications,
            ) {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else ctx.startActivity(PermissionChecker.notificationSettingsIntent(ctx))
            }
        }
    }
}

@Composable
private fun PermRow(title: String, why: String, granted: Boolean, onGrant: () -> Unit) {
    val c = LocalLiquid.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(if (granted) c.ok else c.warn, 7.dp)
                Spacer(Modifier.width(8.dp))
                Text(title, style = LiquidType.bodyStrong, color = c.text)
            }
            Text(why, style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(top = 4.dp, end = 12.dp))
        }
        if (granted) Text("Granted", style = LiquidType.caption, color = c.ok)
        else GlassButton("Grant", onGrant, Modifier.width(92.dp))
    }
}
