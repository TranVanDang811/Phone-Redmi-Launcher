package com.dang.launcher.feature.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Maps logical icon identifiers stored in AppSlot to Material vector icons
 * and provides curated options for the Icon Picker.
 */
object AppSlotIconMapper {

    val availableOptions: List<IconOption> = listOf(
        IconOption("phone", "Điện thoại", Icons.Rounded.Call),
        IconOption("message", "Tin nhắn", Icons.Rounded.Sms),
        IconOption("camera", "Máy ảnh", Icons.Rounded.CameraAlt),
        IconOption("gallery", "Thư viện", Icons.Rounded.PhotoLibrary),
        IconOption("zalo", "Trò chuyện", Icons.AutoMirrored.Rounded.Chat),
        IconOption("browser", "Trình duyệt", Icons.Rounded.Language),
        IconOption("store", "Cửa hàng", Icons.Rounded.Shop),
        IconOption("apps", "Ứng dụng", Icons.Rounded.Apps),
        IconOption("emergency", "Khẩn cấp", Icons.Rounded.LocalHospital),
        IconOption("map", "Bản đồ", Icons.Rounded.Map),
        IconOption("music", "Nghe nhạc", Icons.Rounded.MusicNote),
        IconOption("video", "Video", Icons.Rounded.PlayCircle),
        IconOption("calendar", "Lịch", Icons.Rounded.CalendarMonth),
        IconOption("clock", "Đồng hồ", Icons.Rounded.AccessTime),
        IconOption("flashlight", "Đèn pin", Icons.Rounded.FlashlightOn),
        IconOption("settings", "Cài đặt", Icons.Rounded.Settings)
    )

    private val optionMap: Map<String, ImageVector> =
        availableOptions.associate { it.id to it.icon }

    fun resolve(iconIdentifier: String): ImageVector =
        optionMap[iconIdentifier] ?: Icons.Rounded.Apps
}
