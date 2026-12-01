package dev.mayurjain.pocketledger.feature.settings

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

fun NavGraphBuilder.settingsScreen(onShareCsv: (fileName: String, csv: String) -> Unit) {
    composable<SettingsRoute> { SettingsRoute(onShareCsv = onShareCsv) }
}
