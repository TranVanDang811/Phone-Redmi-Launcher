package com.dang.launcher.domain.model

/**
 * Represents a launchable application installed on the device.
 */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean
)
