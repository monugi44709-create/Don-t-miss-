package com.example.data.remote

import com.example.data.model.OpenErApiResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface OpenErApiService {
    @GET("v6/latest/{base}")
    suspend fun getLatestRates(@Path("base") base: String): OpenErApiResponse
}
