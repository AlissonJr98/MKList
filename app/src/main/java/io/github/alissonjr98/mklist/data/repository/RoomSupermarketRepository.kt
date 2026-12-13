package io.github.alissonjr98.mklist.data.repository

import io.github.alissonjr98.mklist.data.local.db.dao.SupermarketDao
import io.github.alissonjr98.mklist.data.local.db.entity.SupermarketEntity
import io.github.alissonjr98.mklist.data.local.mapper.toDomain
import io.github.alissonjr98.mklist.data.location.SupermarketLocator
import io.github.alissonjr98.mklist.domain.model.NearbySupermarket
import io.github.alissonjr98.mklist.domain.model.Supermarket
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.repository.NearbySupermarketResult
import io.github.alissonjr98.mklist.domain.repository.SupermarketRepository
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSupermarketRepository @Inject constructor(
    private val supermarketDao: SupermarketDao,
    private val locator: SupermarketLocator,
    private val timeProvider: TimeProvider
) : SupermarketRepository {

    override fun observeRecentSupermarkets(limit: Int): Flow<List<Supermarket>> =
        supermarketDao.observeRecent(limit.coerceIn(1, 50)).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun recordSupermarketUsage(
        name: String,
        latitude: Double?,
        longitude: Double?,
        address: String
    ) {
        val clean = name.trim()
        val normalized = TextNormalizer.normalizeItemName(clean)
        if (normalized.isEmpty()) return

        val now = timeProvider.nowEpochMs()
        val existing = supermarketDao.getByNormalizedName(normalized)
        if (existing == null) {
            supermarketDao.insert(
                SupermarketEntity(
                    normalizedName = normalized,
                    displayName = clean,
                    latitude = latitude,
                    longitude = longitude,
                    address = address.trim(),
                    usageCount = 1,
                    lastUsedEpochMs = now
                )
            )
        } else {
            supermarketDao.update(
                existing.copy(
                    displayName = clean,
                    latitude = latitude ?: existing.latitude,
                    longitude = longitude ?: existing.longitude,
                    address = address.trim().ifEmpty { existing.address },
                    usageCount = existing.usageCount + 1,
                    lastUsedEpochMs = now
                )
            )
        }
    }

    override suspend fun findNearbySupermarkets(): NearbySupermarketResult {
        if (!locator.hasLocationPermission()) {
            return NearbySupermarketResult.PermissionDenied
        }
        if (!locator.isLocationEnabled()) {
            return NearbySupermarketResult.LocationDisabled
        }

        val coords = locator.getCurrentCoordinates()
            ?: return NearbySupermarketResult.LocationDisabled

        // 1) Primeiro checa mercados ja visitados com coordenadas salvas (funciona ate sem internet!)
        val localMatches = supermarketDao.getAllWithCoordinates()
            .mapNotNull { entity ->
                val lat = entity.latitude ?: return@mapNotNull null
                val lon = entity.longitude ?: return@mapNotNull null
                val distance = SupermarketLocator.haversineMeters(coords.latitude, coords.longitude, lat, lon)
                if (distance <= LOCAL_MATCH_RADIUS_METERS) {
                    NearbySupermarket(
                        name = entity.displayName,
                        address = entity.address,
                        latitude = lat,
                        longitude = lon,
                        distanceMeters = distance,
                        isFromLocalHistory = true
                    )
                } else {
                    null
                }
            }

        // 2) Consulta OpenStreetMap (Overpass) para encontrar mercados reais ao redor
        val remoteResult = locator.queryOverpassSupermarkets(coords)
        val combined = LinkedHashMap<String, NearbySupermarket>()
        for (item in localMatches) {
            combined[TextNormalizer.normalizeItemName(item.name)] = item
        }
        val remoteMarkets = remoteResult.getOrNull().orEmpty()
        for (item in remoteMarkets) {
            val key = TextNormalizer.normalizeItemName(item.name)
            if (!combined.containsKey(key)) {
                combined[key] = item
            }
        }

        val sorted = combined.values.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
        return when {
            sorted.isNotEmpty() -> NearbySupermarketResult.Success(sorted)
            remoteResult.isFailure -> NearbySupermarketResult.NetworkError
            else -> NearbySupermarketResult.NoResults
        }
    }

    companion object {
        private const val LOCAL_MATCH_RADIUS_METERS = 500
    }
}
