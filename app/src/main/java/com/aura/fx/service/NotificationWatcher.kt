package com.aura.fx.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Notification access powers edge lighting, island pop-ups, the caller's name on the call theme,
 * and (through MediaSessionManager) the now-playing island. Nothing is stored or sent anywhere.
 */
class NotificationWatcher : NotificationListenerService() {

    override fun onListenerConnected() {
        AuraEvents.emit(AuraEvent.ListenerConnected)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val isCall = n.category == Notification.CATEGORY_CALL

        if (isCall && title.isNotBlank()) AuraEvents.emit(AuraEvent.CallerName(title))

        // Skip silent, ongoing and group-summary updates: they would flash the edges constantly.
        val ongoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val summary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if ((ongoing && !isCall) || summary) return
        if (n.category == Notification.CATEGORY_TRANSPORT || n.category == Notification.CATEGORY_PROGRESS) return
        val ranking = Ranking()
        if (currentRanking?.getRanking(sbn.key, ranking) == true && ranking.importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return

        AuraEvents.emit(AuraEvent.Notification(sbn.packageName, title, text, n.color, isCall))
    }

    companion object {
        fun component(context: Context) = ComponentName(context, NotificationWatcher::class.java)

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            return flat.split(":").any { ComponentName.unflattenFromString(it) == component(context) }
        }
    }
}
