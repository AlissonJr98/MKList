package io.github.alissonjr98.mklist.ui.listdetail

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.data.local.media.ItemPhotoManager
import io.github.alissonjr98.mklist.domain.catalog.CatalogProduct
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorBottomSheet(
    editingItem: ShoppingItem?,
    suggestions: List<ItemHistoryEntry>,
    catalogSuggestions: List<CatalogProduct> = emptyList(),
    priceComparison: PriceComparison? = null,
    onViewPriceTimeline: ((String) -> Unit)? = null,
    onNameQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        itemId: Long,
        name: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        estimatedPriceCents: Long?,
        note: String,
        photoPath: String?,
        isChecked: Boolean,
        sortOrder: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val darkTheme = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val photoManager = remember(context) { ItemPhotoManager(context.applicationContext) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.name ?: "") }
    var quantityText by rememberSaveable(editingItem?.id) {
        mutableStateOf(Formatters.formatQuantity(editingItem?.quantity ?: 1.0))
    }
    var selectedUnit by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.unit ?: ItemUnit.UNIT)
    }
    var selectedCategory by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.category ?: ItemCategory.OTHER)
    }
    var priceText by rememberSaveable(editingItem?.id) {
        mutableStateOf(Formatters.formatPriceForInput(editingItem?.estimatedPriceCents))
    }
    var note by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.note ?: "") }
    var photoPath by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.photoPath) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var quantityError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var noteError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = photoManager.savePhotoFromUri(uri)
                if (saved != null) photoPath = saved
            }
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            scope.launch {
                val saved = photoManager.savePhotoFromUri(capturedUri)
                if (saved != null) photoPath = saved
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = photoManager.createCameraCaptureUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val liveTypedPriceCents = remember(priceText) {
        when (val res = InputValidators.parsePriceToCents(priceText)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> null
        }
    }

    LaunchedEffect(name) {
        onNameQueryChange(name)
    }

    fun adjustQuantity(delta: Double) {
        val current = InputValidators.parseQuantity(quantityText) ?: 1.0
        val updated = max(1.0, current + delta)
        quantityText = Formatters.formatQuantity(updated)
        quantityError = null
    }

    fun submit() {
        val validName = when (val res = InputValidators.validateItemName(name)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> {
                nameError = res.error.toLocalizedMessage(resources)
                return
            }
        }
        val parsedQty = InputValidators.parseQuantity(quantityText)
        val validQty = if (parsedQty == null) {
            quantityError = resources.getString(R.string.error_invalid_quantity)
            return
        } else {
            when (val res = InputValidators.validateQuantity(parsedQty)) {
                is AppResult.Success -> res.data
                is AppResult.Error -> {
                    quantityError = res.error.toLocalizedMessage(resources)
                    return
                }
            }
        }
        val validPrice = when (val res = InputValidators.parsePriceToCents(priceText)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> {
                priceError = res.error.toLocalizedMessage(resources)
                return
            }
        }
        val validNote = when (val res = InputValidators.validateNote(note)) {
            is AppResult.Success -> res.data
            is AppResult.Error -> {
                noteError = res.error.toLocalizedMessage(resources)
                return
            }
        }

        onSave(
            editingItem?.id ?: 0L,
            validName,
            validQty,
            selectedUnit,
            selectedCategory,
            validPrice,
            validNote,
            photoPath,
            editingItem?.isChecked ?: false,
            editingItem?.sortOrder ?: 0
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    if (editingItem == null) R.string.item_editor_title_add
                    else R.string.item_editor_title_edit
                ),
                style = MaterialTheme.typography.titleLarge
            )

            // Foto / avatar visual do item + Galeria (sem permissao) + Camera
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ItemThumbnail(
                    itemName = name,
                    category = selectedCategory,
                    photoPath = photoPath,
                    darkTheme = darkTheme,
                    size = 60.dp
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.item_editor_gallery_photo))
                }
                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            val (uri, _) = photoManager.createCameraCaptureUri()
                            pendingCameraUri = uri
                            takePictureLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.item_editor_camera_photo))
                }
                if (photoPath != null) {
                    IconButton(onClick = { photoPath = null }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.item_editor_remove_photo),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(stringResource(R.string.item_editor_name_label)) },
                placeholder = { Text(stringResource(R.string.item_editor_name_placeholder)) },
                singleLine = true,
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Sugestoes do historico pessoal
            if (suggestions.isNotEmpty() && editingItem == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.item_editor_suggestions_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { entry ->
                            AssistChip(
                                onClick = {
                                    name = entry.displayName
                                    selectedCategory = entry.lastCategory
                                    selectedUnit = entry.lastUnit
                                    if (entry.photoPath != null) photoPath = entry.photoPath
                                    if (entry.lastPriceCents != null) {
                                        priceText = Formatters.formatPriceForInput(entry.lastPriceCents)
                                    }
                                    nameError = null
                                },
                                label = { Text(entry.displayName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = entry.lastCategory.icon,
                                        contentDescription = null,
                                        tint = entry.lastCategory.accentColor(darkTheme),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Sugestoes do catalogo pronto de produtos
            if (catalogSuggestions.isNotEmpty() && editingItem == null) {
                val locale = LocalLocale.current.platformLocale
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.item_editor_catalog_suggestions_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        catalogSuggestions.forEach { product ->
                            val localized = product.localizedName(locale)
                            AssistChip(
                                onClick = {
                                    name = localized
                                    selectedCategory = product.category
                                    selectedUnit = product.defaultUnit
                                    nameError = null
                                },
                                label = { Text("${product.badgeEmoji} $localized") }
                            )
                        }
                    }
                }
            }

            // Card comparativo de preco da compra anterior (ao vivo!)
            AnimatedVisibility(visible = priceComparison != null) {
                priceComparison?.let { comparison ->
                    PriceComparisonInlineCard(
                        comparison = comparison,
                        currentTypedPriceCents = liveTypedPriceCents,
                        onUseLastPrice = {
                            priceText = Formatters.formatPriceForInput(comparison.lastPriceCents)
                            priceError = null
                        },
                        onViewTimeline = onViewPriceTimeline?.let { cb -> { cb(comparison.displayName) } }
                    )
                }
            }

            // Quantidade com botoes rapidos - / + (>= 48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { adjustQuantity(-1.0) },
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.item_editor_decrease_qty)
                    )
                }

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it
                        quantityError = null
                    },
                    label = { Text(stringResource(R.string.item_editor_quantity_label)) },
                    singleLine = true,
                    isError = quantityError != null,
                    supportingText = quantityError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = { adjustQuantity(1.0) },
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.item_editor_increase_qty)
                    )
                }
            }

            // Seletor de unidade
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.item_editor_unit_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ItemUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(stringResource(unit.shortLabelRes)) }
                        )
                    }
                }
            }

            // Seletor de categoria (corredor)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.item_editor_category_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ItemCategory.entries.forEach { category ->
                        val color = category.accentColor(darkTheme)
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(stringResource(category.labelRes)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Preco unitario estimado opcional
            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = it
                    priceError = null
                },
                label = { Text(stringResource(R.string.item_editor_price_label)) },
                placeholder = { Text(stringResource(R.string.item_editor_price_placeholder)) },
                prefix = { Text("${Formatters.currencySymbol()} ") },
                singleLine = true,
                isError = priceError != null,
                supportingText = priceError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Observacao opcional
            OutlinedTextField(
                value = note,
                onValueChange = {
                    note = it
                    noteError = null
                },
                label = { Text(stringResource(R.string.item_editor_note_label)) },
                placeholder = { Text(stringResource(R.string.item_editor_note_placeholder)) },
                minLines = 2,
                maxLines = 3,
                isError = noteError != null,
                supportingText = noteError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { submit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(text = stringResource(R.string.action_save))
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
