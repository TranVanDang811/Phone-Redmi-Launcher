package com.dang.launcher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.LauncherSettings
import com.dang.launcher.feature.home.AppSlotIconMapper
import com.dang.launcher.feature.weather.WeatherRepository
import kotlin.math.roundToInt

private val TileColorPalette: List<Pair<String, Long>> = listOf(
    "Xanh lá đậm" to 0xFF15803D,
    "Xanh dương đậm" to 0xFF1D4ED8,
    "Xám than" to 0xFF374151,
    "Cam đất" to 0xFFB45309,
    "Xanh trời" to 0xFF0284C7,
    "Đỏ đậm" to 0xFFDC2626,
    "Xanh ngọc" to 0xFF0F766E,
    "Tím đậm" to 0xFF6D28D9,
    "Đen tương phản" to 0xFF111827
)

private val BackgroundColorPalette: List<Pair<String, Long>> = listOf(
    "Xám sáng" to 0xFFF3F4F6,
    "Trắng tinh" to 0xFFFFFFFF,
    "Kem dịu mắt" to 0xFFFEF9E7,
    "Tối tương phản" to 0xFF111827
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentSettings: LauncherSettings,
    appSlots: List<AppSlot>,
    isDefaultLauncher: Boolean,
    onBack: () -> Unit,
    onSaveSettings: (LauncherSettings) -> Unit,
    onUpdateSlot: (AppSlot) -> Unit,
    onMoveSlot: (slotId: Int, direction: Int) -> Unit,
    onPickAppForSlot: (slotId: Int) -> Unit,
    onRestoreDefaults: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAllApps: () -> Unit,
    onRequestApproximateLocationForWeather: () -> Unit,
    onRefreshWeather: (String) -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onOpenAppBatterySettings: () -> Unit,
    onPickHeaderBackgroundImage: () -> Unit,
    onClearHeaderBackgroundImage: () -> Unit
) {
    BackHandler { onBack() }

    var draftSettings by remember(currentSettings) { mutableStateOf(currentSettings) }
    var editingSlot by remember { mutableStateOf<AppSlot?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    editingSlot?.let { slot ->
        SlotEditorDialog(
            slot = slot,
            onPickApp = {
                editingSlot = null
                onPickAppForSlot(slot.id)
            },
            onSave = { updated ->
                onUpdateSlot(updated)
                editingSlot = null
            },
            onDismiss = { editingSlot = null }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = {
                Text("Khôi phục mặc định?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "Thao tác này sẽ đưa 8 ô ứng dụng và cài đặt giao diện của DANG Launcher về mặc định ban đầu. Dữ liệu khác trên điện thoại không bị ảnh hưởng.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        onRestoreDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Khôi phục", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text("Hủy", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Cài đặt DANG Launcher", style = MaterialTheme.typography.titleLarge)
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại màn hình chính"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LauncherSystemCard(
                isDefaultLauncher = isDefaultLauncher,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                onOpenHomeSettings = onOpenHomeSettings,
                onOpenAllApps = onOpenAllApps
            )

            SystemIntegrationCard(
                draftSettings = draftSettings,
                onChange = { draftSettings = it },
                onSaveAndRefreshWeather = { location ->
                    val updated = draftSettings.copy(weatherLocation = location)
                    draftSettings = updated
                    onSaveSettings(updated)
                    onRefreshWeather(location)
                },
                onRequestApproximateLocation = onRequestApproximateLocationForWeather,
                onOpenAndroidSettings = onOpenAndroidSettings,
                onOpenAppBatterySettings = onOpenAppBatterySettings
            )

            SlotsManagementCard(
                appSlots = appSlots.sortedBy { it.position },
                onEditSlot = { editingSlot = it },
                onMoveSlot = onMoveSlot
            )

            AppearancePreviewCard(
                draftSettings = draftSettings,
                sampleSlot = appSlots.firstOrNull()
            )

            AppearanceCustomizationCard(
                draftSettings = draftSettings,
                onChange = { draftSettings = it },
                onSave = { onSaveSettings(draftSettings) },
                onPickHeaderBackgroundImage = onPickHeaderBackgroundImage,
                onClearHeaderBackgroundImage = onClearHeaderBackgroundImage
            )

            SeniorModeCard(
                draftSettings = draftSettings,
                onChange = { draftSettings = it },
                onSave = { onSaveSettings(draftSettings) }
            )

            RestoreDefaultCard(
                onRequestRestore = {
                    if (draftSettings.confirmImportantActions) {
                        showRestoreConfirm = true
                    } else {
                        onRestoreDefaults()
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun LauncherSystemCard(
    isDefaultLauncher: Boolean,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAllApps: () -> Unit
) {
    SectionCard(title = "Hệ thống Launcher") {
        Text(
            text = if (isDefaultLauncher) {
                "Trạng thái: Đang là Launcher mặc định."
            } else {
                "Trạng thái: Chưa đặt làm Launcher mặc định."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isDefaultLauncher) {
            Button(
                onClick = onRequestDefaultLauncher,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Đặt làm Launcher mặc định", style = MaterialTheme.typography.labelLarge)
            }
        }
        OutlinedButton(
            onClick = onOpenHomeSettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Chọn / Quay về Launcher Xiaomi", style = MaterialTheme.typography.labelLarge)
        }
        FilledTonalButton(
            onClick = onOpenAllApps,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mở danh sách tất cả ứng dụng", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SystemIntegrationCard(
    draftSettings: LauncherSettings,
    onChange: (LauncherSettings) -> Unit,
    onSaveAndRefreshWeather: (String) -> Unit,
    onRequestApproximateLocation: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onOpenAppBatterySettings: () -> Unit
) {
    val isUsingApprox = draftSettings.weatherLocation == WeatherRepository.USE_APPROXIMATE_LOCATION
    var cityInput by remember(draftSettings.weatherLocation) {
        mutableStateOf(if (isUsingApprox) "" else draftSettings.weatherLocation)
    }

    SectionCard(title = "Thời tiết & Hệ thống") {
        Text(
            text = "Thời tiết (Open-Meteo)",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
        )
        OutlinedTextField(
            value = cityInput,
            onValueChange = { cityInput = it },
            label = { Text("Nhập thành phố (vd: Ho Chi Minh, Ha Noi)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onSaveAndRefreshWeather(cityInput.trim()) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Lưu & Cập nhật", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    onChange(draftSettings.copy(weatherLocation = WeatherRepository.USE_APPROXIMATE_LOCATION))
                    onRequestApproximateLocation()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Vị trí gần đúng", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        OutlinedButton(
            onClick = onOpenAndroidSettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mở Cài đặt hệ thống Android", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
            onClick = onOpenAppBatterySettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Tối ưu pin & Quyền ứng dụng (HyperOS)", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SlotsManagementCard(
    appSlots: List<AppSlot>,
    onEditSlot: (AppSlot) -> Unit,
    onMoveSlot: (Int, Int) -> Unit
) {
    SectionCard(title = "Quản lý 8 ô ứng dụng") {
        appSlots.forEachIndexed { index, slot ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(slot.backgroundColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppSlotIconMapper.resolve(slot.iconIdentifier),
                        contentDescription = null,
                        tint = Color(slot.contentColor),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${index + 1}. ${slot.label}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slot.packageName ?: "Tự động theo hệ thống",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onMoveSlot(slot.id, -1) },
                    enabled = index > 0
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Đưa lên")
                }
                IconButton(
                    onClick = { onMoveSlot(slot.id, 1) },
                    enabled = index < appSlots.lastIndex
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Đưa xuống")
                }
                IconButton(onClick = { onEditSlot(slot) }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Chỉnh sửa ${slot.label}")
                }
            }
            if (index < appSlots.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        }
    }
}

@Composable
private fun AppearancePreviewCard(
    draftSettings: LauncherSettings,
    sampleSlot: AppSlot?
) {
    val slot = sampleSlot ?: AppSlot(
        id = 0,
        label = "Điện thoại",
        iconIdentifier = "phone",
        backgroundColor = 0xFF15803D,
        position = 0
    )
    SectionCard(title = "Xem trước giao diện") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(draftSettings.backgroundColorHex))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .width(170.dp)
                    .height(draftSettings.tileHeightDp.dp),
                shape = RoundedCornerShape(draftSettings.tileCornerRadiusDp.dp),
                color = Color(slot.backgroundColor),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppSlotIconMapper.resolve(slot.iconIdentifier),
                        contentDescription = null,
                        tint = Color(slot.contentColor),
                        modifier = Modifier.size(draftSettings.iconSizeDp.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = slot.label,
                        color = Color(slot.contentColor),
                        fontSize = (18f * draftSettings.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCustomizationCard(
    draftSettings: LauncherSettings,
    onChange: (LauncherSettings) -> Unit,
    onSave: () -> Unit,
    onPickHeaderBackgroundImage: () -> Unit,
    onClearHeaderBackgroundImage: () -> Unit
) {
    SectionCard(title = "Tùy chỉnh giao diện") {
        LabeledSlider(
            label = "Cỡ chữ: ${(draftSettings.fontScale * 100).roundToInt()}%",
            value = draftSettings.fontScale,
            valueRange = 0.85f..1.45f,
            onValueChange = { onChange(draftSettings.copy(fontScale = it)) }
        )
        LabeledSlider(
            label = "Kích thước icon: ${draftSettings.iconSizeDp} dp",
            value = draftSettings.iconSizeDp.toFloat(),
            valueRange = 32f..60f,
            onValueChange = { onChange(draftSettings.copy(iconSizeDp = it.roundToInt())) }
        )
        LabeledSlider(
            label = "Độ bo góc ô: ${draftSettings.tileCornerRadiusDp} dp",
            value = draftSettings.tileCornerRadiusDp.toFloat(),
            valueRange = 8f..28f,
            onValueChange = { onChange(draftSettings.copy(tileCornerRadiusDp = it.roundToInt())) }
        )
        LabeledSlider(
            label = "Khoảng cách giữa các ô: ${draftSettings.tileSpacingDp} dp",
            value = draftSettings.tileSpacingDp.toFloat(),
            valueRange = 6f..20f,
            onValueChange = { onChange(draftSettings.copy(tileSpacingDp = it.roundToInt())) }
        )

        Text("Màu nền tổng thể", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BackgroundColorPalette.forEach { (name, colorHex) ->
                ColorSwatch(
                    colorHex = colorHex,
                    selected = draftSettings.backgroundColorHex == colorHex,
                    contentDescription = name,
                    onClick = { onChange(draftSettings.copy(backgroundColorHex = colorHex)) }
                )
            }
        }

        SettingSwitchRow(
            title = "Header gọn",
            checked = draftSettings.headerCompact,
            onCheckedChange = { onChange(draftSettings.copy(headerCompact = it)) }
        )
        SettingSwitchRow(
            title = "Hiển thị thời tiết",
            checked = draftSettings.showWeather,
            onCheckedChange = { onChange(draftSettings.copy(showWeather = it)) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        Text(
            text = "Ảnh nền khu vực giờ, ngày, pin & thời tiết",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickHeaderBackgroundImage,
                modifier = Modifier.weight(1f)
            ) {
                Text("Chọn ảnh của bạn", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (draftSettings.headerBackgroundImagePath.isNotBlank()) {
                OutlinedButton(
                    onClick = onClearHeaderBackgroundImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Xóa ảnh nền", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Lưu thay đổi giao diện", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SeniorModeCard(
    draftSettings: LauncherSettings,
    onChange: (LauncherSettings) -> Unit,
    onSave: () -> Unit
) {
    SectionCard(title = "Chế độ người lớn tuổi") {
        SettingSwitchRow(
            title = "Bật chế độ người lớn tuổi",
            checked = draftSettings.seniorModeEnabled,
            onCheckedChange = { enabled ->
                onChange(
                    if (enabled) {
                        draftSettings.copy(
                            seniorModeEnabled = true,
                            fontScale = maxOf(draftSettings.fontScale, 1.1f),
                            iconSizeDp = maxOf(draftSettings.iconSizeDp, 48),
                            reduceMotionEnabled = true,
                            confirmImportantActions = true
                        )
                    } else {
                        draftSettings.copy(seniorModeEnabled = false)
                    }
                )
            }
        )
        SettingSwitchRow(
            title = "Độ tương phản cao",
            checked = draftSettings.highContrastEnabled,
            onCheckedChange = { onChange(draftSettings.copy(highContrastEnabled = it)) }
        )
        SettingSwitchRow(
            title = "Giảm hiệu ứng chuyển động",
            checked = draftSettings.reduceMotionEnabled,
            onCheckedChange = { onChange(draftSettings.copy(reduceMotionEnabled = it)) }
        )
        SettingSwitchRow(
            title = "Xác nhận trước thao tác quan trọng",
            checked = draftSettings.confirmImportantActions,
            onCheckedChange = { onChange(draftSettings.copy(confirmImportantActions = it)) }
        )
        SettingSwitchRow(
            title = "Hiển thị nút Gọi người thân",
            checked = draftSettings.showEmergencyCallButton,
            onCheckedChange = { onChange(draftSettings.copy(showEmergencyCallButton = it)) }
        )

        if (draftSettings.showEmergencyCallButton) {
            OutlinedTextField(
                value = draftSettings.emergencyContactName,
                onValueChange = { onChange(draftSettings.copy(emergencyContactName = it)) },
                label = { Text("Tên người thân") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draftSettings.emergencyPhoneNumber,
                onValueChange = { onChange(draftSettings.copy(emergencyPhoneNumber = it)) },
                label = { Text("Số điện thoại người thân") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Lưu chế độ người lớn tuổi", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun RestoreDefaultCard(onRequestRestore: () -> Unit) {
    SectionCard(title = "Khôi phục mặc định") {
        Text(
            text = "Đặt lại 8 ô ứng dụng và toàn bộ giao diện DANG Launcher về trạng thái ban đầu.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onRequestRestore,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore Default", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotEditorDialog(
    slot: AppSlot,
    onPickApp: () -> Unit,
    onSave: (AppSlot) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(slot) { mutableStateOf(slot.label) }
    var iconId by remember(slot) { mutableStateOf(slot.iconIdentifier) }
    var bgColor by remember(slot) { mutableStateOf(slot.backgroundColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Chỉnh sửa ô \"${slot.label}\"", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onPickApp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (slot.packageName != null) {
                            "Đổi ứng dụng (${slot.packageName})"
                        } else {
                            "Chọn ứng dụng từ máy"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Chọn biểu tượng", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppSlotIconMapper.availableOptions.forEach { option ->
                        val selected = iconId == option.id
                        Surface(
                            onClick = { iconId = option.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(28.dp)
                            )
                        }
                    }
                }

                Text("Chọn màu nền", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TileColorPalette.forEach { (name, colorHex) ->
                        ColorSwatch(
                            colorHex = colorHex,
                            selected = bgColor == colorHex,
                            contentDescription = name,
                            onClick = { bgColor = colorHex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        slot.copy(
                            label = label.trim().ifEmpty { slot.label },
                            iconIdentifier = iconId,
                            backgroundColor = bgColor
                        )
                    )
                }
            ) {
                Text("Lưu ô", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorSwatch(
    colorHex: Long,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val color = Color(colorHex)
    val checkTint = if (colorHex == 0xFFF3F4F6 || colorHex == 0xFFFFFFFF || colorHex == 0xFFFEF9E7) {
        Color(0xFF111827)
    } else {
        Color.White
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
