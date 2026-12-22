package com.example.data.model

enum class RateSource {
    LIVE,
    CACHED,
    UNAVAILABLE,
}

data class ExchangeRatesState(
    val baseCode: String = "INR",
    val rates: Map<String, Double> = emptyMap(),
    val dailyChangePercent: Map<String, Double> = emptyMap(),
    val lastUpdatedMillis: Long = 0L,
    val providerLastUpdateUtc: String = "",
    val source: RateSource = RateSource.UNAVAILABLE,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

enum class HistoryRange(val label: String, val daysBack: Int) {
    H24("24H", 3),
    D7("7D", 7),
    D30("30D", 30),
    M6("6M", 180),
    Y1("1Y", 365),
}

data class HistoricalPoint(
    val dateLabel: String,
    val rate: Double,
    val isoDate: String,
)

data class HistoricalSeriesResult(
    val fromCode: String,
    val toCode: String,
    val range: HistoryRange,
    val points: List<HistoricalPoint>,
    val comparisonPoints: List<HistoricalPoint> = emptyList(),
    val comparisonCode: String? = null,
    val isFromCache: Boolean = false,
    val isUnavailable: Boolean = false,
    val message: String? = null,
) {
    val high: Double get() = points.maxOfOrNull { it.rate } ?: 0.0
    val low: Double get() = points.minOfOrNull { it.rate } ?: 0.0
    val average: Double get() = if (points.isEmpty()) 0.0 else points.map { it.rate }.average()
    val changePercent: Double
        get() {
            if (points.size < 2) return 0.0
            val first = points.first().rate
            val last = points.last().rate
            return if (first == 0.0) 0.0 else ((last - first) / first) * 100.0
        }
}
