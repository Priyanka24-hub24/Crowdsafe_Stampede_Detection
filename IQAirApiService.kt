package com.example.crowdsafepro.network

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.Call

data class AirQualityResponse(
    val status: String,
    val data: CityData
)

data class CityData(
    val city: String,
    val state: String,
    val country: String,
    val current: CurrentData
)

data class CurrentData(
    val pollution: PollutionData
)

data class PollutionData(
    val aqius: Int  // US AQI
)

interface IQAirApiService {
    @GET("v2/nearest_city")
    fun getNearestCityAirQuality(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("key") apiKey: String
    ): Call<AirQualityResponse>
}
