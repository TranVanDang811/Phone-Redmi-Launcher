package com.dang.launcher.domain.model

/**
 * Real-time battery state read from Android's battery sticky broadcast / BatteryManager.
 */
data class BatteryInfo(
    val percentage: Int? = null,
    val isCharging: Boolean = false
)
