package com.dang.launcher.feature.home

import android.app.Application
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dang.launcher.core.common.DeviceStatusMonitor
import com.dang.launcher.core.common.HeaderImageStorage
import com.dang.launcher.core.common.LauncherRoleHelper
import com.dang.launcher.core.common.QuickControlsManager
import com.dang.launcher.data.local.InstalledAppsManager
import com.dang.launcher.data.local.LaunchResult
import com.dang.launcher.data.preferences.LauncherPreferencesRepository
import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.InstalledApp
import com.dang.launcher.domain.model.LauncherSettings
import com.dang.launcher.domain.model.WeatherInfo
import com.dang.launcher.domain.model.WeatherStatus
import com.dang.launcher.feature.weather.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the 3-zone senior home screen and settings coordination.
 * Persists all slot and appearance changes via LauncherPreferencesRepository.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val deviceStatusMonitor = DeviceStatusMonitor(appContext)
    private val quickControlsManager = QuickControlsManager(appContext)
    private val installedAppsManager = InstalledAppsManager(appContext)
    private val preferencesRepository = LauncherPreferencesRepository(appContext)
    private val weatherRepository = WeatherRepository(appContext)

    private var lastFetchedWeatherLocation: String? = null

    private val _uiState = MutableStateFlow(
        HomeUiState(
            timeText = DeviceStatusMonitor.readCurrentClockAndDate().timeText,
            dayAndDateText = DeviceStatusMonitor.readCurrentClockAndDate().dayAndDateText,
            isDefaultLauncher = LauncherRoleHelper.isDefaultLauncher(appContext),
            hasFlashlight = quickControlsManager.hasFlashlight(),
            brightnessPercent = quickControlsManager.readBrightnessPercent(),
            canWriteSystemBrightness = quickControlsManager.canWriteSystemSettings()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.dataFlow.collect { persisted ->
                _uiState.update {
                    it.copy(
                        settings = persisted.settings,
                        appSlots = persisted.appSlots
                    )
                }
                val loc = persisted.settings.weatherLocation
                if (persisted.settings.showWeather && loc.isNotBlank() && loc != lastFetchedWeatherLocation) {
                    lastFetchedWeatherLocation = loc
                    refreshWeather(loc)
                } else if (!persisted.settings.showWeather || loc.isBlank()) {
                    lastFetchedWeatherLocation = null
                    _uiState.update { it.copy(weather = WeatherInfo(status = WeatherStatus.UNAVAILABLE)) }
                }
            }
        }
        viewModelScope.launch {
            quickControlsManager.observeTorchState().collect { enabled ->
                _uiState.update { it.copy(isFlashlightOn = enabled) }
            }
        }
        viewModelScope.launch {
            deviceStatusMonitor.observePackageChanges().collect {
                if (_uiState.value.showAllAppsModal) {
                    val includeSystem = if (_uiState.value.assigningSlotId != null) {
                        _uiState.value.includeSystemAppsInPicker
                    } else {
                        true
                    }
                    loadInstalledApps(includeSystemApps = includeSystem)
                }
            }
        }
        viewModelScope.launch {
            deviceStatusMonitor.observeClockAndDate().collect { clockDate ->
                _uiState.update {
                    it.copy(
                        timeText = clockDate.timeText,
                        dayAndDateText = clockDate.dayAndDateText
                    )
                }
            }
        }
        viewModelScope.launch {
            deviceStatusMonitor.observeBattery().collect { battery ->
                _uiState.update { it.copy(battery = battery) }
            }
        }
    }

    fun refreshDefaultLauncherStatus() {
        val isDefault = LauncherRoleHelper.isDefaultLauncher(appContext)
        val canWrite = quickControlsManager.canWriteSystemSettings()
        val brightness = quickControlsManager.readBrightnessPercent()
        _uiState.update {
            it.copy(
                isDefaultLauncher = isDefault,
                canWriteSystemBrightness = canWrite,
                brightnessPercent = brightness
            )
        }
    }

    fun onToggleFlashlight() {
        val target = !_uiState.value.isFlashlightOn
        val success = quickControlsManager.setFlashlight(target)
        if (success) {
            _uiState.update { it.copy(isFlashlightOn = target) }
        } else {
            _uiState.update {
                it.copy(statusMessage = "Không thể bật/tắt đèn pin trên thiết bị này.")
            }
        }
    }

    fun onBrightnessChanged(percent: Int) {
        val clamped = percent.coerceIn(5, 100)
        _uiState.update { it.copy(brightnessPercent = clamped) }
        quickControlsManager.setSystemBrightnessPercent(clamped)
    }

    fun requestWriteSettingsPrompt() {
        _uiState.update { it.copy(showWriteSettingsPrompt = true) }
    }

    fun dismissWriteSettingsPrompt() {
        _uiState.update { it.copy(showWriteSettingsPrompt = false) }
    }

    fun refreshWeatherIfStale() {
        val state = _uiState.value
        if (!state.settings.showWeather) return
        val loc = state.settings.weatherLocation.trim()
        if (loc.isEmpty()) return

        val lastUpdated = state.weather.lastUpdatedMillis ?: 0L
        val fifteenMinutesMs = 15L * 60L * 1000L
        val isStale = state.weather.status != WeatherStatus.READY ||
            (System.currentTimeMillis() - lastUpdated) >= fifteenMinutesMs
        if (isStale && state.weather.status != WeatherStatus.LOADING) {
            refreshWeather(loc)
        }
    }

    fun refreshWeather(locationOverride: String? = null) {
        val targetLocation = (locationOverride ?: _uiState.value.settings.weatherLocation).trim()
        if (targetLocation.isEmpty()) {
            _uiState.update {
                it.copy(
                    weather = WeatherInfo(status = WeatherStatus.UNAVAILABLE),
                    statusMessage = "Chưa nhập địa điểm thời tiết trong Cài đặt."
                )
            }
            return
        }
        _uiState.update {
            it.copy(weather = it.weather.copy(status = WeatherStatus.LOADING))
        }
        viewModelScope.launch {
            val result = weatherRepository.fetchWeather(targetLocation)
            _uiState.update { it.copy(weather = result) }
        }
    }

    fun onAppSlotClicked(slot: AppSlot) {
        if (slot.packageName == AppSlot.LAUNCHER_SETTINGS_PACKAGE ||
            (slot.iconIdentifier == "settings" && slot.packageName == null)
        ) {
            onSettingsClicked()
            return
        }
        when (val result = installedAppsManager.launchSlot(slot)) {
            LaunchResult.Success -> Unit
            LaunchResult.OpenAllApps -> openAllApps(assigningSlotId = null)
            is LaunchResult.AppUnavailable -> {
                _uiState.update {
                    it.copy(
                        unavailableSlotPrompt = UnavailableSlotPrompt(
                            slot = result.slot,
                            reason = result.reason
                        )
                    )
                }
            }
        }
    }

    fun onEmergencyCallClicked() {
        val phone = _uiState.value.settings.emergencyPhoneNumber.trim()
        val dialIntent = if (phone.isNotEmpty()) {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        } else {
            Intent(Intent.ACTION_DIAL)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching {
            appContext.startActivity(dialIntent)
            true
        }.getOrDefault(false)
        if (!started) {
            _uiState.update {
                it.copy(statusMessage = "Không mở được ứng dụng Điện thoại.")
            }
        }
    }

    fun openAllApps(assigningSlotId: Int? = null) {
        val includeSystem = if (assigningSlotId != null) {
            _uiState.value.includeSystemAppsInPicker
        } else {
            true
        }
        _uiState.update {
            it.copy(
                showAllAppsModal = true,
                assigningSlotId = assigningSlotId,
                allAppsSearchQuery = "",
                unavailableSlotPrompt = null
            )
        }
        loadInstalledApps(includeSystemApps = includeSystem)
    }

    fun toggleIncludeSystemAppsInPicker(include: Boolean) {
        _uiState.update { it.copy(includeSystemAppsInPicker = include) }
        loadInstalledApps(includeSystemApps = include)
    }

    private fun loadInstalledApps(includeSystemApps: Boolean) {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                installedAppsManager.getLaunchableApps(includeSystemApps = includeSystemApps)
            }
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(allAppsSearchQuery = query) }
    }

    fun onInstalledAppSelected(app: InstalledApp) {
        val targetSlotId = _uiState.value.assigningSlotId
        if (targetSlotId != null) {
            val updatedSlots = _uiState.value.appSlots.map { slot ->
                if (slot.id == targetSlotId) {
                    slot.copy(packageName = app.packageName, label = app.label)
                } else {
                    slot
                }
            }
            _uiState.update {
                it.copy(
                    appSlots = updatedSlots,
                    showAllAppsModal = false,
                    assigningSlotId = null,
                    statusMessage = "Đã gán \"${app.label}\" vào ô ứng dụng."
                )
            }
            viewModelScope.launch {
                preferencesRepository.saveAppSlots(updatedSlots)
            }
        } else {
            _uiState.update { it.copy(showAllAppsModal = false) }
            val launched = installedAppsManager.launchPackage(app.packageName)
            if (!launched) {
                _uiState.update {
                    it.copy(statusMessage = "Không thể mở \"${app.label}\".")
                }
            }
        }
    }

    fun updateAppSlot(updated: AppSlot) {
        val updatedSlots = _uiState.value.appSlots.map { slot ->
            if (slot.id == updated.id) updated else slot
        }.sortedBy { it.position }
        _uiState.update { it.copy(appSlots = updatedSlots) }
        viewModelScope.launch {
            preferencesRepository.saveAppSlots(updatedSlots)
        }
    }

    fun moveAppSlot(slotId: Int, direction: Int) {
        val sorted = _uiState.value.appSlots.sortedBy { it.position }.toMutableList()
        val index = sorted.indexOfFirst { it.id == slotId }
        if (index < 0) return
        val targetIndex = index + direction
        if (targetIndex !in sorted.indices) return

        val current = sorted[index]
        val swapWith = sorted[targetIndex]
        sorted[index] = swapWith.copy(position = index)
        sorted[targetIndex] = current.copy(position = targetIndex)

        _uiState.update { it.copy(appSlots = sorted) }
        viewModelScope.launch {
            preferencesRepository.saveAppSlots(sorted)
        }
    }

    fun saveSettings(newSettings: LauncherSettings) {
        val normalized = newSettings.normalized()
        _uiState.update {
            it.copy(
                settings = normalized,
                statusMessage = "Đã lưu cài đặt giao diện."
            )
        }
        viewModelScope.launch {
            preferencesRepository.saveSettings(normalized)
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            HeaderImageStorage.deleteSavedImage(appContext)
            preferencesRepository.restoreDefaults()
            _uiState.update {
                it.copy(statusMessage = "Đã khôi phục cài đặt mặc định.")
            }
        }
    }

    fun setHeaderBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = HeaderImageStorage.saveFromUri(appContext, uri)
            if (savedPath != null) {
                val updated = _uiState.value.settings.copy(headerBackgroundImagePath = savedPath)
                preferencesRepository.saveSettings(updated)
                _uiState.update {
                    it.copy(
                        settings = updated,
                        statusMessage = "Đã cập nhật ảnh nền Header."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(statusMessage = "Không thể đọc ảnh đã chọn.")
                }
            }
        }
    }

    fun clearHeaderBackgroundImage() {
        viewModelScope.launch {
            HeaderImageStorage.deleteSavedImage(appContext)
            val updated = _uiState.value.settings.copy(headerBackgroundImagePath = "")
            preferencesRepository.saveSettings(updated)
            _uiState.update {
                it.copy(
                    settings = updated,
                    statusMessage = "Đã xóa ảnh nền Header."
                )
            }
        }
    }

    fun dismissAllAppsModal() {
        _uiState.update {
            it.copy(
                showAllAppsModal = false,
                assigningSlotId = null,
                allAppsSearchQuery = ""
            )
        }
    }

    fun dismissUnavailablePrompt() {
        _uiState.update { it.copy(unavailableSlotPrompt = null) }
    }

    fun loadAppIcon(packageName: String): Drawable? =
        installedAppsManager.loadAppIcon(packageName)

    fun onSettingsClicked() {
        refreshDefaultLauncherStatus()
        _uiState.update { it.copy(showSettingsScreen = true) }
    }

    fun closeSettingsScreen() {
        _uiState.update { it.copy(showSettingsScreen = false) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
