package dev.mayurjain.pocketledger.core.domain.repository

import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setCurrency(currency: AppCurrency)
    suspend fun setTheme(theme: ThemePreference)
}
