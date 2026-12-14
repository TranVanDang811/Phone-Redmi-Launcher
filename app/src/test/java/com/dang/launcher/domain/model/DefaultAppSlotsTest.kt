package com.dang.launcher.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAppSlotsTest {

    @Test
    fun defaultAppSlots_containsEightUniquePositionsAndLabels() {
        val slots = DefaultAppSlots.items
        assertEquals(8, slots.size)
        assertEquals((0..7).toList(), slots.map { it.position })
        assertEquals((0..7).toList(), slots.map { it.id })
        assertTrue(slots.all { it.enabled })
        assertTrue(slots.all { it.label.isNotBlank() })
        assertEquals("Điện thoại", slots[0].label)
        assertEquals("Ứng dụng khác", slots[7].label)
    }

    @Test
    fun launcherSettings_defaultsAreSeniorFriendly() {
        val settings = LauncherSettings()
        assertEquals(2, settings.gridColumns)
        assertTrue(settings.seniorModeEnabled)
        assertTrue(settings.showNotifications)
        assertTrue(settings.showWeather)
        assertTrue(settings.reduceMotionEnabled)
    }

    @Test
    fun launcherSettings_normalizedClampsOutOfRangeValues() {
        val extreme = LauncherSettings(
            fontScale = 4.0f,
            iconSizeDp = 12,
            tileCornerRadiusDp = 99,
            tileSpacingDp = 0,
            gridColumns = 10
        ).normalized()

        assertEquals(1.5f, extreme.fontScale, 0.001f)
        assertEquals(32, extreme.iconSizeDp)
        assertEquals(28, extreme.tileCornerRadiusDp)
        assertEquals(6, extreme.tileSpacingDp)
        assertEquals(3, extreme.gridColumns)
    }
}
