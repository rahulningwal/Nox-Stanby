package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: CurrentWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double,
    @Json(name = "weather_code") val weatherCode: Int,
    @Json(name = "is_day") val isDay: Int = 1
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val name: String,
    val country: String? = null,
    val admin1: String? = null,
    val latitude: Double,
    val longitude: Double
)

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code,is_day"
    ): OpenMeteoResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") query: String,
        @Query("count") count: Int = 5,
        @Query("language") language: String = "en"
    ): GeocodingResponse
}

data class CitySearchResult(
    val displayName: String,
    val city: String,
    val latitude: Double,
    val longitude: Double
)

class WeatherRepository(private val localRepository: NoxLocalRepository) {

    private val moshi = Moshi.Builder().build()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    suspend fun refreshWeather(city: String, latitude: Double, longitude: Double): Result<CachedWeatherEntity> {
        return try {
            val response = forecastApi.getCurrentWeather(latitude = latitude, longitude = longitude)
            val current = response.current ?: return Result.failure(IllegalStateException("Weather payload empty"))
            val entity = CachedWeatherEntity(
                id = 1,
                city = city,
                latitude = latitude,
                longitude = longitude,
                temperatureCelsius = current.temperature2m,
                weatherCode = current.weatherCode,
                conditionLabel = mapWmoCodeToLabel(current.weatherCode),
                isDay = current.isDay == 1,
                updatedAtMillis = System.currentTimeMillis()
            )
            localRepository.cacheWeather(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> {
        if (query.trim().length < 2) return Result.success(emptyList())
        return try {
            val results = geocodingApi.searchCity(query.trim()).results.orEmpty().map { item ->
                val suffix = listOfNotNull(item.admin1, item.country).joinToString(", ")
                CitySearchResult(
                    displayName = if (suffix.isNotEmpty()) "${item.name}, $suffix" else item.name,
                    city = item.name,
                    latitude = item.latitude,
                    longitude = item.longitude
                )
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun celsiusToFahrenheit(c: Double): Double = (c * 9.0 / 5.0) + 32.0

        fun mapWmoCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear"
            1 -> "Mostly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Showers"
            85, 86 -> "Snow Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Cloudy"
        }
    }
}
