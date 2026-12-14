package com.dang.launcher.domain.model

enum class ThemeMode {
    LIGHT,
    HIGH_CONTRAST
}

/**
 * User-configurable appearance and senior-mode preferences.
 * Persisted via DataStore Preferences.
 */
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val fontScale: Float = 1.0f,
    val iconSizeDp: Int = 44,
    val tileHeightDp: Int = 112,
    val tileCornerRadiusDp: Int = 20,
    val tileSpacingDp: Int = 10,
    val headerCompact: Boolean = false,
    val headerBackgroundImagePath: String = "",
    val gridColumns: Int = 2,
    val backgroundColorHex: Long = 0xFFF3F4F6,
    val showNotifications: Boolean = true,
    val showWeather: Boolean = true,
    val weatherLocation: String = "__APPROXIMATE_LOCATION__",
    val seniorModeEnabled: Boolean = true,
    val highContrastEnabled: Boolean = false,
    val reduceMotionEnabled: Boolean = true,
    val confirmImportantActions: Boolean = true,
    val showEmergencyCallButton: Boolean = false,
    val emergencyContactName: String = "Người thân",
    val emergencyPhoneNumber: String = ""
) {
    fun normalized(): LauncherSettings = copy(
        fontScale = fontScale.coerceIn(0.85f, 1.5f),
        iconSizeDp = iconSizeDp.coerceIn(32, 64),
        tileHeightDp = tileHeightDp.coerceIn(92, 160),
        tileCornerRadiusDp = tileCornerRadiusDp.coerceIn(8, 28),
        tileSpacingDp = tileSpacingDp.coerceIn(6, 20),
        gridColumns = gridColumns.coerceIn(1, 3)
    )
}
