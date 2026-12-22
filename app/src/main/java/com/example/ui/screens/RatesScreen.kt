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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FavoritePairEntity
import com.example.data.model.CurrencyCatalog
import com.example.domain.LocalAppStrings
import com.example.domain.NumberFormatter
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.RateStatusBanner
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.NumericStyles
import com.example.ui.viewmodel.ConverterUiState

@Composable
fun RatesScreen(
    uiState: ConverterUiState,
    favorites: List<FavoritePairEntity>,
    onBaseCurrencySelected: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleFavorite: (String, String) -> Unit,
    onConvertPair: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val market = LocalMarketColors.current
    var showBasePicker by remember { mutableStateOf(false) }

    val baseInfo = remember(uiState.ratesBaseCode) { CurrencyCatalog.get(uiState.ratesBaseCode) }
    val favKeys = remember(favorites) { favorites.map { it.pairKey }.toSet() }

    val filteredCurrencies by remember(uiState.ratesSearchQuery, uiState.availableCurrencies, uiState.ratesBaseCode) {
        derivedStateOf {
            val q = uiState.ratesSearchQuery.trim().lowercase()
            uiState.availableCurrencies.filter { info ->
                info.code != uiState.ratesBaseCode && (
                    q.isEmpty() ||
                        info.code.lowercase().contains(q) ||
                        info.name.lowercase().contains(q) ||
                        info.countryName.lowercase().contains(q)
                    )
            }
        }
    }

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
                    .padding(top = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Exchange Rates",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiveBadgePill(
                            source = uiState.ratesTabState.source,
                            isRefreshing = uiState.ratesTabState.isRefreshing,
                        )
                        if (uiState.ratesTabState.lastUpdatedMillis > 0L) {
                            Text(
                                text = NumberFormatter.formatShortDateTime(uiState.ratesTabState.lastUpdatedMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("rates_refresh_button"),
                ) {
                    if (uiState.ratesTabState.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refresh,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Base Currency Selector Bar
            Surface(
                onClick = { showBasePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("rates_base_selector"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = baseInfo.flag, fontSize = 26.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.baseCurrency,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "1 ${baseInfo.code} — ${baseInfo.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Change base currency",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Search Field
            OutlinedTextField(
                value = uiState.ratesSearchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("rates_search_input"),
                placeholder = {
                    Text(
                        strings.searchCurrencies,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (uiState.ratesSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )

            Spacer(Modifier.height(10.dp))

            RateStatusBanner(
                source = uiState.ratesTabState.source,
                lastUpdatedMillis = uiState.ratesTabState.lastUpdatedMillis,
                errorMessage = uiState.ratesTabState.errorMessage,
                onRetry = onRefresh,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredCurrencies, key = { "rate_${it.code}" }) { currency ->
                    val rate = uiState.ratesTabState.rates[currency.code]
                    val change = uiState.ratesTabState.dailyChangePercent[currency.code]
                    val pairKey = "${uiState.ratesBaseCode}_${currency.code}"
                    val isFav = favKeys.contains(pairKey)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConvertPair(uiState.ratesBaseCode, currency.code) }
                            .testTag("rate_row_${currency.code}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = currency.flag, fontSize = 26.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currency.code,
                                    style = NumericStyles.rateLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = currency.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (rate != null) NumberFormatter.formatRate(rate) else "—",
                                    style = NumericStyles.rateLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (change != null) {
                                    val isUp = change >= 0.0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                            contentDescription = null,
                                            tint = if (isUp) market.gain else market.loss,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = NumberFormatter.formatPercentChange(change),
                                            style = NumericStyles.badge,
                                            color = if (isUp) market.gain else market.loss,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = currency.symbol,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onToggleFavorite(uiState.ratesBaseCode, currency.code) },
                                modifier = Modifier.testTag("rate_star_${currency.code}"),
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (isFav) "Remove favorite" else "Add favorite",
                                    tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showBasePicker) {
        CurrencyPickerSheet(
            title = strings.baseCurrency,
            selectedCode = uiState.ratesBaseCode,
            currencies = uiState.availableCurrencies,
            onSelect = { info ->
                onBaseCurrencySelected(info.code)
                showBasePicker = false
            },
            onDismiss = { showBasePicker = false },
        )
    }
}
