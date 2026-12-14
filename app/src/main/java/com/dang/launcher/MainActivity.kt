package com.dang.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.dang.launcher.core.common.LauncherRoleHelper
import com.dang.launcher.core.common.QuickControlsManager
import com.dang.launcher.core.design.DangLauncherTheme
import com.dang.launcher.domain.model.WeatherStatus
import com.dang.launcher.feature.home.HomeScreen
import com.dang.launcher.feature.home.HomeViewModel
import com.dang.launcher.feature.weather.WeatherRepository

class MainActivity : ComponentActivity() {

    private val homeViewModel: HomeViewModel by viewModels()

    private val roleHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        homeViewModel.refreshDefaultLauncherStatus()
        if (!LauncherRoleHelper.isDefaultLauncher(this)) {
            openDefaultHomeSettings()
        }
    }

    private val coarseLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val updated = homeViewModel.uiState.value.settings.copy(
                weatherLocation = WeatherRepository.USE_APPROXIMATE_LOCATION
            )
            homeViewModel.saveSettings(updated)
            homeViewModel.refreshWeather(WeatherRepository.USE_APPROXIMATE_LOCATION)
        }
    }

    private val headerImagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            homeViewModel.setHeaderBackgroundImage(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DangLauncherTheme {
                val uiState by homeViewModel.uiState.collectAsState()
                HomeScreen(
                    uiState = uiState,
                    loadAppIcon = homeViewModel::loadAppIcon,
                    onAppSlotClick = homeViewModel::onAppSlotClicked,
                    onEmergencyCallClick = homeViewModel::onEmergencyCallClicked,
                    onSettingsClick = homeViewModel::onSettingsClicked,
                    onCloseSettings = homeViewModel::closeSettingsScreen,
                    onSaveSettings = homeViewModel::saveSettings,
                    onUpdateSlot = homeViewModel::updateAppSlot,
                    onMoveSlot = homeViewModel::moveAppSlot,
                    onRestoreDefaults = homeViewModel::restoreDefaults,
                    onToggleFlashlight = homeViewModel::onToggleFlashlight,
                    onBrightnessChange = { percent ->
                        homeViewModel.onBrightnessChanged(percent)
                        if (!uiState.canWriteSystemBrightness) {
                            applyWindowBrightnessPreview(percent)
                        }
                    },
                    onRequestWriteSettingsPrompt = homeViewModel::requestWriteSettingsPrompt,
                    onDismissWriteSettingsPrompt = homeViewModel::dismissWriteSettingsPrompt,
                    onOpenWriteSettings = ::openWriteSettings,
                    onDismissStatusMessage = homeViewModel::dismissStatusMessage,
                    onSearchQueryChange = homeViewModel::onSearchQueryChanged,
                    onToggleIncludeSystemApps = homeViewModel::toggleIncludeSystemAppsInPicker,
                    onInstalledAppSelected = homeViewModel::onInstalledAppSelected,
                    onDismissAllApps = homeViewModel::dismissAllAppsModal,
                    onReassignUnavailableSlot = { slotId ->
                        homeViewModel.openAllApps(assigningSlotId = slotId)
                    },
                    onDismissUnavailablePrompt = homeViewModel::dismissUnavailablePrompt,
                    onRequestDefaultLauncher = ::requestDefaultLauncher,
                    onOpenHomeSettings = ::openDefaultHomeSettings,
                    onOpenAllAppsFromMenu = { homeViewModel.openAllApps(assigningSlotId = null) },
                    onRequestApproximateLocationForWeather = ::requestApproximateLocationForWeather,
                    onRefreshWeather = { loc ->
                        if (loc == null && uiState.weather.status == WeatherStatus.PERMISSION_REQUIRED) {
                            requestApproximateLocationForWeather()
                        } else {
                            homeViewModel.refreshWeather(loc)
                        }
                    },
                    onOpenAndroidSettings = ::openAndroidSettings,
                    onOpenAppBatterySettings = ::openAppDetailsSettings,
                    onPickHeaderBackgroundImage = ::pickHeaderBackgroundImage,
                    onClearHeaderBackgroundImage = homeViewModel::clearHeaderBackgroundImage
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.refreshDefaultLauncherStatus()
        homeViewModel.refreshWeatherIfStale()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeViewModel.dismissAllAppsModal()
        homeViewModel.closeSettingsScreen()
        homeViewModel.dismissUnavailablePrompt()
        homeViewModel.dismissWriteSettingsPrompt()
    }

    private fun applyWindowBrightnessPreview(percent: Int) {
        val attrs = window.attributes
        attrs.screenBrightness = (percent.coerceIn(5, 100) / 100f)
        window.attributes = attrs
    }

    private fun openWriteSettings() {
        runCatching {
            startActivity(QuickControlsManager(this).buildWriteSettingsIntent())
        }
    }

    private fun requestDefaultLauncher() {
        val roleIntent = LauncherRoleHelper.buildRoleHomeRequestIntent(this)
        if (roleIntent != null) {
            roleHomeLauncher.launch(roleIntent)
        } else {
            openDefaultHomeSettings()
        }
    }

    private fun openDefaultHomeSettings() {
        runCatching {
            startActivity(LauncherRoleHelper.buildDefaultHomeSettingsIntent(this))
        }
    }

    private fun openAndroidSettings() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun openAppDetailsSettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun pickHeaderBackgroundImage() {
        headerImagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun requestApproximateLocationForWeather() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val updated = homeViewModel.uiState.value.settings.copy(
                weatherLocation = WeatherRepository.USE_APPROXIMATE_LOCATION
            )
            homeViewModel.saveSettings(updated)
            homeViewModel.refreshWeather(WeatherRepository.USE_APPROXIMATE_LOCATION)
        } else {
            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}
