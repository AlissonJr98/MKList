package io.github.alissonjr98.mklist.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.model.UserPreferences
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = ThemeMode.fromStorageKey(prefs[Keys.THEME_MODE]),
                dynamicColorsEnabled = prefs[Keys.DYNAMIC_COLORS] ?: false,
                language = AppLanguage.fromStorageKey(prefs[Keys.APP_LANGUAGE]),
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                groupByCategory = prefs[Keys.GROUP_BY_CATEGORY] ?: true,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                favoriteCatalogIds = prefs[Keys.FAVORITE_CATALOG_IDS] ?: emptySet()
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
    }

    override suspend fun setDynamicColorsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLORS] = enabled }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = language.storageKey }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setGroupByCategory(enabled: Boolean) {
        dataStore.edit { it[Keys.GROUP_BY_CATEGORY] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    override suspend fun toggleFavoriteCatalogId(productId: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_CATALOG_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_CATALOG_IDS] = if (current.contains(productId)) {
                current - productId
            } else {
                current + productId
            }
        }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors_enabled")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GROUP_BY_CATEGORY = booleanPreferencesKey("group_by_category")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val FAVORITE_CATALOG_IDS = stringSetPreferencesKey("favorite_catalog_ids")
    }
}
