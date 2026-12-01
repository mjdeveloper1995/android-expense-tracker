package dev.mayurjain.pocketledger.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.mayurjain.pocketledger.R
import dev.mayurjain.pocketledger.feature.budgets.BudgetsRoute
import dev.mayurjain.pocketledger.feature.budgets.budgetsScreen
import dev.mayurjain.pocketledger.feature.dashboard.DashboardRoute
import dev.mayurjain.pocketledger.feature.dashboard.dashboardScreen
import dev.mayurjain.pocketledger.feature.settings.SettingsRoute
import dev.mayurjain.pocketledger.feature.settings.settingsScreen
import dev.mayurjain.pocketledger.feature.transactions.TransactionsRoute
import dev.mayurjain.pocketledger.feature.transactions.entryEditorScreen
import dev.mayurjain.pocketledger.feature.transactions.navigateToEntryEditor
import dev.mayurjain.pocketledger.feature.transactions.transactionsScreen
import kotlin.reflect.KClass

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    HOME(DashboardRoute, DashboardRoute::class, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    TRANSACTIONS(
        TransactionsRoute,
        TransactionsRoute::class,
        R.string.nav_transactions,
        Icons.AutoMirrored.Rounded.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong,
    ),
    BUDGETS(BudgetsRoute, BudgetsRoute::class, R.string.nav_budgets, Icons.Rounded.Savings, Icons.Outlined.Savings),
    SETTINGS(SettingsRoute, SettingsRoute::class, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun PocketLedgerApp(
    onShareCsv: (fileName: String, csv: String) -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val current = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }

    AppShell(
        current = current,
        showBottomBar = current != null,
        onSelect = { navController.navigateToTopLevel(it) },
    ) {
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
        ) {
            dashboardScreen(
                onAddEntry = { navController.navigateToEntryEditor() },
                onOpenEntry = { navController.navigateToEntryEditor(it) },
                onSeeAll = { navController.navigateToTopLevel(TopLevelDestination.TRANSACTIONS) },
            )
            transactionsScreen(
                onAddEntry = { navController.navigateToEntryEditor() },
                onOpenEntry = { navController.navigateToEntryEditor(it) },
            )
            budgetsScreen()
            settingsScreen(onShareCsv = onShareCsv)
            entryEditorScreen(onClose = { navController.popBackStack() })
        }
    }
}

/** Bottom navigation around the current screen. Stateless, so screenshot tests can render it. */
@Composable
fun AppShell(
    current: TopLevelDestination?,
    showBottomBar: Boolean,
    onSelect: (TopLevelDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .then(if (showBottomBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) { content() }
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                TopLevelDestination.entries.forEach { item ->
                    val selected = item == current
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelect(item) },
                        icon = { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        }
    }
}

private fun NavDestination?.isOn(top: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(top.routeClass) } == true

private fun NavHostController.navigateToTopLevel(top: TopLevelDestination) {
    navigate(top.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
