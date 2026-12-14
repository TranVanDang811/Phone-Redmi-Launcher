package com.dang.launcher.feature.home

import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.BatteryInfo
import com.dang.launcher.domain.model.DefaultAppSlots
import com.dang.launcher.domain.model.InstalledApp
import com.dang.launcher.domain.model.LauncherSettings
import com.dang.launcher.domain.model.WeatherInfo

data class UnavailableSlotPrompt(
    val slot: AppSlot,
    val reason: String
)

data class HomeUiState(
    val timeText: String = "--:--",
    val dayAndDateText: String = "",
    val battery: BatteryInfo = BatteryInfo(),
    val weather: WeatherInfo = WeatherInfo(),
    val isFlashlightOn: Boolean = false,
    val hasFlashlight: Boolean = true,
    val brightnessPercent: Int = 50,
    val canWriteSystemBrightness: Boolean = false,
    val showWriteSettingsPrompt: Boolean = false,
    val appSlots: List<AppSlot> = DefaultAppSlots.items,
    val settings: LauncherSettings = LauncherSettings(),
    val isDefaultLauncher: Boolean = false,
    val showSettingsScreen: Boolean = false,
    val showAllAppsModal: Boolean = false,
    val includeSystemAppsInPicker: Boolean = false,
    val assigningSlotId: Int? = null,
    val installedApps: List<InstalledApp> = emptyList(),
    val allAppsSearchQuery: String = "",
    val unavailableSlotPrompt: UnavailableSlotPrompt? = null,
    val statusMessage: String? = null
)
