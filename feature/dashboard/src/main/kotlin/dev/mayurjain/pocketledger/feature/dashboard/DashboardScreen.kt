package dev.mayurjain.pocketledger.feature.dashboard

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.pocketledger.core.designsystem.chart.DonutChart
import dev.mayurjain.pocketledger.core.designsystem.chart.DonutSlice
import dev.mayurjain.pocketledger.core.designsystem.chart.TrendBarChart
import dev.mayurjain.pocketledger.core.designsystem.component.EmptyState
import dev.mayurjain.pocketledger.core.designsystem.component.EntryRow
import dev.mayurjain.pocketledger.core.designsystem.component.GradientSurface
import dev.mayurjain.pocketledger.core.designsystem.component.SectionCard
import dev.mayurjain.pocketledger.core.designsystem.component.color
import dev.mayurjain.pocketledger.core.designsystem.theme.LedgerTheme
import dev.mayurjain.pocketledger.core.designsystem.theme.tabular
import dev.mayurjain.pocketledger.core.domain.money.MoneyFormatter
import dev.mayurjain.pocketledger.core.domain.summary.CategoryShare
import dev.mayurjain.pocketledger.core.domain.summary.MonthSummary
import dev.mayurjain.pocketledger.core.model.AppCurrency
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun DashboardRoute(
    onAddEntry: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onSeeAll: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onAddEntry = onAddEntry,
        onOpenEntry = onOpenEntry,
        onSeeAll = onSeeAll,
        onLoadDemo = viewModel::loadDemoData,
    )
}

private val MonthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddEntry: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onLoadDemo: () -> Unit,
    animate: Boolean = true,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    if (state is DashboardUiState.Ready) {
                        MonthSwitcher(state.month, state.canGoForward, onPreviousMonth, onNextMonth)
                    } else {
                        Text(stringResource(R.string.dashboard_title))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (state !is DashboardUiState.Loading) {
                ExtendedFloatingActionButton(
                    onClick = onAddEntry,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.dashboard_add)) },
                )
            }
        },
    ) { padding ->
        when (state) {
            DashboardUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            DashboardUiState.Empty -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = stringResource(R.string.dashboard_empty_title),
                    message = stringResource(R.string.dashboard_empty_message),
                    actionLabel = stringResource(R.string.dashboard_load_demo),
                    onAction = onLoadDemo,
                )
            }
            is DashboardUiState.Ready -> ReadyContent(state, padding, onOpenEntry, onSeeAll, animate)
        }
    }
}

@Composable
private fun MonthSwitcher(month: YearMonth, canGoForward: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.dashboard_previous_month))
        }
        Text(month.format(MonthFormat), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(Icons.Rounded.ChevronRight, stringResource(R.string.dashboard_next_month))
        }
    }
}

@Composable
private fun ReadyContent(
    state: DashboardUiState.Ready,
    padding: PaddingValues,
    onOpenEntry: (Long) -> Unit,
    onSeeAll: () -> Unit,
    animate: Boolean,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "hero") { BalanceHero(state.summary, state.currency) }
        item(key = "breakdown") {
            SectionCard(stringResource(R.string.dashboard_where_it_went)) {
                SpendingBreakdown(state.summary, state.currency, animate)
            }
        }
        item(key = "trend") {
            SectionCard(
                title = stringResource(R.string.dashboard_trend),
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LegendDot(LedgerTheme.colors.income, stringResource(R.string.dashboard_income))
                        LegendDot(MaterialTheme.colorScheme.secondary, stringResource(R.string.dashboard_spent))
                    }
                },
            ) {
                TrendBarChart(
                    months = state.trend,
                    currency = state.currency,
                    incomeColor = LedgerTheme.colors.income,
                    expenseColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    animate = animate,
                )
            }
        }
        item(key = "recent") {
            SectionCard(
                title = stringResource(R.string.dashboard_recent),
                trailing = {
                    TextButton(onClick = onSeeAll) {
                        Text(stringResource(R.string.dashboard_see_all))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(16.dp))
                    }
                },
            ) {
                if (state.recent.isEmpty()) {
                    Text(
                        stringResource(R.string.dashboard_month_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column {
                        state.recent.forEach { item ->
                            EntryRow(
                                item = item,
                                currency = state.currency,
                                supporting = item.category.name + " · " + item.entry.date.format(DateTimeFormatter.ofPattern("d MMM")),
                                onClick = { onOpenEntry(item.entry.id) },
                                horizontalPadding = 0.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceHero(summary: MonthSummary, currency: AppCurrency) {
    GradientSurface(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.dashboard_balance),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            MoneyFormatter.format(summary.balanceMinor, currency),
            style = MaterialTheme.typography.displaySmall.tabular,
            color = Color.White,
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroStat(Icons.Rounded.ArrowDownward, stringResource(R.string.dashboard_income), MoneyFormatter.formatWhole(summary.incomeMinor, currency), Modifier.weight(1f))
            HeroStat(Icons.Rounded.ArrowUpward, stringResource(R.string.dashboard_spent), MoneyFormatter.formatWhole(summary.expenseMinor, currency), Modifier.weight(1f))
        }
        summary.savingsRate?.let { rate ->
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (rate >= 0f) {
                    stringResource(R.string.dashboard_saved_rate, (rate * 100).roundToInt())
                } else {
                    stringResource(R.string.dashboard_overspent)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun HeroStat(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
            Text(value, style = MaterialTheme.typography.titleMedium.tabular, color = Color.White)
        }
    }
}

@Composable
private fun SpendingBreakdown(summary: MonthSummary, currency: AppCurrency, animate: Boolean) {
    if (summary.spendingByCategory.isEmpty()) {
        Text(
            stringResource(R.string.dashboard_no_spending),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val top = summary.spendingByCategory.take(5)
    val rest = summary.spendingByCategory.drop(5)
    Row(verticalAlignment = Alignment.CenterVertically) {
        DonutChart(
            slices = summary.spendingByCategory.map { DonutSlice(it.totalMinor.toFloat(), it.category.color()) },
            modifier = Modifier.size(136.dp),
            thickness = 18.dp,
            animate = animate,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    MoneyFormatter.formatCompact(summary.expenseMinor, currency),
                    style = MaterialTheme.typography.titleMedium.tabular,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.dashboard_total_spent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            top.forEach { LegendRow(it, currency) }
            if (rest.isNotEmpty()) {
                Text(
                    stringResource(R.string.dashboard_more_categories, rest.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LegendRow(share: CategoryShare, currency: AppCurrency) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(share.category.color()))
        Spacer(Modifier.width(8.dp))
        Text(
            share.category.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            "${(share.share * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium.tabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
