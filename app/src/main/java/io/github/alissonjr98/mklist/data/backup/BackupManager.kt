package io.github.alissonjr98.mklist.data.backup

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

sealed interface BackupError {
    data object FileTooLarge : BackupError
    data object InvalidJsonFormat : BackupError
    data object UnsupportedSchemaVersion : BackupError
    data object EmptyBackup : BackupError
    data class IoError(val cause: Throwable? = null) : BackupError
}

sealed interface BackupResult<out T> {
    data class Success<T>(val data: T) : BackupResult<T>
    data class Failure(val error: BackupError) : BackupResult<Nothing>
}

data class RestoreSummary(
    val listsRestored: Int,
    val itemsRestored: Int
)

@Singleton
class BackupManager @Inject constructor(
    private val repository: ShoppingListRepository,
    private val timeProvider: TimeProvider
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): BackupResult<String> {
        return try {
            val allData = repository.getAllListsWithItems()
            val payload = BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = timeProvider.nowEpochMs(),
                lists = allData.map { (list, items) ->
                    BackupListDto(
                        name = list.name,
                        isArchived = list.isArchived,
                        budgetCents = list.budgetCents,
                        supermarketName = list.supermarketName,
                        shoppingDateEpochMs = list.shoppingDateEpochMs,
                        createdAtEpochMs = list.createdAtEpochMs,
                        updatedAtEpochMs = list.updatedAtEpochMs,
                        items = items.map { item ->
                            BackupItemDto(
                                name = item.name,
                                quantity = item.quantity,
                                unit = item.unit.storageKey,
                                category = item.category.storageKey,
                                estimatedPriceCents = item.estimatedPriceCents,
                                note = item.note,
                                isChecked = item.isChecked
                            )
                        }
                    )
                }
            )
            BackupResult.Success(json.encodeToString(payload))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            BackupResult.Failure(BackupError.IoError(throwable))
        }
    }

    suspend fun importFromJson(rawJson: String): BackupResult<RestoreSummary> {
        if (rawJson.length > MAX_BACKUP_CHARS) {
            return BackupResult.Failure(BackupError.FileTooLarge)
        }
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
            return BackupResult.Failure(BackupError.InvalidJsonFormat)
        }

        val payload = try {
            json.decodeFromString<BackupPayload>(trimmed)
        } catch (_: Throwable) {
            return BackupResult.Failure(BackupError.InvalidJsonFormat)
        }

        if (payload.schemaVersion < 1 || payload.schemaVersion > BackupPayload.CURRENT_SCHEMA_VERSION) {
            return BackupResult.Failure(BackupError.UnsupportedSchemaVersion)
        }

        val now = timeProvider.nowEpochMs()
        val sanitizedPairs = payload.lists
            .take(MAX_LISTS_IMPORT)
            .mapNotNull { listDto ->
                val cleanListName = InputValidators.sanitizeSingleLine(listDto.name)
                    .take(InputValidators.MAX_LIST_NAME_LENGTH)
                if (cleanListName.isEmpty()) return@mapNotNull null

                val list = ShoppingList(
                    name = cleanListName,
                    isArchived = listDto.isArchived,
                    budgetCents = listDto.budgetCents?.takeIf { it > 0L }
                        ?.coerceAtMost(InputValidators.MAX_UNIT_PRICE_CENTS),
                    supermarketName = listDto.supermarketName?.let {
                        InputValidators.sanitizeSingleLine(it).take(InputValidators.MAX_LIST_NAME_LENGTH)
                    }?.takeIf { it.isNotEmpty() },
                    shoppingDateEpochMs = listDto.shoppingDateEpochMs?.takeIf { it > 0L },
                    createdAtEpochMs = listDto.createdAtEpochMs.takeIf { it > 0L } ?: now,
                    updatedAtEpochMs = listDto.updatedAtEpochMs.takeIf { it > 0L } ?: now
                )

                val cleanItems = listDto.items
                    .take(MAX_ITEMS_PER_LIST)
                    .mapNotNull { itemDto ->
                        val cleanItemName = InputValidators.sanitizeSingleLine(itemDto.name)
                            .take(InputValidators.MAX_ITEM_NAME_LENGTH)
                        if (cleanItemName.isEmpty()) return@mapNotNull null

                        val safeQty = if (itemDto.quantity.isFinite()) {
                            itemDto.quantity.coerceIn(
                                InputValidators.MIN_QUANTITY,
                                InputValidators.MAX_QUANTITY
                            )
                        } else {
                            1.0
                        }

                        val safePrice = itemDto.estimatedPriceCents
                            ?.takeIf { it >= 0L }
                            ?.coerceAtMost(InputValidators.MAX_UNIT_PRICE_CENTS)

                        ShoppingItem(
                            listId = 0L,
                            name = cleanItemName,
                            quantity = safeQty,
                            unit = ItemUnit.fromStorageKey(itemDto.unit),
                            category = ItemCategory.fromStorageKey(itemDto.category),
                            estimatedPriceCents = safePrice,
                            note = itemDto.note.trim().take(InputValidators.MAX_NOTE_LENGTH),
                            isChecked = itemDto.isChecked
                        )
                    }

                list to cleanItems
            }

        if (sanitizedPairs.isEmpty() && payload.lists.isNotEmpty()) {
            return BackupResult.Failure(BackupError.InvalidJsonFormat)
        }
        if (sanitizedPairs.isEmpty()) {
            return BackupResult.Failure(BackupError.EmptyBackup)
        }

        return try {
            repository.replaceAllListsWithItems(sanitizedPairs)
            BackupResult.Success(
                RestoreSummary(
                    listsRestored = sanitizedPairs.size,
                    itemsRestored = sanitizedPairs.sumOf { it.second.size }
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            BackupResult.Failure(BackupError.IoError(throwable))
        }
    }

    companion object {
        const val MAX_BACKUP_CHARS = 5 * 1024 * 1024 // ~5 MB
        const val MAX_LISTS_IMPORT = 500
        const val MAX_ITEMS_PER_LIST = 2_000
    }
}
