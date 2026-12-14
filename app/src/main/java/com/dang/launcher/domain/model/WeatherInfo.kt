package com.dang.launcher.domain.model

enum class WeatherStatus {
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    LOADING,
    READY,
    ERROR
}

/**
 * Weather state for the header. Never fabricates temperature when unavailable.
 */
data class WeatherInfo(
    val temperatureCelsius: Int? = null,
    val condition: String = "",
    val location: String = "",
    val lastUpdatedMillis: Long? = null,
    val status: WeatherStatus = WeatherStatus.UNAVAILABLE
)
