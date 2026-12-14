package com.dang.launcher.domain.model

/**
 * Represents one tile in the 8-slot senior home grid.
 *
 * @property id Stable slot identifier (0..7).
 * @property label Display name shown under the icon.
 * @property packageName Target Android package name when bound, or null if not yet bound.
 * @property iconIdentifier Logical icon key mapped to a vector icon in the UI layer.
 * @property backgroundColor ARGB tile background color chosen for high contrast.
 * @property contentColor ARGB foreground color for icon and label.
 * @property position Grid index (0..7).
 * @property enabled Whether the slot is active.
 */
data class AppSlot(
    val id: Int,
    val label: String,
    val packageName: String? = null,
    val iconIdentifier: String,
    val backgroundColor: Long,
    val contentColor: Long = 0xFFFFFFFF,
    val position: Int,
    val enabled: Boolean = true
) {
    companion object {
        const val LAUNCHER_SETTINGS_PACKAGE = "__DANG_LAUNCHER_SETTINGS__"
    }
}

/**
 * Default 8-slot configuration tailored for senior users in Vietnam.
 * Package names are intentionally left null here so they can be resolved
 * dynamically from PackageManager in Phase 3/4 rather than hardcoded.
 */
object DefaultAppSlots {
    val items: List<AppSlot> = listOf(
        AppSlot(
            id = 0,
            label = "Điện thoại",
            iconIdentifier = "phone",
            backgroundColor = 0xFF15803D, // Deep Green
            position = 0
        ),
        AppSlot(
            id = 1,
            label = "Tin nhắn",
            iconIdentifier = "message",
            backgroundColor = 0xFF1D4ED8, // Deep Blue
            position = 1
        ),
        AppSlot(
            id = 2,
            label = "Máy ảnh",
            iconIdentifier = "camera",
            backgroundColor = 0xFF374151, // Charcoal Slate
            position = 2
        ),
        AppSlot(
            id = 3,
            label = "Thư viện",
            iconIdentifier = "gallery",
            backgroundColor = 0xFFB45309, // Warm Amber
            position = 3
        ),
        AppSlot(
            id = 4,
            label = "Zalo",
            iconIdentifier = "zalo",
            backgroundColor = 0xFF0284C7, // Zalo Blue
            position = 4
        ),
        AppSlot(
            id = 5,
            label = "Chrome",
            iconIdentifier = "browser",
            backgroundColor = 0xFFDC2626, // High-contrast Red
            position = 5
        ),
        AppSlot(
            id = 6,
            label = "Cài đặt",
            packageName = AppSlot.LAUNCHER_SETTINGS_PACKAGE,
            iconIdentifier = "settings",
            backgroundColor = 0xFF0F766E, // Teal
            position = 6
        ),
        AppSlot(
            id = 7,
            label = "Ứng dụng khác",
            iconIdentifier = "apps",
            backgroundColor = 0xFF6D28D9, // Deep Purple
            position = 7
        )
    )
}
