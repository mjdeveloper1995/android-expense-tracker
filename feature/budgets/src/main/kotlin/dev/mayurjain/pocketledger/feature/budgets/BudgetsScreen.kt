package dev.mayurjain.pocketledger.feature.budgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.pocketledger.core.designsystem.component.CategoryAvatar
import dev.mayurjain.pocketledger.core.designsystem.component.EmptyState
import dev.mayurjain.pocketledger.core.designsystem.component.GradientSurface
import dev.mayurjain.pocketledger.core.designsystem.component.LedgerProgressBar
import dev.mayurjain.pocketledger.core.designsystem.theme.LedgerTheme
import dev.mayurjain.pocketledger.core.designsystem.theme.tabular
import dev.mayurjain.pocketledger.core.domain.money.AmountParser
import dev.mayurjain.pocketledger.core.domain.money.MoneyFormatter
import dev.mayurjain.pocketledger.core.domain.summary.BudgetHealth
import dev.mayurjain.pocketledger.core.domain.summary.BudgetStatus
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.Category
import java.time.format.DateTimeFormatter

@Composable
fun BudgetsRoute(viewModel: BudgetsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BudgetsScreen(state, onSaveBudget = viewModel::setBudget, onRemoveBudget = viewModel::removeBudget)
}

/** What the bottom sheet is editing. */
private data class Editing(val category: Category, val currentLimitMinor: Long?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    state: BudgetsUiState,
    onSaveBudget: (categoryId: Long, amount: String) -> Boolean,
    onRemoveBudget: (categoryId: Long) -> Unit,
    animate: Boolean = true,
) {
    var editing by remember { mutableStateOf<Editing?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.budgets_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        when (state) {
            BudgetsUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            is BudgetsUiState.Ready -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.overview.statuses.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = Icons.Rounded.Savings,
                            title = stringResource(R.string.budgets_empty_title),
                            message = stringResource(R.string.budgets_empty_message),
                        )
                    }
                } else {
                    item(key = "summary") { SummaryCard(state) }
                    items(state.overview.statuses, key = { it.category.id }) { status ->
                        BudgetCard(
                            status = status,
                            currency = state.currency,
                            animate = animate,
                            onClick = { editing = Editing(status.category, status.limitMinor) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (state.overview.unbudgeted.isNotEmpty()) {
                    item(key = "unbudgeted-title") {
                        Text(
                            stringResource(R.string.budgets_unbudgeted),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                        )
                    }
                    items(state.overview.unbudgeted, key = { "u${it.id}" }) { category ->
                        UnbudgetedRow(category, onSet = { editing = Editing(category, null) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }

    editing?.let { target ->
        BudgetSheet(
            target = target,
            currency = (state as? BudgetsUiState.Ready)?.currency ?: AppCurrency.INR,
            onDismiss = { editing = null },
            onSave = { amount -> onSaveBudget(target.category.id, amount).also { if (it) editing = null } },
            onRemove = {
                onRemoveBudget(target.category.id)
                editing = null
            },
        )
    }
}

@Composable
private fun SummaryCard(state: BudgetsUiState.Ready) {
    val overview = state.overview
    val month = overview.month.format(DateTimeFormatter.ofPattern("MMMM"))
    GradientSurface(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.budgets_month_spent, month),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.8f),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                MoneyFormatter.formatWhole(overview.totalSpentMinor, state.currency),
                style = MaterialTheme.typography.headlineMedium.tabular,
                color = Color.White,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.budgets_of_total, MoneyFormatter.formatWhole(overview.totalLimitMinor, state.currency)),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        LedgerProgressBarOnBrand(
            if (overview.totalLimitMinor == 0L) 0f else overview.totalSpentMinor.toFloat() / overview.totalLimitMinor,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (state.daysLeft == 0) {
                stringResource(R.string.budgets_last_day)
            } else {
                stringResource(R.string.budgets_days_left, state.daysLeft)
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun LedgerProgressBarOnBrand(progress: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.25f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
fun healthColor(health: BudgetHealth): Color = when (health) {
    BudgetHealth.ON_TRACK -> LedgerTheme.colors.income
    BudgetHealth.WARNING -> LedgerTheme.colors.warning
    BudgetHealth.OVER -> LedgerTheme.colors.expense
}

@Composable
private fun BudgetCard(
    status: BudgetStatus,
    currency: AppCurrency,
    animate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = status.progress,
        animationSpec = if (animate) tween(700) else tween(0),
        label = "budget-progress",
    )
    val color = healthColor(status.health)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(status.category, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(status.category.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(
                            R.string.budgets_spent_of,
                            MoneyFormatter.formatWhole(status.spentMinor, currency),
                            MoneyFormatter.formatWhole(status.limitMinor, currency),
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (status.health) {
                    BudgetHealth.OVER -> HealthChip(stringResource(R.string.budgets_status_over), color)
                    BudgetHealth.WARNING -> HealthChip(stringResource(R.string.budgets_status_warning), color)
                    BudgetHealth.ON_TRACK -> Unit
                }
            }
            Spacer(Modifier.height(14.dp))
            LedgerProgressBar(progress, color)
            Spacer(Modifier.height(8.dp))
            Text(
                if (status.remainingMinor >= 0) {
                    stringResource(R.string.budgets_left, MoneyFormatter.formatWhole(status.remainingMinor, currency))
                } else {
                    stringResource(R.string.budgets_over, MoneyFormatter.formatWhole(-status.remainingMinor, currency))
                },
                style = MaterialTheme.typography.labelMedium.tabular,
                color = if (status.remainingMinor >= 0) MaterialTheme.colorScheme.onSurfaceVariant else color,
            )
        }
    }
}

@Composable
private fun HealthChip(label: String, color: Color) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .padding(start = 8.dp)
            .background(color.copy(alpha = 0.14f), MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun UnbudgetedRow(category: Category, onSet: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryAvatar(category, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Text(category.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        AssistChip(onClick = onSet, label = { Text(stringResource(R.string.budgets_set)) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetSheet(
    target: Editing,
    currency: AppCurrency,
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean,
    onRemove: () -> Unit,
) {
    var text by rememberSaveable(target.category.id) {
        mutableStateOf(target.currentLimitMinor?.let { AmountParser.toInput(it) }.orEmpty())
    }
    var error by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(target.category)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.budgets_sheet_title, target.category.name),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(14)
                    error = false
                },
                label = { Text(stringResource(R.string.budgets_sheet_amount)) },
                prefix = { Text(currency.symbol) },
                isError = error,
                supportingText = if (error) {
                    { Text(stringResource(R.string.budgets_sheet_invalid)) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { error = !onSave(text) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(stringResource(R.string.budgets_sheet_save))
            }
            if (target.currentLimitMinor != null) {
                OutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.budgets_sheet_remove), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        }
    }
}
