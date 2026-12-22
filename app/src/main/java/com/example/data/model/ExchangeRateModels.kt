package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    val result: String = "",
    @Json(name = "provider") val provider: String? = null,
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long = 0L,
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String = "",
    @Json(name = "time_next_update_unix") val timeNextUpdateUnix: Long = 0L,
    @Json(name = "base_code") val baseCode: String = "",
    val rates: Map<String, Double> = emptyMap(),
    @Json(name = "error-type") val errorType: String? = null,
)

@JsonClass(generateAdapter = true)
data class FrankfurterTimeSeriesResponse(
    val amount: Double = 1.0,
    val base: String = "",
    @Json(name = "start_date") val startDate: String = "",
    @Json(name = "end_date") val endDate: String = "",
    val rates: Map<String, Map<String, Double>> = emptyMap(),
)
