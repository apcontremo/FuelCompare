package com.fuelcompare.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.repository.FavoriteRouteRepository
import com.fuelcompare.data.repository.favoriteRouteName
import com.fuelcompare.data.repository.matchesRoute
import com.fuelcompare.data.remote.CartoCiudadApi
import com.fuelcompare.data.remote.NominatimApi
import com.fuelcompare.data.remote.PhotonApi
import com.fuelcompare.data.remote.PlaceResult
import com.fuelcompare.data.remote.RouteResult
import com.fuelcompare.data.remote.ValhallaLocation
import com.fuelcompare.data.remote.sortedForSuggestions
import com.fuelcompare.data.remote.toPlaceResult
import com.fuelcompare.data.remote.toPlaceResults
import com.fuelcompare.data.repository.RouteStationsResult
import com.fuelcompare.data.repository.StationWithDistance
import com.fuelcompare.data.remote.toRouteResult
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.repository.SettingsRepository
import com.fuelcompare.data.repository.StationRepository
import com.fuelcompare.domain.BreakEven
import com.fuelcompare.domain.CostEngine
import com.fuelcompare.domain.CostLine
import com.fuelcompare.domain.GeoUtils
import com.fuelcompare.domain.PricingEngine
import com.fuelcompare.domain.RouteDetour
import com.fuelcompare.ui.labelEs
import com.fuelcompare.utils.AppLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class RouteStationRow(
    val station: Station,
    val distanceMeters: Double,
    /** Metros de ruta hasta el punto más cercano a la estación (para estimar combustible). */
    val alongRouteMeters: Double? = null,
    val options: List<HomeFuelOption>,
    /** FC-011: distancia extra real (metros, ida y vuelta) del desvío a la estación. */
    val detourMeters: Double? = null,
    /** FC-011: desvío en cálculo. */
    val detourLoading: Boolean = false,
    /** FC-011: no se pudo calcular el desvío (red/router). */
    val detourFailed: Boolean = false
)

/** Coste/km más bajo de la estación; sin opciones válidas se va al final. */
internal val RouteStationRow.cheapestCostPerKm: Double
    get() = options.minOfOrNull { it.costPerKm ?: Double.MAX_VALUE } ?: Double.MAX_VALUE

/**
 * Coste/km redondeado al detalle con el que se muestra (4 decimales).
 * Precios que solo difieren en la tercera cifra (1,298 vs 1,299) se ven
 * iguales en pantalla, así que deben desempatar por cercanía.
 */
private fun Double.roundedCostPerKm(): Double =
    if (this >= Double.MAX_VALUE) this else Math.round(this * 10_000.0) / 10_000.0

/**
 * Orden de las estaciones en Ruta: primero por el coste/km mostrado y, a
 * igualdad, por cercanía a la ruta (una estación en la ruta gana a otra a 2 km).
 */
internal fun List<RouteStationRow>.sortedForRoute(): List<RouteStationRow> =
    sortedWith(
        compareBy<RouteStationRow> { it.cheapestCostPerKm.roundedCostPerKm() }
            .thenBy { it.distanceMeters }
    )

/** FC-041: tramo de color de un marcador de estación en el mapa de Ruta. */
internal enum class RouteMarkerTier { BEST, SECOND, THIRD, ORANGE, RED, NONE }

/**
 * FC-041/FC-042: ranking de colores compartido por listas y mapas de Hoy y
 * Ruta. La más barata (verde), la segunda (verde más amarillento), la tercera
 * (amarillo) y a partir de ahí naranja/rojo con los umbrales de siempre. Las
 * estaciones con el mismo coste mostrado comparten color y las que no tienen
 * coste se quedan en gris.
 */
// FC-041: ranking de coste/km; FC-042: mismo código de colores en lista y mapa.
internal fun stationTierMap(costs: Map<Long, Double?>): Map<Long, RouteMarkerTier> {
    val roundedCosts = costs.mapValues { (_, cost) ->
        cost?.takeIf { it < Double.MAX_VALUE }?.roundedCostPerKm()
    }
    val sortedRoundedCosts = roundedCosts.values.filterNotNull().sorted()
    val costLevels = sortedRoundedCosts.distinct()
    if (costLevels.isEmpty()) return roundedCosts.mapValues { RouteMarkerTier.NONE }
    val medianThreshold = sortedRoundedCosts.getOrNull(sortedRoundedCosts.size / 2)

    return roundedCosts.mapValues { (_, rounded) ->
        if (rounded == null) {
            RouteMarkerTier.NONE
        } else {
            when (costLevels.indexOf(rounded)) {
                0 -> RouteMarkerTier.BEST
                1 -> RouteMarkerTier.SECOND
                2 -> RouteMarkerTier.THIRD
                else -> if (medianThreshold != null && rounded <= medianThreshold) {
                    RouteMarkerTier.ORANGE
                } else {
                    RouteMarkerTier.RED
                }
            }
        }
    }
}

internal fun routeMarkerTiers(stations: List<RouteStationRow>): Map<Long, RouteMarkerTier> =
    stationTierMap(
        stations.associate { row ->
            row.station.id to row.options.mapNotNull { it.costPerKm }.minOrNull()
        }
    )

/** FC-041: misma paleta/tramos para la lista de Hoy, con coste total o por km. */
internal fun homeStationTiers(
    stations: List<HomeStationRow>,
    totalCostMode: Boolean
): Map<Long, RouteMarkerTier> =
    stationTierMap(
        stations.associate { row ->
            val bestCost = if (totalCostMode) {
                row.options.mapNotNull { it.totalCostWithDetour }.minOrNull()
            } else {
                row.options.mapNotNull { it.costPerKm }.minOrNull()
            }
            row.station.id to bestCost
        }
    )

/**
 * FC-042: paleta única por tramo para las cajas de lista y los marcadores de
 * mapa (en Compose se convierte con Color(stationTierColor(tier))).
 */
internal fun stationTierColor(tier: RouteMarkerTier): Int = when (tier) {
    RouteMarkerTier.BEST -> android.graphics.Color.parseColor("#4CAF50")
    RouteMarkerTier.SECOND -> android.graphics.Color.parseColor("#8BC34A")
    RouteMarkerTier.THIRD -> android.graphics.Color.parseColor("#FFEB3B")
    RouteMarkerTier.ORANGE -> android.graphics.Color.parseColor("#FF9800")
    RouteMarkerTier.RED -> android.graphics.Color.parseColor("#F44336")
    RouteMarkerTier.NONE -> android.graphics.Color.GRAY
}

/** FC-042: nombre de estación con su municipio, si lo tiene. */
internal fun stationNameWithTown(name: String, town: String?): String =
    if (town.isNullOrBlank()) name else "$name ($town)"

/**
 * FC-040: punto de equilibrio del desvío en Ruta. Para cada vehículo +
 * combustible, cada estación es una recta `precio/L × litros + coste del
 * desvío`; se calcula el tramo de litros en el que cada opción es la más
 * barata (igual que en Hoy), de modo que se vea hasta/desde cuántos litros
 * compensa el desvío. Las estaciones sin desvío resuelto (cargando o con
 * error) no compiten hasta que se conoce su coste.
 */
// FC-040: calcula "más barata hasta/desde X L" usando el coste del desvío.
// FC-043: además marca la opción líder (más barata) de cada vehículo + combustible
// para que la comparación interna por combustible tenga su propia pista visible.
internal fun List<RouteStationRow>.withDetourBreakEven(): List<RouteStationRow> {
    data class OptionRef(
        val rowIndex: Int,
        val optionIndex: Int,
        val vehicleId: Long?,
        val fuelName: String,
        val pricePerLiter: Double,
        val fixedCost: Double
    )

    data class LeaderRef(
        val rowIndex: Int,
        val optionIndex: Int,
        val cost: Double,
        val distance: Double
    )

    val refs = mutableListOf<OptionRef>()
    val leaders = mutableMapOf<Pair<Long?, String>, LeaderRef>()
    forEachIndexed { rowIndex, row ->
        row.options.forEachIndexed { optionIndex, option ->
            val costPerKm = option.costPerKm ?: return@forEachIndexed
            val key = option.vehicleId to option.fuelName
            val candidate = LeaderRef(
                rowIndex = rowIndex,
                optionIndex = optionIndex,
                cost = costPerKm.roundedCostPerKm(),
                distance = row.distanceMeters
            )
            val current = leaders[key]
            if (current == null ||
                candidate.cost < current.cost ||
                (candidate.cost == current.cost && candidate.distance < current.distance)
            ) {
                leaders[key] = candidate
            }
        }
        val detourMeters = row.detourMeters ?: return@forEachIndexed
        row.options.forEachIndexed { optionIndex, option ->
            val costPerKm = option.costPerKm ?: return@forEachIndexed
            refs += OptionRef(
                rowIndex = rowIndex,
                optionIndex = optionIndex,
                vehicleId = option.vehicleId,
                fuelName = option.fuelName,
                pricePerLiter = option.effectivePricePerLiter,
                fixedCost = RouteDetour.costEuros(detourMeters, costPerKm)
            )
        }
    }

    val updatedOptions = map { row ->
        row.options.map { option ->
            option.copy(
                cheapestFromLiters = null,
                cheapestToLiters = null,
                onCheapestEnvelope = false,
                cheapestNow = false,
                isFuelLeader = false
            )
        }.toMutableList()
    }.toMutableList()

    val groups = refs.groupBy { it.vehicleId to it.fuelName }
    for (group in groups.values) {
        if (group.size < 2) continue
        val lines = group.map { ref ->
            CostLine(
                id = "${ref.rowIndex}:${ref.optionIndex}",
                pricePerLiter = ref.pricePerLiter,
                fixedCost = ref.fixedCost
            )
        }
        val ranges = BreakEven.cheapestRanges(lines)
        for (ref in group) {
            val range = ranges["${ref.rowIndex}:${ref.optionIndex}"] ?: continue
            val option = updatedOptions[ref.rowIndex][ref.optionIndex]
            updatedOptions[ref.rowIndex][ref.optionIndex] = option.copy(
                cheapestFromLiters = range.start.takeIf { it > 0.05 },
                cheapestToLiters = range.end,
                onCheapestEnvelope = true
            )
        }
    }

    for (leader in leaders.values) {
        val option = updatedOptions[leader.rowIndex][leader.optionIndex]
        updatedOptions[leader.rowIndex][leader.optionIndex] = option.copy(isFuelLeader = true)
    }

    return mapIndexed { index, row -> row.copy(options = updatedOptions[index]) }
}

/**
 * FC-043: estación más barata de cada vehículo + combustible. Se usa para que
 * en Ruta aparezcan tanto la mejor opción de gasolina como la de GLP aunque el
 * top global por coste/km esté dominado por uno de los combustibles, y para
 * pedir el desvío de las alternativas de cada combustible que alimentan su
 * punto de equilibrio.
 */
internal fun perFuelLeaderStations(
    stations: List<RouteStationRow>,
    perFuelLimit: Int = 1
): List<RouteStationRow> {
    if (perFuelLimit <= 0) return emptyList()
    data class Candidate(val rowIndex: Int, val cost: Double, val distance: Double)

    val byGroup = mutableMapOf<Pair<Long?, String>, MutableList<Candidate>>()
    stations.forEachIndexed { rowIndex, row ->
        val bestPerGroup = mutableMapOf<Pair<Long?, String>, Double>()
        row.options.forEach { option ->
            val cost = option.costPerKm ?: return@forEach
            val key = option.vehicleId to option.fuelName
            val current = bestPerGroup[key]
            if (current == null || cost < current) bestPerGroup[key] = cost
        }
        bestPerGroup.forEach { (key, cost) ->
            byGroup.getOrPut(key) { mutableListOf() } +=
                Candidate(rowIndex, cost.roundedCostPerKm(), row.distanceMeters)
        }
    }

    return byGroup.values
        .flatMap { candidates ->
            candidates
                .sortedWith(compareBy<Candidate> { it.cost }.thenBy { it.distance })
                .take(perFuelLimit)
        }
        .map { stations[it.rowIndex] }
        .distinctBy { it.station.id }
}

/**
 * FC-043: estaciones que se muestran en Ruta. Mantiene el top global por
 * coste/km (como hasta ahora) y añade la mejor estación de cada combustible
 * para que, p. ej., con gasolina + GLP se vean las dos opciones.
 */
internal fun routeDisplayStations(
    stations: List<RouteStationRow>,
    limit: Int
): List<RouteStationRow> {
    val sorted = stations.sortedForRoute()
    val base = if (limit > 0) sorted.take(limit) else sorted
    val ids = (base + perFuelLeaderStations(stations, perFuelLimit = 1))
        .map { it.station.id }
        .toSet()
    return sorted.filter { it.station.id in ids }
}

/**
 * FC-043: IDs de estaciones para las que se pide el desvío. Incluye las
 * mostradas y las mejores de cada combustible (hasta [perFuelLimit]) para que
 * el punto de equilibrio interno de cada combustible tenga con quién comparar,
 * aunque la alternativa no esté en la lista visible.
 */
internal fun routeDetourCandidateIds(
    stations: List<RouteStationRow>,
    displayedIds: List<Long>,
    perFuelLimit: Int = 3
): List<Long> =
    (displayedIds + perFuelLeaderStations(stations, perFuelLimit).map { it.station.id })
        .distinct()

/**
 * FC-029: filtra las estaciones de Ruta por el combustible elegido, con el
 * mismo criterio que Hoy (null = todos). Conserva solo las opciones del
 * combustible seleccionado y descarta las estaciones que no lo ofrecen.
 */
internal fun filterRouteStationsByFuel(
    stations: List<RouteStationRow>,
    selectedFuelType: FuelType?
): List<RouteStationRow> {
    if (selectedFuelType == null) return stations
    val label = selectedFuelType.labelEs()
    return stations.mapNotNull { row ->
        val filtered = row.options.filter { it.fuelTypeLabel == label }
        if (filtered.isEmpty()) null else row.copy(options = filtered)
    }
}

/** FC-029: oculta las estaciones que no tienen ninguna opción de combustible. */
internal fun List<RouteStationRow>.withFuelOptionsOnly(): List<RouteStationRow> =
    filter { it.options.isNotEmpty() }

/**
 * Une dos tramos de ruta (origen → parada y parada → destino) en un único
 * resultado.
 *
 * Los metros "desde el origen" deben medirse sobre la polilínea
 * completa. Si se usan los de cada tramo por separado, las estaciones del
 * segundo tramo se muestran como si estuvieran a esa distancia de la parada,
 * no del origen (p. ej. 21 km en vez de 58 km). Por eso se recalculan aquí.
 * Si una estación aparece en ambos tramos se conserva una sola vez, la que
 * está más cerca de la ruta.
 */
// FC-016: un solo resultado para todas las etapas; los metros "desde el
// origen" se recalculan sobre la polilínea completa.
internal fun mergeRouteLegs(
    first: RouteStationsResult,
    second: RouteStationsResult
): RouteStationsResult {
    val mergedPolyline = first.route.polyline + second.route.polyline.drop(1)
    val merged = LinkedHashMap<Long, StationWithDistance>()
    for (stationWithDistance in first.stations + second.stations) {
        val along = GeoUtils.distanceAlongPolylineMeters(
            stationWithDistance.station.latitude,
            stationWithDistance.station.longitude,
            mergedPolyline
        ) ?: stationWithDistance.alongRouteMeters
        val candidate = stationWithDistance.copy(alongRouteMeters = along)
        val existing = merged[stationWithDistance.station.id]
        if (existing == null || candidate.distanceMeters < existing.distanceMeters) {
            merged[stationWithDistance.station.id] = candidate
        }
    }
    return RouteStationsResult(
        RouteResult(
            distanceMeters = first.route.distanceMeters + second.route.distanceMeters,
            durationSeconds = first.route.durationSeconds + second.route.durationSeconds,
            polyline = mergedPolyline
        ),
        merged.values.toList()
    )
}

/** FC-025: datos resueltos de la ruta calculada que se pueden guardar como favorita. */
data class RouteDraft(
    val originText: String,
    val originLat: Double,
    val originLon: Double,
    val destinationText: String,
    val destinationLat: Double,
    val destinationLon: Double,
    val waypointText: String? = null,
    val waypointLat: Double? = null,
    val waypointLon: Double? = null,
    val corridorMeters: Int,
    val selectedVehicleId: Long?
)

data class RouteUiState(
    val loading: Boolean = false,
    val status: String? = null,
    val originResults: List<PlaceResult> = emptyList(),
    val destinationResults: List<PlaceResult> = emptyList(),
    val waypointResults: List<PlaceResult> = emptyList(),
    val vehicles: List<com.fuelcompare.data.model.Vehicle> = emptyList(),
    /** FC-029: combustibles configurados (para el selector de combustible por vehículo). */
    val fuels: List<Fuel> = emptyList(),
    /** FC-029: combustible elegido en Ruta (null = todos), igual que en Hoy. */
    val selectedFuelType: FuelType? = null,
    /** Mismo selector de vehículo que en Hoy: Mis coches / Todos / coche concreto. */
    val vehicleSelection: VehicleSelection = VehicleSelection.AllVehicles,
    val routeDistance: Double = 0.0,
    val routeDuration: Double = 0.0,
    val routePolyline: List<Pair<Double, Double>> = emptyList(),
    val stations: List<RouteStationRow> = emptyList(),
    /** FC-002: último corredor de búsqueda elegido (persistido en app_settings). */
    val corridorMeters: Int = SettingsRepository.DEFAULT_CORRIDOR_METERS,
    /** FC-025: rutas guardadas como favoritas (la más reciente primero). */
    val favoriteRoutes: List<FavoriteRoute> = emptyList(),
    /** FC-025: ruta calculada actualmente, lista para guardar como favorita. */
    val activeRoute: RouteDraft? = null,
    /** FC-025: aviso breve tras guardar/borrar una ruta favorita. */
    val favoriteNotice: String? = null,
    val error: String? = null
)

@HiltViewModel
// FC-005: cálculo de ruta, corredor y ordenación de estaciones por €/km.
// FC-015: origen desde ubicación actual (FusedLocation).
class RouteViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fuelRepository: FuelRepository,
    private val stationRepository: StationRepository,
    private val settingsRepository: SettingsRepository,
    private val favoriteRouteRepository: FavoriteRouteRepository,
    private val photonApi: PhotonApi,
    private val cartoCiudadApi: CartoCiudadApi,
    private val nominatimApi: NominatimApi
) : ViewModel() {

    private val _state = MutableStateFlow(RouteUiState())
    val state: StateFlow<RouteUiState> = _state.asStateFlow()

    private var originSearchJob: Job? = null
    private var destinationSearchJob: Job? = null
    private var waypointSearchJob: Job? = null
    private var vehicleSelectionChosenByUser = false

    // FC-011: estado de los desvíos de la ruta calculada actualmente.
    private var baseRouteLocations: List<ValhallaLocation> = emptyList()
    private var baseRouteFirstLegMeters: Double? = null
    private var detourGeneration: Int = 0
    private val detourJobs = mutableListOf<Job>()
    private val detourRequestedIds = mutableSetOf<Long>()

    init {
        viewModelScope.launch {
            val vehicles = withContext(Dispatchers.IO) { fuelRepository.allVehicles() }
            val fuels = withContext(Dispatchers.IO) { fuelRepository.allFuels() }
            _state.update { current ->
                val favorite = vehicles.firstOrNull { it.isFavorite }
                current.copy(
                    vehicles = vehicles,
                    fuels = fuels,
                    vehicleSelection = if (!vehicleSelectionChosenByUser && favorite != null) {
                        VehicleSelection.Single(favorite.id)
                    } else {
                        current.vehicleSelection
                    }
                )
            }
        }
        // FC-002: recuperar el último corredor de búsqueda guardado.
        viewModelScope.launch {
            settingsRepository.observeCorridorMeters().collect { meters ->
                _state.value = _state.value.copy(corridorMeters = meters)
            }
        }
        // FC-025: observar las rutas favoritas guardadas.
        viewModelScope.launch {
            favoriteRouteRepository.observeAll().collect { routes ->
                _state.update { it.copy(favoriteRoutes = routes) }
            }
        }
    }

    /** FC-002: cambia el corredor de búsqueda y lo recuerda para la próxima ruta. */
    fun setCorridorMeters(meters: Int) {
        if (_state.value.corridorMeters == meters) return
        _state.value = _state.value.copy(corridorMeters = meters)
        viewModelScope.launch {
            settingsRepository.setCorridorMeters(meters)
        }
    }

    /** FC-029: cambia el filtro de combustible (null = todos), como en Hoy. */
    fun setFuelTypeFilter(fuelType: FuelType?) {
        if (_state.value.selectedFuelType == fuelType) return
        _state.update { it.copy(selectedFuelType = fuelType) }
    }

    /** Mismo cambio de vehículo que en Hoy y reseteo del filtro de combustible. */
    fun setVehicleSelection(selection: VehicleSelection) {
        vehicleSelectionChosenByUser = true
        _state.update {
            it.copy(
                vehicleSelection = selection,
                selectedFuelType = null
            )
        }
    }

    private data class Snapshot(
        val vehicles: List<com.fuelcompare.data.model.Vehicle>,
        val fuels: List<Fuel>,
        val stations: List<Station>,
        val prices: List<StationPrice>,
        val discounts: List<Discount>
    )

    /** Limpia los resultados de origen. */
    fun clearOriginResults() {
        _state.value = _state.value.copy(originResults = emptyList())
    }

    /** Limpia los resultados de destino. */
    fun clearDestinationResults() {
        _state.value = _state.value.copy(destinationResults = emptyList())
    }

    /** Limpia los resultados del punto intermedio. */
    fun clearWaypointResults() {
        _state.value = _state.value.copy(waypointResults = emptyList())
    }

    /**
     * Geocodificación para sugerencias. Photon es el que mejor resuelve
     * prefijos, pero el servidor público se cae a menudo: si no responde en
     * unos segundos se prueba CartoCiudad (España) y, por último, Nominatim.
     */
    private suspend fun suggestPlaces(query: String): List<PlaceResult> = coroutineScope {
        val photon = async {
            withTimeoutOrNull(PHOTON_TIMEOUT_MS) {
                runCatching { photonApi.search(query).toPlaceResults(context.getString(R.string.place_default)) }.getOrNull()
            }
        }
        val cartoCiudad = async {
            runCatching {
                cartoCiudadApi.candidates(query, limit = 25)
                    .sortedForSuggestions(query)
                    .toPlaceResults()
            }.getOrNull()
        }

        // Se consultan en paralelo y se da una preferencia breve a Photon
        // (mejor búsqueda por prefijo). Si no llega, gana CartoCiudad.
        val photonFast = withTimeoutOrNull(PHOTON_PREFERENCE_MS) { photon.await() }
        if (!photonFast.isNullOrEmpty()) {
            cartoCiudad.cancel()
            return@coroutineScope photonFast
        }

        val cartoResults = cartoCiudad.await()
        if (!cartoResults.isNullOrEmpty()) {
            photon.cancel()
            return@coroutineScope cartoResults
        }

        val photonResults = photonFast ?: photon.await()
        if (!photonResults.isNullOrEmpty()) return@coroutineScope photonResults

        runCatching { nominatimApi.search(query).toPlaceResults() }
            .getOrDefault(emptyList())
    }

    /** Geocodifica un único punto (origen/destino/parada) para calcular la ruta. */
    private suspend fun geocodePlace(query: String): PlaceResult? {
        val photon = withTimeoutOrNull(PHOTON_TIMEOUT_MS) {
            runCatching {
                photonApi.search(query, limit = 1).toPlaceResults(context.getString(R.string.place_default)).firstOrNull()
            }.getOrNull()
        }
        if (photon != null) return photon

        val cartoCiudad = runCatching { cartoCiudadApi.find(query).toPlaceResult() }.getOrNull()
        if (cartoCiudad != null) return cartoCiudad

        return runCatching {
            nominatimApi.search(query, limit = 1).toPlaceResults().firstOrNull()
        }.getOrNull()
    }

    /** Busca lugares por texto, esperando a que el usuario deje de escribir. */
    fun searchPlaces(query: String, isOrigin: Boolean, isWaypoint: Boolean = false) {
        val cancelJob = when {
            isOrigin -> { originSearchJob?.cancel(); true }
            isWaypoint -> { waypointSearchJob?.cancel(); true }
            else -> { destinationSearchJob?.cancel(); true }
        }

        if (query.length < 3) {
            when {
                isOrigin -> _state.value = _state.value.copy(originResults = emptyList())
                isWaypoint -> _state.value = _state.value.copy(waypointResults = emptyList())
                else -> _state.value = _state.value.copy(destinationResults = emptyList())
            }
            return
        }

        val job = viewModelScope.launch {
            delay(700)
            try {
                val results = withContext(Dispatchers.IO) {
                    suggestPlaces(query)
                }
                when {
                    isOrigin -> _state.value = _state.value.copy(originResults = results)
                    isWaypoint -> _state.value = _state.value.copy(waypointResults = results)
                    else -> _state.value = _state.value.copy(destinationResults = results)
                }
            } catch (e: Exception) {
                // ignore
            }
        }
        when {
            isOrigin -> originSearchJob = job
            isWaypoint -> waypointSearchJob = job
            else -> destinationSearchJob = job
        }
    }

    /** Calcula la ruta geocodificando origen y destino por texto. */
    fun calculateRouteByText(
        originText: String,
        destinationText: String,
        corridorMeters: Int,
        vehicleSelection: VehicleSelection = VehicleSelection.AllVehicles,
        waypointText: String? = null
    ) {
        if (_state.value.loading) return
        cancelSearchJobs()
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    status = context.getString(R.string.status_searching_origin),
                    error = null,
                    activeRoute = null,
                    favoriteNotice = null
                )
            }
            try {
                val origin = withContext(Dispatchers.IO) {
                    geocodePlace(originText)
                }
                delay(350)
                val dest = withContext(Dispatchers.IO) {
                    geocodePlace(destinationText)
                }
                val cleanWaypointText = waypointText?.trim()?.takeIf { it.isNotEmpty() }
                val waypoint = if (cleanWaypointText != null) {
                    delay(350)
                    withContext(Dispatchers.IO) {
                        geocodePlace(cleanWaypointText)
                    }
                } else null

                if (origin == null || dest == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_origin_destination_not_found)
                    )
                    return@launch
                }
                if (cleanWaypointText != null && waypoint == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_waypoint_not_found)
                    )
                    return@launch
                }

                executeRouteCalculation(
                    originText = originText,
                    originLat = origin.latitude,
                    originLon = origin.longitude,
                    destinationText = destinationText,
                    destLat = dest.latitude,
                    destLon = dest.longitude,
                    waypointText = cleanWaypointText,
                    waypoint = waypoint,
                    corridorMeters = corridorMeters,
                    vehicleSelection = vehicleSelection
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

    /**
     * FC-015: calcula la ruta usando coordenadas reales como origen (ubicación actual)
     * y geocodificando solo el destino por texto.
     */
    fun calculateRouteFromCurrentLocation(
        originLat: Double,
        originLon: Double,
        destinationText: String,
        corridorMeters: Int,
        vehicleSelection: VehicleSelection = VehicleSelection.AllVehicles,
        waypointText: String? = null
    ) {
        if (_state.value.loading) return
        cancelSearchJobs()
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    status = context.getString(R.string.status_searching_destination),
                    error = null,
                    activeRoute = null,
                    favoriteNotice = null
                )
            }
            try {
                val dest = withContext(Dispatchers.IO) {
                    geocodePlace(destinationText)
                }
                val cleanWaypointText = waypointText?.trim()?.takeIf { it.isNotEmpty() }
                val waypoint = if (cleanWaypointText != null) {
                    delay(350)
                    withContext(Dispatchers.IO) {
                        geocodePlace(cleanWaypointText)
                    }
                } else null

                if (dest == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_destination_not_found)
                    )
                    return@launch
                }
                if (cleanWaypointText != null && waypoint == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_waypoint_not_found)
                    )
                    return@launch
                }

                executeRouteCalculation(
                    originText = context.getString(R.string.current_location),
                    originLat = originLat,
                    originLon = originLon,
                    destinationText = destinationText,
                    destLat = dest.latitude,
                    destLon = dest.longitude,
                    waypointText = cleanWaypointText,
                    waypoint = waypoint,
                    corridorMeters = corridorMeters,
                    vehicleSelection = vehicleSelection
                )
            } catch (e: Exception) {
                AppLogger.error("RouteViewModel", "Error calculando ruta desde ubicación actual", e)
                _state.value = _state.value.copy(
                    loading = false,
                    status = null,
                    error = friendlyError(e)
                )
            }
        }
    }

    /**
     * FC-025: recalcula una ruta guardada usando sus coordenadas (sin geocodificar
     * de nuevo si ya se resolvieron al guardarla) y recupera su corredor y vehículo.
     */
    fun calculateFavoriteRoute(favorite: FavoriteRoute) {
        if (_state.value.loading) return
        cancelSearchJobs()
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    status = context.getString(R.string.status_loading_favorite),
                    error = null,
                    activeRoute = null,
                    favoriteNotice = null,
                    selectedFuelType = null
                )
            }
            try {
                val origin = resolvedPoint(favorite.originText, favorite.originLat, favorite.originLon)
                    ?: withContext(Dispatchers.IO) { geocodePlace(favorite.originText) }
                val destination = resolvedPoint(
                    favorite.destinationText,
                    favorite.destinationLat,
                    favorite.destinationLon
                ) ?: withContext(Dispatchers.IO) { geocodePlace(favorite.destinationText) }
                val cleanWaypointText = favorite.waypointText?.trim()?.takeIf { it.isNotEmpty() }
                val waypoint = cleanWaypointText?.let { text ->
                    resolvedPoint(text, favorite.waypointLat, favorite.waypointLon)
                        ?: withContext(Dispatchers.IO) { geocodePlace(text) }
                }

                if (origin == null || destination == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_origin_destination_not_found)
                    )
                    return@launch
                }
                if (cleanWaypointText != null && waypoint == null) {
                    _state.value = _state.value.copy(
                        loading = false,
                        status = null,
                        error = context.getString(R.string.error_waypoint_not_found)
                    )
                    return@launch
                }

                val validVehicleId = favorite.selectedVehicleId?.takeIf { id ->
                    _state.value.vehicles.any { it.id == id }
                }
                val vehicleSelection = validVehicleId
                    ?.let { VehicleSelection.Single(it) }
                    ?: VehicleSelection.AllVehicles
                vehicleSelectionChosenByUser = true
                _state.update { it.copy(vehicleSelection = vehicleSelection) }
                executeRouteCalculation(
                    originText = favorite.originText,
                    originLat = origin.latitude,
                    originLon = origin.longitude,
                    destinationText = favorite.destinationText,
                    destLat = destination.latitude,
                    destLon = destination.longitude,
                    waypointText = cleanWaypointText,
                    waypoint = waypoint,
                    corridorMeters = favorite.corridorMeters,
                    vehicleSelection = vehicleSelection
                )
            } catch (e: Exception) {
                AppLogger.error("RouteViewModel", "Error cargando ruta favorita", e)
                _state.value = _state.value.copy(
                    loading = false,
                    status = null,
                    error = friendlyError(e)
                )
            }
        }
    }

    /** FC-025: guarda la ruta calculada actualmente como favorita (evita duplicados). */
    fun saveActiveRouteAsFavorite() {
        val draft = _state.value.activeRoute
        if (draft == null) {
            _state.update { it.copy(favoriteNotice = context.getString(R.string.favorite_notice_calc_first)) }
            return
        }
        viewModelScope.launch {
            val alreadyExists = withContext(Dispatchers.IO) {
                favoriteRouteRepository.getAll().any { route ->
                    route.matchesRoute(draft.originText, draft.destinationText, draft.waypointText)
                }
            }
            if (alreadyExists) {
                _state.update { it.copy(favoriteNotice = context.getString(R.string.favorite_notice_exists)) }
                return@launch
            }
            val waypoint = draft.waypointText?.trim()?.takeIf { it.isNotEmpty() }
            val favorite = FavoriteRoute(
                name = favoriteRouteName(
                    draft.originText,
                    draft.destinationText,
                    originFallback = context.getString(R.string.origin_label),
                    destinationFallback = context.getString(R.string.destination_label)
                ),
                originText = draft.originText,
                originLat = draft.originLat,
                originLon = draft.originLon,
                destinationText = draft.destinationText,
                destinationLat = draft.destinationLat,
                destinationLon = draft.destinationLon,
                waypointText = waypoint,
                waypointLat = if (waypoint != null) draft.waypointLat else null,
                waypointLon = if (waypoint != null) draft.waypointLon else null,
                corridorMeters = draft.corridorMeters,
                selectedVehicleId = draft.selectedVehicleId
            )
            withContext(Dispatchers.IO) { favoriteRouteRepository.add(favorite) }
            _state.update { it.copy(favoriteNotice = context.getString(R.string.favorite_notice_saved)) }
        }
    }

    /** FC-025: elimina una ruta favorita. */
    fun deleteFavoriteRoute(route: FavoriteRoute) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { favoriteRouteRepository.delete(route) }
            _state.update { it.copy(favoriteNotice = context.getString(R.string.favorite_notice_deleted)) }
        }
    }

    /** FC-025: limpia el aviso ya mostrado al usuario. */
    fun clearFavoriteNotice() {
        _state.update { it.copy(favoriteNotice = null) }
    }

    private fun cancelSearchJobs() {
        originSearchJob?.cancel()
        destinationSearchJob?.cancel()
        waypointSearchJob?.cancel()
    }

    private fun resolvedPoint(text: String, lat: Double?, lon: Double?): PlaceResult? =
        if (lat != null && lon != null) PlaceResult(lat, lon, text) else null

    /**
     * Ejecuta el cálculo de ruta una vez conocidas las coordenadas de origen y destino.
     * Compartido por los cálculos por texto, ubicación actual y ruta favorita.
     */
    private suspend fun executeRouteCalculation(
        originText: String,
        originLat: Double,
        originLon: Double,
        destinationText: String,
        destLat: Double,
        destLon: Double,
        waypointText: String?,
        waypoint: PlaceResult?,
        corridorMeters: Int,
        vehicleSelection: VehicleSelection
    ) = withContext(Dispatchers.IO) {
        var firstLegDistanceMeters: Double? = null
        val routeResult = if (waypoint != null) {
            val first = stationRepository.stationsAlongRoute(
                originLat, originLon,
                waypoint.latitude, waypoint.longitude,
                corridorMeters,
                false
            )
            firstLegDistanceMeters = first.route.distanceMeters
            val second = stationRepository.stationsAlongRoute(
                waypoint.latitude, waypoint.longitude,
                destLat, destLon,
                corridorMeters,
                false
            )
            // FC-016: recalcula los metros desde el origen sobre la ruta completa.
            mergeRouteLegs(first, second)
        } else {
            stationRepository.stationsAlongRoute(
                originLat, originLon,
                destLat, destLon,
                corridorMeters,
                false
            )
        }

        val snapshot = loadSnapshot()
        val stations = routeResult.stations
        val distances = stations.map { swd ->
            swd.station.id to swd.distanceMeters
        }.toMap()

        val options = buildFuelOptions(snapshot, stations.map { it.station }, distances, vehicleSelection)

        val allRows = stations.map { swd ->
            val station = swd.station
            val stationOptions = options
                .filter { it.stationId == station.id }
                .sortedBy { it.costPerKm ?: Double.MAX_VALUE }
            RouteStationRow(
                station = station,
                distanceMeters = swd.distanceMeters,
                alongRouteMeters = swd.alongRouteMeters,
                options = stationOptions
            )
        }
        // FC-029: no se muestran estaciones sin ninguna opción de combustible,
        // salvo en el modo "Todos" (FC-030): sin vehículos o sin combustible
        // válido se muestran todas las estaciones, aunque no tengan precios.
        val effectiveSelection = effectiveVehicleSelection(
            vehicleSelection,
            snapshot.vehicles,
            snapshot.fuels
        )
        val rows = if (effectiveSelection == VehicleSelection.AllPrices) {
            allRows.sortedForRoute()
        } else {
            allRows.withFuelOptionsOnly().sortedForRoute()
        }

        // FC-011: guarda la ruta base para calcular desvíos reales con waypoint.
        val baseLocations = buildList {
            add(ValhallaLocation(originLat, originLon))
            if (waypoint != null) {
                add(ValhallaLocation(waypoint.latitude, waypoint.longitude))
            }
            add(ValhallaLocation(destLat, destLon))
        }
        resetDetours(baseLocations, firstLegDistanceMeters)

        // FC-027: si la ruta se calculó pero ninguna estación tiene opciones
        // de combustible (p. ej. Geoportal caído y solo hay catálogo), avisamos.
        val withoutFuelOptions = allRows.isNotEmpty() && rows.isEmpty()

        _state.value = _state.value.copy(
            loading = false,
            status = if (withoutFuelOptions) {
                context.getString(R.string.route_without_prices)
            } else {
                null
            },
            routeDistance = routeResult.route.distanceMeters,
            routeDuration = routeResult.route.durationSeconds,
            routePolyline = routeResult.route.polyline,
            vehicles = snapshot.vehicles,
            fuels = snapshot.fuels,
            stations = rows,
            activeRoute = RouteDraft(
                originText = originText,
                originLat = originLat,
                originLon = originLon,
                destinationText = destinationText,
                destinationLat = destLat,
                destinationLon = destLon,
                waypointText = waypointText,
                waypointLat = waypoint?.latitude,
                waypointLon = waypoint?.longitude,
                corridorMeters = corridorMeters,
                selectedVehicleId = vehicleSelection.singleVehicleId
            ),
            error = null
        )
    }

    /**
     * FC-011: calcula (de forma perezosa y acotada) la distancia real del
     * desvío para las estaciones que se están mostrando. Los resultados se
     * actualizan fila a fila en el estado; las peticiones usan como máximo
     * [MAX_DETOUR_CONCURRENCY] llamadas simultáneas y el desvío de cada
     * estación única se pide una sola vez por ruta.
     */
    fun ensureDetours(stationIds: List<Long>) {
        val locations = baseRouteLocations
        if (locations.size < 2) return
        val remaining = (MAX_DETOUR_STATIONS - detourRequestedIds.size).coerceAtLeast(0)
        if (remaining == 0) return

        val rowsById = _state.value.stations.associateBy { it.station.id }
        val pending = stationIds.asSequence()
            .distinct()
            .filter { id ->
                val row = rowsById[id]
                row != null &&
                    row.detourMeters == null &&
                    !row.detourLoading &&
                    !row.detourFailed &&
                    id !in detourRequestedIds
            }
            .take(remaining)
            .toList()
        if (pending.isEmpty()) return

        detourRequestedIds.addAll(pending)
        val pendingSet = pending.toSet()
        _state.update { current ->
            current.copy(
                stations = current.stations.map { row ->
                    if (row.station.id in pendingSet) {
                        row.copy(detourLoading = true, detourFailed = false)
                    } else row
                }
            )
        }

        val generation = detourGeneration
        val firstLegMeters = baseRouteFirstLegMeters
        val job = viewModelScope.launch {
            val semaphore = Semaphore(MAX_DETOUR_CONCURRENCY)
            coroutineScope {
                pending.map { id ->
                    async {
                        semaphore.withPermit {
                            if (generation != detourGeneration) return@withPermit
                            val row = _state.value.stations.firstOrNull { it.station.id == id }
                                ?: return@withPermit
                            val insertIndex = RouteDetour.insertionIndex(
                                baseLocationCount = locations.size,
                                firstLegDistanceMeters = firstLegMeters,
                                alongRouteMeters = row.alongRouteMeters
                            )
                            val extraMeters = runCatching {
                                stationRepository.routeDetourMeters(
                                    baseLocations = locations,
                                    stationLat = row.station.latitude,
                                    stationLon = row.station.longitude,
                                    insertIndex = insertIndex
                                )
                            }.getOrNull()
                            if (generation != detourGeneration) return@withPermit
                            _state.update { current ->
                                current.copy(
                                    stations = current.stations.map { currentRow ->
                                        if (currentRow.station.id != id) currentRow
                                        else if (extraMeters != null) {
                                            currentRow.copy(
                                                detourMeters = extraMeters,
                                                detourLoading = false,
                                                detourFailed = false
                                            )
                                        } else {
                                            currentRow.copy(
                                                detourLoading = false,
                                                detourFailed = true
                                            )
                                        }
                                    }.withDetourBreakEven()
                                )
                            }
                        }
                    }
                }.awaitAll()
            }
        }
        detourJobs += job
    }

    /** Invalida los desvíos de la ruta anterior (generación + cancelación). */
    private fun resetDetours(
        baseLocations: List<ValhallaLocation>,
        firstLegDistanceMeters: Double?
    ) {
        detourGeneration += 1
        detourJobs.forEach { it.cancel() }
        detourJobs.clear()
        detourRequestedIds.clear()
        baseRouteLocations = baseLocations
        baseRouteFirstLegMeters = firstLegDistanceMeters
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

    // FC-030: sin vehículos ni combustible válido, se usa el modo Todos.
    private fun buildFuelOptions(
        snapshot: Snapshot,
        stations: List<Station>,
        distancesKm: Map<Long, Double>,
        selection: VehicleSelection = VehicleSelection.AllVehicles
    ): List<HomeFuelOption> {
        val fuelsByVehicle = snapshot.fuels.groupBy { it.vehicleId }
        val pricesByStationAndType = snapshot.prices
            .groupBy { it.stationId }
            .mapValues { (_, list) -> list.associateBy { it.fuelType } }

        val options = mutableListOf<HomeFuelOption>()

        // Misma lógica que Hoy: coche concreto, todos los coches o todos los precios.
        val effectiveSelection = effectiveVehicleSelection(
            selection,
            snapshot.vehicles,
            snapshot.fuels
        )
        val activeVehicles = when (effectiveSelection) {
            is VehicleSelection.Single -> snapshot.vehicles.filter { it.id == effectiveSelection.vehicleId }
            VehicleSelection.AllVehicles -> snapshot.vehicles
            VehicleSelection.AllPrices -> snapshot.vehicles
        }

        for (station in stations) {
            val distanceKm = distancesKm[station.id] ?: 0.0
            val distanceMeters = distanceKm * 1000.0
            val stationPrices = pricesByStationAndType[station.id] ?: emptyMap()

            if (effectiveSelection == VehicleSelection.AllPrices) {
                // Modo "Todos": mostrar todos los precios de la estación, con coste/km.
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
                for (vehicle in activeVehicles) {
                    val vehicleFuels = fuelsByVehicle[vehicle.id] ?: emptyList()
                    for (fuel in vehicleFuels) {
                        val consumption = fuel.effectiveConsumption ?: continue
                        if (consumption <= 0.0) continue

                        // Buscar precio: primero el tipo exacto, luego tipos compatibles (95→98, A→Premium)
                        val compatibleTypes = com.fuelcompare.domain.compatibleFuelTypes(fuel.type)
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

        // Mark best per station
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

    // FC-033: mensajes localizados y genéricos, sin filtrar textos de error
    // en castellano procedentes de clientes remotos.
    private fun friendlyError(e: Exception): String = when (e) {
        is SocketTimeoutException -> context.getString(R.string.error_timeout)
        is UnknownHostException -> context.getString(R.string.error_no_internet)
        is retrofit2.HttpException ->
            if (e.code() == 429 || e.code() == 629) {
                context.getString(R.string.error_busy)
            } else {
                context.getString(R.string.error_network_code, e.code())
            }
        is IOException -> context.getString(R.string.error_no_internet)
        else -> context.getString(R.string.error_unexpected, e.javaClass.simpleName)
    }

    private companion object {
        /** Photon puede tardar mucho o estar caído; no bloquear las sugerencias. */
        const val PHOTON_TIMEOUT_MS = 3_000L
        /** Margen para que Photon llegue antes que CartoCiudad si está sano. */
        const val PHOTON_PREFERENCE_MS = 900L

        /** FC-011: máximo de estaciones a las que se calcula el desvío por ruta. */
        const val MAX_DETOUR_STATIONS = 25
        /** FC-011: peticiones simultáneas de waypoint a Valhalla. */
        const val MAX_DETOUR_CONCURRENCY = 4
    }
}