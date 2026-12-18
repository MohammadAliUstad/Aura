package com.aura.fx.ui.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.aura.fx.service.NotificationWatcher

/** Every special access Aura can ask for, why, and how to grant it. */
enum class Perm(val title: String, val why: String, val runtime: String? = null) {
    OVERLAY("Display over other apps", "Draws the effects on top of everything: charging, edges, island, ring, panel, call theme."),
    NOTIFICATIONS_POST("Show notifications", "Android needs a small notification while effects run in the background.", Manifest.permission.POST_NOTIFICATIONS),
    LISTENER("Notification access", "Lights the edges for new notifications and shows what's playing on the island. Nothing leaves your phone."),
    PHONE("Phone state", "Knows when a call is ringing, to show your call theme.", Manifest.permission.READ_PHONE_STATE),
    ANSWER("Answer calls", "Lets the buttons on your call theme answer or decline.", Manifest.permission.ANSWER_PHONE_CALLS),
    WRITE_SETTINGS("Modify system settings", "Lets the panel change screen brightness."),
    DND("Do Not Disturb access", "Lets gestures switch the phone fully silent (otherwise it uses vibrate)."),
    BATTERY("Unrestricted battery", "Stops Android from closing the effects in the background.");

    fun granted(c: Context): Boolean = when (this) {
        OVERLAY -> Settings.canDrawOverlays(c)
        LISTENER -> NotificationWatcher.isEnabled(c)
        WRITE_SETTINGS -> Settings.System.canWrite(c)
        DND -> c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        BATTERY -> c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
        NOTIFICATIONS_POST -> Build.VERSION.SDK_INT < 33 ||
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        PHONE, ANSWER -> c.checkSelfPermission(runtime!!) == PackageManager.PERMISSION_GRANTED
    }

    /** The system screen to send the user to, for the accesses that aren't a runtime prompt. */
    fun settingsIntent(c: Context): Intent? {
        val pkg = Uri.parse("package:${c.packageName}")
        return when (this) {
            OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)
            LISTENER -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, NotificationWatcher.component(c).flattenToString())
            WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkg)
            DND -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            // A runtime permission Android won't ask for again: only the app's settings page can allow it
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        }
    }
}
