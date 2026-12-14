package com.dang.launcher.core.common

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.dang.launcher.domain.model.BatteryInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ClockDateInfo(
    val timeText: String,
    val dayAndDateText: String
)

/**
 * Observes offline system clock/date ticks and real Android battery state
 * without polling loops or unmanaged timers.
 */
class DeviceStatusMonitor(private val context: Context) {

    fun observeClockAndDate(): Flow<ClockDateInfo> = callbackFlow {
        val emitNow = { trySend(readCurrentClockAndDate()) }
        emitNow()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                emitNow()
            }
        }
        context.registerReceiver(receiver, filter)
        awaitClose { context.unregisterReceiver(receiver) }
    }

    fun observeBattery(): Flow<BatteryInfo> = callbackFlow {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initialIntent = context.registerReceiver(null, filter)
        trySend(parseBatteryIntent(initialIntent))

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(parseBatteryIntent(intent))
            }
        }
        context.registerReceiver(receiver, filter)
        awaitClose { context.unregisterReceiver(receiver) }
    }

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        context.registerReceiver(receiver, filter)
        awaitClose { context.unregisterReceiver(receiver) }
    }

    companion object {
        private val vietnameseLocale = Locale("vi", "VN")
        private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", vietnameseLocale)
        private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", vietnameseLocale)

        fun formatClockAndDate(now: ZonedDateTime): ClockDateInfo {
            val rawDate = now.format(dateFormatter)
            val capitalizedDate = rawDate.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(vietnameseLocale) else it.toString()
            }
            return ClockDateInfo(
                timeText = now.format(timeFormatter),
                dayAndDateText = capitalizedDate
            )
        }

        fun readCurrentClockAndDate(): ClockDateInfo = formatClockAndDate(ZonedDateTime.now())

        fun parseBatteryIntent(intent: Intent?): BatteryInfo {
            if (intent == null) return BatteryInfo()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val percentage = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).toInt().coerceIn(0, 100)
            } else {
                null
            }
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return BatteryInfo(percentage = percentage, isCharging = isCharging)
        }
    }
}
