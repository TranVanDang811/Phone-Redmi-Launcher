package com.dang.launcher.domain.model

/**
 * Minimal in-memory summary of an active notification for the white notification card.
 */
data class NotificationItem(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val content: String,
    val timestampMillis: Long
)
