package dev.mayurjain.pocketledger.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.pocketledger.core.domain.backup.BackupFailureReason
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

const val SOURCE_URL = "https://github.com/mjdeveloper1995/android-expense-tracker"
const val AUTHOR_URL = "https://mayur-bio.web.app"
private const val MIN_PASSPHRASE_LENGTH = 8
private const val MAX_BACKUP_BYTES = 20 * 1024 * 1024

@Composable
fun SettingsRoute(
    onShareCsv: (fileName: String, csv: String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        val bytes = viewModel.takePendingBackup()
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            if (bytes == null) {
                // The app was recreated while the picker was open and the export is gone.
                snackbar.showSnackbar(context.getString(R.string.settings_backup_save_failed))
                return@launch
            }
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("No stream")
                }.isSuccess
            }
            snackbar.showSnackbar(
                context.getString(if (saved) R.string.settings_backup_saved else R.string.settings_backup_save_failed),
            )
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = withContext(Dispatchers.IO) { readBackupBytes(context, uri) }
            readResult.onSuccess { bytes ->
                pendingRestoreBytes = bytes
            }.onFailure { error ->
                val messageRes = if (error is BackupTooLargeException) {
                    R.string.settings_backup_file_too_large
                } else {
                    R.string.settings_backup_read_failed
                }
                snackbar.showSnackbar(context.getString(messageRes))
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is SettingsEvent.ExportReady -> onShareCsv(event.fileName, event.csv)
                SettingsEvent.NothingToExport -> snackbar.showSnackbar(context.getString(R.string.settings_nothing_to_export))
                is SettingsEvent.BackupReady -> createBackupLauncher.launch(event.fileName)
                is SettingsEvent.BackupRestored -> snackbar.showSnackbar(
                    context.getString(R.string.settings_backup_restored, event.entryCount, event.budgetCount),
                )
                is SettingsEvent.BackupFailed -> snackbar.showSnackbar(context.getString(backupErrorRes(event.reason)))
                SettingsEvent.BackupError -> snackbar.showSnackbar(context.getString(R.string.settings_backup_error_unexpected))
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
        isBackupBusy = isBackupBusy,
        onExportBackup = viewModel::exportBackup,
        onPickRestoreBackup = { openBackupLauncher.launch(arrayOf("*/*")) },
        pendingRestoreBytes = pendingRestoreBytes,
        onConfirmRestoreBackup = { bytes, passphrase ->
            pendingRestoreBytes = null
            viewModel.restoreBackup(bytes, passphrase)
        },
        onDismissRestoreBackup = { pendingRestoreBytes = null },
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
    isBackupBusy: Boolean = false,
    onExportBackup: (CharArray) -> Unit = {},
    onPickRestoreBackup: () -> Unit = {},
    pendingRestoreBytes: ByteArray? = null,
    onConfirmRestoreBackup: (ByteArray, CharArray) -> Unit = { _, _ -> },
    onDismissRestoreBackup: () -> Unit = {},
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmDemo by rememberSaveable { mutableStateOf(false) }
    var showExportBackupDialog by rememberSaveable { mutableStateOf(false) }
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
            if (isBackupBusy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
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
                ActionRow(
                    Icons.Rounded.EnhancedEncryption,
                    stringResource(R.string.settings_backup_export),
                    stringResource(R.string.settings_backup_export_summary),
                    onClick = if (isBackupBusy) null else {
                        { showExportBackupDialog = true }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionRow(
                    Icons.Rounded.Restore,
                    stringResource(R.string.settings_backup_restore),
                    stringResource(R.string.settings_backup_restore_summary),
                    onClick = if (isBackupBusy) null else onPickRestoreBackup,
                )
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
    if (showExportBackupDialog) {
        ExportPassphraseDialog(
            onConfirm = { passphrase ->
                showExportBackupDialog = false
                onExportBackup(passphrase)
            },
            onDismiss = { showExportBackupDialog = false },
        )
    }
    pendingRestoreBytes?.let { bytes ->
        RestorePassphraseDialog(
            onConfirm = { passphrase -> onConfirmRestoreBackup(bytes, passphrase) },
            onDismiss = onDismissRestoreBackup,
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

@Composable
private fun ExportPassphraseDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    val tooShort = passphrase.isNotEmpty() && passphrase.length < MIN_PASSPHRASE_LENGTH
    val mismatch = confirm.isNotEmpty() && confirm != passphrase
    val canSubmit = passphrase.length >= MIN_PASSPHRASE_LENGTH && confirm == passphrase

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_backup_export_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_backup_export_message), style = MaterialTheme.typography.bodyMedium)
                PassphraseField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.settings_backup_passphrase_label),
                    visible = visible,
                    onToggleVisible = { visible = !visible },
                    isError = tooShort,
                    supportingText = if (tooShort) stringResource(R.string.settings_backup_passphrase_too_short) else null,
                    imeAction = ImeAction.Next,
                )
                PassphraseField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = stringResource(R.string.settings_backup_confirm_passphrase_label),
                    visible = visible,
                    onToggleVisible = { visible = !visible },
                    isError = mismatch,
                    supportingText = if (mismatch) stringResource(R.string.settings_backup_passphrase_mismatch) else null,
                    imeAction = ImeAction.Done,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSubmit,
                onClick = { onConfirm(passphrase.toCharArray()) },
            ) { Text(stringResource(R.string.settings_backup_continue)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}

@Composable
private fun RestorePassphraseDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_backup_restore_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_backup_restore_message), style = MaterialTheme.typography.bodyMedium)
                PassphraseField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.settings_backup_passphrase_label),
                    visible = visible,
                    onToggleVisible = { visible = !visible },
                    isError = false,
                    supportingText = null,
                    imeAction = ImeAction.Done,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = passphrase.isNotEmpty(),
                onClick = { onConfirm(passphrase.toCharArray()) },
            ) { Text(stringResource(R.string.settings_backup_restore_confirm), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}

@Composable
private fun PassphraseField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    isError: Boolean,
    supportingText: String?,
    imeAction: ImeAction,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.settings_backup_hide_passphrase else R.string.settings_backup_show_passphrase,
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

private class BackupTooLargeException : Exception()

private fun readBackupBytes(context: android.content.Context, uri: Uri): Result<ByteArray> = runCatching {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > MAX_BACKUP_BYTES) throw BackupTooLargeException()
            out.write(buffer, 0, read)
        }
        out.toByteArray()
    } ?: error("Cannot open backup stream")
}

private fun backupErrorRes(reason: BackupFailureReason): Int = when (reason) {
    BackupFailureReason.EMPTY_PASSPHRASE -> R.string.settings_backup_error_empty_passphrase
    BackupFailureReason.INVALID_FORMAT -> R.string.settings_backup_error_invalid_format
    BackupFailureReason.AUTHENTICATION_FAILED -> R.string.settings_backup_error_auth_failed
    BackupFailureReason.INVALID_DATA -> R.string.settings_backup_error_invalid_data
}
