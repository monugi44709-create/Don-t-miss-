package com.example.data.repository

import com.example.data.local.ConversionHistoryDao
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.CachedRateEntity
import com.example.data.local.FavoriteDao
import com.example.data.local.FavoritePairEntity
import com.example.data.local.HistoricalCacheDao
import com.example.data.local.HistoricalCacheEntity
import com.example.data.local.RateCacheDao
import com.example.data.model.ExchangeRatesState
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoricalSeriesResult
import com.example.data.model.HistoryRange
import com.example.data.model.RateSource
import com.example.data.remote.FrankfurterApiService
import com.example.data.remote.OpenErApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CurrencyRepository(
    private val openErApi: OpenErApiService,
    private val frankfurterApi: FrankfurterApiService,
    private val rateCacheDao: RateCacheDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: ConversionHistoryDao,
    private val historicalCacheDao: HistoricalCacheDao,
    private val moshi: Moshi,
) {
    private val doubleMapAdapter = moshi.adapter<Map<String, Double>>(
        Types.newParameterizedType(Map::class.java, String::class.java, java.lang.Double::class.java)
    )
    private val pointsListAdapter = moshi.adapter<List<HistoricalPoint>>(
        Types.newParameterizedType(List::class.java, HistoricalPoint::class.java)
    )

    val favorites: Flow<List<FavoritePairEntity>> = favoriteDao.observeFavorites()
    val conversionHistory: Flow<List<ConversionHistoryEntity>> = historyDao.observeHistory()

    suspend fun fetchRates(baseCode: String, forceRefresh: Boolean = false): ExchangeRatesState =
        withContext(Dispatchers.IO) {
            val normalizedBase = baseCode.uppercase()
            val cached = rateCacheDao.getRatesForBase(normalizedBase)

            // Return recent cache immediately if fresh (< 5 minutes) and not forced
            if (!forceRefresh && cached != null) {
                val ageMs = System.currentTimeMillis() - cached.lastUpdatedMillis
                if (ageMs < 5 * 60 * 1000L) {
                    val cachedRates = decodeDoubleMap(cached.ratesJson)
                    val cachedChanges = decodeDoubleMap(cached.dailyChangeJson)
                    if (cachedRates.isNotEmpty()) {
                        return@withContext ExchangeRatesState(
                            baseCode = normalizedBase,
                            rates = cachedRates,
                            dailyChangePercent = cachedChanges,
                            lastUpdatedMillis = cached.lastUpdatedMillis,
                            providerLastUpdateUtc = cached.providerLastUpdateUtc,
                            source = RateSource.LIVE,
                        )
                    }
                }
            }

            try {
                val response = openErApi.getLatestRates(normalizedBase)
                if (response.result.equals("success", ignoreCase = true) && response.rates.isNotEmpty()) {
                    // Best-effort fetch of daily % change from Frankfurter API (non-blocking if unavailable)
                    val dailyChanges = fetchDailyChangePercents(normalizedBase)
                        .ifEmpty { cached?.let { decodeDoubleMap(it.dailyChangeJson) } ?: emptyMap() }

                    val updatedMillis = System.currentTimeMillis()
                    rateCacheDao.upsertRates(
                        CachedRateEntity(
                            baseCode = normalizedBase,
                            ratesJson = doubleMapAdapter.toJson(response.rates),
                            dailyChangeJson = doubleMapAdapter.toJson(dailyChanges),
                            lastUpdatedMillis = updatedMillis,
                            providerLastUpdateUtc = response.timeLastUpdateUtc,
                        )
                    )
                    ExchangeRatesState(
                        baseCode = normalizedBase,
                        rates = response.rates,
                        dailyChangePercent = dailyChanges,
                        lastUpdatedMillis = updatedMillis,
                        providerLastUpdateUtc = response.timeLastUpdateUtc,
                        source = RateSource.LIVE,
                    )
                } else {
                    fallbackToCacheOrError(
                        normalizedBase,
                        cached,
                        "Exchange-rate service returned an error: ${response.errorType ?: "unknown"}"
                    )
                }
            } catch (e: IOException) {
                fallbackToCacheOrError(
                    normalizedBase,
                    cached,
                    "No internet connection. Showing offline cached rates."
                )
            } catch (e: Exception) {
                fallbackToCacheOrError(
                    normalizedBase,
                    cached,
                    "Unable to fetch live rates (${e.localizedMessage ?: "network error"})."
                )
            }
        }

    private fun fallbackToCacheOrError(
        baseCode: String,
        cached: CachedRateEntity?,
        reason: String,
    ): ExchangeRatesState {
        if (cached != null) {
            val cachedRates = decodeDoubleMap(cached.ratesJson)
            if (cachedRates.isNotEmpty()) {
                return ExchangeRatesState(
                    baseCode = baseCode,
                    rates = cachedRates,
                    dailyChangePercent = decodeDoubleMap(cached.dailyChangeJson),
                    lastUpdatedMillis = cached.lastUpdatedMillis,
                    providerLastUpdateUtc = cached.providerLastUpdateUtc,
                    source = RateSource.CACHED,
                    errorMessage = reason,
                )
            }
        }
        return ExchangeRatesState(
            baseCode = baseCode,
            rates = emptyMap(),
            dailyChangePercent = emptyMap(),
            lastUpdatedMillis = 0L,
            providerLastUpdateUtc = "",
            source = RateSource.UNAVAILABLE,
            errorMessage = reason,
        )
    }

    private suspend fun fetchDailyChangePercents(baseCode: String): Map<String, Double> {
        return try {
            val (start, end) = dateRangeStrings(daysBack = 7)
            val response = frankfurterApi.getAllTimeSeries("$start..$end", baseCode)
            val sortedDates = response.rates.keys.sorted()
            if (sortedDates.size < 2) return emptyMap()
            val prevMap = response.rates[sortedDates[sortedDates.size - 2]] ?: return emptyMap()
            val latestMap = response.rates[sortedDates.last()] ?: return emptyMap()
            buildMap {
                latestMap.forEach { (code, latestRate) ->
                    val prevRate = prevMap[code]
                    if (prevRate != null && prevRate > 0.0) {
                        put(code, ((latestRate - prevRate) / prevRate) * 100.0)
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun fetchHistoricalSeries(
        fromCode: String,
        toCode: String,
        range: HistoryRange,
        comparisonCode: String? = null,
    ): HistoricalSeriesResult = withContext(Dispatchers.IO) {
        val from = fromCode.uppercase()
        val to = toCode.uppercase()
        val compare = comparisonCode?.uppercase()?.takeIf { it != to && it != from }

        if (from == to) {
            return@withContext HistoricalSeriesResult(
                fromCode = from,
                toCode = to,
                range = range,
                points = emptyList(),
                isUnavailable = true,
                message = "Select two different currencies to view historical movement.",
            )
        }

        val cacheKey = "${from}_${to}_${range.name}"
        val cachedSeries = historicalCacheDao.getSeries(cacheKey)
        val symbols = if (compare != null) "$to,$compare" else to
        val (startDate, endDate) = dateRangeStrings(range.daysBack)

        try {
            val response = frankfurterApi.getTimeSeries("$startDate..$endDate", from, symbols)
            val sortedEntries = response.rates.entries.sortedBy { it.key }
            val primaryPoints = sortedEntries.mapNotNull { (isoDate, map) ->
                map[to]?.let { rate ->
                    HistoricalPoint(
                        dateLabel = formatAxisDate(isoDate, range),
                        rate = rate,
                        isoDate = isoDate,
                    )
                }
            }
            val comparePoints = if (compare != null) {
                sortedEntries.mapNotNull { (isoDate, map) ->
                    map[compare]?.let { rate ->
                        HistoricalPoint(
                            dateLabel = formatAxisDate(isoDate, range),
                            rate = rate,
                            isoDate = isoDate,
                        )
                    }
                }
            } else emptyList()

            if (primaryPoints.isNotEmpty()) {
                historicalCacheDao.upsertSeries(
                    HistoricalCacheEntity(
                        cacheKey = cacheKey,
                        pointsJson = pointsListAdapter.toJson(primaryPoints),
                        fetchedAtMillis = System.currentTimeMillis(),
                    )
                )
                return@withContext HistoricalSeriesResult(
                    fromCode = from,
                    toCode = to,
                    range = range,
                    points = primaryPoints,
                    comparisonPoints = comparePoints,
                    comparisonCode = compare.takeIf { comparePoints.isNotEmpty() },
                    isFromCache = false,
                )
            } else {
                return@withContext fallbackHistorical(from, to, range, cachedSeries, "No ECB historical data available for $from/$to.")
            }
        } catch (_: Exception) {
            return@withContext fallbackHistorical(
                from,
                to,
                range,
                cachedSeries,
                "Historical rates are currently unavailable for $from/$to (ECB covers 30+ major floating currencies; pegged currencies like AED/SAR aren't published in ECB history)."
            )
        }
    }

    private fun fallbackHistorical(
        from: String,
        to: String,
        range: HistoryRange,
        cached: HistoricalCacheEntity?,
        message: String,
    ): HistoricalSeriesResult {
        if (cached != null) {
            val pts = try {
                pointsListAdapter.fromJson(cached.pointsJson) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            if (pts.isNotEmpty()) {
                return HistoricalSeriesResult(
                    fromCode = from,
                    toCode = to,
                    range = range,
                    points = pts,
                    isFromCache = true,
                    message = "Showing cached historical series (offline).",
                )
            }
        }
        return HistoricalSeriesResult(
            fromCode = from,
            toCode = to,
            range = range,
            points = emptyList(),
            isUnavailable = true,
            message = message,
        )
    }

    suspend fun toggleFavorite(fromCode: String, toCode: String, currentlyFavorite: Boolean) {
        val pairKey = "${fromCode.uppercase()}_${toCode.uppercase()}"
        if (currentlyFavorite) {
            favoriteDao.removeFavorite(pairKey)
        } else {
            favoriteDao.addFavorite(
                FavoritePairEntity(
                    pairKey = pairKey,
                    fromCode = fromCode.uppercase(),
                    toCode = toCode.uppercase(),
                )
            )
        }
    }

    suspend fun removeFavorite(pairKey: String) {
        favoriteDao.removeFavorite(pairKey)
    }

    suspend fun recordConversion(
        fromCode: String,
        toCode: String,
        inputAmount: Double,
        convertedAmount: Double,
        rateUsed: Double,
        isLiveRate: Boolean,
    ) {
        if (inputAmount <= 0.0 || rateUsed <= 0.0) return
        historyDao.insertHistory(
            ConversionHistoryEntity(
                fromCode = fromCode.uppercase(),
                toCode = toCode.uppercase(),
                inputAmount = inputAmount,
                convertedAmount = convertedAmount,
                rateUsed = rateUsed,
                timestampMillis = System.currentTimeMillis(),
                isLiveRate = isLiveRate,
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearConversionHistory() {
        historyDao.clearAll()
    }

    suspend fun clearRateCache() {
        rateCacheDao.clearAllRates()
        historicalCacheDao.clearAllSeries()
    }

    private fun decodeDoubleMap(json: String): Map<String, Double> {
        return try {
            doubleMapAdapter.fromJson(json) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun dateRangeStrings(daysBack: Int): Pair<String, String> {
        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val end = iso.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -daysBack)
        val start = iso.format(cal.time)
        return start to end
    }

    private fun formatAxisDate(isoDate: String, range: HistoryRange): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val outFmt = when (range) {
                HistoryRange.H24, HistoryRange.D7 -> SimpleDateFormat("EEE", Locale.US)
                HistoryRange.D30 -> SimpleDateFormat("d MMM", Locale.US)
                HistoryRange.M6, HistoryRange.Y1 -> SimpleDateFormat("MMM yy", Locale.US)
            }
            outFmt.format(date)
        } catch (_: Exception) {
            isoDate
        }
    }
}
