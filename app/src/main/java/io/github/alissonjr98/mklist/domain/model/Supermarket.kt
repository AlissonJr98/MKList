package io.github.alissonjr98.mklist.domain.model

data class Supermarket(
    val id: Long = 0L,
    val normalizedName: String,
    val displayName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String = "",
    val usageCount: Int = 1,
    val lastUsedEpochMs: Long = 0L
)

data class NearbySupermarket(
    val name: String,
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Int? = null,
    val isFromLocalHistory: Boolean = false
)
