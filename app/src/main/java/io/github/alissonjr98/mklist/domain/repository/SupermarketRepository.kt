package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.NearbySupermarket
import io.github.alissonjr98.mklist.domain.model.Supermarket
import kotlinx.coroutines.flow.Flow

sealed interface NearbySupermarketResult {
    data class Success(val supermarkets: List<NearbySupermarket>) : NearbySupermarketResult
    data object PermissionDenied : NearbySupermarketResult
    data object LocationDisabled : NearbySupermarketResult
    data object NoResults : NearbySupermarketResult
    data object NetworkError : NearbySupermarketResult
}

interface SupermarketRepository {
    fun observeRecentSupermarkets(limit: Int = 20): Flow<List<Supermarket>>
    suspend fun recordSupermarketUsage(
        name: String,
        latitude: Double? = null,
        longitude: Double? = null,
        address: String = ""
    )
    suspend fun findNearbySupermarkets(): NearbySupermarketResult

    companion object {
        val POPULAR_BRAZIL_SUPERMARKETS: List<String> = listOf(
            "Atacadão",
            "Assaí Atacadista",
            "Carrefour",
            "Pão de Açúcar",
            "Extra",
            "Dia",
            "Guanabara",
            "Savegnago",
            "Sonda",
            "Mercado do Bairro"
        )
    }
}
