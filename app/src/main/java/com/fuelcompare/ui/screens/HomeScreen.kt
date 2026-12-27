package com.fuelcompare.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.fuelcompare.R
import com.fuelcompare.data.model.FuelType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import com.fuelcompare.ui.displayFuelName
import com.fuelcompare.ui.theme.GlassCard
import com.fuelcompare.ui.energyUnit
import com.fuelcompare.ui.fuelTypeLabel
import com.fuelcompare.ui.labelEs
import com.fuelcompare.ui.pricePerUnit
import com.fuelcompare.ui.priceUnit
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.Locale

// FC-008: vista de mapa de las gasolineras cercanas.
@Composable
fun HomeScreen(
    padding: PaddingValues,
    onOpenVehicles: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val fusedClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }
    val radiusKm = state.radiusKm
    var locationError by remember { mutableStateOf<String?>(null) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    // Filtro de las N gasolineras más baratas del combustible seleccionado (null = todas)
    var cheapestFilter by remember { mutableStateOf<Int?>(null) }

    // Configurar OSMDroid
    Configuration.getInstance().userAgentValue = "FuelCompare/1.0"

    fun searchHere() {
        // FC-030: con permiso aproximado (COARSE) también se puede buscar
        // por la última posición conocida.
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return
        locationError = null
        // FC-002: leer el radio del ViewModel para usar el chip recién pulsado aunque
        // la composición aún no se haya actualizado.
        val currentRadiusKm = viewModel.state.value.radiusKm
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.searchNearby(location.latitude, location.longitude, currentRadiusKm)
                    } else {
                        fusedClient.lastLocation.addOnSuccessListener { last ->
                            if (last != null) {
                                viewModel.searchNearby(last.latitude, last.longitude, currentRadiusKm)
                            } else {
                                locationError = context.getString(R.string.location_error_no_gps)
                            }
                        }
                    }
                }
                .addOnFailureListener { error ->
                    locationError = context.getString(R.string.common_error_prefix, error.message ?: context.getString(R.string.common_unknown))
                }
        } catch (e: SecurityException) {
            // FC-030: solo hay permiso aproximado; usar la última posición.
            fusedClient.lastLocation.addOnSuccessListener { last ->
                if (last != null) {
                    viewModel.searchNearby(last.latitude, last.longitude, currentRadiusKm)
                } else {
                    locationError = context.getString(R.string.location_error_no_gps)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchHere()
        else locationError = context.getString(R.string.location_permission_denied)
    }

    fun searchWithPermission() {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted) {
            searchHere()
        } else {
            val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (coarseGranted) {
                searchHere()
            } else {
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    // FC-030: sin vehículos útiles se muestran todos los precios ("Todos").
    val effectiveSelection = effectiveVehicleSelection(
        state.vehicleSelection,
        state.vehicles,
        state.fuels
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineSmall)
        }

        // Selector de vehículo (compartido con Ruta)
        item {
            VehicleSelector(
                vehicles = state.vehicles,
                selection = effectiveSelection,
                onSelect = { viewModel.setVehicleSelection(it) },
                onOpenVehicles = onOpenVehicles
            )
        }

        // Selector de combustible
        item {
            FuelTypeSelector(
                selectedFuelType = state.selectedFuelType,
                availableFuelTypes = fuelTypesForVehicle(
                    state.fuels,
                    effectiveSelection.singleVehicleId
                ),
                onSelect = { viewModel.setFuelTypeFilter(it) }
            )
        }

        // Modo coste total con desplazamiento
        item {
            val quantityUnit = (state.selectedFuelType ?: FuelType.GASOLINE_95).energyUnit()
            Column(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.total_cost_mode_title),
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = !state.totalCostMode,
                        onClick = { viewModel.setTotalCostMode(false) },
                        label = { Text(stringResource(R.string.only_price_per_unit, quantityUnit)) }
                    )
                    FilterChip(
                        selected = state.totalCostMode,
                        onClick = { viewModel.setTotalCostMode(true) },
                        label = { Text(stringResource(R.string.include_travel)) }
                    )
                }
                if (state.totalCostMode) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.refuel_quantity, quantityUnit),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(10, 20, 50).forEach { liters ->
                            FilterChip(
                                selected = state.selectedLiters == liters,
                                onClick = { viewModel.setLiters(liters) },
                                label = { Text("$liters $quantityUnit") }
                            )
                        }
                    }
                }
            }
        }

        // Resumen
        item {
            Text(
                stringResource(
                    R.string.home_summary,
                    pluralStringResource(
                        R.plurals.home_vehicles_count,
                        state.vehicles.size,
                        state.vehicles.size
                    ),
                    pluralStringResource(
                        R.plurals.home_stations_count,
                        state.stationCount,
                        state.stationCount
                    )
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Radio y búsqueda
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20).forEach { km ->
                    FilterChip(
                        selected = radiusKm == km,
                        enabled = !state.loading,
                        onClick = {
                            viewModel.setRadiusKm(km)
                            searchWithPermission()
                        },
                        label = { Text("$km km") }
                    )
                }
            }
        }

        // Filtro de favoritas
        item {
            FilterChip(
                selected = state.showFavoritesOnly,
                onClick = {
                    viewModel.toggleFavoritesFilter()
                },
                label = { Text(stringResource(R.string.favorites_only_chip)) }
            )
        }

        // Buscador de gasolineras por nombre
        item {
            var searchQuery by remember { mutableStateOf("") }
            var searchResults by remember { mutableStateOf<List<StationSearchResult>>(emptyList()) }
            androidx.compose.runtime.LaunchedEffect(searchQuery) {
                if (searchQuery.isBlank()) {
                    searchResults = emptyList()
                    return@LaunchedEffect
                }
                // Pequeño debounce: evita lanzar una búsqueda por cada tecla.
                kotlinx.coroutines.delay(350)
                searchResults = viewModel.searchStationsByName(searchQuery)
            }
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.search_station_by_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (searchQuery.isNotBlank()) {
                    if (searchResults.isNotEmpty()) {
                        Text(
                            pluralStringResource(
                                R.plurals.search_results_count,
                                searchResults.size,
                                searchResults.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        searchResults.take(10).forEach { result ->
                            val station = result.station
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(station.name, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                listOfNotNull(station.brand, station.town, station.address)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.toggleFavorite(station)
                                                // Actualizar el estado local para feedback inmediato
                                                searchResults = searchResults.map { r ->
                                                    if (r.station.id == station.id) {
                                                        r.copy(station = r.station.copy(isFavorite = !r.station.isFavorite))
                                                    } else r
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (station.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = stringResource(R.string.favorite),
                                                tint = if (station.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    // FC-012: precios y €/km como en la lista de cercanas.
                                    if (result.options.isEmpty()) {
                                        Text(
                                            stringResource(R.string.no_prices_available),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    } else {
                                        result.options.forEach { option ->
                                            val priceText =
                                                if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                                    "${pricePerUnit(option.pricePerLiter, option.fuelType)} → " +
                                                        pricePerUnit(option.effectivePricePerLiter, option.fuelType)
                                                } else {
                                                    pricePerUnit(option.pricePerLiter, option.fuelType)
                                                }
                                            val costText = option.costPerKm
                                                ?.let { " · ${format(it, 4)} €/km" }
                                                .orEmpty()
                                            val optionFuelLabel = fuelTypeLabel(option.fuelType)
                                            Text(
                                                "$optionFuelLabel · $priceText$costText",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            stringResource(R.string.no_stations_found),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = ::searchWithPermission,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (state.loading) stringResource(R.string.searching)
                    else stringResource(R.string.search_nearby, radiusKm)
                )
            }
        }

        if (state.loading) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(state.status ?: stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        (state.error ?: locationError)?.let { error ->
            item { ErrorCard(error, onRetry = ::searchWithPermission) }
        }

        // Filtrar estaciones por combustible seleccionado y por favoritas
        val selectedFuelLabel = state.selectedFuelType?.labelEs()
        val filteredNearby = state.nearby.filter { row ->
            // Si hay filtro de combustible, solo mostrar estaciones que tengan ese combustible
            if (state.selectedFuelType != null) {
                row.options.any { it.fuelTypeLabel == selectedFuelLabel }
            } else {
                row.options.isNotEmpty()
            }
        }.filter { row ->
            if (state.showFavoritesOnly) {
                row.station.isFavorite
            } else {
                true
            }
        }

        // Top N más baratas del combustible seleccionado (si hay filtro activo)
        val topNearby = if (state.selectedFuelType != null && cheapestFilter != null) {
            val label = state.selectedFuelType!!.labelEs()
            filteredNearby
                .mapNotNull { row ->
                    row.options.firstOrNull { it.fuelTypeLabel == label }?.let {
                        row to it.pricePerLiter
                    }
                }
                .sortedBy { it.second }
                .take(cheapestFilter!!)
                .map { it.first }
        } else {
            filteredNearby
        }

        // Mejor opción global: el combustible/vehículo se elige por €/km (criterio
        // principal). Dentro de ese grupo, si el modo total está activo, se elige
        // la estación más barata para los litros seleccionados (incluye ida/vuelta).
        val allOptions = topNearby.flatMap { it.options }
        val optionsByGroup = allOptions
            .filter { it.costPerKm != null }
            .groupBy { it.vehicleId to it.fuelName }
        val bestGroup = optionsByGroup.values.minByOrNull { opts ->
            opts.minOf { it.costPerKm!! }
        }
        val bestOption = bestGroup?.let { opts ->
            if (state.totalCostMode) {
                opts.firstOrNull { it.cheapestNow } ?: opts.minByOrNull { it.costPerKm!! }
            } else {
                opts.minByOrNull { it.costPerKm!! }
            }
        }
        val bestStation = filteredNearby.firstOrNull { it.station.id == bestOption?.stationId }?.station

        // Mejor opción de cada combustible: con el modo total activo, la que gana
        // con los litros seleccionados; sin él, la de menor €/km.
        val bestByFuelType = allOptions
            .filter { it.costPerKm != null }
            .groupBy { it.fuelTypeLabel }
            .mapValues { (_, opts) ->
                if (state.totalCostMode) {
                    opts.filter { it.cheapestNow }.minByOrNull { it.costPerKm!! }
                        ?: opts.minByOrNull { it.costPerKm!! }!!
                } else {
                    opts.minByOrNull { it.costPerKm!! }!!
                }
            }
            .values
            .sortedBy { it.costPerKm ?: Double.MAX_VALUE }

        if (bestOption != null && bestOption.costPerKm != null) {
            item {
                RecommendationCard(
                    stationName = bestOption.stationName,
                    stationBrand = bestOption.stationBrand,
                    vehicleName = bestOption.vehicleName ?: stringResource(R.string.vehicle_default),
                    fuelName = bestOption.fuelName,
                    pricePerLiter = bestOption.pricePerLiter,
                    effectivePricePerLiter = bestOption.effectivePricePerLiter,
                    costPerKm = bestOption.costPerKm!!,
                    fuelType = bestOption.fuelType,
                    totalCostWithDetour = bestOption.totalCostWithDetour,
                    vehicleId = bestOption.vehicleId,
                    cheapestFromLiters = bestOption.cheapestFromLiters,
                    cheapestToLiters = bestOption.cheapestToLiters,
                    distanceMeters = bestOption.distanceMeters ?: 0.0,
                    stationLat = bestStation?.latitude,
                    stationLon = bestStation?.longitude,
                    bestByFuelType = bestByFuelType,
                    nearbyStations = state.nearby,
                    state = state
                )
            }
        }

        // Toggle lista/mapa
        if (topNearby.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showMap,
                        onClick = { showMap = false },
                        label = { Text(stringResource(R.string.list)) }
                    )
                    FilterChip(
                        selected = showMap,
                        onClick = { showMap = true },
                        label = { Text(stringResource(R.string.map)) }
                    )
                }
            }
        }

        // Vista de mapa o lista
        if (showMap && topNearby.isNotEmpty()) {
            item {
                // Filtrar por favoritas si está activo
                val mapStations = if (state.showFavoritesOnly) {
                    topNearby.filter { it.station.isFavorite }
                } else {
                    topNearby
                }
                // Filtro por combustible en el mapa (FuelType?)
                val fuelTypes = mapStations.flatMap { it.options.map { o -> o.fuelType } }.distinct().sorted()
                var mapFuelFilter by remember { mutableStateOf<FuelType?>(null) }
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = mapFuelFilter == null,
                            onClick = { mapFuelFilter = null },
                            label = { Text(stringResource(R.string.common_all_m)) }
                        )
                        fuelTypes.forEach { ft ->
                            FilterChip(
                                selected = mapFuelFilter == ft,
                                onClick = { mapFuelFilter = ft },
                                label = { Text(fuelTypeLabel(ft)) }
                            )
                        }
                    }
                    // Filtro de las N más baratas del combustible seleccionado
                    if (state.selectedFuelType != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.cheapest),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = cheapestFilter == null,
                                onClick = { cheapestFilter = null },
                                label = { Text(stringResource(R.string.common_all_f)) }
                            )
                            listOf(3, 5).forEach { n ->
                                FilterChip(
                                    selected = cheapestFilter == n,
                                    onClick = { cheapestFilter = n },
                                    label = { Text(stringResource(R.string.n_cheapest, n)) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (mapStations.isEmpty()) {
                        Text(
                            stringResource(R.string.no_stations_in_radius),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        StationMapView(
                            stations = mapStations,
                            fuelFilter = mapFuelFilter,
                            totalCostMode = state.totalCostMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp)
                        )
                    }
                }
            }
        } else if (topNearby.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.nearby_stations, topNearby.size) +
                        if (state.showFavoritesOnly) stringResource(R.string.nearby_stations_favorites_suffix) else "",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(R.string.stations_options_legend),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            items(topNearby, key = { it.station.id }) { row ->
                NearbyStationCard(
                    row = row,
                    totalCostMode = state.totalCostMode,
                    selectedLiters = state.selectedLiters,
                    allStations = topNearby,
                    onToggleFavorite = { viewModel.toggleFavorite(row.station) }
                )
            }
        } else if (state.showFavoritesOnly) {
            item {
                Text(
                    stringResource(R.string.no_favorite_stations),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        state.message?.let { message ->
            item {
                InfoCard(
                    message = message,
                    showVehiclesAction = state.vehicles.isEmpty(),
                    onOpenVehicles = onOpenVehicles
                )
            }
        }
    }
}

@Composable
private fun StationMapView(
    stations: List<HomeStationRow>,
    fuelFilter: FuelType? = null,
    totalCostMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // Filtrar estaciones por combustible si se selecciona un filtro
    val filteredStations = if (fuelFilter != null) {
        stations.filter { row -> row.options.any { it.fuelType == fuelFilter } }
    } else {
        stations
    }

    // Calcular tiers de precio (top 3 = verde, siguiente tercio = amarillo, resto = rojo, sin datos = gris)
    val stationCosts = filteredStations.mapNotNull { row ->
        val bestCost = if (totalCostMode) {
            row.options.minOfOrNull { it.totalCostWithDetour ?: Double.MAX_VALUE }
        } else {
            row.options.minOfOrNull { it.costPerKm ?: Double.MAX_VALUE }
        }
        if (bestCost != null && bestCost < Double.MAX_VALUE) row.station.id to bestCost else null
    }.toMap()
    val sortedCosts = stationCosts.values.sorted()
    val greenThreshold = sortedCosts.getOrElse(2) { Double.MAX_VALUE } // top 3
    val yellowThreshold = sortedCosts.getOrElse(sortedCosts.size / 2) { Double.MAX_VALUE } // mid

    // Encontrar centro inicial
    val centerLat = filteredStations.firstOrNull()?.station?.latitude ?: 40.4168
    val centerLon = filteredStations.firstOrNull()?.station?.longitude ?: -3.7038
    // Identifica el conjunto actual: solo reencuadramos cuando cambia de verdad,
    // para no pisar el zoom/desplazamiento manual del usuario en cada recomposición.
    val stationIds = filteredStations.map { it.station.id }

    // Datos localizados por fila (etiquetas de combustible, nombres automáticos y textos del InfoWindow).
    val stationEntries = filteredStations.map { row ->
        val bestOption = if (row.options.isNotEmpty()) {
            row.options.minByOrNull { o ->
                if (totalCostMode) o.totalCostWithDetour ?: Double.MAX_VALUE else o.costPerKm ?: Double.MAX_VALUE
            }
        } else null
        val priceText = if (bestOption != null) {
            "${fuelTypeLabel(bestOption.fuelType)} ${pricePerUnit(bestOption.pricePerLiter, bestOption.fuelType)}"
        } else {
            row.station.brand ?: stringResource(R.string.station_default_name)
        }
        val detailText = when {
            bestOption == null -> row.station.brand ?: stringResource(R.string.station_default_name)
            bestOption.costPerKm != null ->
                "${format(bestOption.costPerKm, 4)} €/km"
            else -> stringResource(R.string.all_prices)
        }
        StationMapEntry(
            row = row,
            bestOption = bestOption,
            priceText = priceText,
            detailText = detailText,
            fuelType = bestOption?.let { fuelTypeLabel(it.fuelType) } ?: "",
            vehicle = bestOption?.vehicleName ?: ""
        )
    }

    AndroidView(
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = "FuelCompare/1.0"
            val mapView = MapView(ctx)
            mapView.setTileSource(TileSourceFactory.MAPNIK)
            mapView.setMultiTouchControls(true)
            // Mismo tratamiento que el mapa de la pantalla Ruta: evita que el
            // MapView dibuje fuera de su caja dentro del LazyColumn.
            mapView.setTilesScaledToDpi(true)
            mapView.setClipToPadding(true)
            mapView.clipToOutline = true
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(centerLat, centerLon))

            val holder = StationMapHolder(StationInfoWindow(mapView))
            mapView.tag = holder
            for (entry in stationEntries) {
                addStationMarker(mapView, entry, greenThreshold, yellowThreshold, totalCostMode, holder.infoWindow)
            }

            mapView
        },
        modifier = modifier.clipToBounds(),
        update = { mapView ->
            val holder = mapView.tag as? StationMapHolder
                ?: StationMapHolder(StationInfoWindow(mapView)).also { mapView.tag = it }
            // Cerrar el rótulo abierto antes de reconstruir los overlays para que
            // no quede un InfoWindow huérfano al cambiar de filtro.
            holder.infoWindow.close()
            mapView.overlays.clear()
            for (entry in stationEntries) {
                addStationMarker(mapView, entry, greenThreshold, yellowThreshold, totalCostMode, holder.infoWindow)
            }
            // Encuadrar todas las estaciones cuando cambia el conjunto, esperando
            // a que el mapa tenga tamaño (igual que en la pantalla Ruta).
            if (holder.stationIds != stationIds) {
                holder.stationIds = stationIds
                mapView.post { fitStationsOnMap(mapView, filteredStations) }
            }
            mapView.invalidate()
        }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {}
                Lifecycle.Event.ON_PAUSE -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

/** FC-024: datos que muestra el rótulo compartido de una estación en el mapa de Hoy. */
private data class StationInfoData(
    val title: String,
    val fuelType: String,
    val vehicle: String,
    val price: String,
    val detail: String
)

/** Datos localizados de una estación para el marcador del mapa de Hoy (FC-033). */
private data class StationMapEntry(
    val row: HomeStationRow,
    val bestOption: HomeFuelOption?,
    val priceText: String,
    val detailText: String,
    val fuelType: String,
    val vehicle: String
)

/**
 * FC-024: estado del mapa de Hoy. Todos los marcadores comparten un único
 * [StationInfoWindow], igual que el InfoWindow por defecto de Ruta: al abrir
 * el rótulo de otra estación se cierra el anterior en vez de quedar debajo.
 */
private class StationMapHolder(
    val infoWindow: StationInfoWindow,
    var stationIds: List<Long> = emptyList()
)

/** Encuadra el mapa para que todas las estaciones visibles quepan con margen. */
private fun fitStationsOnMap(
    mapView: MapView,
    stations: List<HomeStationRow>
) {
    if (stations.isEmpty()) return

    var minLat = Double.MAX_VALUE
    var maxLat = -Double.MAX_VALUE
    var minLon = Double.MAX_VALUE
    var maxLon = -Double.MAX_VALUE
    for (row in stations) {
        val lat = row.station.latitude
        val lon = row.station.longitude
        if (lat < minLat) minLat = lat
        if (lat > maxLat) maxLat = lat
        if (lon < minLon) minLon = lon
        if (lon > maxLon) maxLon = lon
    }

    if (minLat == maxLat && minLon == maxLon) {
        mapView.controller.setZoom(14.0)
        mapView.controller.setCenter(GeoPoint(minLat, minLon))
    } else {
        val box = org.osmdroid.util.BoundingBox(maxLat, maxLon, minLat, minLon)
        mapView.zoomToBoundingBox(box, false, 80)
    }
}

private fun addStationMarker(
    mapView: MapView,
    entry: StationMapEntry,
    greenThreshold: Double,
    yellowThreshold: Double,
    totalCostMode: Boolean = false,
    sharedInfoWindow: StationInfoWindow
) {
    val marker = Marker(mapView)
    marker.position = GeoPoint(entry.row.station.latitude, entry.row.station.longitude)

    val bestOption = entry.bestOption
    val cost = if (totalCostMode) bestOption?.totalCostWithDetour else bestOption?.costPerKm
    val color = when {
        cost == null -> android.graphics.Color.GRAY
        cost <= greenThreshold -> android.graphics.Color.parseColor("#4CAF50") // verde
        cost <= yellowThreshold -> android.graphics.Color.parseColor("#FF9800") // ámbar
        else -> android.graphics.Color.parseColor("#F44336") // rojo
    }

    marker.title = entry.row.station.name
    // FC-025: el precio ya va en la línea destacada; aquí solo el coste por km.
    val detailText = entry.detailText

    // FC-024: los datos se cargan en el InfoWindow compartido al pulsar el marcador;
    // así el rótulo anterior se cierra y no queda tapado por el nuevo.
    marker.relatedObject = StationInfoData(
        title = entry.row.station.name,
        fuelType = entry.fuelType,
        vehicle = entry.vehicle,
        price = entry.priceText,
        detail = detailText
    )
    marker.infoWindow = sharedInfoWindow
    marker.setOnMarkerClickListener { clicked, map ->
        val data = clicked.relatedObject as? StationInfoData
        if (data != null) {
            sharedInfoWindow.setData(
                title = data.title,
                fuelType = data.fuelType,
                vehicle = data.vehicle,
                price = data.price,
                detail = data.detail
            )
            clicked.showInfoWindow()
            map.controller.animateTo(clicked.position)
        }
        true
    }

    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

    // Color del marcador
    val drawable = mapView.context.resources.getDrawable(org.osmdroid.library.R.drawable.marker_default, null)
    drawable?.setTint(color)
    marker.icon = drawable

    mapView.overlays.add(marker)
}

@Composable
private fun RecommendationCard(
    stationName: String,
    stationBrand: String?,
    vehicleName: String,
    fuelName: String,
    pricePerLiter: Double,
    effectivePricePerLiter: Double,
    costPerKm: Double,
    fuelType: FuelType,
    totalCostWithDetour: Double?,
    vehicleId: Long?,
    cheapestFromLiters: Double?,
    cheapestToLiters: Double?,
    distanceMeters: Double,
    stationLat: Double?,
    stationLon: Double?,
    bestByFuelType: List<HomeFuelOption>,
    nearbyStations: List<HomeStationRow>,
    state: HomeUiState
) {
    val context = LocalContext.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.recommendation_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    R.string.recommendation_fuel_at_station,
                    displayFuelName(fuelName, fuelType),
                    stationName
                ),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                "$vehicleName" + (stationBrand?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Metric(stringResource(R.string.metric_cost_per_km), format(costPerKm, 3) + " €", highlight = true)
                Metric(stringResource(R.string.metric_per_100_km), format(costPerKm * 100.0, 2) + " €")
                Metric(stringResource(R.string.metric_price_per_unit, fuelType.energyUnit()), format(pricePerLiter, 3) + " €")
            }
            if (state.totalCostMode && totalCostWithDetour != null) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                val unit = fuelType.energyUnit()
                val action = if (fuelType == FuelType.ELECTRIC) stringResource(R.string.recharge_action) else stringResource(R.string.refuel_action)
                Text(
                    stringResource(R.string.action_of_quantity, action, state.selectedLiters, unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val liters = state.selectedLiters.toDouble()
                val fuelCost = effectivePricePerLiter * liters
                val detourCost = (totalCostWithDetour - fuelCost).coerceAtLeast(0.0)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Metric(stringResource(R.string.metric_fuel), format(fuelCost, 2) + " €")
                    Metric(stringResource(R.string.metric_travel), format(detourCost, 2) + " €")
                    Metric(stringResource(R.string.metric_total), format(totalCostWithDetour, 2) + " €")
                }
                Spacer(Modifier.height(4.dp))
                val discountNote = if (effectivePricePerLiter < pricePerLiter - 0.001) stringResource(R.string.discount_suffix) else ""
                Text(
                    stringResource(
                        R.string.price_breakdown,
                        state.selectedLiters,
                        unit,
                        format(effectivePricePerLiter, 3),
                        fuelType.priceUnit(),
                        discountNote,
                        formatDistance(distanceMeters * 2.0),
                        format(costPerKm, 4)
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                breakEvenHintWithCounterpart(
                    vehicleId = vehicleId,
                    fuelName = fuelName,
                    fuelType = fuelType,
                    from = cheapestFromLiters,
                    to = cheapestToLiters,
                    stations = nearbyStations
                )?.let { hint ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (stationLat != null && stationLon != null) {
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:$stationLat,$stationLon?q=$stationLat,$stationLon($stationName)")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        intent.setPackage("com.google.android.apps.maps")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                            context.startActivity(fallback)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.distance_away, formatDistance(distanceMeters)))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.Navigation, contentDescription = stringResource(R.string.common_navigate))
                }
            } else {
                Text(
                    stringResource(R.string.common_distance, formatDistance(distanceMeters)),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Segundo apartado: otras opciones por cualquier estación
            if (bestByFuelType.size > 1) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.totalCostMode) {
                        stringResource(R.string.other_options_refuel)
                    } else {
                        stringResource(R.string.other_options_cost)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                bestByFuelType.forEachIndexed { index, option ->
                    if (option.fuelTypeLabel != fuelName) {
                        val medal = when (index) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> null
                        }
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (medal != null) {
                                    Text(medal, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    fuelTypeLabel(option.fuelType),
                                    style = if (index < 3) MaterialTheme.typography.bodyMedium
                                    else MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Text(
                                option.vehicleName ?: stringResource(R.string.no_vehicle),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Text(
                                option.stationName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            val optionStation = state.nearby.firstOrNull { it.station.id == option.stationId }
                            val optionLat = optionStation?.station?.latitude
                            val optionLon = optionStation?.station?.longitude
                            val optionDist = optionStation?.distanceMeters ?: option.distanceMeters ?: 0.0
                            if (optionLat != null && optionLon != null) {
                                OutlinedButton(
                                    onClick = {
                                        val uri = Uri.parse("geo:$optionLat,$optionLon?q=$optionLat,$optionLon(${option.stationName})")
                                        val intent = Intent(Intent.ACTION_VIEW, uri)
                                        intent.setPackage("com.google.android.apps.maps")
                                        try {
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                                            context.startActivity(fallback)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.distance_away, formatDistance(optionDist)))
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.Navigation, contentDescription = stringResource(R.string.common_navigate))
                                }
                            } else {
                                Text(
                                    stringResource(R.string.common_distance, formatDistance(optionDist)),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            // FC-030: sin vehículo/coste por km se omite el coste/km.
                            val optionCostLabel = option.costPerKm
                                ?.let { " (${format(it, 4)} €/km)" }
                                .orEmpty()
                            // Cada entrada ya es la mejor de su combustible: se resalta
                            // igual que la opción más económica de cada estación.
                            val optionTextStyle = if (index < 3) {
                                MaterialTheme.typography.bodyMedium
                            } else {
                                MaterialTheme.typography.bodySmall
                            }
                            val priceSpan = SpanStyle(color = MaterialTheme.colorScheme.primary)
                            val costSpan = SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    pricePerUnit(option.pricePerLiter, option.fuelType),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    buildAnnotatedString {
                                        withStyle(priceSpan) {
                                            append("${pricePerUnit(option.effectivePricePerLiter, option.fuelType)} ")
                                        }
                                        if (optionCostLabel.isNotEmpty()) {
                                            withStyle(costSpan) { append(optionCostLabel) }
                                        }
                                    },
                                    style = optionTextStyle
                                )
                            } else {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(priceSpan) {
                                            append("${pricePerUnit(option.pricePerLiter, option.fuelType)} ")
                                        }
                                        if (optionCostLabel.isNotEmpty()) {
                                            withStyle(costSpan) { append(optionCostLabel) }
                                        }
                                    },
                                    style = optionTextStyle
                                )
                            }
                            if (state.totalCostMode) {
                                option.totalCostWithDetour?.let { total ->
                                    Text(
                                        stringResource(R.string.total_amount, "${format(total, 2)} €"),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                                breakEvenHintWithCounterpart(
                                    vehicleId = option.vehicleId,
                                    fuelName = option.fuelName,
                                    fuelType = option.fuelType,
                                    from = option.cheapestFromLiters,
                                    to = option.cheapestToLiters,
                                    stations = nearbyStations
                                )?.let { hint ->
                                    Text(
                                        hint,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                        if (index < bestByFuelType.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = if (highlight) {
                MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.titleMedium
            }
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
// FC-009: resaltar la caja de cada estación según su mejor coste/km (verde/ámbar/rojo).
private fun NearbyStationCard(
    row: HomeStationRow,
    totalCostMode: Boolean = false,
    selectedLiters: Int = 10,
    allStations: List<HomeStationRow> = emptyList(),
    onToggleFavorite: () -> Unit = {}
) {
    val context = LocalContext.current

    // FC-009: resaltar la caja según el mejor coste/km de la estación
    // (o coste total con desplazamiento si el modo está activado).
    val sortedOptions = row.options.sortedBy { it.costPerKm ?: Double.MAX_VALUE }
    val stationBestCost = sortedOptions.firstOrNull()?.let { opt ->
        if (totalCostMode) opt.totalCostWithDetour else opt.costPerKm
    }

    val boxColor = if (stationBestCost != null && allStations.isNotEmpty()) {
        val allCosts = allStations.map { r ->
            r.options.minByOrNull { o -> o.costPerKm ?: Double.MAX_VALUE }?.let { o ->
                if (totalCostMode) o.totalCostWithDetour else o.costPerKm
            }
        }.filterNotNull().sorted()
        val greenIdx = (2).coerceAtMost(allCosts.size - 1) // top 3 → verde
        val yellowIdx = allCosts.size / 2 // mediana → límite ámbar
        val greenThreshold = allCosts[greenIdx]
        val yellowThreshold = allCosts[yellowIdx]
        when {
            stationBestCost <= greenThreshold -> Color(0xFF4CAF50) // verde
            stationBestCost <= yellowThreshold -> Color(0xFFFF9800) // ámbar
            else -> Color(0xFFF44336) // rojo
        }
    } else null

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accent = boxColor
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.station.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (row.station.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (row.station.isFavorite) stringResource(R.string.favorite_station_remove) else stringResource(R.string.favorite_station_add),
                            tint = if (row.station.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val uri = Uri.parse("geo:${row.station.latitude},${row.station.longitude}?q=${row.station.latitude},${row.station.longitude}(${row.station.name})")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        intent.setPackage("com.google.android.apps.maps")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val fallback = Intent(Intent.ACTION_VIEW, uri)
                            context.startActivity(fallback)
                        }
                    }
                ) {
                    Text(stringResource(R.string.distance_away, formatDistance(row.distanceMeters)))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.Navigation, contentDescription = stringResource(R.string.common_navigate))
                }
            }
            row.station.address?.takeIf { it.isNotBlank() }?.let { address ->
                Spacer(Modifier.height(2.dp))
                Text(
                    address,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            if (row.options.isEmpty()) {
                Text(stringResource(R.string.no_fuel_options), style = MaterialTheme.typography.bodySmall)
            } else {
                // El criterio principal es siempre el coste por km; el total con
                // desplazamiento se muestra solo como información adicional.
                sortedOptions.forEachIndexed { index, option ->
                    val isMedal = index < 3
                    val medalColor = when (index) {
                        0 -> Color(0xFFFFD700) // Oro
                        1 -> Color(0xFFC0C0C0) // Plata
                        2 -> Color(0xFFCD7F32) // Bronce
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val medalEmoji = when (index) {
                        0 -> "🥇"
                        1 -> "🥈"
                        2 -> "🥉"
                        else -> null
                    }
                    val textStyle = if (isMedal) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // FC-030: sin vehículo no hay coste/km; se muestra solo el precio.
                    val costSuffix = option.costPerKm
                        ?.let { " (${format(it, 4)} €/km)" }
                        .orEmpty()
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (medalEmoji != null) {
                            Text(
                                medalEmoji,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(end = 4.dp, top = 2.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                displayFuelName(option.fuelName, option.fuelType),
                                style = textStyle
                            )
                            Text(
                                option.vehicleName ?: stringResource(R.string.no_vehicle),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            val isCheapestOfStation = index == 0
                            val lineColor = when {
                                isCheapestOfStation -> MaterialTheme.colorScheme.primary
                                isMedal -> medalColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val costSpan = if (isCheapestOfStation) {
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                SpanStyle(color = lineColor)
                            }
                            if (option.effectivePricePerLiter < option.pricePerLiter - 0.001) {
                                Text(
                                    pricePerUnit(option.pricePerLiter, option.fuelType),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                )
                                Text(
                                    buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = if (isMedal) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        ) {
                                            append(pricePerUnit(option.effectivePricePerLiter, option.fuelType))
                                        }
                                        if (option.costPerKm != null) {
                                            withStyle(costSpan) { append(costSuffix) }
                                        }
                                    },
                                    style = textStyle
                                )
                            } else {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = lineColor)) {
                                            append(pricePerUnit(option.pricePerLiter, option.fuelType))
                                        }
                                        if (option.costPerKm != null) {
                                            withStyle(costSpan) { append(costSuffix) }
                                        }
                                    },
                                    style = textStyle
                                )
                            }
                            val total = option.totalCostWithDetour
                            if (totalCostMode && total != null) {
                                val fuelCost = option.effectivePricePerLiter * selectedLiters
                                val detourCost = (total - fuelCost).coerceAtLeast(0.0)
                                val energyLabel = if (option.fuelType == FuelType.ELECTRIC) stringResource(R.string.energy_word) else stringResource(R.string.fuel_word)
                                Text(
                                    stringResource(
                                        R.string.total_with_travel_line,
                                        "${format(total, 2)} €",
                                        "${format(fuelCost, 2)} €",
                                        energyLabel,
                                        "${format(detourCost, 2)} €"
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            if (totalCostMode && option.onCheapestEnvelope) {
                                breakEvenHintWithCounterpart(
                                    vehicleId = option.vehicleId,
                                    fuelName = option.fuelName,
                                    fuelType = option.fuelType,
                                    from = option.cheapestFromLiters,
                                    to = option.cheapestToLiters,
                                    stations = allStations
                                )?.let { rangeText ->
                                    Text(
                                        rangeText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (index < sortedOptions.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun InfoCard(
    message: String,
    showVehiclesAction: Boolean,
    onOpenVehicles: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            if (showVehiclesAction) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenVehicles) {
                    Text(stringResource(R.string.go_to_vehicles_add_fuel))
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
        }
    }
}

private fun formatDistance(meters: Double): String =
    if (meters < 1000.0) "${meters.toInt()} m"
    else String.format(Locale.getDefault(), "%.1f km", meters / 1000.0)

private fun format(value: Double, decimals: Int): String =
    String.format(Locale.getDefault(), "%.${decimals}f", value)

/** Texto del tramo de cantidad (L o kWh) en el que una opción es la más barata. */
@Composable
private fun breakEvenHintText(from: Double?, to: Double?, fuelType: FuelType): String? {
    val unit = fuelType.energyUnit()
    return when {
        from == null && to != null -> stringResource(R.string.break_even_until, formatLiters(to), unit)
        from != null && to == null -> stringResource(R.string.break_even_from, formatLiters(from), unit)
        from != null && to != null -> stringResource(R.string.break_even_range, formatLiters(from), formatLiters(to), unit)
        else -> null
    }
}

/**
 * Busca la estación que gana justo al otro lado del punto de equilibrio, para
 * poder mostrar las dos caras del aviso ("hasta X L" y "desde X L").
 */
private fun breakEvenCounterpart(
    vehicleId: Long?,
    fuelName: String,
    from: Double?,
    to: Double?,
    stations: List<HomeStationRow>
): HomeFuelOption? {
    val target = when {
        from != null && to == null -> from
        from == null && to != null -> to
        else -> return null
    }
    // Si esta opción gana "hasta X", la contraria empieza en X; si gana
    // "desde X", la contraria termina en X.
    val counterpartStarts = from == null
    return stations.asSequence()
        .flatMap { it.options.asSequence() }
        .firstOrNull { candidate ->
            candidate.vehicleId == vehicleId &&
                candidate.fuelName == fuelName &&
                if (counterpartStarts) {
                    candidate.cheapestFromLiters
                        ?.let { kotlin.math.abs(it - target) < 0.05 } == true
                } else {
                    candidate.cheapestToLiters
                        ?.let { kotlin.math.abs(it - target) < 0.05 } == true
                }
        }
}

/** Aviso de punto de equilibrio con el nombre de la estación contraria. */
@Composable
private fun breakEvenHintWithCounterpart(
    vehicleId: Long?,
    fuelName: String,
    fuelType: FuelType,
    from: Double?,
    to: Double?,
    stations: List<HomeStationRow>
): String? {
    val base = breakEvenHintText(from, to, fuelType) ?: return null
    if (from != null && to != null) return base
    val other = breakEvenCounterpart(vehicleId, fuelName, from, to, stations) ?: return base
    val where = "${other.stationName} (${formatDistance(other.distanceMeters ?: 0.0)})"
    return if (from == null) stringResource(R.string.break_even_after, base, where) else stringResource(R.string.break_even_before, base, where)
}

/** Litros sin decimales cuando son enteros y con un decimal en caso contrario. */
private fun formatLiters(value: Double): String =
    if (kotlin.math.abs(value - kotlin.math.round(value)) < 0.05) {
        kotlin.math.round(value).toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }
