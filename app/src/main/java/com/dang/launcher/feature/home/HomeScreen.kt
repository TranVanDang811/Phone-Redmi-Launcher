package com.dang.launcher.feature.home

import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Battery3Bar
import androidx.compose.material.icons.rounded.Battery6Bar
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dang.launcher.core.design.DangLauncherTheme
import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.BatteryInfo
import com.dang.launcher.domain.model.DefaultAppSlots
import com.dang.launcher.domain.model.InstalledApp
import com.dang.launcher.domain.model.LauncherSettings
import com.dang.launcher.domain.model.WeatherInfo
import com.dang.launcher.domain.model.WeatherStatus
import com.dang.launcher.feature.settings.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    loadAppIcon: (String) -> Drawable?,
    onAppSlotClick: (AppSlot) -> Unit,
    onEmergencyCallClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCloseSettings: () -> Unit,
    onSaveSettings: (LauncherSettings) -> Unit,
    onUpdateSlot: (AppSlot) -> Unit,
    onMoveSlot: (Int, Int) -> Unit,
    onRestoreDefaults: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onRequestWriteSettingsPrompt: () -> Unit,
    onDismissWriteSettingsPrompt: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onDismissStatusMessage: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleIncludeSystemApps: (Boolean) -> Unit,
    onInstalledAppSelected: (InstalledApp) -> Unit,
    onDismissAllApps: () -> Unit,
    onReassignUnavailableSlot: (Int) -> Unit,
    onDismissUnavailablePrompt: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAllAppsFromMenu: () -> Unit,
    onRequestApproximateLocationForWeather: () -> Unit,
    onRefreshWeather: (String?) -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onOpenAppBatterySettings: () -> Unit,
    onPickHeaderBackgroundImage: () -> Unit,
    onClearHeaderBackgroundImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Prevent Back button from exiting when acting as the active Home Launcher.
    BackHandler(
        enabled = uiState.isDefaultLauncher &&
            !uiState.showAllAppsModal &&
            !uiState.showSettingsScreen &&
            !uiState.showWriteSettingsPrompt &&
            uiState.unavailableSlotPrompt == null
    ) { }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissStatusMessage()
    }

    if (uiState.showAllAppsModal) {
        AllAppsDialog(
            apps = uiState.installedApps,
            searchQuery = uiState.allAppsSearchQuery,
            isAssigningMode = uiState.assigningSlotId != null,
            includeSystemApps = uiState.includeSystemAppsInPicker,
            loadAppIcon = loadAppIcon,
            onSearchQueryChange = onSearchQueryChange,
            onToggleIncludeSystemApps = onToggleIncludeSystemApps,
            onAppSelected = onInstalledAppSelected,
            onDismiss = onDismissAllApps
        )
    }

    uiState.unavailableSlotPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = onDismissUnavailablePrompt,
            title = {
                Text(
                    text = "Không mở được \"${prompt.slot.label}\"",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = prompt.reason,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(onClick = { onReassignUnavailableSlot(prompt.slot.id) }) {
                    Text("Chọn ứng dụng khác", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUnavailablePrompt) {
                    Text("Đóng", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (uiState.showWriteSettingsPrompt) {
        AlertDialog(
            onDismissRequest = onDismissWriteSettingsPrompt,
            title = {
                Text("Cho phép chỉnh độ sáng?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "Để DANG Launcher tăng giảm độ sáng màn hình cho toàn bộ điện thoại, bạn cần bật mục \"Cho phép sửa đổi cài đặt hệ thống\".",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissWriteSettingsPrompt()
                        onOpenWriteSettings()
                    }
                ) {
                    Text("Mở Cài đặt", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissWriteSettingsPrompt) {
                    Text("Để sau", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (uiState.showSettingsScreen) {
        SettingsScreen(
            currentSettings = uiState.settings,
            appSlots = uiState.appSlots,
            isDefaultLauncher = uiState.isDefaultLauncher,
            onBack = onCloseSettings,
            onSaveSettings = onSaveSettings,
            onUpdateSlot = onUpdateSlot,
            onMoveSlot = onMoveSlot,
            onPickAppForSlot = { slotId -> onReassignUnavailableSlot(slotId) },
            onRestoreDefaults = onRestoreDefaults,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            onOpenHomeSettings = onOpenHomeSettings,
            onOpenAllApps = onOpenAllAppsFromMenu,
            onRequestApproximateLocationForWeather = onRequestApproximateLocationForWeather,
            onRefreshWeather = { loc -> onRefreshWeather(loc) },
            onOpenAndroidSettings = onOpenAndroidSettings,
            onOpenAppBatterySettings = onOpenAppBatterySettings,
            onPickHeaderBackgroundImage = onPickHeaderBackgroundImage,
            onClearHeaderBackgroundImage = onClearHeaderBackgroundImage
        )
        return
    }

    val containerBackground = if (uiState.settings.highContrastEnabled) {
        Color(0xFF000000)
    } else {
        Color(uiState.settings.backgroundColorHex)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = containerBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeaderSection(
                timeText = uiState.timeText,
                dayAndDateText = uiState.dayAndDateText,
                battery = uiState.battery,
                weather = uiState.weather,
                showWeather = uiState.settings.showWeather,
                compact = uiState.settings.headerCompact,
                fontScale = uiState.settings.fontScale,
                backgroundImagePath = uiState.settings.headerBackgroundImagePath,
                onWeatherClick = { onRefreshWeather(null) }
            )

            QuickControlsCard(
                isFlashlightOn = uiState.isFlashlightOn,
                hasFlashlight = uiState.hasFlashlight,
                brightnessPercent = uiState.brightnessPercent,
                canWriteSystemBrightness = uiState.canWriteSystemBrightness,
                onToggleFlashlight = onToggleFlashlight,
                onBrightnessChange = onBrightnessChange,
                onRequestWriteSettings = onRequestWriteSettingsPrompt
            )

            if (uiState.settings.showEmergencyCallButton) {
                val contactLabel = uiState.settings.emergencyContactName.ifBlank { "Người thân" }
                Button(
                    onClick = onEmergencyCallClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gọi khẩn cấp: $contactLabel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            AppGridSection(
                slots = uiState.appSlots,
                settings = uiState.settings,
                onAppSlotClick = onAppSlotClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderSection(
    timeText: String,
    dayAndDateText: String,
    battery: BatteryInfo,
    weather: WeatherInfo,
    showWeather: Boolean,
    compact: Boolean,
    fontScale: Float,
    backgroundImagePath: String,
    onWeatherClick: () -> Unit
) {
    val verticalPad = if (compact) 8.dp else 12.dp
    val clockFontSize = ((if (compact) 36f else 44f) * fontScale.coerceIn(0.85f, 1.3f)).sp

    val headerBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = backgroundImagePath
    ) {
        value = if (backgroundImagePath.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(backgroundImagePath)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        }
    }

    val hasPhoto = headerBitmap != null
    val primaryTextColor = if (hasPhoto) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (hasPhoto) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            headerBitmap?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = verticalPad),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = clockFontSize,
                            lineHeight = (clockFontSize.value + 6f).sp
                        ),
                        color = primaryTextColor,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = dayAndDateText,
                        style = MaterialTheme.typography.titleLarge,
                        color = secondaryTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BatteryStatusBadge(
                        battery = battery,
                        textColor = primaryTextColor
                    )
                    if (showWeather) {
                        WeatherStatusBadge(
                            weather = weather,
                            textColor = secondaryTextColor,
                            onClick = onWeatherClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryStatusBadge(
    battery: BatteryInfo,
    textColor: Color
) {
    val percentageText = battery.percentage?.let { "$it%" } ?: "--%"
    val statusSuffix = if (battery.isCharging) " • Đang sạc" else ""
    val label = "Pin $percentageText$statusSuffix"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = label
        }
    ) {
        Icon(
            imageVector = resolveBatteryIcon(battery),
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}

private fun resolveBatteryIcon(battery: BatteryInfo): ImageVector {
    if (battery.isCharging) return Icons.Rounded.BatteryChargingFull
    val pct = battery.percentage ?: return Icons.Rounded.BatteryAlert
    return when {
        pct >= 90 -> Icons.Rounded.BatteryFull
        pct >= 50 -> Icons.Rounded.Battery6Bar
        pct >= 20 -> Icons.Rounded.Battery3Bar
        else -> Icons.Rounded.BatteryAlert
    }
}

@Composable
private fun WeatherStatusBadge(
    weather: WeatherInfo,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, text) = when (weather.status) {
        WeatherStatus.READY -> {
            val temp = weather.temperatureCelsius?.let { "${it}°C" } ?: "--°C"
            val cond = weather.condition.ifBlank { "Không rõ" }
            val loc = if (weather.location.isNotBlank()) " (${weather.location})" else ""
            Icons.Rounded.WbSunny to "$temp • $cond$loc"
        }
        WeatherStatus.LOADING -> Icons.Rounded.WbSunny to "Thời tiết: Đang tải..."
        WeatherStatus.PERMISSION_REQUIRED -> Icons.Rounded.WbSunny to "Thời tiết: Chạm để bật vị trí"
        WeatherStatus.ERROR -> {
            val reason = weather.condition.ifBlank { "Lỗi cập nhật" }
            Icons.Rounded.CloudOff to "Thời tiết: $reason"
        }
        WeatherStatus.UNAVAILABLE -> Icons.Rounded.CloudOff to "Thời tiết: Chưa cập nhật"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .sizeIn(minHeight = 40.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = text
                role = Role.Button
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickControlsCard(
    isFlashlightOn: Boolean,
    hasFlashlight: Boolean,
    brightnessPercent: Int,
    canWriteSystemBrightness: Boolean,
    onToggleFlashlight: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onRequestWriteSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasFlashlight) {
                val torchBg = if (isFlashlightOn) Color(0xFFF59E0B) else MaterialTheme.colorScheme.surfaceVariant
                val torchFg = if (isFlashlightOn) Color(0xFF111827) else MaterialTheme.colorScheme.onSurface
                Surface(
                    onClick = onToggleFlashlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = if (isFlashlightOn) "Tắt đèn pin" else "Bật đèn pin"
                            role = Role.Button
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = torchBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = null,
                            tint = torchFg,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isFlashlightOn) "Đèn pin: ĐANG BẬT (Chạm để tắt)" else "Bật đèn pin",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = torchFg
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BrightnessHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ánh sáng màn hình: $brightnessPercent%",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!canWriteSystemBrightness) {
                        TextButton(onClick = onRequestWriteSettings) {
                            Text("Cấp quyền", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onBrightnessChange((brightnessPercent - 15).coerceIn(5, 100)) },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Giảm ánh sáng" }
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null)
                    }

                    Slider(
                        value = brightnessPercent.toFloat(),
                        onValueChange = { onBrightnessChange(it.roundToInt()) },
                        valueRange = 5f..100f,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = { onBrightnessChange((brightnessPercent + 15).coerceIn(5, 100)) },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Tăng ánh sáng" }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGridSection(
    slots: List<AppSlot>,
    settings: LauncherSettings,
    onAppSlotClick: (AppSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSlots = remember(slots) {
        slots.filter { it.enabled }.sortedBy { it.position }.take(8)
    }
    val columns = settings.gridColumns.coerceIn(1, 3)
    val rows = remember(activeSlots, columns) { activeSlots.chunked(columns) }
    val spacing = settings.tileSpacingDp.dp

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val rowCount = rows.size.coerceAtLeast(1)
        val totalSpacing = spacing * (rowCount - 1)
        val availablePerRow = (maxHeight - totalSpacing) / rowCount
        val useScrollFallback = availablePerRow < 68.dp
        val effectiveIconSize = if (useScrollFallback) {
            settings.iconSizeDp.dp
        } else {
            minOf(settings.iconSizeDp.dp, (availablePerRow * 0.44f).coerceAtLeast(28.dp))
        }

        if (useScrollFallback) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rows.forEach { rowSlots ->
                    AppGridRow(
                        rowSlots = rowSlots,
                        columns = columns,
                        spacing = spacing,
                        iconSize = effectiveIconSize,
                        cornerRadius = settings.tileCornerRadiusDp.dp,
                        fontScale = settings.fontScale,
                        onAppSlotClick = onAppSlotClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rows.forEach { rowSlots ->
                    AppGridRow(
                        rowSlots = rowSlots,
                        columns = columns,
                        spacing = spacing,
                        iconSize = effectiveIconSize,
                        cornerRadius = settings.tileCornerRadiusDp.dp,
                        fontScale = settings.fontScale,
                        onAppSlotClick = onAppSlotClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppGridRow(
    rowSlots: List<AppSlot>,
    columns: Int,
    spacing: Dp,
    iconSize: Dp,
    cornerRadius: Dp,
    fontScale: Float,
    onAppSlotClick: (AppSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        for (colIndex in 0 until columns) {
            val slot = rowSlots.getOrNull(colIndex)
            if (slot != null) {
                AppTileButton(
                    slot = slot,
                    iconSize = iconSize,
                    cornerRadius = cornerRadius,
                    fontScale = fontScale,
                    onClick = { onAppSlotClick(slot) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AppTileButton(
    slot: AppSlot,
    iconSize: Dp,
    cornerRadius: Dp,
    fontScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = Color(slot.backgroundColor)
    val fgColor = Color(slot.contentColor)
    val labelSize = (17f * fontScale.coerceIn(0.85f, 1.35f)).sp

    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = slot.label
            role = Role.Button
        },
        shape = RoundedCornerShape(cornerRadius),
        color = bgColor,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = AppSlotIconMapper.resolve(slot.iconIdentifier),
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = slot.label,
                color = fgColor,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                lineHeight = (labelSize.value + 3f).sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 851)
@Composable
private fun HomeScreenPreview() {
    DangLauncherTheme {
        HomeScreen(
            uiState = HomeUiState(
                timeText = "17:15",
                dayAndDateText = "Thứ Hai, 14/12/2026",
                battery = BatteryInfo(percentage = 84, isCharging = false),
                weather = WeatherInfo(status = WeatherStatus.UNAVAILABLE),
                appSlots = DefaultAppSlots.items
            ),
            loadAppIcon = { null },
            onAppSlotClick = {},
            onEmergencyCallClick = {},
            onSettingsClick = {},
            onCloseSettings = {},
            onSaveSettings = {},
            onUpdateSlot = {},
            onMoveSlot = { _, _ -> },
            onRestoreDefaults = {},
            onToggleFlashlight = {},
            onBrightnessChange = {},
            onRequestWriteSettingsPrompt = {},
            onDismissWriteSettingsPrompt = {},
            onOpenWriteSettings = {},
            onDismissStatusMessage = {},
            onSearchQueryChange = {},
            onToggleIncludeSystemApps = {},
            onInstalledAppSelected = {},
            onDismissAllApps = {},
            onReassignUnavailableSlot = {},
            onDismissUnavailablePrompt = {},
            onRequestDefaultLauncher = {},
            onOpenHomeSettings = {},
            onOpenAllAppsFromMenu = {},
            onRequestApproximateLocationForWeather = {},
            onRefreshWeather = {},
            onOpenAndroidSettings = {},
            onOpenAppBatterySettings = {},
            onPickHeaderBackgroundImage = {},
            onClearHeaderBackgroundImage = {}
        )
    }
}
