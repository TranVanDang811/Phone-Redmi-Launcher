package com.dang.launcher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.DefaultAppSlots
import com.dang.launcher.domain.model.LauncherSettings
import com.dang.launcher.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dang_launcher_prefs"
)

data class LauncherPersistedData(
    val settings: LauncherSettings = LauncherSettings(),
    val appSlots: List<AppSlot> = DefaultAppSlots.items
)

/**
 * Persists LauncherSettings and the 8 AppSlot configurations using DataStore Preferences.
 * Includes schema versioning for safe future migrations.
 */
class LauncherPreferencesRepository(private val context: Context) {

    val dataFlow: Flow<LauncherPersistedData> = context.launcherDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            LauncherPersistedData(
                settings = readSettings(prefs),
                appSlots = readSlots(prefs)
            )
        }

    suspend fun saveSettings(settings: LauncherSettings) {
        val normalized = settings.normalized()
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME_MODE] = normalized.themeMode.name
            prefs[Keys.FONT_SCALE] = normalized.fontScale
            prefs[Keys.ICON_SIZE_DP] = normalized.iconSizeDp
            prefs[Keys.TILE_HEIGHT_DP] = normalized.tileHeightDp
            prefs[Keys.TILE_CORNER_RADIUS_DP] = normalized.tileCornerRadiusDp
            prefs[Keys.TILE_SPACING_DP] = normalized.tileSpacingDp
            prefs[Keys.HEADER_COMPACT] = normalized.headerCompact
            prefs[Keys.HEADER_BACKGROUND_IMAGE_PATH] = normalized.headerBackgroundImagePath
            prefs[Keys.GRID_COLUMNS] = normalized.gridColumns
            prefs[Keys.BACKGROUND_COLOR_HEX] = normalized.backgroundColorHex
            prefs[Keys.SHOW_NOTIFICATIONS] = normalized.showNotifications
            prefs[Keys.SHOW_WEATHER] = normalized.showWeather
            prefs[Keys.WEATHER_LOCATION] = normalized.weatherLocation
            prefs[Keys.SENIOR_MODE_ENABLED] = normalized.seniorModeEnabled
            prefs[Keys.HIGH_CONTRAST_ENABLED] = normalized.highContrastEnabled
            prefs[Keys.REDUCE_MOTION_ENABLED] = normalized.reduceMotionEnabled
            prefs[Keys.CONFIRM_IMPORTANT_ACTIONS] = normalized.confirmImportantActions
            prefs[Keys.SHOW_EMERGENCY_CALL] = normalized.showEmergencyCallButton
            prefs[Keys.EMERGENCY_CONTACT_NAME] = normalized.emergencyContactName
            prefs[Keys.EMERGENCY_PHONE_NUMBER] = normalized.emergencyPhoneNumber
        }
    }

    suspend fun saveAppSlots(slots: List<AppSlot>) {
        val serialized = serializeAppSlots(slots)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.APP_SLOTS_JSON] = serialized
        }
    }

    suspend fun restoreDefaults() {
        context.launcherDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
        }
    }

    private fun readSettings(prefs: Preferences): LauncherSettings {
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.LIGHT)
        val schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: 1
        val rawLocation = prefs[Keys.WEATHER_LOCATION]
        val resolvedLocation = if (schemaVersion < 3 && rawLocation.isNullOrBlank()) {
            "__APPROXIMATE_LOCATION__"
        } else {
            rawLocation ?: "__APPROXIMATE_LOCATION__"
        }
        return LauncherSettings(
            themeMode = themeMode,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            iconSizeDp = prefs[Keys.ICON_SIZE_DP] ?: 44,
            tileHeightDp = prefs[Keys.TILE_HEIGHT_DP] ?: 112,
            tileCornerRadiusDp = prefs[Keys.TILE_CORNER_RADIUS_DP] ?: 20,
            tileSpacingDp = prefs[Keys.TILE_SPACING_DP] ?: 10,
            headerCompact = prefs[Keys.HEADER_COMPACT] ?: false,
            headerBackgroundImagePath = prefs[Keys.HEADER_BACKGROUND_IMAGE_PATH] ?: "",
            gridColumns = prefs[Keys.GRID_COLUMNS] ?: 2,
            backgroundColorHex = prefs[Keys.BACKGROUND_COLOR_HEX] ?: 0xFFF3F4F6,
            showNotifications = prefs[Keys.SHOW_NOTIFICATIONS] ?: true,
            showWeather = prefs[Keys.SHOW_WEATHER] ?: true,
            weatherLocation = resolvedLocation,
            seniorModeEnabled = prefs[Keys.SENIOR_MODE_ENABLED] ?: true,
            highContrastEnabled = prefs[Keys.HIGH_CONTRAST_ENABLED] ?: false,
            reduceMotionEnabled = prefs[Keys.REDUCE_MOTION_ENABLED] ?: true,
            confirmImportantActions = prefs[Keys.CONFIRM_IMPORTANT_ACTIONS] ?: true,
            showEmergencyCallButton = prefs[Keys.SHOW_EMERGENCY_CALL] ?: false,
            emergencyContactName = prefs[Keys.EMERGENCY_CONTACT_NAME] ?: "Người thân",
            emergencyPhoneNumber = prefs[Keys.EMERGENCY_PHONE_NUMBER] ?: ""
        ).normalized()
    }

    private fun readSlots(prefs: Preferences): List<AppSlot> {
        val json = prefs[Keys.APP_SLOTS_JSON] ?: return DefaultAppSlots.items
        val parsed = deserializeAppSlots(json)
        if (parsed.size != 8) return DefaultAppSlots.items

        val schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: 1
        val hasSettingsSlot = parsed.any { it.packageName == AppSlot.LAUNCHER_SETTINGS_PACKAGE }
        if (schemaVersion < CURRENT_SCHEMA_VERSION && !hasSettingsSlot) {
            // Migrate slot 6 (default CH Play) to Launcher Settings so the user always has Settings access.
            return parsed.map { slot ->
                if (slot.id == 6) {
                    slot.copy(
                        label = "Cài đặt",
                        packageName = AppSlot.LAUNCHER_SETTINGS_PACKAGE,
                        iconIdentifier = "settings"
                    )
                } else {
                    slot
                }
            }
        }
        return parsed
    }

    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val TILE_HEIGHT_DP = intPreferencesKey("tile_height_dp")
        val TILE_CORNER_RADIUS_DP = intPreferencesKey("tile_corner_radius_dp")
        val TILE_SPACING_DP = intPreferencesKey("tile_spacing_dp")
        val HEADER_COMPACT = booleanPreferencesKey("header_compact")
        val HEADER_BACKGROUND_IMAGE_PATH = stringPreferencesKey("header_background_image_path")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val BACKGROUND_COLOR_HEX = longPreferencesKey("background_color_hex")
        val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val WEATHER_LOCATION = stringPreferencesKey("weather_location")
        val SENIOR_MODE_ENABLED = booleanPreferencesKey("senior_mode_enabled")
        val HIGH_CONTRAST_ENABLED = booleanPreferencesKey("high_contrast_enabled")
        val REDUCE_MOTION_ENABLED = booleanPreferencesKey("reduce_motion_enabled")
        val CONFIRM_IMPORTANT_ACTIONS = booleanPreferencesKey("confirm_important_actions")
        val SHOW_EMERGENCY_CALL = booleanPreferencesKey("show_emergency_call")
        val EMERGENCY_CONTACT_NAME = stringPreferencesKey("emergency_contact_name")
        val EMERGENCY_PHONE_NUMBER = stringPreferencesKey("emergency_phone_number")
        val APP_SLOTS_JSON = stringPreferencesKey("app_slots_json")
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3

        fun serializeAppSlots(slots: List<AppSlot>): String {
            val array = JSONArray()
            slots.sortedBy { it.position }.forEach { slot ->
                val obj = JSONObject().apply {
                    put("id", slot.id)
                    put("label", slot.label)
                    put("packageName", slot.packageName ?: JSONObject.NULL)
                    put("iconIdentifier", slot.iconIdentifier)
                    put("backgroundColor", slot.backgroundColor)
                    put("contentColor", slot.contentColor)
                    put("position", slot.position)
                    put("enabled", slot.enabled)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserializeAppSlots(json: String): List<AppSlot> = runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val pkg = if (obj.isNull("packageName")) null else obj.optString("packageName")
                    add(
                        AppSlot(
                            id = obj.getInt("id"),
                            label = obj.getString("label"),
                            packageName = pkg?.takeIf { it.isNotBlank() },
                            iconIdentifier = obj.getString("iconIdentifier"),
                            backgroundColor = obj.getLong("backgroundColor"),
                            contentColor = obj.optLong("contentColor", 0xFFFFFFFF),
                            position = obj.getInt("position"),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }.sortedBy { it.position }
        }.getOrDefault(emptyList())
    }
}
