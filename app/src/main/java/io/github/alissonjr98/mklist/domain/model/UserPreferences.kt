package io.github.alissonjr98.mklist.domain.model

enum class ThemeMode(val storageKey: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromStorageKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppLanguage(val storageKey: String, val languageTag: String?) {
    SYSTEM("SYSTEM", null),
    PORTUGUESE("PT", "pt"),
    ENGLISH("EN", "en");

    companion object {
        fun fromStorageKey(key: String?): AppLanguage =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorsEnabled: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val groupByCategory: Boolean = true,
    val keepScreenOn: Boolean = false,
    val favoriteCatalogIds: Set<String> = emptySet()
)
