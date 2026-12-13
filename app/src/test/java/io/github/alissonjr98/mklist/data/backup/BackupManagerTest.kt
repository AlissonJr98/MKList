package io.github.alissonjr98.mklist.data.backup

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.testutil.FakeShoppingListRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupManagerTest {

    private lateinit var repository: FakeShoppingListRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        repository = FakeShoppingListRepository()
        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_000_000L
        }
        backupManager = BackupManager(repository, clock)
    }

    @Test
    fun exportAndImport_roundTripPreservesListsAndItems() = runTest {
        val listId = repository.createList("Churrasco")
        repository.upsertItem(
            ShoppingItem(
                listId = listId,
                name = "Picanha",
                quantity = 2.5,
                unit = ItemUnit.KG,
                category = ItemCategory.BUTCHER,
                estimatedPriceCents = 7500L,
                note = "fatiada",
                isChecked = true
            )
        )

        val exported = backupManager.exportToJson()
        assertTrue(exported is BackupResult.Success)
        val json = (exported as BackupResult.Success).data

        // Limpa repositorio e restaura
        repository.deleteList(listId)
        assertTrue(repository.getAllListsWithItems().isEmpty())

        val restored = backupManager.importFromJson(json)
        assertTrue(restored is BackupResult.Success)
        val summary = (restored as BackupResult.Success).data
        assertEquals(1, summary.listsRestored)
        assertEquals(1, summary.itemsRestored)

        val restoredLists = repository.getAllListsWithItems()
        assertEquals("Churrasco", restoredLists.first().first.name)
        val restoredItem = restoredLists.first().second.first()
        assertEquals("Picanha", restoredItem.name)
        assertEquals(2.5, restoredItem.quantity, 0.001)
        assertEquals(ItemUnit.KG, restoredItem.unit)
        assertEquals(ItemCategory.BUTCHER, restoredItem.category)
        assertEquals(7500L, restoredItem.estimatedPriceCents)
        assertEquals("fatiada", restoredItem.note)
        assertTrue(restoredItem.isChecked)
    }

    @Test
    fun importFromJson_handlesMalformedAndHostileInputWithoutCrashing() = runTest {
        assertEquals(
            BackupResult.Failure(BackupError.InvalidJsonFormat),
            backupManager.importFromJson("{not valid json")
        )
        assertEquals(
            BackupResult.Failure(BackupError.InvalidJsonFormat),
            backupManager.importFromJson("")
        )
        assertEquals(
            BackupResult.Failure(BackupError.InvalidJsonFormat),
            backupManager.importFromJson("[]")
        )
        assertEquals(
            BackupResult.Failure(BackupError.UnsupportedSchemaVersion),
            backupManager.importFromJson("""{"schemaVersion":99,"exportedAtEpochMs":1,"lists":[]}""")
        )
        assertEquals(
            BackupResult.Failure(BackupError.EmptyBackup),
            backupManager.importFromJson("""{"schemaVersion":1,"exportedAtEpochMs":1,"lists":[]}""")
        )
    }

    @Test
    fun importFromJson_sanitizesInvalidItemFieldsSafely() = runTest {
        val messyJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1000,
              "lists": [
                {
                  "name": "  Mercado  ",
                  "items": [
                    {
                      "name": "Leite",
                      "quantity": -5.0,
                      "unit": "UNKNOWN_UNIT",
                      "category": "UNKNOWN_CAT",
                      "estimatedPriceCents": -100,
                      "note": "ok"
                    },
                    {
                      "name": "   ",
                      "quantity": 1.0
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(messyJson)
        assertTrue(result is BackupResult.Success)
        val data = repository.getAllListsWithItems()
        assertEquals(1, data.size)
        assertEquals(1, data.first().second.size)
        val item = data.first().second.first()
        assertEquals("Leite", item.name)
        assertEquals(0.001, item.quantity, 0.0001)
        assertEquals(ItemUnit.UNIT, item.unit)
        assertEquals(ItemCategory.OTHER, item.category)
        assertEquals(null, item.estimatedPriceCents)
    }
}
