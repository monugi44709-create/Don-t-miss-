package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ThemeMode
import com.example.domain.LocalAppStrings
import com.example.domain.stringsFor
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RatesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GlobalCurrencyTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.CurrencyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as CurrencyApplication
        val factory = CurrencyViewModel.Factory(
            repository = app.repository,
            settingsPreferences = app.settingsPreferences,
        )

        setContent {
            val viewModel: CurrencyViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val favorites by viewModel.favorites.collectAsStateWithLifecycle()
            val history by viewModel.conversionHistory.collectAsStateWithLifecycle()

            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val strings = remember(settings.language) { stringsFor(settings.language) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.statusToast) {
                uiState.statusToast?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }
            }

            // Return to Home tab when pressing back on secondary tabs
            BackHandler(enabled = uiState.selectedTab != AppTab.HOME) {
                viewModel.selectTab(AppTab.HOME)
            }

            CompositionLocalProvider(LocalAppStrings provides strings) {
                GlobalCurrencyTheme(darkTheme = useDarkTheme) {
                    GlobalCurrencyShell(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                        snackbarHostState = snackbarHostState,
                    ) { contentModifier ->
                        Crossfade(
                            targetState = uiState.selectedTab,
                            label = "main_tab_crossfade",
                            modifier = contentModifier,
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    settings = settings,
                                    favorites = favorites,
                                    onAmountChange = viewModel::updateAmountInput,
                                    onQuickAmount = viewModel::applyQuickAmount,
                                    onApplyCalculatorValue = viewModel::setAmountFromCalculator,
                                    onSelectFrom = viewModel::selectFromCurrency,
                                    onSelectTo = viewModel::selectToCurrency,
                                    onSwap = viewModel::swapCurrencies,
                                    onRefresh = { viewModel.refreshConverterRates(force = true) },
                                    onToggleFavorite = viewModel::toggleFavoritePair,
                                    onRemoveFavorite = viewModel::removeFavorite,
                                    onSaveConversion = viewModel::saveCurrentConversion,
                                    onApplyPair = { from, to -> viewModel.applyPair(from, to) },
                                    onOpenChartForCurrent = {
                                        viewModel.setChartPair(uiState.fromCode, uiState.toCode)
                                        viewModel.selectTab(AppTab.HISTORY)
                                    },
                                )
                                AppTab.RATES -> RatesScreen(
                                    uiState = uiState,
                                    favorites = favorites,
                                    onBaseCurrencySelected = viewModel::setRatesBaseCurrency,
                                    onSearchChange = viewModel::updateRatesSearch,
                                    onRefresh = { viewModel.refreshRatesTab(force = true) },
                                    onToggleFavorite = viewModel::toggleFavoritePair,
                                    onConvertPair = { from, to ->
                                        viewModel.applyPair(from, to, navigateToHome = true)
                                    },
                                )
                                AppTab.HISTORY -> HistoryScreen(
                                    uiState = uiState,
                                    settings = settings,
                                    conversionHistory = history,
                                    onSelectRange = viewModel::setChartRange,
                                    onSelectChartPair = viewModel::setChartPair,
                                    onSwapChartPair = viewModel::swapChartCurrencies,
                                    onSelectComparison = viewModel::setChartComparisonCurrency,
                                    onRefreshChart = viewModel::loadHistoricalChart,
                                    onLoadConversion = viewModel::loadConversionFromHistory,
                                    onDeleteConversion = viewModel::deleteHistoryItem,
                                    onClearHistory = viewModel::clearConversionHistory,
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    availableCurrencies = uiState.availableCurrencies,
                                    onThemeChange = viewModel::setThemeMode,
                                    onDefaultFromChange = viewModel::setDefaultFromCurrency,
                                    onDefaultToChange = viewModel::setDefaultToCurrency,
                                    onNumberFormatChange = viewModel::setNumberFormat,
                                    onRefreshIntervalChange = viewModel::setRefreshInterval,
                                    onLanguageChange = viewModel::setLanguage,
                                    onClearCache = viewModel::clearRateCache,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalCurrencyShell(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (Modifier) -> Unit,
) {
    val strings = LocalAppStrings.current
    val navItems = remember(strings) {
        listOf(
            NavItem(AppTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            NavItem(AppTab.RATES, strings.navRates, Icons.Rounded.CurrencyExchange, Icons.Outlined.CurrencyExchange),
            NavItem(AppTab.HISTORY, strings.navHistory, Icons.Rounded.History, Icons.Outlined.History),
            NavItem(AppTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        if (useRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        navItems.forEach { item ->
                            val active = item.tab == selectedTab
                            NavigationRailItem(
                                selected = active,
                                onClick = { onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (active) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.tab.name}"),
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        content(Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navItems.forEach { item ->
                            val active = item.tab == selectedTab
                            NavigationBarItem(
                                selected = active,
                                onClick = { onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (active) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.tab.name}"),
                            )
                        }
                    }
                },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                content(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
)
