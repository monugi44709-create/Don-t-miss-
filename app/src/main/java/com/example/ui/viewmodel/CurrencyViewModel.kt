package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.FavoritePairEntity
import com.example.data.local.SettingsPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyCatalog
import com.example.data.model.CurrencyInfo
import com.example.data.model.ExchangeRatesState
import com.example.data.model.HistoricalSeriesResult
import com.example.data.model.HistoryRange
import com.example.data.model.NumberFormatStyle
import com.example.data.model.RateSource
import com.example.data.model.RefreshInterval
import com.example.data.model.ThemeMode
import com.example.data.repository.CurrencyRepository
import com.example.domain.CalculatorEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab {
    HOME,
    RATES,
    HISTORY,
    SETTINGS,
}

data class ConverterUiState(
    val fromCode: String = "INR",
    val toCode: String = "USD",
    val amountInput: String = "1000",
    val ratesState: ExchangeRatesState = ExchangeRatesState(baseCode = "INR", isRefreshing = true),
    val availableCurrencies: List<CurrencyInfo> = CurrencyCatalog.ALL_CURRENCIES,
    val selectedTab: AppTab = AppTab.HOME,
    val ratesSearchQuery: String = "",
    val ratesBaseCode: String = "USD",
    val ratesTabState: ExchangeRatesState = ExchangeRatesState(baseCode = "USD", isRefreshing = true),
    val chartFromCode: String = "INR",
    val chartToCode: String = "USD",
    val chartCompareCode: String? = null,
    val chartRange: HistoryRange = HistoryRange.D30,
    val historicalResult: HistoricalSeriesResult? = null,
    val isLoadingHistory: Boolean = false,
    val statusToast: String? = null,
) {
    val parsedAmount: Double
        get() = amountInput.replace(",", "").toDoubleOrNull()
            ?: CalculatorEngine.evaluate(amountInput)
            ?: 0.0

    val currentRate: Double
        get() = if (fromCode == toCode) 1.0 else ratesState.rates[toCode] ?: 0.0

    val inverseRate: Double
        get() = if (currentRate > 0.0) 1.0 / currentRate else 0.0

    val convertedAmount: Double
        get() = if (currentRate > 0.0 && parsedAmount >= 0.0) parsedAmount * currentRate else 0.0
}

class CurrencyViewModel(
    private val repository: CurrencyRepository,
    private val settingsPreferences: SettingsPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConverterUiState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsPreferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val favorites: StateFlow<List<FavoritePairEntity>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversionHistory: StateFlow<List<ConversionHistoryEntity>> = repository.conversionHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var autoRefreshJob: Job? = null

    init {
        viewModelScope.launch {
            val initialSettings = settingsPreferences.settingsFlow.first()
            _uiState.update {
                it.copy(
                    fromCode = initialSettings.defaultFromCurrency,
                    toCode = initialSettings.defaultToCurrency,
                    chartFromCode = initialSettings.defaultFromCurrency,
                    chartToCode = initialSettings.defaultToCurrency,
                    ratesBaseCode = initialSettings.defaultFromCurrency,
                )
            }
            refreshConverterRates(force = false)
            refreshRatesTab(force = false)
            loadHistoricalChart()
            scheduleAutoRefresh(initialSettings.refreshInterval)
        }

        // Watch refresh interval changes
        viewModelScope.launch {
            settingsPreferences.settingsFlow.collect { s ->
                scheduleAutoRefresh(s.refreshInterval)
            }
        }
    }

    private fun scheduleAutoRefresh(interval: RefreshInterval) {
        autoRefreshJob?.cancel()
        if (interval.minutes <= 0) return
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(interval.minutes * 60_000L)
                refreshConverterRates(force = true)
                refreshRatesTab(force = true)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == AppTab.RATES && _uiState.value.ratesTabState.rates.isEmpty()) {
            refreshRatesTab(force = false)
        } else if (tab == AppTab.HISTORY && _uiState.value.historicalResult == null) {
            loadHistoricalChart()
        }
    }

    fun updateAmountInput(input: String) {
        // Allow digits, single decimal, and basic calculator characters gracefully
        val sanitized = input.filter { it.isDigit() || it == '.' }
        val dotCount = sanitized.count { it == '.' }
        val clean = if (dotCount > 1) {
            val firstDot = sanitized.indexOf('.')
            sanitized.substring(0, firstDot + 1) + sanitized.substring(firstDot + 1).replace(".", "")
        } else {
            sanitized
        }
        _uiState.update { it.copy(amountInput = clean) }
    }

    fun setAmountFromCalculator(value: Double) {
        val formatted = CalculatorEngine.formatCalculatorResult(value)
        _uiState.update { it.copy(amountInput = formatted) }
    }

    fun selectFromCurrency(code: String) {
        val upper = code.uppercase()
        _uiState.update { it.copy(fromCode = upper, chartFromCode = upper) }
        refreshConverterRates(force = false)
        if (_uiState.value.selectedTab == AppTab.HISTORY) {
            loadHistoricalChart()
        }
    }

    fun selectToCurrency(code: String) {
        val upper = code.uppercase()
        _uiState.update { it.copy(toCode = upper, chartToCode = upper) }
        if (_uiState.value.selectedTab == AppTab.HISTORY) {
            loadHistoricalChart()
        }
    }

    fun swapCurrencies() {
        _uiState.update {
            it.copy(
                fromCode = it.toCode,
                toCode = it.fromCode,
                chartFromCode = it.toCode,
                chartToCode = it.fromCode,
            )
        }
        refreshConverterRates(force = false)
        if (_uiState.value.selectedTab == AppTab.HISTORY) {
            loadHistoricalChart()
        }
    }

    fun applyPair(fromCode: String, toCode: String, navigateToHome: Boolean = false) {
        _uiState.update {
            it.copy(
                fromCode = fromCode.uppercase(),
                toCode = toCode.uppercase(),
                chartFromCode = fromCode.uppercase(),
                chartToCode = toCode.uppercase(),
                selectedTab = if (navigateToHome) AppTab.HOME else it.selectedTab,
            )
        }
        refreshConverterRates(force = false)
    }

    fun applyQuickAmount(amount: String) {
        _uiState.update { it.copy(amountInput = amount) }
    }

    fun refreshConverterRates(force: Boolean = true) {
        val base = _uiState.value.fromCode
        viewModelScope.launch {
            _uiState.update {
                it.copy(ratesState = it.ratesState.copy(baseCode = base, isRefreshing = true))
            }
            val result = repository.fetchRates(base, forceRefresh = force)
            val mergedCurrencies = CurrencyCatalog.getAllMergedWithCodes(result.rates.keys)
            _uiState.update { state ->
                val syncedRatesTab = if (state.ratesBaseCode == base) result else state.ratesTabState
                state.copy(
                    ratesState = result,
                    ratesTabState = syncedRatesTab,
                    availableCurrencies = mergedCurrencies,
                )
            }
        }
    }

    fun setRatesBaseCurrency(code: String) {
        _uiState.update { it.copy(ratesBaseCode = code.uppercase()) }
        refreshRatesTab(force = false)
    }

    fun updateRatesSearch(query: String) {
        _uiState.update { it.copy(ratesSearchQuery = query) }
    }

    fun refreshRatesTab(force: Boolean = true) {
        val base = _uiState.value.ratesBaseCode
        viewModelScope.launch {
            _uiState.update {
                it.copy(ratesTabState = it.ratesTabState.copy(baseCode = base, isRefreshing = true))
            }
            val result = repository.fetchRates(base, forceRefresh = force)
            val mergedCurrencies = CurrencyCatalog.getAllMergedWithCodes(result.rates.keys)
            _uiState.update {
                it.copy(
                    ratesTabState = result,
                    availableCurrencies = mergedCurrencies,
                )
            }
        }
    }

    fun toggleFavoritePair(fromCode: String, toCode: String) {
        val pairKey = "${fromCode.uppercase()}_${toCode.uppercase()}"
        val exists = favorites.value.any { it.pairKey == pairKey }
        viewModelScope.launch {
            repository.toggleFavorite(fromCode, toCode, exists)
            showToast(if (exists) "Removed $fromCode/$toCode from favorites" else "Saved $fromCode/$toCode to favorites")
        }
    }

    fun removeFavorite(pairKey: String) {
        viewModelScope.launch {
            repository.removeFavorite(pairKey)
            showToast("Favorite removed")
        }
    }

    fun saveCurrentConversion() {
        val state = _uiState.value
        val amount = state.parsedAmount
        val rate = state.currentRate
        if (amount <= 0.0 || rate <= 0.0) {
            showToast("Enter a valid amount with active rates to save")
            return
        }
        viewModelScope.launch {
            repository.recordConversion(
                fromCode = state.fromCode,
                toCode = state.toCode,
                inputAmount = amount,
                convertedAmount = state.convertedAmount,
                rateUsed = rate,
                isLiveRate = state.ratesState.source == RateSource.LIVE,
            )
            showToast("Conversion saved to History")
        }
    }

    fun loadConversionFromHistory(entity: ConversionHistoryEntity) {
        _uiState.update {
            it.copy(
                fromCode = entity.fromCode,
                toCode = entity.toCode,
                amountInput = CalculatorEngine.formatCalculatorResult(entity.inputAmount),
                selectedTab = AppTab.HOME,
            )
        }
        refreshConverterRates(force = false)
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearConversionHistory() {
        viewModelScope.launch {
            repository.clearConversionHistory()
            showToast("Conversion history cleared")
        }
    }

    // Historical chart actions
    fun setChartRange(range: HistoryRange) {
        _uiState.update { it.copy(chartRange = range) }
        loadHistoricalChart()
    }

    fun setChartPair(fromCode: String, toCode: String) {
        _uiState.update {
            it.copy(
                chartFromCode = fromCode.uppercase(),
                chartToCode = toCode.uppercase(),
            )
        }
        loadHistoricalChart()
    }

    fun swapChartCurrencies() {
        _uiState.update {
            it.copy(
                chartFromCode = it.chartToCode,
                chartToCode = it.chartFromCode,
            )
        }
        loadHistoricalChart()
    }

    fun setChartComparisonCurrency(code: String?) {
        _uiState.update { it.copy(chartCompareCode = code?.uppercase()) }
        loadHistoricalChart()
    }

    fun loadHistoricalChart() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true) }
            val result = repository.fetchHistoricalSeries(
                fromCode = state.chartFromCode,
                toCode = state.chartToCode,
                range = state.chartRange,
                comparisonCode = state.chartCompareCode,
            )
            _uiState.update {
                it.copy(
                    historicalResult = result,
                    isLoadingHistory = false,
                )
            }
        }
    }

    // Settings actions
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsPreferences.setThemeMode(mode) }
    }

    fun setDefaultFromCurrency(code: String) {
        viewModelScope.launch { settingsPreferences.setDefaultFromCurrency(code) }
    }

    fun setDefaultToCurrency(code: String) {
        viewModelScope.launch { settingsPreferences.setDefaultToCurrency(code) }
    }

    fun setNumberFormat(style: NumberFormatStyle) {
        viewModelScope.launch { settingsPreferences.setNumberFormat(style) }
    }

    fun setRefreshInterval(interval: RefreshInterval) {
        viewModelScope.launch { settingsPreferences.setRefreshInterval(interval) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsPreferences.setLanguage(language) }
    }

    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setAutoSave(enabled) }
    }

    fun clearRateCache() {
        viewModelScope.launch {
            repository.clearRateCache()
            showToast("Offline rate cache cleared")
            refreshConverterRates(force = true)
            refreshRatesTab(force = true)
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(statusToast = message) }
    }

    class Factory(
        private val repository: CurrencyRepository,
        private val settingsPreferences: SettingsPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CurrencyViewModel::class.java)) {
                return CurrencyViewModel(repository, settingsPreferences) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
