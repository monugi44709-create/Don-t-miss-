package com.example.data.remote

import com.example.data.model.FrankfurterTimeSeriesResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface FrankfurterApiService {
    @GET("v1/{range}")
    suspend fun getTimeSeries(
        @Path("range", encoded = true) range: String,
        @Query("base") base: String,
        @Query("symbols") symbols: String,
    ): FrankfurterTimeSeriesResponse

    @GET("v1/{range}")
    suspend fun getAllTimeSeries(
        @Path("range", encoded = true) range: String,
        @Query("base") base: String,
    ): FrankfurterTimeSeriesResponse
}
