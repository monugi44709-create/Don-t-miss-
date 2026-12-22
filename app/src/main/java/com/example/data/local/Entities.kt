package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_rates")
data class CachedRateEntity(
    @PrimaryKey val baseCode: String,
    val ratesJson: String,
    val dailyChangeJson: String = "{}",
    val lastUpdatedMillis: Long,
    val providerLastUpdateUtc: String,
)

@Entity(tableName = "favorite_pairs")
data class FavoritePairEntity(
    @PrimaryKey val pairKey: String, // e.g., "INR_USD"
    val fromCode: String,
    val toCode: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "conversion_history")
data class ConversionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromCode: String,
    val toCode: String,
    val inputAmount: Double,
    val convertedAmount: Double,
    val rateUsed: Double,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isLiveRate: Boolean = true,
)

@Entity(tableName = "historical_cache")
data class HistoricalCacheEntity(
    @PrimaryKey val cacheKey: String, // e.g. "INR_USD_D30"
    val pointsJson: String,
    val fetchedAtMillis: Long,
)
