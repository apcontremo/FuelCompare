package com.fuelcompare.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.repository.SettingsRepository
import com.fuelcompare.data.repository.StationRepository
import com.fuelcompare.domain.BreakEven
import com.fuelcompare.domain.CostEngine
import com.fuelcompare.domain.CostLine
import com.fuelcompare.domain.CostOption
import com.fuelcompare.domain.PricingEngine
import com.fuelcompare.domain.compatibleFuelTypes
import com.fuelcompare.domain.RecommendationEngine
import com.fuelcompare.ui.labelEs
import com.fuelcompare.utils.AppLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val isBest: Boolean = false,
    /** Coste total repostando los litros seleccionados, incluyendo el desplazamiento ida+vuelta desde la posición actual. */
    val totalCostWithDetour: Double? = null,
    /** Litros desde los que esta opción es la más barata (null = desde 0). */
    val cheapestFromLiters: Double? = null,
    /** Litros hasta los que esta opción es la más barata (null = sin límite). */
    val cheapestToLiters: Double? = null,
    /** true si la opción es la más barata para algún rango de litros. */
    val onCheapestEnvelope: Boolean = false,
    /** true si es la más barata con los litros seleccionados (total con desplazamiento). */
    val cheapestNow: Boolean = false,
    /** FC-031: tipo real de la opción para mostrar L o kWh según corresponda. */
    val fuelType: FuelType = FuelType.GASOLINE_95,
    /** FC-043: true si es la opción más barata (€/km) de su vehículo + combustible. */
    val isFuelLeader: Boolean = false
)

/** Fila de gasolinera con sus opciones de combustible. */
data class HomeStationRow(
    val station: Station,
    val distanceMeters: Double,
    val options: List<HomeFuelOption>
)

/** Resultado del buscador por nombre, con los precios y €/km ya calculados. */
data class StationSearchResult(
    val station: Station,
    val options: List<HomeFuelOption>
)

data class HomeUiState(
    val loading: Boolean = false,
    val status: String? = null,
    val vehicleSelection: VehicleSelection = VehicleSelection.AllVehicles,
    val vehicles: List<Vehicle> = emptyList(),
    val fuels: List<Fuel> = emptyList(),
    val stationCount: Int = 0,
    val nearby: List<HomeStationRow> = emptyList(),
    val showFavoritesOnly: Boolean = false,
    val selectedFuelType: FuelType? = null,
    /** Cuando está activo, el ranking se calcula por coste total (precio × litros + ida/vuelta × coste/km). */
    val totalCostMode: Boolean = true,
    /** Litros seleccionados para calcular el coste total con desplazamiento. */
    val selectedLiters: Int = 10,
    /** FC-002: último radio de búsqueda elegido (persistido en app_settings). */
    val radiusKm: Int = SettingsRepository.DEFAULT_RADIUS_KM,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
// FC-010: preselección del coche favorito al entrar en Hoy.
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fuelRepository: FuelRepository,
    private val stationRepository: StationRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    companion object {
        private const val TAG = "HomeViewModel"
    }

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private data class Snapshot(
        val vehicles: List<Vehicle>,
        val fuels: List<Fuel>,
        val stations: List<Station>,
        val prices: List<StationPrice>,
        val discounts: List<Discount>
    )

    /** true cuando el usuario elige un modo a mano; deja de aplicarse el favorito. */
    private var selectionChosenByUser = false

    /** Última ubicación del usuario usada para buscar estaciones cercanas. */
    private var userLocation: Pair<Double, Double>? = null

    /** Distancia real por carretera (metros) desde la ubicación del usuario a cada estación. */
    private val realDistances = mutableMapOf<Long, Double>()

    init {
        // FC-002: recuperar el último radio de búsqueda guardado.
        viewModelScope.launch {
            settingsRepository.observeRadiusKm().collect { km ->
                _state.value = _state.value.copy(radiusKm = km)
            }
        }
        refresh()
    }

    /**
     * Al entrar en la app se usa el vehículo favorito (si existe). En cuanto el
     * usuario elige otro modo, se respeta su elección durante la sesión.
     */
    private fun selectionOrDefault(vehicles: List<Vehicle>): VehicleSelection {
        if (selectionChosenByUser) return _state.value.vehicleSelection
        val favorite = vehicles.firstOrNull { it.isFavorite }
            ?: return _state.value.vehicleSelection
        return VehicleSelection.Single(favorite.id)
    }

    /** Cambia el modo de selección de vehículo y recalcula. */
    fun setVehicleSelection(selection: VehicleSelection) {
        selectionChosenByUser = true
        _state.value = _state.value.copy(
            vehicleSelection = selection,
            selectedFuelType = null  // Siempre resetear filtro de combustible al cambiar vehículo
        )
        viewModelScope.launch {
            recomputeFromSnapshot()
        }
    }

    /** Cambia el filtro de combustible. */
    fun setFuelTypeFilter(fuelType: FuelType?) {
        if (_state.value.selectedFuelType == fuelType) return
        _state.value = _state.value.copy(selectedFuelType = fuelType)
        viewModelScope.launch {
            recomputeFromSnapshot()
        }
    }

    /** Activa o desactiva el modo coste total con desplazamiento. */
    fun setTotalCostMode(enabled: Boolean) {
        if (_state.value.totalCostMode == enabled) return
        _state.value = _state.value.copy(totalCostMode = enabled)
        viewModelScope.launch {
            recomputeFromSnapshot()
        }
    }

    /** Cambia los litros usados para calcular el coste total con desplazamiento. */
    fun setLiters(liters: Int) {
        if (_state.value.selectedLiters == liters) return
        _state.value = _state.value.copy(selectedLiters = liters)
        viewModelScope.launch {
            recomputeFromSnapshot()
        }
    }

    /** FC-002: cambia el radio de búsqueda y lo recuerda para la próxima vez. */
    fun setRadiusKm(radiusKm: Int) {
        if (_state.value.radiusKm == radiusKm) return
        _state.value = _state.value.copy(radiusKm = radiusKm)
        viewModelScope.launch {
            settingsRepository.setRadiusKm(radiusKm)
        }
    }

    /** Alterna el filtro de favoritas. */
    fun toggleFavoritesFilter() {
        _state.value = _state.value.copy(showFavoritesOnly = !_state.value.showFavoritesOnly)
    }

    /** Carga los datos locales y recalcula la recomendación. */
    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, status = context.getString(R.string.status_loading_data), error = null)
            try {
                recomputeFromSnapshot()
            } catch (e: Exception) {
                AppLogger.error("HomeViewModel", "Error calculando estaciones cercanas", e)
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
     * 
     * IMPORTANTE: nearby SIEMPRE guarda TODAS las estaciones descargadas.
     * El filtrado por combustible se hace solo en la UI (HomeScreen.kt).
     */
    fun searchNearby(latitude: Double, longitude: Double, radiusKm: Int) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                status = context.getString(R.string.status_downloading_prices),
                error = null
            )
            try {
                val results = withContext(Dispatchers.IO) {
                    stationRepository.nearby(latitude, longitude, radiusKm * 1000)
                }
                // FC-006: distancia real por carretera desde la ubicación del usuario
                // hasta cada estación (para el coste de desplazamiento).
                userLocation = latitude to longitude
                realDistances.clear()
                realDistances.putAll(
                    withContext(Dispatchers.IO) {
                        coroutineScope {
                            results.map { result ->
                                async {
                                    result.station.id to stationRepository.routeDistanceMeters(
                                        latitude, longitude,
                                        result.station.latitude, result.station.longitude
                                    )
                                }
                            }.map { it.await() }.toMap()
                        }
                    }
                )
                _state.value = _state.value.copy(status = context.getString(R.string.status_calculating_cost))

                val snapshot = loadSnapshot()
                val selection = selectionOrDefault(snapshot.vehicles)
                _state.value = _state.value.copy(vehicleSelection = selection)
                val stations = results.map { it.station }
                val distancesKm = results.associate {
                    it.station.id to it.distanceMeters / 1000.0
                }
                val options = buildFuelOptions(snapshot, stations, distancesKm)
                val optionsWithCost = applyTotalCostMode(options)

                // El criterio principal sigue siendo coste/km; el total con desplazamiento
                // solo se muestra como información adicional.
                // Construir filas de estación con TODAS las estaciones descargadas
                // SIEMPRE se guardan todas, sin filtrar por combustible
                val rows = results.map { result ->
                    val station = result.station
                    val stationOptions = optionsWithCost
                        .filter { it.stationId == station.id }
                        .sortedBy { it.costPerKm ?: Double.MAX_VALUE }
                    HomeStationRow(
                        station = station,
                        distanceMeters = result.distanceMeters,
                        options = stationOptions
                    )
                }.sortedWith(compareBy(
                    { (it.options.minByOrNull { o -> o.costPerKm ?: Double.MAX_VALUE }?.costPerKm) ?: Double.MAX_VALUE },
                    { it.distanceMeters }
                ))

                _state.value = HomeUiState(
                    loading = false,
                    status = null,
                    vehicleSelection = selection,
                    totalCostMode = _state.value.totalCostMode,
                    selectedLiters = _state.value.selectedLiters,
                    radiusKm = _state.value.radiusKm,
                    vehicles = snapshot.vehicles,
                    fuels = snapshot.fuels,
                    stationCount = rows.size,
                    nearby = rows,
                    selectedFuelType = null,  // Resetear filtro de combustible al buscar nuevas estaciones
                    message = messageFor(
                        vehicleCount = snapshot.vehicles.size,
                        stationCount = rows.size,
                        options = optionsWithCost
                    )
                )
            } catch (e: Exception) {
                AppLogger.error("HomeViewModel", "Error calculando estaciones cercanas", e)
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
        val selection = selectionOrDefault(snapshot.vehicles)
        _state.value = _state.value.copy(vehicleSelection = selection)
        val nearby = _state.value.nearby
        val stations = nearby.map { it.station }
        val distancesKm = nearby.associate { it.station.id to it.distanceMeters / 1000.0 }
        val options = buildFuelOptions(snapshot, stations, distancesKm)
        val optionsWithCost = applyTotalCostMode(options)

        // El criterio principal sigue siendo coste/km; el total es información adicional.
        // Reconstruir filas con las opciones actualizadas
        val rows = nearby.map { row ->
            val stationOptions = optionsWithCost
                .filter { it.stationId == row.station.id }
                .sortedBy { it.costPerKm ?: Double.MAX_VALUE }
            row.copy(options = stationOptions)
        }.sortedWith(compareBy(
            { (it.options.minByOrNull { o -> o.costPerKm ?: Double.MAX_VALUE }?.costPerKm) ?: Double.MAX_VALUE },
            { it.distanceMeters }
        ))

        _state.value = HomeUiState(
            loading = false,
            status = null,
            vehicleSelection = selection,
            totalCostMode = _state.value.totalCostMode,
            selectedLiters = _state.value.selectedLiters,
            radiusKm = _state.value.radiusKm,
            vehicles = snapshot.vehicles,
            fuels = snapshot.fuels,
            stationCount = rows.size,
            nearby = rows,
            selectedFuelType = _state.value.selectedFuelType,
            message = messageFor(
                vehicleCount = snapshot.vehicles.size,
                stationCount = rows.size,
                options = optionsWithCost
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
     * Construye la lista de opciones de combustible (coche + combustible + estación + coste/km).
     * NO filtra por combustible aquí. El filtrado se hace en la UI.
     */
    // FC-030: sin vehículos ni combustible válido, se usa el modo Todos.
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

        val selection = effectiveVehicleSelection(
            _state.value.vehicleSelection,
            snapshot.vehicles,
            snapshot.fuels
        )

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
                        percent = percentSum,
                        errorMessage = context.getString(R.string.price_negative_error)
                    )

                    val bestVehicleForFuel = activeVehicles.firstOrNull { v ->
                        (fuelsByVehicle[v.id] ?: emptyList())
                            .any { f -> f.type == fuelType && f.effectiveConsumption != null }
                    }
                    val costPerKm = bestVehicleForFuel?.let { v ->
                        val fuel = fuelsByVehicle[v.id]?.firstOrNull { f -> f.type == fuelType }
                            ?.effectiveConsumption
                        if (fuel != null && fuel > 0.0) {
                            CostEngine.costPerKm(effectivePrice, fuel)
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
                        isBest = false,
                        fuelType = fuelType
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

                        // Buscar precio: primero el tipo exacto, luego tipos compatibles (95→98, A→Premium)
                        val compatibleTypes = compatibleFuelTypes(fuel.type)
                        val priceEntry = compatibleTypes.mapNotNull { stationPrices[it] }.firstOrNull()
                            ?: continue
                        val price = priceEntry.pricePerLiter
                        val actualFuelType = priceEntry.fuelType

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
                            percent = percentSum,
                            errorMessage = context.getString(R.string.price_negative_error)
                        )

                        val costPerKm = CostEngine.costPerKm(effectivePrice, consumption)
                        options += HomeFuelOption(
                            stationId = station.id,
                            stationName = station.name,
                            stationBrand = station.brand,
                            stationAddress = station.address,
                            distanceMeters = distanceMeters,
                            vehicleId = vehicle.id,
                            vehicleName = vehicle.name,
                            fuelName = fuel.name,
                            fuelTypeLabel = actualFuelType.labelEs(),
                            pricePerLiter = price,
                            effectivePricePerLiter = effectivePrice,
                            costPerKm = costPerKm,
                            isBest = false,
                            fuelType = actualFuelType
                        )
                    }
                }
            }
        }

        return options
    }

    /**
     * Añade el coste total con desplazamiento a cada opción cuando el modo está activado.
     * coste_total(L) = precio × L + (distancia × 2) × coste_por_km
     *
     * Además calcula la envolvente de coste dentro de cada grupo
     * vehículo + combustible para saber en qué tramo de litros gana cada opción.
     */
    private fun applyTotalCostMode(options: List<HomeFuelOption>): List<HomeFuelOption> {
        val enabled = _state.value.totalCostMode
        val liters = _state.value.selectedLiters.toDouble()

        val withCost = options.map { opt ->
            // FC-006: distancia real por carretera para el coste de desplazamiento.
            // Si no se ha podido calcular (por fallo de red), se usa la línea recta.
            val realDistanceMeters = realDistances[opt.stationId ?: -1L]
            val distanceKm = (realDistanceMeters ?: opt.distanceMeters ?: 0.0) / 1000.0
            val detour = distanceKm * 2.0 * (opt.costPerKm ?: 0.0)
            opt.copy(
                totalCostWithDetour = if (enabled) opt.effectivePricePerLiter * liters + detour else null,
                cheapestFromLiters = null,
                cheapestToLiters = null,
                onCheapestEnvelope = false,
                cheapestNow = false
            )
        }
        if (!enabled) return withCost

        // Comparar solo opciones comparables: mismo vehículo y mismo combustible.
        val groups = withCost.indices.groupBy { withCost[it].vehicleId to withCost[it].fuelName }
        val result = withCost.toMutableList()

        for (indices in groups.values) {
            if (indices.size < 2) continue
            if (indices.any { withCost[it].distanceMeters == null || withCost[it].costPerKm == null }) continue

            val lines = indices.map { index ->
                val opt = withCost[index]
                // FC-006: distancia real por carretera para el punto de equilibrio.
                val realDistanceMeters = realDistances[opt.stationId ?: -1L]
                val distanceKm = (realDistanceMeters ?: opt.distanceMeters ?: 0.0) / 1000.0
                val detour = distanceKm * 2.0 * opt.costPerKm!!
                CostLine(
                    id = index.toString(),
                    pricePerLiter = opt.effectivePricePerLiter,
                    fixedCost = detour
                )
            }
            val ranges = BreakEven.cheapestRanges(lines)
            for (index in indices) {
                val range = ranges[index.toString()] ?: continue
                result[index] = result[index].copy(
                    cheapestFromLiters = range.start.takeIf { it > 0.05 },
                    cheapestToLiters = range.end,
                    onCheapestEnvelope = true,
                    cheapestNow = liters >= range.start - 0.05 &&
                        (range.end == null || liters < range.end)
                )
            }
        }
        return result
    }

    private fun messageFor(
        vehicleCount: Int,
        stationCount: Int,
        options: List<HomeFuelOption>
    ): String? = when {
        vehicleCount == 0 -> context.getString(R.string.message_add_vehicle)
        stationCount == 0 -> context.getString(R.string.message_search_stations)
        options.isEmpty() -> context.getString(R.string.message_no_fuel_options)
        else -> null
    }

    /**
     * FC-012: busca gasolineras por nombre y devuelve sus precios y €/km.
     * Primero usa la BD local y además consulta el Ministerio para refrescar
     * precios, de modo que se puedan comprobar estaciones concretas.
     */
    suspend fun searchStationsByName(query: String): List<StationSearchResult> {
        if (query.isBlank()) return emptyList()
        return try {
            val localMatches = stationRepository.allStations().filter { station ->
                station.name.contains(query, ignoreCase = true) ||
                    station.brand?.contains(query, ignoreCase = true) == true ||
                    station.address?.contains(query, ignoreCase = true) == true ||
                    station.town?.contains(query, ignoreCase = true) == true
            }

            // Refresca precios en el Ministerio cuando haya conexión; si falla,
            // se mantienen los resultados locales.
            val ministryMatches = runCatching {
                stationRepository.searchByName(query)
            }.getOrNull().orEmpty().map { it.station }

            val stations = (localMatches + ministryMatches).distinctBy { it.id }
            if (stations.isEmpty()) return emptyList()

            val snapshot = loadSnapshot()
            stations.map { station ->
                StationSearchResult(
                    station = station,
                    options = buildSearchOptions(snapshot, station)
                )
            }
        } catch (e: Exception) {
            AppLogger.error("HomeViewModel", "Error buscando gasolineras por nombre", e)
            emptyList()
        }
    }

    /**
     * FC-012: opciones de precio para el buscador por nombre. Muestra todos los
     * combustibles con precio de la estación y su €/km cuando hay algún vehículo
     * con consumo para ese combustible. Sin distancia no se aplica desplazamiento.
     */
    private fun buildSearchOptions(
        snapshot: Snapshot,
        station: Station
    ): List<HomeFuelOption> {
        val prices = snapshot.prices
            .filter { it.stationId == station.id }
            .associateBy { it.fuelType }
        if (prices.isEmpty()) return emptyList()

        val fuelsByVehicle = snapshot.fuels.groupBy { it.vehicleId }
        val selectedVehicleId =
            (_state.value.vehicleSelection as? VehicleSelection.Single)?.vehicleId
        val applicableDiscounts = snapshot.discounts.filter { discount ->
            discount.active && when (discount.scope) {
                DiscountScope.BRAND ->
                    discount.brand?.trim()?.lowercase() == station.brand?.trim()?.lowercase()
                DiscountScope.STATION -> discount.stationId == station.id
            }
        }
        val linearSum = applicableDiscounts.sumOf { it.linearPerLiter }
        val percentSum = applicableDiscounts.sumOf { it.percent }

        return prices.values.map { price ->
            val effectivePrice = PricingEngine.effectivePrice(
                pricePerLiter = price.pricePerLiter,
                linearPerLiter = linearSum,
                percent = percentSum,
                errorMessage = context.getString(R.string.price_negative_error)
            )
            // Preferir el coche seleccionado; si no, cualquiera con ese combustible.
            val vehicleFuel = snapshot.vehicles
                .sortedBy { if (it.id == selectedVehicleId) 0 else 1 }
                .asSequence()
                .mapNotNull { vehicle ->
                    val fuel = (fuelsByVehicle[vehicle.id] ?: emptyList())
                        .firstOrNull {
                            it.type == price.fuelType &&
                                (it.effectiveConsumption ?: 0.0) > 0.0
                        }
                    if (fuel != null) vehicle to fuel else null
                }
                .firstOrNull()

            val consumption = vehicleFuel?.second?.effectiveConsumption
            HomeFuelOption(
                stationId = station.id,
                stationName = station.name,
                stationBrand = station.brand,
                stationAddress = station.address,
                distanceMeters = null,
                vehicleId = vehicleFuel?.first?.id,
                vehicleName = vehicleFuel?.first?.name,
                fuelName = price.fuelType.labelEs(),
                fuelTypeLabel = price.fuelType.labelEs(),
                pricePerLiter = price.pricePerLiter,
                effectivePricePerLiter = effectivePrice,
                costPerKm = consumption?.let { CostEngine.costPerKm(effectivePrice, it) },
                fuelType = price.fuelType
            )
        }.sortedWith(compareBy({ it.costPerKm ?: Double.MAX_VALUE }, { it.pricePerLiter }))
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

    // FC-033: se muestran mensajes localizados y genéricos; no se filtra el
    // texto de excepciones de clientes remotos que pueda venir en castellano.
    private fun friendlyError(e: Exception): String = when (e) {
        is SocketTimeoutException -> context.getString(R.string.error_timeout)
        is UnknownHostException -> context.getString(R.string.error_no_internet)
        is IOException -> context.getString(R.string.error_no_internet)
        else -> context.getString(R.string.error_unexpected, e.javaClass.simpleName)
    }
}

/**
 * FC-044: estaciones que se muestran en «Hoy» según el límite de «más baratas».
 * Con un combustible seleccionado ordena por coste/km (y precio/L como
 * desempate) de ese combustible; con «Todos» ordena por el mejor coste/km de
 * cada estación. Un [limit] <= 0 devuelve todas las estaciones ordenadas.
 */
internal fun limitHomeStations(
    stations: List<HomeStationRow>,
    selectedFuelType: FuelType?,
    limit: Int
): List<HomeStationRow> {
    val ordered = if (selectedFuelType == null) {
        stations.sortedWith(
            compareBy<HomeStationRow> { row ->
                row.options.minOfOrNull { it.costPerKm ?: Double.MAX_VALUE } ?: Double.MAX_VALUE
            }.thenBy { it.distanceMeters }
        )
    } else {
        val label = selectedFuelType.labelEs()
        stations.mapNotNull { row ->
            val option = row.options
                .filter { it.fuelTypeLabel == label }
                .minWithOrNull(
                    compareBy<HomeFuelOption> { it.costPerKm ?: Double.MAX_VALUE }
                        .thenBy { it.pricePerLiter }
                ) ?: return@mapNotNull null
            row to option
        }.sortedWith(
            compareBy<Pair<HomeStationRow, HomeFuelOption>> { (_, option) ->
                option.costPerKm ?: Double.MAX_VALUE
            }
                .thenBy { (_, option) -> option.pricePerLiter }
                .thenBy { (row, _) -> row.distanceMeters }
        ).map { it.first }
    }
    return if (limit > 0) ordered.take(limit) else ordered
}
