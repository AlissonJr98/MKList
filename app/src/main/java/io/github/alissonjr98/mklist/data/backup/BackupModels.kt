package io.github.alissonjr98.mklist.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val lists: List<BackupListDto> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupListDto(
    val name: String,
    val isArchived: Boolean = false,
    val budgetCents: Long? = null,
    val supermarketName: String? = null,
    val shoppingDateEpochMs: Long? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val items: List<BackupItemDto> = emptyList()
)

@Serializable
data class BackupItemDto(
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "UNIT",
    val category: String = "OTHER",
    val estimatedPriceCents: Long? = null,
    val note: String = "",
    val isChecked: Boolean = false
)
