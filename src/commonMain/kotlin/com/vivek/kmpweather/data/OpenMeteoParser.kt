package com.vivek.kmpweather.data

import com.vivek.kmpweather.domain.CityCoordinate
import com.vivek.kmpweather.domain.OpenMeteoResponse
import com.vivek.kmpweather.domain.WeatherForecast
import kotlinx.serialization.json.Json

object WmoWeatherCodeCatalog {
    // WMO 4677 code subset mapped in O(1) instead of branching tables
    private val labels = mapOf(
        0 to "Clear sky",
        1 to "Mainly clear",
        2 to "Partly cloudy",
        3 to "Overcast",
        45 to "Fog",
        51 to "Light drizzle",
        61 to "Slight rain",
        63 to "Moderate rain",
        65 to "Heavy rain",
        80 to "Rain showers",
        95 to "Thunderstorm",
    )

    fun resolve(code: Int): String = labels[code] ?: "Code $code"
}

class OpenMeteoParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun parse(city: CityCoordinate, rawPayload: String, timestampMs: Long): WeatherForecast {
        val dto = json.decodeFromString(OpenMeteoResponse.serializer(), rawPayload)
        return WeatherForecast(
            city = city,
            temperatureCelsius = dto.current.temperatureCelsius,
            windSpeedKmh = dto.current.windSpeedKmh,
            conditionLabel = WmoWeatherCodeCatalog.resolve(dto.current.weatherCode),
            hourlyTemperatures = dto.hourly?.temperaturesCelsius.orEmpty(),
            isFromCache = false,
            updatedAtEpochMs = timestampMs,
        )
    }
}
