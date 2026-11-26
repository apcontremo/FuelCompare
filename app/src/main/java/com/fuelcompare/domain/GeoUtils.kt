package com.fuelcompare.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Caja geográfica (bounding box) para prefiltar estaciones antes de calcular distancias. */
data class GeoBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    fun contains(latitude: Double, longitude: Double): Boolean =
        latitude in minLat..maxLat && longitude in minLon..maxLon

    companion object {
        private const val METERS_PER_DEGREE = 111_320.0

        /** Caja que cubre un radio alrededor de un punto. */
        fun around(latitude: Double, longitude: Double, radiusMeters: Int): GeoBox {
            val latDelta = radiusMeters / METERS_PER_DEGREE
            val lonScale = cos(Math.toRadians(latitude)).coerceAtLeast(0.05)
            val lonDelta = radiusMeters / (METERS_PER_DEGREE * lonScale)
            return GeoBox(
                minLat = latitude - latDelta,
                maxLat = latitude + latDelta,
                minLon = longitude - lonDelta,
                maxLon = longitude + lonDelta
            )
        }

        /** Caja que contiene una polilínea con un margen en metros. */
        fun of(points: List<Pair<Double, Double>>, marginMeters: Int): GeoBox? {
            if (points.isEmpty()) return null
            var minLat = points.first().first
            var maxLat = minLat
            var minLon = points.first().second
            var maxLon = minLon
            for ((lat, lon) in points) {
                if (lat < minLat) minLat = lat
                if (lat > maxLat) maxLat = lat
                if (lon < minLon) minLon = lon
                if (lon > maxLon) maxLon = lon
            }
            val sw = around(minLat, minLon, marginMeters)
            val ne = around(maxLat, maxLon, marginMeters)
            return GeoBox(sw.minLat, ne.maxLat, sw.minLon, ne.maxLon)
        }
    }
}

/** Utilidades geográficas para proximidad y corredores de ruta. */
object GeoUtils {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Distancia mínima de un punto a una polilínea (ruta), en metros.
     * Permite filtrar gasolineras dentro de un corredor sin backend.
     */
    fun distanceToPolylineMeters(
        lat: Double,
        lon: Double,
        polyline: List<Pair<Double, Double>>
    ): Double {
        if (polyline.isEmpty()) return Double.MAX_VALUE
        if (polyline.size == 1) {
            return distanceMeters(lat, lon, polyline[0].first, polyline[0].second)
        }
        var min = Double.MAX_VALUE
        for (i in 0 until polyline.size - 1) {
            val d = distanceToSegmentMeters(lat, lon, polyline[i], polyline[i + 1])
            if (d < min) min = d
        }
        return min
    }

    /**
     * Distancia punto-segmento usando proyección equirectangular local.
     * Suficientemente precisa para corredores de pocos km.
     */
    fun distanceToSegmentMeters(
        lat: Double,
        lon: Double,
        a: Pair<Double, Double>,
        b: Pair<Double, Double>
    ): Double {
        val refLat = Math.toRadians((a.first + b.first + lat) / 3.0)
        fun x(lonDeg: Double) = Math.toRadians(lonDeg) * cos(refLat) * EARTH_RADIUS_M
        fun y(latDeg: Double) = Math.toRadians(latDeg) * EARTH_RADIUS_M

        val ax = x(a.second); val ay = y(a.first)
        val bx = x(b.second); val by = y(b.first)
        val px = x(lon); val py = y(lat)

        val dx = bx - ax; val dy = by - ay
        val lenSq = dx * dx + dy * dy
        val t = if (lenSq == 0.0) 0.0 else
            (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0.0, 1.0)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return sqrt((px - projX) * (px - projX) + (py - projY) * (py - projY))
    }
}
