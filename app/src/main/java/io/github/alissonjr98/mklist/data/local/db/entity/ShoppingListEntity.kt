package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shopping_lists",
    indices = [
        Index(value = ["is_archived"]),
        Index(value = ["updated_at_epoch_ms"])
    ]
)
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,

    @ColumnInfo(name = "budget_cents")
    val budgetCents: Long? = null,

    @ColumnInfo(name = "discount_cents")
    val discountCents: Long = 0L,

    @ColumnInfo(name = "supermarket_name")
    val supermarketName: String? = null,

    @ColumnInfo(name = "shopping_date_epoch_ms")
    val shoppingDateEpochMs: Long? = null,

    @ColumnInfo(name = "cloud_id")
    val cloudId: String? = null,

    @ColumnInfo(name = "invite_code")
    val inviteCode: String? = null,

    @ColumnInfo(name = "is_shared")
    val isShared: Boolean = false,

    @ColumnInfo(name = "members_summary")
    val membersSummary: String = "",

    @ColumnInfo(name = "reminder_at_epoch_ms")
    val reminderAtEpochMs: Long? = null,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,

    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
