package com.dang.launcher.feature.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSlotIconMapperTest {

    @Test
    fun resolve_returnsExpectedIconAndFallback() {
        assertEquals(Icons.Rounded.Call, AppSlotIconMapper.resolve("phone"))
        assertEquals(Icons.Rounded.Apps, AppSlotIconMapper.resolve("unknown_key"))
    }
}
