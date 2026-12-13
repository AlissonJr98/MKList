package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColorsEnabled(enabled: Boolean)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setGroupByCategory(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun toggleFavoriteCatalogId(productId: String)
}
