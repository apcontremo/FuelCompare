package com.fuelcompare.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.repository.StationRepository
import com.fuelcompare.domain.CostOption
import com.fuelcompare.domain.Recommendation
import com.fuelcompare.domain.PricingEngine
import com.fuelcompare.domain.RecommendationEngine
import com.fuelcompare.ui.labelEs
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Modo de selección de vehículo para la pantalla principal. */
sealed class VehicleSelection {
    object AllVehicles : VehicleSelection()   // "Mis coches" → todos los coches y sus combustibles
    object AllPrices : VehicleSelection()     // "Todos" → todas las estaciones y precios sin filtrar
    data class Single(val vehicleId: Long) : VehicleSelection() // un coche concreto
}

/** Fila de opción de combustible lista para pintar en «Hoy». */
data class HomeFuelOption(
    val stationId: Long?,
    val stationName: String,
    val stationBrand: String?,
    val stationAddress: String?,
    val distanceMeters: Double?,
    val vehicleId: Long?,
    val vehicleName: String?,
    val fuelName: String,
    val fuelTypeLabel: String,
    val pricePerLiter: Double,
    val effectivePricePerLiter: Double,
    val costPerKm: Double?,
    val isBest: Boolean = false
)

/** Fila de gasolinera con sus opciones de combustible. */
data class HomeStationRow(
    val station: Station,
    val distanceMeters: Double,
    val options: List<HomeFuelOption>
)

data class HomeUiState(
    val loading: Boolean = false,
    val status: String? = null,
    val vehicleSelection: VehicleSelection = VehicleSelection.AllVehicles,
    val vehicles: List<Vehicle> = emptyList(),
    val stationCount: Int = 0,
    val nearby: List<HomeStationRow> = emptyList(),
    val showFavoritesOnly: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val fuelRepository: FuelRepository,
    private val stationRepository: StationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private data class Snapshot(
        val vehicles: List<Vehicle>,
        val fuels: List<Fuel>,
        val stations: List<Station>,
        val prices: List<StationPrice>,
        val discounts: List<Discount>
    )

    init { refresh() }

    /** Cambia el modo de selección de vehículo y recalcula. */
    fun setVehicleSelection(selection: VehicleSelection) {
        if (_state.value.vehicleSelection == selection) return
        _state.value = _state.value.copy(vehicleSelection = selection)
        viewModelScope.launch {
            recomputeFromSnapshot()
        }
    }

    /** Carga los datos locales y recalcula la recomendación. */
    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, status = "Cargando datos…", error = null)
            try {
                recomputeFromSnapshot()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    status = null,
                    error = friendlyError(e)
                )
            }
        }
    }

    /**
     * Descarga las gasolineras del Ministerio en el radio indicado y recalcula
     * el coste por km con los vehículos/combustibles seleccionados.
     */
    fun searchNearby(latitude: Double, longitude: Double, radiusKm: Int) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                status = "Descargando precios del Ministerio…",
                error = null
            )
            try {
                val results = withContext(Dispatchers.IO) {
                    stationRepository.nearby(latitude, longitude, radiusKm * 1000)
                }
                _state.value = _state.value.copy(status = "Calculando coste por km…")

                val snapshot = loadSnapshot()
                val stations = results.map { it.station }
                val distancesKm = results.associate {
                    it.station.id to it.distanceMeters / 1000.0
                }
                val options = buildFuelOptions(snapshot, stations, distancesKm)

                // Construir filas de estación a partir de los resultados (con distancia real)
                val rows = results.map { result ->
                    val station = result.station
                    val stationOptions = options
                        .filter { it.stationId == station.id }
                        .sortedBy { it.costPerKm ?: Double.MAX_VALUE }
                    HomeStationRow(
                        station = station,
                        distanceMeters = result.distanceMeters,
                        options = stationOptions
                    )
                }.sortedBy { it.distanceMeters }

                _state.value = HomeUiState(
                    loading = false,
                    status = null,
                    vehicleSelection = _state.value.vehicleSelection,
                    vehicles = snapshot.vehicles,
                    stationCount = results.size,
                    nearby = rows,
                    message = messageFor(
                        vehicleCount = snapshot.vehicles.size,
                        stationCount = results.size,
                        options = options
                    )
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    status = null,
                    error = friendlyError(e)
                )
            }
        }
    }

    private suspend fun recomputeFromSnapshot() {
        val snapshot = withContext(Dispatchers.Default) { loadSnapshot() }
        val nearby = _state.value.nearby
        val stations = nearby.map { it.station }
        val distancesKm = nearby.associate { it.station.id to it.distanceMeters / 1000.0 }
        val options = buildFuelOptions(snapshot, stations, distancesKm)

        // Reconstruir filas con las opciones actualizadas
        val rows = nearby.map { row ->
            val stationOptions = options
                .filter { it.stationId == row.station.id }
                .sortedBy { it.costPerKm ?: Double.MAX_VALUE }
            row.copy(options = stationOptions)
        }.sortedBy { it.distanceMeters }

        _state.value = HomeUiState(
            loading = false,
            status = null,
            vehicleSelection = _state.value.vehicleSelection,
            vehicles = snapshot.vehicles,
            stationCount = stations.size,
            nearby = rows,
            message = messageFor(
                vehicleCount = snapshot.vehicles.size,
                stationCount = stations.size,
                options = options
            )
        )
    }

    private suspend fun loadSnapshot(): Snapshot = withContext(Dispatchers.Default) {
        Snapshot(
            vehicles = fuelRepository.allVehicles(),
            fuels = fuelRepository.allFuels(),
            stations = stationRepository.allStations(),
            prices = stationRepository.allPrices(),
            discounts = fuelRepository.activeDiscounts()
        )
    }

    /**
     * Construye la lista de opciones de combustible (coche + combustible + estación + coste/km)
     * filtrando por el modo de selección activo.
     */
    private fun buildFuelOptions(
        snapshot: Snapshot,
        stations: List<Station>,
        distancesKm: Map<Long, Double>
    ): List<HomeFuelOption> {
        val fuelsByVehicle = snapshot.fuels.groupBy { it.vehicleId }
        val pricesByStationAndType = snapshot.prices
            .groupBy { it.stationId }
            .mapValues { (_, list) -> list.associateBy { it.fuelType } }

        val options = mutableListOf<HomeFuelOption>()

        val selection = _state.value.vehicleSelection

        // Determina qué vehículos participarán en el cálculo de coste/km
        val activeVehicles = when (selection) {
            is VehicleSelection.Single -> snapshot.vehicles.filter { it.id == selection.vehicleId }
            VehicleSelection.AllVehicles -> snapshot.vehicles
            VehicleSelection.AllPrices -> snapshot.vehicles
        }

        for (station in stations) {
            val distanceKm = distancesKm[station.id] ?: 0.0
            val distanceMeters = distanceKm * 1000.0
            val stationPrices = pricesByStationAndType[station.id] ?: emptyMap()

            if (selection == VehicleSelection.AllPrices) {
                // Modo "todos": mostrar todos los precios de la estación, con coste/km
                // usando el vehículo que tenga ese combustible.
                for ((fuelType, price) in stationPrices) {
                    val applicableDiscounts = snapshot.discounts.filter { d ->
                        d.active && when (d.scope) {
                            DiscountScope.BRAND -> d.brand?.trim()?.lowercase() == station.brand?.trim()?.lowercase()
                            DiscountScope.STATION -> d.stationId == station.id
                        }
                    }
                    val linearSum = applicableDiscounts.sumOf { it.linearPerLiter }
                    val percentSum = applicableDiscounts.sumOf { it.percent }
                    val effectivePrice = PricingEngine.effectivePrice(
                        pricePerLiter = price.pricePerLiter,
                        linearPerLiter = linearSum,
                        percent = percentSum
                    )

                    val bestVehicleForFuel = activeVehicles.firstOrNull { v ->
                        (fuelsByVehicle[v.id] ?: emptyList())
                            .any { f -> f.type == fuelType && f.effectiveConsumption != null }
                    }
                    val costPerKm = bestVehicleForFuel?.let { v ->
                        val fuel = fuelsByVehicle[v.id]?.firstOrNull { f -> f.type == fuelType }
                            ?.effectiveConsumption
                        if (fuel != null && fuel > 0.0) {
                            effectivePrice / 100.0 * fuel
                        } else null
                    }
                    options += HomeFuelOption(
                        stationId = station.id,
                        stationName = station.name,
                        stationBrand = station.brand,
                        stationAddress = station.address,
                        distanceMeters = distanceMeters,
                        vehicleId = bestVehicleForFuel?.id,
                        vehicleName = bestVehicleForFuel?.name,
                        fuelName = fuelType.labelEs(),
                        fuelTypeLabel = fuelType.labelEs(),
                        pricePerLiter = price.pricePerLiter,
                        effectivePricePerLiter = effectivePrice,
                        costPerKm = costPerKm,
                        isBest = false
                    )
                }
            } else {
                // Modo coche(s): para cada vehículo activo, para cada combustible del vehículo,
                // buscar precio en la estación.
                for (vehicle in activeVehicles) {
                    val vehicleFuels = fuelsByVehicle[vehicle.id] ?: emptyList()
                    for (fuel in vehicleFuels) {
                        val consumption = fuel.effectiveConsumption
                            ?: continue
                        if (consumption <= 0.0) continue

                        val price = stationPrices[fuel.type]?.pricePerLiter
                            ?: continue

                        val applicableDiscounts = snapshot.discounts.filter { d ->
                            d.active && when (d.scope) {
                                DiscountScope.BRAND -> d.brand?.trim()?.lowercase() == station.brand?.trim()?.lowercase()
                                DiscountScope.STATION -> d.stationId == station.id
                            }
                        }
                        val linearSum = applicableDiscounts.sumOf { it.linearPerLiter }
                        val percentSum = applicableDiscounts.sumOf { it.percent }
                        val effectivePrice = PricingEngine.effectivePrice(
                            pricePerLiter = price,
                            linearPerLiter = linearSum,
                            percent = percentSum
                        )

                        val costPerKm = effectivePrice / 100.0 * consumption
                        options += HomeFuelOption(
                            stationId = station.id,
                            stationName = station.name,
                            stationBrand = station.brand,
                            stationAddress = station.address,
                            distanceMeters = distanceMeters,
                            vehicleId = vehicle.id,
                            vehicleName = vehicle.name,
                            fuelName = fuel.name,
                            fuelTypeLabel = fuel.type.labelEs(),
                            pricePerLiter = price,
                            effectivePricePerLiter = effectivePrice,
                            costPerKm = costPerKm,
                            isBest = false
                        )
                    }
                }
            }
        }

        // Marcar el mejor (menor coste/km) por estación
        val byStation = options.groupBy { it.stationId }
        val bestOptions = byStation.mapValues { (_, opts) ->
            opts.minByOrNull { it.costPerKm ?: Double.MAX_VALUE }!!
        }
        return options.map { opt ->
            val best = bestOptions[opt.stationId]
            opt.copy(isBest = best != null && opt.stationId == best.stationId &&
                opt.costPerKm == best.costPerKm)
        }
    }

    private fun messageFor(
        vehicleCount: Int,
        stationCount: Int,
        options: List<HomeFuelOption>
    ): String? = when {
        vehicleCount == 0 -> "Añade un vehículo para calcular el coste por km."
        stationCount == 0 -> "Pulsa «Buscar gasolineras cercanas» para cargar precios."
        options.isEmpty() -> "No hay opciones de combustible para los vehículos seleccionados."
        else -> null
    }

    /** Alterna el filtro de favoritas. */
    fun toggleFavoritesFilter() {
        _state.value = _state.value.copy(showFavoritesOnly = !_state.value.showFavoritesOnly)
    }

    /** Busca gasolineras por nombre en el Ministerio (toda España) y en la BD local. */
    suspend fun searchStationsByName(query: String): List<Station> {
        if (query.isBlank()) return emptyList()
        return try {
            // Primero buscar en la BD local (estaciones ya guardadas)
            val localMatches = stationRepository.allStations().filter { station ->
                station.name.contains(query, ignoreCase = true) ||
                    station.brand?.contains(query, ignoreCase = true) == true ||
                    station.address?.contains(query, ignoreCase = true) == true ||
                    station.town?.contains(query, ignoreCase = true) == true
            }
            if (localMatches.isNotEmpty()) return localMatches

            // Si no hay resultados locales, buscar en el Ministerio (toda España)
            val ministryResults = stationRepository.searchByName(query)
            ministryResults.map { it.station }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Alterna el estado de favorita de una gasolinera. */
    fun toggleFavorite(station: Station) {
        viewModelScope.launch {
            try {
                val newFavorite = !station.isFavorite
                stationRepository.setFavorite(station.id, newFavorite)
                // Actualizar el estado en la UI directamente para feedback inmediato
                val currentNearby = _state.value.nearby
                val updatedNearby = currentNearby.map { row ->
                    if (row.station.id == station.id) {
                        row.copy(station = row.station.copy(isFavorite = newFavorite))
                    } else {
                        row
                    }
                }
                _state.value = _state.value.copy(nearby = updatedNearby)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = friendlyError(e))
            }
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is SocketTimeoutException ->
            "El servidor tardó demasiado en responder. Inténtalo de nuevo."
        is UnknownHostException ->
            "Sin conexión a internet. Comprueba la red e inténtalo de nuevo."
        is IOException ->
            "Error de red: ${e.message ?: e.javaClass.simpleName}"
        else ->
            "Error inesperado: ${e.message ?: e.javaClass.simpleName}"
    }
}
