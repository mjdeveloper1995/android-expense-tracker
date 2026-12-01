package dev.mayurjain.pocketledger.core.model

enum class AppCurrency(val code: String, val symbol: String, val displayName: String) {
    INR("INR", "₹", "Indian rupee"),
    USD("USD", "$", "US dollar"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British pound"),
}

enum class ThemePreference { SYSTEM, LIGHT, DARK }

data class UserPreferences(
    val currency: AppCurrency = AppCurrency.INR,
    val theme: ThemePreference = ThemePreference.SYSTEM,
)
