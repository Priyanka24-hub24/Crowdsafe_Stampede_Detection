package com.example.crowdsafepro.network

import retrofit2.http.GET
import retrofit2.http.Query

interface AirQualityApi {
    @GET("v2/city")
    suspend fun getCityAirQuality(
        @Query("city") city: String,
        @Query("state") state: String,
        @Query("country") country: String,
        @Query("key") apiKey: String
    ): AirQualityResponse
}
