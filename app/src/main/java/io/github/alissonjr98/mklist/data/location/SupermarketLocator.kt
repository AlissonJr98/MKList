package io.github.alissonjr98.mklist.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alissonjr98.mklist.domain.model.NearbySupermarket
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class Coordinates(
    val latitude: Double,
    val longitude: Double
)

@Singleton
class SupermarketLocator @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    suspend fun getCurrentCoordinates(): Coordinates? = withContext(Dispatchers.Main) {
        if (!hasLocationPermission()) return@withContext null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val provider = selectBestProvider(manager) ?: return@withContext null

        val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                try {
                    if (!hasLocationPermission()) {
                        if (cont.isActive) cont.resume(null)
                        return@suspendCancellableCoroutine
                    }
                    LocationManagerCompat.getCurrentLocation(
                        manager,
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                } catch (_: SecurityException) {
                    if (cont.isActive) cont.resume(null)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

        val resolved = fresh ?: getBestLastKnownLocation(manager)
        resolved?.let { Coordinates(latitude = it.latitude, longitude = it.longitude) }
    }

    private fun selectBestProvider(manager: LocationManager): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            manager.allProviders.contains(LocationManager.FUSED_PROVIDER)
        ) {
            return LocationManager.FUSED_PROVIDER
        }
        return when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            manager.allProviders.contains(LocationManager.PASSIVE_PROVIDER) -> LocationManager.PASSIVE_PROVIDER
            else -> null
        }
    }

    private fun getBestLastKnownLocation(manager: LocationManager): Location? {
        if (!hasLocationPermission()) return null
        val candidates = manager.getProviders(true).mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: Throwable) {
                null
            }
        }
        return candidates.maxByOrNull { it.time }
    }

    /**
     * Consulta gratuita e sem chave de API no OpenStreetMap (Overpass API) por mercados
     * num raio de 1,5 km.
     */
    suspend fun queryOverpassSupermarkets(coords: Coordinates): Result<List<NearbySupermarket>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = buildString {
                    append("[out:json][timeout:10];")
                    append("(")
                    append("""nwr["shop"~"supermarket|wholesale|hypermarket|convenience"](around:1500,${coords.latitude},${coords.longitude});""")
                    append(");")
                    append("out center tags 25;")
                }

                val request = Request.Builder()
                    .url(OVERPASS_URL)
                    .header("User-Agent", "MKList-Android/1.2 (https://github.com/AlissonJr98/MKList)")
                    .post("data=${java.net.URLEncoder.encode(query, "UTF-8")}".toRequestBody(FORM_MEDIA_TYPE))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body.string()
                    parseOverpassJson(body, coords)
                }
            }
        }

    internal fun parseOverpassJson(rawJson: String, origin: Coordinates): List<NearbySupermarket> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val elements = root["elements"]?.jsonArray ?: return emptyList()

        val dedup = LinkedHashMap<String, NearbySupermarket>()
        for (element in elements) {
            val obj = element.jsonObject
            val tags = obj["tags"]?.jsonObject ?: continue
            val name = tags["name"]?.jsonPrimitive?.content?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: tags["brand"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
                ?: continue

            val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull
                ?: obj["center"]?.jsonObject?.get("lat")?.jsonPrimitive?.doubleOrNull
            val lon = obj["lon"]?.jsonPrimitive?.doubleOrNull
                ?: obj["center"]?.jsonObject?.get("lon")?.jsonPrimitive?.doubleOrNull

            val distance = if (lat != null && lon != null) {
                haversineMeters(origin.latitude, origin.longitude, lat, lon)
            } else {
                null
            }

            val street = tags["addr:street"]?.jsonPrimitive?.content?.trim().orEmpty()
            val number = tags["addr:housenumber"]?.jsonPrimitive?.content?.trim().orEmpty()
            val suburb = tags["addr:suburb"]?.jsonPrimitive?.content?.trim().orEmpty()
            val address = listOfNotNull(
                street.takeIf { it.isNotEmpty() }?.let { s ->
                    if (number.isNotEmpty()) "$s, $number" else s
                },
                suburb.takeIf { it.isNotEmpty() }
            ).joinToString(" - ")

            val normalized = TextNormalizer.normalizeItemName(name)
            val candidate = NearbySupermarket(
                name = name,
                address = address,
                latitude = lat,
                longitude = lon,
                distanceMeters = distance,
                isFromLocalHistory = false
            )
            val existing = dedup[normalized]
            if (existing == null || (distance != null && (existing.distanceMeters == null || distance < existing.distanceMeters))) {
                dedup[normalized] = candidate
            }
        }

        return dedup.values.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }

    companion object {
        private const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"
        private const val LOCATION_TIMEOUT_MS = 8_000L
        private val FORM_MEDIA_TYPE = "application/x-www-form-urlencoded".toMediaType()
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return (EARTH_RADIUS_METERS * c).roundToInt()
        }
    }
}
