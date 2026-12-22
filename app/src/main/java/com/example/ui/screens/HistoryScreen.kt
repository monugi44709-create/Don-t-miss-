package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ConversionHistoryEntity
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyCatalog
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoryRange
import com.example.domain.LocalAppStrings
import com.example.domain.NumberFormatter
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.InteractiveRateLineChart
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.NumericStyles
import com.example.ui.viewmodel.ConverterUiState

private enum class ChartPickerTarget { FROM, TO, COMPARE }

@Composable
fun HistoryScreen(
    uiState: ConverterUiState,
    settings: AppSettings,
    conversionHistory: List<ConversionHistoryEntity>,
    onSelectRange: (HistoryRange) -> Unit,
    onSelectChartPair: (String, String) -> Unit,
    onSwapChartPair: () -> Unit,
    onSelectComparison: (String?) -> Unit,
    onRefreshChart: () -> Unit,
    onLoadConversion: (ConversionHistoryEntity) -> Unit,
    onDeleteConversion: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var activeSegment by remember { mutableIntStateOf(0) } // 0 = Charts, 1 = Conversions
    var pickerTarget by remember { mutableStateOf<ChartPickerTarget?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (activeSegment == 0) "Market History" else "Saved Conversions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (activeSegment == 0) {
                    IconButton(
                        onClick = onRefreshChart,
                        modifier = Modifier.testTag("chart_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refresh,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else if (conversionHistory.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = strings.clearAll,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.clearAll, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Segmented Switcher
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(
                        Triple(0, strings.chartsTab, Icons.Rounded.ShowChart),
                        Triple(1, "${strings.conversionsTab} (${conversionHistory.size})", Icons.Rounded.History),
                    ).forEach { (idx, label, icon) ->
                        val selected = activeSegment == idx
                        Surface(
                            onClick = { activeSegment = idx },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("history_segment_$idx"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shadowElevation = if (selected) 2.dp else 0.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (activeSegment == 0) {
                ChartsTabContent(
                    uiState = uiState,
                    onSelectRange = onSelectRange,
                    onOpenPicker = { pickerTarget = it },
                    onSwapPair = onSwapChartPair,
                    onClearComparison = { onSelectComparison(null) },
                )
            } else {
                ConversionsListContent(
                    conversionHistory = conversionHistory,
                    settings = settings,
                    onLoadConversion = onLoadConversion,
                    onDeleteConversion = onDeleteConversion,
                )
            }
        }
    }

    pickerTarget?.let { target ->
        val selectedCode = when (target) {
            ChartPickerTarget.FROM -> uiState.chartFromCode
            ChartPickerTarget.TO -> uiState.chartToCode
            ChartPickerTarget.COMPARE -> uiState.chartCompareCode ?: ""
        }
        CurrencyPickerSheet(
            title = when (target) {
                ChartPickerTarget.FROM -> "Chart Base Currency"
                ChartPickerTarget.TO -> "Chart Target Currency"
                ChartPickerTarget.COMPARE -> "Compare With Currency"
            },
            selectedCode = selectedCode,
            currencies = uiState.availableCurrencies,
            onSelect = { info ->
                when (target) {
                    ChartPickerTarget.FROM -> onSelectChartPair(info.code, uiState.chartToCode)
                    ChartPickerTarget.TO -> onSelectChartPair(uiState.chartFromCode, info.code)
                    ChartPickerTarget.COMPARE -> onSelectComparison(info.code)
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Conversion History?") },
            text = { Text("This will permanently remove all saved local conversions from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(strings.clearAll)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}

@Composable
private fun ChartsTabContent(
    uiState: ConverterUiState,
    onSelectRange: (HistoryRange) -> Unit,
    onOpenPicker: (ChartPickerTarget) -> Unit,
    onSwapPair: () -> Unit,
    onClearComparison: () -> Unit,
) {
    val market = LocalMarketColors.current
    val fromInfo = remember(uiState.chartFromCode) { CurrencyCatalog.get(uiState.chartFromCode) }
    val toInfo = remember(uiState.chartToCode) { CurrencyCatalog.get(uiState.chartToCode) }
    val compareInfo = remember(uiState.chartCompareCode) { uiState.chartCompareCode?.let { CurrencyCatalog.get(it) } }
    var scrubbedPoint by remember(uiState.historicalResult) { mutableStateOf<HistoricalPoint?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Pair selector card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            onClick = { onOpenPicker(ChartPickerTarget.FROM) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chart_from_selector"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(fromInfo.flag, fontSize = 20.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    fromInfo.code,
                                    style = NumericStyles.rateLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        IconButton(
                            onClick = onSwapPair,
                            modifier = Modifier.testTag("chart_swap_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap chart currencies",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Surface(
                            onClick = { onOpenPicker(ChartPickerTarget.TO) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chart_to_selector"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(toInfo.flag, fontSize = 20.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    toInfo.code,
                                    style = NumericStyles.rateLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Compare currency bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            onClick = { onOpenPicker(ChartPickerTarget.COMPARE) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (compareInfo != null) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chart_compare_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = "Compare currency",
                                    tint = if (compareInfo != null) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (compareInfo != null) {
                                        "Comparing: ${compareInfo.flag} ${compareInfo.code} (%Δ)"
                                    } else {
                                        "Compare with another currency"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (compareInfo != null) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (compareInfo != null) {
                            IconButton(onClick = onClearComparison) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove comparison",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Chart Card
        item {
            val result = uiState.historicalResult
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Range Chips (24H, 7D, 30D, 6M, 1Y)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HistoryRange.entries.forEach { range ->
                            val selected = uiState.chartRange == range
                            Surface(
                                onClick = { onSelectRange(range) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("chart_range_${range.name}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = range.label,
                                        style = NumericStyles.badge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    when {
                        uiState.isLoadingHistory -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "Loading historical rates…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        result == null || result.points.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = market.warning,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = result?.message ?: "No historical data available.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        else -> {
                            val activeRate = scrubbedPoint?.rate ?: result.points.last().rate
                            val activeDate = scrubbedPoint?.isoDate ?: result.points.last().isoDate
                            val isPositive = result.changePercent >= 0.0
                            val chartColor = if (isPositive) market.gain else market.loss

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = "1 ${result.fromCode} = ${NumberFormatter.formatRate(activeRate)} ${result.toCode}",
                                        style = NumericStyles.rateLarge.copy(fontSize = 20.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (result.isFromCache) "$activeDate • Cached offline" else "$activeDate • Drag chart to inspect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (result.isFromCache) market.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isPositive) market.gainContainer else market.lossContainer,
                                ) {
                                    Text(
                                        text = NumberFormatter.formatPercentChange(result.changePercent),
                                        style = NumericStyles.badge,
                                        color = chartColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            InteractiveRateLineChart(
                                points = result.points,
                                comparisonPoints = result.comparisonPoints,
                                primaryColor = chartColor,
                                comparisonColor = MaterialTheme.colorScheme.secondary,
                                onPointSelected = { scrubbedPoint = it },
                            )

                            if (result.comparisonCode != null && result.comparisonPoints.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Text(
                                        text = "● ${result.toCode} (% change)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chartColor,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "┅ ${result.comparisonCode} (% change)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Period Stats Card (High / Low / Average)
        uiState.historicalResult?.takeIf { it.points.isNotEmpty() }?.let { result ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatTile(
                        label = "High",
                        value = NumberFormatter.formatRate(result.high),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Low",
                        value = NumberFormatter.formatRate(result.low),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Average",
                        value = NumberFormatter.formatRate(result.average),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            Text(
                text = "Historical data provided by European Central Bank via Frankfurter API (30+ major floating currencies).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = NumericStyles.rateBody,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConversionsListContent(
    conversionHistory: List<ConversionHistoryEntity>,
    settings: AppSettings,
    onLoadConversion: (ConversionHistoryEntity) -> Unit,
    onDeleteConversion: (Long) -> Unit,
) {
    val strings = LocalAppStrings.current
    val market = LocalMarketColors.current

    if (conversionHistory.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.noHistoryYet,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tap the bookmark icon on the converter card to save any calculation locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(conversionHistory, key = { it.id }) { item ->
                val fromInfo = CurrencyCatalog.get(item.fromCode)
                val toInfo = CurrencyCatalog.get(item.toCode)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLoadConversion(item) }
                        .testTag("history_item_${item.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(fromInfo.flag, fontSize = 18.sp)
                                Text(
                                    text = "${NumberFormatter.formatAmount(item.inputAmount, settings.numberFormat)} ${item.fromCode}",
                                    style = NumericStyles.rateBody,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(toInfo.flag, fontSize = 18.sp)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${toInfo.symbol}${NumberFormatter.formatAmount(item.convertedAmount, settings.numberFormat)} ${item.toCode}",
                                style = NumericStyles.rateLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${NumberFormatter.formatTimestamp(item.timestampMillis)} • 1 ${item.fromCode} = ${NumberFormatter.formatRate(item.rateUsed)} ${item.toCode} • ${if (item.isLiveRate) "Live" else "Cached"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isLiveRate) MaterialTheme.colorScheme.onSurfaceVariant else market.warning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteConversion(item.id) },
                            modifier = Modifier.testTag("delete_history_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete conversion",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
