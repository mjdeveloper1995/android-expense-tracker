package dev.mayurjain.pocketledger.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences

const val SOURCE_URL = "https://github.com/mjdeveloper1995/android-expense-tracker"
const val AUTHOR_URL = "https://mayur-bio.web.app"

@Composable
fun SettingsRoute(
    onShareCsv: (fileName: String, csv: String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is SettingsEvent.ExportReady -> onShareCsv(event.fileName, event.csv)
                SettingsEvent.NothingToExport -> snackbar.showSnackbar(context.getString(R.string.settings_nothing_to_export))
                SettingsEvent.DemoLoaded -> snackbar.showSnackbar(context.getString(R.string.settings_done_demo))
                SettingsEvent.Cleared -> snackbar.showSnackbar(context.getString(R.string.settings_done_clear))
            }
        }
    }
    SettingsScreen(
        prefs = prefs,
        snackbarHostState = snackbar,
        onThemeChange = viewModel::setTheme,
        onCurrencyChange = viewModel::setCurrency,
        onExport = viewModel::exportCsv,
        onLoadDemo = viewModel::loadDemoData,
        onClearAll = viewModel::clearAll,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    onThemeChange: (ThemePreference) -> Unit,
    onCurrencyChange: (AppCurrency) -> Unit,
    onExport: () -> Unit,
    onLoadDemo: () -> Unit,
    onClearAll: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmDemo by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Section(stringResource(R.string.settings_appearance)) {
                ThemeSelector(prefs.theme, onThemeChange, Modifier.padding(16.dp))
            }
            Section(stringResource(R.string.settings_currency)) {
                AppCurrency.entries.forEachIndexed { index, currency ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CurrencyRow(currency, currency == prefs.currency) { onCurrencyChange(currency) }
                }
            }
            Section(stringResource(R.string.settings_data)) {
                ActionRow(Icons.Rounded.Lock, stringResource(R.string.settings_offline_note), null, onClick = null)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(Icons.Rounded.FileDownload, stringResource(R.string.settings_export), stringResource(R.string.settings_export_summary), onClick = onExport)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(Icons.Rounded.Science, stringResource(R.string.settings_demo), stringResource(R.string.settings_demo_summary)) { confirmDemo = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(
                    Icons.Rounded.DeleteForever,
                    stringResource(R.string.settings_clear),
                    stringResource(R.string.settings_clear_summary),
                    tint = MaterialTheme.colorScheme.error,
                ) { confirmClear = true }
            }
            Section(stringResource(R.string.settings_about)) {
                ActionRow(
                    Icons.Rounded.Person,
                    stringResource(R.string.settings_about_built_by),
                    stringResource(R.string.settings_about_built_by_summary),
                    trailing = Icons.AutoMirrored.Rounded.OpenInNew,
                ) { uriHandler.openUri(AUTHOR_URL) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(
                    Icons.Rounded.Code,
                    stringResource(R.string.settings_about_source),
                    "github.com/mjdeveloper1995",
                    trailing = Icons.AutoMirrored.Rounded.OpenInNew,
                ) { uriHandler.openUri(SOURCE_URL) }
            }
            Spacer(Modifier.padding(8.dp))
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.settings_clear_confirm_title),
            message = stringResource(R.string.settings_clear_confirm_message),
            confirmLabel = stringResource(R.string.settings_confirm_delete),
            destructive = true,
            onConfirm = { confirmClear = false; onClearAll() },
            onDismiss = { confirmClear = false },
        )
    }
    if (confirmDemo) {
        ConfirmDialog(
            title = stringResource(R.string.settings_demo_confirm_title),
            message = stringResource(R.string.settings_demo_confirm_message),
            confirmLabel = stringResource(R.string.settings_confirm_load),
            destructive = false,
            onConfirm = { confirmDemo = false; onLoadDemo() },
            onDismiss = { confirmDemo = false },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSelector(selected: ThemePreference, onSelect: (ThemePreference) -> Unit, modifier: Modifier = Modifier) {
    val options = listOf(
        ThemePreference.SYSTEM to R.string.settings_theme_system,
        ThemePreference.LIGHT to R.string.settings_theme_light,
        ThemePreference.DARK to R.string.settings_theme_dark,
    )
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun CurrencyRow(currency: AppCurrency, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(currency.symbol, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(36.dp))
        Column(Modifier.weight(1f)) {
            Text(currency.displayName, style = MaterialTheme.typography.bodyLarge)
            Text(currency.code, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    summary: String?,
    tint: Color = MaterialTheme.colorScheme.primary,
    trailing: ImageVector? = null,
    onClick: (() -> Unit)?,
) {
    ListItem(
        headlineContent = { Text(title, color = if (tint == MaterialTheme.colorScheme.error) tint else Color.Unspecified) },
        supportingContent = summary?.let { { Text(it) } },
        leadingContent = { Icon(icon, null, tint = tint) },
        trailingContent = trailing?.let { { Icon(it, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onClick != null) Modifier.selectable(selected = false, onClick = onClick, role = Role.Button) else Modifier,
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) MaterialTheme.colorScheme.error else Color.Unspecified)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}
