package com.dang.launcher.feature.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherRepositoryTest {

    @Test
    fun mapWmoCodeToVietnamese_mapsCommonCodes() {
        assertEquals("Trời quang", WeatherRepository.mapWmoCodeToVietnamese(0))
        assertEquals("Nhiều mây", WeatherRepository.mapWmoCodeToVietnamese(3))
        assertEquals("Có mưa", WeatherRepository.mapWmoCodeToVietnamese(61))
        assertEquals("Có dông", WeatherRepository.mapWmoCodeToVietnamese(95))
        assertEquals("Không rõ", WeatherRepository.mapWmoCodeToVietnamese(999))
    }
}
