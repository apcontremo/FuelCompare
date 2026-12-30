package com.fuelcompare.data.cache

import com.fuelcompare.data.remote.ValhallaAutoOptions
import com.fuelcompare.data.remote.ValhallaCostingOptions
import com.fuelcompare.data.remote.ValhallaLocation
import com.fuelcompare.data.remote.ValhallaRequest
import com.fuelcompare.domain.GeoBox
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CachePolicyTest {
    private val zone = ZoneId.of("Europe/Madrid")

    private fun at(hour: Int, minute: Int, day: Int = 22): Long =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun freshWithinSameDayAndUnderTwoHours() {
        assertTrue(CachePolicy.isFresh(at(10, 0), at(10, 59), zone))
        assertTrue(CachePolicy.isFresh(at(10, 0), at(11, 59), zone))
    }

    @Test
    fun expiredAtTwoHours() {
        assertFalse(CachePolicy.isFresh(at(10, 0), at(12, 0), zone))
    }

    @Test
    fun expiredAfterTwoHours() {
        assertFalse(CachePolicy.isFresh(at(10, 0), at(12, 1), zone))
    }

    @Test
    fun expiredWhenCrossingMidnightEvenUnderTwoHours() {
        assertFalse(CachePolicy.isFresh(at(23, 30), at(0, 10, day = 23), zone))
        assertFalse(CachePolicy.isFresh(at(22, 30), at(0, 10, day = 23), zone))
    }

    @Test
    fun freshJustBeforeMidnight() {
        assertTrue(CachePolicy.isFresh(at(23, 0), at(23, 59), zone))
    }

    @Test
    fun expiredIfTimestampIsInTheFuture() {
        assertFalse(CachePolicy.isFresh(at(12, 0), at(11, 59), zone))
    }

    @Test
    fun nearbyBoxKeyInvalidatesOnLocationOrRadiusChange() {
        val box = GeoBox.around(42.43, -8.64, 10_000)
        val same = GeoBox.around(42.43, -8.64, 10_000)
        val otherLocation = GeoBox.around(42.5, -8.64, 10_000)
        val otherRadius = GeoBox.around(42.43, -8.64, 20_000)

        assertEquals(CacheKeys.stationsInBox(box), CacheKeys.stationsInBox(same))
        assertNotEquals(CacheKeys.stationsInBox(box), CacheKeys.stationsInBox(otherLocation))
        assertNotEquals(CacheKeys.stationsInBox(box), CacheKeys.stationsInBox(otherRadius))
    }

    @Test
    fun routeKeyInvalidatesOnRouteOrTollsChange() {
        val base = ValhallaRequest(
            locations = listOf(
                ValhallaLocation(42.43, -8.64),
                ValhallaLocation(42.88, -8.54)
            )
        )
        val same = base.copy()
        val otherDestination = base.copy(
            locations = listOf(
                ValhallaLocation(42.43, -8.64),
                ValhallaLocation(43.36, -8.41)
            )
        )
        val avoidTolls = base.copy(
            costing_options = ValhallaCostingOptions(ValhallaAutoOptions(avoid_tolls = true))
        )
        val waypoint = base.copy(
            locations = listOf(
                ValhallaLocation(42.43, -8.64),
                ValhallaLocation(42.60, -8.60),
                ValhallaLocation(42.88, -8.54)
            )
        )

        assertEquals(CacheKeys.route(base), CacheKeys.route(same))
        assertNotEquals(CacheKeys.route(base), CacheKeys.route(otherDestination))
        assertNotEquals(CacheKeys.route(base), CacheKeys.route(avoidTolls))
        assertNotEquals(CacheKeys.route(base), CacheKeys.route(waypoint))
    }

    @Test
    fun distanceKeyInvalidatesOnOriginOrDestinationChange() {
        val base = CacheKeys.routeDistance(42.43, -8.64, 42.44, -8.63)
        assertNotEquals(base, CacheKeys.routeDistance(42.45, -8.64, 42.44, -8.63))
        assertNotEquals(base, CacheKeys.routeDistance(42.43, -8.64, 42.50, -8.63))
    }
}
