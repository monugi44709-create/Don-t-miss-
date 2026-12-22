package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RateCacheDao {
    @Query("SELECT * FROM cached_rates WHERE baseCode = :baseCode LIMIT 1")
    suspend fun getRatesForBase(baseCode: String): CachedRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRates(entity: CachedRateEntity)

    @Query("DELETE FROM cached_rates")
    suspend fun clearAllRates()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_pairs ORDER BY createdAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoritePairEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoritePairEntity)

    @Query("DELETE FROM favorite_pairs WHERE pairKey = :pairKey")
    suspend fun removeFavorite(pairKey: String)
}

@Dao
interface ConversionHistoryDao {
    @Query("SELECT * FROM conversion_history ORDER BY timestampMillis DESC LIMIT 200")
    fun observeHistory(): Flow<List<ConversionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: ConversionHistoryEntity)

    @Query("DELETE FROM conversion_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM conversion_history")
    suspend fun clearAll()
}

@Dao
interface HistoricalCacheDao {
    @Query("SELECT * FROM historical_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getSeries(cacheKey: String): HistoricalCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeries(entity: HistoricalCacheEntity)

    @Query("DELETE FROM historical_cache")
    suspend fun clearAllSeries()
}
