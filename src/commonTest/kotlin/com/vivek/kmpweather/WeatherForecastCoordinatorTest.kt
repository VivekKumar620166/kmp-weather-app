package com.vivek.kmpweather

import com.vivek.kmpweather.data.WmoWeatherCodeCatalog
import com.vivek.kmpweather.domain.CityCoordinate
import com.vivek.kmpweather.domain.InMemoryWeatherCacheStore
import com.vivek.kmpweather.domain.WeatherForecastCoordinator
import com.vivek.kmpweather.domain.WeatherRemoteDataSource
import com.vivek.kmpweather.domain.WeatherUiState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WeatherForecastCoordinatorTest {

    private val delhi = CityCoordinate(id = "in-del", name = "New Delhi", latitude = 28.6139, longitude = 77.2090)

    private val samplePayload = """
        {
          "latitude": 28.6139,
          "longitude": 77.2090,
          "current": {
            "temperature_2m": 31.4,
            "wind_speed_10m": 11.2,
            "weather_code": 2
          },
          "hourly": {
            "time": ["2026-12-03T09:00", "2026-12-03T10:00"],
            "temperature_2m": [31.4, 32.1]
          }
        }
    """.trimIndent()

    @Test
    fun `loadCity serves fresh parse then cached within TTL and stale fallback on failure`() = runTest {
        var now = 1_000_000L
        var shouldFail = false
        var remoteHits = 0
        val cache = InMemoryWeatherCacheStore()
        val remote = object : WeatherRemoteDataSource {
            override suspend fun fetchRawForecast(city: CityCoordinate): String {
                remoteHits++
                if (shouldFail) error("Upstream 503")
                return samplePayload
            }
        }

        val coordinator = WeatherForecastCoordinator(
            remote = remote,
            cache = cache,
            clockMs = { now },
            cacheTtlMs = 60_000L,
        )

        coordinator.loadCity(delhi)
        val first = assertIs<WeatherUiState.Content>(coordinator.state.value)
        assertEquals(31.4, first.forecast.temperatureCelsius)
        assertEquals("Partly cloudy", first.forecast.conditionLabel)
        assertEquals(1, remoteHits)

        now += 10_000L
        coordinator.loadCity(delhi)
        val second = assertIs<WeatherUiState.Content>(coordinator.state.value)
        assertTrue(second.forecast.isFromCache)
        assertEquals(1, remoteHits)

        now += 120_000L
        shouldFail = true
        coordinator.loadCity(delhi)
        val fallback = assertIs<WeatherUiState.Content>(coordinator.state.value)
        assertTrue(fallback.forecast.isFromCache)
        assertEquals("Upstream 503", fallback.staleWarning)
        assertEquals("Clear sky", WmoWeatherCodeCatalog.resolve(0))
    }
}
