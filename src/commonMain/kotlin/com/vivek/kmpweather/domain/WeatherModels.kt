package com.vivek.kmpweather.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentWeatherDto,
    val hourly: HourlyDto? = null,
)

@Serializable
data class CurrentWeatherDto(
    @SerialName("temperature_2m") val temperatureCelsius: Double,
    @SerialName("wind_speed_10m") val windSpeedKmh: Double,
    @SerialName("weather_code") val weatherCode: Int,
)

@Serializable
data class HourlyDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperaturesCelsius: List<Double> = emptyList(),
)

data class CityCoordinate(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class WeatherForecast(
    val city: CityCoordinate,
    val temperatureCelsius: Double,
    val windSpeedKmh: Double,
    val conditionLabel: String,
    val hourlyTemperatures: List<Double>,
    val isFromCache: Boolean,
    val updatedAtEpochMs: Long,
)
