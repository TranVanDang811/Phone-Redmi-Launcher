package com.dang.launcher.service.notification

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.dang.launcher.domain.model.NotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ephemeral in-memory store for active notifications.
 * Intentionally does NOT persist notification content to disk for privacy.
 */
object NotificationStore {

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    fun updateAll(items: List<NotificationItem>) {
        _notifications.value = items
            .sortedByDescending { it.timestampMillis }
            .take(10)
    }

    fun clear() {
        _notifications.value = emptyList()
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, DangNotificationListenerService::class.java)
        return flat.split(":").any { token ->
            ComponentName.unflattenFromString(token) == expected
        }
    }

    fun buildNotificationAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
