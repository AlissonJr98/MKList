package io.github.alissonjr98.mklist.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alissonjr98.mklist.BuildConfig
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.data.backup.BackupError
import io.github.alissonjr98.mklist.data.backup.BackupManager
import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PRIVACY_POLICY_URL = "https://alissonjr98.github.io/MKList/privacy-policy.html"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    updateSectionSlot: @Composable () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri == null || json == null) return@rememberLauncherForActivityResult

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("OutputStream unavailable")
                }
            }
            viewModel.notifyExportCompleted(result.isSuccess, result.exceptionOrNull())
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsUiEvent.BackupReadyToSave -> {
                    pendingExportJson = event.jsonContent
                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    createBackupLauncher.launch("mklist-backup-$dateStamp.json")
                }
                SettingsUiEvent.BackupExported -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.settings_backup_export_success)
                    )
                }
                is SettingsUiEvent.BackupRestored -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(
                            R.string.settings_backup_restore_success,
                            event.summary.listsRestored,
                            event.summary.itemsRestored
                        )
                    )
                }
                is SettingsUiEvent.BackupFailed -> {
                    val res = when (event.error) {
                        BackupError.FileTooLarge -> R.string.settings_backup_error_too_large
                        BackupError.InvalidJsonFormat -> R.string.settings_backup_error_invalid_json
                        BackupError.UnsupportedSchemaVersion -> R.string.settings_backup_error_schema
                        BackupError.EmptyBackup -> R.string.settings_backup_error_empty
                        is BackupError.IoError -> R.string.settings_backup_error_io
                    }
                    snackbarHostState.showSnackbar(resources.getString(res))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.action_settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Aparencia
            SettingsSectionTitle(stringResource(R.string.settings_section_appearance))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleSmall
                )
                val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    themeModes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, themeModes.size),
                            selected = uiState.preferences.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) }
                        ) {
                            Text(
                                text = stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.settings_theme_system
                                        ThemeMode.LIGHT -> R.string.settings_theme_light
                                        ThemeMode.DARK -> R.string.settings_theme_dark
                                    }
                                )
                            )
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_dynamic_colors_title),
                    subtitle = stringResource(R.string.settings_dynamic_colors_subtitle),
                    checked = uiState.preferences.dynamicColorsEnabled,
                    onCheckedChange = { viewModel.setDynamicColorsEnabled(it) }
                )
            }

            HorizontalDivider()

            // Idioma
            SettingsSectionTitle(stringResource(R.string.settings_section_language))
            val languages = listOf(AppLanguage.SYSTEM, AppLanguage.PORTUGUESE, AppLanguage.ENGLISH)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                languages.forEachIndexed { index, language ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index, languages.size),
                        selected = uiState.preferences.language == language,
                        onClick = {
                            viewModel.setLanguage(language)
                            applyAppLanguage(language)
                        }
                    ) {
                        Text(
                            text = stringResource(
                                when (language) {
                                    AppLanguage.SYSTEM -> R.string.settings_language_system
                                    AppLanguage.PORTUGUESE -> R.string.settings_language_pt
                                    AppLanguage.ENGLISH -> R.string.settings_language_en
                                }
                            )
                        )
                    }
                }
            }

            HorizontalDivider()

            // Listas
            SettingsSectionTitle(stringResource(R.string.settings_section_lists))
            SettingsSwitchRow(
                title = stringResource(R.string.settings_group_by_aisle_title),
                subtitle = stringResource(R.string.settings_group_by_aisle_subtitle),
                checked = uiState.preferences.groupByCategory,
                onCheckedChange = { viewModel.setGroupByCategory(it) }
            )

            HorizontalDivider()

            // Backup & Restauracao (SAF - sem permissao de armazenamento)
            SettingsSectionTitle(stringResource(R.string.settings_section_backup))
            Text(
                text = stringResource(R.string.settings_backup_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.prepareExportJson() },
                    enabled = !uiState.isBackupBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(stringResource(R.string.settings_backup_export))
                }
                OutlinedButton(
                    onClick = {
                        openBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                    enabled = !uiState.isBackupBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(stringResource(R.string.settings_backup_restore))
                }
            }

            HorizontalDivider()

            // Atualizacoes (slot controlado pelo flavor ativo)
            SettingsSectionTitle(stringResource(R.string.settings_section_updates))
            val channelName = when (uiState.updateChannel) {
                UpdateChannel.GITHUB_RELEASES -> stringResource(R.string.setup_updater_github)
                UpdateChannel.GOOGLE_PLAY -> stringResource(R.string.setup_updater_play)
            }
            Text(
                text = stringResource(R.string.settings_update_channel_info, channelName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            updateSectionSlot()

            HorizontalDivider()

            // Sobre
            SettingsSectionTitle(stringResource(R.string.settings_section_about))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.settings_version_info,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                        BuildConfig.FLAVOR
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri())
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.settings_privacy_policy))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(stringResource(R.string.settings_backup_restore_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_restore_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        scope.launch {
                            val readResult = withContext(Dispatchers.IO) {
                                readTextSafely(context.contentResolver, uri, BackupManager.MAX_BACKUP_CHARS)
                            }
                            if (readResult == null) {
                                snackbarHostState.showSnackbar(
                                    resources.getString(R.string.settings_backup_error_too_large)
                                )
                            } else {
                                viewModel.importBackupJson(readResult)
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_backup_restore))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private fun readTextSafely(
    contentResolver: android.content.ContentResolver,
    uri: Uri,
    maxBytes: Int
): String? {
    return runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        } ?: ""
    }.getOrDefault("")
}

fun applyAppLanguage(language: AppLanguage) {
    val locales = when (val tag = language.languageTag) {
        null -> LocaleListCompat.getEmptyLocaleList()
        else -> LocaleListCompat.forLanguageTags(tag)
    }
    AppCompatDelegate.setApplicationLocales(locales)
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
