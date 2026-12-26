package com.fuelcompare.data.backup

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun sampleData() = BackupData(
        vehicles = listOf(
            BackupVehicle(
                name = "Coche",
                brand = "Seat",
                model = "Ibiza",
                year = 2020,
                engine = "1.0 TSI",
                notes = "Notas",
                isFavorite = true,
                fuels = listOf(
                    BackupFuel(
                        name = "95",
                        type = FuelType.GASOLINE_95,
                        referenceConsumption = 6.2,
                        manualConsumption = 6.5,
                        calculatedConsumption = 6.4,
                        activeSource = ConsumptionSource.MANUAL,
                        tankCapacityLiters = 40.0,
                        referenceMin = 5.8,
                        referenceMax = 6.8,
                        referenceUsers = 12,
                        refuels = listOf(
                            BackupRefuel(
                                date = 1000L,
                                liters = 30.5,
                                amountEuros = 45.2,
                                kilometers = 480.0,
                                notes = "Depósito"
                            )
                        )
                    )
                )
            )
        ),
        stations = listOf(
            BackupStation(
                name = "Estación",
                brand = "Repsol",
                latitude = 40.4,
                longitude = -3.7,
                osmId = 123L,
                ministryId = "MIN-1",
                verified = true,
                isFavorite = true,
                address = "Calle",
                town = "Madrid",
                province = "Madrid",
                lastSyncedAt = 2000L
            )
        ),
        favoriteRoutes = listOf(
            BackupRoute(
                name = "Madrid → Toledo",
                originText = "Madrid",
                originLat = 40.4168,
                originLon = -3.7038,
                destinationText = "Toledo",
                destinationLat = 39.8628,
                destinationLon = -4.0273,
                waypointText = "Aranjuez",
                waypointLat = 40.0311,
                waypointLon = -3.6025,
                corridorMeters = 5000,
                selectedVehicleIndex = 0,
                createdAt = 3000L
            )
        ),
        discounts = listOf(
            BackupDiscount(
                scope = DiscountScope.BRAND,
                brand = "Repsol",
                label = "Marca",
                linearPerLiter = 0.05,
                percent = 0.02,
                active = true
            ),
            BackupDiscount(
                scope = DiscountScope.STATION,
                stationIndex = 0,
                label = "Estación",
                linearPerLiter = 0.03,
                percent = 0.0,
                active = false
            )
        ),
        settings = BackupSettings(radiusKm = 20, corridorMeters = 5000)
    )

    @Test
    fun `codifica y decodifica todos los datos sin perder campos`() {
        val data = sampleData()

        val json = BackupCodec.encode(data, "2026-12-26T00:00:00Z")

        assertTrue(json.contains("\"format\""))
        assertTrue(json.contains("fuelcompare-backup"))
        assertTrue(json.contains("\"version\""))
        assertTrue(json.contains("\"favorite_routes\""))
        val decoded = BackupCodec.decode(json)
        assertTrue(decoded is BackupDecodeResult.Success)
        assertEquals(data, (decoded as BackupDecodeResult.Success).data)
    }

    @Test
    fun `acepta copia minima sin secciones opcionales`() {
        val json = """{"format":"fuelcompare-backup","version":1,"data":{}}"""

        val decoded = BackupCodec.decode(json)

        assertEquals(
            BackupDecodeResult.Success(BackupData()),
            decoded
        )
    }

    @Test
    fun `rechaza archivo vacio o json invalido con mensaje claro`() {
        val empty = BackupCodec.decode("  ")
        assertTrue(empty is BackupDecodeResult.Error)
        assertTrue((empty as BackupDecodeResult.Error).message.contains("vacío"))

        val invalid = BackupCodec.decode("{no es json")
        assertTrue(invalid is BackupDecodeResult.Error)
        assertTrue((invalid as BackupDecodeResult.Error).message.contains("JSON válido"))
    }

    @Test
    fun `rechaza formato ajeno y version no soportada`() {
        val foreign = BackupCodec.decode("""{"format":"otra-app","version":1,"data":{}}""")
        assertTrue(foreign is BackupDecodeResult.Error)
        assertTrue((foreign as BackupDecodeResult.Error).message.contains("no es una copia de FuelCompare"))

        val future = BackupCodec.decode("""{"format":"fuelcompare-backup","version":2,"data":{}}""")
        assertTrue(future is BackupDecodeResult.Error)
        val message = (future as BackupDecodeResult.Error).message
        assertTrue(message.contains("Versión de copia no soportada: 2"))
        assertTrue(message.contains("versión 1"))
    }

    @Test
    fun `rechaza copia sin datos`() {
        val result = BackupCodec.decode("""{"format":"fuelcompare-backup","version":1}""")
        assertTrue(result is BackupDecodeResult.Error)
        assertTrue((result as BackupDecodeResult.Error).message.contains("no contiene datos"))
    }

    @Test
    fun `valida enums y referencias de vehiculos y estaciones`() {
        val json = """
            {
              "format": "fuelcompare-backup",
              "version": 1,
              "data": {
                "vehicles": [
                  {
                    "name": "Coche",
                    "fuels": [{"name": "95", "type": "NO_EXISTE"}]
                  }
                ],
                "favorite_routes": [
                  {
                    "origin_text": "A",
                    "destination_text": "B",
                    "selected_vehicle_index": 5
                  }
                ],
                "discounts": [
                  {"scope": "STATION", "station_index": 3}
                ]
              }
            }
        """.trimIndent()

        val result = BackupCodec.decode(json)

        assertTrue(result is BackupDecodeResult.Error)
        val message = (result as BackupDecodeResult.Error).message
        assertTrue(message.contains("tipo de combustible no válido"))
        assertTrue(message.contains("el vehículo asociado no existe"))
        assertTrue(message.contains("la estación referenciada no existe"))
    }

    @Test
    fun `valida coordenadas ajustes y datos numericos`() {
        val json = """
            {
              "format": "fuelcompare-backup",
              "version": 1,
              "data": {
                "vehicles": [
                  {
                    "name": "Coche",
                    "is_favorite": true,
                    "fuels": [{
                      "name": "95",
                      "type": "GASOLINE_95",
                      "manual_consumption": -1,
                      "refuels": [{"date": 1, "liters": 0, "kilometers": -2}]
                    }]
                  },
                  {"name": "Otro", "is_favorite": true}
                ],
                "stations": [
                  {"name": "Estación", "latitude": 91, "longitude": -3}
                ],
                "settings": {"radius_km": 7, "corridor_meters": 3000}
              }
            }
        """.trimIndent()

        val result = BackupCodec.decode(json)

        assertTrue(result is BackupDecodeResult.Error)
        val message = (result as BackupDecodeResult.Error).message
        assertTrue(message.contains("más de un vehículo favorito"))
        assertTrue(message.contains("consumo manual no válido"))
        assertTrue(message.contains("los litros deben ser mayores que 0"))
        assertTrue(message.contains("latitud no válida"))
        assertTrue(message.contains("radio no válido"))
        assertTrue(message.contains("corredor no válido"))
    }
}
