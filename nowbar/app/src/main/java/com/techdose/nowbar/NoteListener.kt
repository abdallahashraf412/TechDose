package com.techdose.nowbar

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

data class Note(
    val key: String, val pkg: String, val app: String, val title: String, val text: String,
    val open: PendingIntent?
)

class NoteListener : NotificationListenerService() {
    companion object {
        @Volatile var latest: Note? = null
    }

    override fun onListenerConnected() {
        latest = activeNotifications?.sortedBy { it.postTime }?.mapNotNull { toNote(it) }?.lastOrNull()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        toNote(sbn)?.let { latest = it }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (latest?.key == sbn.key) latest = null
    }

    private fun toNote(s: StatusBarNotification): Note? {
        val n = s.notification
        if (s.packageName == packageName || s.isOngoing) return null
        if (s.packageName in AppsActivity.blocked(this)) return null
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (n.category == Notification.CATEGORY_TRANSPORT) return null
        if (n.visibility == Notification.VISIBILITY_SECRET) return null
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return null
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val app = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(s.packageName, 0)).toString()
        } catch (e: Exception) {
            Lang.tr(this, "إشعار", "Notification")
        }
        return Note(s.key, s.packageName, app, title, text, n.contentIntent)
    }
}
