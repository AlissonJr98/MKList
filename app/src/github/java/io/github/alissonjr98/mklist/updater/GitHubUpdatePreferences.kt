package io.github.alissonjr98.mklist.updater

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.githubUpdateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "github_update_preferences"
)

@Singleton
class GitHubUpdatePreferences @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val dataStore = context.githubUpdateDataStore

    val wifiOnlyFlow: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.WIFI_ONLY] ?: true }

    suspend fun getLastCheckEpochMs(): Long = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .first()[Keys.LAST_CHECK_MS] ?: 0L

    suspend fun setLastCheckEpochMs(epochMs: Long) {
        dataStore.edit { it[Keys.LAST_CHECK_MS] = epochMs }
    }

    suspend fun getIgnoredTag(): String? = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .first()[Keys.IGNORED_TAG]

    suspend fun setIgnoredTag(tag: String) {
        dataStore.edit { it[Keys.IGNORED_TAG] = tag }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    private object Keys {
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val LAST_CHECK_MS = longPreferencesKey("last_check_epoch_ms")
        val IGNORED_TAG = stringPreferencesKey("ignored_tag")
    }
}
