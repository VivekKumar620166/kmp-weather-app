# KMP Weather App (Shared Domain & Offline Cache Engine)

Kotlin Multiplatform (`commonMain`, `jvmMain`, `commonTest`) weather forecasting engine built around Open-Meteo JSON decoding, `expect`/`actual` platform clock bindings, TTL cache reads, and stale-while-offline fallback.

## Architecture
- `commonMain/PlatformExpect.kt` & `jvmMain/PlatformExpect.jvm.kt`: `expect`/`actual` platform abstractions.
- `commonMain/data/OpenMeteoParser.kt`: `kotlinx.serialization` parser + `O(1)` WMO weather code catalog.
- `commonMain/domain/WeatherForecastCoordinator.kt`: Unidirectional `StateFlow<WeatherUiState>` coordinator with `CancellationException` preservation, TTL hit bypass, and stale cache fallback on upstream errors.

## Verification
```bash
./gradlew jvmTest
```
