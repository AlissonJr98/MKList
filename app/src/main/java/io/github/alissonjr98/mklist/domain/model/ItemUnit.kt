package io.github.alissonjr98.mklist.domain.model

enum class ItemUnit(val storageKey: String) {
    UNIT("UNIT"),
    KG("KG"),
    GRAM("GRAM"),
    LITER("LITER"),
    ML("ML"),
    PACK("PACK"),
    BOX("BOX");

    companion object {
        fun fromStorageKey(key: String?): ItemUnit =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: UNIT
    }
}
