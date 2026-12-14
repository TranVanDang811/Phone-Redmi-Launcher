package com.dang.launcher.core.common

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToInt

/**
 * Controls device flashlight (CameraManager torch) and system screen brightness.
 */
class QuickControlsManager(private val context: Context) {

    private val cameraManager: CameraManager? =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val torchCameraId: String? by lazy { findTorchCameraId() }

    fun hasFlashlight(): Boolean = torchCameraId != null

    fun observeTorchState(): Flow<Boolean> = callbackFlow {
        val manager = cameraManager
        val targetId = torchCameraId
        if (manager == null || targetId == null) {
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }

        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == targetId) {
                    trySend(enabled)
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == targetId) {
                    trySend(false)
                }
            }
        }

        manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { manager.unregisterTorchCallback(callback) }
    }

    fun setFlashlight(enabled: Boolean): Boolean {
        val manager = cameraManager ?: return false
        val targetId = torchCameraId ?: return false
        return runCatching {
            manager.setTorchMode(targetId, enabled)
            true
        }.getOrDefault(false)
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun readBrightnessPercent(): Int {
        val raw = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                128
            )
        }.getOrDefault(128)
        return ((raw.coerceIn(0, 255) / 255f) * 100f).roundToInt().coerceIn(5, 100)
    }

    fun setSystemBrightnessPercent(percent: Int): Boolean {
        if (!canWriteSystemSettings()) return false
        val clamped = percent.coerceIn(5, 100)
        val raw = ((clamped / 100f) * 255f).roundToInt().coerceIn(13, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                raw
            )
            true
        }.getOrDefault(false)
    }

    fun buildWriteSettingsIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_WRITE_SETTINGS,
        Uri.parse("package:${context.packageName}")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun findTorchCameraId(): String? {
        val manager = cameraManager ?: return null
        return runCatching {
            val ids = manager.cameraIdList
            // Prefer back camera with flash, fallback to any camera with flash.
            ids.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: ids.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
}
