package io.github.alissonjr98.mklist.data.local.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreUserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun preferences_emitDefaultsAndPersistUpdates() = runTest {
        val testDataStoreScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testDataStoreScope.backgroundScope,
            produceFile = { File(tempFolder.root, "test_user_preferences.preferences_pb") }
        )
        val repository = DataStoreUserPreferencesRepository(dataStore)

        val initial = repository.preferences.first()
        assertEquals(ThemeMode.SYSTEM, initial.themeMode)
        assertTrue(initial.dynamicColorsEnabled)
        assertEquals(AppLanguage.SYSTEM, initial.language)
        assertFalse(initial.onboardingCompleted)
        assertTrue(initial.groupByCategory)

        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicColorsEnabled(false)
        repository.setLanguage(AppLanguage.ENGLISH)
        repository.setOnboardingCompleted(true)
        repository.setGroupByCategory(false)

        val updated = repository.preferences.first()
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertFalse(updated.dynamicColorsEnabled)
        assertEquals(AppLanguage.ENGLISH, updated.language)
        assertTrue(updated.onboardingCompleted)
        assertFalse(updated.groupByCategory)
    }
}
