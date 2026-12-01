package dev.mayurjain.pocketledger.feature.dashboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

fun NavGraphBuilder.dashboardScreen(
    onAddEntry: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onSeeAll: () -> Unit,
) {
    composable<DashboardRoute> {
        DashboardRoute(onAddEntry = onAddEntry, onOpenEntry = onOpenEntry, onSeeAll = onSeeAll)
    }
}
