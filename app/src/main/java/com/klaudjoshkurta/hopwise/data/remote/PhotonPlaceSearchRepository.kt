package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.repository.PlaceSearchRepository
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Zero-API-key geocoding & place search backed by Komoot's Photon API (`photon.komoot.io`).
 * Sends a descriptive `User-Agent` header and optional location bias (`lat`, `lon`).
 */
class PhotonPlaceSearchRepository @Inject constructor() : PlaceSearchRepository {

    override suspend fun search(query: String, bias: GeoPoint?): DataResult<List<PlaceSearchResult>> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
            val urlBuilder = StringBuilder("$PHOTON_ENDPOINT?q=$encoded&limit=$MAX_RESULTS")
            if (bias != null) {
                urlBuilder.append("&lat=").append(bias.latitude)
                urlBuilder.append("&lon=").append(bias.longitude)
            }
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(urlBuilder.toString()).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MILLIS
                    readTimeout = TIMEOUT_MILLIS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }
                val code = connection.responseCode
                if (code == 429) return@withContext DataResult.Failure(DataError.RateLimited)
                if (code !in 200..299) return@withContext DataResult.Failure(DataError.Http(code))
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                DataResult.Success(parsePhotonResponse(body))
            } catch (e: CancellationException) {
                throw e
            } catch (_: SerializationException) {
                DataResult.Failure(DataError.Parse)
            } catch (_: IOException) {
                DataResult.Failure(DataError.Network)
            } catch (e: Exception) {
                DataResult.Failure(DataError.Unknown(e.message))
            } finally {
                connection?.disconnect()
            }
        }

    private companion object {
        const val PHOTON_ENDPOINT = "https://photon.komoot.io/api/"
        const val USER_AGENT = "HopwiseAndroid/1.0"
        const val MAX_RESULTS = 8
        const val TIMEOUT_MILLIS = 6_000
    }
}

private val photonJson = Json { ignoreUnknownKeys = true }

@Serializable
internal data class PhotonResponse(
    val features: List<PhotonFeature> = emptyList(),
)

@Serializable
internal data class PhotonFeature(
    val geometry: PhotonGeometry? = null,
    val properties: PhotonProperties? = null,
)

@Serializable
internal data class PhotonGeometry(
    val coordinates: List<Double> = emptyList(),
)

@Serializable
internal data class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val district: String? = null,
    val locality: String? = null,
    val city: String? = null,
    val county: String? = null,
    val state: String? = null,
    val country: String? = null,
)

/** Parses Photon GeoJSON into domain [PlaceSearchResult]s (note GeoJSON coordinate order is [lon, lat]). */
internal fun parsePhotonResponse(rawJson: String): List<PlaceSearchResult> {
    val parsed = photonJson.decodeFromString<PhotonResponse>(rawJson)
    val seen = HashSet<String>()
    return parsed.features.mapNotNull { feature ->
        val coords = feature.geometry?.coordinates ?: return@mapNotNull null
        if (coords.size < 2) return@mapNotNull null
        val lon = coords[0]
        val lat = coords[1]
        if (!lat.isFinite() || !lon.isFinite()) return@mapNotNull null

        val props = feature.properties ?: return@mapNotNull null
        val streetLine = listOfNotNull(
            props.street?.trim()?.takeIf { it.isNotEmpty() },
            props.housenumber?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" ").ifBlank { null }

        val name = props.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: streetLine
            ?: props.city?.trim()?.takeIf { it.isNotEmpty() }
            ?: props.locality?.trim()?.takeIf { it.isNotEmpty() }
            ?: return@mapNotNull null

        val subtitle = listOfNotNull(
            streetLine?.takeIf { !it.equals(name, ignoreCase = true) },
            props.district?.trim()?.takeIf { it.isNotEmpty() && !it.equals(name, ignoreCase = true) },
            props.city?.trim()?.takeIf { it.isNotEmpty() && !it.equals(name, ignoreCase = true) },
            props.locality?.trim()?.takeIf { it.isNotEmpty() && !it.equals(name, ignoreCase = true) },
            props.country?.trim()?.takeIf { it.isNotEmpty() && !it.equals(name, ignoreCase = true) },
        ).distinctBy { it.lowercase() }.joinToString(", ")

        val dedupeKey = "${name.lowercase()}|${subtitle.lowercase()}|${"%.4f".format(java.util.Locale.ROOT, lat)}|${"%.4f".format(java.util.Locale.ROOT, lon)}"
        if (!seen.add(dedupeKey)) return@mapNotNull null

        PlaceSearchResult(
            name = name,
            subtitle = subtitle,
            latitude = lat,
            longitude = lon,
        )
    }
}
