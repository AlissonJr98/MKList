package io.github.alissonjr98.mklist.ui.lists

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.NearbySupermarket
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.Supermarket
import io.github.alissonjr98.mklist.domain.repository.SupermarketRepository
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage

enum class CreateListMode { SUPERMARKET_DATE, CUSTOM_NAME }

sealed interface GpsLookupUiState {
    data object Idle : GpsLookupUiState
    data object Loading : GpsLookupUiState
    data class Found(val markets: List<NearbySupermarket>) : GpsLookupUiState
    data class Error(val messageRes: Int) : GpsLookupUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListBottomSheet(
    recentSupermarkets: List<Supermarket>,
    gpsState: GpsLookupUiState,
    previousListForSelectedMarket: ShoppingList?,
    onSupermarketNameChanged: (String) -> Unit,
    onRequestGpsSearch: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmCreate: (
        listName: String,
        supermarketName: String?,
        shoppingDateEpochMs: Long?,
        latitude: Double?,
        longitude: Double?,
        address: String,
        copyFromListId: Long?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale

    var mode by rememberSaveable { mutableStateOf(CreateListMode.SUPERMARKET_DATE) }
    var supermarketInput by rememberSaveable { mutableStateOf("") }
    var customNameInput by rememberSaveable { mutableStateOf("") }
    var selectedDateEpochMs by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var selectedLon by rememberSaveable { mutableStateOf<Double?>(null) }
    var selectedAddress by rememberSaveable { mutableStateOf("") }
    var repeatLastPurchase by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestGpsSearch()
        } else {
            errorMessage = resources.getString(R.string.lists_gps_permission_denied)
        }
    }

    // Se o GPS encontrou mercados proximos e o campo ainda esta vazio, pre-seleciona o mais proximo
    LaunchedEffect(gpsState) {
        if (gpsState is GpsLookupUiState.Found && gpsState.markets.isNotEmpty() && supermarketInput.isBlank()) {
            val nearest = gpsState.markets.first()
            supermarketInput = nearest.name
            selectedLat = nearest.latitude
            selectedLon = nearest.longitude
            selectedAddress = nearest.address
            errorMessage = null
        }
    }

    LaunchedEffect(supermarketInput, mode) {
        if (mode == CreateListMode.SUPERMARKET_DATE) {
            onSupermarketNameChanged(supermarketInput)
        } else {
            onSupermarketNameChanged("")
        }
    }

    LaunchedEffect(previousListForSelectedMarket?.id) {
        if (previousListForSelectedMarket == null) {
            repeatLastPurchase = false
        }
    }

    val formattedDate = remember(selectedDateEpochMs, locale) {
        Formatters.formatShortDate(selectedDateEpochMs, locale)
    }

    val previewListName = remember(mode, supermarketInput, customNameInput, formattedDate) {
        if (mode == CreateListMode.SUPERMARKET_DATE) {
            val cleanMarket = InputValidators.sanitizeSingleLine(supermarketInput)
            if (cleanMarket.isEmpty()) "" else "$cleanMarket • $formattedDate".take(InputValidators.MAX_LIST_NAME_LENGTH)
        } else {
            InputValidators.sanitizeSingleLine(customNameInput).take(InputValidators.MAX_LIST_NAME_LENGTH)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.lists_create_title),
                style = MaterialTheme.typography.titleLarge
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == CreateListMode.SUPERMARKET_DATE,
                    onClick = {
                        mode = CreateListMode.SUPERMARKET_DATE
                        errorMessage = null
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.lists_mode_supermarket_date))
                }
                SegmentedButton(
                    selected = mode == CreateListMode.CUSTOM_NAME,
                    onClick = {
                        mode = CreateListMode.CUSTOM_NAME
                        errorMessage = null
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.lists_mode_custom_name))
                }
            }

            if (mode == CreateListMode.SUPERMARKET_DATE) {
                // 1) Seletor de data (ja vem com a data de hoje automatica)
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.lists_shopping_date_label, formattedDate))
                }

                // 2) Botao de localizar supermercado via GPS
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    enabled = gpsState !is GpsLookupUiState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (gpsState is GpsLookupUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lists_gps_searching))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lists_gps_detect_button))
                    }
                }

                // Resultados do GPS
                when (gpsState) {
                    is GpsLookupUiState.Found -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.lists_gps_nearby_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                gpsState.markets.forEach { market ->
                                    val distanceLabel = market.distanceMeters?.let {
                                        " (${Formatters.formatDistanceMeters(it)})"
                                    }.orEmpty()
                                    val isSelected = supermarketInput.equals(market.name, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            supermarketInput = market.name
                                            selectedLat = market.latitude
                                            selectedLon = market.longitude
                                            selectedAddress = market.address
                                            errorMessage = null
                                        },
                                        label = { Text("${market.name}$distanceLabel") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Storefront,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    is GpsLookupUiState.Error -> {
                        Text(
                            text = stringResource(gpsState.messageRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }

                // 3) Campo de nome do supermercado
                OutlinedTextField(
                    value = supermarketInput,
                    onValueChange = {
                        supermarketInput = it.take(45)
                        selectedLat = null
                        selectedLon = null
                        selectedAddress = ""
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.lists_supermarket_input_label)) },
                    placeholder = { Text(stringResource(R.string.lists_supermarket_input_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 4) Mercados salvos no historico do usuario
                if (recentSupermarkets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.lists_recent_supermarkets_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentSupermarkets.forEach { market ->
                                AssistChip(
                                    onClick = {
                                        supermarketInput = market.displayName
                                        selectedLat = market.latitude
                                        selectedLon = market.longitude
                                        selectedAddress = market.address
                                        errorMessage = null
                                    },
                                    label = { Text(market.displayName) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // 5) Redes populares no Brasil para 1 toque
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.lists_popular_supermarkets_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupermarketRepository.POPULAR_BRAZIL_SUPERMARKETS.forEach { marketName ->
                            FilterChip(
                                selected = supermarketInput.equals(marketName, ignoreCase = true),
                                onClick = {
                                    supermarketInput = marketName
                                    selectedLat = null
                                    selectedLon = null
                                    selectedAddress = ""
                                    errorMessage = null
                                },
                                label = { Text(marketName) }
                            )
                        }
                    }
                }

                // 6) Opcao "Repetir ultima compra deste mercado"
                AnimatedVisibility(visible = previousListForSelectedMarket != null) {
                    previousListForSelectedMarket?.let { previousList ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = repeatLastPurchase,
                                    onCheckedChange = { repeatLastPurchase = it }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.lists_repeat_last_purchase_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.lists_repeat_last_purchase_subtitle,
                                            previousList.name
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Previa do nome gerado automaticamente
                if (previewListName.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = stringResource(R.string.lists_generated_name_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = previewListName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customNameInput,
                    onValueChange = {
                        customNameInput = it.take(InputValidators.MAX_LIST_NAME_LENGTH)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.lists_name_label)) },
                    placeholder = { Text(stringResource(R.string.lists_name_placeholder)) },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        when (val validation = InputValidators.validateListName(previewListName)) {
                            is AppResult.Error -> {
                                errorMessage = if (mode == CreateListMode.SUPERMARKET_DATE) {
                                    resources.getString(R.string.lists_supermarket_required_error)
                                } else {
                                    validation.error.toLocalizedMessage(resources)
                                }
                            }
                            is AppResult.Success -> {
                                val market = if (mode == CreateListMode.SUPERMARKET_DATE) {
                                    InputValidators.sanitizeSingleLine(supermarketInput)
                                } else {
                                    null
                                }
                                val dateMs = if (mode == CreateListMode.SUPERMARKET_DATE) {
                                    selectedDateEpochMs
                                } else {
                                    null
                                }
                                val copyId = if (mode == CreateListMode.SUPERMARKET_DATE && repeatLastPurchase) {
                                    previousListForSelectedMarket?.id
                                } else {
                                    null
                                }
                                onConfirmCreate(
                                    validation.data,
                                    market,
                                    dateMs,
                                    selectedLat,
                                    selectedLon,
                                    selectedAddress,
                                    copyId
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_create))
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.localMillisToUtcDatePickerMillis(selectedDateEpochMs)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateEpochMs = Formatters.utcDatePickerMillisToLocalNoon(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
