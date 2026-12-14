package com.dang.launcher.service.notification

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dang.launcher.domain.model.NotificationItem

/**
 * Reads active user-facing notifications when Notification Access is granted.
 * Filters out ongoing background services and group summaries to keep the card calm.
 */
class DangNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationStore.clear()
    }

    private fun refreshActiveNotifications() {
        val current = runCatching { activeNotifications }.getOrNull() ?: return
        val ownPkg = packageName
        val items = current
            .asSequence()
            .filter { sbn ->
                if (sbn.packageName == ownPkg) return@filter false
                val n = sbn.notification ?: return@filter false
                val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0
                val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isOngoing && !isGroupSummary
            }
            .map { sbn ->
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                NotificationItem(
                    id = sbn.key ?: "${sbn.packageName}_${sbn.id}",
                    packageName = sbn.packageName,
                    appName = resolveAppName(sbn.packageName),
                    title = title,
                    content = text.ifEmpty { title }.take(120),
                    timestampMillis = sbn.postTime
                )
            }
            .filter { it.title.isNotEmpty() || it.content.isNotEmpty() }
            .toList()

        NotificationStore.updateAll(items)
    }

    private fun resolveAppName(targetPackage: String): String {
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    targetPackage,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(targetPackage, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(targetPackage)
    }
}
