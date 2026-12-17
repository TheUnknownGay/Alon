package re.alon.sorties.domain.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    const val REUNION_CENTER_LAT = -21.1151
    const val REUNION_CENTER_LNG = 55.5364

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatDistanceKm(km: Double): String {
        return if (km < 1.0) {
            "${(km * 1000).toInt()} m"
        } else {
            "${"%.1f".format(km)} km"
        }
    }

    fun findDestinationSuggestion(query: String): ReunionCommune? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null
        return ReunionCommune.entries.firstOrNull {
            it.displayName.contains(trimmed, ignoreCase = true) ||
                it.sector.contains(trimmed, ignoreCase = true)
        }
    }
}
