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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyCatalog
import com.example.data.model.CurrencyInfo
import com.example.data.model.NumberFormatStyle
import com.example.data.model.RefreshInterval
import com.example.data.model.ThemeMode
import com.example.domain.LocalAppStrings
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.theme.NumericStyles

private enum class DefaultPickerTarget { FROM, TO }

@Composable
fun SettingsScreen(
    settings: AppSettings,
    availableCurrencies: List<CurrencyInfo>,
    onThemeChange: (ThemeMode) -> Unit,
    onDefaultFromChange: (String) -> Unit,
    onDefaultToChange: (String) -> Unit,
    onNumberFormatChange: (NumberFormatStyle) -> Unit,
    onRefreshIntervalChange: (RefreshInterval) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var defaultPickerTarget by remember { mutableStateOf<DefaultPickerTarget?>(null) }
    var showFormatDialog by remember { mutableStateOf(false) }
    var showRefreshDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val fromInfo = remember(settings.defaultFromCurrency) { CurrencyCatalog.get(settings.defaultFromCurrency) }
    val toInfo = remember(settings.defaultToCurrency) { CurrencyCatalog.get(settings.defaultToCurrency) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = strings.navSettings,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Appearance (Light / Dark / System)
            item {
                SectionLabel(strings.appearance)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.SettingsBrightness),
                            Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                            Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                        ).forEach { (mode, label, icon) ->
                            val selected = settings.themeMode == mode
                            Surface(
                                onClick = { onThemeChange(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_option_${mode.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Currency Pair
            item {
                SectionLabel(strings.defaultPair)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            title = "Default Source Currency",
                            subtitle = "${fromInfo.flag} ${fromInfo.code} — ${fromInfo.name}",
                            onClick = { defaultPickerTarget = DefaultPickerTarget.FROM },
                            testTag = "settings_default_from",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                            title = "Default Target Currency",
                            subtitle = "${toInfo.flag} ${toInfo.code} — ${toInfo.name}",
                            onClick = { defaultPickerTarget = DefaultPickerTarget.TO },
                            testTag = "settings_default_to",
                        )
                    }
                }
            }

            // Preferences (Number format, Refresh, Language)
            item {
                SectionLabel("Preferences")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.Numbers, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            title = strings.numberFormat,
                            subtitle = "${settings.numberFormat.label} (${settings.numberFormat.example})",
                            onClick = { showFormatDialog = true },
                            testTag = "settings_number_format",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            title = strings.autoRefresh,
                            subtitle = settings.refreshInterval.label,
                            onClick = { showRefreshDialog = true },
                            testTag = "settings_refresh_interval",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            title = strings.language,
                            subtitle = settings.language.displayName,
                            onClick = { showLanguageDialog = true },
                            testTag = "settings_language",
                        )
                    }
                }
            }

            // Data & Attribution
            item {
                SectionLabel(strings.dataAndAbout)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        SettingsRowItem(
                            icon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                            title = "Clear Offline Rate Cache",
                            subtitle = "Forces fresh exchange-rate downloads on next load",
                            onClick = onClearCache,
                            testTag = "settings_clear_cache",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Global Currency Converter v1.0",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Live 150+ currency rates by ExchangeRate-API (open.er-api.com). Historical exchange-rate charts & daily percentage changes powered by Frankfurter API (European Central Bank data).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Rates are informational mid-market values. Cached offline rates are always clearly labeled.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    defaultPickerTarget?.let { target ->
        CurrencyPickerSheet(
            title = if (target == DefaultPickerTarget.FROM) "Default Source Currency" else "Default Target Currency",
            selectedCode = if (target == DefaultPickerTarget.FROM) settings.defaultFromCurrency else settings.defaultToCurrency,
            currencies = availableCurrencies,
            onSelect = { info ->
                if (target == DefaultPickerTarget.FROM) onDefaultFromChange(info.code) else onDefaultToChange(info.code)
                defaultPickerTarget = null
            },
            onDismiss = { defaultPickerTarget = null },
        )
    }

    if (showFormatDialog) {
        OptionSelectorDialog(
            title = strings.numberFormat,
            options = NumberFormatStyle.entries.map { it to "${it.label}  •  ${it.example}" },
            selected = settings.numberFormat,
            onSelect = {
                onNumberFormatChange(it)
                showFormatDialog = false
            },
            onDismiss = { showFormatDialog = false },
        )
    }

    if (showRefreshDialog) {
        OptionSelectorDialog(
            title = strings.autoRefresh,
            options = RefreshInterval.entries.map { it to it.label },
            selected = settings.refreshInterval,
            onSelect = {
                onRefreshIntervalChange(it)
                showRefreshDialog = false
            },
            onDismiss = { showRefreshDialog = false },
        )
    }

    if (showLanguageDialog) {
        OptionSelectorDialog(
            title = strings.language,
            options = AppLanguage.entries.map { it to it.displayName },
            selected = settings.language,
            onSelect = {
                onLanguageChange(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsRowItem(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = NumericStyles.rateBody.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun <T> OptionSelectorDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
