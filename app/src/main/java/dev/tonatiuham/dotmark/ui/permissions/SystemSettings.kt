package dev.tonatiuham.dotmark.ui.permissions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * The system "Acceso a todos los archivos" screen of this package (spec 04 section 3.1, ADR-008). The package goes in
 * the data URI, so the screen opens on the app's own switch and not on the list of all apps.
 */
fun allFilesAccessIntent(packageName: String): Intent =
    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))

/** The system notification settings of this package, where the user can allow what the runtime request refused. */
fun appNotificationSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)

/** True when the system blocks this app's notifications (the switch of the app or, from API 33, the runtime permission). */
fun notificationsBlocked(context: Context): Boolean =
    !NotificationManagerCompat.from(context).areNotificationsEnabled()

/**
 * Opens [intent] from [context]. A phone without that system screen throws [ActivityNotFoundException]; it is caught so
 * a settings button never crashes the app (the screen is simply not shown).
 */
fun Context.startSystemSettings(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No such system screen on this device: nothing to open.
    }
}
