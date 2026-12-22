package com.example.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class NumberFormatStyle(val label: String, val example: String) {
    INTERNATIONAL("International", "1,234,567.89"),
    INDIAN("Indian", "12,34,567.89"),
    EUROPEAN("European", "1.234.567,89"),
}

enum class RefreshInterval(val label: String, val minutes: Int) {
    MANUAL("Manual only", 0),
    FIFTEEN_MIN("Every 15 min", 15),
    HOURLY("Every hour", 60),
    SIX_HOURS("Every 6 hours", 360),
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Hindi)"),
    SPANISH("es", "Español"),
    ARABIC("ar", "العربية"),
    FRENCH("fr", "Français"),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultFromCurrency: String = "INR",
    val defaultToCurrency: String = "USD",
    val numberFormat: NumberFormatStyle = NumberFormatStyle.INTERNATIONAL,
    val refreshInterval: RefreshInterval = RefreshInterval.FIFTEEN_MIN,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val autoSaveConversions: Boolean = true,
)
