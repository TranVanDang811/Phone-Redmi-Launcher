package com.dang.launcher.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DeviceStatusMonitorTest {

    @Test
    fun formatClockAndDate_formatsTimeAndVietnameseDate() {
        val sample = ZonedDateTime.of(2026, 12, 14, 9, 5, 0, 0, ZoneId.of("Asia/Ho_Chi_Minh"))
        val info = DeviceStatusMonitor.formatClockAndDate(sample)
        assertEquals("09:05", info.timeText)
        assertTrue(info.dayAndDateText.contains("14/12/2026"))
    }
}
