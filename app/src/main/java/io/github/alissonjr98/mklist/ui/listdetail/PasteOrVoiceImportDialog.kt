package io.github.alissonjr98.mklist.ui.listdetail

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.parser.ParsedShoppingItem
import io.github.alissonjr98.mklist.domain.parser.SmartTextListParser
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes

/**
 * Dialogo inteligente para importar varios itens de uma vez:
 * - Colando uma mensagem recebida no WhatsApp
 * - Ditando a lista por Voz via RecognizerIntent nativo do Android (sem pedir permissao extra!)
 */
@Composable
fun PasteOrVoiceImportDialog(
    initialLaunchVoice: Boolean = false,
    onImportItems: (List<ParsedShoppingItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    var rawText by rememberSaveable { mutableStateOf("") }
    var voiceUnavailable by remember { mutableStateOf(false) }
    val deselectedKeys = remember { mutableStateMapOf<String, Boolean>() }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                rawText = if (rawText.isBlank()) spoken else "$rawText\n$spoken"
            }
        }
    }

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, resources.getString(R.string.voice_import_prompt))
        }
        runCatching {
            voiceLauncher.launch(intent)
            voiceUnavailable = false
        }.onFailure {
            voiceUnavailable = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(initialLaunchVoice) {
        if (initialLaunchVoice) {
            launchVoiceInput()
        }
    }

    val parsedItems = remember(rawText) { SmartTextListParser.parse(rawText) }
    val selectedItems = remember(parsedItems, deselectedKeys.toMap()) {
        parsedItems.filter { deselectedKeys[it.name] != true }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.smart_import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.smart_import_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val pasted = clipManager?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (!pasted.isNullOrBlank()) {
                                rawText = pasted
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.smart_import_paste_button))
                    }
                    OutlinedButton(
                        onClick = { launchVoiceInput() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.smart_import_voice_button))
                    }
                }

                if (voiceUnavailable) {
                    Text(
                        text = stringResource(R.string.voice_import_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it.take(3000) },
                    label = { Text(stringResource(R.string.smart_import_input_label)) },
                    placeholder = { Text(stringResource(R.string.smart_import_input_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                if (parsedItems.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.smart_import_preview_header, selectedItems.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = parsedItems,
                            key = { idx, item -> "${item.name}_$idx" }
                        ) { _, item ->
                            val isSelected = deselectedKeys[item.name] != true
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            deselectedKeys[item.name] = !checked
                                        }
                                    )
                                    ItemThumbnail(
                                        itemName = item.name,
                                        category = item.category,
                                        photoPath = null,
                                        catalogProductId = item.catalogProductId,
                                        size = 36.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${Formatters.formatQuantity(item.quantity)} ${stringResource(item.unit.shortLabelRes)} • ${stringResource(item.category.labelRes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportItems(selectedItems) },
                enabled = selectedItems.isNotEmpty()
            ) {
                Text(stringResource(R.string.smart_import_confirm, selectedItems.size))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
