package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.FavoritePairEntity
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyCatalog
import com.example.data.model.RateSource
import com.example.domain.LocalAppStrings
import com.example.domain.NumberFormatter
import com.example.ui.components.CalculatorSheet
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.RateStatusBanner
import com.example.ui.theme.HeroAccentMint
import com.example.ui.theme.HeroDarkOverlay
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.NumericStyles
import com.example.ui.viewmodel.ConverterUiState

private enum class PickerTarget { FROM, TO }

@Composable
fun HomeScreen(
    uiState: ConverterUiState,
    settings: AppSettings,
    favorites: List<FavoritePairEntity>,
    onAmountChange: (String) -> Unit,
    onQuickAmount: (String) -> Unit,
    onApplyCalculatorValue: (Double) -> Unit,
    onSelectFrom: (String) -> Unit,
    onSelectTo: (String) -> Unit,
    onSwap: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFavorite: (String, String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onSaveConversion: () -> Unit,
    onApplyPair: (String, String) -> Unit,
    onOpenChartForCurrent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val market = LocalMarketColors.current
    var pickerTarget by remember { mutableStateOf<PickerTarget?>(null) }
    var showCalculator by remember { mutableStateOf(false) }
    var swapRotationTarget by remember { mutableFloatStateOf(0f) }
    val swapRotation by animateFloatAsState(
        targetValue = swapRotationTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "swap_rotation",
    )

    val fromInfo = remember(uiState.fromCode) { CurrencyCatalog.get(uiState.fromCode) }
    val toInfo = remember(uiState.toCode) { CurrencyCatalog.get(uiState.toCode) }
    val isCurrentFavorite = remember(favorites, uiState.fromCode, uiState.toCode) {
        val key = "${uiState.fromCode}_${uiState.toCode}"
        favorites.any { it.pairKey == key }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // Atmospheric Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_backdrop),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        HeroDarkOverlay.copy(alpha = 0.58f),
                                        HeroDarkOverlay.copy(alpha = 0.78f),
                                        MaterialTheme.colorScheme.background,
                                    ),
                                    startY = 0f,
                                    endY = Float.POSITIVE_INFINITY,
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_currency_logo_mark),
                            contentDescription = strings.appTitle,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${uiState.availableCurrencies.size}+ global currencies",
                                style = MaterialTheme.typography.labelSmall,
                                color = HeroAccentMint.copy(alpha = 0.9f),
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("home_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refresh,
                                tint = Color.White,
                            )
                        }
                    }

                    // Live badge & quick pair summary resting nicely above card
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 26.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiveBadgePill(
                            source = uiState.ratesState.source,
                            isRefreshing = uiState.ratesState.isRefreshing,
                            onDarkSurface = true,
                        )
                        Text(
                            text = if (uiState.ratesState.lastUpdatedMillis > 0L) {
                                "Updated ${NumberFormatter.formatRelativeTime(uiState.ratesState.lastUpdatedMillis)}"
                            } else {
                                "Connecting…"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            // Status Banner (shown when cached offline or error)
            item {
                RateStatusBanner(
                    source = uiState.ratesState.source,
                    lastUpdatedMillis = uiState.ratesState.lastUpdatedMillis,
                    errorMessage = uiState.ratesState.errorMessage,
                    onRetry = onRefresh,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                )
            }

            // Main Currency Converter Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                    ) {
                        // FROM Currency Panel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.fromLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = fromInfo.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Currency selector pill
                                    Surface(
                                        onClick = { pickerTarget = PickerTarget.FROM },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("from_currency_selector"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(text = fromInfo.flag, fontSize = 22.sp)
                                            Text(
                                                text = fromInfo.code,
                                                style = NumericStyles.rateLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Select source currency",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    // Amount Input
                                    BasicTextField(
                                        value = uiState.amountInput,
                                        onValueChange = onAmountChange,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("amount_input_field"),
                                        textStyle = NumericStyles.inputAmount.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                        ),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        decorationBox = { innerTextField ->
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                if (uiState.amountInput.isEmpty()) {
                                                    Text(
                                                        text = "0",
                                                        style = NumericStyles.inputAmount,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        // Swap divider + centered spring-animated button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Quick calculator pill
                                Surface(
                                    onClick = { showCalculator = true },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("open_calculator_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Calculate,
                                            contentDescription = strings.calculator,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = strings.calculator,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                // Swap button
                                Surface(
                                    onClick = {
                                        swapRotationTarget += 180f
                                        onSwap()
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("swap_currency_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapVert,
                                            contentDescription = "Swap currencies",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .rotate(swapRotation),
                                        )
                                    }
                                }

                                // Favorite toggle pill
                                Surface(
                                    onClick = { onToggleFavorite(uiState.fromCode, uiState.toCode) },
                                    shape = RoundedCornerShape(50),
                                    color = if (isCurrentFavorite) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrentFavorite) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("favorite_pair_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                            contentDescription = if (isCurrentFavorite) "Remove favorite" else "Add favorite",
                                            tint = if (isCurrentFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isCurrentFavorite) "Saved" else "Star",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrentFavorite) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        // TO Currency Panel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.toLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = toInfo.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        onClick = { pickerTarget = PickerTarget.TO },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("to_currency_selector"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(text = toInfo.flag, fontSize = 22.sp)
                                            Text(
                                                text = toInfo.code,
                                                style = NumericStyles.rateLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Select target currency",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    Text(
                                        text = if (uiState.currentRate > 0.0) {
                                            "${toInfo.symbol}${NumberFormatter.formatAmount(uiState.convertedAmount, settings.numberFormat)}"
                                        } else {
                                            "—"
                                        },
                                        style = NumericStyles.heroAmount,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("converted_amount_text"),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Quick Amount Preset Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("100" to "100", "500" to "500", "1000" to "1K", "5000" to "5K", "10000" to "10K").forEach { (valStr, label) ->
                                val active = uiState.amountInput == valStr
                                Surface(
                                    onClick = { onQuickAmount(valStr) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_amount_$valStr"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = NumericStyles.badge,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Spacer(Modifier.height(12.dp))

                        // Rate breakdown & actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.currentRate > 0.0) {
                                        "1 ${uiState.fromCode} = ${NumberFormatter.formatRate(uiState.currentRate)} ${uiState.toCode}"
                                    } else {
                                        "Exchange rate unavailable"
                                    },
                                    style = NumericStyles.rateBody,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (uiState.inverseRate > 0.0) {
                                    Text(
                                        text = "1 ${uiState.toCode} = ${NumberFormatter.formatRate(uiState.inverseRate)} ${uiState.fromCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (uiState.ratesState.lastUpdatedMillis > 0L) {
                                    val tag = if (uiState.ratesState.source == RateSource.CACHED) "Cached" else "Live"
                                    Text(
                                        text = "$tag • ${NumberFormatter.formatTimestamp(uiState.ratesState.lastUpdatedMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.ratesState.source == RateSource.CACHED) market.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = onOpenChartForCurrent,
                                    modifier = Modifier.testTag("home_open_chart_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShowChart,
                                        contentDescription = "View historical chart",
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                IconButton(
                                    onClick = onSaveConversion,
                                    modifier = Modifier.testTag("home_save_conversion_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = strings.saveConversion,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Favorite Pairs Section
            item {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.favorites,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${favorites.size} saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (favorites.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Tap Star on any currency pair to pin it here for instant one-tap access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(favorites, key = { it.pairKey }) { fav ->
                            val fInfo = CurrencyCatalog.get(fav.fromCode)
                            val tInfo = CurrencyCatalog.get(fav.toCode)
                            Surface(
                                onClick = { onApplyPair(fav.fromCode, fav.toCode) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("fav_pair_${fav.pairKey}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(text = "${fInfo.flag}${tInfo.flag}", fontSize = 18.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${fav.fromCode} → ${fav.toCode}",
                                            style = NumericStyles.rateBody,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (fav.fromCode == uiState.fromCode) {
                                            val r = uiState.ratesState.rates[fav.toCode]
                                            if (r != null) {
                                                Text(
                                                    text = NumberFormatter.formatRate(r),
                                                    style = NumericStyles.badge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveFavorite(fav.pairKey) },
                                        modifier = Modifier.testTag("remove_fav_${fav.pairKey}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${fav.fromCode}/${fav.toCode}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Popular Currencies Section (INR, USD, EUR, GBP, AED, JPY, CAD, AUD, SAR, CNY)
            item {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.popularCurrencies,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onRefresh) {
                        Text("Base: ${uiState.fromCode}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            items(CurrencyCatalog.popularCurrencies, key = { "popular_${it.code}" }) { currency ->
                val rate = if (currency.code == uiState.fromCode) 1.0 else uiState.ratesState.rates[currency.code]
                val change = uiState.ratesState.dailyChangePercent[currency.code]
                val converted = if (rate != null) uiState.parsedAmount * rate else null
                val isSelectedTo = currency.code == uiState.toCode

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { onSelectTo(currency.code) }
                        .testTag("popular_currency_${currency.code}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelectedTo) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelectedTo) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = currency.flag, fontSize = 26.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = currency.code,
                                    style = NumericStyles.rateLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (change != null && currency.code != uiState.fromCode) {
                                    val isUp = change >= 0.0
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isUp) market.gainContainer else market.lossContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                                contentDescription = null,
                                                tint = if (isUp) market.gain else market.loss,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = NumberFormatter.formatPercentChange(change),
                                                style = NumericStyles.badge,
                                                color = if (isUp) market.gain else market.loss,
                                            )
                                        }
                                    }
                                }
                            }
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
                                text = if (converted != null) {
                                    "${currency.symbol}${NumberFormatter.formatAmount(converted, settings.numberFormat)}"
                                } else "—",
                                style = NumericStyles.rateLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (rate != null) "1 ${uiState.fromCode} = ${NumberFormatter.formatRate(rate)}" else "Loading…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    pickerTarget?.let { target ->
        CurrencyPickerSheet(
            title = if (target == PickerTarget.FROM) "Select Source Currency" else "Select Target Currency",
            selectedCode = if (target == PickerTarget.FROM) uiState.fromCode else uiState.toCode,
            currencies = uiState.availableCurrencies,
            onSelect = { info ->
                if (target == PickerTarget.FROM) onSelectFrom(info.code) else onSelectTo(info.code)
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null },
        )
    }

    if (showCalculator) {
        CalculatorSheet(
            initialAmount = uiState.amountInput,
            fromCode = uiState.fromCode,
            toCode = uiState.toCode,
            exchangeRate = uiState.currentRate,
            numberFormat = settings.numberFormat,
            onApplyValue = onApplyCalculatorValue,
            onDismiss = { showCalculator = false },
        )
    }
}
