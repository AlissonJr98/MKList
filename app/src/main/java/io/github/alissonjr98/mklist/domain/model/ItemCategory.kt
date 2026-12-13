package io.github.alissonjr98.mklist.domain.model

enum class ItemCategory(
    val storageKey: String,
    val defaultAisleOrder: Int
) {
    PRODUCE("PRODUCE", 0),
    BAKERY("BAKERY", 1),
    BUTCHER("BUTCHER", 2),
    DAIRY("DAIRY", 3),
    BEVERAGES("BEVERAGES", 4),
    GROCERY("GROCERY", 5),
    FROZEN("FROZEN", 6),
    CLEANING("CLEANING", 7),
    HYGIENE("HYGIENE", 8),
    PET("PET", 9),
    OTHER("OTHER", 10);

    companion object {
        fun fromStorageKey(key: String?): ItemCategory =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: OTHER
    }
}
