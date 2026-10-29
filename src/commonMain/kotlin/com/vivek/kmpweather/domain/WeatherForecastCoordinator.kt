package com.vivek.kmpweather.domain

import com.vivek.kmpweather.currentEpochMillis
import com.vivek.kmpweather.data.OpenMeteoParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface WeatherRemoteDataSource {
    suspend fun fetchRawForecast(city: CityCoordinate): String
}

interface WeatherCacheStore {
    suspend fun read(cityId: String): WeatherForecast?
    suspend fun write(forecast: WeatherForecast)
}

class InMemoryWeatherCacheStore : WeatherCacheStore {
    private val entries = LinkedHashMap<String, WeatherForecast>()

    override suspend fun read(cityId: String): WeatherForecast? = entries[cityId]

    override suspend fun write(forecast: WeatherForecast) {
        entries[forecast.city.id] = forecast
    }
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Content(val forecast: WeatherForecast, val staleWarning: String? = null) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherForecastCoordinator(
    private val remote: WeatherRemoteDataSource,
    private val cache: WeatherCacheStore,
    private val parser: OpenMeteoParser = OpenMeteoParser(),
    private val clockMs: () -> Long = ::currentEpochMillis,
    private val cacheTtlMs: Long = 15 * 60 * 1000L,
) {
    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    suspend fun loadCity(city: CityCoordinate, forceRefresh: Boolean = false) {
        val cached = cache.read(city.id)
        val now = clockMs()
        if (!forceRefresh && cached != null && (now - cached.updatedAtEpochMs) <= cacheTtlMs) {
            _state.value = WeatherUiState.Content(forecast = cached.copy(isFromCache = true))
            return
        }

        _state.value = WeatherUiState.Loading
        try {
            val raw = remote.fetchRawForecast(city)
            val fresh = parser.parse(city, raw, now)
            cache.write(fresh)
            _state.value = WeatherUiState.Content(forecast = fresh)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            if (cached != null) {
                _state.value = WeatherUiState.Content(
                    forecast = cached.copy(isFromCache = true),
                    staleWarning = err.message ?: "Offline fallback",
                )
            } else {
                _state.value = WeatherUiState.Error(err.message ?: "Forecast unavailable")
            }
        }
    }
}
